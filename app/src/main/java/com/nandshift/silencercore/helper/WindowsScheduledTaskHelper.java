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
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.nativeapi.win32.SpNative;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;

public class WindowsScheduledTaskHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(WindowsScheduledTaskHelper.class);
    private static final String TASK_NAME = "NandShift Silencer Core";

    private WindowsScheduledTaskHelper() {
    }

    public static boolean toggleAutoStartTask(boolean enable, SpNative spNative) throws Throwable {
        if (!isTaskRegistered(spNative)) {
            LOGGER.warn("Scheduled task is missing. Attempting to recreate it.");
            recreateTask(enable);
            return true;
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment aTaskName = arena.allocateFrom(TASK_NAME, StandardCharsets.UTF_16LE);
            boolean success = spNative.setTaskEnabled(aTaskName, enable);
            if (success) {
                LOGGER.info("Successfully toggled Task Scheduler auto-start to: {}", enable);
                return true;
            } else {
                LOGGER.error("SetTaskEnabled failed.");
                return false;
            }
        }
    }

    /**
     * Use toggleAutoStartTask instead of this method. 
     *
     * @deprecated 
     * @param enable
     * @param spNative
     * @throws Throwable 
     */
    @Deprecated
    public static boolean toggleAutoStartTaskBySchtasks(boolean enable, SpNative spNative) throws Throwable {
        try {
            if (!isTaskRegistered(spNative)) {
                LOGGER.warn("Scheduled task is missing. Attempting to recreate it.");
                recreateTask(enable);
                return true;
            }

            final String state = enable ? "/ENABLE" : "/DISABLE";
            ProcessBuilder pb = new ProcessBuilder("schtasks", "/Change", "/TN", TASK_NAME, state);
            pb.redirectErrorStream(true); // Combine stdout and stderr

            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                LOGGER.info("Successfully toggled Task Scheduler auto-start to: {}", state);
                return true;
            } else {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        LOGGER.warn("schtasks output: {}", line.trim());
                    }
                }
                LOGGER.error("Failed to toggle auto-start. Exit code: {}", exitCode);
                return false;
            }
        } catch (Exception e) {
            LOGGER.error("Exception while toggling auto-start scheduled task", e);
            return false;
        }
    }

    public static boolean isAutoStartTaskEnabled(SpNative spNative) throws Throwable {
        if (!isTaskRegistered(spNative)) {
            LOGGER.warn("Scheduled task is missing.");
            return false;
        }
        boolean isEnabled = false;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment aTaskName = arena.allocateFrom(TASK_NAME, StandardCharsets.UTF_16LE);
            MemorySegment aIsEnabled = arena.allocate(ValueLayout.JAVA_INT);
            boolean success = spNative.isTaskEnabled(aTaskName, aIsEnabled);
            if (success) {
                isEnabled = aIsEnabled.get(ValueLayout.JAVA_INT, 0) == Win32Const.C_BOOL_TRUE;
            } else {
                LOGGER.error("IsTaskEnabled failed. Fallback false.");
            }
        }
        return isEnabled;
    }

    /**
     * Use isAutoStartTaskEnabled instead of this method because powershell is slow.
     * 
     * @deprecated
     * @return
     */
    @Deprecated
    public static boolean isAutoStartTaskEnabledByPowerShell() {
        try {
            if (!isTaskRegisteredBySchtasks()) {
                LOGGER.warn("Scheduled task is missing.");
                return false;
            }

            // By querying .Settings.Enabled, we bypass the "Running" state illusion.
            // This returns a strict "True" or "False" regardless of the Windows display language.
            String command = String.format("(Get-ScheduledTask -TaskName '%s').Settings.Enabled", TASK_NAME);
            ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                    "-Command", command);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        String state = line.trim();
                        if (state.equalsIgnoreCase("True"))
                            return true;
                        else if (state.equalsIgnoreCase("False"))
                            return false;
                        else {
                            LOGGER.warn(
                                    "powershell Get-ScheduledTask Settings.Enabled returned unexpected value ({}), Thus uses fallback false.",
                                    state);
                            return false;
                        }
                    }
                }
            } else {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        LOGGER.warn("powershell (Get-ScheduledTask) output: {}", line.trim());
                    }
                }
                LOGGER.error("Failed to query auto-start via PowerShell. Exit code: {}", exitCode);
            }
        } catch (Exception e) {
            LOGGER.error("Exception while checking auto-start scheduled task", e);
        }
        return false;
    }

    private static boolean isTaskRegistered(SpNative spNative) throws Throwable {
        boolean isRegistered = true;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment aTaskName = arena.allocateFrom(TASK_NAME, StandardCharsets.UTF_16LE);
            MemorySegment aIsRegistered = arena.allocate(ValueLayout.JAVA_INT);
            boolean success = spNative.isTaskRegistered(aTaskName, aIsRegistered);
            if (success) {
                isRegistered = aIsRegistered.get(ValueLayout.JAVA_INT, 0) == Win32Const.C_BOOL_TRUE;
            } else {
                LOGGER.error("IsTaskRegistered failed. Fallback true.");
            }
        }
        return isRegistered;
    }

    private static boolean isTaskRegisteredBySchtasks() throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder("schtasks", "/query", "/TN", TASK_NAME);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        int exitCode = process.waitFor();
        return exitCode == 0;
    }

    private static void recreateTask(boolean enable) throws Exception {
        String binDir = Paths.get(System.getProperty("bin.dir"))
                .normalize()
                .toAbsolutePath()
                .toString();
        String installDir = Paths.get(System.getProperty("user.dir"))
                .normalize()
                .toAbsolutePath()
                .toString();
        String scriptPath = binDir + "\\silencer-setup.ps1";
        String autoStartVal = enable ? "1" : "0";

        ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-ExecutionPolicy", "Bypass", "-WindowStyle",
                "Hidden", "-File", scriptPath, "-Action", "CreateTask", "-InstallDir", installDir, "-AutoStart",
                autoStartVal);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    LOGGER.warn("silencer-setup.ps1 CreateTask output: {}", line.trim());
                }
            }
            LOGGER.error("silencer-setup.ps1 CreateTask failed. Exit code: {}", exitCode);
        } else {
            LOGGER.info("Scheduled task ({}) recreated.", TASK_NAME);
        }
    }
}
