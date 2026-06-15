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

import com.nandshift.silencercore.models.ErrorCode;
import com.nandshift.silencercore.models.ProcessAsset;
import com.nandshift.silencercore.models.ProcessCompositeKey;
import com.nandshift.silencercore.models.ProcessInfo;
import com.nandshift.silencercore.models.ResultSet;

/**
 * The interface of domain logic
 * 
 * @see SystemControllerLocator#getController()
 */
public interface SystemController {

    // Process Management
    List<ProcessInfo> getActiveProcesses() throws Throwable;
    ErrorCode suspendProcess(int pid) throws Throwable;
    ErrorCode resumeProcess(int pid) throws Throwable;
    ResultSet<Integer, ErrorCode> panicResumeAll() throws Throwable;
    ResultSet<Integer, ErrorCode> resumeProcessesForCleanup() throws Throwable;
    ResultSet<Integer, ErrorCode> suspendTargetProcesses() throws Throwable;
    int getReclaimedRAMSize();
    int getNumOfSilencedProcesses();
    ProcessAsset fetchProcessAsset(ProcessCompositeKey compositeKey, String fallbackExeName) throws Throwable;
    int getPotentialRamDropSize();

    // Telemetry
    boolean isTelemetryBlocked() throws Throwable;
    boolean setTelemetryBlocked(boolean block) throws Throwable;

    void dispose();
}
