/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;

public class ProcessHelperTest {

    @Test
    void testGetFullPathFromPidSuccess() throws Throwable {
        @SuppressWarnings("null")
        Kernel32 kernel32 = mock(Kernel32.class);
        MemorySegment dummyProcess = MemorySegment.ofAddress(12345);

        when(kernel32.openProcess(any(Win32Const.ProcessAccess.class), anyBoolean(), anyInt()))
                .thenReturn(dummyProcess);
        when(kernel32.queryFullProcessImageNameW(eq(dummyProcess), eq(0), any(MemorySegment.class),
                any(MemorySegment.class)))
                .thenAnswer(invocation -> {
                    MemorySegment pathBuffer = invocation.getArgument(2);
                    MemorySegment sizeBuffer = invocation.getArgument(3);
                    String fakePath = "C:\\Windows\\System32\\cmd.exe";
                    pathBuffer.setString(0, fakePath, StandardCharsets.UTF_16LE);
                    sizeBuffer.set(ValueLayout.JAVA_INT, 0, fakePath.length());
                    return true;
                });

        String path = ProcessHelper.getFullPathFromPid(1234, kernel32);
        assertThat(path).isEqualTo("C:\\Windows\\System32\\cmd.exe");
    }

    @Test
    void testGetFullPathFromPidOpenProcessFailed() throws Throwable {
        @SuppressWarnings("null")
        Kernel32 kernel32 = mock(Kernel32.class);

        when(kernel32.openProcess(any(Win32Const.ProcessAccess.class), anyBoolean(), anyInt()))
                .thenReturn(MemorySegment.NULL);
        when(kernel32.getLastError()).thenReturn(5); // Access denied

        String path = ProcessHelper.getFullPathFromPid(1234, kernel32);
        assertThat(path).isNull();
    }

    @Test
    void testGetFullPathFromPidQueryFailed() throws Throwable {
        @SuppressWarnings("null")
        Kernel32 kernel32 = mock(Kernel32.class);
        MemorySegment dummyProcess = MemorySegment.ofAddress(12345);

        when(kernel32.openProcess(any(Win32Const.ProcessAccess.class), anyBoolean(), anyInt()))
                .thenReturn(dummyProcess);
        when(kernel32.queryFullProcessImageNameW(eq(dummyProcess), eq(0), any(), any())).thenReturn(false);
        when(kernel32.getLastError()).thenReturn(5); // Access denied

        String path = ProcessHelper.getFullPathFromPid(1234, kernel32);
        assertThat(path).isNull();
    }

    @Test
    void testGetFullPathFromPidException() throws Throwable {
        @SuppressWarnings("null")
        Kernel32 kernel32 = mock(Kernel32.class);
        when(kernel32.openProcess(any(Win32Const.ProcessAccess.class), anyBoolean(), anyInt()))
                .thenThrow(new RuntimeException("Simulated exception"));

        String path = ProcessHelper.getFullPathFromPid(1234, kernel32);
        assertThat(path).isNull();
    }
}