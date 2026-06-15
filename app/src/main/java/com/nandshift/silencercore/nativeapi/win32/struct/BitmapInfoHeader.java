/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32.struct;

import java.lang.foreign.MemoryLayout;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.VarHandle;

/**
 * <p>
 *  typedef struct tagBITMAPINFOHEADER {
 *      DWORD biSize;
 *      LONG  biWidth;
 *      LONG  biHeight;
 *      WORD  biPlanes;
 *      WORD  biBitCount;
 *      DWORD biCompression;
 *      DWORD biSizeImage;
 *      LONG  biXPelsPerMeter;
 *      LONG  biYPelsPerMeter;
 *      DWORD biClrUsed;
 *      DWORD biClrImportant;
 *  } BITMAPINFOHEADER, *LPBITMAPINFOHEADER, *PBITMAPINFOHEADER;
 * </p>
 */
public class BitmapInfoHeader {
    public static final MemoryLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("biSize"),
            ValueLayout.JAVA_INT.withName("biWidth"),
            ValueLayout.JAVA_INT.withName("biHeight"),
            ValueLayout.JAVA_SHORT.withName("biPlanes"),
            ValueLayout.JAVA_SHORT.withName("biBitCount"),
            ValueLayout.JAVA_INT.withName("biCompression"),
            ValueLayout.JAVA_INT.withName("biSizeImage"),
            ValueLayout.JAVA_INT.withName("biXPelsPerMeter"),
            ValueLayout.JAVA_INT.withName("biYPelsPerMeter"),
            ValueLayout.JAVA_INT.withName("biClrUsed"),
            ValueLayout.JAVA_INT.withName("biClrImportant"));

    public static final VarHandle VH_BI_SIZE = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("biSize"));
    public static final VarHandle VH_BI_WIDTH = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("biWidth"));
    public static final VarHandle VH_BI_HEIGHT = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("biHeight"));
    public static final VarHandle VH_BI_PLANES = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("biPlanes"));
    public static final VarHandle VH_BI_BIT_COUNT = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("biBitCount"));
    public static final VarHandle VH_BI_COMPRESSION = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("biCompression"));
    public static final VarHandle VH_BI_SIZE_IMAGE = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("biSizeImage"));
    public static final VarHandle VH_BI_XPELS_PER_METER = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("biXPelsPerMeter"));
    public static final VarHandle VH_BI_YPELS_PER_METER = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("biYPelsPerMeter"));
    public static final VarHandle VH_BI_CLR_USED = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("biClrUsed"));
    public static final VarHandle VH_BI_CLR_IMPORTANT = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("biClrImportant"));

}