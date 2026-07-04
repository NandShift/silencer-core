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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.nandshift.silencercore.core.AppVersionChecker;
import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.core.DefinitionUpdater;
import com.nandshift.silencercore.core.LicenseService;
import com.nandshift.silencercore.core.RuleEngine;
import com.nandshift.silencercore.exceptions.DefinitionUpdaterException;
import com.nandshift.silencercore.models.ActiveRules;
import com.nandshift.silencercore.models.json.LatestReleaseDto;
import com.nandshift.silencercore.ui.models.CheckForUpdateResult;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.concurrent.Worker;
import javafx.concurrent.WorkerStateEvent;

public class CheckForUpdateServiceTest {

    private LicenseService licenseService;
    private DefinitionUpdater definitionUpdater;
    private RuleEngine ruleEngine;
    private ConfigManager configManager;
    private AppVersionChecker appVersionChecker;
    private WindowManager windowManager;
    private WindowsSystemTray windowsSystemTray;

    private MockedStatic<WindowManager> mockedWindowManager;
    private MockedStatic<WindowsSystemTray> mockedWindowsSystemTray;

    @BeforeAll
    static void initJfx() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // Toolkit already initialized
        }
    }

    @SuppressWarnings("null")
    @BeforeEach
    void setUp() throws Exception {
        licenseService = mock(LicenseService.class);
        definitionUpdater = mock(DefinitionUpdater.class);
        ruleEngine = mock(RuleEngine.class);
        configManager = mock(ConfigManager.class);
        appVersionChecker = mock(AppVersionChecker.class);
        
        windowManager = mock(WindowManager.class);
        windowsSystemTray = mock(WindowsSystemTray.class);

        mockedWindowManager = mockStatic(WindowManager.class);
        mockedWindowManager.when(WindowManager::getInstance).thenReturn(windowManager);

        mockedWindowsSystemTray = mockStatic(WindowsSystemTray.class);
        mockedWindowsSystemTray.when(WindowsSystemTray::getInstance).thenReturn(windowsSystemTray);

        when(configManager.getLocale()).thenReturn(Locale.ENGLISH);

        CheckForUpdateService.initialize(licenseService, definitionUpdater, ruleEngine, configManager, appVersionChecker);
    }

    @AfterEach
    void tearDown() {
        mockedWindowManager.close();
        mockedWindowsSystemTray.close();
    }

    @Test
    void testCreateTaskSuccess() throws Exception {
        LatestReleaseDto mockRelease = new LatestReleaseDto();
        mockRelease.setTag_name("v1.0.1");
        when(appVersionChecker.fetchLatestRelease()).thenReturn(mockRelease);

        ActiveRules mockRules = new ActiveRules("2026-05-08", null, Collections.emptyMap(), null, null, Collections.emptyMap(), Collections.emptyMap());
        when(definitionUpdater.checkForUpdates()).thenReturn(mockRules);

        CheckForUpdateService service = CheckForUpdateService.getInstance();
        Task<CheckForUpdateResult> task = service.createTask();
        
        task.run();
        CheckForUpdateResult result = task.get();
        
        assertThat(result.isAppVersionCheckSucceeded()).isTrue();
        assertThat(result.latestReleaseDto()).isEqualTo(mockRelease);
        assertThat(result.isUpdaterSucceeded()).isTrue();
        assertThat(result.rules()).isEqualTo(mockRules);
    }

    @Test
    void testCreateTaskFailure() throws Exception {
        when(appVersionChecker.fetchLatestRelease()).thenReturn(null);
        when(definitionUpdater.checkForUpdates()).thenThrow(new DefinitionUpdaterException("Test"));

        CheckForUpdateService service = CheckForUpdateService.getInstance();
        Task<CheckForUpdateResult> task = service.createTask();
        
        task.run();
        CheckForUpdateResult result = task.get();
        
        assertThat(result.isAppVersionCheckSucceeded()).isFalse();
        assertThat(result.latestReleaseDto()).isNull();
        assertThat(result.isUpdaterSucceeded()).isFalse();
        assertThat(result.rules()).isNull();
    }

    @Test
    void testStartImmediately() {
        CheckForUpdateService service = CheckForUpdateService.getInstance();
        service.startImmediately();
        // Just checking it doesn't crash.
        service.startImmediately();
    }

    @SuppressWarnings("null")
    @Test
    void testFailedEventHandle() throws Exception {
        CheckForUpdateService service = CheckForUpdateService.getInstance();
        
        WorkerStateEvent event = mock(WorkerStateEvent.class);
        @SuppressWarnings("rawtypes")
        Worker worker = mock(Worker.class);
        when(event.getSource()).thenReturn(worker);
        when(worker.getException()).thenReturn(new RuntimeException("Test Exception"));

        Method failedMethod = CheckForUpdateService.class.getDeclaredMethod("failedEventHandle", WorkerStateEvent.class);
        failedMethod.setAccessible(true);
        failedMethod.invoke(service, event);

        verify(windowManager, times(1)).setAppUpdateAvailable(false, null);
    }
}
