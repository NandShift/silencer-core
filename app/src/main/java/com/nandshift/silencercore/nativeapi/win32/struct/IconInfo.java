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
 *  typedef struct _ICONINFO {
 *      BOOL    fIcon;
 *      DWORD   xHotspot;
 *      DWORD   yHotspot;
 *      HBITMAP hbmMask;
 *      HBITMAP hbmColor;
 *  } ICONINFO; 
 * </p>
 */
public class IconInfo {
    public static final MemoryLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("fIcon"),
            ValueLayout.JAVA_INT.withName("xHotspot"),
            ValueLayout.JAVA_INT.withName("yHotspot"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.ADDRESS.withName("hbmMask"),
            ValueLayout.ADDRESS.withName("hbmColor"));

    public static final VarHandle VH_F_ICON = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("fIcon"));
    public static final VarHandle VH_X_HOTSPOT = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("xHotspot"));
    public static final VarHandle VH_Y_HOTSPOT = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("yHotspot"));
    public static final VarHandle VH_HBM_MASK = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("hbmMask"));
    public static final VarHandle VH_HBM_COLOR = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("hbmColor"));

}
