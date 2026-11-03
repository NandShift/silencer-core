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
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.kordamp.ikonli.javafx.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.core.RuleEngine;
import com.nandshift.silencercore.core.os.SystemController;
import com.nandshift.silencercore.core.os.SystemControllerLocator;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.helper.ProcessHelper;
import com.nandshift.silencercore.models.ErrorCode;
import com.nandshift.silencercore.models.ProcessAsset;
import com.nandshift.silencercore.models.ProcessCompositeKey;
import com.nandshift.silencercore.models.ProcessInfo;
import com.nandshift.silencercore.models.ProcessRule;
import com.nandshift.silencercore.models.ResultSet;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.ui.models.DashboardMetrics;
import com.nandshift.silencercore.ui.models.LatestRelease;
import com.nandshift.silencercore.ui.models.ProcessFreezeToggle;
import com.nandshift.silencercore.ui.models.ProcessStatus;
import com.nandshift.silencercore.ui.models.ProcessViewModel;

import atlantafx.base.controls.CustomTextField;
import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Styles;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.Observable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.geometry.Side;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

public class MainDashboardController extends BaseController {
    private static final Logger LOGGER = LoggerFactory.getLogger(MainDashboardController.class);
    public static final String MAIN_DASHBOARD_FXML_PATH = "/fxml/MainDashboard.fxml";

    private static final int BATCH_ERROR_ALERT_TEXTAREA_PREF_WIDTH = 550;
    private static final int BATCH_ERROR_ALERT_TEXTAREA_PREF_HEIGHT = 250;
    private static final String KEY_SILENCERCORE_SUPPORT_URL = "silencercore.support.url";
    private static final String KEY_SILENCERCORE_ABOUT_URL = "silencercore.about.url";
    private static final String KEY_SILENCERCORE_GITHUB_URL = "silencercore.github.url";
    private static final String KEY_SILENCERCORE_EULA_URL = "silencercore.eula.url";
    private static final int MAX_SEARCH_LENGTH = 260;

    @FXML
    private StackPane mainStackPane;

    @FXML
    private Button titleBarMenuBtn;
    private ContextMenu topbarContextMenu;

    @FXML
    private StackPane upsellOverlay;
    @FXML
    private Label upsellAnnotationLabel;

    @FXML
    private HBox appUpdateBanner;
    @FXML
    private Label appUpdateBannerLabel;

    // app update overlay
    @FXML
    private StackPane appUpdateOverlay;
    @FXML
    private Label newAppVersionLabel;
    @FXML
    private Label appUpdateTitleLabel;
    @FXML
    private ScrollPane releaseNotesScrollPane;
    @FXML
    private VBox releaseNotesVbox;
    @FXML
    private Button copyReleaseNotesBtn;
    private PauseTransition copyClearDelay = new PauseTransition(Duration.seconds(5));
    @FXML
    private Button downloadAppUpdateBtn;

    // About Overlay
    @FXML
    private StackPane aboutOverlay;
    @FXML
    private Label aboutVersionLabel;

    // Action Bar
    @FXML
    private CustomTextField searchField;
    @FXML
    private StackPane telemetryToggleWrapper;
    @FXML
    private ToggleSwitch telemetryToggle;
    @FXML
    private Button btnInstantRamDrop;
    @FXML
    private FontIcon instantRamDropIcon;
    @FXML
    private StackPane silenceTargetsWrapper;
    @FXML
    private Button btnSilenceTargets;

    // Table View & Columns
    @FXML
    private TableView<ProcessViewModel> processTable;
    @FXML
    private TableColumn<ProcessViewModel, Image> colIcon;
    @FXML
    private TableColumn<ProcessViewModel, String> colName;
    @FXML
    private TableColumn<ProcessViewModel, ProcessRule> colRule;
    @FXML
    private TableColumn<ProcessViewModel, Number> colPid;
    @FXML
    private TableColumn<ProcessViewModel, Number> colCpu;
    @FXML
    private TableColumn<ProcessViewModel, Number> colRam;
    @FXML
    private TableColumn<ProcessViewModel, ProcessStatus> colStatus;
    @FXML
    private TableColumn<ProcessViewModel, ProcessFreezeToggle> colFreeze;

    private final List<TableColumn<ProcessViewModel, ?>> originalProcessTableColumnOrder = new ArrayList<>();

    private ContextMenu rowContextMenu;

    // Bottom Bar
    @FXML
    private Label silencedProcessesLabel;
    @FXML
    private Label reclaimedRamLabel;
    @FXML
    private Label statusMessageLabel;
    @FXML
    private StackPane resumeAllWrapper;
    @FXML
    private Button btnResumeAll;

    private boolean isAppUpdateAvailable = false;
    private LatestRelease latestRelease;

    private ObservableList<ProcessViewModel> masterData = FXCollections.observableArrayList(
            process -> new Observable[] {
                    process.nameProperty(),
                    process.ruleProperty(),
                    process.pidProperty(),
                    process.cpuUsageProperty(),
                    process.ramUsageProperty(),
                    process.statusProperty(),
                    process.freezeToggleProperty()
            });

    private SystemController systemController;
    private CheckForUpdateService checkForUpdateService;
    private DashboardRefreshService refreshService;

    private boolean disableRefreshService = false;

    private Tooltip telemetryToggleTooltip;

    private boolean isUpdatingTelemetryToggleProgramatically = false;

    private final BooleanProperty batchOperationRunning = new SimpleBooleanProperty(false);

    public BooleanProperty batchOperationRunningProperty() {
        return batchOperationRunning;
    }

    @FXML
    public void initialize() {
        LOGGER.info("Initializing Main Dashboard Controller...");
        super.initialize();
        systemController = SystemControllerLocator.getController();
        checkForUpdateService = CheckForUpdateService.getInstance();
        refreshService = DashboardRefreshService.getInstance();

        setUpUniversalUnselect();
        setUpTopbarMenu();
        setUpAboutOverlay();
        setUpAppUpdateBanner();
        setUpSearchClearButton();
        setUpTelemetryToggle();
        setUpInstantRamDrop();
        setUpSilenceTargets();
        setUpTable();
        setUpResumeAll();
        setUpDashboardRefreshService();
        applyFreemiumLock();
        refreshDashboard();

        LOGGER.info("Main Dashboard Controller initialized.");
    }

    private void applyFreemiumLock() {
        if (!systemState.isProUser()) {
            instantRamDropIcon.setIconLiteral("fltfal-lock-24");
            instantRamDropIcon.getStyleClass().add("freemium-lock-fonticon");
        }
    }

