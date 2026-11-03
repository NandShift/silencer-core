/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.core.AppVersionChecker;
import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.core.DefinitionUpdater;
import com.nandshift.silencercore.core.LicenseService;
import com.nandshift.silencercore.core.RuleEngine;
import com.nandshift.silencercore.core.SystemState;
import com.nandshift.silencercore.exceptions.DefinitionUpdaterException;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.models.ActiveRules;
import com.nandshift.silencercore.models.json.LatestReleaseDto;
import com.nandshift.silencercore.nativeapi.win32.User32;
import com.nandshift.silencercore.nativeapi.win32.Win32Const.NotifyIconDataInfoFlags;
import com.nandshift.silencercore.ui.models.CheckForUpdateResult;
import com.nandshift.silencercore.ui.models.LatestRelease;

import javafx.application.Platform;
import javafx.concurrent.ScheduledService;
import javafx.concurrent.Task;
import javafx.concurrent.WorkerStateEvent;
import javafx.util.Duration;

public class CheckForUpdateService extends ScheduledService<CheckForUpdateResult> {
    private static final Logger LOGGER = LoggerFactory.getLogger(CheckForUpdateService.class);
    private static final String KEY_RULE_UPDATE_SERVICE_DELAY_MIN = "rule.update.service.delay.min";
    private static final String KEY_RULE_UPDATE_SERVICE_PERIOD_MIN = "rule.update.service.period.min";
    private static final String SHELL_TRAY_WND_CLASS = "Shell_TrayWnd";
    private static final long SHELL_POLL_INTERVAL_MILLIS = 2000L;

    private SystemState systemState;
    private LicenseService licenseService;
    private DefinitionUpdater definitionUpdater;
    private RuleEngine ruleEngine;
    private ConfigManager configManager;
    private AppVersionChecker appVersionChecker;
    private WindowManager windowManager;
    private WindowsSystemTray windowsSystemTray;
    private User32 user32;

    private static final CheckForUpdateService INSTANCE = new CheckForUpdateService();

    private boolean isStartedImmediately = false;
    private boolean isRestarting = false;

    private CheckForUpdateService() {
    }

    public static CheckForUpdateService getInstance() {
        if (INSTANCE.licenseService == null)
            throw new IllegalStateException("CheckForUpdateService is not initialized.");
        return INSTANCE;
    }

    public static void initialize(SystemState systemState, LicenseService licenseService, DefinitionUpdater definitionUpdater,
            RuleEngine ruleEngine, ConfigManager configManager, AppVersionChecker appVersionChecker, User32 user32)
            throws InitializeException {
        try {
            LOGGER.info("Initializing CheckForUpdateService...");
            INSTANCE.systemState = systemState;
            INSTANCE.licenseService = licenseService;
            INSTANCE.definitionUpdater = definitionUpdater;
            INSTANCE.ruleEngine = ruleEngine;
            INSTANCE.configManager = configManager;
            INSTANCE.appVersionChecker = appVersionChecker;
            INSTANCE.user32 = user32;
            INSTANCE.windowManager = WindowManager.getInstance();
            INSTANCE.windowsSystemTray = WindowsSystemTray.getInstance();
            INSTANCE.setDelay(Duration.minutes(MiscHelper.getSafeIntProperty(KEY_RULE_UPDATE_SERVICE_DELAY_MIN, 5)));
            INSTANCE.setPeriod(
                    Duration.minutes(MiscHelper.getSafeIntProperty(KEY_RULE_UPDATE_SERVICE_PERIOD_MIN, 180)));
            INSTANCE.setOnSucceeded(INSTANCE::succeededEventHandle);
            INSTANCE.setOnFailed(INSTANCE::failedEventHandle);
            INSTANCE.setOnCancelled(INSTANCE::cancelledEventHandle);

            if (definitionUpdater.isCacheMissingOrExpired()) {
                INSTANCE.setDelay(Duration.seconds(15));
            }
            LOGGER.info("CheckForUpdateService initialized.");
        } catch (Throwable e) {
            throw new InitializeException(CheckForUpdateService.class.getName(), e);
        }
    }

