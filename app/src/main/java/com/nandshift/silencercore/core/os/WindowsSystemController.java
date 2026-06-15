/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core.os;

import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.core.ConfigManager;
import com.nandshift.silencercore.core.ProcessAssetFetcher;
import com.nandshift.silencercore.core.ProcessManager;
import com.nandshift.silencercore.core.TelemetryBlocker;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.models.ErrorCode;
import com.nandshift.silencercore.models.ProcessAsset;
import com.nandshift.silencercore.models.ProcessCompositeKey;
import com.nandshift.silencercore.models.ProcessInfo;
import com.nandshift.silencercore.models.ResultSet;
import com.nandshift.silencercore.ui.WindowManager;

/**
 * Implementation of SystemController.
 * The facade/orchestration of domain logic.
 * However exceptionally it has the reference of WindowManager to show a user an error message.
 * 
 * @see SystemControllerLocator#getController()
 */
public class WindowsSystemController implements SystemController {
    private static final Logger LOGGER = LoggerFactory.getLogger(WindowsSystemController.class);

    private ProcessManager processManager;
    private ProcessAssetFetcher assetFetcher;
    private TelemetryBlocker telemetryBlocker;

    // Single-Threaded I/O Queue for state persistence
    private final ExecutorService ioQueue = Executors.newSingleThreadExecutor();
    private final AtomicBoolean isSaveQueued = new AtomicBoolean(false);
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final long RETRY_BASE_DELAY_MS = 1000;

    private static final WindowsSystemController INSTANCE = new WindowsSystemController();

    static WindowsSystemController getInstance() {
        if (INSTANCE.processManager == null)
            throw new IllegalStateException("WindowsSystemController is not initialized.");
        return INSTANCE;
    }

    private WindowsSystemController() {
    }

    public static void initialize(ProcessManager processManager, TelemetryBlocker telemetryBlocker,
            ProcessAssetFetcher assetFetcher) throws InitializeException {
        try {
            LOGGER.info("Initializing WindowsSystemController");

            INSTANCE.processManager = processManager;
            INSTANCE.telemetryBlocker = telemetryBlocker;
            INSTANCE.assetFetcher = assetFetcher;

            LOGGER.info("WindowsSystemController initialized.");
        } catch (Throwable e) {
            throw new InitializeException(WindowsSystemController.class.getName(), e);
        }
    }

    @Override
    public List<ProcessInfo> getActiveProcesses() throws Throwable {
        if (processManager.refreshProcessList()) {
            requestStateSave();
        }
        return processManager.getCurrentProcessList();
    }

