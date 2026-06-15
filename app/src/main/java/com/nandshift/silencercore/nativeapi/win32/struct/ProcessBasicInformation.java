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
 *  typedef struct _PROCESS_BASIC_INFORMATION {
 *      NTSTATUS ExitStatus; 
 *      PPEB PebBaseAddress; 
 *      ULONG_PTR AffinityMask;
 *      KPRIORITY BasePriority;
 *      ULONG_PTR UniqueProcessId;
 *      ULONG_PTR InheritedFromUniqueProcessId;
 *  } PROCESS_BASIC_INFORMATION;
 * </p>
 */
public final class ProcessBasicInformation {
    public static final MemoryLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("ExitStatus"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.ADDRESS.withName("PebBaseAddress"),
            ValueLayout.JAVA_LONG.withName("AffinityMask"),
            ValueLayout.ADDRESS.withName("BasePriority"),
            ValueLayout.JAVA_LONG.withName("UniqueProcessId"),
            ValueLayout.JAVA_LONG.withName("InheritedFromUniqueProcessId"));

    public static final VarHandle VH_EXIT_STATUS = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("ExitStatus"));
    public static final VarHandle VH_PEB_BASE_ADDRESS = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("PebBaseAddress"));
    public static final VarHandle VH_AFFINITY_MASK = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("AffinityMask"));
    public static final VarHandle VH_BASE_PRIORITY = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("BasePriority"));
    public static final VarHandle VH_UNIQUE_PROCESS_ID = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("UniqueProcessId"));
    public static final VarHandle VH_INHERITED_FROM_UNIQUE_PROCESS_ID = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("InheritedFromUniqueProcessId"));
}
