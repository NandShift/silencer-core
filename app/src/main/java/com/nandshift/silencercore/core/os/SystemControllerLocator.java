/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core.os;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SystemControllerLocator {
    private static final Logger LOGGER = LoggerFactory.getLogger(SystemControllerLocator.class);
    private static SystemController instance;

    public static synchronized SystemController getController() {
        if (instance == null) {
            SystemController controller = null;
            String className = System.getProperty("controller");
            if (className != null) {
                controller = instantiate("com.nandshift.silencercore.core.os." + className);
            }
            if (controller != null && !(controller instanceof WindowsSystemController)) {
                LOGGER.warn("=====================================================");
                LOGGER.warn(" RUNNING IN DEVELOPMENT MODE: Using " + className);
                LOGGER.warn("=====================================================");
                instance = controller;
            } else {
                instance = WindowsSystemController.getInstance();
            }
        }
        return instance;
    }

    private static SystemController instantiate(String className) {
        try {
            Class<?> clazz = Class.forName(className);
            return (SystemController) clazz.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            LOGGER.error("Failed to instantiate " + className, e);
            return null;
        }
    }
}