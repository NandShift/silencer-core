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
 *  Ntdll.dll Wrapper
 * </p> 
 */
public final class Ntdll {

    private static final Logger LOGGER = LoggerFactory.getLogger(Ntdll.class);
    private static final SymbolLookup LIB = NativeLoader.loadInGlobalArena("ntdll");
    private static final ThreadLocal<Integer> LAST_ERROR = ThreadLocal.withInitial(() -> 0);

    private static final MethodHandle HL_NT_SUSPEND_PROCESS = NativeLoader.downcallWithCapture(LIB, "NtSuspendProcess",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    private static final MethodHandle HL_NT_RESUME_PROCESS = NativeLoader.downcallWithCapture(LIB, "NtResumeProcess",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    private static final MethodHandle HL_NT_TERMINATE_PROCESS = NativeLoader.downcallWithCapture(LIB, "NtTerminateProcess",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

    /**
     * <p>
     *   __kernel_entry NTSTATUS NtQueryInformationProcess(
     *      [in]            HANDLE           ProcessHandle,
     *      [in]            PROCESSINFOCLASS ProcessInformationClass,
     *      [out]           PVOID            ProcessInformation,
     *      [in]            ULONG            ProcessInformationLength,
     *      [out, optional] PULONG           ReturnLength
     *  );
     * </p>
     */
    private static final MethodHandle HL_NT_QUERY_INFORMATION_PROCESS = NativeLoader.downcallWithCapture(LIB,
            "NtQueryInformationProcess",
            FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS));

    private static final Ntdll INSTANCE = new Ntdll();

    public static Ntdll getInstance() {
        return INSTANCE;
    }

    private Ntdll() {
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
     * Ntdll NtSuspendProcess
     * 
     * @param hProcess
     * @return true if success
     */
    public boolean ntSuspendProcess(MemorySegment hProcess) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "NtSuspendProcess");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_NT_SUSPEND_PROCESS.invokeExact(capturedState, hProcess);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result == Win32Const.NT_STATUS_SUCCESS;
    }

    /**
     * Ntdll NtResumeProcess 
     * 
     * @param hProcess
     * @return true if success
     */
    public boolean ntResumeProcess(MemorySegment hProcess) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "NtResumeProcess");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_NT_RESUME_PROCESS.invokeExact(capturedState, hProcess);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result == Win32Const.NT_STATUS_SUCCESS;
    }

    /**
     * Ntdll NtTerminateProcess
     * 
     * @param hProcess
     * @param exitStatus
     * @return true if success
     */
    public boolean ntTerminateProcess(MemorySegment hProcess, int exitStatus) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "NtTerminateProcess");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_NT_TERMINATE_PROCESS.invokeExact(capturedState, hProcess, exitStatus);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result == Win32Const.NT_STATUS_SUCCESS;
    }

    /**
     * Ntdll NtQueryInformationProcess
     * 
     * @param hProcess
     * @param processInformationClass
     * @param processInformation
     * @param processInformationLength
     * @param returnLength
     * @return true if success
     */
    public boolean ntQueryInformationProcess(MemorySegment hProcess, int processInformationClass,
            MemorySegment processInformation, int processInformationLength, MemorySegment returnLength)
            throws Throwable {
        LOGGER.debug("Invoking the method: {}", "NtQueryInformationProcess");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_NT_QUERY_INFORMATION_PROCESS.invokeExact(capturedState, hProcess, processInformationClass,
                processInformation,
                processInformationLength, returnLength);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result == Win32Const.NT_STATUS_SUCCESS;
    }
}
