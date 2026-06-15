/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui.models;

import com.nandshift.silencercore.models.ActiveRules;
import com.nandshift.silencercore.models.json.LatestReleaseDto;

public record CheckForUpdateResult(boolean isAppVersionCheckSucceeded, LatestReleaseDto latestReleaseDto,
        boolean isUpdaterSucceeded, ActiveRules rules) {

}
