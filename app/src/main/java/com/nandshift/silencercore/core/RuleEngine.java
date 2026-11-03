/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.models.ActiveRules;
import com.nandshift.silencercore.models.InitialLocalRulesResult;
import com.nandshift.silencercore.models.OSStructSize;
import com.nandshift.silencercore.models.ProcessInfo;
import com.nandshift.silencercore.models.ProcessRule;
import com.nandshift.silencercore.models.RegistryRule;
import com.nandshift.silencercore.models.TelemetryTask;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.SpNative;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;
import com.nandshift.silencercore.nativeapi.win32.struct.Processentry32W;

/**
 * Segregates a process based on active rules. 
 * 
 */
public class RuleEngine {
    private static final Logger LOGGER = LoggerFactory.getLogger(RuleEngine.class);
    private static final String STRUCT_NAME = "SYSTEM_PROCESS_INFO_FULL";

    private LicenseService licenseService;
    private DefinitionUpdater definitionUpdater;
    private SystemState systemState;
    private TelemetryBlocker telemetryBlocker;
    private SpNative spNative;
    private Kernel32 kernel32;

    private int currentPid;
    private String exeNameOfCurrentProcess;
    private int ppidOfCurrentProcess = -1;
    private volatile int versionNumber;
    private volatile OSStructSize osStructSize;
    private volatile Map<String, String> vbsZeroThreadProcesses;
    private volatile List<RegistryRule> registryRules;
    private volatile List<TelemetryTask> telemetryTasks;
    private volatile Map<String, String> criticalProcesses;
    private volatile Map<String, String> telemetryProcesses;

    /**
     * This is an exception. Do not use this method for the reference of this inscance.
     */
    public static RuleEngine getInstanceForTelemetryBlocker() {
        return INSTANCE;
    }

    private static final RuleEngine INSTANCE = new RuleEngine();

    public static RuleEngine getInstance() {
        if (INSTANCE.licenseService == null) {
            throw new IllegalStateException("RuleEngine is not initialized yet.");
        }
        return INSTANCE;
    }

    private RuleEngine() {
    }

    public static void initialize(LicenseService licenseService, DefinitionUpdater definitionUpdater, 
            SystemState systemState, TelemetryBlocker telemetryBlocker, SpNative spNative,
            Kernel32 kernel32) throws InitializeException {
        try {
            LOGGER.info("Initializing RuleEngine...");
            INSTANCE.licenseService = licenseService;
            INSTANCE.definitionUpdater = definitionUpdater;
            INSTANCE.systemState = systemState;
            INSTANCE.telemetryBlocker = telemetryBlocker;
            INSTANCE.spNative = spNative;
            INSTANCE.kernel32 = kernel32;

            InitialLocalRulesResult localResult = INSTANCE.definitionUpdater.loadInitialLocalRules();
            ActiveRules initialRules = localResult.rules();
            if (initialRules == null || DefinitionUpdater.VERSION_ERROR.equals(initialRules.version)) {
                throw new InitializeException(RuleEngine.class.getName(), "Could not set valid rules.");
            }
            INSTANCE.applyRulesInternal(initialRules);
            LOGGER.info("RuleEngine has loaded initial local rule definitions. Rule version: {}",
                    INSTANCE.versionNumber);

            if (!INSTANCE.initNativeEngine()) {
                throw new InitializeException(RuleEngine.class.getName(), "initNativeEngine failed.");
            }
            if (!INSTANCE.setCurrentProcessData()) {
                throw new InitializeException(RuleEngine.class.getName(), "setCurrentProcessData failed.");
            }
            LOGGER.info("RuleEngine initialized.");
        } catch (Throwable e) {
            throw new InitializeException(RuleEngine.class.getName(), e);
        }
    }

    private void applyRulesInternal(ActiveRules rules) {
        this.versionNumber = MiscHelper.extractNumber(rules.version);
        this.osStructSize = rules.osStructSize;
        this.vbsZeroThreadProcesses = rules.vbsZeroThreadProcesses;
        this.registryRules = rules.registryRules;
        this.telemetryTasks = rules.telemetryTasks;
        this.criticalProcesses = rules.criticalProcesses;
        this.telemetryProcesses = rules.telemetryProcesses;
    }

    private boolean initNativeEngine() {
        LOGGER.info("Initializing native engine...");
        if (osStructSize == null || !STRUCT_NAME.equals(osStructSize.structName())) {
            LOGGER.error("Could not get OS Struct Size. Struct Name: " + STRUCT_NAME);
            return false;
        }
        try {
            spNative.initNativeEngine(osStructSize.bytes());
        } catch (Throwable e) {
            LOGGER.error("Failed to initialize native engine.", e);
            return false;
        }
        return true;
    }

