/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nandshift.silencercore.models.ProcessAsset;
import com.nandshift.silencercore.models.ProcessCompositeKey;
import com.nandshift.silencercore.nativeapi.win32.Gdi32;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Shell32;
import com.nandshift.silencercore.nativeapi.win32.User32;
import com.nandshift.silencercore.nativeapi.win32.Version;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;
import com.nandshift.silencercore.nativeapi.win32.struct.BitmapInfoHeader;
import com.nandshift.silencercore.nativeapi.win32.struct.IconInfo;
import com.nandshift.silencercore.nativeapi.win32.struct.ShFileInfoW;

@ExtendWith(MockitoExtension.class)
public class ProcessAssetFetcherTest {

    @Mock
    private Kernel32 kernel32;
    @Mock
    private Shell32 shell32;
    @Mock
    private User32 user32;
    @Mock
    private Gdi32 gdi32;
    @Mock
    private Version version;

    private ProcessAssetFetcher fetcher;

    @BeforeEach
    void setUp() throws Throwable {
        ProcessAssetFetcher.initialize(kernel32, shell32, user32, gdi32, version);
        fetcher = ProcessAssetFetcher.getInstance();
    }

    @Test
    void testFetchAssets_WhenOpenProcessFails_ReturnsFallback() throws Throwable {
        int pid = 1234;
        long createTime = 1;
        ProcessCompositeKey key = new ProcessCompositeKey(pid, createTime);
        String fallback = "test.exe";

        // Mock openProcess to throw an exception (simulating failure)
        when(kernel32.openProcess(any(), anyBoolean(), anyInt()))
                .thenThrow(new RuntimeException("Access Denied"));

        ProcessAsset asset = fetcher.fetchAssets(key, fallback);

        assertThat(asset).isNotNull();
        assertThat(asset.friendlyName()).isEqualTo(fallback);
        assertThat(asset.icon()).isNull();
    }

    @Test
    void testFetchAssets_WhenGetFullPathFails_ReturnsFallback() throws Throwable {
        int pid = 1234;
        long createTime = 2;
        ProcessCompositeKey key = new ProcessCompositeKey(pid, createTime);
        String fallback = "test.exe";

        // OpenProcess succeeds
        when(kernel32.openProcess(any(), anyBoolean(), anyInt()))
                .thenReturn(MemorySegment.ofAddress(0x1234));

        // But queryFullProcessImageName fails
        when(kernel32.queryFullProcessImageNameW(any(), anyInt(), any(), any()))
                .thenReturn(false);

        ProcessAsset asset = fetcher.fetchAssets(key, fallback);

        assertThat(asset).isNotNull();
        assertThat(asset.friendlyName()).isEqualTo(fallback);
        verify(kernel32).closeHandleSilently(any());
    }

    @Test
    void testFetchAssets_SuccessPath_Minimal() throws Throwable {
        int pid = 1234;
        long createTime = 3;
        ProcessCompositeKey key = new ProcessCompositeKey(pid, createTime);
        String fallback = "test.exe";
        String fullPath = "C:\\Windows\\System32\\notepad.exe";

        // 1. Mock getFullPathFromPid
        when(kernel32.openProcess(eq(Win32Const.ProcessAccess.PROCESS_QUERY_LIMITED_INFORMATION), eq(false), eq(pid)))
                .thenReturn(MemorySegment.ofAddress(0x1234));

        when(kernel32.queryFullProcessImageNameW(any(), anyInt(), any(), any())).thenAnswer(inv -> {
            MemorySegment lpExeName = inv.getArgument(2);
            MemorySegment lpdwSize = inv.getArgument(3);
            // We write the string with null terminator
            lpExeName.setString(0, fullPath + "\0", StandardCharsets.UTF_16LE);
            // We set size to length + 1 so that pathBuffer.asSlice(0, charsWritten * 2L).getString(0) 
            // in the SUT finds the null terminator and doesn't throw IndexOutOfBoundsException.
            lpdwSize.set(ValueLayout.JAVA_INT, 0, fullPath.length() + 1);
            return true;
        });

        // 2. Mock getFriendlyName (fail to get version info, should use fallback)
        // Use lenient() because if the test fails before this call, Mockito complains about unnecessary stubbing.
        org.mockito.Mockito.lenient().when(version.getFileVersionInfoSizeW(any(), any())).thenReturn(0);

        // 3. Mock shell32.shGetFileInfo
        org.mockito.Mockito.lenient().when(shell32.shGetFileInfoW(any(), anyInt(), any(), anyInt(), any()))
                .thenReturn(0L);

        ProcessAsset asset = fetcher.fetchAssets(key, fallback);

        assertThat(asset).isNotNull();
        assertThat(asset.friendlyName()).isEqualTo(fallback);
        verify(kernel32, atLeastOnce()).closeHandleSilently(any());
    }

