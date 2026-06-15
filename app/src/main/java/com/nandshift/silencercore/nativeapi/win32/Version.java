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
 *  Version.lib Wrapper
 * </p>
 */
public class Version {
    private static final Logger LOGGER = LoggerFactory.getLogger(Version.class);
    private static final SymbolLookup LIB = NativeLoader.loadInGlobalArena("version");
    private static final ThreadLocal<Integer> LAST_ERROR = ThreadLocal.withInitial(() -> 0);

    /**
     * <p>
     *  DWORD GetFileVersionInfoSizeW(
     *      [in]            LPCWSTR lptstrFilename,
     *      [out, optional] LPDWORD lpdwHandle
     *  );
     * </p>
     */
    private static final MethodHandle HL_GET_FILE_VERSION_INFO_SIZE_W = NativeLoader.downcallWithCapture(LIB,
            "GetFileVersionInfoSizeW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    /**
     * <p>
     *  BOOL GetFileVersionInfoW(
     *      [in]  LPCWSTR lptstrFilename,
     *            DWORD   dwHandle,
     *      [in]  DWORD   dwLen,
     *      [out] LPVOID  lpData
     *  ); 
     * </p>
     */
    private static final MethodHandle HL_GET_FILE_VERSION_INFO_W = NativeLoader.downcallWithCapture(LIB,
            "GetFileVersionInfoW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS));

    /**
     * <p>
     *  BOOL VerQueryValueW(
     *      [in]  LPCVOID pBlock,
     *      [in]  LPCWSTR lpSubBlock,
     *      [out] LPVOID  *lplpBuffer,
     *      [out] PUINT   puLen
     *  ); 
     * </p> 
     */
    private static final MethodHandle HL_VER_QUERY_VALUE_W = NativeLoader.downcall(LIB, "VerQueryValueW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS));

    private static final Version INSTANCE = new Version();

    public static Version getInstance() {
        return INSTANCE;
    }

    private Version() {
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
     * Version GetFileVersionInfoSizeW
     * 
     * @param lptstrFilename
     * @param dwHandle
     * @return
     * @throws Throwable
     */
    public int getFileVersionInfoSizeW(MemorySegment lptstrFilename, MemorySegment dwHandle) throws Throwable {
        LOGGER.debug("Invoking the method: GetFileVersionInfoSizeW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int size = (int) HL_GET_FILE_VERSION_INFO_SIZE_W.invokeExact(capturedState, lptstrFilename, dwHandle);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return size;
    }

    /**
     * Version GetFileVersionInfoW
     * 
     * @param lptstrFilename
     * @param dwHandle
     * @param dwLen
     * @param lpData
     * @return
     * @throws Throwable
     */
    public boolean getFileVersionInfoW(MemorySegment lptstrFilename, int dwHandle, int dwLen, MemorySegment lpData)
            throws Throwable {
        LOGGER.debug("Invoking the method: GetFileVersionInfoW");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_GET_FILE_VERSION_INFO_W.invokeExact(capturedState, lptstrFilename, dwHandle, dwLen,
                lpData);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;

    }

    /**
     * Version VerQueryValueW
     * 
     * @param pBlock
     * @param lpSubBlock
     * @param lplpBuffer
     * @param puLen
     * @return
     * @throws Throwable
     */
    public boolean verQueryValueW(MemorySegment pBlock, MemorySegment lpSubBlock, MemorySegment lplpBuffer,
            MemorySegment puLen) throws Throwable {
        LOGGER.debug("Invoking the method: VerQueryValueW");
        int result = (int) HL_VER_QUERY_VALUE_W.invokeExact(pBlock, lpSubBlock, lplpBuffer,
                puLen);
        return result != Win32Const.C_BOOL_FALSE;
    }

}
