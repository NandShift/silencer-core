/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nandshift.silencercore.models.ActiveRules;
import com.nandshift.silencercore.models.Config;
import com.nandshift.silencercore.models.InitialLocalRulesResult;
import com.nandshift.silencercore.models.KeyValuePair;
import com.nandshift.silencercore.models.OSStructSize;
import com.nandshift.silencercore.models.ProcessInfo;
import com.nandshift.silencercore.models.ProcessRule;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.SpNative;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;
import com.nandshift.silencercore.nativeapi.win32.struct.Processentry32W;

public class RuleEngineTest {

    private LicenseService licenseService;
    private DefinitionUpdater definitionUpdater;
    private SystemState systemState;
    private TelemetryBlocker telemetryBlocker;
    private SpNative spNative;
    private Kernel32 kernel32;

    @BeforeEach
    void setUp() throws Throwable {
        licenseService = mock(LicenseService.class);
        definitionUpdater = mock(DefinitionUpdater.class);
        systemState = mock(SystemState.class);
        telemetryBlocker = mock(TelemetryBlocker.class);
        spNative = mock(SpNative.class);
        kernel32 = mock(Kernel32.class);

        when(licenseService.getLicenseKey()).thenReturn("test-key");
        when(licenseService.isLicenseValid()).thenReturn(true);
        when(systemState.isAdmin()).thenReturn(true);

        Map<String, String> criticalProcesses = new HashMap<>();
        criticalProcesses.put("csrss.exe", "");
        Map<String, String> telemetryProcesses = new HashMap<>();
        telemetryProcesses.put("CompatTelRunner.exe", "");

        ActiveRules rules = new ActiveRules(
                "2026.01.01.1",
                new OSStructSize("SYSTEM_PROCESS_INFO_FULL", 256),
                new HashMap<>(),
                null,
                null,
                criticalProcesses,
                telemetryProcesses);

        when(definitionUpdater.loadInitialLocalRules()).thenReturn(new InitialLocalRulesResult(rules, true));

        when(kernel32.getCurrentProcessId()).thenReturn(1234);
        MemorySegment dummySnapshot = MemorySegment.ofAddress(999);
        when(kernel32.createToolHelp32Snapshot(any(Win32Const.CreateToolHelp32SnapshotFlags.class), anyInt()))
                .thenReturn(dummySnapshot);

        when(kernel32.process32FirstW(eq(dummySnapshot), any(MemorySegment.class))).thenAnswer(invocation -> {
            MemorySegment pe32 = invocation.getArgument(1);
            Processentry32W.VH_TH32PROCESS_ID.set(pe32, 0L, 1234);
            Processentry32W.VH_TH32PARENT_PROCESS_ID.set(pe32, 0L, 1000);
            long offset = Processentry32W.STRUCT
                    .byteOffset(java.lang.foreign.MemoryLayout.PathElement.groupElement("szExeFile"));
            pe32.asSlice(offset).setString(0, "my_app.exe", StandardCharsets.UTF_16LE);
            return true;
        });

        RuleEngine.initialize(licenseService, definitionUpdater, systemState, telemetryBlocker, spNative, kernel32);
        ConfigManager.initialize(licenseService, RuleEngine.getInstance());
    }

