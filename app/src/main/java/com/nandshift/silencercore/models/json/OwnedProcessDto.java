/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models.json;

/**
 * Data Transfer Object (DTO) strictly for Moshi Serialization.
 */
public class OwnedProcessDto {
    private int pid;
    private long createTime;
    private long suspendCpuTime;
    private long frozenTime;
    private boolean ramDropped;

    public int getPid() {
        return pid;
    }

    public void setPid(int pid) {
        this.pid = pid;
    }

    public long getCreateTime() {
        return createTime;
    }

    public void setCreateTime(long createTime) {
        this.createTime = createTime;
    }

    public long getSuspendCpuTime() {
        return suspendCpuTime;
    }

    public void setSuspendCpuTime(long suspendCpuTime) {
        this.suspendCpuTime = suspendCpuTime;
    }

    public long getFrozenTime() {
        return frozenTime;
    }

    public void setFrozenTime(long frozenTime) {
        this.frozenTime = frozenTime;
    }

    public boolean isRamDropped() {
        return ramDropped;
    }

    public void setRamDropped(boolean ramDropped) {
        this.ramDropped = ramDropped;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + pid;
        result = prime * result + (int) (createTime ^ (createTime >>> 32));
        result = prime * result + (int) (suspendCpuTime ^ (suspendCpuTime >>> 32));
        result = prime * result + (int) (frozenTime ^ (frozenTime >>> 32));
        result = prime * result + (ramDropped ? 1231 : 1237);
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        OwnedProcessDto other = (OwnedProcessDto) obj;
        if (pid != other.pid)
            return false;
        if (createTime != other.createTime)
            return false;
        if (suspendCpuTime != other.suspendCpuTime)
            return false;
        if (frozenTime != other.frozenTime)
            return false;
        if (ramDropped != other.ramDropped)
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "OwnedProcessDto [pid=" + pid + ", createTime=" + createTime + ", suspendCpuTime=" + suspendCpuTime
                + ", frozenTime=" + frozenTime + ", ramDropped=" + ramDropped + "]";
    }

}
