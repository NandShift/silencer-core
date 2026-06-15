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

import javafx.application.Platform;

/**
 * <p>
 *  sp_native.dll Wrapper
 *  See src/main/c/headers/sp_native.h
 * </p>
 */
public class SpNative {
    private static final Logger LOGGER = LoggerFactory.getLogger(SpNative.class);

    private static final SymbolLookup LIB = NativeLoader.loadInGlobalArena("sp_native");
    private static final ThreadLocal<Integer> LAST_ERROR = ThreadLocal.withInitial(() -> 0);

    private static final MethodHandle HL_INIT_NATIVE_ENGINE = NativeLoader.downcall(LIB, "InitNativeEngine",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT));
    private static final MethodHandle HL_FETCH_ALL_PROCESS_DATA = NativeLoader.downcallWithCapture(LIB,
            "FetchAllProcessData",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    private static final MethodHandle HL_CHECK_PROCESS_SUSPEND_COUNT = NativeLoader.downcallWithCapture(LIB,
            "CheckProcessSuspendCount",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    private static final MethodHandle HL_IS_TASK_ENABLED = NativeLoader.downcall(LIB,
            "IsTaskEnabled",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle HL_IS_TASK_REGISTERED = NativeLoader.downcall(LIB,
            "IsTaskRegistered",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT));
    private static final MethodHandle HL_SET_TASK_ENABLED = NativeLoader.downcall(LIB,
            "SetTaskEnabled",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT));

    private static final SpNative INSTANCE = new SpNative();

    public static SpNative getInstance() {
        return INSTANCE;
    }

    private SpNative() {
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
     * sp_native InitNativeEngine
     * 
     * @param processInfoOffset
     * @throws Throwable
     */
    public void initNativeEngine(int processInfoOffset) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "initNativeEngine");
        HL_INIT_NATIVE_ENGINE.invokeExact(processInfoOffset);
    }

    /**
     * sp_native FetchAllProcessData
     * 
     * @param buffer
     * @param maxCapacity
     * @return the size of an array of struct
     * @throws Throwable
     */
    public int fetchAllProcessData(MemorySegment buffer, int maxCapacity) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "fetchAllProcessData");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_FETCH_ALL_PROCESS_DATA.invokeExact(capturedState, buffer, maxCapacity);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * sp_native CheckProcessSuspendCount
     * 
     * @param pid
     * @param isSuspended
     * @return true if success
     * @throws Throwable
     */
    public boolean checkProcessSuspendCount(int pid, MemorySegment isSuspended) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "checkProcessSuspendCount");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_CHECK_PROCESS_SUSPEND_COUNT.invokeExact(capturedState, pid, isSuspended);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * sp_native IsTaskEnabled
     * 
     * @param taskName
     * @param isEnabled
     * @return true if success
     * @throws Throwable
     */
    public boolean isTaskEnabled(MemorySegment taskName, MemorySegment isEnabled) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "isTaskEnabled");
        int dwCoInit = Platform.isFxApplicationThread() ? Win32Const.COINIT_APARTMENTTHREADED
                : Win32Const.COINIT_MULTITHREADED;
        int result = (int) HL_IS_TASK_ENABLED.invokeExact(taskName, isEnabled, dwCoInit);
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * sp_native IsTaskRegistered
     * 
     * @param taskName
     * @param isRegistered
     * @return true if success
     * @throws Throwable
     */
    public boolean isTaskRegistered(MemorySegment taskName, MemorySegment isRegistered) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "IsTaskRegistered");
        int dwCoInit = Platform.isFxApplicationThread() ? Win32Const.COINIT_APARTMENTTHREADED
                : Win32Const.COINIT_MULTITHREADED;
        int result = (int) HL_IS_TASK_REGISTERED.invokeExact(taskName, isRegistered, dwCoInit);
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * sp_native SetTaskEnabled
     * 
     * @param taskName
     * @param enabled
     * @return
     * @throws Throwable
     */
    public boolean setTaskEnabled(MemorySegment taskName, boolean enabled) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "setTaskEnabled");
        int dwCoInit = Platform.isFxApplicationThread() ? Win32Const.COINIT_APARTMENTTHREADED
                : Win32Const.COINIT_MULTITHREADED;
        int result = (int) HL_SET_TASK_ENABLED.invokeExact(taskName, enabled ? 1 : 0, dwCoInit);
        return result != Win32Const.C_BOOL_FALSE;
    }
}