    @Test
    void testInitializeAndDetermineRule() throws Throwable {
        RuleEngine engine = RuleEngine.getInstance();
        assertNotNull(engine);
        assertEquals(202601011, engine.getActiveRuleVersion());
        assertTrue(engine.isCriticalProcess("csrss.exe"));
        assertFalse(engine.isVbsZeroThreadProcess("csrss.exe"));
        assertNull(engine.getRegistryRules());

        // Test DetermineRule - Critical
        ProcessInfo criticalInfo = new ProcessInfo(10, 1, false, 5, 1, 1024, 0, 0, "csrss.exe");
        criticalInfo.setCritical(true);
        engine.determineRule(criticalInfo);
        assertEquals(ProcessRule.CRITICAL, criticalInfo.getRule());

        // Test DetermineRule - Hardware/Session 0
        ProcessInfo sessionZeroInfo = new ProcessInfo(20, 1, false, 5, 0, 1024, 0, 0, "svchost.exe");
        engine.determineRule(sessionZeroInfo);
        assertEquals(ProcessRule.FIXED_SAFE, sessionZeroInfo.getRule());

        // Test DetermineRule - Current Process (Self)
        ProcessInfo selfInfo = new ProcessInfo(1234, 1000, false, 5, 1, 1024, 0, 0, "my_app.exe");
        engine.determineRule(selfInfo);
        assertEquals(ProcessRule.FIXED_SAFE, selfInfo.getRule());

        // Test DetermineRule - Parent Process
        ProcessInfo parentInfo = new ProcessInfo(1000, 1, false, 5, 1, 1024, 0, 0, "my_app.exe");
        engine.determineRule(parentInfo);
        assertEquals(ProcessRule.FIXED_SAFE, parentInfo.getRule());

        // Test DetermineRule - Target Telemetry (assuming Target mapping is empty)
        ProcessInfo telemetryInfo = new ProcessInfo(9999, 1, false, 5, 0, 1024, 0, 0, "CompatTelRunner.exe");
        engine.determineRule(telemetryInfo);
        assertEquals(ProcessRule.TELEMETRY, telemetryInfo.getRule()); // because not custom safe or target
    }

    @Test
    void testDetermineRuleCustomSafe() throws Throwable {
        RuleEngine engine = RuleEngine.getInstance();
        Config config = new Config();
        config.setCustomSafeList(List.of(new KeyValuePair<>("safe_app.exe", "safe_app.exe")));
        ConfigManager.getInstance().saveConfig(config);

        ProcessInfo customSafeInfo = new ProcessInfo(5000, 1, false, 5, 1, 1024, 0, 0, "safe_app.exe");
        engine.determineRule(customSafeInfo);
        assertEquals(ProcessRule.CUSTOM_SAFE, customSafeInfo.getRule());

        // Also verify isCustomSafe
        assertTrue(engine.isCustomSafe(customSafeInfo));
        assertFalse(engine.isCustomSafe(null));
    }

    @Test
    void testDetermineRuleTarget() throws Throwable {
        RuleEngine engine = RuleEngine.getInstance();
        Config config = new Config();
        config.setTargetList(List.of(new KeyValuePair<>("target_app.exe", "target_app.exe")));
        ConfigManager.getInstance().saveConfig(config);

        ProcessInfo targetInfo = new ProcessInfo(6000, 1, false, 5, 1, 1024, 0, 0, "target_app.exe");
        engine.determineRule(targetInfo);
        assertEquals(ProcessRule.TARGET, targetInfo.getRule());
    }

    @Test
    void testUpdateActiveRules() throws Throwable {
        RuleEngine engine = RuleEngine.getInstance();
        when(telemetryBlocker.isTelemetryBlocked()).thenReturn(true);

        ActiveRules newRules = new ActiveRules(
                "2026.02.01.1",
                new OSStructSize("SYSTEM_PROCESS_INFO_FULL", 256),
                new HashMap<>(),
                null,
                null,
                new HashMap<>(),
                new HashMap<>());
        engine.updateActiveRules(newRules);
        assertEquals(202602011, engine.getActiveRuleVersion());
        verify(telemetryBlocker).blockTelemetry(false);
        verify(telemetryBlocker).blockTelemetry(true);

        // Null or invalid should not change the version
        engine.updateActiveRules(null);
        assertEquals(202602011, engine.getActiveRuleVersion());

        // Non-admin should not change the version
        when(systemState.isAdmin()).thenReturn(false);
        ActiveRules newerRules = new ActiveRules(
                "2026.03.01.1",
                new OSStructSize("SYSTEM_PROCESS_INFO_FULL", 256),
                new HashMap<>(),
                null,
                null,
                new HashMap<>(),
                new HashMap<>());
        engine.updateActiveRules(newerRules);
        assertEquals(202602011, engine.getActiveRuleVersion());
    }
}
