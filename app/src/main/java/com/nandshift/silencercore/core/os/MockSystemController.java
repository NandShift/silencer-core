/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core.os;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;

import com.nandshift.silencercore.models.ErrorCode;
import com.nandshift.silencercore.models.ProcessAsset;
import com.nandshift.silencercore.models.ProcessCompositeKey;
import com.nandshift.silencercore.models.ProcessInfo;
import com.nandshift.silencercore.models.ProcessRule;
import com.nandshift.silencercore.models.ResultSet;

/**
 * This is mainly used to test the UI of batch suspension/resumption error handling.
 * 
 * @see SystemControllerLocator#getController()
 */
public class MockSystemController implements SystemController {

    private boolean telemetryBlocked = false;

    MockSystemController() {
    }

    @Override
    public List<ProcessInfo> getActiveProcesses() throws Throwable {
        List<ProcessInfo> list = new ArrayList<>();

        // Magic PID 1000: The Happy Path (Will succeed)
        ProcessInfo successProcess = new ProcessInfo(1000, 0, false, 12, 1, 150000000L, 0, 0, "chrome.exe");
        successProcess.setRule(ProcessRule.TARGET);
        list.add(successProcess);

        // Magic PID 1001: Access Denied
        ProcessInfo deniedProcess = new ProcessInfo(1001, 0, false, 8, 1, 50000000L, 0, 0, "AntiCheat.exe");
        deniedProcess.setRule(ProcessRule.TARGET);
        list.add(deniedProcess);

        // Magic PID 1002: Critical Process (Should have been blocked by UI, but good to test fallback)
        ProcessInfo criticalProcess = new ProcessInfo(1002, 0, false, 24, 0, 25000000L, 0, 0, "svchost.exe");
        criticalProcess.setRule(ProcessRule.CRITICAL);
        list.add(criticalProcess);

        // Magic PID 1003: Process died mid-click
        ProcessInfo ghostProcess = new ProcessInfo(1003, 0, false, 4, 1, 10000000L, 0, 0, "cmd.exe");
        ghostProcess.setRule(ProcessRule.TARGET);
        list.add(ghostProcess);

        ProcessInfo protectedProcess = new ProcessInfo(1004, 0, false, 4, 0, 10000000L, 0, 0, "RtkAudUService64.exe");
        protectedProcess.setRule(ProcessRule.FIXED_SAFE);
        list.add(protectedProcess);

        ProcessInfo protectedByUserProcess = new ProcessInfo(1005, 0, false, 4, 1, 10000000L, 0, 0,
                "steamwebhelper.exe");
        protectedByUserProcess.setRule(ProcessRule.CUSTOM_SAFE);
        list.add(protectedByUserProcess);

        ProcessInfo suspendedProcess = new ProcessInfo(1006, 0, true, 10, 1, 500_000_000L, 0, 0, "msedge.exe");
        suspendedProcess.setRule(ProcessRule.BLANK);
        list.add(suspendedProcess);

        ProcessInfo explorerProcess = new ProcessInfo(1007, 0, false, 7, 1, 350_000_000L, 0, 0, "explorer.exe");
        explorerProcess.setRule(ProcessRule.BLANK);
        list.add(explorerProcess);

        ProcessInfo normalProcess = new ProcessInfo(1008, 0, false, 2, 1, 23_000_000L, 0, 0, "CrossDeviceResume.exe");
        normalProcess.setRule(ProcessRule.BLANK);
        list.add(normalProcess);

        ProcessInfo normalProcess2 = new ProcessInfo(1009, 0, false, 2, 1, 45_000_000L, 0, 0, "RtkAudUService64.exe");
        normalProcess2.setRule(ProcessRule.BLANK);
        list.add(normalProcess2);

        ProcessInfo normalProcess3 = new ProcessInfo(1010, 0, false, 1, 1, 86_000_000L, 0, 0, "Monitor.exe");
        normalProcess3.setRule(ProcessRule.BLANK);
        list.add(normalProcess3);

        ProcessInfo normalProcess4 = new ProcessInfo(1011, 0, true, 1, 1, 39_000_000L, 0, 0, "HScrollFun.exe");
        normalProcess4.setRule(ProcessRule.BLANK);
        list.add(normalProcess4);
        return list;

    }

