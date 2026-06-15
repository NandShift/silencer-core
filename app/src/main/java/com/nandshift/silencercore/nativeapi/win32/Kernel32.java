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
 *  Kernel32.dll Wrapper
 * </p>
 */
public final class Kernel32 {
    private static final Logger LOGGER = LoggerFactory.getLogger(Kernel32.class);

    private static final SymbolLookup LIB = NativeLoader.loadInGlobalArena("kernel32");
    private static final ThreadLocal<Integer> LAST_ERROR = ThreadLocal.withInitial(() -> 0);

    /**
     * <p>
     *  HANDLE OpenProcess (
     *      [in] DWORD dwDesiredAccess,
     *      [in] BOOL  bInheritHandle,
     *      [in] DWORD dwProcessId
     *  );
     * </p>
     */
    private static final MethodHandle HL_OPEN_PROCESS = NativeLoader.downcallWithCapture(LIB, "OpenProcess",
            FunctionDescriptor.of(ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));

    /**
     * <p>
     *  BOOL GetExitCodeProcess (
     *      [in]  HANDLE  hProcess,
     *      [out] LPDWORD lpExitCode
     *  );
     * </p>
     */
    private static final MethodHandle HL_GET_EXIT_CODE_PROCESS = NativeLoader.downcallWithCapture(LIB,
            "GetExitCodeProcess",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    /**
     * <p>
     *  BOOL CloseHandle (
     *      [in] HANDLE hObject
     *  );
     * </p>
     */
    private static final MethodHandle HL_CLOSE_HANDLE = NativeLoader.downcallWithCapture(LIB, "CloseHandle",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    /**
     * <p>
     *  DWORD GetCurrentProcessId (void)
     * </p>
     */
    private static final MethodHandle HL_GET_CURRENT_PROCESS_ID = NativeLoader.downcallWithCapture(LIB, "GetCurrentProcessId",
            FunctionDescriptor.of(ValueLayout.JAVA_INT));
    /**
     * <p>
     *  BOOL ReadProcessMemory(
     *      [in]  HANDLE  hProcess,
     *      [in]  LPCVOID lpBaseAddress,
     *      [out] LPVOID  lpBuffer,
     *      [in]  SIZE_T  nSize,
     *      [out] SIZE_T  *lpNumberOfBytesRead
     *  );
     * </p>
     */
    private static final MethodHandle HL_READ_PROCESS_MEMORY = NativeLoader.downcallWithCapture(LIB,
            "ReadProcessMemory",
            FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS));

    /**
     * <p>
     *  ULONGLONG  GetTickCount64(void)
     * </p>
     */
    private static final MethodHandle HL_GET_TICK_COUNT_64 = NativeLoader.downcall(LIB, "GetTickCount64",
            FunctionDescriptor.of(ValueLayout.JAVA_LONG));

    /**
     * <p>
     *  HANDLE CreateToolhelp32Snapshot(
     *      [in] DWORD dwFlags,
     *      [in] DWORD th32ProcessID
     *  );
     * </p>
     */
    private static final MethodHandle HL_CREATE_TOOL_HELP_32_SNAPSHOT = NativeLoader.downcallWithCapture(LIB,
            "CreateToolhelp32Snapshot",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));

