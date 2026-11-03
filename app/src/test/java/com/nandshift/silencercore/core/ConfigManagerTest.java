/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.models.Config;
import com.nandshift.silencercore.models.KeyValuePair;
import com.nandshift.silencercore.models.Language;
import com.nandshift.silencercore.models.Theme;
import com.nandshift.silencercore.nativeapi.win32.Advapi32;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.SpNative;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ConfigManagerTest {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigManagerTest.class);

    private static Path configPath;
    private static Path backupPath;
    private static boolean backedUp = false;

    @BeforeAll
    static void setup() throws Exception {
        ConfigManager.initializeForProxySettings();
        CustomHttpClient.initialize(ConfigManager.getInstanceForProxySettings());
        LicenseService.initialize();
        SystemState.initialize(LicenseService.getInstance(), Advapi32.getInstance(), Kernel32.getInstance());
        DefinitionUpdater.initialize(CustomHttpClient.getInstance(), SystemState.getInstance());
        TelemetryBlocker.initialize(RuleEngine.getInstanceForTelemetryBlocker(), Advapi32.getInstance(),
                Kernel32.getInstance(), SpNative.getInstance());
        RuleEngine.initialize(LicenseService.getInstance(), DefinitionUpdater.getInstance(),
                SystemState.getInstance(), TelemetryBlocker.getInstance(), SpNative.getInstance(),
                Kernel32.getInstance());
        ConfigManager.initialize(LicenseService.getInstance(), RuleEngine.getInstance());
        ConfigManager manager = ConfigManager.getInstance();

        // Use reflection to get the config file path since it's private
        Method getFilePathMethod = ConfigManager.class.getDeclaredMethod("getConfigFilePath");
        getFilePathMethod.setAccessible(true);
        String filePathString = (String) getFilePathMethod.invoke(manager);
        configPath = Paths.get(filePathString);
        backupPath = Paths.get(filePathString + ".bak");

        if (Files.exists(configPath)) {
            LOGGER.debug("Backing up config file: {}", configPath);
            Files.copy(configPath, backupPath, StandardCopyOption.REPLACE_EXISTING);
            backedUp = true;
        } else {
            LOGGER.debug("Config file not found, no backup needed: {}", configPath);
        }
    }

    @AfterAll
    static void teardown() throws IOException {
        if (backedUp) {
            LOGGER.debug("Restoring config file from backup: {}", backupPath);
            Files.move(backupPath, configPath, StandardCopyOption.REPLACE_EXISTING);
        } else {
            LOGGER.debug("Deleting temporary config file: {}", configPath);
            Files.deleteIfExists(configPath);
        }
    }

    @Test
    @Order(1)
    void testGetInstance() {
        ConfigManager manager1 = ConfigManager.getInstance();
        ConfigManager manager2 = ConfigManager.getInstance();
        assertNotNull(manager1);
        assertEquals(manager1, manager2, "ConfigManager should be a singleton");
    }

    @Test
    @Order(2)
    void testDefaultValues() {
        ConfigManager manager = ConfigManager.getInstance();
        assertTrue(manager.getMaxCapacityOfProcessList() > 0);
        assertTrue(manager.getDashboardRefreshInterval() > 0);
        assertNotNull(manager.getLanguage());
        assertNotNull(manager.getLocale());
    }

    @Test
    @Order(3)
    void testSaveAndLoadConfig() throws Exception {
        ConfigManager manager = ConfigManager.getInstance();

        // Ensure the config directory exists
        File dir = configPath.getParent().toFile();
        if (!dir.exists()) {
            dir.mkdirs();
        }

        Config config = new Config();
        List<KeyValuePair<String, String>> targets = new ArrayList<>();
        targets.add(new KeyValuePair<>("testProcess.exe", "TestProcess.exe"));
        config.setTargetList(targets);

        List<KeyValuePair<String, String>> safeList = new ArrayList<>();
        safeList.add(new KeyValuePair<>("safeProcess.exe", "SafeProcess.exe"));
        config.setCustomSafeList(safeList);

        // Test saving
        assertTrue(manager.saveConfig(config), "Saving config should return true");
        assertTrue(Files.exists(configPath), "Config file should exist after saving");

        // Load again to verify
        assertTrue(manager.loadConfig(), "Loading config should return true");

        // Verify
        assertTrue(manager.getTargetListMap().containsKey("testProcess.exe"),
                "Target list should contain testProcess.exe");
        assertTrue(manager.getCustomSafeListMap().containsKey("safeProcess.exe"),
                "Custom safe list should contain safeProcess.exe");
    }

    @Test
    @Order(4)
    void testGetLocale() {
        ConfigManager manager = ConfigManager.getInstance();
        Locale locale = manager.getLocale();
        assertNotNull(locale);
        assertEquals(manager.getLanguage().toString().toLowerCase(), locale.toLanguageTag(),
                "Locale should match language tag");
    }

    @Test
    @Order(5)
    void testIncreaseMaxCapacityOfProcessList() {
        ConfigManager manager = ConfigManager.getInstance();
        int initial = manager.getMaxCapacityOfProcessList();
        int increased = manager.increaseMaxCapacityOfProcessList();
        assertTrue(increased > initial);
        assertEquals((int) (initial * ConfigManager.MAX_CAPACITY_PROCESS_LIST_FACTOR), increased);
    }

    @Test
    @Order(6)
    void testResetProTierConfig() {
        ConfigManager manager = ConfigManager.getInstance();
        manager.resetProTierConfig();
        assertNotNull(manager.getTheme());
    }

    @Test
    @Order(7)
    void testSaveConfigFull() {
        ConfigManager manager = ConfigManager.getInstance();
        Config config = new Config();
        config.setTheme(Theme.DARK);
        config.setLanguage(Language.JA);
        config.setAutoStart(true);
        config.setDashboardRefreshInterval(3000);
        config.setAutoFreezeOnTarget(true);
        config.setAutoRamDrop(true);
        config.setPanicResumeInclTelemetry(true);
        config.setPanicResumeInclTarget(true);
        config.setKeepConfigOnUninstall(true);
        config.setEnableProxy(true);
        config.setProxyHost("127.0.0.1");
        config.setProxyPort(8080);
        config.setProxyUsername("user");
        config.setProxyPassword("pass");

        assertTrue(manager.saveConfig(config));

        assertEquals(Theme.DARK, manager.getTheme());
        assertEquals(Language.JA, manager.getLanguage());
        assertTrue(manager.isAutoStart());
        assertEquals(3000, manager.getDashboardRefreshInterval());
        assertTrue(manager.isAutoFreezeOnTarget());
        assertTrue(manager.isAutoRamDrop());
        assertTrue(manager.isPanicResumeInclTelemetry());
        assertTrue(manager.isPanicResumeInclTarget());
        assertTrue(manager.isKeepConfigOnUninstall());
        assertTrue(manager.isEnableProxy());
        assertEquals("127.0.0.1", manager.getProxyHost());
        assertEquals(8080, manager.getProxyPort());
        assertEquals("user", manager.getProxyUsername());
        assertEquals("pass", manager.getProxyPassword());
    }

    @Test
    @Order(8)
    void testValidationIntervals() {
        ConfigManager manager = ConfigManager.getInstance();
        Config config = new Config();
        // Values outside min/max limits
        config.setDashboardRefreshInterval(10); // Too low
        manager.saveConfig(config);

        // Use loadConfig to trigger validation
        manager.loadConfig();

        // Should be reset to defaults defined in ConfigManager
        assertEquals(2000, manager.getDashboardRefreshInterval());
    }

    @Test
    @Order(9)
    void testGetInstanceForProxySettings() {
        ConfigManager proxyManager = ConfigManager.getInstanceForProxySettings();
        assertNotNull(proxyManager);
    }

    @Test
    @Order(10)
    void testGetLists() {
        ConfigManager manager = ConfigManager.getInstance();
        assertNotNull(manager.getTargetList());
        assertNotNull(manager.getCustomSafeList());
    }
}