    protected void handleCloseWindow() {
        LOGGER.debug("Main Dashboard hidden to system tray.");
        ((Stage) rootPane.getScene().getWindow()).hide();
    }

    private void handleTelemetryToggle(Observable observable, Boolean oldValue, Boolean newValue) {
        telemetryToggle.pseudoClassStateChanged(Styles.STATE_SUCCESS, newValue);
        if (Boolean.TRUE.equals(newValue)) {
            telemetryToggle.setText(resources.getString("maindashboard.telemetrytoggle.selected.text"));
        } else {
            telemetryToggle.setText(resources.getString("maindashboard.telemetrytoggle.notselected.text"));
        }

        if (isUpdatingTelemetryToggleProgramatically)
            return;

        // Execute the registry write asynchronously so the UI thread doesn't freeze
        CompletableFuture.runAsync(() -> {
            boolean error = false;
            try {
                LOGGER.info("Telemetry Toggle changed to {}", newValue);
                boolean success = systemController.setTelemetryBlocked(newValue);
                if (success) {
                    Platform.runLater(() -> {
                        refreshDashboard();
                        refreshService.restart();
                        clearStatusMessage();
                    });
                } else {
                    LOGGER.error("Failed to toggle Windows Telemetry");
                    error = true;
                }
            } catch (Throwable t) {
                LOGGER.error("Failed to toggle Windows Telemetry", t);
                error = true;
            }
            if (error) {
                // Revert the toggle back to its original state so the UI stays accurate.
                Platform.runLater(() -> {
                    isUpdatingTelemetryToggleProgramatically = true;
                    telemetryToggle.setSelected(oldValue);
                    isUpdatingTelemetryToggleProgramatically = false;
                    showStatusMessage(resources.getString("maindashboard.telemetrytoggle.error.text"), true);
                });
            }
        }).exceptionally(exception -> {
            LOGGER.error("Async task of telemetry toggle threw an exception.", exception);
            Platform.runLater(() -> {
                isUpdatingTelemetryToggleProgramatically = true;
                telemetryToggle.setSelected(oldValue);
                isUpdatingTelemetryToggleProgramatically = false;
                showStatusMessage(resources.getString("maindashboard.telemetrytoggle.error.text"), true);
            });
            return null;
        });
    }

    @FXML
    private void handleTopbarMenuClicked(MouseEvent event) {
        if (event.getButton() == MouseButton.PRIMARY) {
            if (topbarContextMenu.isShowing()) {
                topbarContextMenu.hide();
            } else {
                topbarContextMenu.show(titleBarMenuBtn, Side.BOTTOM, 0, 0);
            }
        }
    }

    @FXML
    private void handleOpenSettings() {
        WindowManager.getInstance().showSettingsAndGoToGeneral(false);
    }

    @FXML
    private void handleResetSizePosition() {
        WindowManager.getInstance().resetWindowSizeAndPosition();
    }

    @FXML
    private void handleCheckForUpdates() {
        checkForUpdateService.startImmediately();
    }

    @FXML
    private void handleHelp() {
        ResourceBundle properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
        openBrowserLink(properties.getString(KEY_SILENCERCORE_SUPPORT_URL));
    }

    @FXML
    public void handleAbout() {
        rootPane.setDisable(true);
        aboutOverlay.setVisible(true);
        aboutOverlay.toFront();
    }

    @FXML
    private void hideAboutOverlay() {
        rootPane.setDisable(false);
        aboutOverlay.setVisible(false);
    }

    @FXML
    private void handleAboutWebsite() {
        ResourceBundle properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
        openBrowserLink(properties.getString(KEY_SILENCERCORE_ABOUT_URL));
    }

    @FXML
    private void handleAboutGitHub() {
        ResourceBundle properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
        openBrowserLink(properties.getString(KEY_SILENCERCORE_GITHUB_URL));
    }

    @FXML
    private void handleAboutLicense() {
        ResourceBundle properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
        openBrowserLink(properties.getString(KEY_SILENCERCORE_EULA_URL));
    }

    private void openBrowserLink(String url) {
        try {
            Desktop.getDesktop().browse(new URI(url));
        } catch (Exception e) {
            LOGGER.error("Failed to open link in browser: " + url, e);
            showStatusMessage(resources.getString("maindashboard.bottombar.statuslabel.openbrowser.failed.text"), true);
        }
    }

    @FXML
    private void handleInstantRamDrop() {
        rootPane.requestFocus();
        if (!systemState.isProUser()) {
            if (systemController.getNumOfSilencedProcesses() > 0) {
                upsellAnnotationLabel
                        .setText(String.format(resources.getString("maindashboard.upselloverlay.annotation.ram.text"),
                                systemController.getPotentialRamDropSize()));
            } else {
                upsellAnnotationLabel.setText(resources.getString("maindashboard.upselloverlay.annotation.text"));
            }
            rootPane.setDisable(true);
            upsellOverlay.setVisible(true);
            upsellOverlay.toFront();
            return;
        }
    }

    @FXML
    private void handleSilenceTargets() {
        LOGGER.info("Silencing targets...");
        rootPane.requestFocus();
        batchOperationRunning.set(true);
        showStatusMessage(resources.getString("maindashboard.silencetargets.start.msg.text"), null);

        CompletableFuture.supplyAsync(() -> {
            try {
                return systemController.suspendTargetProcesses();
            } catch (Throwable t) {
                LOGGER.error("Native batch suspension failed", t);
                return null;
            }
        }).thenAcceptAsync(resultSet -> {
            if (resultSet != null) {
                processBatchResult(resultSet, true);
            } else {
                showStatusMessage(resources.getString("maindashboard.silencetargets.unexpectedexception.msg.text"),
                        true);
            }
            batchOperationRunning.set(false);
            LOGGER.info("Async process of silencing targets completed.");
        }, Platform::runLater).exceptionally(exception -> {
            LOGGER.error("Background silence targets process threw an exception", exception);
            Platform.runLater(() -> {
                showStatusMessage(resources.getString("maindashboard.silencetargets.unexpectedexception.msg.text"),
                        true);
                batchOperationRunning.set(false);
            });
            return null;
        });
    }

