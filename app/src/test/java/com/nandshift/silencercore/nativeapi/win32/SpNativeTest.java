/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.nativeapi.win32.struct.ProcessTransferData;

@EnabledOnOs(OS.WINDOWS)
public class SpNativeTest {
    private static final Logger LOGGER = LoggerFactory.getLogger(SpNativeTest.class);

    @Test
    void testFetchAllProcessData() throws Throwable {
        LOGGER.debug("Entering testFetchAllProcessData");
        SpNative spNative = SpNative.getInstance();
        spNative.initNativeEngine(256);

        int maxCapacity = 2000;

        try (Arena arena = Arena.ofConfined()) {
            // 1. Allocate a flat block of memory large enough for 2000 structs
            long totalBytesNeeded = ProcessTransferData.STRUCT.byteSize() * maxCapacity;
            MemorySegment buffer = arena.allocate(totalBytesNeeded);
            buffer.fill((byte) 0);

            // 2. One single call across the FFM boundary!
            int count = spNative.fetchAllProcessData(buffer, maxCapacity);
            LOGGER.debug("Successfully retrieved {} processes.", count);

            for (int i = 0; i < count; i++) {
                int pid = (int) ProcessTransferData.VH_PID.get(buffer, 0L, i);
                assertTrue(pid >= 0, "PID should be greater than or equal to 0");
                int ppid = (int) ProcessTransferData.VH_PARENT_PID.get(buffer, 0L, i);
                assertTrue(pid >= 0, "PID should be greater than or equal to 0");
                int suspendStatus = (int) ProcessTransferData.VH_SUSPEND_STATUS.get(buffer, 0L, i);
                assertTrue(suspendStatus == 0 || suspendStatus == 1 || suspendStatus == 2, "suspendStatus should be 0 , 1 or 2");
                int numOfThreads = (int) ProcessTransferData.VH_NUM_OF_THREADS.get(buffer, 0L, i);
                assertTrue(numOfThreads >= 0, "numOfThreads should be greater than or equal to 0");
                int sessionId = (int) ProcessTransferData.VH_SESSION_ID.get(buffer, 0L, i);
                assertTrue(sessionId >= 0, "sessionId should be greater than or equal to 0");
                long memoryBytes = (long) ProcessTransferData.VH_MEMORY_BYTES.get(buffer, 0L, i);
                assertTrue(memoryBytes >= 0, "memoryBytes should be greater than or equal to 0");
                long createTime = (long) ProcessTransferData.VH_CREATE_TIME.get(buffer, 0L, i);
                assertTrue(createTime >= 0, "createTime should be greater than or equal to 0");
                long cpuTime = (long) ProcessTransferData.VH_CPU_TIME.get(buffer, 0L, i);
                assertTrue(cpuTime >= 0, "cpuTime should be greater than or equal to 0");
                String exeName = ProcessTransferData.getExeName(buffer, count, i);
                assertNotNull(exeName);

                if (i < 10) {
                    LOGGER.debug(String.format(
                            "PID: %-6d | PPID: %-6d | SuspendStatus: %d | nThreads: %-5d | sessionID: %d | RAM: %-12d | CreateTime: %-12d | CPU Time: %-12d | EXE: %s",
                            pid, ppid, suspendStatus, numOfThreads, sessionId, memoryBytes, createTime, cpuTime,
                            exeName));
                }
            }
        }
    }

    @Test
    void testCheckProcessSuspendCount() throws Throwable {
        SpNative spNative = SpNative.getInstance();
        ProcessBuilder pb = new ProcessBuilder("ping", "-n", "20", "127.0.0.1");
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
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment isSuspended = arena.allocate(java.lang.foreign.ValueLayout.JAVA_INT);
            boolean success = spNative.checkProcessSuspendCount((int) pid, isSuspended);
            assertTrue(success, "checkProcessSuspendCount should succeed for current process");
            int suspendedVal = isSuspended.get(java.lang.foreign.ValueLayout.JAVA_INT, 0);
            assertTrue(suspendedVal == 0 || suspendedVal == 1, "suspendedVal should be 0 or 1");
        }
        if (p.isAlive()) {
            p.destroy(); // Try graceful shutdown first
            if (!p.waitFor(2, TimeUnit.SECONDS)) {
                p.destroyForcibly();
            }
        }
    }

    @Test
    void testGetLastError() {
        SpNative spNative = SpNative.getInstance();
        int err = spNative.getLastError();
        assertTrue(err >= 0, "Last error should be >= 0");
    }

    @Test
    void testIsTaskEnabled() throws Throwable {
        SpNative spNative = SpNative.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            final String taskName = "NandShift Silencer Core";
            MemorySegment aTaskName = arena.allocateFrom(taskName, StandardCharsets.UTF_16LE);
            MemorySegment isRegistered = arena.allocate(ValueLayout.JAVA_INT);
            if(!spNative.isTaskRegistered(aTaskName, isRegistered)) {
                LOGGER.error("spNative.isTaskRegistered returned false");
                return;
            }
            if(isRegistered.get(ValueLayout.JAVA_INT, 0) != 1) {
                LOGGER.info("task ({}) is not registered", taskName);
                return;
            }

            MemorySegment isEnabled = arena.allocate(ValueLayout.JAVA_INT);

            boolean success = spNative.isTaskEnabled(aTaskName, isEnabled);
            assertTrue(success, "IsTaskEnabled should return true");
            LOGGER.info("{} is enabled: {}", taskName, isEnabled.get(ValueLayout.JAVA_INT, 0) == 1);
        }
    }

    @Test
    void testIsTaskEnabledInvalidTask() throws Throwable {
        SpNative spNative = SpNative.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            final String taskName = "NandShift Silencer Corexxxxxxxxxxxxx";
            MemorySegment aTaskName = arena.allocateFrom(taskName, StandardCharsets.UTF_16LE);
            MemorySegment isEnabled = arena.allocate(ValueLayout.JAVA_INT);

            boolean success = spNative.isTaskEnabled(aTaskName, isEnabled);
            assertTrue(!success, "IsTaskEnabled should return false");
            assertTrue(isEnabled.get(ValueLayout.JAVA_INT, 0) == 0, "isEnabled should be false");
        }
    }

    @Test
    void testIsTaskRegistered() throws Throwable {
        SpNative spNative = SpNative.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            final String taskName = "NandShift Silencer Core";
            MemorySegment aTaskName = arena.allocateFrom(taskName, StandardCharsets.UTF_16LE);
            MemorySegment isRegistered = arena.allocate(ValueLayout.JAVA_INT);
            boolean success = spNative.isTaskRegistered(aTaskName, isRegistered);
            assertTrue(success, "IsTaskRegistered should return true");
            LOGGER.info("{} is registered: {}", taskName, isRegistered.get(ValueLayout.JAVA_INT, 0) == 1);
        }
    }

    @Test
    void testSetTaskEnabled() throws Throwable {
        SpNative spNative = SpNative.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            final String taskName = "NandShift Silencer Core";
            MemorySegment aTaskName = arena.allocateFrom(taskName, StandardCharsets.UTF_16LE);
            boolean success = spNative.setTaskEnabled(aTaskName, true);
            LOGGER.info("SetTaskEnabled returned {}", success);
        }
    }
}