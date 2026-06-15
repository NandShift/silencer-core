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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.nativeapi.win32.struct.FileTime;
import com.nandshift.silencercore.nativeapi.win32.struct.Processentry32W;

@EnabledOnOs(OS.WINDOWS)
public class Kernel32Test {
    private static final Logger LOGGER = LoggerFactory.getLogger(Kernel32Test.class);

    @Test
    void testBasicKernel32Functions() throws Throwable {
        MemorySegment hProcess = null;
        Kernel32 k32 = Kernel32.getInstance();
        Arena arena = Arena.ofConfined();
        try {

            // Test GetCurrentProcessId
            int pid = k32.getCurrentProcessId();
            assertTrue(pid > 0, "PID should be greater than 0");

            // Test GetTickCount64
            long ticks = k32.getTickCount64();
            LOGGER.debug("GetTickCount64, System Uptime: {} ms", ticks);
            assertTrue(ticks > 0, "Tick count should be greater than 0");

            // Test OpenProcess (opening self)
            hProcess = k32.openProcess(Win32Const.ProcessAccess.PROCESS_ALL_ACCESS, false, pid);
            assertNotNull(hProcess);
            assertNotEquals(0L, hProcess.address(), "Handle should not be NULL");

            // Test ReadProcessMemory (reading from own memory)
            // 1. Allocate a value
            MemorySegment source = arena.allocate(ValueLayout.JAVA_INT);
            source.set(ValueLayout.JAVA_INT, 0, 9999);

            // 2. Allocate a buffer to read into
            MemorySegment dest = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment bytesRead = arena.allocate(ValueLayout.JAVA_INT);

            // 3. Read
            assertTrue(k32.readProcessMemory(hProcess, source, dest,
                    ValueLayout.JAVA_INT.byteSize(), bytesRead));

            assertEquals(4, bytesRead.get(ValueLayout.JAVA_INT, 0));
            assertEquals(9999, dest.get(ValueLayout.JAVA_INT, 0));

        } finally {
            // Test CloseHandle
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
    void testQueryFullProcessImageName() throws Throwable {
        MemorySegment hProcess = null;
        Kernel32 k32 = Kernel32.getInstance();
        Arena arena = Arena.ofConfined();
        try {
            int pid = k32.getCurrentProcessId();

            hProcess = k32.openProcess(Win32Const.ProcessAccess.PROCESS_QUERY_LIMITED_INFORMATION, false,
                    pid);
            assertNotNull(hProcess);
            assertNotEquals(0L, hProcess.address(), "Should be able to open process handle");

            int bufferSize = 260; // MAX_PATH
            MemorySegment lpExeName = arena.allocate(bufferSize * ValueLayout.JAVA_CHAR.byteSize());
            MemorySegment lpdwSize = arena.allocate(ValueLayout.JAVA_INT);
            lpdwSize.set(ValueLayout.JAVA_INT, 0, bufferSize);

            boolean result = k32.queryFullProcessImageNameW(hProcess, 0, lpExeName, lpdwSize);

            assertTrue(result, "queryFullProcessImageName should succeed");

            int actualSize = lpdwSize.get(ValueLayout.JAVA_INT, 0);
            assertTrue(actualSize > 0, "Actual size should be greater than 0");

            String exePath = lpExeName.getString(0, java.nio.charset.StandardCharsets.UTF_16LE);
            LOGGER.debug("Full Process Image Name: {}", exePath);
            assertNotNull(exePath);
            assertTrue(exePath.toLowerCase().endsWith(".exe"), "Path should end with .exe");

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
    void testToolHelp32Snapshot() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Kernel32 k32 = Kernel32.getInstance();
            int myPid = k32.getCurrentProcessId();

            // TH32CS_SNAPPROCESS = 0x00000002
            MemorySegment hSnapshot = k32.createToolHelp32Snapshot(
                    Win32Const.CreateToolHelp32SnapshotFlags.TH32CS_SNAPPROCESS, 0);
            assertNotEquals(-1L, hSnapshot.address(), "Snapshot handle should be valid");

            MemorySegment pe32 = arena.allocate(Processentry32W.STRUCT);
            pe32.fill((byte) 0);

            // Initialize dwSize (Required by Process32First)
            Processentry32W.VH_DW_SIZE.set(pe32, 0L, (int) Processentry32W.STRUCT.byteSize());

            boolean result = k32.process32FirstW(hSnapshot, pe32);
            boolean foundSelf = false;

            LOGGER.debug("Start Searching for my PID");
            LOGGER.debug("myPid: {}", myPid);

            while (result) {
                int pid = (int) Processentry32W.VH_TH32PROCESS_ID.get(pe32, 0L);
                LOGGER.debug("pid: {}", pid);
                String exeName = Processentry32W.getSzExeFile(pe32);
                LOGGER.debug("exeName: {}", exeName);

                if (pid == myPid) {
                    foundSelf = true;
                    break;
                }
                result = k32.process32NextW(hSnapshot, pe32);
            }

            LOGGER.debug("Finished Searching for my PID");

            assertTrue(k32.closeHandle(hSnapshot), "CloseHandle should succeed");
            assertTrue(foundSelf, "Should have found myself in the snapshot");
        }
    }

    @Test
    void testGetLastError() throws Throwable {
        try (@SuppressWarnings("unused")
        Arena arena = Arena.ofConfined()) {
            Kernel32 k32 = Kernel32.getInstance();
            // Use an invalid PID to force an error
            int invalidPid = 999999999;
            MemorySegment hProcess = k32.openProcess(Win32Const.ProcessAccess.PROCESS_ALL_ACCESS, false, invalidPid);
            assertTrue(MemorySegment.NULL.equals(hProcess));
            int error = k32.getLastError();
            assertTrue(error > 0, "GetLastError should return non-zero error code on failure");
        }
    }

    @Test
    void testGetExitCodeProcess() throws Throwable {
        ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", "exit 42");
        Process p = pb.start();
        long pid = p.pid();
        Kernel32 k32 = Kernel32.getInstance();
        MemorySegment hProcess = null;
        Arena arena = Arena.ofConfined();
        try {
            hProcess = k32.openProcess(Win32Const.ProcessAccess.PROCESS_QUERY_INFORMATION, false,
                    (int) pid);
            assertNotEquals(0L, hProcess.address(), "Should be able to open process handle");

            p.waitFor();
            MemorySegment lpExitCode = arena.allocate(ValueLayout.JAVA_INT);

            assertTrue(k32.getExitCodeProcess(hProcess, lpExitCode));
            assertEquals(42, lpExitCode.get(ValueLayout.JAVA_INT, 0), "Exit code should match");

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
    void testIsProcessCritical() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        MemorySegment hProcess = null;
        Arena arena = Arena.ofConfined();
        try {
            int pid = k32.getCurrentProcessId();
            // PROCESS_QUERY_INFORMATION is needed for IsProcessCritical
            hProcess = k32.openProcess(Win32Const.ProcessAccess.PROCESS_QUERY_INFORMATION, false, pid);
            assertNotNull(hProcess);
            assertNotEquals(0L, hProcess.address());

            MemorySegment pCritical = arena.allocate(ValueLayout.JAVA_INT);
            boolean result = k32.isProcessCritical(hProcess, pCritical);

            assertTrue(result, "IsProcessCritical should return true (success)");
            int isCritical = pCritical.get(ValueLayout.JAVA_INT, 0);
            // Current process (Java/Gradle) should NOT be critical
            assertEquals(0, isCritical, "Current process should not be critical");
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
    void testGetProcessTimes() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        MemorySegment hProcess = null;
        Arena arena = Arena.ofConfined();
        try {
            int pid = k32.getCurrentProcessId();
            hProcess = k32.openProcess(Win32Const.ProcessAccess.PROCESS_QUERY_LIMITED_INFORMATION, false, pid);
            assertNotEquals(0L, hProcess.address());

            MemorySegment lpCreationTime = arena.allocate(FileTime.STRUCT);
            MemorySegment lpExitTime = arena.allocate(FileTime.STRUCT);
            MemorySegment lpKernelTime = arena.allocate(FileTime.STRUCT);
            MemorySegment lpUserTime = arena.allocate(FileTime.STRUCT);

            boolean result = k32.getProcessTimes(hProcess, lpCreationTime, lpExitTime, lpKernelTime, lpUserTime);
            assertTrue(result, "GetProcessTimes should succeed");

            // Creation time should not be zero
            int low = (int) FileTime.VH_DW_LOW_DATE_TIME.get(lpCreationTime, 0L);
            int high = (int) FileTime.VH_DW_HIGH_DATE_TIME.get(lpCreationTime, 0L);
            assertTrue(low != 0 || high != 0, "Creation time should be non-zero");

        } finally {
            try {
                if (hProcess != null && !MemorySegment.NULL.equals(hProcess)) {
                    k32.closeHandle(hProcess);
                }
            } finally {
                arena.close();
            }
        }
    }

    @Test
    void testFormatMessageW() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment buffer = arena.allocate(1024);
            int flags = Win32Const.FORMAT_MESSAGE_FROM_SYSTEM | Win32Const.FORMAT_MESSAGE_IGNORE_INSERTS;

            // Error 2: ERROR_FILE_NOT_FOUND
            int length = k32.formatMessageW(flags, MemorySegment.NULL, 2, 0, buffer, 512, MemorySegment.NULL);
            assertTrue(length > 0, "FormatMessageW should succeed");

            String message = buffer.getString(0, java.nio.charset.StandardCharsets.UTF_16LE).trim();
            LOGGER.debug("Error 2 message: {}", message);
            assertNotNull(message);
            assertTrue(message.length() > 0);
        }
    }

    @Test
    void testGetSystemDirectoryW() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            int bufferSize = 260;
            MemorySegment lpBuffer = arena.allocate(bufferSize * ValueLayout.JAVA_CHAR.byteSize());
            int length = k32.getSystemDirectoryW(lpBuffer, bufferSize);

            assertTrue(length > 0, "GetSystemDirectoryW should succeed");
            String path = lpBuffer.getString(0, java.nio.charset.StandardCharsets.UTF_16LE).trim();
            LOGGER.debug("System Directory: {}", path);
            assertTrue(path.toLowerCase().contains("system32"));
        }
    }

