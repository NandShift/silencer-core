/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nandshift.silencercore.models.RegistryRule;
import com.nandshift.silencercore.models.TelemetryTask;
import com.nandshift.silencercore.nativeapi.win32.Advapi32;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.SpNative;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;

public class TelemetryBlockerTest {
    private TelemetryBlocker blocker;
    private RuleEngine ruleEngine;
    private Advapi32 advapi32;
    private Kernel32 kernel32;
    private SpNative spNative;

    @BeforeEach
    void setUp() throws Throwable {
        ruleEngine = mock(RuleEngine.class);
        advapi32 = mock(Advapi32.class);
        kernel32 = mock(Kernel32.class);
        spNative = mock(SpNative.class);
        TelemetryBlocker.initialize(ruleEngine, advapi32, kernel32, spNative);
        blocker = TelemetryBlocker.getInstance();
    }

    @Test
    void testBlockTelemetry_NoRuleNoTask() throws Throwable {
        when(ruleEngine.getRegistryRules()).thenReturn(null);
        when(ruleEngine.getTelemetryTasks()).thenReturn(null);
        assertFalse(blocker.blockTelemetry(true));
    }

    @SuppressWarnings("null")
    @Test
    void testBlockTelemetry_CreateKeyFailed() throws Throwable {
        List<RegistryRule> rules = List.of(new RegistryRule("PATH", "KEY", 1, 0));
        when(ruleEngine.getRegistryRules()).thenReturn(rules);

        when(advapi32.regCreateKeyExW(any(), any(), anyInt(), any(), anyInt(), any(Win32Const.RegistryKeyAccess.class),
                any(), any(), any())).thenReturn(false);
        when(advapi32.getLastError()).thenReturn(5);

        assertFalse(blocker.blockTelemetry(true));
    }

    @SuppressWarnings("null")
    @Test
    void testBlockTelemetry_SetValueFailed() throws Throwable {
        List<RegistryRule> rules = List.of(new RegistryRule("PATH", "KEY", 1, 0));
        when(ruleEngine.getRegistryRules()).thenReturn(rules);

        when(advapi32.regCreateKeyExW(any(), any(), anyInt(), any(), anyInt(), any(Win32Const.RegistryKeyAccess.class),
                any(), any(), any())).thenAnswer(inv -> {
                    MemorySegment phkResult = inv.getArgument(7);
                    phkResult.set(ValueLayout.ADDRESS, 0, MemorySegment.ofAddress(0x1234));
                    return true;
                });

        when(advapi32.regSetValueExW(any(), any(), anyInt(), any(Win32Const.RegistryValueType.class), any(), anyInt()))
                .thenReturn(false);
        when(advapi32.getLastError()).thenReturn(5);

        assertFalse(blocker.blockTelemetry(true));
    }

    @SuppressWarnings("null")
    @Test
    void testBlockTelemetry_RegistrySuccess() throws Throwable {
        List<RegistryRule> rules = List.of(new RegistryRule("PATH", "KEY", 1, 0));
        when(ruleEngine.getRegistryRules()).thenReturn(rules);

        when(advapi32.regCreateKeyExW(any(), any(), anyInt(), any(), anyInt(), any(Win32Const.RegistryKeyAccess.class),
                any(), any(), any())).thenAnswer(inv -> {
                    MemorySegment phkResult = inv.getArgument(7);
                    phkResult.set(ValueLayout.ADDRESS, 0, MemorySegment.ofAddress(0x1234));
                    return true;
                });

        when(advapi32.regSetValueExW(any(), any(), anyInt(), any(Win32Const.RegistryValueType.class), any(), anyInt()))
                .thenReturn(true);

        assertTrue(blocker.blockTelemetry(true));
    }

    @SuppressWarnings("null")
    @Test
    void testBlockTelemetry_TaskSuccess() throws Throwable {
        List<TelemetryTask> tasks = List.of(new TelemetryTask("TASK_NAME"));
        when(ruleEngine.getTelemetryTasks()).thenReturn(tasks);

        // Task registered
        when(spNative.isTaskRegistered(any(), any())).thenAnswer(inv -> {
            MemorySegment isRegistered = inv.getArgument(1);
            isRegistered.set(ValueLayout.JAVA_INT, 0, Win32Const.C_BOOL_TRUE);
            return true;
        });
        // Disable success (block = true -> disable task)
        when(spNative.setTaskEnabled(any(), anyBoolean())).thenReturn(true);

        assertTrue(blocker.blockTelemetry(true));
    }

