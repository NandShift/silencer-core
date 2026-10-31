/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.core.os.SystemController;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.ui.models.DashboardMetrics;

import javafx.application.Platform;
import javafx.concurrent.ScheduledService;
import javafx.concurrent.Task;
import javafx.util.Duration;

public class DashboardRefreshService extends ScheduledService<DashboardMetrics> {
    private static final Logger LOGGER = LoggerFactory.getLogger(DashboardRefreshService.class);

    private ConfigManager configManager;
    private SystemController systemController;

    private static final DashboardRefreshService INSTANCE = new DashboardRefreshService();

    private boolean isStartedImmediately = false;
    private boolean isRestarting = false;

    private DashboardRefreshService() {
    }

    public static DashboardRefreshService getInstance() {
        if (INSTANCE.systemController == null)
            throw new IllegalStateException("DashboardRefreshService is not initialized.");
        return INSTANCE;
    }

    public static void initialize(ConfigManager configManager, SystemController systemController)
            throws InitializeException {
        try {
            LOGGER.info("Initializing DashboardRefreshService...");
            INSTANCE.configManager = configManager;
            INSTANCE.systemController = systemController;
            INSTANCE.setDelay(Duration.millis(configManager.getDashboardRefreshInterval()));
            INSTANCE.setPeriod(Duration.millis(configManager.getDashboardRefreshInterval()));
            LOGGER.info("DashboardRefreshService initialized.");
        } catch (Throwable e) {
            throw new InitializeException(DashboardRefreshService.class.getName(), e);
        }
    }

    public void startImmediately() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::startImmediately);
            return;
        }
        if (isStartedImmediately)
            return;
        try {
            isStartedImmediately = true;
            setDelay(Duration.ZERO);
            isRestarting = true;
            restart();
        } catch (Throwable t) {
            LOGGER.error("Failed to start DashboardRefreshService immediately.", t);
            resetImmediateStart();
        } finally {
            isRestarting = false;
        }
    }

    public void updateRefreshInterval() {
        int interval = configManager.getDashboardRefreshInterval();
        setDelay(Duration.millis(interval));
        setPeriod(Duration.millis(interval));
        if (getState() != State.CANCELLED) {
            startImmediately();
            LOGGER.info("Interval of DashboardRefreshService is updated to {} ms. DashboardRefreshService is restarted.", interval);
        } else {
            LOGGER.info("Interval of DashboardRefreshService is updated to {} ms. ", interval);
        }
    }

    @Override
    protected Task<DashboardMetrics> createTask() {
        return new Task<>() {
            @Override
            protected DashboardMetrics call() throws Exception {
                LOGGER.debug("Background DashboardRefreshService is waking up...");
                MiscHelper.logHeapUsage();
                return getMetrics();
            }
        };
    }

    public DashboardMetrics getMetrics() throws Exception {
        try {
            return new DashboardMetrics(
                    systemController.isTelemetryBlocked(),
                    systemController.getActiveProcesses(),
                    systemController.getNumOfSilencedProcesses(),
                    systemController.getReclaimedRAMSize());
        } catch (Throwable e) {
            if (e instanceof Error)
                throw new RuntimeException(e);
            else
                throw (Exception) e;
        }
    }

    public void resetImmediateStart() {
        setDelay(Duration.millis(configManager.getDashboardRefreshInterval()));
        isStartedImmediately = false;
    }

    public boolean isStartedImmediately() {
        return isStartedImmediately;
    }

    public boolean isRestarting() {
        return isRestarting;
    }
}