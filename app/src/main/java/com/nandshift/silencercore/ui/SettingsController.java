/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui;

import java.awt.Desktop;
import java.io.File;
import java.net.URI;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.kordamp.ikonli.javafx.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.core.CustomHttpClient;
import com.nandshift.silencercore.core.RuleEngine;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.helper.WindowsScheduledTaskHelper;
import com.nandshift.silencercore.models.Config;
import com.nandshift.silencercore.models.ExitBehavior;
import com.nandshift.silencercore.models.KeyValuePair;
import com.nandshift.silencercore.models.Language;
import com.nandshift.silencercore.models.Theme;
import com.nandshift.silencercore.nativeapi.win32.SpNative;
import com.nandshift.silencercore.ui.models.EnumKeyValuePair;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;

public class SettingsController extends BaseController {
    private static final Logger LOGGER = LoggerFactory.getLogger(SettingsController.class);

    public static final String SETTINGS_FXML_PATH = "/fxml/Settings.fxml";
    private static final String DASHBOARD_REFRESH_VALUE_FORMAT = "%.0f ms";
    private static final String AUTOFREEZE_MONITORING_INTERVAL_VALUE_FORMAT = "%.0f s";
    private static final String AUTOFREEZE_STARTUP_DELAY_VALUE_FORMAT = "%.0f s";
    private static final String AUTO_RAM_DROP_DELAY_VALUE_FORMAT = "%.0f s";
    private static final String KEY_UPGRADETO_SILENCERPRO_URL = "upgradeto.silencerpro.url";
    private static final int SYNC_ICON_ROTATION_MILLIS = 500;
    private static final String KEY_MAX_SAFE_LIST_SIZE = "max.safe.list.size";
    private static final int DEFAULT_MAX_SAFE_LIST_SIZE = 1000;
    private static final String KEY_MAX_TARGET_LIST_SIZE = "max.target.list.size";
    private static final int DEFAULT_MAX_TARGET_LIST_SIZE = 1000;
    private static final String KEY_DASHBOARD_REFRESH_INTERVAL_MIN = "dashboard.refresh.interval.min";
    private static final int DEFAULT_DASHBOARD_REFRESH_INTERVAL_MIN = 1000;
    private static final String KEY_DASHBOARD_REFRESH_INTERVAL_MAX = "dashboard.refresh.interval.max";
    private static final int DEFAULT_DASHBOARD_REFRESH_INTERVAL_MAX = 10000;
    private static final String KEY_DASHBOARD_REFRESH_INTERVAL_SLIDER_TICKUNIT = "dashboard.refresh.interval.slider.tickunit";
    private static final int DEFAULT_DASHBOARD_REFRESH_INTERVAL_SLIDER_TICKUNIT = 1000;
    private static final String KEY_DASHBOARD_REFRESH_INTERVAL_SLIDER_TICKCOUNT = "dashboard.refresh.interval.slider.tickcount";
    private static final int DEFAULT_DASHBOARD_REFRESH_INTERVAL_SLIDER_TICKCOUNT = 990;
    private static final String KEY_AUTOFREEZE_MONITORING_INTERVAL_MIN = "autofreeze.monitoring.interval.min";
    private static final int DEFAULT_AUTOFREEZE_MONITORING_INTERVAL_MIN = 5;
    private static final String KEY_AUTOFREEZE_MONITORING_INTERVAL_MAX = "autofreeze.monitoring.interval.max";
    private static final int DEFAULT_AUTOFREEZE_MONITORING_INTERVAL_MAX = 60;
    private static final String KEY_AUTOFREEZE_MONITORING_INTERVAL_SLIDER_TICKUNIT = "autofreeze.monitoring.interval.slider.tickunit";
    private static final int DEFAULT_AUTOFREEZE_MONITORING_INTERVAL_SLIDER_TICKUNIT = 10;
    private static final String KEY_AUTOFREEZE_MONITORING_INTERVAL_SLIDER_TICKCOUNT = "autofreeze.monitoring.interval.slider.tickcount";
    private static final int DEFAULT_AUTOFREEZE_MONITORING_INTERVAL_SLIDER_TICKCOUNT = 9;
    private static final String KEY_AUTOFREEZE_STARTUP_DELAY_MIN = "autofreeze.startup.delay.min";
    private static final int DEFAULT_AUTOFREEZE_STARTUP_DELAY_MIN = 10;
    private static final String KEY_AUTOFREEZE_STARTUP_DELAY_MAX = "autofreeze.startup.delay.max";
    private static final int DEFAULT_AUTOFREEZE_STARTUP_DELAY_MAX = 120;
    private static final String KEY_AUTOFREEZE_STARTUP_DELAY_SLIDER_TICKUNIT = "autofreeze.startup.delay.slider.tickunit";
    private static final int DEFAULT_AUTOFREEZE_STARTUP_DELAY_SLIDER_TICKUNIT = 10;
    private static final String KEY_AUTOFREEZE_STARTUP_DELAY_SLIDER_TICKCOUNT = "autofreeze.startup.delay.slider.tickcount";
    private static final int DEFAULT_AUTOFREEZE_STARTUP_DELAY_SLIDER_TICKCOUNT = 9;
    private static final String KEY_AUTO_RAM_DROP_DELAY_MIN = "auto.ram.drop.delay.min";
    private static final int DEFAULT_AUTO_RAM_DROP_DELAY_MIN = 10;
    private static final String KEY_AUTO_RAM_DROP_DELAY_MAX = "auto.ram.drop.delay.max";
    private static final int DEFAULT_AUTO_RAM_DROP_DELAY_MAX = 300;
    private static final String KEY_AUTO_RAM_DROP_DELAY_SLIDER_TICKUNIT = "auto.ram.drop.delay.slider.tickunit";
    private static final int DEFAULT_AUTO_RAM_DROP_DELAY_SLIDER_TICKUNIT = 10;
    private static final String KEY_AUTO_RAM_DROP_DELAY_SLIDER_TICKCOUNT = "auto.ram.drop.delay.slider.tickcount";
    private static final int DEFAULT_AUTO_RAM_DROP_DELAY_SLIDER_TICKCOUNT = 9;