    @FXML
    private void handleResumeAll() {
        LOGGER.info("Resuming all processes...");
        rootPane.requestFocus();
        batchOperationRunning.set(true);
        showStatusMessage(resources.getString("maindashboard.resumeall.start.msg.text"), null);

        CompletableFuture.supplyAsync(() -> {
            try {
                return systemController.panicResumeAll();
            } catch (Throwable t) {
                LOGGER.error("Native batch resumption failed", t);
                return null;
            }
        }).thenAcceptAsync(resultSet -> {
            if (resultSet != null) {
                processBatchResult(resultSet, false);
            } else {
                showStatusMessage(resources.getString("maindashboard.resumeall.unexpectedexception.msg.text"), true);
            }
            batchOperationRunning.set(false);
            LOGGER.info("Async process of resuming all processes completed.");
        }, Platform::runLater).exceptionally(exception -> {
            LOGGER.error("Background resume all process threw an exception", exception);
            Platform.runLater(() -> {
                showStatusMessage(resources.getString("maindashboard.resumeall.unexpectedexception.msg.text"), true);
                batchOperationRunning.set(false);
            });
            return null;
        });
    }

    @FXML
    private void hideUpsellOverlay() {
        rootPane.requestFocus();
        rootPane.setDisable(false);
        upsellOverlay.setVisible(false);
    }

    @FXML
    private void goToLicenseTab() {
        rootPane.requestFocus();
        hideUpsellOverlay();
        WindowManager.getInstance().showSettingsAndGoToLicense(true);
    }

    @FXML
    private void showAppUpdateOverlay() {
        if (latestRelease == null)
            return;

        newAppVersionLabel.setText(latestRelease.tagNameProperty().get());
        appUpdateTitleLabel.setText(latestRelease.nameProperty().get());
        releaseNotesVbox.getChildren().clear();
        parseSimpleMarkdownToNative(latestRelease.bodyProperty().get());
        releaseNotesScrollPane.setVvalue(0);
        rootPane.setDisable(true);
        appUpdateOverlay.setVisible(true);
        appUpdateOverlay.toFront();
    }

    private void parseSimpleMarkdownToNative(String markdown) {
        String[] lines = markdown.split("\\r?\\n");

        for (String line : lines) {
            if (line.trim().isEmpty()) {
                Label spacer = new Label(" ");
                spacer.getStyleClass().add("markdown-spacer");
                releaseNotesVbox.getChildren().add(spacer);
                continue;
            }
            if (line.startsWith("### ")) {
                Label h3 = new Label(line.substring(4));
                h3.getStyleClass().add("markdown-h3");
                releaseNotesVbox.getChildren().add(h3);

            } else if (line.startsWith("## ")) {
                Label h2 = new Label(line.substring(3));
                h2.getStyleClass().add("markdown-h2");
                releaseNotesVbox.getChildren().add(h2);

            } else if (line.startsWith("# ")) {
                Label h1 = new Label(line.substring(2));
                h1.getStyleClass().add("markdown-h1");
                releaseNotesVbox.getChildren().add(h1);

            } else if (line.trim().startsWith("- ") || line.trim().startsWith("* ")) {
                // Bullet points
                Label bullet = new Label("• " + line.trim().substring(2));
                bullet.getStyleClass().add("markdown-bullet");
                releaseNotesVbox.getChildren().add(bullet);

            } else {
                // Standard paragraph text
                Label p = new Label(line);
                p.getStyleClass().add("markdown-paragraph-text");
                p.setWrapText(true);
                releaseNotesVbox.getChildren().add(p);
            }
        }
    }

    @FXML
    private void hideAppUpdateOverlay() {
        rootPane.setDisable(false);
        appUpdateOverlay.setVisible(false);
    }

    @FXML
    private void copyReleaseNotes() {
        rootPane.requestFocus();
        if (latestRelease == null)
            return;
        Clipboard clipboard = Clipboard.getSystemClipboard();
        ClipboardContent content = new ClipboardContent();
        content.putString(latestRelease.bodyProperty().get());
        clipboard.setContent(content);
        copyReleaseNotesBtn.setText(resources.getString("maindashboard.appupdateoverlay.copybtn.copied.text"));
        copyClearDelay.setOnFinished(e -> {
            copyReleaseNotesBtn.setText(resources.getString("maindashboard.appupdateoverlay.copybtn.text"));
        });
        copyClearDelay.playFromStart();
    }

    @FXML
    private void downloadAppUpdate() {
        if (latestRelease != null && latestRelease.binaryUrlProperty().get() != null) {
            try {
                Desktop.getDesktop().browse(new URI(latestRelease.binaryUrlProperty().get()));
            } catch (Exception e) {
                LOGGER.error("Failed to open download link in browser.", e);
                showStatusMessage(resources.getString("maindashboard.bottombar.statuslabel.openbrowser.failed.text"),
                        true);
            }
        }
        hideAppUpdateOverlay();
    }

    private void setUpTopbarMenu() {
        topbarContextMenu = new ContextMenu();

        MenuItem settingsItem = new MenuItem(resources.getString("ctxmenu.settings"));
        settingsItem.setGraphic(new FontIcon("fltrmz-settings-24"));
        settingsItem.setOnAction(e -> handleOpenSettings());

        MenuItem resetSizePositionItem = new MenuItem(resources.getString("ctxmenu.resetsizeposition"));
        resetSizePositionItem.setGraphic(new FontIcon("fltrmz-window-20"));
        resetSizePositionItem.setOnAction(e -> handleResetSizePosition());

        MenuItem updateItem = new MenuItem(resources.getString("ctxmenu.checkforupdates"));
        updateItem.setGraphic(new FontIcon("fltral-arrow-clockwise-24"));
        updateItem.setOnAction(e -> handleCheckForUpdates());
        if (!systemState.isAdmin()) {
            updateItem.setDisable(true);
        }

        MenuItem helpItem = new MenuItem(resources.getString("ctxmenu.help"));
        helpItem.setGraphic(new FontIcon("fltrmz-question-circle-24"));
        helpItem.setOnAction(e -> handleHelp());

        MenuItem aboutItem = new MenuItem(resources.getString("ctxmenu.about"));
        aboutItem.setGraphic(new FontIcon("fltfmz-person-board-24"));
        aboutItem.setOnAction(e -> handleAbout());

        topbarContextMenu.getItems().addAll(
                settingsItem,
                resetSizePositionItem,
                updateItem,
                new SeparatorMenuItem(),
                helpItem,
                aboutItem);
    }

    private void setUpAboutOverlay() {
        aboutVersionLabel.setText(MessageFormat.format(resources.getString("maindashboard.aboutoverlay.version.text"),
                systemState.getAppVersion()));
    }