    public void startImmediately() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> startImmediately());
            return;
        }
        if (!systemState.isAdmin()) {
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
            LOGGER.error("Failed to start CheckForUpdateService immediately.", t);
            resetImmediateStart();
        } finally {
            isRestarting = false;
        }
    }

    @Override
    protected Task<CheckForUpdateResult> createTask() {
        return new Task<>() {
            @Override
            protected CheckForUpdateResult call() throws Exception {
                LOGGER.debug("Background CheckForUpdateService is waking up...");
                if (!systemState.isAdmin()) {
                    return null;
                }
                final boolean forceRemoteCheck = isStartedImmediately;
                waitForDesktopShellReady();
                LatestReleaseDto latestRelease = appVersionChecker.fetchLatestRelease();
                boolean isAppVersionCheckSucceeded = latestRelease != null;
                boolean isUpdaterSucceeded = false;
                ActiveRules rules = null;
                try {
                    rules = definitionUpdater.checkForUpdates(forceRemoteCheck);
                    isUpdaterSucceeded = true;
                } catch (DefinitionUpdaterException e) {
                    isUpdaterSucceeded = false;
                }
                return new CheckForUpdateResult(isAppVersionCheckSucceeded, latestRelease, isUpdaterSucceeded, rules);
            }
        };
    }

    private boolean waitForDesktopShellReady() throws InterruptedException {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment trayClassName = arena.allocateFrom(SHELL_TRAY_WND_CLASS, StandardCharsets.UTF_16LE);
            boolean loggedWait = false;
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    MemorySegment trayHwnd = user32.findWindowW(trayClassName, MemorySegment.NULL);
                    if (trayHwnd != null && !MemorySegment.NULL.equals(trayHwnd)) {
                        if (loggedWait) {
                            LOGGER.info("Desktop shell (Shell_TrayWnd) detected.");
                        }
                        return true;
                    }
                } catch (Throwable t) {
                    LOGGER.warn("findWindowW(Shell_TrayWnd) threw an exception;", t);
                    return true;
                }
                if (!loggedWait) {
                    LOGGER.info(
                        "Waiting for Windows desktop shell (Shell_TrayWnd) before starting update check task...");
                    loggedWait = true;
                }
                Thread.sleep(SHELL_POLL_INTERVAL_MILLIS);
            }
            return false;
        }
    }

    private void succeededEventHandle(WorkerStateEvent event) {
        LOGGER.debug("The task of CheckForUpdateService succeeded.");
        if (!systemState.isAdmin()) {
            return;
        }
        final boolean userAction = isStartedImmediately;
        CheckForUpdateResult result = getValue();
        boolean isUpdateAvailable = appVersionChecker.isUpdateAvailable(result.latestReleaseDto());
        final Boolean successAVC;

        // AppVersionChecker
        if (result.isAppVersionCheckSucceeded() && isUpdateAvailable) {
            LOGGER.info("A new version of Silencer Core is available.");
            windowManager.setAppUpdateAvailable(isUpdateAvailable, convert(result.latestReleaseDto()));
            successAVC = true;
        } else if (result.isAppVersionCheckSucceeded() && !isUpdateAvailable) {
            LOGGER.info("Silencer Core is up to date.");
            windowManager.setAppUpdateAvailable(isUpdateAvailable, null);
            successAVC = null;
        } else {
            LOGGER.warn("AppVersionCheck failed.");
            windowManager.setAppUpdateAvailable(false, null);
            successAVC = false;
        }

        // DefinitionUpdater
        if (result.isUpdaterSucceeded() && result.rules() != null) {
            LOGGER.info("Applying hot-swap rules in background. Version: {}", result.rules().version);
            CompletableFuture.runAsync(() -> {
                ruleEngine.updateActiveRules(result.rules());
                configManager.enforceActiveRulesAndSaveIfNecessary();
            }).thenRun(() -> Platform.runLater(() -> {
                windowManager.refreshDashboard();
                completeSucceededEventHandle(result, userAction, successAVC, true);
            })).exceptionally(ex -> {
                LOGGER.error("Failed to apply updated rules.", ex);
                Platform.runLater(() -> {
                    completeSucceededEventHandle(result, userAction, successAVC, false);
                });
                return null;
            });
        } else if (result.isUpdaterSucceeded() && result.rules() == null) {
            LOGGER.info("Definitions are up to date.");
            completeSucceededEventHandle(result, userAction, successAVC, null);
        } else {
            LOGGER.warn("DefinitionUpdater failed.");
            completeSucceededEventHandle(result, userAction, successAVC, false);
        }
    }
    private void completeSucceededEventHandle(CheckForUpdateResult result, boolean userAction,
            Boolean successAVC, Boolean successDU) {
        if (userAction) {
            resetImmediateStart();
        }

        // Message
        Boolean errorMsg = null;
        StringBuilder message = new StringBuilder();
        boolean notificationBalloon = userAction && !windowManager.isDashboardDisplayed();
        ResourceBundle resource = ResourceBundle.getBundle(SilencerCore.MESSAGE_BUNDLE, configManager.getLocale());
        if (successAVC != null && successAVC) {
            if (successDU != null && successDU) {
                if (notificationBalloon) {
                    message.append(resource.getString("message.app.update.available"));
                    message.append("\n");
                    message.append(MessageFormat.format(resource.getString("message.definitions.updated"),
                            result.rules().version));
                    errorMsg = false;
                } else {
                    message.append(MessageFormat.format(resource.getString("message.definitions.updated"),
                            result.rules().version));
                    errorMsg = false;
                }
            } else if (successDU == null) {
                if (notificationBalloon) {
                    message.append(resource.getString("message.app.update.available"));
                    message.append("\n");
                    message.append(resource.getString("message.definitions.uptodate"));
                    errorMsg = false;
                } else {
                    message.append(resource.getString("message.definitions.uptodate"));
                    errorMsg = null;
                }
            } else if (!successDU) {
                if (notificationBalloon) {
                    message.append(resource.getString("message.app.update.available"));
                    errorMsg = false;
                } else {
                    message.append(resource.getString("message.definitions.update.failed"));
                    errorMsg = true;
                }
            }
        } else if (successAVC == null) {
            if (successDU != null && successDU) {
                if (notificationBalloon) {
                    message.append(MessageFormat.format(resource.getString("message.definitions.updated"),
                            result.rules().version));
                    message.append("\n");
                    message.append(resource.getString("message.app.uptodate"));
                    errorMsg = false;
                } else {
                    message.append(MessageFormat.format(resource.getString("message.definitions.updated"),
                            result.rules().version));
                    errorMsg = false;
                }
            } else if (successDU == null) {
                message.append(resource.getString("message.app.definitions.uptodate"));
                errorMsg = null;
            } else if (!successDU) {
                message.append(resource.getString("message.definitions.update.failed"));
                errorMsg = true;
            }
        } else if (!successAVC) {
            if (successDU != null && successDU) {
                message.append(MessageFormat.format(resource.getString("message.definitions.updated"),
                        result.rules().version));
                errorMsg = false;
            } else if (successDU == null) {
                message.append(resource.getString("message.app.version.check.failed"));
                errorMsg = true;
            } else if (!successDU) {
                message.append(resource.getString("message.app.version.check.failed"));
                errorMsg = true;
            }
        }
        if (message.length() > 0) {
            if (notificationBalloon) {
                windowsSystemTray.showNotification(message.toString(), errorMsg == null || !errorMsg
                        ? NotifyIconDataInfoFlags.NIIF_INFO
                        : NotifyIconDataInfoFlags.NIIF_ERROR);
            } else {
                windowManager.showStatusMessageOnDashboard(message.toString(), errorMsg);
            }
        }
    }

    private void failedEventHandle(WorkerStateEvent event) {
        LOGGER.debug("The task of CheckForUpdateService failed.");
        if (!systemState.isAdmin()) {
            return;
        }
        boolean userAction = false;
        if (isStartedImmediately) {
            resetImmediateStart();
            userAction = true;
        }
        Throwable e = event.getSource().getException();
        LOGGER.error("CheckForUpdateService failed.", e);
        windowManager.setAppUpdateAvailable(false, null);
        boolean notificationBalloon = userAction && !windowManager.isDashboardDisplayed();
        ResourceBundle resource = ResourceBundle.getBundle(SilencerCore.MESSAGE_BUNDLE, configManager.getLocale());
        String message = resource.getString("message.app.version.check.failed");
        if (notificationBalloon) {
            windowsSystemTray.showNotification(message, NotifyIconDataInfoFlags.NIIF_ERROR);
        } else {
            windowManager.showStatusMessageOnDashboard(message, true);
        }
    }

    private void cancelledEventHandle(WorkerStateEvent event) {
        LOGGER.debug("The task of CheckForUpdateService cancelled.");
        if (!systemState.isAdmin()) {
            return;
        }
        if (isStartedImmediately && !isRestarting) {
            resetImmediateStart();
        }
    }

    private void resetImmediateStart() {
        setDelay(Duration.minutes(MiscHelper.getSafeIntProperty(KEY_RULE_UPDATE_SERVICE_PERIOD_MIN, 180)));
        isStartedImmediately = false;
    }

    private LatestRelease convert(LatestReleaseDto dto) {
        if (dto == null)
            return null;
        return new LatestRelease(dto.getTag_name(), dto.getName(), dto.getBody(), dto.getBinary_url());
    }
}