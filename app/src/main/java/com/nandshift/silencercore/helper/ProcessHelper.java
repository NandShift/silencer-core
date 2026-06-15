/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.helper;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;

public class ProcessHelper {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessHelper.class);

    public static String getFullPathFromPid(int pid, Kernel32 kernel32) {
        MemorySegment hProcess = null;
        Arena arena = Arena.ofConfined();
        try {
            hProcess = kernel32.openProcess(
                    Win32Const.ProcessAccess.PROCESS_QUERY_LIMITED_INFORMATION,
                    false,
                    pid);

            if (hProcess == null || MemorySegment.NULL.equals(hProcess)) {
                int errorCode = kernel32.getLastError();
                LOGGER.warn("OpenProcess failed with PID: {}, error code: {} - {}", pid, errorCode,
                        MiscHelper.getErrorMessage(errorCode, kernel32));
                return null;
            }

            final int nSize = 1024;
            MemorySegment pathBuffer = arena.allocate(nSize * 2 + 2);
            pathBuffer.fill((byte) 0);
            MemorySegment sizeBuffer = arena.allocate(ValueLayout.JAVA_INT);
            sizeBuffer.set(ValueLayout.JAVA_INT, 0, nSize);

            if (kernel32.queryFullProcessImageNameW(hProcess, 0, pathBuffer, sizeBuffer)) {
                int charsWritten = sizeBuffer.get(ValueLayout.JAVA_INT, 0);
                return pathBuffer.asSlice(0, (charsWritten * 2L) + 2).getString(0, StandardCharsets.UTF_16LE);
            } else {
                int errorCode = kernel32.getLastError();
                LOGGER.warn("QueryFullProcessImageNameW failed with PID: {}, error code: {} - {}", pid, errorCode,
                        MiscHelper.getErrorMessage(errorCode, kernel32));
            }
        } catch (Throwable e) {
            LOGGER.error("GetFullPathFromPid failed with PID: {}.", pid, e);
        } finally {
            kernel32.closeHandleSilently(hProcess);
            arena.close();
        }
        return null;
    }

    private ProcessHelper() {
    }

}