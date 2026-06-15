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
public class RamBaselineDto {
    private int pid;
    private long createTime;
    private long preSuspendRam;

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

    public long getPreSuspendRam() {
        return preSuspendRam;
    }

    public void setPreSuspendRam(long preSuspendRam) {
        this.preSuspendRam = preSuspendRam;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + pid;
        result = prime * result + (int) (createTime ^ (createTime >>> 32));
        result = prime * result + (int) (preSuspendRam ^ (preSuspendRam >>> 32));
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
        RamBaselineDto other = (RamBaselineDto) obj;
        if (pid != other.pid)
            return false;
        if (createTime != other.createTime)
            return false;
        if (preSuspendRam != other.preSuspendRam)
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "RamBaselineDto [pid=" + pid + ", createTime=" + createTime + ", preSuspendRam=" + preSuspendRam + "]";
    }

}
