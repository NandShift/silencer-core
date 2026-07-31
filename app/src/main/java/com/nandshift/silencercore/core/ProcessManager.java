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
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.exceptions.CheckProcessSuspendCountException;
import com.nandshift.silencercore.exceptions.GetProcessTimesException;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.models.ErrorCode;
import com.nandshift.silencercore.models.ProcessCompositeKey;
import com.nandshift.silencercore.models.ProcessInfo;
import com.nandshift.silencercore.models.ProcessRule;
import com.nandshift.silencercore.models.ProcessState;
import com.nandshift.silencercore.models.ResultSet;
import com.nandshift.silencercore.models.json.OwnedProcessDto;
import com.nandshift.silencercore.models.json.RamBaselineDto;
import com.nandshift.silencercore.models.json.RuntimeStateDto;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Ntdll;
import com.nandshift.silencercore.nativeapi.win32.SpNative;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;
import com.nandshift.silencercore.nativeapi.win32.struct.FileTime;
import com.nandshift.silencercore.nativeapi.win32.struct.ProcessTransferData;
import com.squareup.moshi.JsonAdapter;
import com.squareup.moshi.Moshi;

/**
 * Domain logic of process management. 
 * 
 */
public class ProcessManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessManager.class);
    private static final String KEY_STATE_FILENAME = "state.filename";

    private JsonAdapter<RuntimeStateDto> jsonAdapter;
    private ConfigManager configManager;
    private RuleEngine ruleEngine;
    private Kernel32 kernel32;
    private Ntdll ntdll;
    private SpNative spNative;
    private ResourceBundle properties;

    private final Map<Integer, ProcessInfo> currentProcessMap = Collections.synchronizedMap(new LinkedHashMap<>());
    // Store baseline for Reclaimed RAM Calculation
    private final Map<ProcessCompositeKey, Long> preSuspendRamMap = new ConcurrentHashMap<>();
    // Store cpu time for processes suspended by Silencer Core 
    private final Map<ProcessCompositeKey, ProcessState> silencedByUs = new ConcurrentHashMap<>();

    private long previousTotalSystemTime = -1l;
    // Store cpu time for cpu percantage calculation
    private final Map<ProcessCompositeKey, Long> cpuTimeMap = new ConcurrentHashMap<>();

    private static final ProcessManager INSTANCE = new ProcessManager();

    private ProcessManager() {
    }

    public static ProcessManager getInstance() {
        if (INSTANCE.jsonAdapter == null) {
            throw new IllegalStateException("ProcessManager is not initialized yet.");
        }
        return INSTANCE;
    }

    @SuppressWarnings("null")
    public static void initialize(ConfigManager configManager, RuleEngine ruleEngine, Kernel32 kernel32, Ntdll ntdll,
            SpNative spNative) throws InitializeException {
        try {
            LOGGER.info("Initializing ProcessManager...");
            Moshi moshi = new Moshi.Builder().build();
            INSTANCE.jsonAdapter = moshi.adapter(RuntimeStateDto.class);
            INSTANCE.configManager = configManager;
            INSTANCE.ruleEngine = ruleEngine;
            INSTANCE.kernel32 = kernel32;
            INSTANCE.ntdll = ntdll;
            INSTANCE.spNative = spNative;
            INSTANCE.properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
            INSTANCE.loadRuntimeState();
            LOGGER.info("ProcessManager initialized.");
        } catch (Throwable e) {
            throw new InitializeException(ProcessManager.class.getName(), e);
        }
    }

    public synchronized boolean refreshProcessList() throws Throwable {
        LOGGER.debug("entering refreshProcessList");
        int maxCapacity = configManager.getMaxCapacityOfProcessList();
        boolean persistState = false;
        try (Arena arena = Arena.ofConfined()) {
            long totalBytes = ProcessTransferData.STRUCT.byteSize() * maxCapacity;
            MemorySegment buffer = arena.allocate(totalBytes);
            buffer.fill((byte) 0);

            int count = spNative.fetchAllProcessData(buffer, maxCapacity);
            if (count == maxCapacity) {
                maxCapacity = configManager.increaseMaxCapacityOfProcessList();
                buffer.fill((byte) 0);
                count = spNative.fetchAllProcessData(buffer, maxCapacity);
            }

            long currentTotalSystemTime = getTotalSystemTime();
            long deltaSystemTime = 0l;
            if (previousTotalSystemTime > 0 && currentTotalSystemTime > 0)
                deltaSystemTime = currentTotalSystemTime - previousTotalSystemTime;

            List<Integer> alivePids = new ArrayList<>();
            List<ProcessCompositeKey> aliveKeys = new ArrayList<>();

            for (int i = 0; i < count; i++) {
                int pid = (int) ProcessTransferData.VH_PID.get(buffer, 0L, i);
                int ppid = (int) ProcessTransferData.VH_PARENT_PID.get(buffer, 0L, i);
                int suspendStatus = (int) ProcessTransferData.VH_SUSPEND_STATUS.get(buffer, 0L, i);
                int numOfThreads = (int) ProcessTransferData.VH_NUM_OF_THREADS.get(buffer, 0L, i);
                int sessionId = (int) ProcessTransferData.VH_SESSION_ID.get(buffer, 0L, i);
                long memoryBytes = (long) ProcessTransferData.VH_MEMORY_BYTES.get(buffer, 0L, i);
                long createTime = (long) ProcessTransferData.VH_CREATE_TIME.get(buffer, 0L, i);
                long cpuTime = (long) ProcessTransferData.VH_CPU_TIME.get(buffer, 0L, i);
                String exeName = ProcessTransferData.getExeName(buffer, count, i);

                boolean isSuspended = false;
                if (ruleEngine.isVbsZeroThreadProcess(exeName)) {
                    isSuspended = false; // overwrites suspended status
                } else if (numOfThreads == 0) {
                    // exclude zombie processes
                    continue;
                } else {
                    if (suspendStatus == 1) {
                        isSuspended = true; // Normal application, fast path
                    } else if (suspendStatus == 2) {
                        // Edge case application (e.g., msedge.exe), deep verify
                        LOGGER.debug(
                                "suspendStatus is 2 for PID ({}) ProcessName ({}). So invoking checkProcessSuspendCount...",
                                pid, exeName);
                        isSuspended = checkProcessSuspendCount(pid);
                        LOGGER.debug("checkProcessSuspendCount returned {} for PID ({}) ProcessName ({})", isSuspended,
                                pid, exeName);
                    }
                    // If suspendStatus is zero, then isSuspended = false.
                }

                ProcessInfo info = new ProcessInfo(pid, ppid, isSuspended, numOfThreads, sessionId,
                        memoryBytes, createTime, cpuTime, exeName);
                info.setCritical(ruleEngine.isCriticalProcess(exeName));

                alivePids.add(pid);
                aliveKeys.add(info.getCompositeKey());

                // Track the RAM exactly when it transitions from Running -> Suspended
                ProcessInfo prevInfo = currentProcessMap.get(pid);

                if (prevInfo != null) {
                    if (!prevInfo.isSuspended() && info.isSuspended()) {
                        preSuspendRamMap.put(info.getCompositeKey(), prevInfo.getMemoryBytes());
                    } else if (prevInfo.isSuspended() && !info.isSuspended()) {
                        if (!checkProcessSuspendCount(info.getPid())) {
                            silencedByUs.remove(info.getCompositeKey());
                            preSuspendRamMap.remove(info.getCompositeKey());
                        }
                    }
                    // Check for Stolen Credit
                    if (info.isSuspended() && silencedByUs.containsKey(info.getCompositeKey())) {
                        Long lockedCpuTime = silencedByUs.get(info.getCompositeKey()).getCpuTime();

                        // If the process consumed CPU cycles while we thought it was frozen
                        // It means an external tool resumed it and re-suspended it
                        if (lockedCpuTime != null && info.getCpuTime() > lockedCpuTime) {
                            LOGGER.warn("External intervention detected for PID: {}", pid);
                            silencedByUs.remove(info.getCompositeKey());
                            preSuspendRamMap.remove(info.getCompositeKey());
                        }
                    }
                }

                // Sync silencedByUs with current process transfer data
                if (!info.isSuspended() && silencedByUs.containsKey(info.getCompositeKey())) {
                    if (checkProcessSuspendCount(info.getPid())) {
                        // SuspendCount > 0 The process is in APC queue. Mask the UI delay.
                        info.setSuspended(true);
                    } else {
                        silencedByUs.remove(info.getCompositeKey());
                        preSuspendRamMap.remove(info.getCompositeKey());
                    }
                }

                // calculate CPU percentage
                if (previousTotalSystemTime < 0) {
                    previousTotalSystemTime = currentTotalSystemTime;
                    info.setCpuPercentage(0);
                } else {
                    Long prevCpuTime = cpuTimeMap.get(info.getCompositeKey());
                    if (prevCpuTime != null && deltaSystemTime > 0) {
                        long deltaCpuTime = info.getCpuTime() - prevCpuTime;
                        info.setCpuPercentage(((double) deltaCpuTime / deltaSystemTime) * 100);
                    } else {
                        info.setCpuPercentage(0);
                    }
                }

                currentProcessMap.put(pid, info);
                cpuTimeMap.put(info.getCompositeKey(), info.getCpuTime());
            }

            // Cleanup dead processes
            currentProcessMap.keySet().retainAll(alivePids);
            silencedByUs.keySet().retainAll(aliveKeys);
            preSuspendRamMap.keySet().retainAll(aliveKeys);
            cpuTimeMap.keySet().retainAll(aliveKeys);

            // Determines Rule 
            for (int pid : currentProcessMap.keySet()) {
                ProcessInfo info = currentProcessMap.get(pid);
                ProcessInfo parentInfo = currentProcessMap.get(info.getPpid());
                info.setParentSessionZero(parentInfo != null && parentInfo.getSessionId() == 0);
                info.setParentCustomSafe(ruleEngine.isCustomSafe(parentInfo));
                info.setInheritedFromExeName(parentInfo != null ? parentInfo.getExeName() : null);
                ruleEngine.determineRule(info);
                info.setSilencedByUs(silencedByUs.containsKey(info.getCompositeKey()));
            }

            previousTotalSystemTime = currentTotalSystemTime;

            persistState = amnesty();
        }
        if (LOGGER.isTraceEnabled()) {
            LOGGER.trace("Result of refreshProcessList. currenstProcessMap: {}", currentProcessMap);
        }
        return persistState;
    }

    private boolean amnesty() {
        boolean persistState = false;
        Set<ProcessCompositeKey> keys = new HashSet<>(silencedByUs.keySet());
        for (ProcessCompositeKey key : keys) {
            ProcessInfo info = currentProcessMap.get(key.pid());
            if (info == null)
                continue;
            if (info.isSuspended() && (info.getRule() == ProcessRule.FIXED_SAFE
                    || info.getRule() == ProcessRule.CRITICAL)) {
                try {
                    LOGGER.warn("[Amnesty] Process {} is now classified as {}. Waking it up...", info.getExeName(),
                            info.getRule());
                    ErrorCode err = resumeProcess(info.getPid(), true);
                    if (err == null) {
                        persistState = true;
                    } else {
                        LOGGER.error("[Amnesty] Failed to wake the process up. Error: {}, Process: {}", err, info);
                    }
                } catch (Throwable e) {
                    LOGGER.error("[Amnesty] Exception thrown while waking the process up. Process: {}", info, e);
                }
            }
        }
        return persistState;
    }

    public List<ProcessInfo> getCurrentProcessList() {
        return new ArrayList<>(currentProcessMap.values());
    }

    public synchronized ErrorCode suspendProcess(int pid) throws Throwable {
        ProcessInfo info = currentProcessMap.get(pid);
        if (info == null)
            return ErrorCode.PID_NOT_FOUND;
        if (info.getRule() == ProcessRule.CRITICAL || info.getRule() == ProcessRule.FIXED_SAFE)
            return ErrorCode.PROTECTED_BY_SILENCER_PRO;
        if (info.getRule() == ProcessRule.CUSTOM_SAFE || info.getRule() == ProcessRule.TELEMETRY_SAFE)
            return ErrorCode.PROTECTED_BY_USER;
        if (info.isSuspended())
            return ErrorCode.ALREADY_SUSPENDED;

        MemorySegment hProcess = null;
        Arena arena = Arena.ofConfined();
        try {
            hProcess = kernel32.openProcess(false, pid, Win32Const.ProcessAccess.PROCESS_SUSPEND_RESUME,
                    Win32Const.ProcessAccess.PROCESS_QUERY_LIMITED_INFORMATION);
            if (hProcess == null || MemorySegment.NULL.equals(hProcess)) {
                int lastError = kernel32.getLastError();
                LOGGER.error("Kernel32 openProcess failed for PID: {}, errorCode: {} - {}", pid, lastError,
                        MiscHelper.getErrorMessage(lastError, kernel32));
                return ErrorCode.OPEN_PROCESS_FAIL;
            }
            MemorySegment isCritical = arena.allocate(ValueLayout.JAVA_INT);
            if (kernel32.isProcessCritical(hProcess, isCritical)) {
                int critical = isCritical.get(ValueLayout.JAVA_INT, 0L);
                if (critical != Win32Const.C_BOOL_FALSE) {
                    LOGGER.error("Kernel32 isProcessCritical returns true for PID: {}", pid);
                    return ErrorCode.IS_CRITICAL_PROCESS;
                }
            } else {
                int lastError = kernel32.getLastError();
                LOGGER.error("Kernel32 isProcessCritical failed for PID: {}, errorCode: {} - {}", pid, lastError,
                        MiscHelper.getErrorMessage(lastError, kernel32));
                return ErrorCode.IS_CRITICAL_PROCESS_FAIL;
            }
            long cpuTime = getCpuTime(hProcess, pid);
            boolean success = ntdll.ntSuspendProcess(hProcess);
            if (success) {
                silencedByUs.put(info.getCompositeKey(), new ProcessState(cpuTime, System.currentTimeMillis(), false));
            } else {
                int lastError = ntdll.getLastError();
                LOGGER.error("Ntdll ntSuspendProcess failed for PID: {}, returnValue: {}", pid, lastError);
                return ErrorCode.NT_SUSPEND_PROCESS_FAIL;
            }
        } catch (GetProcessTimesException e) {
            return ErrorCode.GET_PROCESS_TIMES_FAIL;
        } finally {
            kernel32.closeHandleSilently(hProcess);
            arena.close();
        }
        return null;
    }

    public synchronized ResultSet<Integer, ErrorCode> suspendTargetProcesses() throws Throwable {
        ResultSet<Integer, ErrorCode> result = new ResultSet<>(new LinkedHashSet<>(), new LinkedHashMap<>());
        for (ProcessInfo info : currentProcessMap.values()) {
            if (!info.isSuspended() && !info.isFreezeLocked()) {
                if (configManager.getTargetListMap().containsKey(info.getExeName())) {
                    ErrorCode error = suspendProcess(info.getPid());
                    if (error == null) {
                        result.successSet().add(info.getPid());
                    } else {
                        result.failMap().put(info.getPid(), error);
                    }
                }
            }
        }
        return result;
    }

    public synchronized ErrorCode resumeProcess(int pid) throws Throwable {
        return resumeProcess(pid, false);
    }

    public synchronized ErrorCode resumeProcess(int pid, boolean byForce) throws Throwable {
        ProcessInfo info = currentProcessMap.get(pid);
        if (info == null)
            return ErrorCode.PID_NOT_FOUND;
        if (!byForce && (info.getRule() == ProcessRule.CRITICAL || info.getRule() == ProcessRule.FIXED_SAFE))
            return ErrorCode.PROTECTED_BY_SILENCER_PRO;
        if (!info.isSuspended())
            return ErrorCode.IS_NOT_SUSPENDED;

        MemorySegment hProcess = null;
        try {
            hProcess = kernel32.openProcess(Win32Const.ProcessAccess.PROCESS_SUSPEND_RESUME, false, pid);
            if (hProcess == null || MemorySegment.NULL.equals(hProcess)) {
                int lastError = kernel32.getLastError();
                LOGGER.error("Kernel32 openProcess failed for PID: {}, errorCode: {} - {}", pid, lastError,
                        MiscHelper.getErrorMessage(pid, kernel32));
                return ErrorCode.OPEN_PROCESS_FAIL;
            }
            boolean success = ntdll.ntResumeProcess(hProcess);
            if (success) {
                silencedByUs.remove(info.getCompositeKey());
            } else {
                int lastError = ntdll.getLastError();
                LOGGER.error("Ntdll ntResumeProcess failed for PID: {}, returnValue: {}", pid, lastError);
                return ErrorCode.NT_RESUME_PROCESS_FAIL;
            }
        } finally {
            kernel32.closeHandleSilently(hProcess);
        }
        return null;
    }

    public synchronized ResultSet<Integer, ErrorCode> panicResumeAll(boolean ignoreSettings) throws Throwable {
        ResultSet<Integer, ErrorCode> result = new ResultSet<>(new LinkedHashSet<>(), new LinkedHashMap<>());
        for (ProcessInfo info : currentProcessMap.values()) {
            if (info.isSuspended()) {
                boolean isOwned = silencedByUs.containsKey(info.getCompositeKey());
                boolean isTarget = configManager.getTargetListMap().containsKey(info.getExeName());
                boolean isTelemetry = info.getRule() == ProcessRule.TELEMETRY
                        || info.getRule() == ProcessRule.TELEMETRY_TARGET;

                boolean toResume = false;
                if (ignoreSettings) {
                    if (isOwned)
                        toResume = true;
                } else {
                    if (isTarget && configManager.isPanicResumeInclTarget() && !isTelemetry)
                        toResume = true;
                    else if (isOwned) {
                        if (isTelemetry && configManager.isPanicResumeInclTelemetry()) {
                            toResume = true;
                        } else if (!isTarget && !isTelemetry) {
                            toResume = true;
                        }
                    }
                }
                if (toResume) {
                    ErrorCode error = resumeProcess(info.getPid());
                    if (error == null) {
                        result.successSet().add(info.getPid());
                    } else {
                        result.failMap().put(info.getPid(), error);
                    }
                }
            }
        }
        return result;
    }

    public int getReclaimedRAMSize() {
        long totalReclaimedBytes = 0;

        for (ProcessInfo info : currentProcessMap.values()) {
            // ONLY count it if it is suspended AND we were the ones who suspended it
            if (info.isSuspended() && silencedByUs.containsKey(info.getCompositeKey())) {
                Long preSuspendRam = preSuspendRamMap.get(info.getCompositeKey());
                if (preSuspendRam != null) {
                    long savedBytes = preSuspendRam - info.getMemoryBytes();
                    if (savedBytes > 0) {
                        totalReclaimedBytes += savedBytes;
                    }
                }
            }
        }
        return (int) (totalReclaimedBytes / (1024 * 1024));
    }

    public int getNumOfSilencedProcesses() {
        return silencedByUs.size();
    }

    private long getCpuTime(MemorySegment hProcess, int pid) throws Throwable {
        long cpuTime = 0;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment lpCreationTime = arena.allocate(8);
            MemorySegment lpExitTime = arena.allocate(8);
            MemorySegment lpKernelTime = arena.allocate(8);
            MemorySegment lpUserTime = arena.allocate(8);
            if (kernel32.getProcessTimes(hProcess, lpCreationTime, lpExitTime, lpKernelTime, lpUserTime)) {
                cpuTime = lpKernelTime.get(ValueLayout.JAVA_LONG, 0L) + lpUserTime.get(ValueLayout.JAVA_LONG, 0L);
            } else {
                int lastError = kernel32.getLastError();
                String errMsg = MiscHelper.getErrorMessage(lastError, kernel32);
                LOGGER.error("Kernel32 getProcessTimes failed for PID: {} errorCode: {} - {}", pid, lastError, errMsg);
                throw new GetProcessTimesException("errorCode: " + lastError + " - " + errMsg);
            }
        }
        return cpuTime;
    }

    public synchronized boolean persistRuntimeState() {
        LOGGER.info("Saving state...");
        try {
            RuntimeStateDto dto = new RuntimeStateDto();
            dto.ownedProcesses = new ArrayList<>();
            dto.ramBaselines = new ArrayList<>();

            // 1. Persist Ownership (The FFM Locks)
            for (Map.Entry<ProcessCompositeKey, ProcessState> entry : silencedByUs.entrySet()) {
                OwnedProcessDto oDto = new OwnedProcessDto();
                oDto.setPid(entry.getKey().pid());
                oDto.setCreateTime(entry.getKey().createTime());
                oDto.setSuspendCpuTime(entry.getValue().getCpuTime());
                oDto.setFrozenTime(entry.getValue().getFrozenTime());
                oDto.setRamDropped(entry.getValue().isRamDropped());
                dto.getOwnedProcesses().add(oDto);
            }

            // 2. Persist RAM Baselines (System-wide memory tracking)
            for (Map.Entry<ProcessCompositeKey, Long> entry : preSuspendRamMap.entrySet()) {
                RamBaselineDto rDto = new RamBaselineDto();
                rDto.setPid(entry.getKey().pid());
                rDto.setCreateTime(entry.getKey().createTime());
                rDto.setPreSuspendRam(entry.getValue());
                dto.getRamBaselines().add(rDto);
            }

            String json = jsonAdapter.toJson(dto);
            MiscHelper.saveContentToFile(getStateFilePath(), json);

            LOGGER.info("State saved.");
            return true;
        } catch (Exception e) {
            LOGGER.warn("Failed to save state to disk: {}", e.getMessage(), e);
            return false;
        }
    }

    private void loadRuntimeState() {
        Path path = Paths.get(getStateFilePath());
        if (!Files.exists(path)) {
            LOGGER.info("Runtime state file {} not found.", path);
            return;
        }

        LOGGER.info("Loading runtime state from {}", path);
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            RuntimeStateDto dto = jsonAdapter.fromJson(json);

            if (dto != null) {
                if (dto.ownedProcesses != null) {
                    for (OwnedProcessDto oDto : dto.ownedProcesses) {
                        silencedByUs.put(new ProcessCompositeKey(oDto.getPid(), oDto.getCreateTime()),
                                new ProcessState(oDto.getSuspendCpuTime(), oDto.getFrozenTime(), oDto.isRamDropped()));
                    }
                }
                if (dto.ramBaselines != null) {
                    for (RamBaselineDto rDto : dto.ramBaselines) {
                        preSuspendRamMap.put(new ProcessCompositeKey(rDto.getPid(), rDto.getCreateTime()),
                                rDto.getPreSuspendRam());
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to parse runtime state cache (likely corrupted). Starting with a fresh state.", e);
            try {
                Files.deleteIfExists(Paths.get(getStateFilePath()));
            } catch (Exception ignored) {
            }
        }
    }

    private long getTotalSystemTime() throws Throwable {
        long totalTime = -1;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment lpIdleTime = arena.allocate(FileTime.STRUCT);
            MemorySegment lpKernelTime = arena.allocate(FileTime.STRUCT);
            MemorySegment lpUserTime = arena.allocate(FileTime.STRUCT);
            if (!kernel32.getSystemTimes(lpIdleTime, lpKernelTime, lpUserTime))
                return totalTime;
            // Note: Do not add lpIdleTime because lpKernelTime already includes idle time
            totalTime = toLong((int) FileTime.VH_DW_LOW_DATE_TIME.get(lpKernelTime, 0L),
                    (int) FileTime.VH_DW_HIGH_DATE_TIME.get(lpKernelTime, 0L));
            totalTime += toLong((int) FileTime.VH_DW_LOW_DATE_TIME.get(lpUserTime, 0L),
                    (int) FileTime.VH_DW_HIGH_DATE_TIME.get(lpUserTime, 0L));
        }
        return totalTime;
    }

    private long toLong(int dwLowDateTime, int dwHighDateTime) {
        return ((long) dwHighDateTime << 32 | (dwLowDateTime & 0xFFFFFFFFL));
    }

    private String getStateFilePath() {
        return MiscHelper.getConfigDir() + "\\" + properties.getString(KEY_STATE_FILENAME);
    }

    public int getPotentialRamDropSize() {
        long totalBytes = 0;
        for (ProcessInfo info : currentProcessMap.values()) {
            // If it is suspended by us, its current physical RAM could be flushed.
            if (info.isSuspended() && silencedByUs.containsKey(info.getCompositeKey())) {
                totalBytes += info.getMemoryBytes();
            }
        }
        return (int) (totalBytes / (1024 * 1024));
    }

    public ProcessInfo getProcessInfo(int pid) {
        return currentProcessMap.get(pid);
    }

    private boolean checkProcessSuspendCount(int pid) throws Throwable {
        boolean isSuspended = false;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment aIsSuspended = arena.allocate(ValueLayout.JAVA_INT);
            if (spNative.checkProcessSuspendCount(pid, aIsSuspended)) {
                isSuspended = aIsSuspended.get(ValueLayout.JAVA_INT, 0L) != 0;
            } else {
                throw new CheckProcessSuspendCountException("Failed to check process suspend count for PID: " + pid);
            }
        }
        LOGGER.debug("checkProcessSuspendCount pid:" + pid + " isSuspended:" + isSuspended);
        return isSuspended;
    }
}
