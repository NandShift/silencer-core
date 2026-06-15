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
 *  typedef struct _FILETIME {
 *      DWORD dwLowDateTime;
 *      DWORD dwHighDateTime;
 *  } FILETIME, *PFILETIME, *LPFILETIME; 
 * </p>
 */
public class FileTime {
    public static final MemoryLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("dwLowDateTime"),
            ValueLayout.JAVA_INT.withName("dwHighDateTime"));

    public static final VarHandle VH_DW_LOW_DATE_TIME = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("dwLowDateTime"));
    public static final VarHandle VH_DW_HIGH_DATE_TIME = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("dwHighDateTime"));

}
