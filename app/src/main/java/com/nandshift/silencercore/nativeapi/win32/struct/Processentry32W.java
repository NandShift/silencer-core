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
 * typedef struct tagPROCESSENTRY32W {
 *   DWORD     dwSize;
 *   DWORD     cntUsage;
 *   DWORD     th32ProcessID;
 *   ULONG_PTR th32DefaultHeapID;
 *   DWORD     th32ModuleID;
 *   DWORD     cntThreads;
 *   DWORD     th32ParentProcessID;
 *   LONG      pcPriClassBase;
 *   DWORD     dwFlags;
 *   WCHAR     szExeFile[MAX_PATH];
 *  } PROCESSENTRY32W;
 * </p> 
 */
public final class Processentry32W {
    private static final int SZ_EXE_FILE_SIZE = 260 * 2;

    public static final MemoryLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("dwSize"),
            ValueLayout.JAVA_INT.withName("cntUsage"),
            ValueLayout.JAVA_INT.withName("th32ProcessID"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.JAVA_LONG.withName("th32DefaultHeapID"),
            ValueLayout.JAVA_INT.withName("th32ModuleID"),
            ValueLayout.JAVA_INT.withName("cntThreads"),
            ValueLayout.JAVA_INT.withName("th32ParentProcessID"),
            ValueLayout.JAVA_INT.withName("pcPriClassBase"),
            ValueLayout.JAVA_INT.withName("dwFlags"),
            MemoryLayout.sequenceLayout(SZ_EXE_FILE_SIZE, ValueLayout.JAVA_BYTE).withName("szExeFile"),
            MemoryLayout.paddingLayout(4));

    public static final VarHandle VH_DW_SIZE = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("dwSize"));
    public static final VarHandle VH_CNT_USAGE = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("cntUsage"));
    public static final VarHandle VH_TH32PROCESS_ID = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("th32ProcessID"));
    public static final VarHandle VH_TH32DEFAULT_HEAP_ID = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("th32DefaultHeapID"));
    public static final VarHandle VH_TH32MODULE_ID = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("th32ModuleID"));
    public static final VarHandle VH_CNT_THREADS = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("cntThreads"));
    public static final VarHandle VH_TH32PARENT_PROCESS_ID = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("th32ParentProcessID"));
    public static final VarHandle VH_PC_PRI_CLASS_BASE = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("pcPriClassBase"));
    public static final VarHandle VH_DW_FLAGS = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("dwFlags"));

    public static String getSzExeFile(MemorySegment ms) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("szExeFile"));
        return ms.asSlice(offset).reinterpret(SZ_EXE_FILE_SIZE).getString(0, StandardCharsets.UTF_16LE);
    }
}