    private void setUpAppUpdateBanner() {
        if (isAppUpdateAvailable) {
            String newVersion = latestRelease != null ? latestRelease.tagNameProperty().get() : "";
            appUpdateBannerLabel.setText(MessageFormat.format(
                    resources.getString("maindashboard.appupdatebanner.text"), newVersion));
            appUpdateBanner.setOnMouseClicked(e -> showAppUpdateOverlay());
            appUpdateBanner.setVisible(true);
            appUpdateBanner.setManaged(true);
        } else {
            appUpdateBanner.setVisible(false);
            appUpdateBanner.setManaged(false);
        }
    }

    private void setUpSearchClearButton() {
        var clearIcon = new FontIcon("fltral-dismiss-circle-16");
        clearIcon.setIconSize(16);
        clearIcon.getStyleClass().add("search-field-clear-fonticon");
        var clearBtn = new Button("", clearIcon);
        clearBtn.getStyleClass().addAll("search-field-clear-button");
        clearBtn.setOnAction(e -> searchField.clear());
        clearBtn.visibleProperty().bind(searchField.textProperty().isNotEmpty());
        searchField.setRight(clearBtn);
    }

    private void setUpTelemetryToggle() {
        telemetryToggle.selectedProperty().addListener(this::handleTelemetryToggle);
        telemetryToggle.setText(resources.getString("maindashboard.telemetrytoggle.notselected.text"));
        telemetryToggleTooltip = new Tooltip();
        if (!systemState.isAdmin()) {
            telemetryToggleTooltip
                    .setText(resources.getString("maindashboard.telemetrytoggle.tooltip.disabled.notadmin.text"));
            telemetryToggle.setDisable(true);
        }
        Tooltip.install(telemetryToggleWrapper, telemetryToggleTooltip);
        telemetryToggle.setTooltip(telemetryToggleTooltip);
        updateTelemetryToggle(false);
    }

    private void setUpInstantRamDrop() {
        Tooltip tooltip = new Tooltip();
        tooltip.setText(resources.getString("maindashboard.instantramdrop.tooltip.text"));
        btnInstantRamDrop.setTooltip(tooltip);
    }

    private void setUpSilenceTargets() {
        var tooltip = new Tooltip();
        if (!systemState.isAdmin()) {
            btnSilenceTargets.setDisable(true);
            tooltip.setText(resources.getString("maindashboard.silencetargets.tooltip.disabled.notadmin.text"));
        } else {
            btnSilenceTargets.disableProperty().bind(batchOperationRunningProperty());
            tooltip.setText(resources.getString("maindashboard.silencetargets.tooltip.enabled.text"));
        }
        Tooltip.install(silenceTargetsWrapper, tooltip);
        btnSilenceTargets.setTooltip(tooltip);
    }

