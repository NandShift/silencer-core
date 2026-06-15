/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models.json;

import java.util.List;

/**
 * Data Transfer Object (DTO) strictly for Moshi Serialization.
 */
public class RuntimeStateDto {
    public List<OwnedProcessDto> ownedProcesses;
    public List<RamBaselineDto> ramBaselines;

    public List<OwnedProcessDto> getOwnedProcesses() {
        return ownedProcesses;
    }

    public void setOwnedProcesses(List<OwnedProcessDto> ownedProcesses) {
        this.ownedProcesses = ownedProcesses;
    }

    public List<RamBaselineDto> getRamBaselines() {
        return ramBaselines;
    }

    public void setRamBaselines(List<RamBaselineDto> ramBaselines) {
        this.ramBaselines = ramBaselines;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((ownedProcesses == null) ? 0 : ownedProcesses.hashCode());
        result = prime * result + ((ramBaselines == null) ? 0 : ramBaselines.hashCode());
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
        RuntimeStateDto other = (RuntimeStateDto) obj;
        if (ownedProcesses == null) {
            if (other.ownedProcesses != null)
                return false;
        } else if (!ownedProcesses.equals(other.ownedProcesses))
            return false;
        if (ramBaselines == null) {
            if (other.ramBaselines != null)
                return false;
        } else if (!ramBaselines.equals(other.ramBaselines))
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "RuntimeStateDto [ownedProcesses=" + ownedProcesses + ", ramBaselines=" + ramBaselines + "]";
    }

}
