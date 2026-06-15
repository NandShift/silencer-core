/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.ResourceBundle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.nativeapi.win32.Advapi32;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;

/**
 * Manages the states within the application scope.
 * 
 */
public class SystemState {
    private static final Logger LOGGER = LoggerFactory.getLogger(SystemState.class);
    private static final String KEY_APP_VERSION = "app.version";

    private LicenseService licenseService;
    private Advapi32 advapi32;
    private Kernel32 kernel32;
    private boolean isAdmin;
    private boolean isProUser;
    private String appVersion;

    private static final SystemState INSTANCE = new SystemState();

    private SystemState() {
    }

    public static SystemState getInstance() {
        if (INSTANCE.advapi32 == null) {
            throw new IllegalStateException("SystemState is not initialized yet.");
        }
        return INSTANCE;
    }

    public static void initialize(LicenseService licenseService, Advapi32 advapi32, Kernel32 kernel32) throws InitializeException {
        try {
            LOGGER.info("Initializing SystemState...");
            INSTANCE.licenseService = licenseService;
            INSTANCE.advapi32 = advapi32;
            INSTANCE.kernel32 = kernel32;
            INSTANCE.appVersion = ResourceBundle.getBundle(SilencerCore.VERSION_PROPERTIES).getString(KEY_APP_VERSION);
            INSTANCE.isAdmin = INSTANCE.checkAdmin();
            LOGGER.info("SystemState.isAdmin: {}.", INSTANCE.isAdmin);
            INSTANCE.updateUserStatus();
            LOGGER.info("SystemState initialized.");
        } catch (Throwable e) {
            throw new InitializeException(SystemState.class.getName(), e);
        }

    }

    public boolean isAdmin() {
        return isAdmin;
    }

    private boolean checkAdmin() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {

            MemorySegment pSid = arena.allocate(Win32Const.MAX_SID_SIZE);
            MemorySegment cbSid = arena.allocate(ValueLayout.JAVA_INT);
            cbSid.set(ValueLayout.JAVA_INT, 0, Win32Const.MAX_SID_SIZE);

            if (!advapi32.createWellKnownSid(Win32Const.WellKnownSidType.BUILTIN_ADMINISTRATORS_SID,
                    MemorySegment.NULL, pSid, cbSid)) {
                int lastError = advapi32.getLastError();
                LOGGER.error("CreateWellKnownSid failed with error code: {} - {}", lastError,
                        MiscHelper.getErrorMessage(lastError, kernel32));
                return false;
            }

            MemorySegment isMember = arena.allocate(ValueLayout.JAVA_INT);
            if (!advapi32.checkTokenMembership(MemorySegment.NULL, pSid, isMember)) {
                int lastError = advapi32.getLastError();
                LOGGER.error("CheckTokenMembership failed with error code: {} - {}", lastError,
                        MiscHelper.getErrorMessage(lastError, kernel32));
                return false;
            }
            return isMember.get(ValueLayout.JAVA_INT, 0) != Win32Const.C_BOOL_FALSE;
        }
    }

    public void updateUserStatus() {
        isProUser = licenseService.isValidLicense();
        LOGGER.info("SystemState.isProUser: {}.", INSTANCE.isProUser);
    }

    public boolean isProUser() {
        return isProUser;
    }

    public String getAppVersion() {
        return appVersion;
    }

    public String getFormattedAppVersion() {
        return "v" + appVersion;
    }
}
