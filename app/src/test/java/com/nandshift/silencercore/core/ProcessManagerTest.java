/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nandshift.silencercore.models.ErrorCode;
import com.nandshift.silencercore.models.ProcessInfo;
import com.nandshift.silencercore.models.ProcessRule;
import com.nandshift.silencercore.models.ResultSet;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Ntdll;
import com.nandshift.silencercore.nativeapi.win32.SpNative;
import com.nandshift.silencercore.nativeapi.win32.struct.ProcessTransferData;

public class ProcessManagerTest {

    private ConfigManager configManager;
    private RuleEngine ruleEngine;
    private Kernel32 kernel32;
    private Ntdll ntdll;
    private SpNative spNative;
    private ProcessManager processManager;

    @BeforeEach
    void setUp() throws Throwable {
        configManager = mock(ConfigManager.class);
        ruleEngine = mock(RuleEngine.class);
        kernel32 = mock(Kernel32.class);
        ntdll = mock(Ntdll.class);
        spNative = mock(SpNative.class);

        when(configManager.getMaxCapacityOfProcessList()).thenReturn(10);
        when(spNative.checkProcessSuspendCount(anyInt(), any())).thenReturn(true);
        
        ProcessManager.initialize(configManager, ruleEngine, kernel32, ntdll, spNative);
        processManager = ProcessManager.getInstance();
    }

    @Test
    void testRefreshProcessList() throws Throwable {
        doAnswer(inv -> {
            MemorySegment buffer = inv.getArgument(0);
            
            ProcessTransferData.VH_PID.set(buffer, 0L, 0, 1234);
            ProcessTransferData.VH_PARENT_PID.set(buffer, 0L, 0, 1000);
            ProcessTransferData.VH_SUSPEND_STATUS.set(buffer, 0L, 0, 0); 
            ProcessTransferData.VH_NUM_OF_THREADS.set(buffer, 0L, 0, 5);
            ProcessTransferData.VH_SESSION_ID.set(buffer, 0L, 0, 1);
            ProcessTransferData.VH_MEMORY_BYTES.set(buffer, 0L, 0, 1024L);
            ProcessTransferData.VH_CREATE_TIME.set(buffer, 0L, 0, 10000L);
            ProcessTransferData.VH_CPU_TIME.set(buffer, 0L, 0, 5000L);
            
            long nameOffset = ProcessTransferData.STRUCT.byteOffset(java.lang.foreign.MemoryLayout.PathElement.groupElement("exeName"));
            String exeName = "test.exe";
            buffer.asSlice(nameOffset).setString(0, exeName, StandardCharsets.UTF_8);

            return 1;
        }).when(spNative).fetchAllProcessData(any(), anyInt());

        when(kernel32.getSystemTimes(any(), any(), any())).thenReturn(true);
        when(ruleEngine.isCriticalProcess("test.exe")).thenReturn(false);

        processManager.refreshProcessList();
        
        assertEquals(1, processManager.getCurrentProcessList().size());
        ProcessInfo info = processManager.getProcessInfo(1234);
        assertNotNull(info);
        assertEquals("test.exe", info.getExeName());
        assertEquals(1234, info.getPid());
    }

    @Test
    void testSuspendProcess_Success() throws Throwable {
        testRefreshProcessList();
        
        ProcessInfo info = processManager.getProcessInfo(1234);
        info.setRule(ProcessRule.TARGET);

        MemorySegment dummyProcess = MemorySegment.ofAddress(0x1111);
        doReturn(dummyProcess).when(kernel32).openProcess(anyBoolean(), anyInt(), any(), any());
        
        doAnswer(inv -> {
            MemorySegment isCritical = inv.getArgument(1);
            isCritical.set(ValueLayout.JAVA_INT, 0, 0); 
            return true;
        }).when(kernel32).isProcessCritical(any(), any());

        when(kernel32.getProcessTimes(any(), any(), any(), any(), any())).thenReturn(true);
        when(ntdll.ntSuspendProcess(any())).thenReturn(true);

        ErrorCode code = processManager.suspendProcess(1234);
        assertNull(code); 
    }

