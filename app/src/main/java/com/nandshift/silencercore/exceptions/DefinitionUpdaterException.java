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
 * This exception is used when DefinitionUpdater encounters network errors or payloads are invalid.
 */
public class DefinitionUpdaterException extends Exception {
    public DefinitionUpdaterException() {
        super();
    }

    public DefinitionUpdaterException(String message) {
        super(message);
    }

    public DefinitionUpdaterException(String message, Throwable cause) {
        super(message, cause);
    }

    public DefinitionUpdaterException(Throwable cause) {
        super(cause);
    }
}
