/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models;

public class ProcessState {

    private Long cpuTime;
    private long frozenTime;
    private boolean ramDropped;

    public ProcessState(Long cpuTime, long frozenTime, boolean ramDropped) {
        this.cpuTime = cpuTime;
        this.frozenTime = frozenTime;
        this.ramDropped = ramDropped;
    }

    public Long getCpuTime() {
        return cpuTime;
    }

    public long getFrozenTime() {
        return frozenTime;
    }

    public boolean isRamDropped() {
        return ramDropped;
    }

    public void setRamDropped(boolean ramDropped) {
        this.ramDropped = ramDropped;
    }

}