    @Test
    void testFetchAssets_SuccessPath_WithIcon() throws Throwable {
        int pid = 1234;
        long createTime = 4;
        ProcessCompositeKey key = new ProcessCompositeKey(pid, createTime);
        String fallback = "test.exe";
        String fullPath = "C:\\Windows\\System32\\notepad.exe";

        // Mock openProcess
        when(kernel32.openProcess(any(), eq(false), eq(pid))).thenReturn(MemorySegment.ofAddress(0x1234));
        when(kernel32.queryFullProcessImageNameW(any(), anyInt(), any(), any())).thenAnswer(inv -> {
            MemorySegment lpExeName = inv.getArgument(2);
            MemorySegment lpdwSize = inv.getArgument(3);
            lpExeName.setString(0, fullPath + "\0", StandardCharsets.UTF_16LE);
            lpdwSize.set(ValueLayout.JAVA_INT, 0, fullPath.length() + 1);
            return true;
        });

        // Mock friendly name via version
        Mockito.lenient().when(version.getFileVersionInfoSizeW(any(), any())).thenReturn(100);
        Mockito.lenient().when(version.getFileVersionInfoW(any(), anyInt(), anyInt(), any())).thenReturn(true);
        Mockito.lenient().when(version.verQueryValueW(any(), any(), any(), any())).thenReturn(false);

        // Mock shell32.shGetFileInfo
        Mockito.lenient().when(shell32.shGetFileInfoW(any(), anyInt(), any(), anyInt(),
                any(Win32Const.SHGetFileInfoFlags.class), any(Win32Const.SHGetFileInfoFlags.class))).thenAnswer(inv -> {
                    MemorySegment psfi = inv.getArgument(2);
                    ShFileInfoW.VH_H_ICON.set(psfi, 0L, MemorySegment.ofAddress(0x5678));
                    return 1L; // Success
                });

        // Mock user32.getIconInfo
        Mockito.lenient().when(user32.getIconInfo(any(), any())).thenAnswer(inv -> {
            MemorySegment iconInfo = inv.getArgument(1);
            IconInfo.VH_HBM_COLOR.set(iconInfo, 0L, MemorySegment.ofAddress(0x1111));
            IconInfo.VH_HBM_MASK.set(iconInfo, 0L, MemorySegment.ofAddress(0x2222));
            return true;
        });

        // Mock gdi32.createCompatibleDC
        Mockito.lenient().when(gdi32.createCompatibleDC(any())).thenReturn(MemorySegment.ofAddress(0x3333));

        // Mock gdi32.getDIBits
        Mockito.lenient().when(gdi32.getDIBits(any(), any(), anyInt(), anyInt(), any(), any(),
                any(Win32Const.GetDIBitsColorType.class))).thenAnswer(inv -> {
                    MemorySegment bmi = inv.getArgument(5);
                    BitmapInfoHeader.VH_BI_WIDTH.set(bmi, 0L, 16);
                    BitmapInfoHeader.VH_BI_HEIGHT.set(bmi, 0L, 16);
                    return 1; // Success
                });

        ProcessAsset asset = fetcher.fetchAssets(key, fallback);

        assertThat(asset).isNotNull();
        assertThat(asset.friendlyName()).isEqualTo(fallback);
        assertThat(asset.icon()).isNotNull();
    }
}
