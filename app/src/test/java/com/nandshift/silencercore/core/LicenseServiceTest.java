/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class LicenseServiceTest {

    @Test
    void testGetInstanceAndInitialize() throws Exception {
        LicenseService.initialize();
        LicenseService service = LicenseService.getInstance();
        assertNotNull(service);
    }

    @Test
    void testActivateLicense() throws Exception {
        LicenseService.initialize();
        LicenseService service = LicenseService.getInstance();
        assertFalse(service.activateLicense("any"));
    }

    @Test
    void testIsValidLicense() throws Exception {
        LicenseService.initialize();
        LicenseService service = LicenseService.getInstance();
        assertFalse(service.isValidLicense());
    }

    @Test
    void testSaveAndLoadLicenseKey() throws Exception {
        LicenseService.initialize();
        LicenseService service = LicenseService.getInstance();
        String original = service.getLicenseKey();
        try {
            assertTrue(service.saveLicenseKey("test-key-123"));
            assertEquals("test-key-123", service.getLicenseKey());
            assertTrue(service.loadLicenseKey());
            assertEquals("test-key-123", service.getLicenseKey());
        } finally {
            if (original != null) {
                service.saveLicenseKey(original);
            }
        }
    }
}
