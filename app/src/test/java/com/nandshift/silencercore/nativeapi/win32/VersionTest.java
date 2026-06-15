/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EnabledOnOs(OS.WINDOWS)
public class VersionTest {
    private static final Logger LOGGER = LoggerFactory.getLogger(VersionTest.class);

    @Test
    void testGetFileVersionInfo() throws Throwable {
        Version v = Version.getInstance();
        Kernel32 k32 = Kernel32.getInstance();
        MemorySegment hProcess = null;
        Arena arena = Arena.ofConfined();
        try {

            // 1. Get current process executable path
            hProcess = k32.openProcess(Win32Const.ProcessAccess.PROCESS_QUERY_LIMITED_INFORMATION, false,
                    k32.getCurrentProcessId());
            int bufferSize = 260;
            MemorySegment lpExeName = arena.allocate(bufferSize * ValueLayout.JAVA_CHAR.byteSize());
            MemorySegment lpdwSize = arena.allocate(ValueLayout.JAVA_INT);
            lpdwSize.set(ValueLayout.JAVA_INT, 0, bufferSize);
            k32.queryFullProcessImageNameW(hProcess, 0, lpExeName, lpdwSize);

            // 2. Test GetFileVersionInfoSizeW
            MemorySegment dwHandle = arena.allocate(ValueLayout.JAVA_INT);
            int size = v.getFileVersionInfoSizeW(lpExeName, dwHandle);
            LOGGER.debug("FileVersionInfoSize: {}", size);
            assertTrue(size > 0, "Version info size should be greater than 0");

            // 3. Test GetFileVersionInfoW
            MemorySegment lpData = arena.allocate(size);
            boolean result = v.getFileVersionInfoW(lpExeName, 0, size, lpData);
            assertTrue(result, "GetFileVersionInfoW should succeed");

            // 4. Test VerQueryValueW (Root block)
            MemorySegment lpSubBlock = arena.allocateFrom("\\", StandardCharsets.UTF_16LE);
            MemorySegment lplpBuffer = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment puLen = arena.allocate(ValueLayout.JAVA_INT);

            boolean queryResult = v.verQueryValueW(lpData, lpSubBlock, lplpBuffer, puLen);
            assertTrue(queryResult, "VerQueryValueW should succeed for root block");

            int len = puLen.get(ValueLayout.JAVA_INT, 0);
            assertTrue(len > 0, "Length of version info block should be greater than 0");
            assertNotEquals(0L, lplpBuffer.get(ValueLayout.ADDRESS, 0).address(), "Buffer pointer should not be null");
        } finally {
            try {
                if (hProcess != null && !MemorySegment.NULL.equals(hProcess)) {
                    assertTrue(k32.closeHandle(hProcess), "CloseHandle should succeed");
                }
            } finally {
                arena.close();
            }
        }
    }

    @Test
    void testGetLastError() {
        Version v = Version.getInstance();
        int err = v.getLastError();
        assertTrue(err >= 0, "Last error should be >= 0");
    }
}
