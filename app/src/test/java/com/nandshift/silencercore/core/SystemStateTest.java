/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import org.junit.jupiter.api.Test;

import com.nandshift.silencercore.nativeapi.win32.Advapi32;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;

public class SystemStateTest {

    @SuppressWarnings("null")
    @Test
    void testInitializeAndCheckAdminTrue() throws Throwable {
        LicenseService licenseService = mock(LicenseService.class);
        Advapi32 advapi32 = mock(Advapi32.class);
        Kernel32 kernel32 = mock(Kernel32.class);

        when(licenseService.isLicenseValid()).thenReturn(true);
        when(advapi32.createWellKnownSid(any(Win32Const.WellKnownSidType.class), any(), any(), any())).thenReturn(true);
        when(advapi32.checkTokenMembership(any(), any(), any())).thenAnswer(invocation -> {
            MemorySegment isMember = invocation.getArgument(2);
            isMember.set(ValueLayout.JAVA_INT, 0, 1);
            return true;
        });

        SystemState.initialize(licenseService, advapi32, kernel32);
        SystemState state = SystemState.getInstance();

        assertNotNull(state);
        assertTrue(state.isAdmin());
        assertTrue(state.isProUser());
        assertNotNull(state.getAppVersion());
        assertNotNull(state.getFormattedAppVersion());
    }

    @SuppressWarnings("null")
    @Test
    void testCheckAdminCreateWellKnownSidFalse() throws Throwable {
        LicenseService licenseService = mock(LicenseService.class);
        Advapi32 advapi32 = mock(Advapi32.class);
        Kernel32 kernel32 = mock(Kernel32.class);

        when(advapi32.createWellKnownSid(any(Win32Const.WellKnownSidType.class), any(), any(), any()))
                .thenReturn(false);
        when(advapi32.getLastError()).thenReturn(5);

        SystemState.initialize(licenseService, advapi32, kernel32);
        assertFalse(SystemState.getInstance().isAdmin());
    }

    @SuppressWarnings("null")
    @Test
    void testCheckAdminCheckTokenMembershipFalse() throws Throwable {
        LicenseService licenseService = mock(LicenseService.class);
        Advapi32 advapi32 = mock(Advapi32.class);
        Kernel32 kernel32 = mock(Kernel32.class);

        when(advapi32.createWellKnownSid(any(Win32Const.WellKnownSidType.class), any(), any(), any())).thenReturn(true);
        when(advapi32.checkTokenMembership(any(), any(), any())).thenReturn(false);
        when(advapi32.getLastError()).thenReturn(5);

        SystemState.initialize(licenseService, advapi32, kernel32);
        assertFalse(SystemState.getInstance().isAdmin());
    }
}