    /**
     * <p>
     *  BOOL Process32FirstW(
     *      [in]      HANDLE            hSnapshot,
     *      [in, out] LPPROCESSENTRY32W lppe
     *  );
     * </p>
     */
    private static final MethodHandle HL_PROCESS_32_FIRST_W = NativeLoader.downcallWithCapture(LIB, "Process32FirstW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    /**
     * <p>
     *  BOOL Process32NextW(
     *      [in]  HANDLE            hSnapshot,
     *      [out] LPPROCESSENTRY32W lppe
     *  );
     * </p>
     */
    private static final MethodHandle HL_PROCESS_32_NEXT_W = NativeLoader.downcallWithCapture(LIB, "Process32NextW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    /**
     * <p>
     *  BOOL GetProcessTimes(
     *      [in]  HANDLE     hProcess,
     *      [out] LPFILETIME lpCreationTime,
     *      [out] LPFILETIME lpExitTime,
     *      [out] LPFILETIME lpKernelTime,
     *      [out] LPFILETIME lpUserTime
     *  );
     * </p>
     */
    private static final MethodHandle HL_GET_PROCESS_TIMES = NativeLoader.downcallWithCapture(LIB, "GetProcessTimes",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    /**
     * <p>
     *  BOOL QueryFullProcessImageNameW(
     *      [in]      HANDLE hProcess,
     *      [in]      DWORD  dwFlags,
     *      [out]     LPWSTR lpExeName,
     *      [in, out] PDWORD lpdwSize
     *  );
     * </p>
     */
    private static final MethodHandle HL_QUERY_FULL_PROCESS_IMAGE_NAME_W = NativeLoader.downcallWithCapture(LIB,
            "QueryFullProcessImageNameW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS));
    /**
     * <p>
     *  BOOL IsProcessCritical(
     *      [in]  HANDLE hProcess,
     *      [out] PBOOL  Critical
     *  );
     * </p>
     */
    private static final MethodHandle HL_IS_PROCESS_CRITICAL = NativeLoader.downcallWithCapture(LIB,
            "IsProcessCritical",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    /**
     * <p>
     *  HWND WINAPI GetConsoleWindow(void);
     * </p>
     */
    private static final MethodHandle HL_GET_CONSOLE_WINDOW = NativeLoader.downcallWithCapture(LIB, "GetConsoleWindow",
            FunctionDescriptor.of(ValueLayout.ADDRESS));

    /**
     * <p>
     *  HMODULE GetModuleHandleW(
     *      [in, optional] LPCWSTR lpModuleName
     *  );
     * </p>
     */
    private static final MethodHandle HL_GET_MODULE_HANDLE_W = NativeLoader.downcallWithCapture(LIB,
            "GetModuleHandleW", FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    /**
     * <p>
     *  BOOL GetSystemTimes(
     *      [out, optional] PFILETIME lpIdleTime,
     *      [out, optional] PFILETIME lpKernelTime,
     *      [out, optional] PFILETIME lpUserTime
     *  );
     * </p>
     */
    private static final MethodHandle HL_GET_SYSTEM_TIMES = NativeLoader.downcallWithCapture(LIB,
            "GetSystemTimes",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    /**
     * <p>
     *  DWORD FormatMessageW(
     *      [in]           DWORD   dwFlags,
     *      [in, optional] LPCVOID lpSource,
     *      [in]           DWORD   dwMessageId,
     *      [in]           DWORD   dwLanguageId,
     *      [out]          LPWSTR  lpBuffer,
     *      [in]           DWORD   nSize,
     *      [in, optional] va_list *Arguments
     *  ); 
     * </p>
     */
    private static final MethodHandle HL_FORMAT_MESSAGE_W = NativeLoader.downcallWithCapture(LIB,
            "FormatMessageW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS));

    /**
     * <p>
     *  UINT GetSystemDirectoryW(
     *      [out] LPWSTR lpBuffer,
     *      [in]  UINT   uSize
     *  );
     * </p>
     */
    private static final MethodHandle HL_GET_SYSTEM_DIRECTORY_W = NativeLoader.downcallWithCapture(LIB,
            "GetSystemDirectoryW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

    /**
     * <p>
     *  UINT GetWindowsDirectoryW(
     *      [out] LPWSTR lpBuffer,
     *      [in]  UINT   uSize
     *  );
     * </p>
     */
    private static final MethodHandle HL_GET_WINDOWS_DIRECTORY_W = NativeLoader.downcallWithCapture(LIB,
            "GetWindowsDirectoryW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

    /**
     * <p>
     *  HANDLE CreateMutexW(
     *      [in, optional] LPSECURITY_ATTRIBUTES lpMutexAttributes,
     *      [in]           BOOL                  bInitialOwner,
     *      [in, optional] LPCWSTR               lpName
     *  );
     * </p>
     */
    private static final MethodHandle HL_CREATE_MUTEX_W = NativeLoader.downcallWithCapture(LIB,
            "CreateMutexW",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    private static final Kernel32 INSTANCE = new Kernel32();

    public static Kernel32 getInstance() {
        return INSTANCE;
    }

    private Kernel32() {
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
     * Kernel32 OpenProcess
     * 
     * @param dwDesiredAccess
     * @param bInheritHandle
     * @param dwProcessId
     * @return
     * @throws Throwable
     */
    public MemorySegment openProcess(Win32Const.ProcessAccess dwDesiredAccess, boolean bInheritHandle,
            int dwProcessId) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "OpenProcess");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        MemorySegment handle = (MemorySegment) HL_OPEN_PROCESS.invokeExact(capturedState,
                dwDesiredAccess.getValue(),
                bInheritHandle ? 1 : 0,
                dwProcessId);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return handle;
    }

    /**
     * Kernel32 OpenProcess
     * 
     * @param bInheritHandle
     * @param dwProcessId
     * @param dwDesiredAccess
     * @return
     * @throws Throwable
     */
    public MemorySegment openProcess(boolean bInheritHandle,
            int dwProcessId, Win32Const.ProcessAccess... dwDesiredAccess) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "OpenProcess");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int flags = 0;
        for (Win32Const.ProcessAccess access : dwDesiredAccess) {
            flags |= access.getValue();
        }
        MemorySegment handle = (MemorySegment) HL_OPEN_PROCESS.invokeExact(capturedState,
                flags,
                bInheritHandle ? 1 : 0,
                dwProcessId);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return handle;
    }

    /**
     * Kernel32 GetExitCodeProcess
     * 
     * @param hProcess
     * @param lpExitCode
     * @return true if success
     * @throws Throwable
     */
    public boolean getExitCodeProcess(MemorySegment hProcess, MemorySegment lpExitCode) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "GetExitCodeProcess");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_GET_EXIT_CODE_PROCESS.invokeExact(capturedState, hProcess, lpExitCode);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Kernel32 CloseHandle
     * 
     * @param hProcess
     * @return true if success
     * @throws Throwable
     */
    public boolean closeHandle(MemorySegment hProcess) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "CloseHandle");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_CLOSE_HANDLE.invokeExact(capturedState, hProcess);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Helper method for Kernel32 CloseHandle
     *
     * @param hProcess
     */
    public void closeHandleSilently(MemorySegment hProcess) {
        try {
            if (hProcess != null && !MemorySegment.NULL.equals(hProcess))
                closeHandle(hProcess);
        } catch (Throwable e) {
            LOGGER.error("CloseHandle failed. errorCode: {}", e, getLastError());
        }
    }

    /**
     * Kernel32 GetCurrentProcessId
     * 
     * @return
     * @throws Throwable
     */
    public int getCurrentProcessId() throws Throwable {
        LOGGER.debug("Invoking the method: {}", "GetCurrentProcessId");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_GET_CURRENT_PROCESS_ID.invokeExact(capturedState);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * Kernel32 ReadProcessMemory
     * 
     * @param localArena
     * @param hProcess
     * @param lpBaseAddress
     * @param lpBuffer
     * @param nSize
     * @param lpNumberOfBytesRead
     * @return true if success
     * @throws Throwable
     */
    public boolean readProcessMemory(MemorySegment hProcess, MemorySegment lpBaseAddress, MemorySegment lpBuffer,
            long nSize, MemorySegment lpNumberOfBytesRead) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "ReadProcessMemory");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_READ_PROCESS_MEMORY.invokeExact(capturedState, hProcess,
                lpBaseAddress,
                lpBuffer, nSize, lpNumberOfBytesRead);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Kernel32 GetTickCount64
     * 
     * @return
     * @throws Throwable
     */
    public long getTickCount64() throws Throwable {
        LOGGER.debug("Invoking the method: {}", "GetTickCount64");
        return (long) HL_GET_TICK_COUNT_64.invokeExact();
    }

    /**
     * Kernel32 CreateToolhelp32Snapshot
     *
     * @param dwFlags
     * @param th32ProcessID
     * @return
     * @throws Throwable
     */
    public MemorySegment createToolHelp32Snapshot(Win32Const.CreateToolHelp32SnapshotFlags dwFlags, int th32ProcessID)
            throws Throwable {
        LOGGER.debug("Invoking the method: {}", "CreateToolhelp32Snapshot");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        MemorySegment handle = (MemorySegment) HL_CREATE_TOOL_HELP_32_SNAPSHOT.invokeExact(capturedState,
                dwFlags.getValue(), th32ProcessID);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return handle;
    }

    /**
     * Kernel32 Process32FirstW
     *
     * @param hSnapshot
     * @param lppe
     * @return
     * @throws Throwable
     */
    public boolean process32FirstW(MemorySegment hSnapshot, MemorySegment lppe) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "Process32First");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_PROCESS_32_FIRST_W.invokeExact(capturedState, hSnapshot, lppe);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Kernel32 Process32NextW
     *
     * @param hSnapshot
     * @param lppe
     * @return
     * @throws Throwable
     */
    public boolean process32NextW(MemorySegment hSnapshot, MemorySegment lppe) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "Process32Next");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_PROCESS_32_NEXT_W.invokeExact(capturedState, hSnapshot, lppe);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Kernel32 GetProcessTimes
     * 
     * @param hProcess
     * @param lpCreationTime
     * @param lpExitTime
     * @param lpKernelTime
     * @param lpUserTime
     * @return
     * @throws Throwable
     */
    public boolean getProcessTimes(MemorySegment hProcess, MemorySegment lpCreationTime, MemorySegment lpExitTime,
            MemorySegment lpKernelTime, MemorySegment lpUserTime) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "GetProcessTimes");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_GET_PROCESS_TIMES.invokeExact(capturedState, hProcess, lpCreationTime, lpExitTime,
                lpKernelTime,
                lpUserTime);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Kernel32 QueryFullProcessImageNameW
     *
     * @param hProcess
     * @param dwFlags
     * @param lpExeName
     * @param lpdwSize
     * @return
     * @throws Throwable
     */
    public boolean queryFullProcessImageNameW(MemorySegment hProcess, int dwFlags, MemorySegment lpExeName,
            MemorySegment lpdwSize) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "QueryFullProcessImageNameW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_QUERY_FULL_PROCESS_IMAGE_NAME_W.invokeExact(capturedState, hProcess, dwFlags,
                lpExeName,
                lpdwSize);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Kernel32 IsProcessCritical
     * 
     * @param hProcess
     * @param Critical
     * @return
     * @throws Throwable
     */
    public boolean isProcessCritical(MemorySegment hProcess, MemorySegment Critical) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "IsProcessCritical");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_IS_PROCESS_CRITICAL.invokeExact(capturedState, hProcess, Critical);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Kernel32 GetConsoleWindow
     * 
     * @return
     * @throws Throwable
     */
    public MemorySegment getConsoleWindow() throws Throwable {
        LOGGER.debug("Invoking the method: {}", "GetConsoleWindow");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        MemorySegment result = (MemorySegment) HL_GET_CONSOLE_WINDOW.invokeExact(capturedState);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * Kernel32 GetModuleHandleW
     * 
     * @param lpModuleName
     * @return
     * @throws Throwable
     */
    public MemorySegment getModuleHandleW(MemorySegment lpModuleName) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "GetModuleHandleW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        MemorySegment result = (MemorySegment) HL_GET_MODULE_HANDLE_W.invokeExact(capturedState, lpModuleName);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * Kernel32 GetSystemTimes
     * 
     * @param lpIdleTime
     * @param lpKernelTime
     * @param lpUserTime
     * @return true if success
     * @throws Throwable
     */
    public boolean getSystemTimes(MemorySegment lpIdleTime, MemorySegment lpKernelTime, MemorySegment lpUserTime)
            throws Throwable {
        LOGGER.debug("Invoking the method: {}", "GetSystemTimes");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_GET_SYSTEM_TIMES.invokeExact(capturedState, lpIdleTime, lpKernelTime, lpUserTime);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Kernel32 FormatMessageW
     *
     * @param dwFlags
     * @param lpSource
     * @param dwMessageId
     * @param dwLanguageId
     * @param lpBuffer
     * @param nSize
     * @param Arguments
     * @return
     * @throws Throwable
     */
    public int formatMessageW(int dwFlags, MemorySegment lpSource, int dwMessageId, int dwLanguageId,
            MemorySegment lpBuffer, int nSize, MemorySegment Arguments) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "FormatMessageW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_FORMAT_MESSAGE_W.invokeExact(capturedState, dwFlags, lpSource, dwMessageId, dwLanguageId,
                lpBuffer, nSize,
                Arguments);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }
    /**
     * Kernel32 GetSystemDirectoryW
     *
     * @param lpBuffer
     * @param uSize
     * @return
     * @throws Throwable
     */
    public int getSystemDirectoryW(MemorySegment lpBuffer, int uSize) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "GetSystemDirectoryW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_GET_SYSTEM_DIRECTORY_W.invokeExact(capturedState, lpBuffer, uSize);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * Kernel32 GetWindowsDirectoryW
     *
     * @param lpBuffer
     * @param uSize
     * @return
     * @throws Throwable
     */
    public int getWindowsDirectoryW(MemorySegment lpBuffer, int uSize) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "GetWindowsDirectoryW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_GET_WINDOWS_DIRECTORY_W.invokeExact(capturedState, lpBuffer, uSize);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * Kernel32 CreateMutexW
     * 
     * @param lpMutexAttributes
     * @param bInitialOwner
     * @param lpName
     * @return
     * @throws Throwable
     */
    public MemorySegment createMutexW(MemorySegment lpMutexAttributes, boolean bInitialOwner, MemorySegment lpName) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "CreateMutexW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        MemorySegment handle = (MemorySegment) HL_CREATE_MUTEX_W.invokeExact(capturedState, lpMutexAttributes,
                bInitialOwner ? Win32Const.C_BOOL_TRUE : Win32Const.C_BOOL_FALSE,
                lpName);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return handle;
    }
}
