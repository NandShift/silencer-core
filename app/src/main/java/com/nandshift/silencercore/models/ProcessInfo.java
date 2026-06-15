/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models;

public class ProcessInfo {

    private int pid;
    private int ppid;
    private boolean isCritical;
    private boolean isSuspended;
    private int numOfThreads;
    private int sessionId;
    private long memoryBytes;
    private long createTime;
    private long cpuTime;
    private String exeName;
    private ProcessRule rule;
    private boolean isParentSessionZero;
    private boolean isParentCustomSafe;
    private double cpuPercentage;
    private boolean isSilencedByUs;
    private String inheritedFromExeName;

    public ProcessInfo(int pid) {
        this.pid = pid;
    }

    public ProcessInfo(int pid, int ppid, boolean isSuspended, int numOfThreads, int sessionId,
            long memoryBytes, long createTime, long cpuTime, String exeName) {
        this.pid = pid;
        this.ppid = ppid;
        this.isSuspended = isSuspended;
        this.numOfThreads = numOfThreads;
        this.sessionId = sessionId;
        this.memoryBytes = memoryBytes;
        this.createTime = createTime;
        this.cpuTime = cpuTime;
        this.exeName = exeName;
    }

    public int getPid() {
        return pid;
    }

    public int getPpid() {
        return ppid;
    }

    public void setPpid(int ppid) {
        this.ppid = ppid;
    }

    public boolean isCritical() {
        return isCritical;
    }

    public void setCritical(boolean isCritical) {
        this.isCritical = isCritical;
    }

    public boolean isSuspended() {
        return isSuspended;
    }

    public void setSuspended(boolean isSuspended) {
        this.isSuspended = isSuspended;
    }

    public int getNumOfThreads() {
        return numOfThreads;
    }

    public void setNumOfThreads(int numOfThreads) {
        this.numOfThreads = numOfThreads;
    }

    public int getSessionId() {
        return sessionId;
    }

    public void setSessionId(int sessionId) {
        this.sessionId = sessionId;
    }

    public long getMemoryBytes() {
        return memoryBytes;
    }

    public void setMemoryBytes(long memoryBytes) {
        this.memoryBytes = memoryBytes;
    }

    public long getCreateTime() {
        return createTime;
    }

    public void setCreateTime(long createTime) {
        this.createTime = createTime;
    }

    public long getCpuTime() {
        return cpuTime;
    }

    public void setCpuTime(long cpuTime) {
        this.cpuTime = cpuTime;
    }

    public String getExeName() {
        return exeName;
    }

    public void setExeName(String exeName) {
        this.exeName = exeName;
    }

    public double getCpuPercentage() {
        return cpuPercentage;
    }

    public void setCpuPercentage(double cpuPercentage) {
        this.cpuPercentage = cpuPercentage;
    }

    public ProcessRule getRule() {
        return rule;
    }

    public void setRule(ProcessRule rule) {
        this.rule = rule;
    }

    public boolean isParentSessionZero() {
        return isParentSessionZero;
    }

    public void setParentSessionZero(boolean isParentSessionZero) {
        this.isParentSessionZero = isParentSessionZero;
    }

    public boolean isParentCustomSafe() {
        return isParentCustomSafe;
    }

    public void setParentCustomSafe(boolean isParentCustomSafe) {
        this.isParentCustomSafe = isParentCustomSafe;
    }

    public boolean isSilencedByUs() {
        return isSilencedByUs;
    }

    public void setSilencedByUs(boolean isSilencedByUs) {
        this.isSilencedByUs = isSilencedByUs;
    }

    public ProcessCompositeKey getCompositeKey() {
        return new ProcessCompositeKey(pid, createTime);
    }

    public String getInheritedFromExeName() {
        return inheritedFromExeName;
    }

    public void setInheritedFromExeName(String inheritedFromExeName) {
        this.inheritedFromExeName = inheritedFromExeName;
    }

    public boolean isFreezeLocked() {
        return isFreezeLocked(rule);
    }

    public static boolean isFreezeLocked(ProcessRule rule) {
        return rule == ProcessRule.CRITICAL || rule == ProcessRule.FIXED_SAFE
                || rule == ProcessRule.CUSTOM_SAFE || rule == ProcessRule.INHERITED_SAFE
                || rule == ProcessRule.TELEMETRY_SAFE;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + pid;
        result = prime * result + ppid;
        result = prime * result + (isCritical ? 1231 : 1237);
        result = prime * result + (isSuspended ? 1231 : 1237);
        result = prime * result + numOfThreads;
        result = prime * result + sessionId;
        result = prime * result + (int) (memoryBytes ^ (memoryBytes >>> 32));
        result = prime * result + (int) (createTime ^ (createTime >>> 32));
        result = prime * result + (int) (cpuTime ^ (cpuTime >>> 32));
        result = prime * result + ((exeName == null) ? 0 : exeName.hashCode());
        result = prime * result + ((rule == null) ? 0 : rule.hashCode());
        result = prime * result + (isParentSessionZero ? 1231 : 1237);
        result = prime * result + (isParentCustomSafe ? 1231 : 1237);
        long temp;
        temp = Double.doubleToLongBits(cpuPercentage);
        result = prime * result + (int) (temp ^ (temp >>> 32));
        result = prime * result + (isSilencedByUs ? 1231 : 1237);
        result = prime * result + ((inheritedFromExeName == null) ? 0 : inheritedFromExeName.hashCode());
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
        ProcessInfo other = (ProcessInfo) obj;
        if (pid != other.pid)
            return false;
        if (ppid != other.ppid)
            return false;
        if (isCritical != other.isCritical)
            return false;
        if (isSuspended != other.isSuspended)
            return false;
        if (numOfThreads != other.numOfThreads)
            return false;
        if (sessionId != other.sessionId)
            return false;
        if (memoryBytes != other.memoryBytes)
            return false;
        if (createTime != other.createTime)
            return false;
        if (cpuTime != other.cpuTime)
            return false;
        if (exeName == null) {
            if (other.exeName != null)
                return false;
        } else if (!exeName.equals(other.exeName))
            return false;
        if (rule != other.rule)
            return false;
        if (isParentSessionZero != other.isParentSessionZero)
            return false;
        if (isParentCustomSafe != other.isParentCustomSafe)
            return false;
        if (Double.doubleToLongBits(cpuPercentage) != Double.doubleToLongBits(other.cpuPercentage))
            return false;
        if (isSilencedByUs != other.isSilencedByUs)
            return false;
        if (inheritedFromExeName == null) {
            if (other.inheritedFromExeName != null)
                return false;
        } else if (!inheritedFromExeName.equals(other.inheritedFromExeName))
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "ProcessInfo [pid=" + pid + ", ppid=" + ppid + ", isCritical=" + isCritical + ", isSuspended="
                + isSuspended + ", numOfThreads=" + numOfThreads + ", sessionId=" + sessionId + ", memoryBytes="
                + memoryBytes + ", createTime=" + createTime + ", cpuTime=" + cpuTime + ", exeName=" + exeName
                + ", rule=" + rule + ", isParentSessionZero=" + isParentSessionZero + ", isParentCustomSafe="
                + isParentCustomSafe + ", cpuPercentage=" + cpuPercentage + ", isSilencedByUs=" + isSilencedByUs
                + ", inheritedFromExeName=" + inheritedFromExeName + "]";
    }

}