    private boolean setCurrentProcessData() {
        MemorySegment snapshot = null;
        Arena arena = Arena.ofConfined();
        try {
            currentPid = kernel32.getCurrentProcessId();
            if (currentPid <= 0)
                return false;
            else
                LOGGER.info("Current PID: {}", currentPid);
            snapshot = kernel32
                    .createToolHelp32Snapshot(Win32Const.CreateToolHelp32SnapshotFlags.TH32CS_SNAPPROCESS, 0);
            if (MemorySegment.NULL.equals(snapshot)) {
                int lastError = kernel32.getLastError();
                LOGGER.error("CreateToolHelp32Snapshot failed. error code: {} - {}", lastError,
                        MiscHelper.getErrorMessage(lastError, kernel32));
                return false;
            }
            MemorySegment pe32 = arena.allocate(Processentry32W.STRUCT);
            pe32.fill((byte) 0);
            Processentry32W.VH_DW_SIZE.set(pe32, 0L, (int) Processentry32W.STRUCT.byteSize());
            if (kernel32.process32FirstW(snapshot, pe32)) {
                do {
                    int processId = (int) Processentry32W.VH_TH32PROCESS_ID.get(pe32, 0L);
                    if (processId == currentPid) {
                        ppidOfCurrentProcess = (int) Processentry32W.VH_TH32PARENT_PROCESS_ID.get(pe32, 0L);
                        exeNameOfCurrentProcess = Processentry32W.getSzExeFile(pe32);
                        LOGGER.info("PPID of current process: {}", ppidOfCurrentProcess);
                        LOGGER.info("EXE name of current process: {}", exeNameOfCurrentProcess);
                        return true;
                    }
                } while (kernel32.process32NextW(snapshot, pe32));
            }
            LOGGER.warn("Could not find my own process in the snapshot. pid: {}", currentPid);
            return false;
        } catch (Throwable e) {
            LOGGER.error("setCurrentProcessData failed.", e);
            return false;
        } finally {
            kernel32.closeHandleSilently(snapshot);
            arena.close();
        }
    }

    public void determineRule(ProcessInfo processInfo) {
        ConfigManager configManager = ConfigManager.getInstance();

        // 1. OS Core (Never inherited by children)
        if (processInfo.isCritical()) {
            processInfo.setRule(ProcessRule.CRITICAL);
            return;
        }

        boolean isTelemetry = telemetryProcesses.containsKey(processInfo.getExeName());
        
        // 2. Hardware / Services (Inherited by children to protect Session 1 tray icons like NVIDIA/Logitech)
        // But telemetry is excluded.
        if (!isTelemetry && (processInfo.getSessionId() == 0 || processInfo.isParentSessionZero())) {
            processInfo.setRule(ProcessRule.FIXED_SAFE);
            return;
        }

        // Protect myself
        if (processInfo.getPid() == currentPid) {
            processInfo.setRule(ProcessRule.FIXED_SAFE);
            return;
        }
        // Protect my parent
        if (processInfo.getPid() == ppidOfCurrentProcess && processInfo.getExeName().equalsIgnoreCase(exeNameOfCurrentProcess)) {
            processInfo.setRule(ProcessRule.FIXED_SAFE);
            return;
        }

        boolean isCustomSafe = configManager.getCustomSafeListMap().containsKey(processInfo.getExeName());
        boolean isTarget = configManager.getTargetListMap().containsKey(processInfo.getExeName());

        // 3. User's Custom Apps
        if (isCustomSafe) {
            if (isTelemetry)
                processInfo.setRule(ProcessRule.TELEMETRY_SAFE);
            else
                processInfo.setRule(ProcessRule.CUSTOM_SAFE);
            return;
        }
        // Handle downstream child process protection separately
        if (processInfo.isParentCustomSafe()) {
            processInfo.setRule(ProcessRule.INHERITED_SAFE);
            return;
        }

        // 4. User's Target Apps
        if (isTarget) {
            if (isTelemetry)
                processInfo.setRule(ProcessRule.TELEMETRY_TARGET);
            else
                processInfo.setRule(ProcessRule.TARGET);
            return;
        }

        // 5. Telemetry
        if (isTelemetry) {
            processInfo.setRule(ProcessRule.TELEMETRY);
            return;
        }

        // 6. Everything else 
        processInfo.setRule(ProcessRule.BLANK);

    }

    public boolean isCustomSafe(ProcessInfo processInfo) {
        if (processInfo == null) {
            return false;
        }
        return ConfigManager.getInstance().getCustomSafeListMap().containsKey(processInfo.getExeName());
    }

    public boolean isCriticalProcess(String exeName) {
        return criticalProcesses.containsKey(exeName);
    }

    public synchronized void updateActiveRules(ActiveRules newRules) {
        if (!systemState.isAdmin() || newRules == null || DefinitionUpdater.VERSION_ERROR.equals(newRules.version)) {
            return;
        }
        boolean wasTelemetryBlocked = false;
        try {
            wasTelemetryBlocked = telemetryBlocker.isTelemetryBlocked();
            telemetryBlocker.blockTelemetry(false);
        } catch (Throwable e) {
            LOGGER.error("Failed to clean up previous telemetry rules before rule update.", e);
        }

        applyRulesInternal(newRules);

        if (wasTelemetryBlocked) {
            try {
                telemetryBlocker.blockTelemetry(true);
            } catch (Throwable e) {
                LOGGER.error("Failed to re-apply telemetry rules after rule update.", e);
            }
        }
        LOGGER.info("RuleEngine hot-swapped to new definition version: {}", newRules.version);
    }

    public int getActiveRuleVersion() {
        return versionNumber;
    }

    public List<RegistryRule> getRegistryRules() {
        return registryRules;
    }

    public List<TelemetryTask> getTelemetryTasks() {
        return telemetryTasks;
    }

    public boolean isVbsZeroThreadProcess(String exeName) {
        return vbsZeroThreadProcesses.containsKey(exeName);
    }

    public Map<String, String> getCriticalProcesses() {
        return Collections.unmodifiableMap(criticalProcesses);
    }
    
    public Map<String, String> getTelemetryProcesses() {
        return Collections.unmodifiableMap(telemetryProcesses);
    }
}
