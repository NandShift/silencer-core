/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EnabledOnOs(OS.WINDOWS)
public class Advapi32Test {
    private static final Logger LOGGER = LoggerFactory.getLogger(Advapi32Test.class);

    @Test
    void testRegistryRead() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Advapi32 advapi32 = Advapi32.getInstance();

            MemorySegment hKeyCurrentUser = MemorySegment
                    .ofAddress(Win32Const.RegistryKey.HKEY_CURRENT_USER.getValue());
            MemorySegment subKey = arena.allocateFrom("Control Panel\\Desktop", StandardCharsets.UTF_16LE);
            MemorySegment phkResult = arena.allocate(ValueLayout.ADDRESS);

            // Open Key
            boolean openResult = advapi32.regOpenKeyExW(
                    hKeyCurrentUser,
                    subKey,
                    0,
                    Win32Const.RegistryKeyAccess.KEY_READ,
                    phkResult);
            assertTrue(openResult, "Should be able to open HKCU\\Control Panel\\Desktop");

            MemorySegment hKey = phkResult.get(ValueLayout.ADDRESS, 0);
            assertNotEquals(MemorySegment.NULL, hKey);

            // Read Value
            MemorySegment pdwType = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment valueName = arena.allocateFrom("WallPaper", StandardCharsets.UTF_16LE);
            MemorySegment pvData = arena.allocate(4096);
            MemorySegment pcbData = arena.allocate(ValueLayout.JAVA_INT);
            pcbData.set(ValueLayout.JAVA_INT, 0, 4096);

            boolean getResult = advapi32.regGetValueW(
                    hKey,
                    MemorySegment.NULL,
                    valueName,
                    Win32Const.RegGetValueFlags.RRF_RT_ANY,
                    pdwType,
                    pvData,
                    pcbData);
            assertTrue(getResult, "Should be able to read WallPaper value");

            int dataSize = pcbData.get(ValueLayout.JAVA_INT, 0);
            assertTrue(dataSize > 0);

            String readValue = new String(pvData.asSlice(0, dataSize).toArray(ValueLayout.JAVA_BYTE),
                    StandardCharsets.UTF_16LE);
            int nullIndex = readValue.indexOf('\0');
            if (nullIndex >= 0) {
                readValue = readValue.substring(0, nullIndex);
            }
            LOGGER.debug("WallPaper: {}", readValue);

