/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.models.RegistryRule;
import com.nandshift.silencercore.models.TelemetryTask;
import com.nandshift.silencercore.nativeapi.win32.Advapi32;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.SpNative;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;

/**
 * CRUD operations for the telemetry registry block.
 * 
 */
public class TelemetryBlocker {
    private static final Logger LOGGER = LoggerFactory.getLogger(TelemetryBlocker.class);

    private RuleEngine ruleEngine;
    private Advapi32 advapi32;
    private Kernel32 kernel32;
    private SpNative spNative;

    private static final TelemetryBlocker INSTANCE = new TelemetryBlocker();

    private TelemetryBlocker() {
    }

    public static TelemetryBlocker getInstance() {
        if (INSTANCE.advapi32 == null) {
            throw new IllegalStateException("TelemetryBlocker is not initialized yet.");
        }
        return INSTANCE;
    }

    public static void initialize(RuleEngine ruleEngine, Advapi32 advapi32, Kernel32 kernel32, SpNative spNative)
            throws InitializeException {
        try {
            LOGGER.info("Initializing TelemetryBlocker...");
            INSTANCE.ruleEngine = ruleEngine;
            INSTANCE.advapi32 = advapi32;
            INSTANCE.kernel32 = kernel32;
            INSTANCE.spNative = spNative;
            LOGGER.info("TelemetryBlocker initialized.");
        } catch (Throwable e) {
            throw new InitializeException(TelemetryBlocker.class.getName(), e);
        }
    }

    /**
     * Enforces the telemetry registry block based on the cloud-defined rule.
     * Uses RegCreateKeyExW to act as an UPSERT if the key is missing.
     * 
     * @param block
     * @return true if success
     */
    public boolean blockTelemetry(boolean block) throws Throwable {
        List<RegistryRule> rules = ruleEngine.getRegistryRules();
        List<TelemetryTask> tasks = ruleEngine.getTelemetryTasks();
        if ((rules == null || rules.isEmpty()) && (tasks == null || tasks.isEmpty())) {
            LOGGER.warn("Neither Registry Rules nor Telemetry Tasks are defined for this OS build.");
            return false;
        }
        boolean result = true;
        if (rules != null) {
            for (RegistryRule rule : rules) {
                boolean success = block ? writeTelemetryRegistry(rule.path(), rule.key(), rule.blockValue())
                        : disableTelemetryRegistry(rule);
                if (!success)
                    result = false;
            }
        }
        if (tasks != null) {
            for (TelemetryTask task : tasks) {
                boolean success = block ? disableTelemetryTask(task) : enableTelemetryTask(task);
                if (!success)
                    result = false;
            }
        }
        return result;
    }

    private boolean writeTelemetryRegistry(String path, String key, int blockValue) throws Throwable {
        MemorySegment openedKey = null;
        Arena arena = Arena.ofConfined();
        try {
            MemorySegment hRootKey = MemorySegment.ofAddress(Win32Const.RegistryKey.HKEY_LOCAL_MACHINE.getValue());
            MemorySegment lpSubKey = arena.allocateFrom(path, StandardCharsets.UTF_16LE);
            MemorySegment phkResult = arena.allocate(ValueLayout.ADDRESS);

            // UPSERT: Create the key if missing, otherwise open it.
            boolean success = advapi32.regCreateKeyExW(
                    hRootKey,
                    lpSubKey,
                    0,
                    MemorySegment.NULL,
                    0, // REG_OPTION_NON_VOLATILE
                    Win32Const.RegistryKeyAccess.KEY_WRITE,
                    MemorySegment.NULL,
                    phkResult,
                    MemorySegment.NULL);

            if (!success) {
                int lastError = advapi32.getLastError();
                LOGGER.error("RegCreateKeyExW failed with error code: {} - {}", lastError,
                        MiscHelper.getErrorMessage(lastError, kernel32));
                return false;
            }

            MemorySegment lpValueName = arena.allocateFrom(key, StandardCharsets.UTF_16LE);
            MemorySegment lpData = arena.allocate(ValueLayout.JAVA_INT);

            openedKey = phkResult.get(ValueLayout.ADDRESS, 0);
            lpData.set(ValueLayout.JAVA_INT, 0, blockValue);

            success = advapi32.regSetValueExW(
                    openedKey,
                    lpValueName,
                    0,
                    Win32Const.RegistryValueType.REG_DWORD,
                    lpData,
                    (int) lpData.byteSize());

            if (!success) {
                int lastError = advapi32.getLastError();
                LOGGER.error("RegSetValueExW failed with error code: {} - {}", lastError,
                        MiscHelper.getErrorMessage(lastError, kernel32));
                return false;
            }

        } finally {
            advapi32.regCloseKeySilently(openedKey);
            arena.close();
        }
        return true;
    }

