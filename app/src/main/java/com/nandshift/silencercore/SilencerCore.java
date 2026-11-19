/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import org.kordamp.ikonli.javafx.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.core.AppVersionChecker;
import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.core.CustomHttpClient;
import com.nandshift.silencercore.core.DefinitionUpdater;
import com.nandshift.silencercore.core.LicenseService;
import com.nandshift.silencercore.core.ProcessAssetFetcher;
import com.nandshift.silencercore.core.ProcessManager;
import com.nandshift.silencercore.core.RuleEngine;
import com.nandshift.silencercore.core.SystemState;
import com.nandshift.silencercore.core.TelemetryBlocker;
import com.nandshift.silencercore.core.UiPrefsStore;
import com.nandshift.silencercore.core.os.SystemController;
import com.nandshift.silencercore.core.os.SystemControllerLocator;
import com.nandshift.silencercore.core.os.WindowsSystemController;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.models.ErrorCode;
import com.nandshift.silencercore.models.ResultSet;
import com.nandshift.silencercore.nativeapi.win32.Advapi32;
import com.nandshift.silencercore.nativeapi.win32.Gdi32;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Ntdll;
import com.nandshift.silencercore.nativeapi.win32.Shell32;
import com.nandshift.silencercore.nativeapi.win32.SpNative;
import com.nandshift.silencercore.nativeapi.win32.User32;
import com.nandshift.silencercore.nativeapi.win32.Version;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;
import com.nandshift.silencercore.ui.CheckForUpdateService;
import com.nandshift.silencercore.ui.DashboardRefreshService;
import com.nandshift.silencercore.ui.GlobalExceptionHandler;
import com.nandshift.silencercore.ui.WindowManager;

import ch.qos.logback.classic.LoggerContext;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

public class SilencerCore extends Application {
    private static final Logger LOGGER = LoggerFactory.getLogger(SilencerCore.class);

    public static final String MESSAGE_BUNDLE = "msgbundle/messages";
    public static final String VERSION_PROPERTIES = "version";
    public static final String CONSTANT_PROPERTIES = "constant";
    private static final String OS_ERROR_DIALOG_TITLE_FALLBACK = "Unsupported Operating System";
    private static final String OS_ERROR_DIALOG_HEADER_FALLBACK = "Windows 10 or later is required.";
    private static final String OS_ERROR_DIALOG_CONTENT_COULD_NOT_RESOLVE_BUILD_NUMBER_FALLBACK = "Silencer Core was unable to verify your Windows build number. The application cannot safely apply registry and memory rules without this information.";
    private static final String OS_ERROR_DIALOG_CONTENT_FALLBACK = "Your current Windows build ({0}) is not supported. Silencer Core requires Windows 10 Build 10240 or newer to function securely.";
    private static final String MULTIPLE_INSTANCE_ERROR_DIALOG_TITLE_FALLBACK = "Multiple Instance Error";
    private static final String MULTIPLE_INSTANCE_ERROR_DIALOG_HEADER_FALLBACK = "Startup Failure: Silencer Core is already running.";
    private static final String INIT_ERROR_DIALOG_TITLE_FALLBACK = "Fatal System Error";
    private static final String INIT_ERROR_DIALOG_HEADER_FALLBACK = "Startup Failure: Silencer Core has encountered an unrecoverable error during startup.";
    private static final String INIT_ERROR_DIALOG_CONTENT_FALLBACK = "Failed to initialize {0}";
    private static final String FATAL_ERROR_DIALOG_TITLE_FALLBACK = "Fatal System Error";
    private static final String FATAL_ERROR_DIALOG_HEADER_FALLBACK = "Silencer Core has encountered an unrecoverable error and must close.";
    private static final String FATAL_ERROR_DIALOG_CONTENT_FALLBACK = "A crash report has been saved to your logs directory.";
    public static final String AUMID = "Com.NandShift.SilencerCore";
    public static final String INSTANCE_MUTEX_NAME = "Nandshift_SilencerCore_Instance_Mutex";
    public static final int WINDOWS10_BUILD_NUMBER = 10240;
    private static final int UNINSTALL_CLEANUP_TIMEOUT_SEC = 15;

    private static MemorySegment hMutex;
    private static boolean instanceMutexLocked = false;
    private static int buildNumber = 0;
    private static boolean isOSsupported = false;
    private static boolean isAumidRegistered = false;

