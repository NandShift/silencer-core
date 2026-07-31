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
 * See src/main/c/headers/sp_native.h
 */
public class ProcessTransferData {
    private static final int EXENAME_SIZE = 260;

    public static final MemoryLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("pid"),
            ValueLayout.JAVA_INT.withName("parentPid"),
            ValueLayout.JAVA_INT.withName("suspendStatus"),
            ValueLayout.JAVA_INT.withName("numOfThreads"),
            ValueLayout.JAVA_INT.withName("sessionId"),
            MemoryLayout.paddingLayout(4), 
            ValueLayout.JAVA_LONG.withName("memoryBytes"),
            ValueLayout.JAVA_LONG.withName("createTime"),
            ValueLayout.JAVA_LONG.withName("cpuTime"),
            MemoryLayout.sequenceLayout(EXENAME_SIZE, ValueLayout.JAVA_BYTE).withName("exeName"),
            MemoryLayout.paddingLayout(4) // Explicitly defining padding is needed for SequenceLayout
    );

    public static final VarHandle VH_PID = STRUCT.arrayElementVarHandle(MemoryLayout.PathElement.groupElement("pid"));
    public static final VarHandle VH_PARENT_PID = STRUCT
            .arrayElementVarHandle(MemoryLayout.PathElement.groupElement("parentPid"));
    public static final VarHandle VH_SUSPEND_STATUS = STRUCT
            .arrayElementVarHandle(MemoryLayout.PathElement.groupElement("suspendStatus"));
    public static final VarHandle VH_NUM_OF_THREADS = STRUCT
            .arrayElementVarHandle(MemoryLayout.PathElement.groupElement("numOfThreads"));
    public static final VarHandle VH_SESSION_ID = STRUCT
            .arrayElementVarHandle(MemoryLayout.PathElement.groupElement("sessionId"));
    public static final VarHandle VH_MEMORY_BYTES = STRUCT
            .arrayElementVarHandle(MemoryLayout.PathElement.groupElement("memoryBytes"));
    public static final VarHandle VH_CREATE_TIME = STRUCT
            .arrayElementVarHandle(MemoryLayout.PathElement.groupElement("createTime"));
    public static final VarHandle VH_CPU_TIME = STRUCT
            .arrayElementVarHandle(MemoryLayout.PathElement.groupElement("cpuTime"));

    public static String getExeName(MemorySegment ms, int sequenceLayoutSize, int idx) {
        long offset = MemoryLayout.sequenceLayout(sequenceLayoutSize, STRUCT)
                .byteOffset(PathElement.sequenceElement(idx), PathElement.groupElement("exeName"));
        return ms.asSlice(offset).reinterpret(EXENAME_SIZE).getString(0, StandardCharsets.UTF_8);
    }
}