    // Layout
    @FXML
    private StackPane mainStackPane;
    @FXML
    private StackPane upsellOverlay;
    @FXML
    private TabPane settingsTabPane;
    @FXML
    private ScrollPane generalSettingsScrollPane;
    @FXML
    private Label statusMessageLabel;

    // General Tab - Free Tier
    @FXML
    private ComboBox<EnumKeyValuePair<Language>> languageComboBox;
    @FXML
    private CheckBox autoStartToggle;
    @FXML
    private Slider dashboardRefreshSlider;
    @FXML
    private Label dashboardRefreshValueLabel;
    @FXML
    private CheckBox keepConfigOnUninstallToggle;

    // General Tab - Pro Tier
    @FXML
    private FontIcon themeLockIcon;
    @FXML
    private ComboBox<EnumKeyValuePair<Theme>> themeComboBox;
    @FXML
    private FontIcon autoFreezeLockIcon;
    @FXML
    private CheckBox autoFreezeToggle;
    @FXML
    private FontIcon contextProfilesMasterLockIcon;
    @FXML
    private CheckBox contextProfilesMasterToggle;
    @FXML
    private FontIcon autoFreezeMonitoringIntervalLockIcon;
    @FXML
    private Slider autoFreezeMonitoringIntervalSlider;
    @FXML
    private Label autoFreezeMonitoringIntervalValueLabel;
    @FXML
    private FontIcon autoFreezeStartupDelayLockIcon;
    @FXML
    private Slider autoFreezeStartupDelaySlider;
    @FXML
    private Label autoFreezeStartupDelayValueLabel;
    @FXML
    private FontIcon autoRamDropLockIcon;
    @FXML
    private FontIcon autoRamDropDelayLockIcon;
    @FXML
    private Slider autoRamDropDelaySlider;
    @FXML
    private Label autoRamDropDelayValueLabel;
    @FXML
    private CheckBox autoRamDropToggle;
    @FXML
    private FontIcon panicResumeInclTelemetryLockIcon;
    @FXML
    private CheckBox panicResumeInclTelemetryToggle;
    @FXML
    private FontIcon panicResumeInclTargetLockIcon;
    @FXML
    private CheckBox panicResumeInclTargetToggle;

    @FXML
    private FontIcon exitBehaviorResumeFrozenLockIcon;
    @FXML
    private RadioButton exitBehaviorResumeFrozen;
    @FXML
    private FontIcon exitBehaviorResumeFrozenLeaveTelemetryLockIcon;
    @FXML
    private RadioButton exitBehaviorResumeFrozenLeaveTelemetry;
    @FXML
    private FontIcon exitBehaviorResumeFrozenTermTelemetryLockIcon;
    @FXML
    private RadioButton exitBehaviorResumeFrozenTermTelemetry;
    @FXML
    private FontIcon exitBehaviorTermFrozenLockIcon;
    @FXML
    private RadioButton exitBehaviorTermFrozen;
    @FXML
    private FontIcon exitBehaviorLeaveLockIcon;
    @FXML
    private RadioButton exitBehaviorLeave;

    // Process Lists Tab
    @FXML
    private ListView<KeyValuePair<String, String>> safeListView;
    @FXML
    private ListView<KeyValuePair<String, String>> targetListView;
    @FXML
    private Button addTelemetryProcessBtn;
    @FXML
    private FontIcon addTelemetryProcessLockIcon;

    // Proxy Tab
    @FXML
    private CheckBox enableProxyToggle;
    @FXML
    private VBox proxyDetailsBox;
    @FXML
    private TextField proxyHostField;
    @FXML
    private TextField proxyPortField;
    @FXML
    private TextField proxyUserField;
    @FXML
    private PasswordField proxyPasswordField;

    @FXML
    private Button openLogsBtn;
    @FXML
    private Button saveBtn;
    @FXML
    private FontIcon syncIcon;

    private RotateTransition syncRotation;

    private Node[] proFeatures;

    private EventHandler<MouseEvent> proLockHandler = event -> {
        if (!systemState.isProUser()) {
            if (event.getEventType() == MouseEvent.MOUSE_PRESSED ||
                    event.getEventType() == MouseEvent.MOUSE_DRAGGED ||
                    event.getEventType() == MouseEvent.MOUSE_RELEASED ||
                    event.getEventType() == MouseEvent.MOUSE_CLICKED) {
                event.consume();
                if (event.getEventType() == MouseEvent.MOUSE_PRESSED) {
                    showUpsellOverlay();
                }
            }
        }
    };

    private Node[] proFeaturesLockIcons;

    private ConfigManager configManager;
    private RuleEngine ruleEngine;
    private SpNative spNative;

    @FXML
    @Override
    public void initialize() {
        LOGGER.info("Initializing SettingsController...");
        super.initialize();

        configManager = ConfigManager.getInstance();
        ruleEngine = RuleEngine.getInstance();
        spNative = SpNative.getInstance();

        setupUIComponents();
        setupListViews();
        setupFreemiumLocks();
        loadConfigurationToUI();

        LOGGER.info("SettingsController initialized.");
    }