            // Close Key
            boolean closeResult = advapi32.regCloseKey(hKey);
            assertTrue(closeResult, "Should be able to close key");
        }
    }

    @Test
    void testRegistryWriteFailWithoutPermission() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Advapi32 advapi32 = Advapi32.getInstance();

            MemorySegment hKeyCurrentUser = MemorySegment
                    .ofAddress(Win32Const.RegistryKey.HKEY_CURRENT_USER.getValue());
            MemorySegment phkResult = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment subKey = arena.allocateFrom("Control Panel\\Desktop", StandardCharsets.UTF_16LE);

            // Open with READ only
            boolean openResult = advapi32.regOpenKeyExW(
                    hKeyCurrentUser,
                    subKey,
                    0,
                    Win32Const.RegistryKeyAccess.KEY_READ,
                    phkResult);
            assertTrue(openResult);
            MemorySegment hKey = phkResult.get(ValueLayout.ADDRESS, 0);

            // Try to write
            MemorySegment valueName = arena.allocateFrom("TestWriteValue", StandardCharsets.UTF_16LE);
            MemorySegment lpData = arena.allocateFrom("Test", StandardCharsets.UTF_16LE);

            boolean writeResult = advapi32.regSetValueExW(
                    hKey,
                    valueName,
                    0,
                    Win32Const.RegistryValueType.REG_SZ,
                    lpData,
                    (int) lpData.byteSize());

            // Should fail because we only asked for KEY_READ
            assertFalse(writeResult, "Should fail to write with read-only handle");

            advapi32.regCloseKey(hKey);
        }
    }

    /**
     * Target Key Path: SOFTWARE\NandShift\SilencerCore
     * Root Hive: HKEY_CURRENT_USER (Requires Administrator privileges to write).
     * Value Name: TEST_KEY
     * Data Type: REG_DWORD
     * 
     * @throws Throwable
     */
    @Test
    void testRegistryWrite() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Advapi32 advapi32 = Advapi32.getInstance();

            MemorySegment hKeyCurrentUser = MemorySegment
                    .ofAddress(Win32Const.RegistryKey.HKEY_CURRENT_USER.getValue());
            MemorySegment phkResult = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment subKey = arena.allocateFrom("SOFTWARE\\NandShift\\SilencerCore", StandardCharsets.UTF_16LE);
            MemorySegment valueName = arena.allocateFrom("TEST_KEY", StandardCharsets.UTF_16LE);
            int testValue = 12345;

            // Open Key (Write)
            boolean openResult = advapi32.regOpenKeyExW(
                    hKeyCurrentUser,
                    subKey,
                    0,
                    Win32Const.RegistryKeyAccess.KEY_WRITE,
                    phkResult);

            if (!openResult) {
                LOGGER.warn("Current process cannot open registry key. So skip the unit test.");
                return;
            }

            MemorySegment hKey = phkResult.get(ValueLayout.ADDRESS, 0);
            assertNotEquals(MemorySegment.NULL, hKey);

            // Write Value
            MemorySegment lpData = arena.allocate(ValueLayout.JAVA_INT);
            lpData.set(ValueLayout.JAVA_INT, 0, testValue);

            boolean writeResult = advapi32.regSetValueExW(
                    hKey,
                    valueName,
                    0,
                    Win32Const.RegistryValueType.REG_DWORD,
                    lpData,
                    (int) lpData.byteSize());
            assertTrue(writeResult, "Should be able to write value");

            advapi32.regCloseKey(hKey);

            // Verify (Read)
            phkResult = arena.allocate(ValueLayout.ADDRESS);
            openResult = advapi32.regOpenKeyExW(
                    hKeyCurrentUser,
                    subKey,
                    0,
                    Win32Const.RegistryKeyAccess.KEY_READ,
                    phkResult);
            assertTrue(openResult);
            hKey = phkResult.get(ValueLayout.ADDRESS, 0);

            MemorySegment pdwType = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment pvData = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment pcbData = arena.allocate(ValueLayout.JAVA_INT);
            pcbData.set(ValueLayout.JAVA_INT, 0, 4);

            boolean getResult = advapi32.regGetValueW(
                    hKey,
                    MemorySegment.NULL,
                    valueName,
                    Win32Const.RegGetValueFlags.RRF_RT_ANY,
                    pdwType,
                    pvData,
                    pcbData);
            assertTrue(getResult);
            assertEquals(testValue, pvData.get(ValueLayout.JAVA_INT, 0));

            advapi32.regCloseKey(hKey);
        }
    }

    @Test
    void testRegistryWriteString() throws Throwable {
        MemorySegment hKey = null;
        Arena arena = Arena.ofConfined();
        Advapi32 advapi32 = Advapi32.getInstance();
        try {
            hKey = MemorySegment
                    .ofAddress(Win32Const.RegistryKey.HKEY_CURRENT_USER.getValue());
            MemorySegment lpSubKey = arena.allocateFrom("SOFTWARE\\NandShift\\SilencerCore",
                    StandardCharsets.UTF_16LE);
            MemorySegment phkResult = arena.allocate(ValueLayout.ADDRESS);
            boolean result = advapi32.regCreateKeyExW(
                    hKey, lpSubKey, 0, MemorySegment.NULL, 0, Win32Const.RegistryKeyAccess.KEY_WRITE,
                    MemorySegment.NULL,
                    phkResult, MemorySegment.NULL);
            if (!result) {
                LOGGER.warn("Current process cannot create registry key. So skip the unit test.");
                return;
            }
            hKey = phkResult.get(ValueLayout.ADDRESS, 0);
            final String testKey = "TEST_KEY_FOR_STR";
            final String testValue = "TestValueテスト";
            MemorySegment lpValueName = arena.allocateFrom(testKey, StandardCharsets.UTF_16LE);
            MemorySegment lpData = arena.allocateFrom(testValue, StandardCharsets.UTF_16LE);
            result = advapi32.regSetValueExW(
                    hKey,
                    lpValueName,
                    0,
                    Win32Const.RegistryValueType.REG_SZ,
                    lpData,
                    (int) lpData.byteSize());
            assertTrue(result, "Should be able to write value");

            MemorySegment pdwType = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment pvData = arena.allocate(1024);
            MemorySegment pcbData = arena.allocate(ValueLayout.JAVA_INT);
            pvData.fill((byte) 0);
            pcbData.set(ValueLayout.JAVA_INT, 0, 1024);

            result = advapi32.regOpenKeyExW(hKey, MemorySegment.NULL, 0, Win32Const.RegistryKeyAccess.KEY_READ,
                    phkResult);
            hKey = phkResult.get(ValueLayout.ADDRESS, 0);
            result = advapi32.regGetValueW(
                    hKey,
                    MemorySegment.NULL,
                    lpValueName,
                    Win32Const.RegGetValueFlags.RRF_RT_REG_SZ,
                    pdwType,
                    pvData,
                    pcbData);
            int size = pcbData.get(ValueLayout.JAVA_INT, 0);
            LOGGER.debug("size: {}", size);
            assertTrue(size > 0);
            String readValue = pvData.getString(0, StandardCharsets.UTF_16LE);
            LOGGER.debug("{}: {}", testKey, readValue);
            assertEquals(testValue, readValue);
        } finally {
            advapi32.regCloseKeySilently(hKey);
            arena.close();
        }
    }

    @Test
    void testRegistryCreateKey() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Advapi32 advapi32 = Advapi32.getInstance();

            MemorySegment hKeyCurrentUser = MemorySegment
                    .ofAddress(Win32Const.RegistryKey.HKEY_CURRENT_USER.getValue());
            MemorySegment phkResult = arena.allocate(ValueLayout.ADDRESS);
            String subKeyPath = "Software\\NandShift\\SilencerCoreTest";
            MemorySegment lpSubKey = arena.allocateFrom(subKeyPath, StandardCharsets.UTF_16LE);
            MemorySegment lpdwDisposition = arena.allocate(ValueLayout.JAVA_INT);

            // Create Key
            boolean createResult = advapi32.regCreateKeyExW(
                    hKeyCurrentUser,
                    lpSubKey,
                    0,
                    MemorySegment.NULL,
                    0,
                    Win32Const.RegistryKeyAccess.KEY_ALL_ACCESS,
                    MemorySegment.NULL,
                    phkResult,
                    lpdwDisposition);

            assertTrue(createResult, "Should be able to create " + subKeyPath);
            MemorySegment hKey = phkResult.get(ValueLayout.ADDRESS, 0);
            assertNotEquals(MemorySegment.NULL, hKey);

            // Close Key
            boolean closeResult = advapi32.regCloseKey(hKey);
            assertTrue(closeResult, "Should be able to close key");

            // Verify existence by opening it
            phkResult = arena.allocate(ValueLayout.ADDRESS);
            boolean openResult = advapi32.regOpenKeyExW(
                    hKeyCurrentUser,
                    lpSubKey,
                    0,
                    Win32Const.RegistryKeyAccess.KEY_READ,
                    phkResult);
            assertTrue(openResult, "Key should exist and be openable");
            hKey = phkResult.get(ValueLayout.ADDRESS, 0);
            advapi32.regCloseKey(hKey);

            // Clean up: Delete Key
            boolean deleteResult = advapi32.regDeleteKeyW(hKeyCurrentUser, lpSubKey);
            assertTrue(deleteResult, "Should be able to delete " + subKeyPath);

            // Verify deletion
            phkResult = arena.allocate(ValueLayout.ADDRESS);
            openResult = advapi32.regOpenKeyExW(
                    hKeyCurrentUser,
                    lpSubKey,
                    0,
                    Win32Const.RegistryKeyAccess.KEY_READ,
                    phkResult);
            assertFalse(openResult, "Key should no longer exist");
        }
    }

    @Test
    void testSidAndTokenMembership() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Advapi32 advapi32 = Advapi32.getInstance();

            // 1. Create Well Known SID (WinBuiltinAdministratorsSid = 26)
            MemorySegment cbSid = arena.allocate(ValueLayout.JAVA_INT);
            cbSid.set(ValueLayout.JAVA_INT, 0, 0);

            // First call to get required size
            advapi32.createWellKnownSid(Win32Const.WellKnownSidType.BUILTIN_ADMINISTRATORS_SID, MemorySegment.NULL,
                    MemorySegment.NULL, cbSid);
            int sizeNeeded = cbSid.get(ValueLayout.JAVA_INT, 0);
            assertTrue(sizeNeeded > 0);

            MemorySegment pSid = arena.allocate(sizeNeeded);
            boolean createResult = advapi32.createWellKnownSid(Win32Const.WellKnownSidType.BUILTIN_ADMINISTRATORS_SID,
                    MemorySegment.NULL, pSid, cbSid);
            assertTrue(createResult, "Should be able to create Builtin Administrators SID");

            // 2. Check Token Membership
            MemorySegment pIsMember = arena.allocate(ValueLayout.JAVA_INT);
            boolean checkResult = advapi32.checkTokenMembership(MemorySegment.NULL, pSid, pIsMember);
            assertTrue(checkResult, "CheckTokenMembership should succeed");

            int isMember = pIsMember.get(ValueLayout.JAVA_INT, 0);
            LOGGER.debug("Is current user member of Administrators? {}", isMember != 0);
            // We don't assert isMember value because it depends on the environment (admin or not)
        }
    }

    @Test
    void testGetLastErrorFailure() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Advapi32 advapi32 = Advapi32.getInstance();

            // CheckTokenMembership with invalid token to trigger SetLastError
            MemorySegment pIsMember = arena.allocate(ValueLayout.JAVA_INT);
            boolean checkResult = advapi32.checkTokenMembership(MemorySegment.ofAddress(12345), MemorySegment.NULL,
                    pIsMember);

            assertFalse(checkResult);
            int lastError = advapi32.getLastError();
            assertTrue(lastError != 0, "GetLastError should return non-zero error code on failure");
        }
    }
}
