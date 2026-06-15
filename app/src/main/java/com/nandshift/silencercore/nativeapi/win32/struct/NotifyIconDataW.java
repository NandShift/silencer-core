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
 *  typedef struct _NOTIFYICONDATAW {
 *    DWORD cbSize;
 *    HWND  hWnd;
 *    UINT  uID;
 *    UINT  uFlags;
 *    UINT  uCallbackMessage;
 *    HICON hIcon;
 *    WCHAR szTip[128];
 *    DWORD dwState;
 *    DWORD dwStateMask;
 *    WCHAR szInfo[256];
 *    union {
 *       UINT uTimeout;
 *       UINT uVersion;
 *    } DUMMYUNIONNAME;
 *    WCHAR szInfoTitle[64];
 *    DWORD dwInfoFlags;
 *    GUID  guidItem;
 *    HICON hBalloonIcon;
 *  } NOTIFYICONDATAW, *PNOTIFYICONDATAW;
 * </p>
 */
public class NotifyIconDataW {
    public static final int SZ_TIP_SIZE = 128 * 2;
    public static final int SZ_INFO_SIZE = 256 * 2;
    public static final int SZ_INFO_TITLE_SIZE = 64 * 2;

    public static final MemoryLayout STRUCT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("cbSize"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.ADDRESS.withName("hWnd"),
            ValueLayout.JAVA_INT.withName("uID"),
            ValueLayout.JAVA_INT.withName("uFlags"), // Win32Const.NotifyIconDataFlags
            ValueLayout.JAVA_INT.withName("uCallbackMessage"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.ADDRESS.withName("hIcon"),
            MemoryLayout.sequenceLayout(SZ_TIP_SIZE, ValueLayout.JAVA_BYTE).withName("szTip"),
            ValueLayout.JAVA_INT.withName("dwState"),
            ValueLayout.JAVA_INT.withName("dwStateMask"),
            MemoryLayout.sequenceLayout(SZ_INFO_SIZE, ValueLayout.JAVA_BYTE).withName("szInfo"),
            MemoryLayout.unionLayout(
                    ValueLayout.JAVA_INT.withName("uTimeout"),
                    ValueLayout.JAVA_INT.withName("uVersion")).withName("DUMMYUNIONNAME"),
            MemoryLayout.sequenceLayout(SZ_INFO_TITLE_SIZE, ValueLayout.JAVA_BYTE).withName("szInfoTitle"),
            ValueLayout.JAVA_INT.withName("dwInfoFlags"), // Win32Const.NotifyIconDataInfoFlags
            Guid.STRUCT.withName("guidItem"),
            ValueLayout.ADDRESS.withName("hBalloonIcon"));

    public static final VarHandle VH_CB_SIZE = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("cbSize"));
    public static final VarHandle VH_H_WND = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("hWnd"));
    public static final VarHandle VH_U_ID = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("uID"));
    public static final VarHandle VH_U_FLAGS = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("uFlags"));
    public static final VarHandle VH_U_CALLBACK_MESSAGE = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("uCallbackMessage"));
    public static final VarHandle VH_H_ICON = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("hIcon"));
    public static final VarHandle VH_DW_STATE = STRUCT.varHandle(MemoryLayout.PathElement.groupElement("dwState"));
    public static final VarHandle VH_DW_STATE_MASK = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("dwStateMask"));
    public static final VarHandle VH_U_TIMEOUT = STRUCT.varHandle(
            MemoryLayout.PathElement.groupElement("DUMMYUNIONNAME"),
            MemoryLayout.PathElement.groupElement("uTimeout"));
    public static final VarHandle VH_U_VERSION = STRUCT.varHandle(
            MemoryLayout.PathElement.groupElement("DUMMYUNIONNAME"),
            MemoryLayout.PathElement.groupElement("uVersion"));
    public static final VarHandle VH_DW_INFO_FLAGS = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("dwInfoFlags"));
    public static final VarHandle VH_GUID_ITEM_DATA1 = STRUCT.varHandle(
            MemoryLayout.PathElement.groupElement("guidItem"), MemoryLayout.PathElement.groupElement("Data1"));
    public static final VarHandle VH_GUID_ITEM_DATA2 = STRUCT.varHandle(
            MemoryLayout.PathElement.groupElement("guidItem"), MemoryLayout.PathElement.groupElement("Data2"));
    public static final VarHandle VH_GUID_ITEM_DATA3 = STRUCT.varHandle(
            MemoryLayout.PathElement.groupElement("guidItem"), MemoryLayout.PathElement.groupElement("Data3"));
    public static final VarHandle VH_H_BALLOON_ICON = STRUCT
            .varHandle(MemoryLayout.PathElement.groupElement("hBalloonIcon"));

    public static String getSzTip(MemorySegment ms) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("szTip"));
        return ms.asSlice(offset).reinterpret(SZ_TIP_SIZE).getString(0, StandardCharsets.UTF_16LE);
    }

    public static void setSzTip(MemorySegment ms, String tip) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("szTip"));
        MemorySegment segment = ms.asSlice(offset).reinterpret(SZ_TIP_SIZE);
        segment.fill((byte) 0);
        byte[] bytes = tip.getBytes(StandardCharsets.UTF_16LE);
        int copyLength = Math.min(bytes.length, SZ_TIP_SIZE - 2);
        segment.copyFrom(MemorySegment.ofArray(bytes).asSlice(0, copyLength));
    }

    public static String getSzInfo(MemorySegment ms) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("szInfo"));
        return ms.asSlice(offset).reinterpret(SZ_INFO_SIZE).getString(0, StandardCharsets.UTF_16LE);
    }

    public static void setSzInfo(MemorySegment ms, String info) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("szInfo"));
        MemorySegment segment = ms.asSlice(offset).reinterpret(SZ_INFO_SIZE);
        segment.fill((byte) 0);
        byte[] bytes = info.getBytes(StandardCharsets.UTF_16LE);
        int copyLength = Math.min(bytes.length, SZ_INFO_SIZE - 2);
        segment.copyFrom(MemorySegment.ofArray(bytes).asSlice(0, copyLength));
    }

    public static String getSzInfoTitle(MemorySegment ms) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("szInfoTitle"));
        return ms.asSlice(offset).reinterpret(SZ_INFO_TITLE_SIZE).getString(0, StandardCharsets.UTF_16LE);
    }

    public static void setSzInfoTitle(MemorySegment ms, String infoTitle) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("szInfoTitle"));
        MemorySegment segment = ms.asSlice(offset).reinterpret(SZ_INFO_TITLE_SIZE);
        segment.fill((byte) 0);
        byte[] bytes = infoTitle.getBytes(StandardCharsets.UTF_16LE);
        int copyLength = Math.min(bytes.length, SZ_INFO_TITLE_SIZE - 2);
        segment.copyFrom(MemorySegment.ofArray(bytes).asSlice(0, copyLength));
    }

    public static MemorySegment getMsGuidItemData4(MemorySegment ms) {
        long offset = STRUCT.byteOffset(PathElement.groupElement("guidItem"), PathElement.groupElement("Data4"));
        return ms.asSlice(offset).reinterpret(Guid.DATA4_SIZE);
    }
}
