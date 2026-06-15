/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models;

public enum ErrorCode {
    PID_NOT_FOUND,
    OPEN_PROCESS_FAIL,
    IS_CRITICAL_PROCESS_FAIL,
    IS_CRITICAL_PROCESS,
    NT_SUSPEND_PROCESS_FAIL,
    NT_RESUME_PROCESS_FAIL,
    ALREADY_SUSPENDED,
    IS_NOT_SUSPENDED,
    PROTECTED_BY_SILENCER_PRO,
    PROTECTED_BY_USER,
    GET_PROCESS_TIMES_FAIL,
    UNKNOWN,
   ;
}
