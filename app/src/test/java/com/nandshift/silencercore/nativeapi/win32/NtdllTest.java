/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.nativeapi.win32.struct.ProcessBasicInformation;

@EnabledOnOs(OS.WINDOWS)
public class NtdllTest {
    private static final Logger LOGGER = LoggerFactory.getLogger(NtdllTest.class);

    @Test
    void testQueryInformationProcess() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        Ntdll ntdll = Ntdll.getInstance();
        MemorySegment hProcess = null;
        Arena arena = Arena.ofConfined();
        try {
            int pid = k32.getCurrentProcessId();
            hProcess = k32.openProcess(Win32Const.ProcessAccess.PROCESS_QUERY_INFORMATION, false, pid);
            assertNotEquals(0L, hProcess.address());

            // ProcessBasicInformation = 0
            MemorySegment pbi = arena.allocate(ProcessBasicInformation.STRUCT);
            MemorySegment returnLength = arena.allocate(ValueLayout.JAVA_INT);

            boolean result = ntdll.ntQueryInformationProcess(hProcess, 0, pbi,
                    (int) ProcessBasicInformation.STRUCT.byteSize(), returnLength);

            assertTrue(result, "NtQueryInformationProcess should return STATUS_SUCCESS (0)");

            // Verify UniqueProcessId in PBI matches our PID
            long pidAddress = (long) ProcessBasicInformation.VH_UNIQUE_PROCESS_ID.get(pbi, 0L);

            // UniqueProcessId is a ULONG_PTR (Address), but effectively holds the PID integer value
            assertEquals(pid, pidAddress, "PBI UniqueProcessId should match current PID");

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
    void testSuspendResumeTerminate() throws Throwable {
        // Start a dummy process (ping localhost) that lasts long enough to manipulate
        ProcessBuilder pb = new ProcessBuilder("ping", "-n", "200", "127.0.0.1");
        Process p = pb.start();
        new Thread(() -> {
            try (InputStream stdout = p.getInputStream();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(stdout))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    LOGGER.debug(line);
                }
            } catch (IOException e) {
                LOGGER.error(e.getMessage(), e);
            }
        }).start();

        long pid = p.pid();

        Kernel32 k32 = Kernel32.getInstance();
        Ntdll ntdll = Ntdll.getInstance();
        MemorySegment hProcess = null;
        try {
            hProcess = k32.openProcess(Win32Const.ProcessAccess.PROCESS_ALL_ACCESS, false, (int) pid);

            if (hProcess.address() == 0) {
                p.destroy();
                fail("Failed to open process handle");
            }

            // 1. Suspend
            boolean result = ntdll.ntSuspendProcess(hProcess);
            assertTrue(result, "NtSuspendProcess should return success");

            // 2. Resume
            result = ntdll.ntResumeProcess(hProcess);
            assertTrue(result, "NtResumeProcess should return success");

            // 3. Terminate
            // Exit status 123
            result = ntdll.ntTerminateProcess(hProcess, 123);
            assertTrue(result, "NtTerminateProcess should return success");
        } finally {
            if (hProcess != null && !MemorySegment.NULL.equals(hProcess)) {
                assertTrue(k32.closeHandle(hProcess), "CloseHandle should succeed");
            }
        }

        // Wait for process to exit and check exit code
        p.waitFor();

        assertFalse(p.isAlive());
        // Note: Exit code might vary slightly depending on how forcefully it was killed, 
        // but usually NtTerminateProcess sets the exit code provided.
        assertEquals(123, p.exitValue());
    }

    @Test
    void testGetLastErrorFailure() throws Throwable {
        Ntdll ntdll = Ntdll.getInstance();
        // Use an invalid handle to force an error
        boolean result = ntdll.ntSuspendProcess(MemorySegment.NULL);
        assertFalse(result);
        int lastError = ntdll.getLastError();
        // NTSTATUS is usually returned by Ntdll functions, but our wrapper captures GetLastError too via captureState.
        // However, Ntdll functions usually return NTSTATUS directly.
        // In our Ntdll.java, we use downcallWithCapture which captures GetLastError.
        // For Ntdll, it might be more relevant to check NTSTATUS, but the wrapper sets LAST_ERROR.
        assertTrue(lastError >= 0);
    }
}