    private boolean disableTelemetryRegistry(RegistryRule rule) throws Throwable {
        if (rule.restoreValue() == null) {
            if (existRegistry(rule))
                return deleteRegistry(rule);
        } else {
            return writeTelemetryRegistry(rule.path(), rule.key(), rule.restoreValue());
        }
        return true;
    }

    private boolean existRegistry(RegistryRule rule) throws Throwable {
        MemorySegment openedKey = null;
        Arena arena = Arena.ofConfined();
        try {
            MemorySegment hRootKey = MemorySegment.ofAddress(Win32Const.RegistryKey.HKEY_LOCAL_MACHINE.getValue());
            MemorySegment lpSubKey = arena.allocateFrom(rule.path(), StandardCharsets.UTF_16LE);
            MemorySegment phkResult = arena.allocate(ValueLayout.ADDRESS);

            boolean success = advapi32.regOpenKeyExW(
                    hRootKey,
                    lpSubKey,
                    0,
                    Win32Const.RegistryKeyAccess.KEY_READ,
                    phkResult);

            if (!success) {
                int lastError = advapi32.getLastError();
                if (lastError == Win32Const.ERROR_FILE_NOT_FOUND) {
                    return false;
                } else {
                    LOGGER.error("RegOpenKeyExW failed with error code: {} - {}. Return fallback value - false.",
                            lastError,
                            MiscHelper.getErrorMessage(lastError, kernel32));
                    throw new RuntimeException("RegOpenKeyExW failed with error code: " + lastError);
                }
            }

            openedKey = phkResult.get(ValueLayout.ADDRESS, 0);
            MemorySegment lpValueName = arena.allocateFrom(rule.key(), StandardCharsets.UTF_16LE);
            MemorySegment pdwType = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment pvData = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment pcbData = arena.allocate(ValueLayout.JAVA_INT);
            pcbData.set(ValueLayout.JAVA_INT, 0, 4); // DWORD size

            success = advapi32.regGetValueW(
                    openedKey,
                    MemorySegment.NULL,
                    lpValueName,
                    Win32Const.RegGetValueFlags.RRF_RT_REG_DWORD,
                    pdwType,
                    pvData,
                    pcbData);

            if (!success) {
                int lastError = advapi32.getLastError();
                if (lastError == Win32Const.ERROR_FILE_NOT_FOUND) {
                    return false;
                } else {
                    LOGGER.error("RegGetValueW failed with error code: {}.", lastError);
                    throw new RuntimeException("RegGetValueW failed with error code: " + lastError);
                }
            }
        } finally {
            advapi32.regCloseKeySilently(openedKey);
            arena.close();
        }
        return true;
    }

    private boolean deleteRegistry(RegistryRule rule) throws Throwable {
        MemorySegment openedKey = null;
        Arena arena = Arena.ofConfined();
        try {
            MemorySegment hRootKey = MemorySegment.ofAddress(Win32Const.RegistryKey.HKEY_LOCAL_MACHINE.getValue());
            MemorySegment lpSubKey = arena.allocateFrom(rule.path(), StandardCharsets.UTF_16LE);
            MemorySegment phkResult = arena.allocate(ValueLayout.ADDRESS);

            boolean success = advapi32.regOpenKeyExW(
                    hRootKey,
                    lpSubKey,
                    0,
                    Win32Const.RegistryKeyAccess.KEY_WRITE,
                    phkResult);

            if (!success) {
                int lastError = advapi32.getLastError();
                if (lastError != Win32Const.ERROR_FILE_NOT_FOUND) {
                    LOGGER.error("RegOpenKeyExW failed with error code: {} - {}. Return fallback value - false.",
                            lastError,
                            MiscHelper.getErrorMessage(lastError, kernel32));
                    return false;
                } else {
                    return true;
                }
            }

            openedKey = phkResult.get(ValueLayout.ADDRESS, 0);
            MemorySegment lpValueName = arena.allocateFrom(rule.key(), StandardCharsets.UTF_16LE);
            success = advapi32.regDeleteValueW(openedKey, lpValueName);

            if (!success) {
                int lastError = advapi32.getLastError();
                if (lastError != Win32Const.ERROR_FILE_NOT_FOUND) {
                    LOGGER.error("RegDeleteValueW failed with error code: {} - {}", lastError,
                            MiscHelper.getErrorMessage(lastError, kernel32));
                    return false;
                } else {
                    return true;
                }
            }

        } finally {
            advapi32.regCloseKeySilently(openedKey);
            arena.close();
        }
        return true;

    }

    private boolean disableTelemetryTask(TelemetryTask task) throws Throwable {
        if (!isTelemetryTaskRegistered(task)) {
            return true;
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment taskName = arena.allocateFrom(task.name(), StandardCharsets.UTF_16LE);
            if (spNative.setTaskEnabled(taskName, false)) {
                return true;
            } else {
                return false;
            }
        }
    }

