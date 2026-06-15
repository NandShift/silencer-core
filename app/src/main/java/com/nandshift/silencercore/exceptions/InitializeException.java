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
 * This exception is used when initializing singletons fails.
 */
public class InitializeException extends Exception {
    private final String className;
    
    public InitializeException(String className) {
        super();
        this.className = className;
    }

    public InitializeException(String className, String message) {
        super(message);
        this.className = className;
    }

    public InitializeException(String className,Throwable cause) {
        super(cause);
        this.className = className;
    }

    public InitializeException(String className, String message, Throwable cause) {
        super(message, cause);
        this.className = className;
    }

    public String getClassName() {
        return className;
    }
}
