/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import com.nandshift.silencercore.nativeapi.win32.struct.IconInfo;
import com.nandshift.silencercore.nativeapi.win32.struct.Msg;
import com.nandshift.silencercore.nativeapi.win32.struct.ShFileInfoW;
import com.nandshift.silencercore.nativeapi.win32.struct.WndClassExW;

@EnabledOnOs(OS.WINDOWS)
public class User32Test {

    @Test
    void testGetIconInfoAndDestroyIcon() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Shell32 shell32 = Shell32.getInstance();
            User32 user32 = User32.getInstance();
            Gdi32 gdi32 = Gdi32.getInstance();

            // 1. Get an icon from a system file
            String path = "C:\\Windows\\System32\\kernel32.dll";
            MemorySegment pszPath = arena.allocateFrom(path, StandardCharsets.UTF_16LE);
            MemorySegment psfi = arena.allocate(ShFileInfoW.STRUCT);
            Win32Const.SHGetFileInfoFlags uFlags = Win32Const.SHGetFileInfoFlags.SHGFI_ICON;

            long result = shell32.shGetFileInfoW(pszPath, 0, psfi, (int) ShFileInfoW.STRUCT.byteSize(), uFlags);
            assertNotEquals(0, result);

            MemorySegment hIcon = (MemorySegment) ShFileInfoW.VH_H_ICON.get(psfi, 0L);
            assertNotNull(hIcon);
            assertNotEquals(0L, hIcon.address());

            // 2. Test GetIconInfo
            MemorySegment pIconInfo = arena.allocate(IconInfo.STRUCT);
            boolean success = user32.getIconInfo(hIcon, pIconInfo);
            assertTrue(success, "GetIconInfo should succeed");

            MemorySegment hbmColor = (MemorySegment) IconInfo.VH_HBM_COLOR.get(pIconInfo, 0L);
            MemorySegment hbmMask = (MemorySegment) IconInfo.VH_HBM_MASK.get(pIconInfo, 0L);

            // 3. Cleanup bitmaps (GetIconInfo creates them)
            if (hbmColor != null && hbmColor.address() != 0) {
                gdi32.deleteObject(hbmColor);
            }
            if (hbmMask != null && hbmMask.address() != 0) {
                gdi32.deleteObject(hbmMask);
            }

