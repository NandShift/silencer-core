/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.core.os.SystemController;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.models.ProcessInfo;
import com.nandshift.silencercore.ui.models.DashboardMetrics;

import javafx.application.Platform;
import javafx.concurrent.Task;

public class DashboardRefreshServiceTest {

    private ConfigManager configManager;
    private SystemController systemController;

    @BeforeAll
    static void initJfx() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // Toolkit already initialized
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        configManager = mock(ConfigManager.class);
        systemController = mock(SystemController.class);

        when(configManager.getDashboardRefreshInterval()).thenReturn(1000);

        // Reset the singleton state before each test
        Field instanceField = DashboardRefreshService.class.getDeclaredField("INSTANCE");
        instanceField.setAccessible(true);
        DashboardRefreshService instance = (DashboardRefreshService) instanceField.get(null);
        
        Field scField = DashboardRefreshService.class.getDeclaredField("systemController");
        scField.setAccessible(true);
        scField.set(instance, null);
    }

    @SuppressWarnings("null")
    @Test
    void testGetInstanceWithoutInitialization() {
        assertThatThrownBy(DashboardRefreshService::getInstance)
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("DashboardRefreshService is not initialized.");
    }

    @Test
    void testInitializeAndGetInstance() throws Exception {
        DashboardRefreshService.initialize(configManager, systemController);
        DashboardRefreshService service = DashboardRefreshService.getInstance();
        assertThat(service).isNotNull();
    }
    
    @Test
    void testInitializeThrowsException() throws Exception {
        when(configManager.getDashboardRefreshInterval()).thenThrow(new RuntimeException("Test Exception"));
        assertThatThrownBy(() -> DashboardRefreshService.initialize(configManager, systemController))
            .isInstanceOf(InitializeException.class);
    }

    @Test
    void testGetMetrics() throws Throwable {
        DashboardRefreshService.initialize(configManager, systemController);
        DashboardRefreshService service = DashboardRefreshService.getInstance();

        List<ProcessInfo> mockProcesses = Collections.emptyList();
        when(systemController.isTelemetryBlocked()).thenReturn(true);
        when(systemController.getActiveProcesses()).thenReturn(mockProcesses);
        when(systemController.getNumOfSilencedProcesses()).thenReturn(5);
        when(systemController.getReclaimedRAMSize()).thenReturn(1024);

        DashboardMetrics metrics = service.getMetrics();

        assertThat(metrics.isTelemetryBlocked()).isTrue();
        assertThat(metrics.processList()).isEqualTo(mockProcesses);
        assertThat(metrics.silencedCount()).isEqualTo(5);
        assertThat(metrics.reclaimedRamMb()).isEqualTo(1024);
    }

    @SuppressWarnings("null")
    @Test
    void testGetMetricsThrowsError() throws Throwable {
        DashboardRefreshService.initialize(configManager, systemController);
        DashboardRefreshService service = DashboardRefreshService.getInstance();

        when(systemController.isTelemetryBlocked()).thenThrow(new Error("Test Error"));

        assertThatThrownBy(service::getMetrics)
            .isInstanceOf(RuntimeException.class)
            .hasCauseInstanceOf(Error.class);
    }
    
    @SuppressWarnings("null")
    @Test
    void testGetMetricsThrowsException() throws Throwable {
        DashboardRefreshService.initialize(configManager, systemController);
        DashboardRefreshService service = DashboardRefreshService.getInstance();

        when(systemController.isTelemetryBlocked()).thenThrow(new RuntimeException("Test Exception"));

        assertThatThrownBy(service::getMetrics)
            .isInstanceOf(Exception.class)
            .hasMessage("Test Exception");
    }

    @Test
    void testCreateTask() throws Throwable {
        DashboardRefreshService.initialize(configManager, systemController);
        DashboardRefreshService service = DashboardRefreshService.getInstance();

        List<ProcessInfo> mockProcesses = Collections.emptyList();
        when(systemController.isTelemetryBlocked()).thenReturn(true);
        when(systemController.getActiveProcesses()).thenReturn(mockProcesses);
        when(systemController.getNumOfSilencedProcesses()).thenReturn(5);
        when(systemController.getReclaimedRAMSize()).thenReturn(1024);

        Task<DashboardMetrics> task = service.createTask();
        task.run();
        DashboardMetrics metrics = task.get();

        assertThat(metrics.isTelemetryBlocked()).isTrue();
        assertThat(metrics.processList()).isEqualTo(mockProcesses);
        assertThat(metrics.silencedCount()).isEqualTo(5);
        assertThat(metrics.reclaimedRamMb()).isEqualTo(1024);
    }

    @Test
    void testUpdateRefreshInterval() throws Exception {
        DashboardRefreshService.initialize(configManager, systemController);
        DashboardRefreshService service = DashboardRefreshService.getInstance();

        when(configManager.getDashboardRefreshInterval()).thenReturn(2000);
        
        try {
            service.updateRefreshInterval();
        } catch (IllegalStateException e) {
            // Expected if not on FX Application Thread depending on implementation
        }
    }
}
