/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui;

import java.util.Locale;
import java.util.ResourceBundle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Shell32;
import com.nandshift.silencercore.nativeapi.win32.User32;
import com.nandshift.silencercore.ui.models.LatestRelease;

import atlantafx.base.theme.PrimerLight;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class WindowManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(WindowManager.class);

    private Stage dashboardStage;
    private MainDashboardController dashboardController;

    private Stage settingsStage;
    private SettingsController settingsController;

    private WindowsSystemTray windowsSystemTray;

    private static final WindowManager INSTANCE = new WindowManager();

    private WindowManager() {
    }

    public static WindowManager getInstance() {
        return INSTANCE;
    }

    public void showDashboard(boolean hideSystemTrayAnchorStage) {
        Platform.runLater(() -> {
            if (hideSystemTrayAnchorStage)
                windowsSystemTray.hideAnchorStage();

            if (dashboardStage.isIconified())
                dashboardStage.setIconified(false);

            if (!dashboardStage.isShowing()) {
                restorePrefWidthHeight(dashboardStage, (Region) dashboardStage.getScene().getRoot());
                restoreDashboardSortOrder();
                resetScrollbarOnDashboard();
                resetSearchFieldOnDashboard();
                dashboardStage.show();
            }

            dashboardStage.toFront();

            // FIX for Windows 10: Force Windows OS to yield foreground focus
            dashboardStage.setAlwaysOnTop(true);
            dashboardStage.setAlwaysOnTop(false);

            dashboardStage.requestFocus();

            if (settingsStage.isShowing() && !settingsStage.isIconified()) {
                settingsStage.hide();
                showSettings(false);
            } else if (settingsStage.isShowing() && settingsStage.isIconified()) {
                settingsStage.setIconified(false);
                settingsStage.hide();
                showSettings(false);
            }
        });
    }

    public void showSettings(boolean hideSystemTrayAnchorStage) {
        Platform.runLater(() -> {
            if (hideSystemTrayAnchorStage)
                windowsSystemTray.hideAnchorStage();
            synchronized (this) {
                if (settingsStage == null)
                    buildSettingsStage();
            }
            if (!settingsStage.isShowing())
                settingsController.loadConfigurationToUI();
            
            if (dashboardStage.isShowing() && dashboardStage.isIconified()) {
                dashboardStage.setIconified(false);
            }
            
            if (settingsStage.isIconified())
                settingsStage.setIconified(false);

            if (!settingsStage.isShowing()) {
                restorePrefWidthHeight(settingsStage, (Region) settingsStage.getScene().getRoot());
                resetScrollbarOnSettings();
                settingsStage.show();
            }

            settingsStage.toFront();

            // FIX for Windows 10: Force Windows OS to yield foreground focus
            settingsStage.setAlwaysOnTop(true);
            settingsStage.setAlwaysOnTop(false);

            settingsStage.requestFocus();
        });
    }

    public void showDashboardAndGoToAbout(boolean hideSystemTrayAnchorStage) {
        showDashboard(hideSystemTrayAnchorStage);
        Platform.runLater(() -> {
            if (dashboardController != null)
                dashboardController.handleAbout();
        });
    }

    public void showSettingsAndGoToLicense(boolean hideDashboard) {
        showSettings(false);
        Platform.runLater(() -> {
            if (settingsController != null) {
                settingsController.goToLicenseTab();
            }
        });
    }

    public void showSettingsAndGoToGeneral(boolean hideSystemTrayAnchorStage) {
        showSettings(hideSystemTrayAnchorStage);
        Platform.runLater(() -> {
            if (settingsController != null) {
                settingsController.goToGeneralTab();
            }
        });
    }

    public void showSettingsAndAddSafe(String processName) {
        showSettings(false);
        Platform.runLater(() -> {
            if (settingsController != null) {
                settingsController.requestAddSafeProcess(processName);
            }
        });
    }

    public void showSettingsAndAddTarget(String processName) {
        showSettings(false);
        Platform.runLater(() -> {
            if (settingsController != null) {
                settingsController.requestAddTargetProcess(processName);
            }
        });
    }

    public void buildDashboardStage(Stage dashboardStage) {
        try {
            Application.setUserAgentStylesheet(resolveUserAgentStyleSheet());
            this.dashboardStage = dashboardStage;
            this.dashboardStage.initStyle(StageStyle.UNDECORATED);
            buildDashboardStage();
        } catch (Exception e) {
            LOGGER.error("Failed to build Dashboard stage", e);
            SilencerCore.showFatalErrorDialog(Thread.currentThread(), "Failed to build Dashboard stage", e);
            SilencerCore.waitAndHalt();
        }
    }

    private void buildDashboardStage() throws Exception {
        Locale locale = ConfigManager.getInstance().getLocale();
        LOGGER.info("Building Dashboard stage with locale: {}", locale.getDisplayLanguage());
        var resourceBundle = ResourceBundle.getBundle(SilencerCore.MESSAGE_BUNDLE, locale);
        var fxmlLoader = new FXMLLoader(getClass().getResource(MainDashboardController.MAIN_DASHBOARD_FXML_PATH),
                resourceBundle);
        var scene = new Scene(fxmlLoader.load());
        dashboardStage.setTitle(resourceBundle.getString("app.title"));
        dashboardStage.setScene(scene);
        dashboardController = fxmlLoader.getController();
        dashboardController.setUpShowingListener(dashboardStage);

        WindowResizeHelper.attach(dashboardStage, (Region) scene.getRoot());
        applyLocalizationFontFix((Region) scene.getRoot(), locale);
        LOGGER.info("Dashboard stage has been built.");
    }

    public synchronized void startSystemTray() {
        if (windowsSystemTray == null) {
            windowsSystemTray = WindowsSystemTray.getInstance();
            windowsSystemTray.setUp(Kernel32.getInstance(), User32.getInstance(), Shell32.getInstance(),
                    this::systemTrayExceptionHandler);
        } else if (windowsSystemTray.isRunning()) {
            return;
        }
        windowsSystemTray.start();
    }

    public void stopSystemTray() throws Throwable {
        if (windowsSystemTray != null && windowsSystemTray.isRunning()) {
            windowsSystemTray.shutdown();
        }
    }

    private void systemTrayExceptionHandler(Thread t, Throwable e) {
        LOGGER.error("CRITICAL: Uncaught exception in thread {}: {}", t.getName(), e.getMessage(), e);
        if (Platform.isFxApplicationThread()) {
            SilencerCore.showFatalErrorDialog(t, "Critical exception in System Tray thread", e);
            SilencerCore.waitAndHalt();
        } else {
            Platform.runLater(() -> {
                SilencerCore.showFatalErrorDialog(t, "Critical exception in System Tray thread", e);
                SilencerCore.waitAndHalt();
            });
        }
    }

    private String resolveUserAgentStyleSheet() {
        return new PrimerLight().getUserAgentStylesheet();
    }

    public synchronized void buildSettingsStage() {
        try {
            if (settingsStage == null) {
                settingsStage = new Stage();
                if (dashboardStage != null)
                    settingsStage.initOwner(dashboardStage);
                settingsStage.initStyle(StageStyle.UNDECORATED);
            }
            Locale locale = ConfigManager.getInstance().getLocale();
            LOGGER.info("Building Settings stage with locale: {}", locale.getDisplayLanguage());
            var resourceBundle = ResourceBundle.getBundle(SilencerCore.MESSAGE_BUNDLE, locale);
            var fxmlLoader = new FXMLLoader(getClass().getResource(SettingsController.SETTINGS_FXML_PATH),
                    resourceBundle);
            var scene = new Scene(fxmlLoader.load());

            settingsStage.setTitle(resourceBundle.getString("app.title"));
            settingsStage.setScene(scene);

            settingsController = fxmlLoader.getController();
            WindowResizeHelper.attach(settingsStage, (Region) scene.getRoot());
            applyLocalizationFontFix((Region) scene.getRoot(), locale);
            LOGGER.info("Settings stage has been built.");
        } catch (Exception e) {
            LOGGER.error("Failed to build Settings stage", e);
            SilencerCore.showFatalErrorDialog(Thread.currentThread(), "Failed to build Settings stage", e);
            SilencerCore.waitAndHalt();
        }
    }

    public synchronized void rebuildUIs() {
        LOGGER.info("Rebuilding UIs");
        boolean dashboardWasShowing = dashboardStage != null && dashboardStage.isShowing();
        boolean settingsWasShowing = settingsStage != null && settingsStage.isShowing();

        if (dashboardStage != null)
            dashboardStage.close();
        if (settingsStage != null)
            settingsStage.close();

        try {
            windowsSystemTray.updateTextByLocale();
            LatestRelease latestRelease = dashboardController.getLatestRelease();
            boolean isAppUpdateAvailable = dashboardController.isAppUpdateAvailable();

            dashboardController.dispose();
            dashboardController = null;

            settingsController.dispose();
            settingsController = null;

            buildDashboardStage();
            setAppUpdateAvailable(isAppUpdateAvailable, latestRelease);
            buildSettingsStage();

            if (dashboardWasShowing)
                showDashboard(false);
            if (settingsWasShowing)
                showSettings(false);

            LOGGER.info("UIs have been rebuilt.");
        } catch (Throwable e) {
            LOGGER.error("Failed to rebuild UIs for language change", e);
            SilencerCore.showFatalErrorDialog(Thread.currentThread(), "Failed to rebuild UIs for language change",
                    e);
            SilencerCore.waitAndHalt();
        }
    }

    public synchronized void rebuildUIsWithMessageOnSettings(String messageKey, Boolean isError) {
        rebuildUIs();
        Platform.runLater(() -> {
            if (settingsController != null)
                settingsController.showStatusMessageByKey(messageKey, isError);
        });
    }

    public boolean isDashboardDisplayed() {
        if (dashboardStage == null)
            return false;
        return dashboardStage.isShowing() && !dashboardStage.isIconified();
    }

    public void showStatusMessageOnDashboard(String message, Boolean isError) {
        if (dashboardController != null)
            Platform.runLater(() -> {
                dashboardController.showStatusMessage(message, isError);
            });
    }

    public void showStatusMessageOnSettings(String message, Boolean isError) {
        if (settingsController != null)
            Platform.runLater(() -> {
                settingsController.showStatusMessage(message, isError);
            });
    }

    public void refreshDashboard() {
        if (dashboardController != null)
            Platform.runLater(() -> {
                dashboardController.refreshDashboard();
                DashboardRefreshService.getInstance().restart();
                ;
            });
    }

    public void setAppUpdateAvailable(boolean updateAvailable, LatestRelease latestRelease) {
        if (dashboardController != null)
            Platform.runLater(() -> {
                dashboardController.updateAppUpdateBanner(updateAvailable, latestRelease);
            });
    }

    private void restorePrefWidthHeight(Stage stage, Region root) {
        if (stage == null || root == null)
            return;
        double prefWidth = root.getPrefWidth();
        double prefHeight = root.getPrefHeight();
        stage.setWidth(prefWidth);
        stage.setHeight(prefHeight);
    }

    private void applyLocalizationFontFix(Region rootPane, Locale currentLocale) {
        rootPane.getStyleClass().removeIf(style -> style.startsWith("lang-"));

        String langCode = currentLocale.getLanguage();
        rootPane.getStyleClass().add("lang-" + langCode);
    }

    private void restoreDashboardSortOrder() {
        if (dashboardController != null)
            dashboardController.setDefaultSortOrder();
    }

    private void resetScrollbarOnDashboard() {
        if (dashboardController != null)
            dashboardController.resetScrollbar();
    }

    private void resetScrollbarOnSettings() {
        if (settingsController != null)
            settingsController.resetScrollbars();
    }

    private void resetSearchFieldOnDashboard() {
        if (dashboardController != null)
            dashboardController.resetSearchField();
    }
}