    @Override
    public ResultSet<Integer, ErrorCode> suspendTargetProcesses() throws Throwable {
        LinkedHashSet<Integer> successSet = new LinkedHashSet<>();
        LinkedHashMap<Integer, ErrorCode> failMap = new LinkedHashMap<>();

        // Hardcoded responses for our Magic PIDs
        successSet.add(1000); // chrome.exe succeeds

        failMap.put(1001, ErrorCode.OPEN_PROCESS_FAIL); // AntiCheat.exe
        failMap.put(1002, ErrorCode.IS_CRITICAL_PROCESS); // svchost.exe
        failMap.put(1003, ErrorCode.PID_NOT_FOUND); // cmd.exe
        failMap.put(1004, ErrorCode.PROTECTED_BY_SILENCER_PRO); // RtkAudUService64.exe 
        failMap.put(1005, ErrorCode.PROTECTED_BY_USER); // steamwebhelper.exe 
        failMap.put(1006, ErrorCode.ALREADY_SUSPENDED); // msedge.exe 
        failMap.put(1007, ErrorCode.IS_CRITICAL_PROCESS_FAIL); // explorer.exe 
        failMap.put(1008, ErrorCode.NT_SUSPEND_PROCESS_FAIL); // CrossDeviceResume.exe 
        failMap.put(1009, ErrorCode.GET_PROCESS_TIMES_FAIL); // RtkAudUService64.exe 

        // Simulate a tiny delay so the UI loading state is visible
        Thread.sleep(500);

        return new ResultSet<>(successSet, failMap);
    }

    @Override
    public ErrorCode suspendProcess(int pid) throws Throwable {
        if (pid == 1001)
            return ErrorCode.OPEN_PROCESS_FAIL;
        return null; // Success
    }

    @Override
    public ErrorCode resumeProcess(int pid) throws Throwable {
        return null; // Success
    }

    @Override
    public ResultSet<Integer, ErrorCode> panicResumeAll() throws Throwable {
        LinkedHashSet<Integer> successSet = new LinkedHashSet<>();
        LinkedHashMap<Integer, ErrorCode> failMap = new LinkedHashMap<>();
        successSet.add(1000);

        failMap.put(1001, ErrorCode.OPEN_PROCESS_FAIL); // AntiCheat.exe
        failMap.put(1003, ErrorCode.PID_NOT_FOUND); // cmd.exe
        failMap.put(1004, ErrorCode.PROTECTED_BY_SILENCER_PRO); // RtkAudUService64.exe 
        failMap.put(1010, ErrorCode.IS_NOT_SUSPENDED); // Monitor.exe 
        failMap.put(1011, ErrorCode.NT_RESUME_PROCESS_FAIL); // HScrollFun.exe 
        return new ResultSet<>(successSet, failMap);
    }

    @Override
    public ResultSet<Integer, ErrorCode> resumeProcessesForCleanup() throws Throwable {
        LinkedHashSet<Integer> successSet = new LinkedHashSet<>();
        LinkedHashMap<Integer, ErrorCode> failMap = new LinkedHashMap<>();
        return new ResultSet<>(successSet, failMap);
    }

    @Override
    public int getReclaimedRAMSize() {
        return 1450; // Return dummy 1.45 GB
    }

    @Override
    public int getNumOfSilencedProcesses() {
        return 1;
    }

    @Override
    public int getPotentialRamDropSize() {
        return 1450;
    }

    @Override
    public ProcessAsset fetchProcessAsset(ProcessCompositeKey compositeKey, String fallbackExeName) throws Throwable {
        // Return a dummy asset with no icon so the UI falls back gracefully
        return new ProcessAsset(fallbackExeName, null);
    }

    @Override
    public boolean isTelemetryBlocked() throws Throwable {
        return telemetryBlocked;
    }

    @Override
    public boolean setTelemetryBlocked(boolean block) throws Throwable {
        this.telemetryBlocked = block;
        return true;
    }

    @Override
    public void dispose() {}
}