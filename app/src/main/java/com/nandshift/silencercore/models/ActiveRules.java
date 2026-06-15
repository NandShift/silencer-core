/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models;

import java.util.List;
import java.util.Set;

public class ActiveRules {

    public final String version;
    public final OSStructSize osStructSize;
    public final Set<String> vbsZeroThreadProcesses;
    public final List<RegistryRule> registryRules;
    public final List<TelemetryTask> telemetryTasks;
    public final Set<String> criticalProcesses;
    public final Set<String> telemetryProcesses;

    public ActiveRules(String version, OSStructSize osStructSize, Set<String> vbsZeroThreadProcesses,
            List<RegistryRule> registryRules, List<TelemetryTask> telemetryTasks,
            Set<String> criticalProcesses, Set<String> telemetryProcesses) {
        this.version = version;
        this.osStructSize = osStructSize;
        this.vbsZeroThreadProcesses = vbsZeroThreadProcesses;
        this.registryRules = registryRules;
        this.telemetryTasks = telemetryTasks;
        this.criticalProcesses = criticalProcesses;
        this.telemetryProcesses = telemetryProcesses;
    }

    @Override
    public String toString() {
        return "ActiveRules [version=" + version + ", osStructSize=" + osStructSize + ", vbsZeroThreadProcesses="
                + vbsZeroThreadProcesses + ", registryRules=" + registryRules + ", telemetryTasks=" + telemetryTasks
                + ", criticalProcesses=" + criticalProcesses + ", telemetryProcesses=" + telemetryProcesses + "]";
    }
}