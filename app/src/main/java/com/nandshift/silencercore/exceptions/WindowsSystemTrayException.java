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
 * This exception is used when WindowsSystemTray encounters an unrecoverable error while running.
 */
public class WindowsSystemTrayException extends RuntimeException {
    public WindowsSystemTrayException() {
        super();
    }

    public WindowsSystemTrayException(String message) {
        super(message);
    }

    public WindowsSystemTrayException(String message, Throwable cause) {
        super(message, cause);
    }

    public WindowsSystemTrayException(Throwable cause) {
        super(cause);
    }
}