    @SuppressWarnings("null")
    @Test
    void testBlockTelemetry_TaskFailed() throws Throwable {
        List<TelemetryTask> tasks = List.of(new TelemetryTask("TASK_NAME"));
        when(ruleEngine.getTelemetryTasks()).thenReturn(tasks);

        // Task registered
        when(spNative.isTaskRegistered(any(), any())).thenAnswer(inv -> {
            MemorySegment isRegistered = inv.getArgument(1);
            isRegistered.set(ValueLayout.JAVA_INT, 0, Win32Const.C_BOOL_TRUE);
            return true;
        });
        // Disable failed
        when(spNative.setTaskEnabled(any(), anyBoolean())).thenReturn(false);

        assertFalse(blocker.blockTelemetry(true));
    }

    @SuppressWarnings("null")
    @Test
    void testBlockTelemetry_TaskNotRegistered() throws Throwable {
        List<TelemetryTask> tasks = List.of(new TelemetryTask("TASK_NAME"));
        when(ruleEngine.getTelemetryTasks()).thenReturn(tasks);

        // Task NOT registered
        when(spNative.isTaskRegistered(any(), any())).thenAnswer(inv -> {
            MemorySegment isRegistered = inv.getArgument(1);
            isRegistered.set(ValueLayout.JAVA_INT, 0, Win32Const.C_BOOL_FALSE);
            return true;
        });

        assertTrue(blocker.blockTelemetry(true));
    }

    @SuppressWarnings("null")
    @Test
    void testBlockTelemetry_Unblock_Restore_Success() throws Throwable {
        List<RegistryRule> rules = List.of(new RegistryRule("PATH", "KEY", 1, 0));
        when(ruleEngine.getRegistryRules()).thenReturn(rules);

        when(advapi32.regCreateKeyExW(any(), any(), anyInt(), any(), anyInt(), any(Win32Const.RegistryKeyAccess.class),
                any(), any(), any())).thenAnswer(inv -> {
                    MemorySegment phkResult = inv.getArgument(7);
                    phkResult.set(ValueLayout.ADDRESS, 0, MemorySegment.ofAddress(0x1234));
                    return true;
                });
        when(advapi32.regSetValueExW(any(), any(), anyInt(), any(Win32Const.RegistryValueType.class), any(), anyInt()))
                .thenReturn(true);

        assertTrue(blocker.blockTelemetry(false));
    }

    @SuppressWarnings("null")
    @Test
    void testBlockTelemetry_Unblock_Delete_Success() throws Throwable {
        List<RegistryRule> rules = List.of(new RegistryRule("PATH", "KEY", 1, null));
        when(ruleEngine.getRegistryRules()).thenReturn(rules);

        // existRegistry check
        when(advapi32.regOpenKeyExW(any(), any(), anyInt(), any(Win32Const.RegistryKeyAccess.class), any()))
                .thenAnswer(inv -> {
                    MemorySegment phkResult = inv.getArgument(4);
                    phkResult.set(ValueLayout.ADDRESS, 0, MemorySegment.ofAddress(0x1234));
                    return true;
                });
        when(advapi32.regGetValueW(any(), any(), any(), any(Win32Const.RegGetValueFlags.class), any(), any(), any()))
                .thenReturn(true);
        
        when(advapi32.regDeleteValueW(any(), any())).thenReturn(true);

        assertTrue(blocker.blockTelemetry(false));
    }

    @SuppressWarnings("null")
    @Test
    void testBlockTelemetry_Unblock_Delete_NotExist() throws Throwable {
        List<RegistryRule> rules = List.of(new RegistryRule("PATH", "KEY", 1, null));
        when(ruleEngine.getRegistryRules()).thenReturn(rules);

        // Mock existRegistry to return false (file not found)
        when(advapi32.regOpenKeyExW(any(), any(), anyInt(), any(Win32Const.RegistryKeyAccess.class), any()))
                .thenReturn(false);
        when(advapi32.getLastError()).thenReturn(Win32Const.ERROR_FILE_NOT_FOUND);

        assertTrue(blocker.blockTelemetry(false));
    }

    @SuppressWarnings("null")
    @Test
    void testBlockTelemetry_Unblock_TaskSuccess() throws Throwable {
        List<TelemetryTask> tasks = List.of(new TelemetryTask("TASK_NAME"));
        when(ruleEngine.getTelemetryTasks()).thenReturn(tasks);

        // Task registered
        when(spNative.isTaskRegistered(any(), any())).thenAnswer(inv -> {
            MemorySegment isRegistered = inv.getArgument(1);
            isRegistered.set(ValueLayout.JAVA_INT, 0, Win32Const.C_BOOL_TRUE);
            return true;
        });
        // Enable success (block = false -> enable task)
        when(spNative.setTaskEnabled(any(), anyBoolean())).thenReturn(true);

        assertTrue(blocker.blockTelemetry(false));
    }

    @Test
    void testIsTelemetryBlocked_NoRuleNoTask() throws Throwable {
        when(ruleEngine.getRegistryRules()).thenReturn(null);
        when(ruleEngine.getTelemetryTasks()).thenReturn(null);
        assertFalse(blocker.isTelemetryBlocked());
    }

