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
public class RuleDefinitionDto {

    private String version;
    private List<OSStructSizeDto> os_struct_sizes;
    private List<ProcessRuleDto> vbs_zero_thread_processes; // Virtualization-Based Security
    private List<RegistryRuleDto> registry_blocks;
    private List<TelemetryTaskDto> telemetry_tasks;
    private List<ProcessRuleDto> critical_processes;
    private List<ProcessRuleDto> telemetry_processes;

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public List<OSStructSizeDto> getOs_struct_sizes() {
        return os_struct_sizes;
    }

    public void setOs_struct_sizes(List<OSStructSizeDto> os_struct_sizes) {
        this.os_struct_sizes = os_struct_sizes;
    }

    public List<ProcessRuleDto> getVbs_zero_thread_processes() {
        return vbs_zero_thread_processes;
    }

    public void setVbs_zero_thread_processes(List<ProcessRuleDto> vbs_zero_thread_processes) {
        this.vbs_zero_thread_processes = vbs_zero_thread_processes;
    }

    public List<RegistryRuleDto> getRegistry_blocks() {
        return registry_blocks;
    }

    public void setRegistry_blocks(List<RegistryRuleDto> registry_blocks) {
        this.registry_blocks = registry_blocks;
    }

    public List<TelemetryTaskDto> getTelemetry_tasks() {
        return telemetry_tasks;
    }

    public void setTelemetry_tasks(List<TelemetryTaskDto> telemetry_tasks) {
        this.telemetry_tasks = telemetry_tasks;
    }

    public List<ProcessRuleDto> getCritical_processes() {
        return critical_processes;
    }

    public void setCritical_processes(List<ProcessRuleDto> critical_processes) {
        this.critical_processes = critical_processes;
    }

    public List<ProcessRuleDto> getTelemetry_processes() {
        return telemetry_processes;
    }

    public void setTelemetry_processes(List<ProcessRuleDto> telemetry_processes) {
        this.telemetry_processes = telemetry_processes;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((version == null) ? 0 : version.hashCode());
        result = prime * result + ((os_struct_sizes == null) ? 0 : os_struct_sizes.hashCode());
        result = prime * result + ((vbs_zero_thread_processes == null) ? 0 : vbs_zero_thread_processes.hashCode());
        result = prime * result + ((registry_blocks == null) ? 0 : registry_blocks.hashCode());
        result = prime * result + ((telemetry_tasks == null) ? 0 : telemetry_tasks.hashCode());
        result = prime * result + ((critical_processes == null) ? 0 : critical_processes.hashCode());
        result = prime * result + ((telemetry_processes == null) ? 0 : telemetry_processes.hashCode());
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
        RuleDefinitionDto other = (RuleDefinitionDto) obj;
        if (version == null) {
            if (other.version != null)
                return false;
        } else if (!version.equals(other.version))
            return false;
        if (os_struct_sizes == null) {
            if (other.os_struct_sizes != null)
                return false;
        } else if (!os_struct_sizes.equals(other.os_struct_sizes))
            return false;
        if (vbs_zero_thread_processes == null) {
            if (other.vbs_zero_thread_processes != null)
                return false;
        } else if (!vbs_zero_thread_processes.equals(other.vbs_zero_thread_processes))
            return false;
        if (registry_blocks == null) {
            if (other.registry_blocks != null)
                return false;
        } else if (!registry_blocks.equals(other.registry_blocks))
            return false;
        if (telemetry_tasks == null) {
            if (other.telemetry_tasks != null)
                return false;
        } else if (!telemetry_tasks.equals(other.telemetry_tasks))
            return false;
        if (critical_processes == null) {
            if (other.critical_processes != null)
                return false;
        } else if (!critical_processes.equals(other.critical_processes))
            return false;
        if (telemetry_processes == null) {
            if (other.telemetry_processes != null)
                return false;
        } else if (!telemetry_processes.equals(other.telemetry_processes))
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "RuleDefinitionDto [version=" + version + ", os_struct_sizes=" + os_struct_sizes
                + ", vbs_zero_thread_processes=" + vbs_zero_thread_processes + ", registry_blocks=" + registry_blocks
                + ", telemetry_tasks=" + telemetry_tasks + ", critical_processes=" + critical_processes
                + ", telemetry_processes=" + telemetry_processes + "]";
    }
}