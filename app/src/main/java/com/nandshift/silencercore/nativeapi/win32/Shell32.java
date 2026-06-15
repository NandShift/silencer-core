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
 *  Shell32.dll Wrapper
 * </p>
 */
public class Shell32 {

    private static final Logger LOGGER = LoggerFactory.getLogger(Shell32.class);
    private static final SymbolLookup LIB = NativeLoader.loadInGlobalArena("shell32");
    private static final ThreadLocal<Integer> LAST_ERROR = ThreadLocal.withInitial(() -> 0);

    /**
     * <p>
     *  DWORD_PTR SHGetFileInfoW(
     *      [in]      LPCWSTR     pszPath,
     *                DWORD       dwFileAttributes,
     *      [in, out] SHFILEINFOW *psfi,
     *                UINT        cbFileInfo,
     *                UINT        uFlags
     *  ); 
     * </p>
     */
    private static final MethodHandle HL_SH_GET_FILE_INFO = NativeLoader.downcallWithCapture(LIB, "SHGetFileInfoW",
            FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));

    /**
     * <p>
     *  BOOL Shell_NotifyIconW(
     *      [in] DWORD            dwMessage,
     *      [in] PNOTIFYICONDATAW lpData
     *  );
     * </p>
     */
    private static final MethodHandle HL_SHELL_NOTIFY_ICON_W = NativeLoader.downcallWithCapture(LIB,
            "Shell_NotifyIconW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    /**
     * <p>
     *  SHSTDAPI SetCurrentProcessExplicitAppUserModelID(
     *      [in] PCWSTR AppID
     *  );
     * </p>
     */
    private static final MethodHandle HL_SET_CURRENT_PROCESS_EXPLICIT_APP_USER_MODEL_ID = NativeLoader.downcall(LIB,
            "SetCurrentProcessExplicitAppUserModelID",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    private static final Shell32 INSTANCE = new Shell32();

    public static Shell32 getInstance() {
        return INSTANCE;
    }

    private Shell32() {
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
     * Shell32 SHGetFileInfoW
     * 
     * @param pszPath
     * @param dwFileAttributes
     * @param psfi
     * @param cbFileInfo
     * @param uFlags
     * @return
     * @throws Throwable
     */
    public long shGetFileInfo(MemorySegment pszPath, int dwFileAttributes, MemorySegment psfi, int cbFileInfo,
            Win32Const.SHGetFileInfoFlags... uFlags) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "shGetFileInfo");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int flags = 0;
        for (Win32Const.SHGetFileInfoFlags flag : uFlags) {
            flags |= flag.getValue();
        }
        long result = (long) HL_SH_GET_FILE_INFO.invokeExact(capturedState, pszPath, dwFileAttributes, psfi, cbFileInfo,
                flags);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * Shell32 Shell_NotifyIconW
     * 
     * @param lpData
     * @param dwMessage
     * @return true if success
     * @throws Throwable
     */
    public boolean shellNotifyIcon(MemorySegment lpData, Win32Const.ShellNotifyIconFlags... dwMessage) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "shellNotifyIcon");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int flags = 0;
        for (Win32Const.ShellNotifyIconFlags flag : dwMessage) {
            flags |= flag.getValue();
        }
        int result = (int) HL_SHELL_NOTIFY_ICON_W.invokeExact(capturedState, flags, lpData);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Helper method for Shell32 Shell_NotifyIconW (NIM_DELETE)
     * 
     * @param nid
     */
    public void removeIconSilently(MemorySegment nid) {
        try {
            if (nid != null && !MemorySegment.NULL.equals(nid))
                shellNotifyIcon(nid, Win32Const.ShellNotifyIconFlags.NIM_DELETE);
        } catch (Throwable e) {
            LOGGER.error("ShellNotifyIcon (NIM_DELETE) failed. errorCode: {}", getLastError(), e);
        }
    }

    /**
     * Shell32 SetCurrentProcessExplicitAppUserModelID
     * 
     * @param AppID
     * @return
     * @throws Throwable
     */
    public int setCurrentProcessExplicitAppUserModelID(MemorySegment AppID) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "setCurrentProcessExplicitAppUserModelID");
        return (int) HL_SET_CURRENT_PROCESS_EXPLICIT_APP_USER_MODEL_ID.invokeExact(AppID);
    }
}
