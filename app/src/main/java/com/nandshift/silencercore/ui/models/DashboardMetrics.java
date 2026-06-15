/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui.models;

import java.util.List;

import com.nandshift.silencercore.models.ProcessInfo;

public record DashboardMetrics(
        boolean isTelemetryBlocked,
        List<ProcessInfo> processList,
        int silencedCount,
        int reclaimedRamMb) {
}
