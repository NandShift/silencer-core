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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.models.Theme;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;

public class MiscHelperTest {
    private static final Logger LOGGER = LoggerFactory.getLogger(MiscHelperTest.class);

    @Test
    void testGetConfigDir() {
        String configDir = MiscHelper.getConfigDir();
        assertThat(configDir).isNotNull();
        assertThat(configDir).contains("SilencerCore");
    }

    @Test
    void testGetSafeIntProperty() {
        // Valid key from constant.properties
        int value = MiscHelper.getSafeIntProperty("max.capacity.process.list", 1000);
        assertThat(value).isEqualTo(2000);

        // Invalid key
        int defaultValue = MiscHelper.getSafeIntProperty("non.existent.key", 500);
        assertThat(defaultValue).isEqualTo(500);

        // Invalid value (not an integer)
        int defaultValue2 = MiscHelper.getSafeIntProperty("config.filename", 123);
        assertThat(defaultValue2).isEqualTo(123);
    }

    @Test
    void testGetEnumFromString() {
        // Valid value
        Theme theme = MiscHelper.getEnumFromString(Theme.class, "DARK", Theme.LIGHT);
        assertThat(theme).isEqualTo(Theme.DARK);

        // Invalid value
        Theme theme2 = MiscHelper.getEnumFromString(Theme.class, "INVALID", Theme.LIGHT);
        assertThat(theme2).isEqualTo(Theme.LIGHT);

        // Null value
        Theme theme3 = MiscHelper.getEnumFromString(Theme.class, null, Theme.DARK);
        assertThat(theme3).isEqualTo(Theme.DARK);
    }

    @Test
    void testGetErrorMessageSuccess() throws Throwable {
        @SuppressWarnings("null")
        Kernel32 kernel32 = mock(Kernel32.class);

        // Mock success case (errorCode == 0)
        assertThat(MiscHelper.getErrorMessage(0, kernel32)).isEqualTo("Success");

        // Mock formatMessageW success
        when(kernel32.formatMessageW(anyInt(), any(), eq(2), anyInt(), any(MemorySegment.class), anyInt(), any()))
                .thenAnswer(invocation -> {
                    MemorySegment buffer = invocation.getArgument(4);
                    String errorMessage = "File not found";
                    buffer.setString(0, errorMessage, StandardCharsets.UTF_16LE);
                    return errorMessage.length();
                });

        String message = MiscHelper.getErrorMessage(2, kernel32);
        assertThat(message).isEqualTo("File not found");
    }

    @Test
    void testGetErrorMessageFailure() throws Throwable {
        @SuppressWarnings("null")
        Kernel32 kernel32 = mock(Kernel32.class);

        // Mock formatMessageW failure (returns 0)
        when(kernel32.formatMessageW(anyInt(), any(), anyInt(), anyInt(), any(MemorySegment.class), anyInt(), any()))
                .thenReturn(0);

        String message = MiscHelper.getErrorMessage(999, kernel32);
        assertThat(message).contains("Unknown Win32 Error Code: 999");
    }

    @Test
    void testGetErrorMessageException() throws Throwable {
        @SuppressWarnings("null")
        Kernel32 kernel32 = mock(Kernel32.class);

        // Mock formatMessageW throwing exception
        when(kernel32.formatMessageW(anyInt(), any(), anyInt(), anyInt(), any(MemorySegment.class), anyInt(), any()))
                .thenThrow(new RuntimeException("Native call failed"));

        String message = MiscHelper.getErrorMessage(123, kernel32);
        assertThat(message).contains("Failed to format error code: 123");
    }

    @Test
    void testParseIntSafely() {
        assertThat(MiscHelper.parseIntSafely("123", 0)).isEqualTo(123);
        assertThat(MiscHelper.parseIntSafely("abc", 5)).isEqualTo(5);
        assertThat(MiscHelper.parseIntSafely(null, 10)).isEqualTo(10);
    }

    @Test
    void testIsNotBlank() {
        assertThat(MiscHelper.isNotBlank("test")).isTrue();
        assertThat(MiscHelper.isNotBlank("   ")).isFalse();
        assertThat(MiscHelper.isNotBlank("")).isFalse();
        assertThat(MiscHelper.isNotBlank(null)).isFalse();
    }

    @Test
    void testEquals() {
        assertThat(MiscHelper.equals("a", "a")).isTrue();
        assertThat(MiscHelper.equals(null, null)).isTrue();
        assertThat(MiscHelper.equals("a", null)).isFalse();
        assertThat(MiscHelper.equals(null, "a")).isFalse();
        assertThat(MiscHelper.equals("a", "b")).isFalse();
    }

    @Test
    void testExtractNumber() {
        assertThat(MiscHelper.extractNumber("abc123def")).isEqualTo(123);
        assertThat(MiscHelper.extractNumber(null)).isEqualTo(-1);
        assertThat(MiscHelper.extractNumber("abc")).isEqualTo(-1);
    }

    @Test
    void testSaveContentToFile() throws Exception {
        Path tempFile = Files.createTempFile("misc_helper_test", ".txt");
        try {
            MiscHelper.saveContentToFile(tempFile.toString(), "test content");
            String content = Files.readString(tempFile);
            assertThat(content).isEqualTo("test content");
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @Test
    void testGetWindowsBuildNumber() {
        int buildNumber = MiscHelper.getWindowsBuildNumber();
        LOGGER.debug("Windows Build Number: {}", buildNumber);
        assertThat(buildNumber).isGreaterThanOrEqualTo(0);
    }

    @Test
    void testGetMachineGuid() {
        String guid = MiscHelper.getMachineGuid("fallback");
        LOGGER.debug("Machine GUID: {}", guid);
        assertThat(guid).isNotNull();
    }

    @Test
    void testLogHeapUsage() {
        MiscHelper.logHeapUsage();
    }

    @Test
    void testGetStringSafely() {
        try (Arena arena = Arena.ofConfined()) {
            String original = "Hello World";
            byte[] bytes = original.getBytes(StandardCharsets.UTF_8);
            MemorySegment ms = arena.allocate(bytes.length);
            MemorySegment.copy(bytes, 0, ms, ValueLayout.JAVA_BYTE, 0, bytes.length);
            String result = MiscHelper.getStringSafely(ms, StandardCharsets.UTF_8);
            assertThat(result).isEqualTo(original);
        }
    }
}
