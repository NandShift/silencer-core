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
 *  Gdi32.dll Wrapper
 * </p>
 */ 
public class Gdi32 {
    private static final Logger LOGGER = LoggerFactory.getLogger(Gdi32.class);
    private static final SymbolLookup LIB = NativeLoader.loadInGlobalArena("gdi32");
    private static final ThreadLocal<Integer> LAST_ERROR = ThreadLocal.withInitial(() -> 0);

    /**
     * <p>
     *  HDC CreateCompatibleDC(
     *      [in] HDC hdc
     *  );
     * </p>
     */ 
    private static final MethodHandle HL_CREATE_COMPATIBLE_DC = NativeLoader.downcallWithCapture(LIB, "CreateCompatibleDC",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    /**
     * <p>
     *  int GetDIBits(
     *      [in]      HDC          hdc,
     *      [in]      HBITMAP      hbm,
     *      [in]      UINT         start,
     *      [in]      UINT         cLines,
     *      [out]     LPVOID       lpvBits,
     *      [in, out] LPBITMAPINFO lpbmi,
     *      [in]      UINT         usage
     *  ); 
     * </p>
     */
    private static final MethodHandle HL_GET_DIBITS = NativeLoader.downcallWithCapture(LIB, "GetDIBits",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

    /**
     * <p>
     *  BOOL DeleteDC(
     *      [in] HDC hdc
     *  );
     * </p>
     */ 
    private static final MethodHandle HL_DELETE_DC = NativeLoader.downcallWithCapture(LIB, "DeleteDC",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    /**
     * <p>
     *  BOOL DeleteObject
     *      [in] HGDIOBJ ho
     *  );
     * </p>
     */
    private static final MethodHandle HL_DELETE_OBJECT = NativeLoader.downcallWithCapture(LIB, "DeleteObject",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    private static final Gdi32 INSTANCE = new Gdi32();

    public static Gdi32 getInstance() {
        return INSTANCE;
    }

    private Gdi32() {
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
     * Gdi32 CreateCompatibleDC
     * 
     * @param hdc
     * @return
     * @throws Throwable
     */
    public MemorySegment createCompatibleDC(MemorySegment hdc) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "createCompatibleDC");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        MemorySegment result = (MemorySegment) HL_CREATE_COMPATIBLE_DC.invokeExact(capturedState, hdc);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * Gdi32 GetDIBits
     * 
     * @param hdc
     * @param hbm
     * @param start
     * @param cLines
     * @param lpvBits
     * @param lpbmi
     * @param usage
     * @return the number of scan lines copied from the bitmap
     * @throws Throwable
     */
    public int getDIBits(MemorySegment hdc, MemorySegment hbm, int start, int cLines, MemorySegment lpvBits,
            MemorySegment lpbmi, Win32Const.GetDIBitsColorType usage) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "getDIBits");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_GET_DIBITS.invokeExact(capturedState, hdc, hbm, start, cLines, lpvBits, lpbmi, usage.getValue());
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result;
    }

    /**
     * Gdi32 DeleteDC
     * 
     * @param hdc
     * @return
     * @throws Throwable
     */
    public boolean deleteDC(MemorySegment hdc) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "deleteDC");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_DELETE_DC.invokeExact(capturedState, hdc);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Helper method for Gdi32 DeleteDC
     * @param hdc
     */
    public void deleteDCSilently(MemorySegment hdc) {
        try {
            if (hdc != null && !MemorySegment.NULL.equals(hdc))
                deleteDC(hdc);
        } catch (Throwable e) {
            LOGGER.error("DeleteDC failed. errorCode: {}", getLastError(), e);
        }
    }

    /**
     * Gdi32 DeleteObject
     * @param ho
     * @return
     * @throws Throwable
     */
    public boolean deleteObject(MemorySegment ho) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "deleteDC");
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_DELETE_OBJECT.invokeExact(capturedState, ho);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Helper method for Gdi32 DeleteObject
     * @param ho
     */
    public void deleteObjectSilently(MemorySegment ho) {
        try {
            if (ho != null && !MemorySegment.NULL.equals(ho))
                deleteObject(ho);
            } catch (Throwable e) {
            LOGGER.error("DeleteObject failed. errorCode: {}", getLastError(), e);
        }
    }
}
