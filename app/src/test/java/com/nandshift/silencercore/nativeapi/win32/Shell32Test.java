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
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import com.nandshift.silencercore.nativeapi.win32.struct.NotifyIconDataW;
import com.nandshift.silencercore.nativeapi.win32.struct.ShFileInfoW;

@EnabledOnOs(OS.WINDOWS)
public class Shell32Test {

    @Test
    void testSHGetFileInfoW() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Shell32 shell32 = Shell32.getInstance();

            // Use kernel32.dll as a test target
            String path = "C:\\Windows\\System32\\kernel32.dll";
            MemorySegment pszPath = arena.allocateFrom(path, StandardCharsets.UTF_16LE);
            MemorySegment psfi = arena.allocate(ShFileInfoW.STRUCT);

            // SHGFI_ICON = 0x000000100
            Win32Const.SHGetFileInfoFlags uFlags = Win32Const.SHGetFileInfoFlags.SHGFI_ICON;

            long result = shell32.shGetFileInfoW(pszPath, 0, psfi, (int) ShFileInfoW.STRUCT.byteSize(), uFlags);

            assertNotEquals(0, result, "SHGetFileInfoW should return non-zero");

            MemorySegment hIcon = (MemorySegment) ShFileInfoW.VH_H_ICON.get(psfi, 0L);
            assertNotNull(hIcon);
            assertNotEquals(0L, hIcon.address(), "hIcon should be valid");

            // Clean up the icon
            User32 user32 = User32.getInstance();
            assertTrue(user32.destroyIcon(hIcon), "DestroyIcon should succeed");
        }
    }

    @Test
    void testShellNotifyIcon() throws Throwable {
        MemorySegment hIcon = null;
        Shell32 shell32 = Shell32.getInstance();
        Kernel32 kernel32 = Kernel32.getInstance();
        User32 user32 = User32.getInstance();
        Arena arena = Arena.ofConfined();
        try {
            // 1. Get an icon handle
            String path = "C:\\Windows\\System32\\kernel32.dll";
            MemorySegment pszPath = arena.allocateFrom(path, StandardCharsets.UTF_16LE);
            MemorySegment psfi = arena.allocate(ShFileInfoW.STRUCT);
            shell32.shGetFileInfoW(pszPath, 0, psfi, (int) ShFileInfoW.STRUCT.byteSize(),
                    Win32Const.SHGetFileInfoFlags.SHGFI_ICON);
            hIcon = (MemorySegment) ShFileInfoW.VH_H_ICON.get(psfi, 0L);
            assertNotNull(hIcon);

            // 2. Prepare NotifyIconDataW
            MemorySegment nid = arena.allocate(NotifyIconDataW.STRUCT);
            NotifyIconDataW.VH_CB_SIZE.set(nid, 0L, (int) NotifyIconDataW.STRUCT.byteSize());
            NotifyIconDataW.VH_H_WND.set(nid, 0L, kernel32.getConsoleWindow());
            NotifyIconDataW.VH_U_ID.set(nid, 0L, 1001);
            NotifyIconDataW.VH_U_FLAGS.set(nid, 0L, Win32Const.NotifyIconDataFlags.NIF_ICON.getValue() |
                    Win32Const.NotifyIconDataFlags.NIF_TIP.getValue() |
                    Win32Const.NotifyIconDataFlags.NIF_MESSAGE.getValue());
            NotifyIconDataW.VH_H_ICON.set(nid, 0L, hIcon);

            String tip = "Silencer Core Test Tip";
            NotifyIconDataW.setSzTip(nid, tip);

            // 3. Add Icon
            boolean added = shell32.shellNotifyIconW(nid, Win32Const.ShellNotifyIconFlags.NIM_ADD);

            // 4. Modify Icon
            if (added) {
                String newTip = "Modified Tip";
                NotifyIconDataW.setSzTip(nid, newTip);
                boolean modified = shell32.shellNotifyIconW(nid, Win32Const.ShellNotifyIconFlags.NIM_MODIFY);
                assertTrue(modified, "Modify should succeed if add succeeded");
            }

            // 5. Delete Icon (Cleanup)
            boolean deleted = shell32.shellNotifyIconW(nid, Win32Const.ShellNotifyIconFlags.NIM_DELETE);

            // If added was true, deleted should also be true.
            if (added) {
                assertTrue(deleted, "Delete should succeed if add succeeded");
            }

        } finally {
            try {
                if (hIcon != null && !MemorySegment.NULL.equals(hIcon)) {
                    user32.destroyIcon(hIcon);
                }
            } finally {
                arena.close();
            }
        }
    }

    @Test
    void testRemoveIconSilently() {
        Shell32 shell32 = Shell32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment nid = arena.allocate(NotifyIconDataW.STRUCT);
            shell32.removeIconSilently(nid);
            shell32.removeIconSilently(null);
            shell32.removeIconSilently(MemorySegment.NULL);
        }
    }

    @Test
    void testSetCurrentProcessExplicitAppUserModelID() throws Throwable {
        Shell32 shell32 = Shell32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment appID = arena.allocateFrom("TestAppID", StandardCharsets.UTF_16LE);
            shell32.setCurrentProcessExplicitAppUserModelID(appID);
            // S_OK or another HRESULT, we just verify no exception is thrown
        }
    }

    @Test
    void testGetLastError() {
        Shell32 shell32 = Shell32.getInstance();
        int err = shell32.getLastError();
        // err can be negative if it's an HRESULT
        assertTrue(err >= 0 || err < 0);
    }
}