    @Test
    void testGetWindowsDirectoryW() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            int bufferSize = 260;
            MemorySegment lpBuffer = arena.allocate(bufferSize * ValueLayout.JAVA_CHAR.byteSize());
            int length = k32.getWindowsDirectoryW(lpBuffer, bufferSize);

            assertTrue(length > 0, "GetWindowsDirectoryW should succeed");
            String path = lpBuffer.getString(0, java.nio.charset.StandardCharsets.UTF_16LE).trim();
            LOGGER.debug("Windows Directory: {}", path);
            assertTrue(path.toLowerCase().contains("windows"));
        }
    }

    @Test
    void testGetConsoleWindow() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        MemorySegment hWnd = k32.getConsoleWindow();
        // hWnd can be NULL if no console is attached, which is fine.
        LOGGER.debug("Console Window Handle: {}", hWnd);
    }

    @Test
    void testGetModuleHandleW() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            // Passing NULL returns the handle to the file used to create the calling process (.exe)
            MemorySegment hModule = k32.getModuleHandleW(MemorySegment.NULL);
            assertNotNull(hModule);
            assertNotEquals(0L, hModule.address());

            MemorySegment kernel32Name = arena.allocateFrom("kernel32.dll", java.nio.charset.StandardCharsets.UTF_16LE);
            hModule = k32.getModuleHandleW(kernel32Name);
            assertNotNull(hModule);
            assertNotEquals(0L, hModule.address());
        }
    }

    @Test
    void testGetSystemTimes() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment lpIdleTime = arena.allocate(FileTime.STRUCT);
            MemorySegment lpKernelTime = arena.allocate(FileTime.STRUCT);
            MemorySegment lpUserTime = arena.allocate(FileTime.STRUCT);

            boolean result = k32.getSystemTimes(lpIdleTime, lpKernelTime, lpUserTime);
            assertTrue(result, "GetSystemTimes should succeed");

            long idle = toLong(lpIdleTime);
            long kernel = toLong(lpKernelTime);
            long user = toLong(lpUserTime);

            assertTrue(idle > 0);
            assertTrue(kernel > 0);
            assertTrue(user > 0);
        }
    }

    @Test
    void testCreateMutexW() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment lpName = arena.allocateFrom("SilencerCore_Test_Mutex",
                    java.nio.charset.StandardCharsets.UTF_16LE);
            MemorySegment hMutex = k32.createMutexW(MemorySegment.NULL, false, lpName);
            assertNotNull(hMutex);
            assertNotEquals(0L, hMutex.address());

            assertTrue(k32.closeHandle(hMutex));
        }
    }

    @Test
    void testCloseHandleSilently() throws Throwable {
        Kernel32 k32 = Kernel32.getInstance();
        // Should not throw even with NULL
        k32.closeHandleSilently(MemorySegment.NULL);
        k32.closeHandleSilently(null);

        int pid = k32.getCurrentProcessId();
        MemorySegment hProcess = k32.openProcess(Win32Const.ProcessAccess.PROCESS_QUERY_LIMITED_INFORMATION, false,
                pid);
        k32.closeHandleSilently(hProcess);
    }

    private static long toLong(MemorySegment fileTime) {
        int low = (int) FileTime.VH_DW_LOW_DATE_TIME.get(fileTime, 0L);
        int high = (int) FileTime.VH_DW_HIGH_DATE_TIME.get(fileTime, 0L);
        return ((long) high << 32) | (low & 0xFFFFFFFFL);
    }
}