    private boolean isTelemetryTaskRegistered(TelemetryTask task) throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment taskName = arena.allocateFrom(task.name(), StandardCharsets.UTF_16LE);
            MemorySegment isRegistered = arena.allocate(ValueLayout.JAVA_INT);
            if (spNative.isTaskRegistered(taskName, isRegistered)) {
                return isRegistered.get(ValueLayout.JAVA_INT, 0) == Win32Const.C_BOOL_TRUE;
            } else {
                return false;
            }
        }
    }

    private boolean enableTelemetryTask(TelemetryTask task) throws Throwable {
        if (!isTelemetryTaskRegistered(task)) {
            return true;
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment taskName = arena.allocateFrom(task.name(), StandardCharsets.UTF_16LE);
            if (spNative.setTaskEnabled(taskName, true)) {
                return true;
            } else {
                return false;
            }
        }
    }

    private boolean isTelemetryTaskEnabled(TelemetryTask task) throws Throwable {
        if (!isTelemetryTaskRegistered(task)) {
            return false;
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment taskName = arena.allocateFrom(task.name(), StandardCharsets.UTF_16LE);
            MemorySegment isEnabled = arena.allocate(ValueLayout.JAVA_INT);
            if (spNative.isTaskEnabled(taskName, isEnabled)) {
                return isEnabled.get(ValueLayout.JAVA_INT, 0) == Win32Const.C_BOOL_TRUE;
            } else {
                return false;
            }
        }
    }

    /**
     * Checks the telemetry registry block based on the cloud-defined rule.
     * 
     * @return true if telemetry is blocked
     * @throws Throwable
     */
    public boolean isTelemetryBlocked() throws Throwable {
        List<RegistryRule> rules = ruleEngine.getRegistryRules();
        List<TelemetryTask> tasks = ruleEngine.getTelemetryTasks();
        if ((rules == null || rules.isEmpty()) && (tasks == null || tasks.isEmpty())) {
            LOGGER.warn("Neither Registry Rules nor Telemetry Tasks are defined for this OS build.");
            return false;
        }
        if (rules != null) {
            for (RegistryRule rule : rules) {
                if (!isTelemetryBlocked(rule)) {
                    return false;
                }
            }
        }
        if (tasks != null) {
            for (TelemetryTask task : tasks) {
                if (isTelemetryTaskEnabled(task)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isTelemetryBlocked(RegistryRule rule) throws Throwable {
        MemorySegment openedKey = null;
        Arena arena = Arena.ofConfined();
        try {
            MemorySegment hRootKey = MemorySegment.ofAddress(Win32Const.RegistryKey.HKEY_LOCAL_MACHINE.getValue());
            MemorySegment lpSubKey = arena.allocateFrom(rule.path(), StandardCharsets.UTF_16LE);
            MemorySegment phkResult = arena.allocate(ValueLayout.ADDRESS);

            // Standard open for checking. If it doesn't exist, telemetry isn't blocked.
            boolean success = advapi32.regOpenKeyExW(
                    hRootKey,
                    lpSubKey,
                    0,
                    Win32Const.RegistryKeyAccess.KEY_READ,
                    phkResult);

            if (!success) {
                int lastError = advapi32.getLastError();
                if (lastError != Win32Const.ERROR_FILE_NOT_FOUND) {
                    LOGGER.error("RegOpenKeyExW failed with error code: {} - {}. Return fallback value - false.",
                            lastError,
                            MiscHelper.getErrorMessage(lastError, kernel32));
                }
                return false;
            }

            openedKey = phkResult.get(ValueLayout.ADDRESS, 0);
            MemorySegment lpValueName = arena.allocateFrom(rule.key(), StandardCharsets.UTF_16LE);
            MemorySegment pdwType = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment pvData = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment pcbData = arena.allocate(ValueLayout.JAVA_INT);
            pcbData.set(ValueLayout.JAVA_INT, 0, 4); // DWORD size

            success = advapi32.regGetValueW(
                    openedKey,
                    MemorySegment.NULL,
                    lpValueName,
                    Win32Const.RegGetValueFlags.RRF_RT_REG_DWORD,
                    pdwType,
                    pvData,
                    pcbData);

            if (success) {
                int value = pvData.get(ValueLayout.JAVA_INT, 0);
                return value == rule.blockValue();
            } else {
                int lastError = advapi32.getLastError();
                if (lastError != Win32Const.ERROR_FILE_NOT_FOUND) {
                    LOGGER.warn("RegGetValueW failed with error code: {}. Return fallback value - false.", lastError);
                }
                return false;
            }
        } finally {
            advapi32.regCloseKeySilently(openedKey);
            arena.close();
        }
    }
}