    @SuppressWarnings("null")
    @Test
    void testIsTelemetryBlocked_RegistryBlocked() throws Throwable {
        List<RegistryRule> rules = List.of(new RegistryRule("PATH", "KEY", 1, 0));
        when(ruleEngine.getRegistryRules()).thenReturn(rules);

        when(advapi32.regOpenKeyExW(any(), any(), anyInt(), any(Win32Const.RegistryKeyAccess.class), any()))
                .thenAnswer(inv -> {
                    MemorySegment phkResult = inv.getArgument(4);
                    phkResult.set(ValueLayout.ADDRESS, 0, MemorySegment.ofAddress(0x1234));
                    return true;
                });

        when(advapi32.regGetValueW(any(), any(), any(), any(Win32Const.RegGetValueFlags.class), any(), any(), any()))
                .thenAnswer(inv -> {
                    MemorySegment pvData = inv.getArgument(5);
                    pvData.set(ValueLayout.JAVA_INT, 0, 1);
                    return true;
                });

        assertTrue(blocker.isTelemetryBlocked());
    }

    @SuppressWarnings("null")
    @Test
    void testIsTelemetryBlocked_RegistryNotBlocked() throws Throwable {
        List<RegistryRule> rules = List.of(new RegistryRule("PATH", "KEY", 1, 0));
        when(ruleEngine.getRegistryRules()).thenReturn(rules);

        when(advapi32.regOpenKeyExW(any(), any(), anyInt(), any(Win32Const.RegistryKeyAccess.class), any()))
                .thenAnswer(inv -> {
                    MemorySegment phkResult = inv.getArgument(4);
                    phkResult.set(ValueLayout.ADDRESS, 0, MemorySegment.ofAddress(0x1234));
                    return true;
                });

        when(advapi32.regGetValueW(any(), any(), any(), any(Win32Const.RegGetValueFlags.class), any(), any(), any()))
                .thenAnswer(inv -> {
                    MemorySegment pvData = inv.getArgument(5);
                    pvData.set(ValueLayout.JAVA_INT, 0, 0); // Not 1
                    return true;
                });

        assertFalse(blocker.isTelemetryBlocked());
    }

    @SuppressWarnings("null")
    @Test
    void testIsTelemetryBlocked_TaskEnabled() throws Throwable {
        List<TelemetryTask> tasks = List.of(new TelemetryTask("TASK_NAME"));
        when(ruleEngine.getTelemetryTasks()).thenReturn(tasks);

        // Task registered
        when(spNative.isTaskRegistered(any(), any())).thenAnswer(inv -> {
            MemorySegment isRegistered = inv.getArgument(1);
            isRegistered.set(ValueLayout.JAVA_INT, 0, Win32Const.C_BOOL_TRUE);
            return true;
        });
        // Task enabled (means telemetry is NOT blocked)
        when(spNative.isTaskEnabled(any(), any())).thenAnswer(inv -> {
            MemorySegment isEnabled = inv.getArgument(1);
            isEnabled.set(ValueLayout.JAVA_INT, 0, Win32Const.C_BOOL_TRUE);
            return true;
        });

        assertFalse(blocker.isTelemetryBlocked());
    }

    @SuppressWarnings("null")
    @Test
    void testIsTelemetryBlocked_TaskDisabled() throws Throwable {
        List<TelemetryTask> tasks = List.of(new TelemetryTask("TASK_NAME"));
        when(ruleEngine.getTelemetryTasks()).thenReturn(tasks);

        // Task registered
        when(spNative.isTaskRegistered(any(), any())).thenAnswer(inv -> {
            MemorySegment isRegistered = inv.getArgument(1);
            isRegistered.set(ValueLayout.JAVA_INT, 0, Win32Const.C_BOOL_TRUE);
            return true;
        });
        // Task disabled (means telemetry is blocked)
        when(spNative.isTaskEnabled(any(), any())).thenAnswer(inv -> {
            MemorySegment isEnabled = inv.getArgument(1);
            isEnabled.set(ValueLayout.JAVA_INT, 0, Win32Const.C_BOOL_FALSE);
            return true;
        });

        assertTrue(blocker.isTelemetryBlocked());
    }

    @SuppressWarnings("null")
    @Test
    void testIsTelemetryBlocked_TaskNotRegistered() throws Throwable {
        List<TelemetryTask> tasks = List.of(new TelemetryTask("TASK_NAME"));
        when(ruleEngine.getTelemetryTasks()).thenReturn(tasks);

        // Task NOT registered
        when(spNative.isTaskRegistered(any(), any())).thenAnswer(inv -> {
            MemorySegment isRegistered = inv.getArgument(1);
            isRegistered.set(ValueLayout.JAVA_INT, 0, Win32Const.C_BOOL_FALSE);
            return true;
        });

        assertTrue(blocker.isTelemetryBlocked());
    }
}
