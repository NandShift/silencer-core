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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.foreign.MemorySegment;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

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
import com.nandshift.silencercore.core.SystemState;
import com.nandshift.silencercore.exceptions.DefinitionUpdaterException;
import com.nandshift.silencercore.models.ActiveRules;
import com.nandshift.silencercore.models.json.LatestReleaseDto;
import com.nandshift.silencercore.nativeapi.win32.User32;
import com.nandshift.silencercore.ui.models.CheckForUpdateResult;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.concurrent.Worker;
import javafx.concurrent.WorkerStateEvent;

public class CheckForUpdateServiceTest {

    private SystemState systemState;
    private LicenseService licenseService;
    private DefinitionUpdater definitionUpdater;
    private RuleEngine ruleEngine;
    private ConfigManager configManager;
    private AppVersionChecker appVersionChecker;
    private WindowManager windowManager;
    private WindowsSystemTray windowsSystemTray;
    private User32 user32;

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
    void setUp() throws Throwable {
        systemState = mock(SystemState.class);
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
        user32 = mock(User32.class);

        when(systemState.isAdmin()).thenReturn(true);
        when(configManager.getLocale()).thenReturn(Locale.ENGLISH);
        when(user32.findWindowW(any(), any())).thenReturn(MemorySegment.ofAddress(0x1000L));

        runOnFxAndWait(() -> {
            try {
                CheckForUpdateService.initialize(systemState, licenseService, definitionUpdater, ruleEngine, configManager, appVersionChecker, user32);
                CheckForUpdateService service = CheckForUpdateService.getInstance();
                Field windowManagerField = CheckForUpdateService.class.getDeclaredField("windowManager");
                windowManagerField.setAccessible(true);
                windowManagerField.set(service, windowManager);
                Field trayField = CheckForUpdateService.class.getDeclaredField("windowsSystemTray");
                trayField.setAccessible(true);
                trayField.set(service, windowsSystemTray);
                Field startedField = CheckForUpdateService.class.getDeclaredField("isStartedImmediately");
                startedField.setAccessible(true);
                startedField.set(service, false);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    private void runOnFxAndWait(Runnable action) throws Exception {
        if (Platform.isFxApplicationThread()) {
            action.run();
            return;
        }
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } finally {
                latch.countDown();
            }
        });
        latch.await(5, TimeUnit.SECONDS);
    }

    private void cancelAndResetService() throws Exception {
        CheckForUpdateService service = CheckForUpdateService.getInstance();
        runOnFxAndWait(service::cancel);
        for (int i = 0; i < 50; i++) {
            AtomicBoolean running = new AtomicBoolean(false);
            runOnFxAndWait(() -> running.set(service.isRunning()));
            if (!running.get()) {
                break;
            }
            Thread.sleep(20);
        }
        runOnFxAndWait(service::reset);
    }

    @AfterEach
    void tearDown() throws Exception {
        try {
            cancelAndResetService();
        } catch (Exception ignored) {
        }
        mockedWindowManager.close();
        mockedWindowsSystemTray.close();
    }

    @Test
    void testCreateTaskSuccess() throws Exception {
        LatestReleaseDto mockRelease = new LatestReleaseDto();
        mockRelease.setTag_name("v1.0.1");
        when(appVersionChecker.fetchLatestRelease()).thenReturn(mockRelease);

        ActiveRules mockRules = new ActiveRules("2026-05-08", null, Collections.emptyMap(), null, null, Collections.emptyMap(), Collections.emptyMap());
        when(definitionUpdater.checkForUpdates(false)).thenReturn(mockRules);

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
        when(definitionUpdater.checkForUpdates(false)).thenThrow(new DefinitionUpdaterException("Test"));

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
    void testCreateTaskWaitsForDesktopShellReady() throws Throwable {
        when(user32.findWindowW(any(), any()))
                .thenReturn(MemorySegment.NULL)
                .thenReturn(MemorySegment.ofAddress(0x1000L));
        when(appVersionChecker.fetchLatestRelease()).thenReturn(null);
        when(definitionUpdater.checkForUpdates(false)).thenReturn(null);

        CheckForUpdateService service = CheckForUpdateService.getInstance();
        Task<CheckForUpdateResult> task = service.createTask();

        task.run();
        CheckForUpdateResult result = task.get();

        assertThat(result).isNotNull();
        verify(user32, times(2)).findWindowW(any(), any());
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