    @SuppressWarnings("unchecked")
    private void setUpTable() {
        originalProcessTableColumnOrder.addAll(processTable.getColumns());
        processTable.setPlaceholder(new Label(resources.getString("maindashboard.processtable.noprocessesfound.text")));

        // Icon
        colIcon.setCellValueFactory(cellData -> cellData.getValue().iconProperty());
        colIcon.setCellFactory(column -> new TableCell<>() {
            private final ImageView imageView = new ImageView();
            {
                imageView.getStyleClass().add("icon-image");
                setText(null);
            }

            @Override
            protected void updateItem(Image item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    imageView.setImage(item);
                    setGraphic(imageView);
                }
            }
        });
        // Process Name
        colName.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        colName.setCellFactory(column -> new TableCell<>() {
            private final Tooltip tooltip = new Tooltip();

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (!empty && item != null) {
                    setText(item);
                    if (getTableRow() != null) {
                        ProcessViewModel process = (ProcessViewModel) getTableRow().getItem();
                        if (process.friendlyNameProperty().get() != null) {
                            tooltip.setText(process.friendlyNameProperty().get());
                            setTooltip(tooltip);
                        } else {
                            setTooltip(null);
                        }
                    } else {
                        setTooltip(null);
                    }
                } else {
                    setText(null);
                    setTooltip(null);
                }
            }
        });
        // Rule
        colRule.setCellValueFactory(cellData -> cellData.getValue().ruleProperty());
        colRule.setCellFactory(column -> new TableCell<>() {
            private final ImageView imageView = new ImageView();
            private final FontIcon fontIcon = new FontIcon();
            private final Tooltip tooltip = new Tooltip();
            {
                imageView.getStyleClass().add("rule-image-icon");
                fontIcon.getStyleClass().add("rule-fonticon");
                fontIcon.getStyleClass().add("accent");
            }

            @Override
            protected void updateItem(ProcessRule rule, boolean empty) {
                super.updateItem(rule, empty);
                setGraphic(null);
                setTooltip(null);

                if (!empty && rule != null) {
                    imageView.setOpacity(1.0);
                    switch (rule) {
                        case CRITICAL -> {
                            imageView.setImage(ImageBundle.getImage(ImageBundle.KEY_SP_CRITICAL_PROCESS_24));
                            tooltip.setText(
                                    resources.getString("maindashboard.processtable.rule.tooltip.critical.text"));
                            setTooltip(tooltip);
                            setGraphic(imageView);
                        }
                        case FIXED_SAFE -> {
                            imageView.setImage(ImageBundle.getImage(ImageBundle.KEY_SP_FIXED_SAFE_24));
                            tooltip.setText(
                                    resources.getString("maindashboard.processtable.rule.tooltip.fixedsafe.text"));
                            setTooltip(tooltip);
                            setGraphic(imageView);
                        }
                        case CUSTOM_SAFE, TELEMETRY_SAFE -> {
                            imageView.setImage(ImageBundle.getImage(ImageBundle.KEY_SP_CUSTOM_SAFE_24));
                            tooltip.setText(
                                    resources.getString("maindashboard.processtable.rule.tooltip.customsafe.text"));
                            setTooltip(tooltip);
                            setGraphic(imageView);
                        }
                        case INHERITED_SAFE -> {
                            imageView.setImage(ImageBundle.getImage(ImageBundle.KEY_SP_CUSTOM_SAFE_24));
                            imageView.setOpacity(0.55);
                            if (getTableRow() != null) {
                                ProcessViewModel process = (ProcessViewModel) getTableRow().getItem();
                                String parentName = process.inheritedFromExeNameProperty().get();
                                if (MiscHelper.isNotEmpty(parentName)) {
                                    String template = resources.getString(
                                            "maindashboard.processtable.rule.tooltip.inheritedsafe.detailed.text");
                                    tooltip.setText(MessageFormat.format(template, parentName));
                                } else {
                                    tooltip.setText(resources
                                            .getString("maindashboard.processtable.rule.tooltip.inheritedsafe.text"));
                                }
                                setTooltip(tooltip);
                            } else {
                                setTooltip(null);
                            }
                            setGraphic(imageView);
                        }
                        case TARGET, TELEMETRY_TARGET -> {
                            fontIcon.setIconLiteral("fltfmz-target-24");
                            tooltip.setText(resources.getString("maindashboard.processtable.rule.tooltip.target.text"));
                            setTooltip(tooltip);
                            setGraphic(fontIcon);
                        }
                        case TELEMETRY -> {
                            imageView.setImage(ImageBundle.getImage(ImageBundle.KEY_SP_TELEMETRY_24));
                            tooltip.setText(
                                    resources.getString("maindashboard.processtable.rule.tooltip.telemetry.text"));
                            setTooltip(tooltip);
                            setGraphic(imageView);
                        }
                        case BLANK -> {
                            tooltip.setText("");
                            setTooltip(null);
                            setGraphic(null);
                        }
                    }
                }
            }
        });
        // PID
        colPid.setCellValueFactory(cellData -> cellData.getValue().pidProperty());
        // CPU Usage
        colCpu.setCellValueFactory(cellData -> cellData.getValue().cpuUsageProperty());
        colCpu.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.1f %%", item.doubleValue()));
                }
            }
        });
        // RAM Usage
        colRam.setCellValueFactory(cellData -> cellData.getValue().ramUsageProperty());
        colRam.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    double mb = item.longValue() / (1024.0 * 1024.0);
                    setText(String.format("%.1f MB", mb));
                }
            }
        });
        // Status
        colStatus.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        colStatus.setCellFactory(column -> new TableCell<>() {
            private final Tooltip tooltip = new Tooltip();

            @Override
            protected void updateItem(ProcessStatus status, boolean empty) {
                super.updateItem(status, empty);
                getStyleClass().removeAll("running", "suspended", "frozen");
                setGraphic(null);
                setText(null);
                setTooltip(null);
                if (!empty && status != null) {
                    switch (status) {
                        case RUNNING -> {
                            setText(resources.getString("maindashboard.processtable.status.running.text"));
                            getStyleClass().add("running");
                        }
                        case SUSPENDED -> {
                            setText(resources.getString("maindashboard.processtable.status.suspended.text"));
                            getStyleClass().add("suspended");
                            tooltip.setText(
                                    resources.getString("maindashboard.processtable.status.tooltip.suspended.text"));
                            setTooltip(tooltip);
                        }
                        case FROZEN -> {
                            setText(resources.getString("maindashboard.processtable.status.frozen.text"));
                            getStyleClass().add("frozen");
                            tooltip.setText(
                                    resources.getString("maindashboard.processtable.status.tooltip.frozen.text"));
                            setTooltip(tooltip);
                        }
                    }
                }
            }
        });
        // Freeze
        colFreeze.setCellValueFactory(cellData -> cellData.getValue().freezeToggleProperty());
        colFreeze.setCellFactory(column -> new TableCell<>() {
            private final StackPane freezeToggleWrapper = new StackPane();
            private final ToggleButton freezeToggle = new ToggleButton();
            private boolean isUpdatingProgrammatically = false;
            private final Tooltip tooltip = new Tooltip();
            private final BooleanProperty isProcessing = new SimpleBooleanProperty(false);
            {
                boolean notAdmin = !systemState.isAdmin();
                if (notAdmin) {
                    tooltip.setText(
                            resources.getString("maindashboard.processtable.freeze.toggle.disabled.notadmin.text"));
                } else {
                    tooltip.setText(resources.getString("maindashboard.processtable.freeze.toggle.enabled.text"));
                }
                freezeToggle.disableProperty().bind(
                        new SimpleBooleanProperty(notAdmin)
                                .or(batchOperationRunningProperty())
                                .or(isProcessing));
                freezeToggle.selectedProperty().addListener(this::handleFreezeToggle);
                freezeToggle.getStyleClass().add("freeze-toggle");
                freezeToggleWrapper.getChildren().add(freezeToggle);
                Tooltip.install(freezeToggleWrapper, tooltip);
                freezeToggle.setTooltip(tooltip);
            }

            @Override
            protected void updateItem(ProcessFreezeToggle freeze, boolean empty) {
                super.updateItem(freeze, empty);
                getStyleClass().removeAll("locked");
                setGraphic(null);
                setText(null);
                isProcessing.set(false);

                if (!empty && freeze != null) {
                    switch (freeze) {
                        case ON -> {
                            updateFreezeToggle(freezeToggle, true);
                            setGraphic(freezeToggleWrapper);
                        }
                        case OFF -> {
                            updateFreezeToggle(freezeToggle, false);
                            setGraphic(freezeToggleWrapper);
                        }
                        case LOCKED -> {
                            setText(resources.getString("maindashboard.processtable.freeze.locked.text"));
                            getStyleClass().add("locked");
                        }
                    }
                }
            }

            private void handleFreezeToggle(Observable observable, Boolean oldValue, Boolean newValue) {
                LOGGER.debug("Freeze toggle changed oldValue:" + oldValue + " newValue:" + newValue);
                if (isUpdatingProgrammatically || getItem() == null || getTableRow() == null)
                    return;
                rootPane.requestFocus();
                isProcessing.set(true);

                ProcessViewModel vm = getTableRow().getItem();
                vm.freezeToggleProperty().set(newValue ? ProcessFreezeToggle.ON : ProcessFreezeToggle.OFF);

                int pid = vm.pidProperty().get();
                String exeName = vm.nameProperty().get();
                CompletableFuture.supplyAsync(() -> {
                    LOGGER.info("Freeze Toggle changed to {} for PID: {}", newValue, pid);
                    try {
                        if (newValue) {
                            return systemController.suspendProcess(pid);
                        } else {
                            return systemController.resumeProcess(pid);
                        }
                    } catch (Throwable t) {
                        LOGGER.error("Native freeze toggle failed", t);
                        return ErrorCode.UNKNOWN;
                    }
                }).thenAccept(errorCode -> {
                    Platform.runLater(() -> {
                        refreshDashboard();
                        refreshService.restart();
                        if (errorCode == null) {
                            String msgKey = newValue ? "maindashboard.freeze.success.suspended"
                                    : "maindashboard.freeze.success.resumed";
                            showStatusMessage(MessageFormat.format(resources.getString(msgKey), exeName, pid), false);
                        } else {
                            String errorKey = "maindashboard.error." + errorCode.name();
                            String errorMsg = resources.getString(errorKey);
                            showStatusMessage(MessageFormat.format(errorMsg, exeName), true);
                        }
                        isProcessing.set(false);
                        LOGGER.info("Async process of freeze toggle completed for PID: {}.", pid);
                    });
                }).exceptionally(exception -> {
                    LOGGER.error("Async process of freeze toggle threw an exception for PID: {}.", pid, exception);
                    Platform.runLater(() -> {
                        String errorKey = "maindashboard.error.UNKNOWN";
                        String errorMsg = resources.getString(errorKey);
                        showStatusMessage(MessageFormat.format(errorMsg, exeName), true);
                        isProcessing.set(false);
                    });
                    return null;
                });
            }

            private void updateFreezeToggle(ToggleButton freezeToggle, boolean selected) {
                String text = selected ? resources.getString("maindashboard.processtable.freeze.toggle.selected.text")
                        : resources.getString("maindashboard.processtable.freeze.toggle.notselected.text");
                freezeToggle.setText(text);
                isUpdatingProgrammatically = true;
                freezeToggle.setSelected(selected);
                isUpdatingProgrammatically = false;
            }
        });

        // Row Context Menu
        rowContextMenu = new ContextMenu();
        MenuItem openItem = createMenuItem(
                resources.getString("maindashboard.processtable.row.contextmenu.openfilelocation.text"),
                "fltfal-app-folder-24", null);
        MenuItem safeItem = createMenuItem(
                resources.getString("maindashboard.processtable.row.contextmenu.safelist.text"),
                "fltrmz-shield-24", null);
        MenuItem targetItem = createMenuItem(
                resources.getString("maindashboard.processtable.row.contextmenu.targetlist.text"),
                "fltfmz-target-24", null);
        rowContextMenu.getItems().addAll(openItem, safeItem, targetItem);
        openItem.setOnAction(event -> {
            ProcessViewModel process = (ProcessViewModel) openItem.getUserData();
            if (process != null) {
                int pid = process.pidProperty().get();
                LOGGER.debug("Open File Location clicked for PID: " + pid);
                try {
                    File dir = getParentFileFromPid(pid);
                    if (dir != null) {
                        Desktop.getDesktop().open(dir);
                        Platform.runLater(() -> {
                            clearStatusMessage();
                        });
                    } else {
                        LOGGER.error("Open File Location failed. Could not find the directory for PID: " + pid);
                        Platform.runLater(() -> {
                            showStatusMessage(MessageFormat.format(resources.getString(
                                    "maindashboard.processtable.row.contextmenu.openfilelocation.dirnotfound.text"),
                                    pid), true);
                        });
                    }
                } catch (Exception e) {
                    LOGGER.error("Open File Location failed.", e);
                    Platform.runLater(() -> {
                        showStatusMessage(MessageFormat.format(resources.getString(
                                "maindashboard.processtable.row.contextmenu.openfilelocation.unexpectederror.text"),
                                pid), true);
                    });
                }
            }
        });
        targetItem.setOnAction(event -> {
            ProcessViewModel process = (ProcessViewModel) targetItem.getUserData();
            if (process != null) {
                LOGGER.debug("Add to Target List clicked for PID: " + process.pidProperty().get());
                WindowManager.getInstance().showSettingsAndAddTarget(process.nameProperty().get());
                Platform.runLater(() -> {
                    clearStatusMessage();
                });
            }
        });
        safeItem.setOnAction(event -> {
            ProcessViewModel process = (ProcessViewModel) safeItem.getUserData();
            if (process != null) {
                LOGGER.debug("Add to Safe List clicked for PID: " + process.pidProperty().get());
                WindowManager.getInstance().showSettingsAndAddSafe(process.nameProperty().get());
                Platform.runLater(() -> {
                    clearStatusMessage();
                });
            }
        });
        processTable.setRowFactory(tableView -> {
            TableRow<ProcessViewModel> row = new TableRow<>();
            row.setOnMousePressed(event -> {
                if (!row.isEmpty() && event.getButton() == MouseButton.PRIMARY) {
                    if (rowContextMenu != null && rowContextMenu.isShowing()) {
                        rowContextMenu.hide();
                    }
                }
            });

            row.setOnContextMenuRequested(event -> {
                if (!row.isEmpty() && row.getItem() != null) {
                    ProcessViewModel currentProcess = row.getItem();
                    ProcessRule rule = currentProcess.ruleProperty().get();
                    boolean isProtected = (rule == ProcessRule.CRITICAL || rule == ProcessRule.FIXED_SAFE);

                    // Update visual state
                    targetItem.setDisable(isProtected);
                    safeItem.setDisable(isProtected);

                    // Inject the specific row data into the menu items
                    openItem.setUserData(currentProcess);
                    targetItem.setUserData(currentProcess);
                    safeItem.setUserData(currentProcess);

                    rowContextMenu.show(row, event.getScreenX(), event.getScreenY());
                }
            });
            return row;
        });

        // search functionality
        FilteredList<ProcessViewModel> filteredData = new FilteredList<>(masterData, p -> true);

        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(process -> {
                // If filter text is empty, display all processes.
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }

                // Compare process name, PID and friendly name (case-insensitive)
                String lowerCaseFilter = newValue.toLowerCase();
                if (process.nameProperty().get() != null
                        && process.nameProperty().get().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                } else if (String.valueOf(process.pidProperty().get()).startsWith(lowerCaseFilter)) {
                    return true;
                } else if (process.friendlyNameProperty().get() != null
                        && process.friendlyNameProperty().get().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                }

                return false;
            });
        });
        searchField.setTextFormatter(new TextFormatter<String>(
                change -> change.getControlNewText().length() <= MAX_SEARCH_LENGTH ? change : null));

        SortedList<ProcessViewModel> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(processTable.comparatorProperty());
        processTable.setItems(sortedData);

        // Set default sort to RAM (Descending)
        colCpu.setSortType(TableColumn.SortType.DESCENDING);
        colRam.setSortType(TableColumn.SortType.DESCENDING);
        processTable.getSortOrder().setAll(colCpu, colRam);
        processTable.sort();
    }

    @SuppressWarnings("unchecked")
    public void setDefaultSortOrder() {
        Platform.runLater(() -> {
            processTable.getColumns().setAll(originalProcessTableColumnOrder);
            colCpu.setSortType(TableColumn.SortType.DESCENDING);
            colRam.setSortType(TableColumn.SortType.DESCENDING);
            processTable.getSortOrder().setAll(colCpu, colRam);
        });
    }

    public void resetScrollbar() {
        Platform.runLater(() -> {
            if (processTable != null)
                processTable.scrollTo(0);
        });
    }

    public void resetSearchField() {
        Platform.runLater(() -> {
            searchField.clear();
        });
    }

    private void setUpResumeAll() {
        var tooltip = new Tooltip();
        if (!systemState.isAdmin()) {
            btnResumeAll.setDisable(true);
            tooltip.setText(resources.getString("maindashboard.resumeall.tooltip.disabled.notadmin.text"));
        } else {
            btnResumeAll.disableProperty().bind(batchOperationRunningProperty());
            tooltip.setText(resources.getString("maindashboard.resumeall.tooltip.enabled.text"));
        }
        Tooltip.install(resumeAllWrapper, tooltip);
        btnResumeAll.setTooltip(tooltip);
    }

    private void setUpUniversalUnselect() {
        // Intercept every mouse click at the root of the application
        rootPane.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            javafx.scene.Node node = event.getPickResult().getIntersectedNode();
            boolean clickedOnPopulatedRow = false;
            boolean clickedOnTableHeader = false;

            // Walk up the UI tree from the exact pixel that was clicked
            while (node != null) {
                if (node instanceof TableRow<?> row) {
                    if (!row.isEmpty())
                        clickedOnPopulatedRow = true;
                    break;
                }
                // Don't clear if they are clicking a column header to sort
                if (node.getStyleClass().contains("column-header")) {
                    clickedOnTableHeader = true;
                    break;
                }
                node = node.getParent();
            }

            if (!clickedOnPopulatedRow && !clickedOnTableHeader) {
                processTable.getSelectionModel().clearSelection();
            }
        });
    }

    private MenuItem createMenuItem(String text, String iconCode, KeyCombination accelerator) {
        var item = new MenuItem(text);
        if (iconCode != null) {
            item.setGraphic(new FontIcon(iconCode));
        }
        if (accelerator != null) {
            item.setAccelerator(accelerator);
        }
        return item;
    }

    private File getParentFileFromPid(int pid) {
        String fullPath = ProcessHelper.getFullPathFromPid(pid, Kernel32.getInstance());
        if (fullPath == null) {
            return null;
        }
        File file = new File(fullPath);
        return file.getParentFile();
    }

    public void refreshDashboard() {
        if (refreshService == null)
            return;
        LOGGER.debug("Refreshing Dashboard...");

        DashboardMetrics metrics = null;
        try {
            metrics = refreshService.getMetrics();
        } catch (Exception e) {
            LOGGER.error("Failed to refresh dashboard.", e);
            showStatusMessage(resources.getString("maindashboard.bottombar.statuslabel.refreshdashboard.error.text"),
                    true);
        }
        if (metrics != null) {
            disableRefreshService = true;
            updateDashboardUI(metrics);
            disableRefreshService = false;
        }
    }

    private void setUpDashboardRefreshService() {
        refreshService.setOnSucceeded(event -> {
            if (refreshService.isStartedImmediately())
                refreshService.resetImmediateStart();

            if (disableRefreshService)
                return;
            if (rowContextMenu != null && rowContextMenu.isShowing()) {
                return;
            }
            DashboardMetrics metrics = refreshService.getValue();
            if (metrics != null) {
                updateDashboardUI(metrics);
            }
        });

        refreshService.setOnFailed(event -> {
            if (refreshService.isStartedImmediately())
                refreshService.resetImmediateStart();

            if (disableRefreshService)
                return;
            Throwable e = event.getSource().getException();
            if (e != null)
                LOGGER.error("Dashboard refresh service encountered an error.", e);
            else
                LOGGER.error("Dashboard refresh service encountered an error");
            showStatusMessage(resources.getString("maindashboard.bottombar.statuslabel.refreshdashboard.error.text"),
                    true);
        });

        refreshService.setOnCancelled(event -> {
            if (refreshService.isStartedImmediately() && !refreshService.isRestarting()) {
                refreshService.resetImmediateStart();
            }
        });
    }

    public void setUpShowingListener(Stage stage) {
        stage.showingProperty().addListener((observable, wasShowing, isShowing) -> {
            if (isShowing) {
                LOGGER.info("Starting DashboardRefreshService");
                DashboardRefreshService.getInstance().startImmediately();
            } else {
                LOGGER.info("Stopping DashboardRefreshService");
                DashboardRefreshService.getInstance().cancel();
            }
        });
        stage.iconifiedProperty().addListener((observable, wasIconified, isIconified) -> {
            if (isIconified) {
                LOGGER.info("Stopping DashboardRefreshService");
                DashboardRefreshService.getInstance().cancel();
            } else {
                LOGGER.info("Starting DashboardRefreshService");
                DashboardRefreshService.getInstance().startImmediately();
            }
        });
    }

    private void updateTelemetryToggle(boolean selected) {
        if (!systemState.isAdmin()) {
            telemetryToggleTooltip
                    .setText(resources.getString("maindashboard.telemetrytoggle.tooltip.disabled.notadmin.text"));
            telemetryToggle.setDisable(true);
            telemetryToggle.setSelected(selected);
        } else if (RuleEngine.getInstance().getRegistryRules() == null
                || RuleEngine.getInstance().getRegistryRules().isEmpty()) {
            telemetryToggleTooltip
                    .setText(resources.getString("maindashboard.telemetrytoggle.tooltip.disabled.norule.text"));
            telemetryToggle.setDisable(true);
            telemetryToggle.setSelected(false);
        } else {
            telemetryToggleTooltip
                    .setText(resources.getString("maindashboard.telemetrytoggle.tooltip.enabled.text"));
            telemetryToggle.setDisable(false);
            telemetryToggle.setSelected(selected);
        }
    }

    private void updateDashboardUI(DashboardMetrics metrics) {
        isUpdatingTelemetryToggleProgramatically = true;
        updateTelemetryToggle(metrics.isTelemetryBlocked());
        isUpdatingTelemetryToggleProgramatically = false;

        silencedProcessesLabel.setText(MessageFormat.format(
                resources.getString("maindashboard.silencedprocesses.text"),
                metrics.silencedCount()));

        reclaimedRamLabel.setText(MessageFormat.format(
                resources.getString("maindashboard.reclaimedram.text"),
                metrics.reclaimedRamMb()));

        Map<ProcessCompositeKey, ProcessInfo> incomingMap = metrics.processList().stream()
                .collect(Collectors.toMap(p -> p.getCompositeKey(), p -> p));

        masterData.removeIf(vm -> !incomingMap.containsKey(vm.getCompositeKey()));

        Map<ProcessCompositeKey, ProcessViewModel> existingMap = masterData.stream()
                .collect(Collectors.toMap(vm -> vm.getCompositeKey(), vm -> vm));

        for (ProcessInfo info : metrics.processList()) {
            ProcessViewModel existingVm = existingMap.get(info.getCompositeKey());

            if (existingVm != null) {
                // Update mutable properties
                existingVm.cpuUsageProperty().set(info.getCpuPercentage());
                existingVm.ramUsageProperty().set(info.getMemoryBytes());
                existingVm.ruleProperty().set(info.getRule());
                existingVm.setSuspendedAndSilencedByUs(info.isSuspended(), info.isSilencedByUs());
                existingVm.inheritedFromExeNameProperty().set(info.getInheritedFromExeName());
            } else {
                // Create new ViewModel for newly spawned process
                ProcessViewModel newVm = new ProcessViewModel(
                        info.getPid(),
                        info.getCreateTime(),
                        info.getExeName(),
                        info.getRule(),
                        info.getCpuPercentage(),
                        info.getMemoryBytes(),
                        info.isSuspended(),
                        info.isSilencedByUs());
                newVm.inheritedFromExeNameProperty().set(info.getInheritedFromExeName());
                masterData.add(newVm);

                // C. Lazy-load Native Assets (Icons & Friendly Names)
                // Fire and forget on a worker thread so Shell32 doesn't block the UI
                fetchAssetAsync(newVm, info.getExeName());
            }
        }
    }

    private void fetchAssetAsync(ProcessViewModel vm, String fallbackName) {
        CompletableFuture.runAsync(() -> {
            try {
                ProcessAsset asset = systemController.fetchProcessAsset(vm.getCompositeKey(), fallbackName);
                Platform.runLater(() -> {
                    if (asset.icon() != null)
                        vm.iconProperty().set(asset.icon());
                    if (asset.friendlyName() != null)
                        vm.friendlyNameProperty().set(asset.friendlyName());
                });
            } catch (Throwable t) {
                LOGGER.warn("Failed to fetch native asset for PID: " + vm.pidProperty().get(), t);
            }
        });
    }

    private void processBatchResult(ResultSet<Integer, ErrorCode> resultSet, boolean isSuspend) {
        int successCount = resultSet.successSet().size();
        int failCount = resultSet.failMap().size();

        refreshDashboard();
        refreshService.restart();

        if (failCount == 0 && successCount > 0) {
            String msgKey = isSuspend ? "maindashboard.batch.success.silenced" : "maindashboard.batch.success.resumed";
            showStatusMessage(MessageFormat.format(resources.getString(msgKey), successCount), false);
        } else if (failCount == 0 && successCount == 0) {
            String msgKey = isSuspend ? "maindashboard.batch.noprocess.silenced"
                    : "maindashboard.batch.noprocess.resumed";
            showStatusMessage(resources.getString(msgKey), null);
        } else {
            showStatusMessage(
                    MessageFormat.format(resources.getString("maindashboard.batch.partial"), successCount, failCount),
                    true);

            showBatchFailureModal(resultSet.failMap());
        }
    }

    private void showBatchFailureModal(Map<Integer, ErrorCode> failMap) {
        StringBuilder errorDetails = new StringBuilder();

        // Parse the failMap, look up the exeName from our masterData using the PID, and format the error
        failMap.forEach((pid, errorCode) -> {
            String exeName = masterData.stream()
                    .filter(vm -> vm.pidProperty().get() == pid)
                    .map(vm -> vm.nameProperty().get())
                    .findFirst()
                    .orElse(MessageFormat.format(resources.getString("maindashboard.batch.unknownprocess"), pid));

            String errorKey = "maindashboard.error." + errorCode.name();
            if (resources.containsKey(errorKey)) {
                String errorMsg = MessageFormat.format(resources.getString(errorKey), exeName);
                errorDetails.append("• ").append(exeName).append(": ").append(errorMsg).append("\n");
            } else {
                LOGGER.warn("BatchFailureModal: errorKey not found (" + errorKey + ")");
                errorDetails.append("• ").append(exeName).append(": ").append("\n");
            }
        });

        Alert alert = new Alert(AlertType.WARNING);
        alert.initOwner(rootPane.getScene().getWindow());
        alert.setTitle(resources.getString("maindashboard.batch.error.title"));
        alert.setHeaderText(resources.getString("maindashboard.batch.error.header"));
        TextArea textArea = new TextArea(errorDetails.toString());
        textArea.setEditable(false);
        textArea.setWrapText(false);

        textArea.setPrefWidth(BATCH_ERROR_ALERT_TEXTAREA_PREF_WIDTH);
        textArea.setPrefHeight(BATCH_ERROR_ALERT_TEXTAREA_PREF_HEIGHT);
        GridPane.setVgrow(textArea, Priority.ALWAYS);
        GridPane.setHgrow(textArea, Priority.ALWAYS);

        alert.getDialogPane().setContent(textArea);
        alert.showAndWait();
    }

    public void showStatusMessage(String message, Boolean isError) {
        showStatusMessage(statusMessageLabel, message, isError);
    }

    public void clearStatusMessage() {
        clearStatusMessage(statusMessageLabel);
    }

    public void updateAppUpdateBanner(boolean isAppUpdateAvailable, LatestRelease gitHubRelease) {
        this.isAppUpdateAvailable = isAppUpdateAvailable;
        this.latestRelease = gitHubRelease;
        setUpAppUpdateBanner();
    }

    public LatestRelease getLatestRelease() {
        return latestRelease;
    }

    public boolean isAppUpdateAvailable() {
        return isAppUpdateAvailable;
    }

    public void dispose() {
        LOGGER.info("Disposing MainDashboardController.");
        super.dispose();
        masterData = null;
        systemController = null;
        if (refreshService != null)
            refreshService.cancel();
        refreshService = null;
        checkForUpdateService = null;
        telemetryToggleTooltip = null;
        latestRelease = null;
        topbarContextMenu = null;
        rowContextMenu = null;
        if (copyClearDelay != null)
            copyClearDelay.stop();
        copyClearDelay = null;
        originalProcessTableColumnOrder.clear();
        processTable = null;
    }
}
