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
 * This exception is used when SpNative#checkProcessSuspendCount fails.
 */
public class CheckProcessSuspendCountException extends Exception {
    public CheckProcessSuspendCountException() {
        super();
    }

    public CheckProcessSuspendCountException(String message) {
        super(message);
    }

    public CheckProcessSuspendCountException(String message, Throwable cause) {
        super(message, cause);
    }

    public CheckProcessSuspendCountException(Throwable cause) {
        super(cause);
    }
}