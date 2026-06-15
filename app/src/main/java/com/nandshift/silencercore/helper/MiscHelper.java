/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.helper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.ResourceBundle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;

/**
 * Groups miscellaneous helper methods.
 */
public class MiscHelper {
    private static final Logger LOGGER = LoggerFactory.getLogger(MiscHelper.class);
    private static final Logger HEAP_LOGGER = LoggerFactory.getLogger("HeapMonitor");

    private static final String KEY_CONFIG_DIR = "config.dir";

    private static final ResourceBundle properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);

    private MiscHelper() {
    }

    public static String getConfigDir() {
        return System.getenv("LOCALAPPDATA") + "\\" + properties.getString(KEY_CONFIG_DIR);
    }

    public static int getSafeIntProperty(String key, int defaultValue) {
        try {
            String value = properties.getString(key);
            return Integer.parseInt(value);
        } catch (Exception e) {
            LOGGER.warn("Failed to parse integer property for key: {}. Using default: {}", key, defaultValue);
            return defaultValue;
        }
    }

    public static int parseIntSafely(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static boolean isNotEmpty(String str) {
        return str != null && !str.isEmpty();
    }

    public static boolean isNotBlank(String str) {
        return str != null && !str.isBlank();
    }

    public static boolean equals(String str1, String str2) {
        if (str1 == null && str2 == null) {
            return true;
        }
        if (str1 == null || str2 == null) {
            return false;
        }
        return str1.equals(str2);
    }

    public static <E extends Enum<E>> E getEnumFromString(Class<E> enumClass, String value, E defaultValue) {
        if (value == null) {
            return Objects.requireNonNull(defaultValue, "defaultValue cannot be null");
        }
        try {
            return Enum.valueOf(enumClass, value);
        } catch (IllegalArgumentException e) {
            return Objects.requireNonNull(defaultValue, "defaultValue cannot be null");
        }
    }

    /**
     * Translates a Win32 Error Code into a human-readable OS localized string.
     * 
     * @param errorCode
     * @param kernel32
     * @return
     */
    public static String getErrorMessage(int errorCode, Kernel32 kernel32) {
        if (errorCode == 0)
            return "Success";

        try (Arena arena = Arena.ofConfined()) {
            final int nSize = 512;
            MemorySegment buffer = arena.allocate(nSize * 2);

            int flags = Win32Const.FORMAT_MESSAGE_FROM_SYSTEM | Win32Const.FORMAT_MESSAGE_IGNORE_INSERTS;

            int length = kernel32.formatMessageW(flags, MemorySegment.NULL, errorCode, 0, buffer, nSize,
                    MemorySegment.NULL);

            if (length > 0) {
                return buffer.getString(0, StandardCharsets.UTF_16LE).trim();
            } else {
                return "Unknown Win32 Error Code: " + errorCode;
            }
        } catch (Throwable t) {
            LOGGER.error("Failed to format error code: {}", errorCode, t);
            return "Failed to format error code: " + errorCode;
        }
    }

    public static void saveContentToFile(String filePath, String content) throws IOException {
        Path targetPath = Paths.get(filePath);
        Path tempPath = Paths.get(filePath + ".tmp");
        Files.writeString(tempPath, content, StandardCharsets.UTF_8);
        Files.move(tempPath, targetPath, StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Reads the current Windows OS Build number from the registry via command line.
     */
    public static int getWindowsBuildNumber() {
        try {
            ProcessBuilder pb = new ProcessBuilder("reg", "query",
                    "HKLM\\SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion", "/v", "CurrentBuild");
            Process process = pb.start();
            pb.redirectErrorStream(true);
            int exitCode = process.waitFor();
            if (exitCode == 0) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.contains("CurrentBuild")) {
                            String[] parts = line.trim().split("\\s+");
                            return Integer.parseInt(parts[parts.length - 1]);
                        }
                    }
                }
            } else {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        LOGGER.warn("reg query (CurrentBuild) output: {}", line.trim());
                    }
                }
                LOGGER.error("Failed to read Windows Build number. Exit code: {}", exitCode);
            }
        } catch (Exception e) {
            LOGGER.warn("Exception occurs while reading Windows Build number.", e);
        }
        LOGGER.warn("Could not determine Windows Build number.");
        return 0;
    }

    public static int extractNumber(String str) {
        if (str == null)
            return -1;
        String number = str.replaceAll("[^0-9]", "");
        try {
            return Integer.parseInt(number);
        } catch (NumberFormatException e) {
            LOGGER.warn("Could not parse number. {}", number);
            return -1;
        }
    }

    public static String getMachineGuid(String fallback) {
        String machineGuid = fallback;

        try {
            ProcessBuilder pb = new ProcessBuilder("reg", "query",
                    "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid");
            Process process = pb.start();
            pb.redirectErrorStream(true);
            int exitCode = process.waitFor();
            if (exitCode == 0) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.contains("MachineGuid")) {
                            String[] parts = line.trim().split("\\s+");
                            machineGuid = parts[parts.length - 1];
                            break;
                        }
                    }
                }
            } else {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        LOGGER.warn("reg query (MachineGuid) output: {}", line.trim());
                    }
                }
                LOGGER.error("Failed to read MachineGuid. Exit code: {}", exitCode);
            }
        } catch (Exception e) {
            LOGGER.warn("Could not read MachineGuid, using fallback.", e);
        }
        return machineGuid;
    }

    public static void logHeapUsage() {
        if (HEAP_LOGGER.isInfoEnabled()) {
            Runtime runtime = Runtime.getRuntime();
            long maxMem = runtime.maxMemory() / (1024 * 1024);
            long allocatedMem = runtime.totalMemory() / (1024 * 1024);
            long freeMem = runtime.freeMemory() / (1024 * 1024);
            long usedMem = allocatedMem - freeMem;

            HEAP_LOGGER.info("Heap Stats [Used: {} MB | Allocated: {} MB | Max: {} MB]",
                    usedMem, allocatedMem, maxMem);
        }
    }

    public static String getStringSafely(MemorySegment ms, Charset charset) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment copy = arena.allocate(ms.byteSize() + 2);
            copy.fill((byte) 0);
            copy.copyFrom(ms);
            return copy.getString(0L, charset);
        }
    }
}
