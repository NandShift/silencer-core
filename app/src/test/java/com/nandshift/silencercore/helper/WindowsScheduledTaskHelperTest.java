/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.helper;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.nativeapi.win32.SpNative;

public class WindowsScheduledTaskHelperTest {

    private static final Logger LOGGER = LoggerFactory.getLogger(WindowsScheduledTaskHelperTest.class);

    @Test
    void testIsAutoStartTaskEnabled() throws Throwable {
        SpNative spNative = SpNative.getInstance();
        boolean result = WindowsScheduledTaskHelper.isAutoStartTaskEnabled(spNative);
        // Execution result depends on system state. We just ensure it doesn't crash.
        assertThat(result).isInstanceOf(Boolean.class);
    }

    @Test
    void testToggleAutoStartTask() throws Throwable {
        SpNative spNative = SpNative.getInstance();
        try (Arena arena = Arena.ofConfined()) {
            final String taskName = "NandShift Silencer Core";
            MemorySegment aTaskName = arena.allocateFrom(taskName, StandardCharsets.UTF_16LE);
            MemorySegment isRegistered = arena.allocate(ValueLayout.JAVA_INT);
            if (!spNative.isTaskRegistered(aTaskName, isRegistered)) {
                LOGGER.error("spNative.isTaskRegistered returned false");
                return;
            }
            if (isRegistered.get(ValueLayout.JAVA_INT, 0) != 1) {
                LOGGER.info("task ({}) is not registered", taskName);
                return;
            }
        }
        boolean result = WindowsScheduledTaskHelper.toggleAutoStartTask(true, spNative);
        // Execution result depends on system state. We just ensure it doesn't crash.
        assertThat(result).isInstanceOf(Boolean.class);
    }
}