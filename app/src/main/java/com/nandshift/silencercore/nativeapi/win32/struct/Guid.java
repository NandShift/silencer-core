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
import java.lang.foreign.StructLayout;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.VarHandle;

/**
 * <p>
 *  typedef struct _GUID {
 *      unsigned long  Data1;
 *      unsigned short Data2;
 *      unsigned short Data3;
 *      unsigned char  Data4[8];
 *  } GUID;
 * </p>
 */
public class Guid {
    public static final int DATA4_SIZE = 8;

    public static final StructLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("Data1"),
            ValueLayout.JAVA_SHORT.withName("Data2"),
            ValueLayout.JAVA_SHORT.withName("Data3"),
            MemoryLayout.sequenceLayout(DATA4_SIZE, ValueLayout.JAVA_BYTE).withName("Data4"));

    public static final VarHandle VH_DATA1 = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("Data1"));
    public static final VarHandle VH_DATA2 = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("Data2"));
    public static final VarHandle VH_DATA3 = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("Data3"));

    public static MemorySegment getMsData4(MemorySegment ms) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("Data4"));
        return ms.asSlice(offset).reinterpret(DATA4_SIZE);
    }

}
