/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <p>
 *  User32.dll Wrapper
 * </p>
 */
public class User32 {

    private static final Logger LOGGER = LoggerFactory.getLogger(User32.class);
    private static final SymbolLookup LIB = NativeLoader.loadInGlobalArena("user32");
    private static final ThreadLocal<Integer> LAST_ERROR = ThreadLocal.withInitial(() -> 0);

    /**
     * <p>
     *  BOOL GetIconInfo(
     *      [in]  HICON     hIcon,
     *      [out] PICONINFO piconinfo
     *  ); 
     * </p>
     */
    private static final MethodHandle HL_GET_ICON_INFO = NativeLoader.downcallWithCapture(LIB, "GetIconInfo",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    /**
     * <p>
     *  BOOL DestroyIcon(
     *      [in] HICON hIcon
     *  );
     * </p>
     */
    private static final MethodHandle HL_DESTROY_ICON = NativeLoader.downcallWithCapture(LIB, "DestroyIcon",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    /**
     * <p>
     *  ATOM RegisterClassExW(
     *      [in] const WNDCLASSEXW *unnamedParam1
     *  );
     * </p>
     */
    private static final MethodHandle HL_REGISTER_CLASS_EX_W = NativeLoader.downcallWithCapture(LIB,
            "RegisterClassExW", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    /**
     * <p>
     *   HWND CreateWindowExW(
     *      [in]           DWORD     dwExStyle,
     *      [in, optional] LPCWSTR   lpClassName,
     *      [in, optional] LPCWSTR   lpWindowName,
     *      [in]           DWORD     dwStyle,
     *      [in]           int       X,
     *      [in]           int       Y,
     *      [in]           int       nWidth,
     *      [in]           int       nHeight,
     *      [in, optional] HWND      hWndParent,
     *      [in, optional] HMENU     hMenu,
     *      [in, optional] HINSTANCE hInstance,
     *      [in, optional] LPVOID    lpParam
     *   );
     * </p>
     */
    private static final MethodHandle HL_CREATE_WINDOW_EX_W = NativeLoader.downcallWithCapture(LIB,
            "CreateWindowExW", FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    /**
     * <p>
     *  BOOL DestroyWindow(
     *      [in] HWND hWnd
     *  );
     * </p>
     */
    private static final MethodHandle HL_DESTROY_WINDOW = NativeLoader.downcallWithCapture(LIB, "DestroyWindow",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    /**
     * <p>
     *  LRESULT DefWindowProcW(
     *      [in] HWND   hWnd,
     *      [in] UINT   Msg,
     *      [in] WPARAM wParam,
     *      [in] LPARAM lParam
     *  );
     * </p>
     */
    private static final MethodHandle HL_DEF_WINDOW_PROC_W = NativeLoader.downcall(LIB, "DefWindowProcW",
            FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));

    /**
     * <p>
     *  BOOL UnregisterClassW(
     *      [in]           LPCWSTR   lpClassName,
     *      [in, optional] HINSTANCE hInstance
     *  );
     * </p>
     */
    private static final MethodHandle HL_UNREGISTER_CLASS_W = NativeLoader.downcallWithCapture(LIB, "UnregisterClassW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    /**
     * <p>
     *  HANDLE LoadImageW(
     *      [in, optional] HINSTANCE hInst,
     *      [in]           LPCWSTR   name,
     *      [in]           UINT      type,
     *      [in]           int       cx,
     *      [in]           int       cy,
     *      [in]           UINT      fuLoad
     *  ); 
     * </p>
     */
    private static final MethodHandle HL_LOAD_IMAGE_W = NativeLoader.downcallWithCapture(LIB, "LoadImageW",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));

    /**
     * <p>
     *  BOOL GetMessageW(
     *     [out]          LPMSG lpMsg,
     *     [in, optional] HWND  hWnd,
     *     [in]           UINT  wMsgFilterMin,
     *     [in]           UINT  wMsgFilterMax
     *   );
     * </p> 
     */
    private static final MethodHandle HL_GET_MESSAGE_W = NativeLoader.downcallWithCapture(LIB, "GetMessageW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));

    /**
     * <p>
     *   BOOL TranslateMessage(
     *      [in] const MSG *lpMsg
     *   );
     * </p>
     */
    private static final MethodHandle HL_TRANSLATE_MESSAGE = NativeLoader.downcallWithCapture(LIB, "TranslateMessage",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    /**
     * <p>
     *   LRESULT DispatchMessageW(
     *      [in] const MSG *lpMsg
     *   );
     * </p>
     * 
     */
    private static final MethodHandle HL_DISPATCH_MESSAGE_W = NativeLoader.downcallWithCapture(LIB, "DispatchMessageW",
            FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));

    /**
     * <p>
     *  VOID PostQuitMessage(
     *      [in] int nExitCode
     *  );
     * </p>
     */
    private static final MethodHandle HL_POST_QUIT_MESSAGE = NativeLoader.downcall(LIB, "PostQuitMessage",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT));

    /**
     * <p>
     *  BOOL PostMessageW(
     *      [in, optional] HWND   hWnd,
     *      [in]           UINT   Msg,
     *      [in]           WPARAM wParam,
     *      [in]           LPARAM lParam
     *  ); 
     * </p>
     */
    private static final MethodHandle HL_POST_MESSAGE_W = NativeLoader.downcallWithCapture(LIB, "PostMessageW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));

    /**
     * <p>
     *  BOOL SetForegroundWindow(
     *      [in] HWND hWnd
     *  ); 
     * </p>
     */
    private static final MethodHandle HL_SET_FOREGROUND_WINDOW = NativeLoader.downcall(LIB,
            "SetForegroundWindow", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    /**
     * <p>
     *  UINT RegisterWindowMessageW(
     *     [in] LPCWSTR lpString
     *  );
     * </p>
     */
    private static final MethodHandle HL_REGISTER_WINDOW_MESSAGE_W = NativeLoader.downcallWithCapture(LIB,
            "RegisterWindowMessageW", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    /**
     * <p>
     *   HWND FindWindowW(
     *      [in, optional] LPCWSTR lpClassName,
     *      [in, optional] LPCWSTR lpWindowName
     *  );
     * </p>
     */
    private static final MethodHandle HL_FIND_WINDOW_W = NativeLoader.downcall(LIB, "FindWindowW",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    private static final User32 INSTANCE = new User32();

    public static User32 getInstance() {
        return INSTANCE;
    }

    private User32() {
    }

    /**
     * <p>
     *  GetLastError<br>
     *  Returns the last error captured by a native call in this thread.
     * </p>
     *  
     * @return 
     * @throws Throwable
     */
    public int getLastError() {
        return LAST_ERROR.get();
    }

    /**
     * User32 GetIconInfo
     * 
     * @param hIcon
     * @param piconinfo
     * @return
     * @throws Throwable
     */
    public boolean getIconInfo(MemorySegment hIcon, MemorySegment piconinfo) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "getIconInfo");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_GET_ICON_INFO.invokeExact(capturedState, hIcon, piconinfo);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * User32 DestroyIcon
     * 
     * @param hIcon
     * @return
     * @throws Throwable
     */
    public boolean destroyIcon(MemorySegment hIcon) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "destroyIcon");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_DESTROY_ICON.invokeExact(capturedState, hIcon);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Helper method for User32 DestroyIcon
     * 
     * @param hIcon
     */
    public void destroyIconSilently(MemorySegment hIcon) {
        try {
            if (hIcon != null && !MemorySegment.NULL.equals(hIcon))
                destroyIcon(hIcon);
        } catch (Throwable e) {
            LOGGER.error("DestroyIcon failed. errorCode: {}", getLastError(), e);
        }
    }

    /**
     * User32 RegisterClassExW
     * 
     * @param wndclass
     * @return
     * @throws Throwable
     */
    public int registerClassExW(MemorySegment wndclass) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "registerClassExW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_REGISTER_CLASS_EX_W.invokeExact(capturedState, wndclass);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * User32 CreateWindowExW
     * 
     * @param dwExStyle see {@link Win32Const.ExtendedWindowStyles}
     * @param lpClassName
     * @param lpWindowName
     * @param dwStyle see {@link Win32Const.WindowStyles}
     * @param X
     * @param Y
     * @param nWidth
     * @param nHeight
     * @param hWndParent
     * @param hMenu
     * @param hInstance
     * @param lpParam
     * @return
     * @throws Throwable
     */
    public MemorySegment createWindowExW(int dwExStyle, MemorySegment lpClassName, MemorySegment lpWindowName,
            int dwStyle, int X, int Y, int nWidth, int nHeight, MemorySegment hWndParent, MemorySegment hMenu,
            MemorySegment hInstance, MemorySegment lpParam) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "createWindowExW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        MemorySegment result = (MemorySegment) HL_CREATE_WINDOW_EX_W.invokeExact(capturedState, dwExStyle,
                lpClassName, lpWindowName, dwStyle, X, Y, nWidth, nHeight, hWndParent, hMenu, hInstance, lpParam);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * User32 DestroyWindow
     * 
     * @param hWnd
     * @return true if success
     * @throws Throwable
     */
    public boolean destroyWindow(MemorySegment hWnd) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "destroyWindow");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_DESTROY_WINDOW.invokeExact(capturedState, hWnd);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Helper method for User32 DestroyWindow
     * 
     * @param hWnd
     */
    public void destroyWindowSilently(MemorySegment hWnd) {
        try {
            if (hWnd != null && !MemorySegment.NULL.equals(hWnd))
                destroyWindow(hWnd);
        } catch (Throwable e) {
            LOGGER.error("DestroyWindow failed. errorCode: {}", getLastError(), e);
        }
    }

    /**
     * User32 DefWindowProcW
     * 
     * @param hWnd
     * @param Msg
     * @param wParam
     * @param lParam
     * @return
     * @throws Throwable
     */
    public long defWindowProcW(MemorySegment hWnd, int Msg, long wParam, long lParam) throws Throwable {
        LOGGER.trace("Invoking the method: {}", "defWindowProcW");
        return (long) HL_DEF_WINDOW_PROC_W.invokeExact(hWnd, Msg, wParam, lParam);
    }

    /**
     * User32 UnregisterClassW
     * 
     * @param lpClassName
     * @param hInstance
     * @return
     * @throws Throwable
     */
    public boolean unregisterClassW(MemorySegment lpClassName, MemorySegment hInstance) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "unregisterClassW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_UNREGISTER_CLASS_W.invokeExact(capturedState, lpClassName, hInstance);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Helper method for User32 UnregisterClassW
     * 
     * @param lpClassName
     * @param hInstance
     */
    public void unregisterClassWSilently(MemorySegment lpClassName, MemorySegment hInstance) {
        try {
            if (lpClassName != null && !MemorySegment.NULL.equals(lpClassName) && hInstance != null
                    && !MemorySegment.NULL.equals(hInstance))
                unregisterClassW(lpClassName, hInstance);
        } catch (Throwable e) {
            LOGGER.error("UnregisterClassW failed. errorCode: {}", getLastError(), e);
        }
    }

    /**
     * User32 LoadImageW
     * 
     * @param hInst
     * @param name
     * @param type
     * @param cx
     * @param cy
     * @param fuLoad
     * @return
     * @throws Throwable
     */
    public MemorySegment loadImageW(MemorySegment hInst, MemorySegment name, Win32Const.LoadImageTypes type, int cx,
            int cy, Win32Const.LoadImageFlags... fuLoad)
            throws Throwable {
        LOGGER.debug("Invoking the method: {}", "loadImageW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int flags = 0;
        for (Win32Const.LoadImageFlags flag : fuLoad) {
            flags |= flag.getValue();
        }
        MemorySegment result = (MemorySegment) HL_LOAD_IMAGE_W.invokeExact(capturedState, hInst, name, type.getValue(),
                cx, cy,
                flags);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * User32 GetMessageW
     *  
     * @param lpMsg
     * @param hWnd
     * @param wMsgFilterMin
     * @param wMsgFilterMax
     * @return nonzero if the function retrieves a message other than WM_QUIT, zero if retrieves WM_QUIT, -1 if error
     * @throws Throwable
     */
    public int getMessageW(MemorySegment lpMsg, MemorySegment hWnd, int wMsgFilterMin, int wMsgFilterMax)
            throws Throwable {
        LOGGER.trace("Invoking the method: {}", "getMessage");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_GET_MESSAGE_W.invokeExact(capturedState, lpMsg, hWnd, wMsgFilterMin, wMsgFilterMax);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * User32 TranslateMessage
     * 
     * @param lpMsg
     * @return
     * @throws Throwable
     */
    public boolean translateMessage(MemorySegment lpMsg) throws Throwable {
        LOGGER.trace("Invoking the method: {}", "translateMessage");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_TRANSLATE_MESSAGE.invokeExact(capturedState, lpMsg);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * User32 DispatchMessageW
     * 
     * @param lpMsg
     * @return
     * @throws Throwable
     */
    public long dispatchMessageW(MemorySegment lpMsg) throws Throwable {
        LOGGER.trace("Invoking the method: {}", "dispatchMessageW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        long result = (long) HL_DISPATCH_MESSAGE_W.invokeExact(capturedState, lpMsg);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * User32 PostQuitMessage
     * 
     * @param nExitCode
     * @throws Throwable
     */
    public void postQuitMessage(int nExitCode) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "postQuitMessage");
        HL_POST_QUIT_MESSAGE.invokeExact(nExitCode);
    }

    /**
     * User32 PostMessageW
     * 
     * @param hWnd
     * @param Msg
     * @param wParam
     * @param lParam
     * @return
     * @throws Throwable
     */
    public boolean postMessageW(MemorySegment hWnd, int Msg, long wParam, long lParam) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "postMessageW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_POST_MESSAGE_W.invokeExact(capturedState, hWnd, Msg, wParam, lParam);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * User32 SetForegroundWindow
     * 
     * @param hWnd
     * @return
     * @throws Throwable
     */
    public boolean setForegroundWindow(MemorySegment hWnd) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "setForegroundWindow");
        int result = (int) HL_SET_FOREGROUND_WINDOW.invokeExact(hWnd);
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * User32 RegisterWindowMessageW
     * 
     * @param lpString
     * @return
     * @throws Throwable
     */
    public int registerWindowMessageW(MemorySegment lpString) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "registerWindowMessageW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_REGISTER_WINDOW_MESSAGE_W.invokeExact(capturedState, lpString);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * User32 FindWindowW
     *  
     * @param lpClassName
     * @param lpWindowName
     * @return
     * @throws Throwable
     */
    public MemorySegment findWindowW(MemorySegment lpClassName, MemorySegment lpWindowName) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "findWindowW");
        MemorySegment result = (MemorySegment) HL_FIND_WINDOW_W.invokeExact(lpClassName, lpWindowName);
        return result;
    }
}
