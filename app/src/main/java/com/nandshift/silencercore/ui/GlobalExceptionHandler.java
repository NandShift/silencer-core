/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;

import javafx.application.Platform;

public class GlobalExceptionHandler implements Thread.UncaughtExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Override
    public void uncaughtException(Thread t, Throwable e) {
        LOGGER.error("CRITICAL: Uncaught exception in thread {}: {}", t.getName(), e.getMessage(), e);

        // Ensure the UI update happens on the JavaFX Application Thread
        if (Platform.isFxApplicationThread()) {
            SilencerCore.showFatalErrorDialog(t, e.getMessage(), e);
            SilencerCore.waitAndHalt();
        } else {
            Platform.runLater(() -> {
                SilencerCore.showFatalErrorDialog(t, e.getMessage(), e);
                SilencerCore.waitAndHalt();
            });
        }
    }
}
