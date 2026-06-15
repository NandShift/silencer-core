/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.exceptions;

/**
 * This exception is used when Kernel32#getProcessTimes fails.
 */
public class GetProcessTimesException extends Exception {
    GetProcessTimesException() {
        super();
    }

    public GetProcessTimesException(String message) {
        super(message);
    }

    public GetProcessTimesException(String message, Throwable cause) {
        super(message, cause);
    }

    public GetProcessTimesException(Throwable cause) {
        super(cause);
    }
}