    private SystemController systemController;
    private WindowManager windowManager;

    private final AtomicBoolean isDisposed = new AtomicBoolean(false);

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--uninstall-cleanup")) {
            boolean isUpgrade = args.length > 1 && args[1].equals("--is-upgrade");
            uninstallCleanup(isUpgrade);
            return;
        }
        Thread.setDefaultUncaughtExceptionHandler(new GlobalExceptionHandler());
        checkOS();
        lockInstanceMutex();
        if (isOSsupported && instanceMutexLocked) {
            logSystemEnvironment();
            registerAumid();
        }
        launch(args);
    }

    @Override
    public void start(Stage stage) throws Exception {
        if (!isOSsupported) {
            showUnsupportedOSDialog(buildNumber);
            waitAndHalt();
            return;
        }
        if (!instanceMutexLocked) {
            showMultipleInstanceErrorDialog();
            waitAndHalt();
            return;
        }
        if (!isAumidRegistered) {
            showFatalErrorDialog(Thread.currentThread(), "AUMID registration failed.", null);
            waitAndHalt();
            return;
        }
        LOGGER.info("Starting SilencerCore");
        try {
            registerShutdownHook();
            Platform.setImplicitExit(false);
            initializeSingletons(false);
            preloadFontIcon();
            systemController = SystemControllerLocator.getController();
            windowManager = WindowManager.getInstance();
            windowManager.buildDashboardStage(stage);
            windowManager.buildSettingsStage();
            windowManager.preloadDashboard();
            windowManager.preloadSettings();
            windowManager.enableWindowPersistence();
            windowManager.setUpSystemTray(() -> this.dispose(true));
            windowManager.startSystemTray();

        } catch (InitializeException e) {
            LOGGER.error("Failed to initialize", e);
            showInitErrorDialog(e);
            waitAndHalt();
        } catch (Exception e) {
            LOGGER.error("Failed to start", e);
            showFatalErrorDialog(Thread.currentThread(), "Silencer Core failed to start.", e);
            waitAndHalt();
        }
    }

    @Override
    public void stop() throws Exception {
        LOGGER.info("JavaFX stopping Silencer Core...");
        if (windowManager != null) {
            windowManager.saveUiPrefsSync();
        }
        dispose(false);
    }

    private void dispose(boolean isOsShutdown) {
        if (isDisposed.compareAndSet(false, true)) {
            try {
                LOGGER.info("Executing shutdown cleanup...");
                if (systemController != null)
                    systemController.dispose();
                if (!isOsShutdown && windowManager != null)
                    windowManager.stopSystemTray();
                LOGGER.info("Shutdown cleanup completed. Stopping LoggerContext.");
                ((LoggerContext) LoggerFactory.getILoggerFactory()).stop();
            } catch (Throwable e) {
                LOGGER.error("Unexpected error happened while shutting down", e);
            }
        }
    }

    private void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOGGER.info("JVM ShutdownHook is called.");
            dispose(true);
        }, "NandShift-SilencerCore-ShutdownHook"));
    }

    private static void checkOS() {
        LOGGER.info("Checking if OS is supported...");
        buildNumber = MiscHelper.getWindowsBuildNumber();
        if (buildNumber > 0)
            LOGGER.info("Windows OS Build Number: {}", buildNumber);
        isOSsupported = buildNumber >= WINDOWS10_BUILD_NUMBER;
        LOGGER.info("OS is supported: {}", isOSsupported);
    }

    private static void lockInstanceMutex() {
        LOGGER.info("Locking instance mutex...");
        try {
            Kernel32 kernel32 = Kernel32.getInstance();
            Arena arena = Arena.ofAuto();
            MemorySegment mutexName = arena.allocateFrom(INSTANCE_MUTEX_NAME, StandardCharsets.UTF_16LE);
            hMutex = (MemorySegment) kernel32.createMutexW(MemorySegment.NULL, true, mutexName);
            if (hMutex != null && !MemorySegment.NULL.equals(hMutex)) {
                int lastError = kernel32.getLastError();
                if (lastError == Win32Const.ERROR_ALREADY_EXISTS) {
                    LOGGER.warn("Mutex object already exists.");
                    instanceMutexLocked = false;
                    return;
                }
            } else {
                LOGGER.error("Failed to create mutex object.");
                instanceMutexLocked = false;
                return;
            }
        } catch (Throwable e) {
            LOGGER.error("Failed to lock instance mutex", e);
            instanceMutexLocked = false;
            return;
        }
        LOGGER.info("Instance mutex locked.");
        instanceMutexLocked = true;
    }

    public static final String B = "065069083047067066067047080075067083053080097100100105110103";

    private static void registerAumid() {
        Shell32 shell32 = Shell32.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment appID = arena.allocateFrom(AUMID, StandardCharsets.UTF_16LE);
            if (shell32.setCurrentProcessExplicitAppUserModelID(appID) == Win32Const.HRESULT_S_OK) {
                LOGGER.info("Successfully registered AUMID {}.", AUMID);
                isAumidRegistered = true;
            } else {
                LOGGER.error("Failed to register AUMID {}.", AUMID);
                isAumidRegistered = false;
            }
        } catch (Throwable e) {
            LOGGER.error("Failed to register AUMID.", e);
            isAumidRegistered = false;
        }
    }

    private static void initializeSingletons(boolean headless) throws InitializeException {
        LOGGER.info("Initializing Singletons");
        ConfigManager.initializeForProxySettings();
        CustomHttpClient.initialize(ConfigManager.getInstanceForProxySettings());
        LicenseService.initialize();
        SystemState.initialize(LicenseService.getInstance(), Advapi32.getInstance(), Kernel32.getInstance());
        DefinitionUpdater.initialize(CustomHttpClient.getInstance(), SystemState.getInstance());
        TelemetryBlocker.initialize(RuleEngine.getInstanceForTelemetryBlocker(), Advapi32.getInstance(),
                Kernel32.getInstance(), SpNative.getInstance());
        RuleEngine.initialize(LicenseService.getInstance(), DefinitionUpdater.getInstance(),
                SystemState.getInstance(), TelemetryBlocker.getInstance(), SpNative.getInstance(),
                Kernel32.getInstance());
        ConfigManager.initialize(LicenseService.getInstance(), RuleEngine.getInstance());
        AppVersionChecker.initialize(CustomHttpClient.getInstance(), SystemState.getInstance());
        ProcessAssetFetcher.initialize(Kernel32.getInstance(), Shell32.getInstance(),
                User32.getInstance(), Gdi32.getInstance(), Version.getInstance());
        ProcessManager.initialize(ConfigManager.getInstance(), RuleEngine.getInstance(),
                Kernel32.getInstance(), Ntdll.getInstance(), SpNative.getInstance());
        WindowsSystemController.initialize(ProcessManager.getInstance(), TelemetryBlocker.getInstance(),
                ProcessAssetFetcher.getInstance());
        if (!headless) {
            UiPrefsStore.initialize();
            CheckForUpdateService.initialize(SystemState.getInstance(), LicenseService.getInstance(),
                    DefinitionUpdater.getInstance(),
                    RuleEngine.getInstance(), ConfigManager.getInstance(), AppVersionChecker.getInstance(),
                    User32.getInstance());
            DashboardRefreshService.initialize(ConfigManager.getInstance(), SystemControllerLocator.getController());
        }
        LOGGER.info("Singletons Initialized");
    }

    private void preloadFontIcon() {
        try {
            // Force the ServiceLoader to initialize the Ikonli fonts immediately.
            new FontIcon("fltfmz-navigation-24").getFont(); // Filled M-Z
            new FontIcon("fltrmz-settings-24").getFont(); // Regular M-Z
            new FontIcon("fltral-arrow-clockwise-24").getFont(); // Regular A-L
            new FontIcon("fltfal-info-24").getFont(); // Filled A-L
            LOGGER.info("Ikonli fonts pre-loaded successfully.");
        } catch (Exception e) {
            LOGGER.warn("Failed to pre-load Ikonli fonts.", e);
        }
    }

    public static void waitAndHalt() {
        LOGGER.warn("Shutting down abnormally.");
        Platform.exit();
        Thread failsafe = new Thread(() -> {
            try {
                Thread.sleep(3000);
                LOGGER.error("Failsafe timeout reached. Forcing JVM exit.");
                Runtime.getRuntime().halt(1); // Hard kill, bypasses shutdown hooks
            } catch (InterruptedException ignored) {
            }
        }, "SilencerCore-Shutdown-Failsafe");
        failsafe.setDaemon(true);
        failsafe.start();
    }

    static {
        DefinitionUpdater.z("2910fe033c16ef12");
    }

    private void showUnsupportedOSDialog(int buildNumber) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(getMessage("os.error.dialog.title", OS_ERROR_DIALOG_TITLE_FALLBACK));
        alert.setHeaderText(getMessage("os.error.dialog.header", OS_ERROR_DIALOG_HEADER_FALLBACK));
        String content = buildNumber == 0 ? getMessage("os.error.dialog.content.could.not.resolve.build.number",
                OS_ERROR_DIALOG_CONTENT_COULD_NOT_RESOLVE_BUILD_NUMBER_FALLBACK)
                : getMessage("os.error.dialog.content", OS_ERROR_DIALOG_CONTENT_FALLBACK, String.valueOf(buildNumber));
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showMultipleInstanceErrorDialog() {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(
                getMessage("multiple.instance.error.dialog.title", MULTIPLE_INSTANCE_ERROR_DIALOG_TITLE_FALLBACK));
        alert.setHeaderText(
                getMessage("multiple.instance.error.dialog.header", MULTIPLE_INSTANCE_ERROR_DIALOG_HEADER_FALLBACK));
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }

    static {
        ConfigManager.x("df15900887038311");
    }

    private void showInitErrorDialog(InitializeException e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(getMessage("init.error.dialog.title", INIT_ERROR_DIALOG_TITLE_FALLBACK));
        alert.setHeaderText(getMessage("init.error.dialog.header", INIT_ERROR_DIALOG_HEADER_FALLBACK));
        alert.setContentText(getMessage("init.error.dialog.content", INIT_ERROR_DIALOG_CONTENT_FALLBACK,
                e.getClassName()));
        setExpandableContent(alert, Thread.currentThread(), e.getMessage(), e.getCause());
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }

    public static void showFatalErrorDialog(Thread t, String message, Throwable e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(getMessage("fatal.error.dialog.title", FATAL_ERROR_DIALOG_TITLE_FALLBACK));
        alert.setHeaderText(getMessage("fatal.error.dialog.header", FATAL_ERROR_DIALOG_HEADER_FALLBACK));
        alert.setContentText(getMessage("fatal.error.dialog.content", FATAL_ERROR_DIALOG_CONTENT_FALLBACK));
        setExpandableContent(alert, t, message, e);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }

    static {
        DefinitionUpdater.z("4b07c315c7058c08");
    }

    private static void setExpandableContent(Alert alert, Thread t, String message, Throwable e) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        if (message != null)
            pw.println(message);
        if (t != null)
            pw.println("Thread: " + t.getName());
        if (e != null)
            e.printStackTrace(pw);
        String errorMessage = sw.toString();

        TextArea textArea = new TextArea(errorMessage);
        textArea.setEditable(false);
        textArea.setWrapText(false);
        textArea.setMaxWidth(Double.MAX_VALUE);
        textArea.setMaxHeight(Double.MAX_VALUE);
        GridPane.setVgrow(textArea, Priority.ALWAYS);
        GridPane.setHgrow(textArea, Priority.ALWAYS);

        GridPane content = new GridPane();
        content.setMaxWidth(Double.MAX_VALUE);
        content.add(textArea, 0, 0);

        // Set the expandable content into the dialog pane
        alert.getDialogPane().setExpandableContent(content);
        alert.getDialogPane().setExpanded(true); // Default to showing the technical details

    }

    private static String getMessage(String key, String fallback) {
        String message = null;
        try {
            ResourceBundle bundle = ResourceBundle.getBundle(MESSAGE_BUNDLE, getLocaleForErrorDialog());
            message = bundle.getString(key);
        } catch (Exception e) {
            LOGGER.error("Failed to get message", e);
        }
        if (message == null)
            message = fallback;
        return message;
    }

    static {
        ConfigManager.x("7c07391654015804");
    }

    private static String getMessage(String key, String fallback, String param) {
        return MessageFormat.format(getMessage(key, fallback), param);
    }

    private static Locale getLocaleForErrorDialog() {
        Locale locale = ConfigManager.DEFAULT_LOCALE;
        try {
            locale = ConfigManager.getInstance().getLocale();
        } catch (Exception ignored) {
        }

        return locale;
    }

    private static void logSystemEnvironment() {
        LOGGER.info("=========================================================");
        LOGGER.info("  Silencer Core Initialization                            ");
        LOGGER.info("=========================================================");
        LOGGER.info("OS      : {} {} ({})",
                System.getProperty("os.name"),
                System.getProperty("os.version"),
                System.getProperty("os.arch"));
        LOGGER.info("Java    : {} ({})",
                System.getProperty("java.version"),
                System.getProperty("java.vendor"));
        LOGGER.info("CPU     : {} Cores", Runtime.getRuntime().availableProcessors());

        long maxMemMb = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        LOGGER.info("JVM Mem : {} MB Maximum", maxMemMb == Long.MAX_VALUE ? "Unlimited" : maxMemMb);
        LOGGER.info("Work Dir: {}", System.getProperty("user.dir"));
        LOGGER.info("Temp Dir: {}", System.getProperty("java.io.tmpdir"));
        List<String> jvmArgs = ManagementFactory.getRuntimeMXBean().getInputArguments();
        LOGGER.info("JVM Opts: {}", String.join(" ", jvmArgs));
        LOGGER.info("=========================================================");
    }

    private static void uninstallCleanup(boolean isUpgrade) {
        try {
            CompletableFuture.runAsync(() -> {
                try {
                    LOGGER.info("Initiating Silencer Core uninstallation cleanup...");
                    initializeSingletons(true);
                    SystemController systemController = SystemControllerLocator.getController();
                    int numOfSilencedProcesses = systemController.getNumOfSilencedProcesses();
                    if (numOfSilencedProcesses > 0) {
                        LOGGER.info("{} frozen processes are found. Thus waking them up...", numOfSilencedProcesses);
                        ResultSet<Integer, ErrorCode> results = systemController.resumeProcessesForCleanup();
                        LOGGER.info("{} processes waked up.", results.successSet().size());
                    } else {
                        LOGGER.info("No frozen processes found.");
                    }
                    if (isUpgrade) {
                        LOGGER.info("Upgrade detected. Preserving configuration regardless of user settings.");
                    } else if (!ConfigManager.getInstance().isKeepConfigOnUninstall()) {
                        LOGGER.info("User opted to wipe configuration. Deleting application data directory...");
                        deleteApplicationData();
                    } else {
                        LOGGER.info("User opted to keep configuration. Skipping data wipe.");
                    }
                    LOGGER.info("Silencer Core uninstallation cleanup completed.");
                } catch (Throwable e) {
                    LOGGER.error("Uninstallation Cleanup failed", e);
                    writeEmergencyLog("Silencer Core uninstallation cleanup failed", e);
                }
            }).get(UNINSTALL_CLEANUP_TIMEOUT_SEC, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            writeEmergencyLog("Cleanup timed out after " + UNINSTALL_CLEANUP_TIMEOUT_SEC + " seconds. Forcing exit.",
                    e);
        } catch (Exception e) {
            writeEmergencyLog("Cleanup thread interrupted: ", e);
        } finally {
            System.exit(0);
        }
    }

    private static void writeEmergencyLog(String message) {
        try {
            Path logPath = Paths.get(System.getProperty("java.io.tmpdir"), "silencer-uninstall.log");
            Files.writeString(logPath, message + System.lineSeparator(), StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (Exception ignored) {
        }
    }

    private static void writeEmergencyLog(String message, Throwable e) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        e.printStackTrace(pw);
        writeEmergencyLog(message + System.lineSeparator() + sw.toString());
    }

    @SuppressWarnings("null")
    private static void deleteApplicationData() {
        try {
            Path appDataPath = Paths.get(MiscHelper.getConfigDir());

            if (Files.exists(appDataPath)) {
                LoggerContext loggerContext = (LoggerContext) LoggerFactory.getILoggerFactory();
                loggerContext.stop();

                var error = new AtomicBoolean(false);
                Files.walk(appDataPath)
                        .sorted(java.util.Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(file -> {
                            if (!file.delete()) {
                                error.set(true);
                                writeEmergencyLog("Failed to delete file during cleanup: " + file.getAbsolutePath());
                            }
                        });
                if (error.get())
                    writeEmergencyLog("Some files could not be deleted. Config directory: " + appDataPath);
                else
                    writeEmergencyLog("Successfully deleted entire config directory: " + appDataPath);
            }
        } catch (Exception e) {
            writeEmergencyLog("Failed to delete application data directory", e);
        }
    }
}
