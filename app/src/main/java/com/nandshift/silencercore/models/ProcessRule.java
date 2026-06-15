/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models;

public enum ProcessRule {
    CRITICAL,        
    FIXED_SAFE,      
    CUSTOM_SAFE,        
    TELEMETRY_SAFE,   // telemetry in safe list
    INHERITED_SAFE,
    TARGET,           
    TELEMETRY_TARGET, // telemetry in target list 
    TELEMETRY,         
    BLANK              
}