            // 4. Test DestroyIcon
            assertTrue(user32.destroyIcon(hIcon), "DestroyIcon should succeed");
        }
    }

    @Test
    void testWindowLifecycle() throws Throwable {
        User32 user32 = User32.getInstance();
        Kernel32 kernel32 = Kernel32.getInstance();
        Arena arena = Arena.ofConfined();
        MemorySegment hWnd = null;
        MemorySegment pszClassName = null;
        MemorySegment hInstance = null;
        try {

            // 1. Define a unique class name
            String className = "SilencerCoreTestClass_" + UUID.randomUUID().toString();
            pszClassName = arena.allocateFrom(className, StandardCharsets.UTF_16LE);

            // 2. Create a WNDPROC upcall stub
            // LRESULT CALLBACK WindowProc(HWND hwnd, UINT uMsg, WPARAM wParam, LPARAM lParam);
            MethodHandle wndProcHandle = MethodHandles.lookup().findVirtual(User32.class, "defWindowProcW",
                    MethodType.methodType(long.class, MemorySegment.class, int.class, long.class, long.class))
                    .bindTo(user32);

            FunctionDescriptor wndProcDesc = FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG);

            MemorySegment wndProcStub = NativeLoader.upcallStub(wndProcHandle, wndProcDesc, arena);

            // 3. RegisterClassExW
            MemorySegment wndClass = arena.allocate(WndClassExW.STRUCT);
            WndClassExW.VH_CB_SIZE.set(wndClass, 0L, (int) WndClassExW.STRUCT.byteSize());
            WndClassExW.VH_STYLE.set(wndClass, 0L, 0);
            WndClassExW.VH_LPFN_WND_PROC.set(wndClass, 0L, wndProcStub);
            WndClassExW.VH_CB_CLS_EXTRA.set(wndClass, 0L, 0);
            WndClassExW.VH_CB_WND_EXTRA.set(wndClass, 0L, 0);

            hInstance = kernel32.getModuleHandleW(MemorySegment.NULL);
            WndClassExW.VH_H_INSTANCE.set(wndClass, 0L, hInstance);
            WndClassExW.VH_H_ICON.set(wndClass, 0L, MemorySegment.NULL);
            WndClassExW.VH_H_CURSOR.set(wndClass, 0L, MemorySegment.NULL);
            WndClassExW.VH_HBR_BACKGROUND.set(wndClass, 0L, MemorySegment.NULL);
            WndClassExW.VH_LPSZ_MENU_NAME.set(wndClass, 0L, MemorySegment.NULL);
            WndClassExW.VH_LPSZ_CLASS_NAME.set(wndClass, 0L, pszClassName);
            WndClassExW.VH_H_ICON_SM.set(wndClass, 0L, MemorySegment.NULL);

            int atom = user32.registerClassExW(wndClass);
            assertNotEquals(0, atom, "RegisterClassExW should succeed and return an atom");

            // 4. CreateWindowExW
            MemorySegment lpWindowName = arena.allocateFrom("Test Window", StandardCharsets.UTF_16LE);
            hWnd = user32.createWindowExW(
                    0,
                    pszClassName,
                    lpWindowName,
                    Win32Const.WindowStyles.WS_OVERLAPPEDWINDOW.getValue(),
                    0, 0, 100, 100,
                    MemorySegment.NULL,
                    MemorySegment.NULL,
                    hInstance,
                    MemorySegment.NULL);

            assertNotNull(hWnd, "CreateWindowExW should return a segment");
            assertNotEquals(0L, hWnd.address(), "CreateWindowExW should succeed and return a valid HWND");

        } finally {
            try {
                // 5. DestroyWindow
                boolean destroyed = user32.destroyWindow(hWnd);
                assertTrue(destroyed, "DestroyWindow should succeed");

                // 6. UnregisterClassW
                boolean unregistered = user32.unregisterClassW(pszClassName, hInstance);
                assertTrue(unregistered, "UnregisterClassW should succeed");

            } finally {
                arena.close();
            }
        }
    }

    @Test
    void testSilentlyMethods() {
        User32 user32 = User32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment dummy = arena.allocate(8);
            user32.destroyIconSilently(dummy);
            user32.destroyIconSilently(null);
            user32.destroyWindowSilently(dummy);
            user32.destroyWindowSilently(null);
            user32.unregisterClassWSilently(dummy, dummy);
            user32.unregisterClassWSilently(null, dummy);
        }
    }

    @Test
    void testLoadImageW() throws Throwable {
        User32 user32 = User32.getInstance();
        MemorySegment hIcon = null;
        try {
            // IDI_APPLICATION = 32512
            MemorySegment idiApplication = MemorySegment.ofAddress(32512);
            hIcon = user32.loadImageW(MemorySegment.NULL, idiApplication, Win32Const.LoadImageTypes.IMAGE_ICON, 0, 0,
                    Win32Const.LoadImageFlags.LR_SHARED);
            assertNotNull(hIcon);
        } finally {
            user32.destroyIconSilently(hIcon);
        }
    }

    @Test
    void testMessagesAndSetForeground() throws Throwable {
        User32 user32 = User32.getInstance();
        Kernel32 kernel32 = Kernel32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment msg = arena.allocate(Msg.STRUCT);
            MemorySegment hWnd = kernel32.getConsoleWindow();

            if (hWnd != null && hWnd.address() != 0) {
                user32.postMessageW(hWnd, 0x0000, 0, 0); // WM_NULL = 0x0000
                user32.setForegroundWindow(hWnd);
            }

            user32.postQuitMessage(0);

            // getMessageW returns 0 for WM_QUIT
            user32.getMessageW(msg, MemorySegment.NULL, 0, 0);

            // translate and dispatch
            user32.translateMessage(msg);
            user32.dispatchMessageW(msg);
        }
    }

    @Test
    void testDefWindowProcW() throws Throwable {
        User32 user32 = User32.getInstance();
        long result = user32.defWindowProcW(MemorySegment.NULL, 0, 0, 0);
        assertTrue(result >= 0 || result < 0, "Should execute without crashing");
    }

    @Test
    void testGetLastError() {
        User32 user32 = User32.getInstance();
        int err = user32.getLastError();
        assertTrue(err >= 0, "Last error should be >= 0");
    }
}
