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
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.core.SystemState;
import com.nandshift.silencercore.core.UiPrefsStore;
import com.nandshift.silencercore.models.UiPrefs;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Shell32;
import com.nandshift.silencercore.nativeapi.win32.User32;
import com.nandshift.silencercore.ui.models.LatestRelease;

import atlantafx.base.theme.PrimerLight;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class WindowManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(WindowManager.class);

    private Stage dashboardStage;
    private MainDashboardController dashboardController;

    private Stage settingsStage;
    private SettingsController settingsController;

    private WindowsSystemTray windowsSystemTray;

    private UiPrefs uiPrefs;

    private boolean dashboardShownOnce = false;
    private boolean settingsShownOnce = false;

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
                applyWindowCoordinatesAndSize(dashboardStage, true);
                restoreDashboardSortOrder();
                resetScrollbarOnDashboard();
                resetSearchFieldOnDashboard();
                dashboardStage.show();
                dashboardShownOnce = true;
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
                applyWindowCoordinatesAndSize(settingsStage, false);
                resetScrollbarOnSettings();
                settingsStage.show();
                settingsShownOnce = true;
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

    public void setUpSystemTray(Runnable callback) {
        if (windowsSystemTray == null) {
            windowsSystemTray = WindowsSystemTray.getInstance();
            windowsSystemTray.setUp(SystemState.getInstance(), Kernel32.getInstance(), User32.getInstance(), Shell32.getInstance(),
                    this::systemTrayExceptionHandler);
            windowsSystemTray.setOsShutdownCallback(callback);
        }
    }

    public synchronized void startSystemTray() {
        if (windowsSystemTray == null || windowsSystemTray.isRunning())
            return;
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
        if (dashboardShownOnce) {
            captureDashboardUiPrefs();
        }
        if (settingsShownOnce) {
            captureSettingsUiPrefs();
        }
        dashboardShownOnce = false;
        settingsShownOnce = false;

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

    private synchronized void loadUiPrefs() {
        if (uiPrefs != null)
            return;
        uiPrefs = UiPrefsStore.getInstance().loadUiPrefs();
    }

    private void captureDashboardUiPrefs() {
        if (uiPrefs == null)
            loadUiPrefs();
        if (dashboardStage != null && dashboardShownOnce && !Double.isNaN(dashboardStage.getX())
                && !dashboardStage.isIconified()) {
            uiPrefs.dashboardX = dashboardStage.getX();
            uiPrefs.dashboardY = dashboardStage.getY();
            uiPrefs.dashboardWidth = dashboardStage.getWidth();
            uiPrefs.dashboardHeight = dashboardStage.getHeight();
        }
    }

    private void captureSettingsUiPrefs() {
        if (uiPrefs == null)
            loadUiPrefs();
        if (settingsStage != null && settingsShownOnce && !Double.isNaN(settingsStage.getX())
                && !settingsStage.isIconified()) {
            uiPrefs.settingsX = settingsStage.getX();
            uiPrefs.settingsY = settingsStage.getY();
            uiPrefs.settingsWidth = settingsStage.getWidth();
            uiPrefs.settingsHeight = settingsStage.getHeight();
        }
    }

    private UiPrefs captureUiPrefs() {
        if (uiPrefs == null)
            loadUiPrefs();
        captureDashboardUiPrefs();
        captureSettingsUiPrefs();

        UiPrefs snapshot = new UiPrefs();
        snapshot.dashboardX = uiPrefs.dashboardX;
        snapshot.dashboardY = uiPrefs.dashboardY;
        snapshot.dashboardWidth = uiPrefs.dashboardWidth;
        snapshot.dashboardHeight = uiPrefs.dashboardHeight;
        snapshot.settingsX = uiPrefs.settingsX;
        snapshot.settingsY = uiPrefs.settingsY;
        snapshot.settingsWidth = uiPrefs.settingsWidth;
        snapshot.settingsHeight = uiPrefs.settingsHeight;
        return snapshot;
    }

    public void saveUiPrefsSync() {
        final UiPrefs snapshot = captureUiPrefs();
        UiPrefsStore.getInstance().persistUiPrefs(snapshot);
    }

    private void saveUiPrefsAsync() {
        final UiPrefs snapshot = captureUiPrefs();

        CompletableFuture.runAsync(() -> {
            UiPrefsStore.getInstance().persistUiPrefs(snapshot);
        }).exceptionally(exception -> {
            LOGGER.warn("Failed to persist ui_prefs.", exception);
            return null;
        });
    }

    private void applyWindowCoordinatesAndSize(Stage stage, boolean isDashboard) {
        loadUiPrefs();
        Double uiPrefsX = isDashboard ? uiPrefs.dashboardX : uiPrefs.settingsX;
        Double uiPrefsY = isDashboard ? uiPrefs.dashboardY : uiPrefs.settingsY;
        Double uiPrefsWidth = isDashboard ? uiPrefs.dashboardWidth : uiPrefs.settingsWidth;
        Double uiPrefsHeight = isDashboard ? uiPrefs.dashboardHeight : uiPrefs.settingsHeight;
        double prefWidth = ((Region) stage.getScene().getRoot()).getPrefWidth();
        double prefHeight = ((Region) stage.getScene().getRoot()).getPrefHeight();
        double minWidth = stage.getMinWidth();
        double minHeight = stage.getMinHeight();
        double maxWidth = stage.getMaxWidth();
        double maxHeight = stage.getMaxHeight();

        double finalWidth = prefWidth;
        double finalHeight = prefHeight;
        if (uiPrefsWidth != null && uiPrefsWidth >= minWidth && uiPrefsWidth <= maxWidth) {
            finalWidth = uiPrefsWidth;
        }
        if (uiPrefsHeight != null && uiPrefsHeight >= minHeight && uiPrefsHeight <= maxHeight) {
            finalHeight = uiPrefsHeight;
        }

        stage.setWidth(finalWidth);
        stage.setHeight(finalHeight);

        // 2. Apply Coordinates with Multi-Monitor Bounds Check
        if (uiPrefsX != null && uiPrefsY != null && !Double.isNaN(uiPrefsX) && !Double.isNaN(uiPrefsY)) {
            if (!Screen.getScreensForRectangle(uiPrefsX, uiPrefsY, finalWidth, finalHeight).isEmpty()) {
                stage.setX(uiPrefsX);
                stage.setY(uiPrefsY);
                return; // Successfully placed on an active screen
            } else {
                LOGGER.warn("Saved window coordinates for {} were off-screen. Re-centering.",
                        isDashboard ? "Dashboard" : "Settings");
            }
        }

        // Fallback: Force center on the Primary Screen (ignores current monitor)
        Rectangle2D primaryBounds = Screen.getPrimary().getVisualBounds();
        stage.setX(primaryBounds.getMinX() + (primaryBounds.getWidth() - finalWidth) / 2);
        stage.setY(primaryBounds.getMinY() + (primaryBounds.getHeight() - finalHeight) / 2);
    }

    public void resetWindowSizeAndPosition() {
        Platform.runLater(() -> {
            LOGGER.info("Resetting window layout to defaults.");
            uiPrefs = new UiPrefs(); // Wipe memory
            dashboardShownOnce = dashboardStage != null && dashboardStage.isShowing();
            settingsShownOnce = settingsStage != null && settingsStage.isShowing();

            CompletableFuture.runAsync(() -> {
                UiPrefsStore.getInstance().persistUiPrefs(new UiPrefs());
            }).exceptionally(e -> {
                LOGGER.warn("Failed to clear ui_prefs.", e);
                return null;
            });

            Consumer<Stage> snapToPrimaryCenter = (stage) -> {
                if (stage == null)
                    return;

                Region root = (Region) stage.getScene().getRoot();
                double w = root.getPrefWidth();
                double h = root.getPrefHeight();

                stage.setWidth(w);
                stage.setHeight(h);

                Rectangle2D primaryBounds = Screen.getPrimary().getVisualBounds();
                stage.setX(primaryBounds.getMinX() + (primaryBounds.getWidth() - w) / 2);
                stage.setY(primaryBounds.getMinY() + (primaryBounds.getHeight() - h) / 2);
            };

            snapToPrimaryCenter.accept(dashboardStage);
            snapToPrimaryCenter.accept(settingsStage);

        });
    }

    public void preloadDashboard() {
        if (dashboardStage != null) {
            LOGGER.info("Pre-rendering dashboard in the background...");
            dashboardStage.setOpacity(0);
            dashboardStage.show();
            dashboardStage.hide();
            dashboardStage.setOpacity(1);
        }
    }

    public void preloadSettings() {
        if (settingsStage != null) {
            LOGGER.info("Pre-rendering settings in the background...");
            settingsStage.setOpacity(0);
            settingsStage.show();
            settingsStage.hide();
            settingsStage.setOpacity(1);
        }
    }

    public void enableWindowPersistence() {
        LOGGER.info("Enabling window state persistence listeners.");
        if (dashboardStage != null) {
            dashboardStage.setOnHidden(e -> {
                if (!dashboardShownOnce) {
                    return;
                }
                saveUiPrefsAsync();
            });
        }

        if (settingsStage != null) {
            settingsStage.setOnHidden(e -> {
                if (!settingsShownOnce) {
                    return;
                }
                saveUiPrefsAsync();
            });
        }
    }
}