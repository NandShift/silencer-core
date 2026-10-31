/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models;

public enum ExitBehavior {
    RESUME_FROZEN,
    RESUME_FROZEN_LEAVE_TELEMETRY, 
    RESUME_FROZEN_TERM_TELEMETRY,
    TERM_FROZEN,
    LEAVE;
}
