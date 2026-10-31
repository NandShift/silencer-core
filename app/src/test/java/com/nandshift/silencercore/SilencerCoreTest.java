/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Shell32;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;

import ch.qos.logback.classic.LoggerContext;

public class SilencerCoreTest {

    private MockedStatic<MiscHelper> mockedMiscHelper;
    private MockedStatic<Kernel32> mockedKernel32;
    private MockedStatic<Shell32> mockedShell32;
    private MockedStatic<ConfigManager> mockedConfigManager;

    @SuppressWarnings("null")
    @BeforeEach
    void setUp() {
        mockedMiscHelper = mockStatic(MiscHelper.class);
        mockedKernel32 = mockStatic(Kernel32.class);
        mockedShell32 = mockStatic(Shell32.class);
        mockedConfigManager = mockStatic(ConfigManager.class);
    }

    @AfterEach
    void tearDown() {
        mockedMiscHelper.close();
        mockedKernel32.close();
        mockedShell32.close();
        mockedConfigManager.close();
    }

    @Test
    void testCheckOS_Supported() throws Throwable {
        mockedMiscHelper.when(MiscHelper::getWindowsBuildNumber).thenReturn(10240);

        Method checkOSMethod = SilencerCore.class.getDeclaredMethod("checkOS");
        checkOSMethod.setAccessible(true);
        checkOSMethod.invoke(null);

        Field isOSsupportedField = SilencerCore.class.getDeclaredField("isOSsupported");
        isOSsupportedField.setAccessible(true);
        boolean isSupported = (boolean) isOSsupportedField.get(null);

        assertThat(isSupported).isTrue();
    }

    @Test
    void testCheckOS_Unsupported() throws Throwable {
        mockedMiscHelper.when(MiscHelper::getWindowsBuildNumber).thenReturn(10239);

        Method checkOSMethod = SilencerCore.class.getDeclaredMethod("checkOS");
        checkOSMethod.setAccessible(true);
        checkOSMethod.invoke(null);

        Field isOSsupportedField = SilencerCore.class.getDeclaredField("isOSsupported");
        isOSsupportedField.setAccessible(true);
        boolean isSupported = (boolean) isOSsupportedField.get(null);

        assertThat(isSupported).isFalse();
    }

    @Test
    void testGetMessage() throws Throwable {
        // Fallback case
        Method getMessageMethod = SilencerCore.class.getDeclaredMethod("getMessage", String.class, String.class);
        getMessageMethod.setAccessible(true);

        String message = (String) getMessageMethod.invoke(null, "non.existent.key", "fallback_message");
        assertThat(message).isEqualTo("fallback_message");
    }

    @Test
    void testGetMessageWithParam() throws Throwable {
        // Fallback case
        Method getMessageMethod = SilencerCore.class.getDeclaredMethod("getMessage", String.class, String.class,
                String.class);
        getMessageMethod.setAccessible(true);

        String message = (String) getMessageMethod.invoke(null, "non.existent.key", "fallback {0}", "param");
        assertThat(message).isEqualTo("fallback param");
    }

    @Test
    void testLogSystemEnvironment() throws Throwable {
        Method logSystemEnvironmentMethod = SilencerCore.class.getDeclaredMethod("logSystemEnvironment");
        logSystemEnvironmentMethod.setAccessible(true);
        logSystemEnvironmentMethod.invoke(null);
        // It's a void method that logs, if it doesn't throw we assume success
    }

    @Test
    void testWriteEmergencyLog() throws Throwable {
        String testMessage = "Test emergency log message";
        Method writeEmergencyLogMethod = SilencerCore.class.getDeclaredMethod("writeEmergencyLog", String.class);
        writeEmergencyLogMethod.setAccessible(true);
        writeEmergencyLogMethod.invoke(null, testMessage);

        Path logPath = Paths.get(System.getProperty("java.io.tmpdir"), "silencer-uninstall.log");
        assertThat(Files.exists(logPath)).isTrue();
        String content = Files.readString(logPath);
        assertThat(content).contains(testMessage);

        // Clean up
        Files.deleteIfExists(logPath);
    }

    @Test
    void testWriteEmergencyLogWithThrowable() throws Throwable {
        String testMessage = "Test emergency log message with error";
        Throwable t = new RuntimeException("Test Exception");

        Method writeEmergencyLogMethod = SilencerCore.class.getDeclaredMethod("writeEmergencyLog", String.class,
                Throwable.class);
        writeEmergencyLogMethod.setAccessible(true);
        writeEmergencyLogMethod.invoke(null, testMessage, t);

        Path logPath = Paths.get(System.getProperty("java.io.tmpdir"), "silencer-uninstall.log");
        assertThat(Files.exists(logPath)).isTrue();
        String content = Files.readString(logPath);
        assertThat(content).contains(testMessage);
        assertThat(content).contains("Test Exception");

        // Clean up
        Files.deleteIfExists(logPath);
    }

