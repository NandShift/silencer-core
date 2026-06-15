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
 *  typedef struct tagWNDCLASSEXW {
 *    UINT      cbSize;
 *    UINT      style;
 *    WNDPROC   lpfnWndProc;
 *    int       cbClsExtra;
 *    int       cbWndExtra;
 *    HINSTANCE hInstance;
 *    HICON     hIcon;
 *    HCURSOR   hCursor;
 *    HBRUSH    hbrBackground;
 *    LPCWSTR   lpszMenuName;
 *    LPCWSTR   lpszClassName;
 *    HICON     hIconSm;
 *  } WNDCLASSEXW, *PWNDCLASSEXW, *NPWNDCLASSEXW, *LPWNDCLASSEXW;
 * </p>
 */
public class WndClassExW {
    public static final MemoryLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("cbSize"),
            ValueLayout.JAVA_INT.withName("style"),
            ValueLayout.ADDRESS.withName("lpfnWndProc"),
            ValueLayout.JAVA_INT.withName("cbClsExtra"),
            ValueLayout.JAVA_INT.withName("cbWndExtra"),
            ValueLayout.ADDRESS.withName("hInstance"),
            ValueLayout.ADDRESS.withName("hIcon"),
            ValueLayout.ADDRESS.withName("hCursor"),
            ValueLayout.ADDRESS.withName("hbrBackground"),
            ValueLayout.ADDRESS.withName("lpszMenuName"),
            ValueLayout.ADDRESS.withName("lpszClassName"),
            ValueLayout.ADDRESS.withName("hIconSm"));

    public static final VarHandle VH_CB_SIZE = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("cbSize"));
    public static final VarHandle VH_STYLE = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("style"));
    public static final VarHandle VH_LPFN_WND_PROC = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("lpfnWndProc"));
    public static final VarHandle VH_CB_CLS_EXTRA = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("cbClsExtra"));
    public static final VarHandle VH_CB_WND_EXTRA = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("cbWndExtra"));
    public static final VarHandle VH_H_INSTANCE = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("hInstance"));
    public static final VarHandle VH_H_ICON = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("hIcon"));
    public static final VarHandle VH_H_CURSOR = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("hCursor"));
    public static final VarHandle VH_HBR_BACKGROUND = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("hbrBackground"));
    public static final VarHandle VH_LPSZ_MENU_NAME = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("lpszMenuName"));
    public static final VarHandle VH_LPSZ_CLASS_NAME = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("lpszClassName"));
    public static final VarHandle VH_H_ICON_SM = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("hIconSm"));

}