    @Test
    void testSuspendProcess_IsCritical() throws Throwable {
        testRefreshProcessList();
        ProcessInfo info = processManager.getProcessInfo(1234);
        info.setRule(ProcessRule.TARGET);

        MemorySegment dummyProcess = MemorySegment.ofAddress(0x1111);
        doReturn(dummyProcess).when(kernel32).openProcess(anyBoolean(), anyInt(), any(), any());
        
        doAnswer(inv -> {
            MemorySegment isCritical = inv.getArgument(1);
            isCritical.set(ValueLayout.JAVA_INT, 0, 1); 
            return true;
        }).when(kernel32).isProcessCritical(any(), any());

        ErrorCode code = processManager.suspendProcess(1234);
        assertEquals(ErrorCode.IS_CRITICAL_PROCESS, code);
    }

    @Test
    void testSuspendTargetProcesses() throws Throwable {
        testRefreshProcessList();
        ProcessInfo info = processManager.getProcessInfo(1234);
        info.setRule(ProcessRule.TARGET);

        Map<String, String> targets = new HashMap<>();
        targets.put("test.exe", "test.exe");
        when(configManager.getTargetListMap()).thenReturn(targets);

        MemorySegment dummyProcess = MemorySegment.ofAddress(0x1111);
        doReturn(dummyProcess).when(kernel32).openProcess(anyBoolean(), anyInt(), any(), any());
        doAnswer(inv -> {
            MemorySegment isCritical = inv.getArgument(1);
            isCritical.set(ValueLayout.JAVA_INT, 0, 0);
            return true;
        }).when(kernel32).isProcessCritical(any(), any());
        when(kernel32.getProcessTimes(any(), any(), any(), any(), any())).thenReturn(true);
        when(ntdll.ntSuspendProcess(any())).thenReturn(true);

        ResultSet<Integer, ErrorCode> rs = processManager.suspendTargetProcesses();
        assertTrue(rs.successSet().contains(1234));
    }

    @Test
    void testResumeProcess_Success() throws Throwable {
        testRefreshProcessList();
        ProcessInfo info = processManager.getProcessInfo(1234);
        info.setRule(ProcessRule.TARGET);
        info.setSuspended(true);

        MemorySegment dummyProcess = MemorySegment.ofAddress(0x1111);
        doReturn(dummyProcess).when(kernel32).openProcess(any(), anyBoolean(), anyInt());
        when(ntdll.ntResumeProcess(any())).thenReturn(true);

        ErrorCode code = processManager.resumeProcess(1234);
        assertNull(code); 
    }

    @Test
    void testPanicResumeAll() throws Throwable {
        testRefreshProcessList();
        testSuspendProcess_Success();
        
        ProcessInfo info = processManager.getProcessInfo(1234);
        info.setSuspended(true);

        MemorySegment dummyProcess = MemorySegment.ofAddress(0x1111);
        doReturn(dummyProcess).when(kernel32).openProcess(any(), anyBoolean(), anyInt());
        when(ntdll.ntResumeProcess(any())).thenReturn(true);

        ResultSet<Integer, ErrorCode> rs = processManager.panicResumeAll(true);
        assertTrue(rs.successSet().contains(1234));
    }

    @Test
    void testPersistRuntimeState() throws Throwable {
        testSuspendProcess_Success();
        assertTrue(processManager.persistRuntimeState());
    }

    @Test
    void testGetReclaimedRAMSize() throws Throwable {
        assertEquals(0, processManager.getReclaimedRAMSize());
        testSuspendProcess_Success();
        assertEquals(0, processManager.getReclaimedRAMSize()); 
    }

    @Test
    void testGetPotentialRamDropSize() throws Throwable {
        assertEquals(0, processManager.getPotentialRamDropSize());
        
        testSuspendProcess_Success();
        
        ProcessInfo info = processManager.getProcessInfo(1234);
        info.setSuspended(true); 
        info.setMemoryBytes(1024 * 1024 * 5); 
        
        assertEquals(5, processManager.getPotentialRamDropSize());
    }
}