    @SuppressWarnings("null")
    @Test
    void testLockInstanceMutexSuccess() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Kernel32 kernel32 = mock(Kernel32.class);
            mockedKernel32.when(Kernel32::getInstance).thenReturn(kernel32);

            MemorySegment dummyMutex = arena.allocate(8);
            when(kernel32.createMutexW(ArgumentMatchers.any(), ArgumentMatchers.eq(true), ArgumentMatchers.any()))
                    .thenReturn(dummyMutex);
            when(kernel32.getLastError()).thenReturn(0);

            Method method = SilencerCore.class.getDeclaredMethod("lockInstanceMutex");
            method.setAccessible(true);
            method.invoke(null);

            Field lockedField = SilencerCore.class.getDeclaredField("instanceMutexLocked");
            lockedField.setAccessible(true);
            boolean locked = (boolean) lockedField.get(null);

            assertThat(locked).isTrue();
        }
    }

    @SuppressWarnings("null")
    @Test
    void testLockInstanceMutexAlreadyExists() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Kernel32 kernel32 = mock(Kernel32.class);
            mockedKernel32.when(Kernel32::getInstance).thenReturn(kernel32);

            MemorySegment dummyMutex = arena.allocate(8);
            when(kernel32.createMutexW(ArgumentMatchers.any(), ArgumentMatchers.eq(true), ArgumentMatchers.any()))
                    .thenReturn(dummyMutex);
            when(kernel32.getLastError()).thenReturn(Win32Const.ERROR_ALREADY_EXISTS);

            Method method = SilencerCore.class.getDeclaredMethod("lockInstanceMutex");
            method.setAccessible(true);
            method.invoke(null);

            Field lockedField = SilencerCore.class.getDeclaredField("instanceMutexLocked");
            lockedField.setAccessible(true);
            boolean locked = (boolean) lockedField.get(null);

            assertThat(locked).isFalse();
        }
    }

    @SuppressWarnings("null")
    @Test
    void testRegisterAumidSuccess() throws Throwable {
        Shell32 shell32 = mock(Shell32.class);
        mockedShell32.when(Shell32::getInstance).thenReturn(shell32);

        when(shell32.setCurrentProcessExplicitAppUserModelID(ArgumentMatchers.any()))
                .thenReturn(Win32Const.HRESULT_S_OK);

        Method method = SilencerCore.class.getDeclaredMethod("registerAumid");
        method.setAccessible(true);
        method.invoke(null);

        Field registeredField = SilencerCore.class.getDeclaredField("isAumidRegistered");
        registeredField.setAccessible(true);
        boolean registered = (boolean) registeredField.get(null);

        assertThat(registered).isTrue();
    }

    @SuppressWarnings("null")
    @Test
    void testRegisterAumidFailure() throws Throwable {
        Shell32 shell32 = mock(Shell32.class);
        mockedShell32.when(Shell32::getInstance).thenReturn(shell32);

        when(shell32.setCurrentProcessExplicitAppUserModelID(ArgumentMatchers.any()))
                .thenReturn(-1);

        Method method = SilencerCore.class.getDeclaredMethod("registerAumid");
        method.setAccessible(true);
        method.invoke(null);

        Field registeredField = SilencerCore.class.getDeclaredField("isAumidRegistered");
        registeredField.setAccessible(true);
        boolean registered = (boolean) registeredField.get(null);

        assertThat(registered).isFalse();
    }

    @SuppressWarnings("null")
    @Test
    void testDeleteApplicationDataWithTempDirectory() throws Throwable {
        // Create a temporary directory to act as LOCALAPPDATA
        Path tempDir = Files.createTempDirectory("silencer-core-test-appdata");
        Path fileInTemp = tempDir.resolve("test.txt");
        Files.writeString(fileInTemp, "dummy");

        // Mock MiscHelper.getConfigDir to return the temp directory
        mockedMiscHelper.when(MiscHelper::getConfigDir).thenReturn(tempDir.toAbsolutePath().toString());

        Method deleteApplicationDataMethod = SilencerCore.class.getDeclaredMethod("deleteApplicationData");
        deleteApplicationDataMethod.setAccessible(true);

        // Ensure no exception is thrown
        deleteApplicationDataMethod.invoke(null);

        LoggerContext mockLoggerContext = mock(LoggerContext.class);
        try (MockedStatic<LoggerFactory> mockedLoggerFactory = mockStatic(LoggerFactory.class)) {
            mockedLoggerFactory.when(LoggerFactory::getILoggerFactory).thenReturn(mockLoggerContext);
            deleteApplicationDataMethod.invoke(null);
        }

        verify(mockLoggerContext).stop();
        assertThat(Files.exists(tempDir)).isFalse();
    }
}