    @SuppressWarnings("null")
    private void setupUIComponents() {
        themeComboBox.setItems(createComboBoxItems(Theme.class, "settings.general.theme.option"));
        languageComboBox.setItems(createComboBoxItems(Language.class, "settings.general.language.option"));

        dashboardRefreshSlider.setMin(MiscHelper.getSafeIntProperty(KEY_DASHBOARD_REFRESH_INTERVAL_MIN,
                DEFAULT_DASHBOARD_REFRESH_INTERVAL_MIN));
        dashboardRefreshSlider.setMax(MiscHelper.getSafeIntProperty(KEY_DASHBOARD_REFRESH_INTERVAL_MAX,
                DEFAULT_DASHBOARD_REFRESH_INTERVAL_MAX));
        dashboardRefreshSlider.setMajorTickUnit(MiscHelper.getSafeIntProperty(
                KEY_DASHBOARD_REFRESH_INTERVAL_SLIDER_TICKUNIT, DEFAULT_DASHBOARD_REFRESH_INTERVAL_SLIDER_TICKUNIT));
        dashboardRefreshSlider.setMinorTickCount(MiscHelper.getSafeIntProperty(
                KEY_DASHBOARD_REFRESH_INTERVAL_SLIDER_TICKCOUNT, DEFAULT_DASHBOARD_REFRESH_INTERVAL_SLIDER_TICKCOUNT));
        dashboardRefreshSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            dashboardRefreshValueLabel.setText(String.format(DASHBOARD_REFRESH_VALUE_FORMAT, newVal.doubleValue()));
        });

        autoFreezeMonitoringIntervalSlider
                .setMin(MiscHelper.getSafeIntProperty(KEY_AUTOFREEZE_MONITORING_INTERVAL_MIN,
                        DEFAULT_AUTOFREEZE_MONITORING_INTERVAL_MIN));
        autoFreezeMonitoringIntervalSlider
                .setMax(MiscHelper.getSafeIntProperty(KEY_AUTOFREEZE_MONITORING_INTERVAL_MAX,
                        DEFAULT_AUTOFREEZE_MONITORING_INTERVAL_MAX));
        autoFreezeMonitoringIntervalSlider.setMajorTickUnit(MiscHelper.getSafeIntProperty(
                KEY_AUTOFREEZE_MONITORING_INTERVAL_SLIDER_TICKUNIT,
                DEFAULT_AUTOFREEZE_MONITORING_INTERVAL_SLIDER_TICKUNIT));
        autoFreezeMonitoringIntervalSlider.setMinorTickCount(MiscHelper.getSafeIntProperty(
                KEY_AUTOFREEZE_MONITORING_INTERVAL_SLIDER_TICKCOUNT,
                DEFAULT_AUTOFREEZE_MONITORING_INTERVAL_SLIDER_TICKCOUNT));
        autoFreezeMonitoringIntervalSlider.setSnapToTicks(true);
        autoFreezeMonitoringIntervalSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            autoFreezeMonitoringIntervalValueLabel
                    .setText(String.format(AUTOFREEZE_MONITORING_INTERVAL_VALUE_FORMAT, newVal.doubleValue()));
        });

        autoFreezeStartupDelaySlider
                .setMin(MiscHelper.getSafeIntProperty(KEY_AUTOFREEZE_STARTUP_DELAY_MIN,
                        DEFAULT_AUTOFREEZE_STARTUP_DELAY_MIN));
        autoFreezeStartupDelaySlider
                .setMax(MiscHelper.getSafeIntProperty(KEY_AUTOFREEZE_STARTUP_DELAY_MAX,
                        DEFAULT_AUTOFREEZE_STARTUP_DELAY_MAX));
        autoFreezeStartupDelaySlider.setMajorTickUnit(MiscHelper.getSafeIntProperty(
                KEY_AUTOFREEZE_STARTUP_DELAY_SLIDER_TICKUNIT, DEFAULT_AUTOFREEZE_STARTUP_DELAY_SLIDER_TICKUNIT));
        autoFreezeStartupDelaySlider.setMinorTickCount(MiscHelper.getSafeIntProperty(
                KEY_AUTOFREEZE_STARTUP_DELAY_SLIDER_TICKCOUNT, DEFAULT_AUTOFREEZE_STARTUP_DELAY_SLIDER_TICKCOUNT));
        autoFreezeStartupDelaySlider.setSnapToTicks(true);
        autoFreezeStartupDelaySlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            autoFreezeStartupDelayValueLabel
                    .setText(String.format(AUTOFREEZE_STARTUP_DELAY_VALUE_FORMAT, newVal.doubleValue()));
        });

        autoRamDropDelaySlider
                .setMin(MiscHelper.getSafeIntProperty(KEY_AUTO_RAM_DROP_DELAY_MIN, DEFAULT_AUTO_RAM_DROP_DELAY_MIN));
        autoRamDropDelaySlider
                .setMax(MiscHelper.getSafeIntProperty(KEY_AUTO_RAM_DROP_DELAY_MAX, DEFAULT_AUTO_RAM_DROP_DELAY_MAX));
        autoRamDropDelaySlider.setMajorTickUnit(MiscHelper.getSafeIntProperty(
                KEY_AUTO_RAM_DROP_DELAY_SLIDER_TICKUNIT, DEFAULT_AUTO_RAM_DROP_DELAY_SLIDER_TICKUNIT));
        autoRamDropDelaySlider.setMinorTickCount(MiscHelper.getSafeIntProperty(
                KEY_AUTO_RAM_DROP_DELAY_SLIDER_TICKCOUNT, DEFAULT_AUTO_RAM_DROP_DELAY_SLIDER_TICKCOUNT));
        autoRamDropDelaySlider.setSnapToTicks(true);
        autoRamDropDelaySlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            autoRamDropDelayValueLabel.setText(String.format(AUTO_RAM_DROP_DELAY_VALUE_FORMAT, newVal.doubleValue()));
        });

        proxyDetailsBox.setDisable(true); // Default to disabled
        enableProxyToggle.selectedProperty().addListener((obs, oldVal, newVal) -> {
            proxyDetailsBox.setDisable(!newVal);
        });

        // Force the port field to only accept numeric input
        proxyPortField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.matches("\\d*")) {
                proxyPortField.setText(newValue.replaceAll("[^\\d]", ""));
            }
        });

        // Setup the rotation animation for the sync icon
        syncRotation = new RotateTransition(Duration.millis(SYNC_ICON_ROTATION_MILLIS), syncIcon);
        syncRotation.setByAngle(360 / (1000 / SYNC_ICON_ROTATION_MILLIS));
        syncRotation.setCycleCount(Animation.INDEFINITE);
        syncRotation.setInterpolator(Interpolator.LINEAR);
    }

    /**
     * Wires up the ListViews to display an item name and a dynamic "Delete" button.
     */
    private void setupListViews() {
        safeListView.setCellFactory(param -> new ProcessListCell(safeListView, statusMessageLabel, resources, true));
        targetListView
                .setCellFactory(param -> new ProcessListCell(targetListView, statusMessageLabel, resources, false));
    }

    public void loadConfigurationToUI() {
        Theme theme = configManager.getTheme();
        themeComboBox.getSelectionModel().select(new EnumKeyValuePair<>(theme));

        Language language = configManager.getLanguage();
        languageComboBox.getSelectionModel().select(new EnumKeyValuePair<>(language));
        try {
            autoStartToggle.setSelected(WindowsScheduledTaskHelper.isAutoStartTaskEnabled(spNative));
        } catch (Throwable e) {
            LOGGER.error("isAutoStartTaskEnabled() threw an exception. Fallback false.", e);
            autoStartToggle.setSelected(false);
        }
        if (!systemState.isAdmin())
            autoStartToggle.setDisable(true);

        dashboardRefreshSlider.setValue(configManager.getDashboardRefreshInterval());
        dashboardRefreshValueLabel
                .setText(String.format(DASHBOARD_REFRESH_VALUE_FORMAT, dashboardRefreshSlider.getValue()));

        autoFreezeToggle.setSelected(configManager.isAutoFreezeOnTarget());
        if (!systemState.isAdmin())
            autoFreezeToggle.setDisable(true);
        contextProfilesMasterToggle.setSelected(configManager.isContextProfilesEnabled());
        if (!systemState.isAdmin())
            contextProfilesMasterToggle.setDisable(true);
        autoFreezeMonitoringIntervalSlider.setValue(configManager.getAutoFreezeMonitoringInterval());
        autoFreezeMonitoringIntervalValueLabel
                .setText(String.format(AUTOFREEZE_MONITORING_INTERVAL_VALUE_FORMAT,
                        autoFreezeMonitoringIntervalSlider.getValue()));
        if (!systemState.isAdmin()) {
            autoFreezeMonitoringIntervalSlider.setDisable(true);
        }
        autoFreezeStartupDelaySlider.setValue(configManager.getAutoFreezeStartupDelay());
        autoFreezeStartupDelayValueLabel
                .setText(String.format(AUTOFREEZE_STARTUP_DELAY_VALUE_FORMAT, autoFreezeStartupDelaySlider.getValue()));
        if (!systemState.isAdmin()) {
            autoFreezeStartupDelaySlider.setDisable(true);
        }

        autoRamDropToggle.setSelected(configManager.isAutoRamDrop());
        if (!systemState.isAdmin())
            autoRamDropToggle.setDisable(true);
        autoRamDropDelaySlider.setValue(configManager.getAutoRamDropDelaySeconds());
        autoRamDropDelayValueLabel
                .setText(String.format(AUTO_RAM_DROP_DELAY_VALUE_FORMAT, autoRamDropDelaySlider.getValue()));
        if (!systemState.isAdmin()) {
            autoRamDropDelaySlider.setDisable(true);
        }

        panicResumeInclTelemetryToggle.setSelected(configManager.isPanicResumeInclTelemetry());
        panicResumeInclTargetToggle.setSelected(configManager.isPanicResumeInclTarget());
        ExitBehavior exitBehavior = configManager.getExitBehavior();
        exitBehaviorResumeFrozen.setSelected(false);
        exitBehaviorResumeFrozenTermTelemetry.setSelected(false);
        exitBehaviorTermFrozen.setSelected(false);
        exitBehaviorLeave.setSelected(false);
        switch (exitBehavior) {
            case RESUME_FROZEN -> {
                exitBehaviorResumeFrozen.setSelected(true);
            }
            case RESUME_FROZEN_LEAVE_TELEMETRY -> {
                exitBehaviorResumeFrozenLeaveTelemetry.setSelected(true);
            }
            case RESUME_FROZEN_TERM_TELEMETRY -> {
                exitBehaviorResumeFrozenTermTelemetry.setSelected(true);
            }
            case TERM_FROZEN -> {
                exitBehaviorTermFrozen.setSelected(true);
            }
            case LEAVE -> {
                exitBehaviorLeave.setSelected(true);
            }
            case null -> {
                exitBehaviorLeave.setSelected(true);
            }
        }
        keepConfigOnUninstallToggle.setSelected(configManager.isKeepConfigOnUninstall());

        safeListView.setItems(FXCollections.observableArrayList(configManager.getCustomSafeList()));
        targetListView.setItems(FXCollections.observableArrayList(configManager.getTargetList()));

        enableProxyToggle.setSelected(configManager.isEnableProxy());
        proxyHostField.setText(configManager.getProxyHost());
        if (configManager.getProxyPort() > 0)
            proxyPortField.setText(String.valueOf(configManager.getProxyPort()));
        else
            proxyPortField.setText("");
        proxyUserField.setText(configManager.getProxyUsername());
        proxyPasswordField.setText(configManager.getProxyPassword());

        if (systemState.isProUser()) {
            unlockProFeatures();
        } else {
            lockProFeatures();
        }
        LOGGER.info("Configuration is loaded to Settings.");
        showStatusMessage(resources.getString("settings.bottombar.statuslabel.settingsloaded.text"), null);
    }

    private void setupFreemiumLocks() {
        proFeatures = new Node[] {
                themeComboBox,
                autoFreezeToggle,
                contextProfilesMasterToggle,
                autoFreezeMonitoringIntervalSlider,
                autoFreezeStartupDelaySlider,
                autoRamDropToggle,
                autoRamDropDelaySlider,
                panicResumeInclTelemetryToggle,
                panicResumeInclTargetToggle,
                exitBehaviorResumeFrozen,
                exitBehaviorResumeFrozenLeaveTelemetry,
                exitBehaviorResumeFrozenTermTelemetry,
                exitBehaviorTermFrozen,
                exitBehaviorLeave,
                addTelemetryProcessBtn
        };
        proFeaturesLockIcons = new Node[] {
                themeLockIcon,
                autoFreezeLockIcon,
                contextProfilesMasterLockIcon,
                autoFreezeMonitoringIntervalLockIcon,
                autoFreezeStartupDelayLockIcon,
                autoRamDropLockIcon,
                autoRamDropDelayLockIcon,
                panicResumeInclTelemetryLockIcon,
                panicResumeInclTargetLockIcon,
                exitBehaviorResumeFrozenLockIcon,
                exitBehaviorResumeFrozenLeaveTelemetryLockIcon,
                exitBehaviorResumeFrozenTermTelemetryLockIcon,
                exitBehaviorTermFrozenLockIcon,
                exitBehaviorLeaveLockIcon,
                addTelemetryProcessLockIcon
        };
        for (Node node : proFeatures) {
            // Attach the specific handler reference
            node.addEventFilter(MouseEvent.ANY, proLockHandler);
        }
    }

    private void showUpsellOverlay() {
        rootPane.setDisable(true);
        upsellOverlay.setVisible(true);
        upsellOverlay.toFront();
    }

    @FXML
    private void hideUpsellOverlay() {
        rootPane.setDisable(false);
        upsellOverlay.setVisible(false);
    }

    @FXML
    public void goToLicenseTab() {
        hideUpsellOverlay();
        settingsTabPane.getSelectionModel().select(4);
    }

    public void goToGeneralTab() {
        hideUpsellOverlay();
        settingsTabPane.getSelectionModel().select(0);
    }

    private File browseForExecutable(String title) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle(title);
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        resources.getString("settings.processlist.filechooser.description.text"), "*.exe"));

        // Default to Program Files for better UX
        File programFiles = new File(System.getenv("ProgramFiles"));
        if (programFiles.exists()) {
            fileChooser.setInitialDirectory(programFiles);
        }

        return fileChooser.showOpenDialog(rootPane.getScene().getWindow());
    }

    @FXML
    private void handleAddSafeProcess() {
        rootPane.requestFocus();
        clearStatusMessage();
        final int maxListSize = MiscHelper.getSafeIntProperty(KEY_MAX_SAFE_LIST_SIZE, DEFAULT_MAX_SAFE_LIST_SIZE);
        if (safeListView.getItems().size() >= maxListSize) {
            showStatusMessage(MessageFormat.format(
                    resources.getString("settings.bottombar.statuslabel.maxlimit.safelist.text"), maxListSize), true);
            return;
        }
        File file = browseForExecutable(resources.getString("settings.safelist.filechooser.title.text"));
        if (file != null) {
            addSafeProcess(file.getName());
        }
    }

    public void requestAddSafeProcess(String processName) {
        clearStatusMessage();
        settingsTabPane.getSelectionModel().select(1);
        final int maxListSize = MiscHelper.getSafeIntProperty(KEY_MAX_SAFE_LIST_SIZE, DEFAULT_MAX_SAFE_LIST_SIZE);
        if (safeListView.getItems().size() >= maxListSize) {
            showStatusMessage(MessageFormat.format(
                    resources.getString("settings.bottombar.statuslabel.maxlimit.safelist.text"), maxListSize), true);
            return;
        }
        addSafeProcess(processName);
    }

    private void showCriticalErrorAlert(String processName, boolean isSafeList) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        String keyTitle = isSafeList ? "settings.safelist.msgmodal.criticalerror.title"
                : "settings.targetlist.msgmodal.criticalerror.title";
        String keyHeader = isSafeList ? "settings.safelist.msgmodal.criticalerror.header"
                : "settings.targetlist.msgmodal.criticalerror.header";
        String keyContent = isSafeList ? "settings.safelist.msgmodal.criticalerror.content"
                : "settings.targetlist.msgmodal.criticalerror.content";
        alert.setTitle(resources.getString(keyTitle));
        alert.setHeaderText(resources.getString(keyHeader));
        alert.setContentText(MessageFormat.format(
                resources.getString(keyContent), processName));
        alert.showAndWait();
    }

    private Optional<ButtonType> showExistConfirmAlert(String processName, boolean isSafeList) {
        Alert alert = new Alert(AlertType.WARNING);
        String keyTitle = isSafeList ? "settings.safelist.msgmodal.existintarget.title"
                : "settings.targetlist.msgmodal.existinsafe.title";
        String keyHeader = isSafeList ? "settings.safelist.msgmodal.existintarget.header"
                : "settings.targetlist.msgmodal.existinsafe.header";
        String keyContent = isSafeList ? "settings.safelist.msgmodal.existintarget.content"
                : "settings.targetlist.msgmodal.existinsafe.content";
        alert.setTitle(resources.getString(keyTitle));
        alert.setHeaderText(resources.getString(keyHeader));
        alert.setContentText(MessageFormat.format(
                resources.getString(keyContent), processName));
        alert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
        return alert.showAndWait();
    }

    private void addSafeProcess(String processName) {

        if (ruleEngine.isCriticalProcess(processName)) {
            LOGGER.error("Could not add {} to Safe List (Runtime) because it is a critical process.", processName);
            showCriticalErrorAlert(processName, true);
            return;
        }

        // Check Target List
        boolean existsInTargetList = targetListView.getItems().stream()
                .anyMatch(p -> p.key().equalsIgnoreCase(processName));
        if (existsInTargetList) {
            Optional<ButtonType> result = showExistConfirmAlert(processName, true);
            if (result.isPresent() && result.get() == ButtonType.NO) {
                return;
            } else {
                targetListView.getItems().removeIf(p -> p.key().equalsIgnoreCase(processName));
                LOGGER.info("Removed {} from Target List (Runtime).", processName);
            }
        }

        boolean exists = safeListView.getItems().stream()
                .anyMatch(p -> p.key().equalsIgnoreCase(processName));
        if (!exists) {
            safeListView.getItems().add(new KeyValuePair<String, String>(processName.toLowerCase(), processName));
            LOGGER.info("Added {} to Safe List (Runtime).", processName);
            showStatusMessage(MessageFormat.format(
                    resources.getString("settings.bottombar.statuslabel.addedsafelist.text"), processName), false);
        } else {
            showStatusMessage(MessageFormat.format(
                    resources.getString("settings.bottombar.statuslabel.safelist.alreadyexist.text"), processName),
                    null);
        }
    }

    @FXML
    private void handleAddTargetProcess() {
        rootPane.requestFocus();
        clearStatusMessage();
        final int maxListSize = MiscHelper.getSafeIntProperty(KEY_MAX_TARGET_LIST_SIZE, DEFAULT_MAX_TARGET_LIST_SIZE);
        if (targetListView.getItems().size() >= maxListSize) {
            showStatusMessage(MessageFormat.format(
                    resources.getString("settings.bottombar.statuslabel.maxlimit.targetlist.text"), maxListSize), true);
            return;
        }
        File file = browseForExecutable(resources.getString("settings.targetlist.filechooser.title.text"));
        if (file != null) {
            addTargetProcess(file.getName());
        }
    }

    public void requestAddTargetProcess(String processName) {
        settingsTabPane.getSelectionModel().select(2);
        clearStatusMessage();
        final int maxListSize = MiscHelper.getSafeIntProperty(KEY_MAX_TARGET_LIST_SIZE, DEFAULT_MAX_TARGET_LIST_SIZE);
        if (targetListView.getItems().size() >= maxListSize) {
            showStatusMessage(MessageFormat.format(
                    resources.getString("settings.bottombar.statuslabel.maxlimit.targetlist.text"), maxListSize), true);
            return;
        }
        addTargetProcess(processName);
    }

    private void addTargetProcess(String processName) {
        // Check Critical Process 
        if (ruleEngine.isCriticalProcess(processName)) {
            LOGGER.error("Could not add {} to Target List (Runtime) because it is a critical process.", processName);
            showCriticalErrorAlert(processName, false);
            return;
        }

        // Check Safe List
        boolean existsInSafeList = safeListView.getItems().stream()
                .anyMatch(p -> p.key().equalsIgnoreCase(processName));

        if (existsInSafeList) {
            Optional<ButtonType> result = showExistConfirmAlert(processName, false);
            if (result.isPresent() && result.get() == ButtonType.NO) {
                return;
            } else {
                safeListView.getItems().removeIf(p -> p.key().equalsIgnoreCase(processName));
                LOGGER.info("Removed {} from Safe List (Runtime).", processName);
            }
        }
        boolean exists = targetListView.getItems().stream()
                .anyMatch(p -> p.key().equalsIgnoreCase(processName));
        if (!exists) {
            targetListView.getItems().add(new KeyValuePair<String, String>(processName.toLowerCase(), processName));
            LOGGER.info("Added {} to Target List (Runtime).", processName);
            showStatusMessage(MessageFormat.format(
                    resources.getString("settings.bottombar.statuslabel.addedtargetlist.text"), processName), false);
        } else {
            showStatusMessage(MessageFormat.format(
                    resources.getString("settings.bottombar.statuslabel.targetlist.alreadyexist.text"), processName),
                    null);
        }
    }

    @FXML
    private void handleOpenLogs() {
        rootPane.requestFocus();
        clearStatusMessage();
        openLogsBtn.setDisable(true);
        CompletableFuture.runAsync(() -> {
            File logDir = new File(MiscHelper.getConfigDir() + "/logs");
            Platform.runLater(() -> {
                if (logDir.exists()) {
                    try {
                        Desktop.getDesktop().open(logDir);
                    } catch (Exception e) {
                        LOGGER.error("Failed to open logs directory", e);
                        showStatusMessage(resources.getString("settings.bottombar.statuslabel.couldnotopenlogs.text"),
                                true);
                    }
                } else {
                    showStatusMessage(resources.getString("settings.bottombar.statuslabel.logsnotfound.text"), true);
                }
                openLogsBtn.setDisable(false);
            });
        }).exceptionally(exception -> {
            Platform.runLater(() -> {
                LOGGER.error("Background open logs task threw an exception", exception);
                showStatusMessage(resources.getString("settings.bottombar.statuslabel.couldnotopenlogs.text"), true);
                openLogsBtn.setDisable(false);
            });
            return null;
        });
    }

    @FXML
    private void handleSave() {
        rootPane.requestFocus();
        clearStatusMessage();
        LOGGER.info("Saving configurations...");
        startSyncAnimation();

        // Copy runtime states in JavaFX thread
        Language prevLanguage = configManager.getLanguage();
        int prevDashboardRefreshInterval = configManager.getDashboardRefreshInterval();
        boolean prevEnableProxy = configManager.isEnableProxy();
        String prevProxyHost = configManager.getProxyHost();
        int prevProxyPort = configManager.getProxyPort();
        String prevProxyUsername = configManager.getProxyUsername();
        String prevProxyPassword = configManager.getProxyPassword();

        Config config = new Config();
        config.setTheme(themeComboBox.getSelectionModel().getSelectedItem().getKey());
        config.setLanguage(languageComboBox.getSelectionModel().getSelectedItem().getKey());
        config.setAutoStart(autoStartToggle.isSelected());
        config.setDashboardRefreshInterval((int) dashboardRefreshSlider.getValue());
        config.setKeepConfigOnUninstall(keepConfigOnUninstallToggle.isSelected());
        config.setCustomSafeList(new ArrayList<>(safeListView.getItems()));
        config.setTargetList(new ArrayList<>(targetListView.getItems()));
        config.setEnableProxy(enableProxyToggle.isSelected());
        config.setProxyHost(proxyHostField.getText() == null ? "" : proxyHostField.getText().trim());
        config.setProxyPort(MiscHelper.parseIntSafely(proxyPortField.getText(), 0));
        config.setProxyUsername(proxyUserField.getText() == null ? "" : proxyUserField.getText().trim());
        config.setProxyPassword(proxyPasswordField.getText() == null ? "" : proxyPasswordField.getText().trim());

        // Save and post-process in background thread
        CompletableFuture.runAsync(() -> {
            boolean success = configManager.saveConfig(config);
            if (success) {
                if (prevDashboardRefreshInterval != configManager.getDashboardRefreshInterval()) {
                    Platform.runLater(() -> DashboardRefreshService.getInstance().updateRefreshInterval());
                }
                long startTime = System.nanoTime();
                if (systemState.isAdmin()) {
                    try {
                        boolean currentAutoStart = WindowsScheduledTaskHelper.isAutoStartTaskEnabled(spNative);
                        if (currentAutoStart != config.getAutoStart()) {
                            LOGGER.info("Auto Start changed from {} to {}", currentAutoStart, config.getAutoStart());
                            WindowsScheduledTaskHelper.toggleAutoStartTask(config.getAutoStart(), spNative);
                        }
                        boolean autoStartState = WindowsScheduledTaskHelper.isAutoStartTaskEnabled(spNative);
                        Platform.runLater(() -> autoStartToggle.setSelected(autoStartState));
                    } catch (Throwable e) {
                        LOGGER.error("WindowsScheduledTaskHelper threw an exception. Fallback false.", e);
                        Platform.runLater(() -> autoStartToggle.setSelected(false));
                    }
                }
                long endTime = System.nanoTime();
                LOGGER.debug("Execution time of scheduled task: {} ms", (endTime - startTime) / 1_000_000);

                if (prevEnableProxy != configManager.isEnableProxy()
                        || !MiscHelper.equals(prevProxyHost, configManager.getProxyHost())
                        || prevProxyPort != configManager.getProxyPort()
                        || !MiscHelper.equals(prevProxyUsername, configManager.getProxyUsername())
                        || !MiscHelper.equals(prevProxyPassword, configManager.getProxyPassword())) {
                    CustomHttpClient.getInstance().buildHttpClient();
                }
                Platform.runLater(() -> {
                    syncProcessListWithConfig();
                    stopSyncAnimation();
                    if (prevLanguage != configManager.getLanguage()) {
                        LOGGER.info("Language changed from {} to {}", prevLanguage, configManager.getLanguage());
                        LOGGER.info("handleSave is done.");
                        WindowManager.getInstance().rebuildUIsWithMessageOnSettings(
                                "settings.bottombar.statuslabel.savesuccess.text", false);
                    } else {
                        showStatusMessage(resources.getString("settings.bottombar.statuslabel.savesuccess.text"),
                                false);
                        LOGGER.info("handleSave is done.");
                    }
                });
            } else {
                Platform.runLater(() -> {
                    stopSyncAnimation();
                    showStatusMessage(resources.getString("settings.bottombar.statuslabel.saveerror.text"), true);
                    LOGGER.error("Failed to save configurations.");
                });
            }
        }).exceptionally(exception -> {
            LOGGER.error("Background save task threw an exception", exception);
            Platform.runLater(() -> {
                stopSyncAnimation();
                WindowManager.getInstance().showStatusMessageOnSettings(
                        resources.getString("settings.bottombar.statuslabel.saveerror.text"), true);
                LOGGER.error("Failed to save configurations.");
            });
            return null;
        });
    }

    @SuppressWarnings("null")
    private void syncProcessListWithConfig() {
        // Safe List
        Map<String, String> incomingSafeMap = configManager.getCustomSafeListMap();
        ObservableList<KeyValuePair<String, String>> safeList = safeListView.getItems();
        safeList.removeIf(kv -> !incomingSafeMap.containsKey(kv.key()));
        Map<String, String> existingSafeMap = safeList.stream()
                .collect(Collectors.toMap(KeyValuePair::key, KeyValuePair::value));
        for (Map.Entry<String, String> entry : incomingSafeMap.entrySet()) {
            if (!existingSafeMap.containsKey(entry.getKey())) {
                safeList.add(new KeyValuePair<>(entry.getKey(), entry.getValue()));
            }
        }
        // Target List
        Map<String, String> incomingTargetMap = configManager.getTargetListMap();
        ObservableList<KeyValuePair<String, String>> targetList = targetListView.getItems();
        targetList.removeIf(kv -> !incomingTargetMap.containsKey(kv.key()));
        Map<String, String> existingTargetMap = targetList.stream()
                .collect(Collectors.toMap(KeyValuePair::key, KeyValuePair::value));
        for (Map.Entry<String, String> entry : incomingTargetMap.entrySet()) {
            if (!existingTargetMap.containsKey(entry.getKey())) {
                targetList.add(new KeyValuePair<>(entry.getKey(), entry.getValue()));
            }
        }
    }

    private void startSyncAnimation() {
        saveBtn.setDisable(true);
        syncIcon.setVisible(true);
        syncIcon.setManaged(true);
        syncRotation.play();
    }

    private void stopSyncAnimation() {
        syncRotation.stop();
        syncIcon.setVisible(false);
        syncIcon.setManaged(false);
        saveBtn.setDisable(false);
    }

    private void lockProFeatures() {
        LOGGER.info("Locking Pro Features...");
        for (Node node : proFeatures) {
            node.setOpacity(0.7);
        }
        for (Node node : proFeaturesLockIcons) {
            node.setVisible(true);
        }
        Theme theme = configManager.getTheme();
        themeComboBox.getSelectionModel().select(new EnumKeyValuePair<>(theme));

        autoFreezeToggle.setSelected(configManager.isAutoFreezeOnTarget());
        contextProfilesMasterToggle.setSelected(configManager.isContextProfilesEnabled());
        autoFreezeMonitoringIntervalSlider.setValue(configManager.getAutoFreezeMonitoringInterval());
        autoFreezeMonitoringIntervalValueLabel
                .setText(String.format(AUTOFREEZE_MONITORING_INTERVAL_VALUE_FORMAT,
                        autoFreezeMonitoringIntervalSlider.getValue()));
        autoFreezeStartupDelaySlider.setValue(configManager.getAutoFreezeStartupDelay());
        autoFreezeStartupDelayValueLabel
                .setText(String.format(AUTOFREEZE_STARTUP_DELAY_VALUE_FORMAT, autoFreezeStartupDelaySlider.getValue()));
        autoRamDropToggle.setSelected(configManager.isAutoRamDrop());
        autoRamDropDelaySlider.setValue(configManager.getAutoRamDropDelaySeconds());
        autoRamDropDelayValueLabel
                .setText(String.format(AUTO_RAM_DROP_DELAY_VALUE_FORMAT, autoRamDropDelaySlider.getValue()));
        panicResumeInclTelemetryToggle.setSelected(configManager.isPanicResumeInclTelemetry());
        panicResumeInclTargetToggle.setSelected(configManager.isPanicResumeInclTarget());
        ExitBehavior exitBehavior = configManager.getExitBehavior();
        exitBehaviorResumeFrozen.setSelected(false);
        exitBehaviorResumeFrozenTermTelemetry.setSelected(false);
        exitBehaviorTermFrozen.setSelected(false);
        exitBehaviorLeave.setSelected(false);
        switch (exitBehavior) {
            case RESUME_FROZEN -> {
                exitBehaviorResumeFrozen.setSelected(true);
            }
            case RESUME_FROZEN_LEAVE_TELEMETRY -> {
                exitBehaviorResumeFrozenLeaveTelemetry.setSelected(true);
            }
            case RESUME_FROZEN_TERM_TELEMETRY -> {
                exitBehaviorResumeFrozenTermTelemetry.setSelected(true);
            }
            case TERM_FROZEN -> {
                exitBehaviorTermFrozen.setSelected(true);
            }
            case LEAVE -> {
                exitBehaviorLeave.setSelected(true);
            }
            case null -> {
                exitBehaviorLeave.setSelected(true);
            }
        }

    }

    private void unlockProFeatures() {
        LOGGER.info("Unlocking Pro Features...");
        for (Node node : proFeatures) {
            node.setOpacity(1.0);
        }
        for (Node node : proFeaturesLockIcons) {
            node.setVisible(false);
        }
        Theme currentTheme = configManager.getTheme();
        themeComboBox.getSelectionModel().select(new EnumKeyValuePair<>(currentTheme));
    }

    @FXML
    private void handleUpgradeClick() {
        rootPane.requestFocus();
        LOGGER.info("User clicked Upgrade to Pro. Opening browser...");
        try {
            ResourceBundle properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
            Desktop.getDesktop().browse(new URI(properties.getString(KEY_UPGRADETO_SILENCERPRO_URL)));
            clearStatusMessage();
        } catch (Exception e) {
            LOGGER.error("Failed to open Silencer Pro website in browser.", e);
            showStatusMessage(resources.getString("settings.bottombar.statuslabel.couldnotopensilencerprowebsite.text"),
                    true);
        }
    }

    public void resetScrollbars() {
        Platform.runLater(() -> {
            generalSettingsScrollPane.setVvalue(0);
            safeListView.scrollTo(0);
            targetListView.scrollTo(0);
        });
    }

    /**
     * Inner class to render the ListView items with a layout: [ProcessName]  [Spacer]  [Delete Button]
     */
    private class ProcessListCell extends ListCell<KeyValuePair<String, String>> {
        private final HBox container = new HBox();
        private final Label nameLabel = new Label();
        private final Button deleteButton = new Button();
        private final Region spacer = new Region();

        public ProcessListCell(ListView<KeyValuePair<String, String>> listView, Label statusMessageLabel,
                ResourceBundle resources,
                boolean isSafeList) {
            super();

            // Setup Delete Button
            FontIcon cross = new FontIcon();
            cross.setIconLiteral("fltfal-dismiss-24");
            cross.getStyleClass().add("listview-delete-fonticon");
            deleteButton.setGraphic(cross);
            deleteButton.setStyle(
                    "-fx-background-color: transparent;");

            // Push the button to the far right
            HBox.setHgrow(spacer, Priority.ALWAYS);

            container.setAlignment(Pos.CENTER_LEFT);
            container.getChildren().addAll(nameLabel, spacer, deleteButton);

            deleteButton.setOnAction(e -> {
                KeyValuePair<String, String> item = getItem();
                if (item != null) {
                    listView.getItems().removeIf(p -> p.key().equalsIgnoreCase(item.key()));
                    LOGGER.info("Removed {} from {} List (Runtime).", item.key(), isSafeList ? "Safe" : "Target");
                    String msgKey = isSafeList ? "settings.bottombar.statuslabel.safelist.processremoved.text"
                            : "settings.bottombar.statuslabel.targetlist.processremoved.text";
                    showStatusMessage(MessageFormat.format(resources.getString(msgKey), item.value()), null);
                }
            });
        }

        @Override
        protected void updateItem(KeyValuePair<String, String> item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
            } else {
                nameLabel.setText(item.value());
                setGraphic(container);
            }
        }
    }

    private <E extends Enum<E>> ObservableList<EnumKeyValuePair<E>> createComboBoxItems(Class<E> enumClass,
            String prefix) {
        ObservableList<EnumKeyValuePair<E>> items = FXCollections.observableArrayList();
        for (E value : enumClass.getEnumConstants()) {
            if (value == null)
                continue;
            String resourceKey = prefix + "." + value.name() + ".text";
            items.add(new EnumKeyValuePair<>(value, resources.getString(resourceKey)));
        }
        return items;
    }

    public void showStatusMessageByKey(String messagekey, Boolean isError) {
        showStatusMessage(statusMessageLabel, resources.getString(messagekey), isError);
    }

    public void showStatusMessage(String message, Boolean isError) {
        showStatusMessage(statusMessageLabel, message, isError);
    }

    public void clearStatusMessage() {
        clearStatusMessage(statusMessageLabel);
    }

    public void dispose() {
        LOGGER.info("Disposing SettingsController...");
        super.dispose();
        proFeatures = null;
        proLockHandler = null;
        proFeaturesLockIcons = null;
        configManager = null;
        ruleEngine = null;
        spNative = null;
        safeListView = null;
        targetListView = null;
        if (syncRotation != null) {
            syncRotation.stop();
            syncRotation = null;
        }
    }
}