    @Override
    public ErrorCode suspendProcess(int pid) throws Throwable {
        LOGGER.info("suspending process: {}", pid);
        processManager.refreshProcessList();
        ErrorCode result = processManager.suspendProcess(pid);
        LOGGER.info("suspension result: {}", result == null ? "success" : result.toString());
        if (result != null) {
            LOGGER.error("Failed to suspend the process. {}", processManager.getProcessInfo(pid));
        }
        processManager.refreshProcessList();
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("ProcessInfo after suspension: {}", processManager.getProcessInfo(pid));
        }
        requestStateSave();
        return result;
    }

    @Override
    public ErrorCode resumeProcess(int pid) throws Throwable {
        LOGGER.info("resuming process: {}", pid);
        processManager.refreshProcessList();
        ErrorCode result = processManager.resumeProcess(pid);
        LOGGER.info("resumption result: {}", result == null ? "success" : result.toString());
        if (result != null) {
            LOGGER.error("Failed to resume the process. {}", processManager.getProcessInfo(pid));
        }
        processManager.refreshProcessList();
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("ProcessInfo after resumption: {}", processManager.getProcessInfo(pid));
        }
        requestStateSave();
        return result;
    }

    @Override
    public ResultSet<Integer, ErrorCode> panicResumeAll() throws Throwable {
        LOGGER.info("resuming all processes");
        processManager.refreshProcessList();
        ResultSet<Integer, ErrorCode> result = processManager.panicResumeAll(false);
        LOGGER.info("batch resumption result: {}", result);
        processManager.refreshProcessList();
        requestStateSave();
        return result;
    }

    @Override
    public ResultSet<Integer, ErrorCode> resumeProcessesForCleanup() throws Throwable {
        LOGGER.info("resuming all processes for cleanup");
        processManager.refreshProcessList();
        ResultSet<Integer, ErrorCode> result = processManager.panicResumeAll(true);
        LOGGER.info("batch resumption result: {}", result);
        processManager.refreshProcessList();
        processManager.persistRuntimeState();
        return result;
    }

    @Override
    public ResultSet<Integer, ErrorCode> suspendTargetProcesses() throws Throwable {
        LOGGER.info("suspending target processes");
        processManager.refreshProcessList();
        ResultSet<Integer, ErrorCode> result = processManager.suspendTargetProcesses();
        LOGGER.info("batch suspension result: {}", result);
        processManager.refreshProcessList();
        requestStateSave();
        return result;
    }

    @Override
    public int getReclaimedRAMSize() {
        return processManager.getReclaimedRAMSize();
    }

    @Override
    public int getNumOfSilencedProcesses() {
        return processManager.getNumOfSilencedProcesses();
    }

    @Override
    public ProcessAsset fetchProcessAsset(ProcessCompositeKey compositeKey, String fallbackExeName) throws Throwable {
        return assetFetcher.fetchAssets(compositeKey, fallbackExeName);
    }

    @Override
    public int getPotentialRamDropSize() {
        return processManager.getPotentialRamDropSize();
    }

    @Override
    public boolean isTelemetryBlocked() throws Throwable {
        return telemetryBlocker.isTelemetryBlocked();
    }

    @Override
    public boolean setTelemetryBlocked(boolean block) throws Throwable {
        LOGGER.info("setting telemetry blocking: {}", block);
        return telemetryBlocker.blockTelemetry(block);
    }

    private void requestStateSave() {
        // If a save is already queued and waiting to run, we ignore this request.
        // When the queued save finally runs, it will read the LATEST state from memory anyway.
        if (isSaveQueued.compareAndSet(false, true)) {
            ioQueue.submit(() -> {
                try {
                    executeSaveWithRetry();
                } finally {
                    // Open the gate for new save requests only AFTER this entire process finishes
                    isSaveQueued.set(false);
                }
            });
        }
    }

    private void executeSaveWithRetry() {
        boolean success = false;

        for (int retryAttempt = 0; retryAttempt <= MAX_RETRY_ATTEMPTS; retryAttempt++) {
            
            if (processManager.persistRuntimeState()) {
                success = true;
                if (retryAttempt >= 1) {
                    LOGGER.info("State save succeeded on retry attempt {}.", retryAttempt);
                }
                break;
            }

            if (retryAttempt < MAX_RETRY_ATTEMPTS) {
                LOGGER.warn("State save failed. Retrying in {}ms...", RETRY_BASE_DELAY_MS * (retryAttempt + 1));
                try {
                    Thread.sleep(RETRY_BASE_DELAY_MS * (retryAttempt + 1));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }

        if (!success) {
            LOGGER.error("All {} state save retry attempts failed. Disk may be locked, full or broken.", MAX_RETRY_ATTEMPTS);
            notifyStateSaveFailure(); 
        }
    }

    private void notifyStateSaveFailure() {
        try {
            ResourceBundle resources = ResourceBundle.getBundle(SilencerCore.MESSAGE_BUNDLE,
                    ConfigManager.getInstance().getLocale());
            String message = resources.getString("maindashboard.bottombar.statuslabel.savestate.error.text");

            if (WindowManager.getInstance().isDashboardDisplayed()) {
                WindowManager.getInstance().showStatusMessageOnDashboard(message, true);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to push state save warning to UI.", e);
        }
    }

    public void dispose() {
        LOGGER.info("Shutting down I/O Queue...");
        
        ioQueue.shutdown(); 
        
        try {
            if (!ioQueue.awaitTermination(7, TimeUnit.SECONDS)) {
                LOGGER.warn("I/O Queue did not finish pending saves in time. Forcing shutdown.");
                ioQueue.shutdownNow(); 
            }
        } catch (InterruptedException e) {
            LOGGER.error("I/O Queue shutdown was interrupted.", e);
            ioQueue.shutdownNow();
            Thread.currentThread().interrupt();
        }
        
        LOGGER.info("I/O Queue shutdown complete.");
    }
}
