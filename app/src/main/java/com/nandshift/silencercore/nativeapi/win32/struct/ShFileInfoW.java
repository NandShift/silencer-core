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
import java.lang.foreign.MemoryLayout.PathElement;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.VarHandle;
import java.nio.charset.StandardCharsets;

/**
 * <p>
 *  typedef struct _SHFILEINFOW {
 *      HICON hIcon;
 *      int   iIcon;
 *      DWORD dwAttributes;
 *      WCHAR szDisplayName[MAX_PATH];
 *      WCHAR szTypeName[80];
 *  } SHFILEINFOW;
 * </p>
 */
public class ShFileInfoW {
    private static final int SZ_DISPLAY_NAME_SIZE = 520; // MAX_PATH * 2
    private static final int SZ_TYPE_NAME_SIZE = 160; // 80 * 2

    public static final MemoryLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.ADDRESS.withName("hIcon"),
            ValueLayout.JAVA_INT.withName("iIcon"),
            ValueLayout.JAVA_INT.withName("dwAttributes"),
            MemoryLayout.sequenceLayout(SZ_DISPLAY_NAME_SIZE, ValueLayout.JAVA_BYTE).withName("szDisplayName"), 
            MemoryLayout.sequenceLayout(SZ_TYPE_NAME_SIZE, ValueLayout.JAVA_BYTE).withName("szTypeName") 
    );

    public static final VarHandle VH_H_ICON = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("hIcon"));
    public static final VarHandle VH_I_ICON = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("iIcon"));
    public static final VarHandle VH_DW_ATTRIBUTES = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("dwAttributes"));

    public static String getSzDisplayName(MemorySegment ms) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("szDisplayName"));
        return ms.asSlice(offset).reinterpret(SZ_DISPLAY_NAME_SIZE).getString(0, StandardCharsets.UTF_16LE);
    }

    public static String getSzTypeName(MemorySegment ms) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("szTypeName"));
        return ms.asSlice(offset).reinterpret(SZ_TYPE_NAME_SIZE).getString(0, StandardCharsets.UTF_16LE);
    }

}