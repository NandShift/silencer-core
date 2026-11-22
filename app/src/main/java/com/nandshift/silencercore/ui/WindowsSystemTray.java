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
import java.io.InputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodType;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;

import org.kordamp.ikonli.javafx.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.core.SystemState;
import com.nandshift.silencercore.exceptions.WindowsSystemTrayException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.NativeLoader;
import com.nandshift.silencercore.nativeapi.win32.Shell32;
import com.nandshift.silencercore.nativeapi.win32.User32;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;
import com.nandshift.silencercore.nativeapi.win32.Win32Const.WindowMessage;
import com.nandshift.silencercore.nativeapi.win32.struct.Msg;
import com.nandshift.silencercore.nativeapi.win32.struct.NotifyIconDataW;
import com.nandshift.silencercore.nativeapi.win32.struct.WndClassExW;

import javafx.application.Platform;
import javafx.beans.value.ObservableValue;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.Region;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class WindowsSystemTray {

    private static final Logger LOGGER = LoggerFactory.getLogger(WindowsSystemTray.class);
    private static final String SP_TITLE_ICON_PATH = "/icons/SilencerCore256.ico";
    private static final String WINDOW_CLASS_NAME = "NandShiftSilencerCoreSystemTrayClass";
    private static final int NOTIFY_ICON_DATA_UID = 1;
    private static final MethodType wndProcMethodType = MethodType.methodType(long.class, MemorySegment.class,
            int.class, long.class, long.class);
    private static final FunctionDescriptor wndProcDescriptor = FunctionDescriptor.of(
            ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG,
            ValueLayout.JAVA_LONG);
    private static final String KEY_SILENCERCORE_SUPPORT_URL = "silencercore.support.url";
    private static final long BACKGROUND_ICON_RETRY_MILLIS = 2000L;

    private SystemState systemState;
    private Kernel32 kernel32;
    private User32 user32;
    private Shell32 shell32;

    private Thread trayThread;
    private volatile boolean isRunning = false;
    private final AtomicBoolean isIconAdded = new AtomicBoolean(false);
    private final AtomicBoolean isRetryWorkerRunning = new AtomicBoolean(false);

    private MemorySegment hWnd;
    private MemorySegment hIcon;
    private int taskbarCreatedMsgId = 0;

    // Context Menu
    private Stage anchorStage; // hidden
    private ContextMenu contextMenu;
    private MenuItem openDashboard;
    private MenuItem settings;
    private MenuItem resetSizePosition;
    private MenuItem checkForUpdates;
    private MenuItem help;
    private MenuItem about;
    private MenuItem exit;

    private CheckForUpdateService checkForUpdateService;

    private Runnable osShutdownCallback;

    private static final WindowsSystemTray INSTANCE = new WindowsSystemTray();

    public static WindowsSystemTray getInstance() {
        return INSTANCE;
    }

    public void setOsShutdownCallback(Runnable callback) {
        this.osShutdownCallback = callback;
    }

    public void setUp(SystemState systemState, Kernel32 kernel32, User32 user32, Shell32 shell32,
            Thread.UncaughtExceptionHandler handler) {
        LOGGER.info("Setting up Windows System Tray...");

        this.systemState = systemState;
        this.kernel32 = kernel32;
        this.user32 = user32;
        this.shell32 = shell32;
        trayThread = new Thread(this::process, "NandShift-SilencerCore-SystemTray");
        trayThread.setUncaughtExceptionHandler(handler);
        trayThread.setDaemon(false);
        setupAnchorStage();
        setupContextMenu();
        checkForUpdateService = CheckForUpdateService.getInstance();
        LOGGER.info("Windows System Tray has been set up.");
    }

    public void start() {
        LOGGER.info("Starting tray thread...");
        trayThread.start();
    }

    public void shutdown() throws Throwable {
        if (!isRunning)
            return;
        LOGGER.info("Shutting down Windows System Tray...");
        isRunning = false;
        if (hWnd != null && !MemorySegment.NULL.equals(hWnd))
            if (!user32.postMessageW(hWnd, WindowMessage.WM_CLOSE.getValue(), 0, 0)) {
                int lastError = user32.getLastError();
                LOGGER.error("PostMessageW failed with error code: {} - {}", lastError,
                        MiscHelper.getErrorMessage(lastError, kernel32));
            }
    }

    public boolean isRunning() {
        return isRunning;
    }

    private void process() {
        isRunning = true;
        isIconAdded.set(false);
        Arena arena = Arena.ofConfined();
        MemorySegment hInstance = null;
        MemorySegment lpszClassName = null;
        MemorySegment nid = null;

        try {
            LOGGER.info("Starting Windows System Tray Process...");

            // 0. Register custom window message
            registerWindowMessage(arena);

            // 1. Register Class (RegisterClassExW)
            hInstance = kernel32.getModuleHandleW(MemorySegment.NULL);
            if (hInstance == null || MemorySegment.NULL.equals(hInstance)) {
                int lastError = kernel32.getLastError();
                String message = MiscHelper.getErrorMessage(lastError, kernel32);
                LOGGER.error("GetModuleHandleW failed with error code: {} - {}", lastError, message);
                throw new WindowsSystemTrayException("GetModuleHandleW failed with error code: " + lastError + " - "
                        + message);
            }

            lpszClassName = arena.allocateFrom(WINDOW_CLASS_NAME, StandardCharsets.UTF_16LE);
            MemorySegment windowClass = createWindowClass(arena, hInstance, lpszClassName);
            if (user32.registerClassExW(windowClass) == 0) {
                int lastError = user32.getLastError();
                String message = MiscHelper.getErrorMessage(lastError, kernel32);
                LOGGER.error("RegisterClassExW failed with error code: {} - {}", lastError, message);
                throw new WindowsSystemTrayException("RegisterClassExW failed with error code: " + lastError + " - "
                        + message);
            }

            // 2. Create Window (CreateWindowExW)
            hWnd = user32.createWindowExW(
                    0,
                    lpszClassName,
                    MemorySegment.NULL,
                    0,
                    0, 0, 0, 0,
                    MemorySegment.NULL,
                    MemorySegment.NULL,
                    hInstance,
                    MemorySegment.NULL);
            if (hWnd == null || MemorySegment.NULL.equals(hWnd)) {
                int lastError = user32.getLastError();
                String message = MiscHelper.getErrorMessage(lastError, kernel32);
                LOGGER.error("CreateWindowExW failed with error code: {} - {}", lastError, message);
                throw new WindowsSystemTrayException("CreateWindowExW failed with error code: " + lastError + " - "
                        + message);
            }

            // 3. Load Tray Icon & Prepare NotifyIconDataW
            loadTrayIcon(arena);
            nid = createNotifyIconData(arena, hIcon, hWnd);

            // 4. Try adding Tray Icon now; if Taskbar is delayed (e.g., Windows post-login wizard), retry in background
            if (tryAddTrayIcon(nid, arena)) {
                isIconAdded.set(true);
                LOGGER.info("System tray icon is added.");
            } else {
                LOGGER.info("Taskbar is not ready yet. Waiting for TaskbarCreated or background retry...");
                startBackgroundIconRetry();
            }

            // 5. Start CheckForUpdateService
            if (systemState.isAdmin()) {
                LOGGER.info("Starting check for update service...");
                if (Platform.isFxApplicationThread()) {
                    checkForUpdateService.restart();
                } else {
                    Platform.runLater(() -> {
                        checkForUpdateService.restart();
                    });
                }
            }

            // 6. Allocate the MSG struct & enter Message Loop immediately
            MemorySegment msg = arena.allocate(Msg.STRUCT);

            LOGGER.info("Windows System Tray message loop is running.");
            while (isRunning && user32.getMessageW(msg, MemorySegment.NULL, 0, 0) > 0) {
                user32.translateMessage(msg);
                user32.dispatchMessageW(msg);
            }
        } catch (WindowsSystemTrayException e) {
            LOGGER.error(e.getMessage(), e);
            throw e;
        } catch (Throwable e) {
            LOGGER.error(e.getMessage(), e);
            throw new RuntimeException(e);
        } finally {
            // 7. Cleanup (Shell_NotifyIconW DELETE, DestroyWindow, UnregisterClass)
            isRunning = false;
            shell32.removeIconSilently(nid);
            user32.destroyIconSilently(hIcon);
            user32.destroyWindowSilently(hWnd);
            user32.unregisterClassWSilently(lpszClassName, hInstance);
            arena.close();
        }
    }

    private void registerWindowMessage(Arena arena) throws Throwable {
        // Register the TaskbarCreated message
        MemorySegment taskbarMsgName = arena.allocateFrom(Win32Const.WM_TASKBAR_CREATED, StandardCharsets.UTF_16LE);
        taskbarCreatedMsgId = user32.registerWindowMessageW(taskbarMsgName);
        if (taskbarCreatedMsgId == 0) {
            int lastError = user32.getLastError();
            String message = MiscHelper.getErrorMessage(lastError, kernel32);
            LOGGER.error("RegisterWindowMessageW failed with error code: {} - {}. MessageName: {}", lastError,
                    message, Win32Const.WM_TASKBAR_CREATED);
            throw new WindowsSystemTrayException(
                    "RegisterWindowMessageW failed with error code: " + lastError + " - "
                            + message + ". MessageName: " + Win32Const.WM_TASKBAR_CREATED);
        }
    }

    private void loadTrayIcon(Arena arena) throws Throwable {
        MemorySegment iconName = arena.allocateFrom(extractIconToTemp(SP_TITLE_ICON_PATH).toString(),
                StandardCharsets.UTF_16LE);
        hIcon = user32.loadImageW(MemorySegment.NULL, iconName, Win32Const.LoadImageTypes.IMAGE_ICON,
                0, 0, Win32Const.LoadImageFlags.LR_LOADFROMFILE, Win32Const.LoadImageFlags.LR_DEFAULTSIZE);
        if (hIcon == null || MemorySegment.NULL.equals(hIcon)) {
            int lastError = user32.getLastError();
            String message = MiscHelper.getErrorMessage(lastError, kernel32);
            LOGGER.error("LoadImageW failed with error code: {} - {}", lastError, message);
            throw new WindowsSystemTrayException("LoadImageW failed with error code: " + lastError + " - "
                    + message);
        }
    }

    private boolean tryAddTrayIcon(MemorySegment nid, Arena arena) {
        try {
            MemorySegment trayClassName = arena.allocateFrom("Shell_TrayWnd", StandardCharsets.UTF_16LE);
            MemorySegment trayHwnd = user32.findWindowW(trayClassName, MemorySegment.NULL);
            if (trayHwnd == null || MemorySegment.NULL.equals(trayHwnd)) {
                return false;
            }
            if (shell32.shellNotifyIconW(nid, Win32Const.ShellNotifyIconFlags.NIM_ADD)) {
                return true;
            }
            // If the icon was already registered (e.g., race with TaskbarCreated), NIM_MODIFY will succeed
            return shell32.shellNotifyIconW(nid, Win32Const.ShellNotifyIconFlags.NIM_MODIFY);
        } catch (Throwable t) {
            LOGGER.debug("tryAddTrayIcon encountered an error: {}", t.getMessage());
            return false;
        }
    }

    private void startBackgroundIconRetry() {
        if (!isRetryWorkerRunning.compareAndSet(false, true)) {
            return;
        }
        Thread retryThread = new Thread(() -> {
            try {
                while (isRunning && !isIconAdded.get()) {
                    try {
                        Thread.sleep(BACKGROUND_ICON_RETRY_MILLIS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    if (!isRunning || isIconAdded.get()) {
                        break;
                    }
                    try (Arena retryArena = Arena.ofConfined()) {
                        MemorySegment retryNid = createNotifyIconData(retryArena, hIcon, hWnd);
                        if (tryAddTrayIcon(retryNid, retryArena)) {
                            isIconAdded.set(true);
                            LOGGER.info("System tray icon added successfully after taskbar became ready.");
                            break;
                        }
                    } catch (Throwable t) {
                        LOGGER.debug("Background tray icon retry failed: {}", t.getMessage());
                    }
                }
            } finally {
                isRetryWorkerRunning.set(false);
            }
        }, "NandShift-SilencerCore-TrayRetry");
        retryThread.setDaemon(true);
        retryThread.start();
    }

    public long wndProc(MemorySegment hwnd, int uMsg, long wParam, long lParam) {
        try {
            if (taskbarCreatedMsgId != 0 && uMsg == taskbarCreatedMsgId) {
                LOGGER.info("TaskbarCreated broadcast received. Restoring system tray icon...");
                restoreTrayIcon();
                return 0;
            }

            WindowMessage msg = WindowMessage.valueOf(uMsg);
            switch (msg) {
                case WM_QUERYENDSESSION -> {
                    LOGGER.info("Windows broadcasted WM_QUERYENDSESSION. OS is shutting down.");
                    if (osShutdownCallback != null) {
                        osShutdownCallback.run();
                    }
                    Platform.runLater(Platform::exit);
                    return 1;
                }
                case WM_ENDSESSION -> {
                    if (wParam != 0) {
                        LOGGER.info("Windows broadcasted WM_ENDSESSION. Terminating JVM immediately.");
                        System.exit(0);
                    }
                    return 0;
                }
                case TRAY_ICON_MSG -> {
                    // For tray icons, the actual mouse event is packed into the lower 16 bits of lParam
                    int aMouseMessage = (int) (lParam & 0xFFFF);
                    WindowMessage mouseMessage = WindowMessage.valueOf(aMouseMessage);
                    switch (mouseMessage) {
                        case WM_LBUTTONUP -> {
                            return systemTrayLeftClickEventHandle(hwnd);
                        }
                        case WM_RBUTTONUP -> {
                            return systemTrayRightClickEventHandle(hwnd);
                        }
                        case null, default -> {
                        }
                    }
                }
                case WM_DESTROY -> {
                    LOGGER.debug("Window destroyed, posting quit message.");
                    user32.postQuitMessage(0);
                    return 0;
                }
                case null, default -> {
                }
            }

            // ALL unhandled messages MUST be passed to DefWindowProcW
            return (long) user32.defWindowProcW(hwnd, uMsg, wParam, lParam);

        } catch (Throwable t) {
            LOGGER.error("Fatal error in wndProc. Initiating emergency tray shutdown.", t);
            try {
                user32.postQuitMessage(1);
            } catch (Throwable e) {
                LOGGER.error("PostQuitMessage failed.", e);
            } finally {
                isRunning = false;
                Thread currentThread = Thread.currentThread();
                if (currentThread.getUncaughtExceptionHandler() != null) {
                    currentThread.getUncaughtExceptionHandler().uncaughtException(currentThread, t);
                }
            }
            return 0;
        }
    }

    private void restoreTrayIcon() {
        if (!isRunning || hWnd == null || MemorySegment.NULL.equals(hWnd) || hIcon == null
                || MemorySegment.NULL.equals(hIcon)) {
            LOGGER.warn("Cannot restore tray icon because tray resources are not initialized.");
            return;
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment nid = createNotifyIconData(arena, hIcon, hWnd);

            if (tryAddTrayIcon(nid, arena)) {
                isIconAdded.set(true);
                LOGGER.info("System tray icon restored successfully.");
            } else {
                isIconAdded.set(false);
                LOGGER.warn("ShellNotifyIcon (NIM_ADD) not ready on TaskbarCreated; starting background retry.");
                startBackgroundIconRetry();
            }
        } catch (Throwable e) {
            LOGGER.error("Exception thrown while restoring tray icon.", e);
            isIconAdded.set(false);
            startBackgroundIconRetry();
        }
    }

    private void updateTooltip(String newTooltip) throws Throwable {
        if (!isRunning || hWnd == null || MemorySegment.NULL.equals(hWnd)) {
            LOGGER.warn("Cannot update tooltip: System tray is not running.");
            return;
        }
        if (!isIconAdded.get()) {
            LOGGER.debug("Skipping tooltip update because tray icon is not added yet.");
            return;
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment nid = arena.allocate(NotifyIconDataW.STRUCT);

            NotifyIconDataW.VH_CB_SIZE.set(nid, 0L, (int) NotifyIconDataW.STRUCT.byteSize());
            NotifyIconDataW.VH_H_WND.set(nid, 0L, hWnd);
            NotifyIconDataW.VH_U_ID.set(nid, 0L, NOTIFY_ICON_DATA_UID); // MUST match the ID used in NIM_ADD (1)
            NotifyIconDataW.VH_U_FLAGS.set(nid, 0L, Win32Const.NotifyIconDataFlags.NIF_TIP.getValue());
            NotifyIconDataW.setSzTip(nid, newTooltip);

            if (!shell32.shellNotifyIconW(nid, Win32Const.ShellNotifyIconFlags.NIM_MODIFY)) {
                LOGGER.warn("ShellNotifyIcon (NIM_MODIFY) failed while updating tooltip; scheduling icon restore.");
                isIconAdded.set(false);
                startBackgroundIconRetry();
            }
        } catch (Throwable t) {
            LOGGER.warn("Failed to update system tray tooltip.", t);
        }
    }

    private MemorySegment createWindowClass(Arena arena, MemorySegment hInstance, MemorySegment lpszClassName)
            throws Throwable {
        MemorySegment windowClass = arena.allocate(WndClassExW.STRUCT);
        WndClassExW.VH_CB_SIZE.set(windowClass, 0L, (int) WndClassExW.STRUCT.byteSize());
        WndClassExW.VH_STYLE.set(windowClass, 0L, 0);
        WndClassExW.VH_LPFN_WND_PROC.set(windowClass, 0L, NativeLoader.upcallVirtualStub(getClass(), "wndProc",
                wndProcMethodType, this, wndProcDescriptor, arena));
        WndClassExW.VH_CB_CLS_EXTRA.set(windowClass, 0L, 0);
        WndClassExW.VH_CB_WND_EXTRA.set(windowClass, 0L, 0);
        WndClassExW.VH_H_INSTANCE.set(windowClass, 0L, hInstance);
        WndClassExW.VH_H_ICON.set(windowClass, 0L, MemorySegment.NULL);
        WndClassExW.VH_H_CURSOR.set(windowClass, 0L, MemorySegment.NULL);
        WndClassExW.VH_HBR_BACKGROUND.set(windowClass, 0L, MemorySegment.NULL);
        WndClassExW.VH_LPSZ_MENU_NAME.set(windowClass, 0L, MemorySegment.NULL);
        WndClassExW.VH_LPSZ_CLASS_NAME.set(windowClass, 0L, lpszClassName);
        WndClassExW.VH_H_ICON_SM.set(windowClass, 0L, MemorySegment.NULL);

        return windowClass;
    }

    private MemorySegment createNotifyIconData(Arena arena, MemorySegment hIcon, MemorySegment hWnd) {
        MemorySegment nid = arena.allocate(NotifyIconDataW.STRUCT);
        NotifyIconDataW.VH_CB_SIZE.set(nid, 0L, (int) NotifyIconDataW.STRUCT.byteSize());
        NotifyIconDataW.VH_H_WND.set(nid, 0L, hWnd);
        NotifyIconDataW.VH_U_ID.set(nid, 0L, NOTIFY_ICON_DATA_UID);
        NotifyIconDataW.VH_U_FLAGS.set(nid, 0L, Win32Const.NotifyIconDataFlags.NIF_ICON.getValue() |
                Win32Const.NotifyIconDataFlags.NIF_TIP.getValue() |
                Win32Const.NotifyIconDataFlags.NIF_MESSAGE.getValue());
        NotifyIconDataW.VH_U_CALLBACK_MESSAGE.set(nid, 0L, Win32Const.WindowMessage.TRAY_ICON_MSG.getValue());
        NotifyIconDataW.VH_H_ICON.set(nid, 0L, hIcon);
        ResourceBundle resourceBundle = ResourceBundle.getBundle(SilencerCore.MESSAGE_BUNDLE,
                ConfigManager.getInstance().getLocale());
        NotifyIconDataW.setSzTip(nid, resourceBundle.getString("app.title"));

        return nid;
    }

    private Path extractIconToTemp(String resourcePath) throws Exception {
        try (InputStream is = WindowsSystemTray.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("Icon not found in JAR: " + resourcePath);
            }

            // Create a temporary file in the Windows %TEMP% directory
            Path tempIco = Files.createTempFile("silencer_pro_tray", ".ico");

            // Tell Java to delete it when the app exits
            tempIco.toFile().deleteOnExit();

            // Copy the bytes from the JAR to the hard drive
            Files.copy(is, tempIco, StandardCopyOption.REPLACE_EXISTING);

            return tempIco.toAbsolutePath();
        }
    }

    public void updateTextByLocale() throws Throwable {
        Locale locale = ConfigManager.getInstance().getLocale();
        ResourceBundle resourceBundle = ResourceBundle.getBundle(SilencerCore.MESSAGE_BUNDLE, locale);
        updateTooltip(resourceBundle.getString("app.title"));
        openDashboard.setText(resourceBundle.getString("ctxmenu.opendashboard"));
        settings.setText(resourceBundle.getString("ctxmenu.settings"));
        resetSizePosition.setText(resourceBundle.getString("ctxmenu.resetsizeposition"));
        checkForUpdates.setText(resourceBundle.getString("ctxmenu.checkforupdates"));
        help.setText(resourceBundle.getString("ctxmenu.help"));
        about.setText(resourceBundle.getString("ctxmenu.about"));
        exit.setText(resourceBundle.getString("ctxmenu.exit"));
    }

    private void setupAnchorStage() {
        anchorStage = new Stage();
        anchorStage.initStyle(StageStyle.UTILITY);
        anchorStage.setOpacity(0);
        anchorStage.setWidth(1);
        anchorStage.setHeight(1);
        anchorStage.setScene(new Scene(new Region(), 1, 1));
        anchorStage.focusedProperty().addListener(this::focusChangeListener);
    }

    private void setupContextMenu() {
        Locale locale = ConfigManager.getInstance().getLocale();
        ResourceBundle resourceBundle = ResourceBundle.getBundle(SilencerCore.MESSAGE_BUNDLE, locale);
        contextMenu = new ContextMenu();

        openDashboard = createItem(resourceBundle.getString("ctxmenu.opendashboard"), "fltral-apps-24",
                null, this::openDashboardEventHandle);
        settings = createItem(resourceBundle.getString("ctxmenu.settings"), "fltrmz-settings-24",
                null, this::settingsEventHandle);
        resetSizePosition = createItem(resourceBundle.getString("ctxmenu.resetsizeposition"), "fltrmz-window-20",
                null, this::resetWindowSizeAndPosition);
        checkForUpdates = createItem(resourceBundle.getString("ctxmenu.checkforupdates"),
                "fltral-arrow-clockwise-24",
                null, this::checkForUpdatesEventHandle);
        if (!systemState.isAdmin()) {
            checkForUpdates.setDisable(true);
        }
        help = createItem(resourceBundle.getString("ctxmenu.help"), "fltrmz-question-circle-24",
                null, this::helpEventHandle);
        about = createItem(resourceBundle.getString("ctxmenu.about"), "fltfmz-person-board-24",
                null, this::aboutEventHandle);
        exit = createItem(resourceBundle.getString("ctxmenu.exit"), "fltral-dismiss-24",
                null, this::exitEventHandle);

        contextMenu.getItems().addAll(
                openDashboard,
                new SeparatorMenuItem(),
                settings,
                resetSizePosition,
                checkForUpdates,
                new SeparatorMenuItem(),
                help,
                about,
                new SeparatorMenuItem(),
                exit);
    }

    private MenuItem createItem(String text, String iconCode, KeyCombination accelerator,
            EventHandler<ActionEvent> eventHandler) {
        var item = new MenuItem(text);
        if (iconCode != null) {
            item.setGraphic(new FontIcon(iconCode));
        }
        if (accelerator != null) {
            item.setAccelerator(accelerator);
        }
        if (eventHandler != null) {
            item.setOnAction(eventHandler);
        }
        return item;
    }

    private int systemTrayLeftClickEventHandle(MemorySegment hwnd) throws Throwable {
        LOGGER.debug("System Tray is left-clicked.");
        user32.setForegroundWindow(hwnd);
        WindowManager.getInstance().showDashboard(true);
        return 0;
    }

    private int systemTrayRightClickEventHandle(MemorySegment hwnd) throws Throwable {
        LOGGER.debug("System Tray is right-clicked.");
        // Fix the sticky menu bug by forcing foreground focus
        user32.setForegroundWindow(hwnd);

        Platform.runLater(() -> {
            if (contextMenu.isShowing()) {
                anchorStage.hide();
            } else {
                // Note: java.awt.event.MouseEvent.getXOnScreen does not cover screen scaling.
                Robot robot = new Robot();
                double fxX = robot.getMouseX();
                double fxY = robot.getMouseY();

                anchorStage.setX(fxX);
                anchorStage.setY(fxY);
                anchorStage.show();
                anchorStage.requestFocus();
                contextMenu.show(anchorStage, fxX, fxY);
            }
        });

        return 0;
    }

    private void focusChangeListener(ObservableValue<? extends Boolean> observable, Boolean wasFocused,
            Boolean isFocused) {
        LOGGER.debug("focusChangeListener is called");
        if (Boolean.FALSE.equals(isFocused)) {
            anchorStage.hide();
        }
    }

    private void openDashboardEventHandle(ActionEvent event) {
        LOGGER.debug("Tray: Open Dashboard clicked");
        WindowManager.getInstance().showDashboard(true);
    }

    private void checkForUpdatesEventHandle(ActionEvent event) {
        LOGGER.debug("User manually triggered update check.");
        Platform.runLater(() -> anchorStage.hide());
        checkForUpdateService.startImmediately();
    }

    private void settingsEventHandle(ActionEvent event) {
        LOGGER.debug("Tray: Settings clicked");
        WindowManager.getInstance().showSettingsAndGoToGeneral(true);
    }

    private void resetWindowSizeAndPosition(ActionEvent event) {
        LOGGER.debug("Tray: reset window size and position clicked");
        WindowManager.getInstance().resetWindowSizeAndPosition();
    }

    private void helpEventHandle(ActionEvent event) {
        LOGGER.debug("Tray: Help clicked");
        Platform.runLater(() -> anchorStage.hide());
        ResourceBundle properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
        openBrowserLink(properties.getString(KEY_SILENCERCORE_SUPPORT_URL));
    }

    private void aboutEventHandle(ActionEvent event) {
        LOGGER.debug("Tray: About clicked");
        WindowManager.getInstance().showDashboardAndGoToAbout(true);
    }

    private void exitEventHandle(ActionEvent event) {
        LOGGER.debug("Tray: Exit clicked");
        Platform.runLater(() -> {
            anchorStage.hide();
            Platform.exit();
        });
    }

    public void hideAnchorStage() {
        if (anchorStage != null)
            anchorStage.hide();
    }

    public void showNotification(String message, Win32Const.NotifyIconDataInfoFlags infoFlags) {
        if (!isRunning)
            return;

        try (Arena arena = Arena.ofConfined()) {

            ResourceBundle resourceBundle = ResourceBundle.getBundle(SilencerCore.MESSAGE_BUNDLE,
                    ConfigManager.getInstance().getLocale());

            MemorySegment nid = arena.allocate(NotifyIconDataW.STRUCT);
            nid.fill((byte) 0);
            NotifyIconDataW.VH_CB_SIZE.set(nid, 0L, (int) NotifyIconDataW.STRUCT.byteSize());

            // Bind it to your existing Tray Icon
            NotifyIconDataW.VH_H_WND.set(nid, 0L, hWnd);
            NotifyIconDataW.VH_U_ID.set(nid, 0L, NOTIFY_ICON_DATA_UID);

            NotifyIconDataW.VH_U_FLAGS.set(nid, 0L, Win32Const.NotifyIconDataFlags.NIF_INFO.getValue());

            NotifyIconDataW.setSzInfoTitle(nid, resourceBundle.getString("app.title"));
            NotifyIconDataW.setSzInfo(nid, message);

            NotifyIconDataW.VH_DW_INFO_FLAGS.set(nid, 0L, infoFlags.getValue());

            boolean success = shell32.shellNotifyIconW(nid, Win32Const.ShellNotifyIconFlags.NIM_MODIFY);

            if (!success) {
                LOGGER.error("ShellNotifyIcon (NIM_MODIFY) failed.");
            } else {
                LOGGER.info("System tray notification displayed: {}", message);
            }
        } catch (Throwable e) {
            LOGGER.error("Exception while trying to show system tray notification", e);
        }
    }

    private void openBrowserLink(String url) {
        try {
            Desktop.getDesktop().browse(new URI(url));
        } catch (Exception e) {
            ResourceBundle resources = ResourceBundle.getBundle(SilencerCore.MESSAGE_BUNDLE,
                    ConfigManager.getInstance().getLocale());
            LOGGER.error("Failed to open link in browser: " + url, e);
            showNotification(resources.getString("maindashboard.bottombar.statuslabel.openbrowser.failed.text"),
                    Win32Const.NotifyIconDataInfoFlags.NIIF_ERROR);
        }
    }
}
