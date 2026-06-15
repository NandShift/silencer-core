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
import java.lang.foreign.StructLayout;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.VarHandle;

/**
 * <p>
 * typedef struct tagMSG {
 *     HWND   hwnd;
 *     UINT   message;
 *     WPARAM wParam;
 *     LPARAM lParam;
 *     DWORD  time;
 *     POINT  pt;
 *     DWORD  lPrivate;
 *   } MSG, *PMSG, *NPMSG, *LPMSG; 
 * </p>
 */
public class Msg {
    public static final StructLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.ADDRESS.withName("hwnd"),
            ValueLayout.JAVA_INT.withName("message"),
            ValueLayout.JAVA_INT.withName("wParam"),
            ValueLayout.JAVA_INT.withName("lParam"),
            MemoryLayout.paddingLayout(4),
            MemoryLayout.structLayout(
                    ValueLayout.JAVA_LONG.withName("x"),
                    ValueLayout.JAVA_LONG.withName("y")).withName("pt"),
            ValueLayout.JAVA_INT.withName("lPrivate"));

    public static final VarHandle VH_H_WND = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("hwnd"));
    public static final VarHandle VH_MESSAGE = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("message"));
    public static final VarHandle VH_W_PARAM = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("wParam"));
    public static final VarHandle VH_L_PARAM = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("lParam"));
    public static final VarHandle VH_PT_X = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("pt"),
            MemoryLayout.PathElement.groupElement("x"));
    public static final VarHandle VH_PT_Y = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("pt"),
            MemoryLayout.PathElement.groupElement("y"));
    public static final VarHandle VH_L_PRIVATE = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("lPrivate"));
}
