/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.CaseInsensitiveLinkedHashMap;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.models.Config;
import com.nandshift.silencercore.models.ExitBehavior;
import com.nandshift.silencercore.models.KeyValuePair;
import com.nandshift.silencercore.models.Language;
import com.nandshift.silencercore.models.Theme;
import com.nandshift.silencercore.models.json.ConfigDto;
import com.nandshift.silencercore.models.json.KeyValuePairDto;
import com.squareup.moshi.JsonAdapter;
import com.squareup.moshi.Moshi;

public class ConfigManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigManager.class);

    private static final String KEY_CONFIG_FILENAME = "config.filename";
    private static final String KEY_MAX_CAPACITY_PROCESS_LIST = "max.capacity.process.list";
    private static final int DEFAULT_MAX_CAPACITY_PROCESS_LIST = 2000;
    public static final double MAX_CAPACITY_PROCESS_LIST_FACTOR = 1.5;
    private static final int MAX_PROCESS_NAME_LENGTH = 260;
    private static final String KEY_MAX_SAFE_LIST_SIZE = "max.safe.list.size";
    private static final int DEFAULT_MAX_SAFE_LIST_SIZE = 1000;
    private static final String KEY_MAX_TARGET_LIST_SIZE = "max.target.list.size";
    private static final int DEFAULT_MAX_TARGET_LIST_SIZE = 1000;

    private static final String KEY_DEFAULT_THEME = "default.theme";
    @NonNull
    private static final Theme DEFAULT_THEME = Theme.LIGHT;
    private static final String KEY_DEFAULT_LANGUAGE = "default.language";
    @NonNull
    private static final Language DEFAULT_LANGUAGE = Language.EN;
    public static final Locale DEFAULT_LOCALE = Locale.ENGLISH;
    private static final String KEY_DEFAULT_AUTO_START = "default.auto.start";
    private static final String KEY_DEFAULT_DASHBOARD_REFRESH_INTERVAL = "default.dashboard.refresh.interval";
    private static final int DEFAULT_DASHBOARD_REFRESH_INTERVAL = 2000;
    private static final String KEY_DEFAULT_AUTO_FREEZE_ON_TARGET = "default.auto.freeze.on.target";
    private static final String KEY_DEFAULT_CONTEXT_PROFILES_ENABLED = "default.context.profiles.enabled";
    private static final String KEY_DEFAULT_AUTOFREEZE_MONITORING_INTERVAL = "default.autofreeze.monitoring.interval";
    private static final int DEFAULT_AUTOFREEZE_MONITORING_INTERVAL = 15;
    private static final String KEY_DEFAULT_AUTOFREEZE_STARTUP_DELAY = "default.autofreeze.startup.delay";
    private static final int DEFAULT_AUTOFREEZE_STARTUP_DELAY = 30;
    private static final String KEY_DEFAULT_AUTO_RAM_DROP_DELAY = "default.auto.ram.drop.delay";
    private static final int DEFAULT_AUTO_RAM_DROP_DELAY = 60;

    private static final String KEY_DEFAULT_AUTO_RAM_DROP = "default.auto.ram.drop";
    private static final String KEY_DEFAULT_RESUME_INCL_TELEMETRY = "default.resume.incl.telemetry";
    private static final String KEY_DEFAULT_RESUME_INCL_TARGET = "default.resume.incl.target";
    private static final String KEY_DEFAULT_EXIT_BEHAVIOR = "default.exit.behavior";
    @NonNull
    private static final ExitBehavior DEFAULT_EXIT_BEHAVIOR = ExitBehavior.LEAVE;
    private static final String KEY_DEFAULT_KEEP_CONFIG_ON_UNINSTALL = "default.keep.config.on.uninstall";
    private static final String KEY_DEFAULT_ENABLE_PROXY = "default.enable.proxy";
    private static final String KEY_DEFAULT_PROXY_HOST = "default.proxy.host";
    private static final String KEY_DEFAULT_PROXY_PORT = "default.proxy.port";
    private static final int DEFAULT_PROXY_PORT = 8080;
    private static final String KEY_DEFAULT_PROXY_USERNAME = "default.proxy.username";
    private static final String KEY_DEFAULT_PROXY_PASSWORD = "default.proxy.password";
    private static final String KEY_DASHBOARD_REFRESH_INTERVAL_MIN = "dashboard.refresh.interval.min";
    private static final String KEY_DASHBOARD_REFRESH_INTERVAL_MAX = "dashboard.refresh.interval.max";
    private static final int DASHBOARD_REFRESH_INTERVAL_MIN = 1000;
    private static final int DASHBOARD_REFRESH_INTERVAL_MAX = 10000;

    private static final String KEY_AUTOFREEZE_MONITORING_INTERVAL_MIN = "autofreeze.monitoring.interval.min";
    private static final String KEY_AUTOFREEZE_MONITORING_INTERVAL_MAX = "autofreeze.monitoring.interval.max";
    private static final int AUTOFREEZE_MONITORING_INTERVAL_MIN = 5;
    private static final int AUTOFREEZE_MONITORING_INTERVAL_MAX = 60;
    private static final String KEY_AUTOFREEZE_STARTUP_DELAY_MIN = "autofreeze.startup.delay.min";
    private static final String KEY_AUTOFREEZE_STARTUP_DELAY_MAX = "autofreeze.startup.delay.max";
    private static final int AUTOFREEZE_STARTUP_DELAY_MIN = 10;
    private static final int AUTOFREEZE_STARTUP_DELAY_MAX = 100;
    private static final String KEY_AUTO_RAM_DROP_DELAY_MIN = "auto.ram.drop.delay.min";
    private static final String KEY_AUTO_RAM_DROP_DELAY_MAX = "auto.ram.drop.delay.max";
    private static final int AUTO_RAM_DROP_DELAY_MIN = 10;
    private static final int AUTO_RAM_DROP_DELAY_MAX = 300;
    private static final byte[] KEY = HexFormat.of().parseHex("23cd975128baa2f35d00d9045b74c0d8");
    private static final byte[] I = HexFormat.of().parseHex("ca04d26ab1a709e51766ea5997b5cac9");

    private JsonAdapter<ConfigDto> jsonAdapter;
    private ResourceBundle properties;
    private RuleEngine ruleEngine;
    private LicenseService licenseService;

    // Runtime state
    private int maxCapacityOfProcessList;
    private Theme theme; // pro
    private Language language;
    private boolean autoStart;
    private int dashboardRefreshInterval;
    private boolean autoFreezeOnTarget; // pro
    private boolean contextProfilesEnabled; // pro
    private int autoFreezeMonitoringInterval; // pro
    private int autoFreezeStartupDelay; // pro
    private boolean autoRamDrop; // pro
    private int autoRamDropDelaySeconds; // pro
    private boolean panicResumeInclTelemetry; // pro
    private boolean panicResumeInclTarget; // pro
    private ExitBehavior exitBehavior; // pro
    private boolean keepConfigOnUninstall;

    // key: lowercase exe file name, value: raw exe file name
    private Map<String, String> targetList = new CaseInsensitiveLinkedHashMap<>();
    private Map<String, String> unmodifiableTargetList = Collections
            .unmodifiableMap(targetList);
    private Map<String, String> customSafeList = new CaseInsensitiveLinkedHashMap<>();
    private Map<String, String> unmodifiableCustomSafeList = Collections
            .unmodifiableMap(customSafeList);

    private boolean enableProxy;
    private String proxyHost;
    private int proxyPort;
    private String proxyUsername;
    private String proxyPassword;

    private final ReentrantLock lock = new ReentrantLock();

    private static final ConfigManager INSTANCE = new ConfigManager();

    private ConfigManager() {
    }

    public static ConfigManager getInstanceForProxySettings() {
        if (INSTANCE.jsonAdapter == null)
            throw new IllegalStateException("ConfigManager is not initialized yet for proxy settings.");
        return INSTANCE;
    }

    @SuppressWarnings("null")
    public static void initializeForProxySettings() throws InitializeException {
        try {
            LOGGER.info("Initializing ConfigManager for proxy settings");
            Moshi moshi = new Moshi.Builder().build();
            INSTANCE.jsonAdapter = moshi.adapter(ConfigDto.class);
            INSTANCE.properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
            INSTANCE.setDefaultValuesForProxySettings();
            if (!INSTANCE.loadProxySetting()) {
                throw new InitializeException(ConfigManager.class.getName(), "Failed to load proxy settings");
            }
            LOGGER.info("ConfigManager partially initialized.");
        } catch (Throwable e) {
            throw new InitializeException(ConfigManager.class.getName(), e);
        }
    }

    public static ConfigManager getInstance() {
        if (INSTANCE.ruleEngine == null) {
            throw new IllegalStateException("ConfigManager is not initialized yet.");
        }
        return INSTANCE;
    }

    @SuppressWarnings("null")
    public static void initialize(LicenseService licenseService, RuleEngine ruleEngine) throws InitializeException {
        try {
            LOGGER.info("Initializing ConfigManager...");
            Moshi moshi = new Moshi.Builder().build();
            if (INSTANCE.jsonAdapter == null)
                INSTANCE.jsonAdapter = moshi.adapter(ConfigDto.class);
            INSTANCE.licenseService = licenseService;
            INSTANCE.ruleEngine = ruleEngine;
            INSTANCE.properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
            INSTANCE.setDefaultValues();

            if (!INSTANCE.loadConfig()) {
                throw new InitializeException(ConfigManager.class.getName(), "Failed to load configuration");
            }
            LOGGER.info("ConfigManager initialized.");
        } catch (Throwable e) {
            throw new InitializeException(ConfigManager.class.getName(), e);
        }
    }

    public int getMaxCapacityOfProcessList() {
        return maxCapacityOfProcessList;
    }

    public int increaseMaxCapacityOfProcessList() {
        this.maxCapacityOfProcessList = (int) (maxCapacityOfProcessList * MAX_CAPACITY_PROCESS_LIST_FACTOR);
        return this.maxCapacityOfProcessList;
    }

    private void setDefaultValuesForProxySettings() {
        this.enableProxy = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_ENABLE_PROXY));
        this.proxyHost = properties.getString(KEY_DEFAULT_PROXY_HOST);
        this.proxyPort = MiscHelper.getSafeIntProperty(KEY_DEFAULT_PROXY_PORT, DEFAULT_PROXY_PORT);
        this.proxyUsername = properties.getString(KEY_DEFAULT_PROXY_USERNAME);
        this.proxyPassword = properties.getString(KEY_DEFAULT_PROXY_PASSWORD);
    }

    private void setDefaultValues() {
        this.maxCapacityOfProcessList = MiscHelper.getSafeIntProperty(KEY_MAX_CAPACITY_PROCESS_LIST,
                DEFAULT_MAX_CAPACITY_PROCESS_LIST);
        this.theme = MiscHelper.getEnumFromString(Theme.class, properties.getString(KEY_DEFAULT_THEME), DEFAULT_THEME);
        this.language = MiscHelper.getEnumFromString(Language.class, properties.getString(KEY_DEFAULT_LANGUAGE),
                DEFAULT_LANGUAGE);
        this.autoStart = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_AUTO_START));
        this.dashboardRefreshInterval = MiscHelper.getSafeIntProperty(KEY_DEFAULT_DASHBOARD_REFRESH_INTERVAL,
                DEFAULT_DASHBOARD_REFRESH_INTERVAL);
        this.autoFreezeOnTarget = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_AUTO_FREEZE_ON_TARGET));
        this.contextProfilesEnabled = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_CONTEXT_PROFILES_ENABLED));
        this.autoFreezeMonitoringInterval = MiscHelper.getSafeIntProperty(KEY_DEFAULT_AUTOFREEZE_MONITORING_INTERVAL,
                DEFAULT_AUTOFREEZE_MONITORING_INTERVAL);
        this.autoFreezeStartupDelay = MiscHelper.getSafeIntProperty(KEY_DEFAULT_AUTOFREEZE_STARTUP_DELAY,
                DEFAULT_AUTOFREEZE_STARTUP_DELAY);
        this.autoRamDrop = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_AUTO_RAM_DROP));
        this.autoRamDropDelaySeconds = MiscHelper.getSafeIntProperty(KEY_DEFAULT_AUTO_RAM_DROP_DELAY,
                DEFAULT_AUTO_RAM_DROP_DELAY);
        this.panicResumeInclTelemetry = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_RESUME_INCL_TELEMETRY));
        this.panicResumeInclTarget = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_RESUME_INCL_TARGET));
        this.exitBehavior = MiscHelper.getEnumFromString(ExitBehavior.class,
                properties.getString(KEY_DEFAULT_EXIT_BEHAVIOR), DEFAULT_EXIT_BEHAVIOR);
        this.keepConfigOnUninstall = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_KEEP_CONFIG_ON_UNINSTALL));
    }

    private String getConfigFilePath() {
        // Standardize config location to the user's AppData directory (e.g., C:\Users\User\AppData\Local\NandShift\SilencerCore\)
        return MiscHelper.getConfigDir() + "\\" + properties.getString(KEY_CONFIG_FILENAME);
    }

    private boolean loadProxySetting() {
        LOGGER.info("Loading proxy settings from {}", getConfigFilePath());
        Path path = Paths.get(getConfigFilePath());
        if (!Files.exists(path)) {
            LOGGER.info("Config file not found.");
            return true;
        }

        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            ConfigDto dto = jsonAdapter.fromJson(json);

            if (dto != null) {
                this.enableProxy = dto.isEnableProxy();
                this.proxyHost = dto.getProxyHost() != null ? dto.getProxyHost()
                        : properties.getString(KEY_DEFAULT_PROXY_HOST);
                this.proxyPort = dto.getProxyPort() >= 0 ? dto.getProxyPort()
                        : MiscHelper.getSafeIntProperty(KEY_DEFAULT_PROXY_PORT, DEFAULT_PROXY_PORT);
                this.proxyUsername = dto.getProxyUsername() != null ? dto.getProxyUsername()
                        : properties.getString(KEY_DEFAULT_PROXY_USERNAME);
                byte[] b = new byte[KEY.length];
                for (int i = 0; i < KEY.length; i++) {
                    b[i] = (byte) (KEY[i] ^ q[i]);
                }
                String password = dto.getProxyPassword() != null ? decryptData(dto.getProxyPassword(), b) : null;
                this.proxyPassword = password != null ? password : properties.getString(KEY_DEFAULT_PROXY_PASSWORD);
                LOGGER.info("Proxy settings loaded successfully.");
            }
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to load proxy settings.", e);
            return false;
        }
    }

    public synchronized boolean loadConfig() {
        LOGGER.info("Loading configuration from {}", getConfigFilePath());
        Path path = Paths.get(getConfigFilePath());
        if (!Files.exists(path)) {
            LOGGER.info("Config file not found. Creating default config at {}", path);
            if (saveConfigDto(buildInitDto())) // Generate the file with defaults
                return true;
            else
                return false;
        }

        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            ConfigDto dto = jsonAdapter.fromJson(json);

            if (dto != null) {
                sanitizeSafeList(dto);
                sanitizeTargetList(dto);

                this.theme = MiscHelper.getEnumFromString(Theme.class, dto.getTheme(), DEFAULT_THEME);
                this.language = MiscHelper.getEnumFromString(Language.class, dto.getLanguage(), DEFAULT_LANGUAGE);
                this.autoStart = dto.isAutoStart();
                this.dashboardRefreshInterval = validateDashboardRefreshInterval(dto.getDashboardRefreshInterval());
                this.autoFreezeOnTarget = dto.isAutoFreezeOnTarget();
                this.contextProfilesEnabled = dto.isContextProfilesEnabled();
                this.autoFreezeMonitoringInterval = validateAutoFreezeMonitoringInterval(
                        dto.getAutoFreezeMonitoringInterval());
                this.autoFreezeStartupDelay = validateAutoFreezeStartupDelay(dto.getAutoFreezeStartupDelay());
                this.autoRamDrop = dto.isAutoRamDrop();
                this.autoRamDropDelaySeconds = validateRamDropDelaySeconds(dto.getAutoRamDropDelaySeconds());
                this.panicResumeInclTelemetry = dto.isPanicResumeInclTelemetry();
                this.panicResumeInclTarget = dto.isPanicResumeInclTarget();
                this.exitBehavior = MiscHelper.getEnumFromString(ExitBehavior.class, dto.getExitBehavior(),
                        DEFAULT_EXIT_BEHAVIOR);
                this.keepConfigOnUninstall = dto.isKeepConfigOnUninstall();
                this.enableProxy = dto.isEnableProxy();
                this.proxyHost = dto.getProxyHost() != null ? dto.getProxyHost()
                        : properties.getString(KEY_DEFAULT_PROXY_HOST);
                this.proxyPort = dto.getProxyPort() >= 0 ? dto.getProxyPort()
                        : MiscHelper.getSafeIntProperty(KEY_DEFAULT_PROXY_PORT, DEFAULT_PROXY_PORT);
                this.proxyUsername = dto.getProxyUsername() != null ? dto.getProxyUsername()
                        : properties.getString(KEY_DEFAULT_PROXY_USERNAME);
                byte[] b = new byte[KEY.length];
                for (int i = 0; i < KEY.length; i++) {
                    b[i] = (byte) (KEY[i] ^ q[i]);
                }
                String password = dto.getProxyPassword() != null ? decryptData(dto.getProxyPassword(), b) : null;
                this.proxyPassword = password != null ? password : properties.getString(KEY_DEFAULT_PROXY_PASSWORD);

                if (!licenseService.isLicenseValid()) {
                    LOGGER.info("Resetting to defaults for pro features.");
                    resetProTierConfig();
                }
                LOGGER.info("Configuration loaded successfully.");
            }
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to load configuration.", e);
            return false;
        }
    }

    static {
        List<Character> list = SilencerCore.B.chars().mapToObj(c -> (char) c)
                .collect(Collectors.toList());
        char[] charArray = new char[list.size()];
        for (int i = 0, j = 0; i < list.size(); i += 3, j++) {
            String s = "" + list.get(i) + list.get(i + 1) + list.get(i + 2);
            int value = Integer.parseInt(s);
            charArray[j] = (char) value;
        }
        b = new String(charArray);
    }

    private ConfigDto buildInitDto() {
        ConfigDto dto = new ConfigDto();
        dto.setTheme(this.theme.name());
        dto.setLanguage(this.language.name());
        dto.setAutoStart(this.autoStart);
        dto.setDashboardRefreshInterval(this.dashboardRefreshInterval);
        dto.setAutoFreezeOnTarget(this.autoFreezeOnTarget);
        dto.setContextProfilesEnabled(this.contextProfilesEnabled);
        dto.setAutoFreezeMonitoringInterval(this.autoFreezeMonitoringInterval);
        dto.setAutoFreezeStartupDelay(this.autoFreezeStartupDelay);
        dto.setAutoRamDrop(this.autoRamDrop);
        dto.setAutoRamDropDelaySeconds(this.autoRamDropDelaySeconds);
        dto.setPanicResumeInclTelemetry(this.panicResumeInclTelemetry);
        dto.setPanicResumeInclTarget(this.panicResumeInclTarget);
        dto.setExitBehavior(this.exitBehavior.name());
        dto.setKeepConfigOnUninstall(this.keepConfigOnUninstall);
        dto.setEnableProxy(this.enableProxy);
        dto.setProxyHost(this.proxyHost);
        dto.setProxyPort(this.proxyPort);
        dto.setProxyUsername(this.proxyUsername);
        dto.setProxyPassword(this.proxyPassword);
        return dto;
    }

    private static byte[] q = null;

    private void sanitizeSafeList(ConfigDto dto) {
        customSafeList.clear();
        if (dto.getCustomSafeList() == null)
            return;
        final int maxListSize = MiscHelper.getSafeIntProperty(KEY_MAX_SAFE_LIST_SIZE, DEFAULT_MAX_SAFE_LIST_SIZE);
        for (KeyValuePairDto process : dto.getCustomSafeList()) {
            if (process.getKey() == null || process.getValue() == null)
                continue;
            String processKey = process.getKey().trim();
            String processValue = process.getValue().trim();
            if (processKey.isEmpty() || processValue.isEmpty())
                continue;
            if (processKey.length() > MAX_PROCESS_NAME_LENGTH) {
                LOGGER.warn("Sanitizer removed {} from Safe List because the name is too long.", processKey);
                continue;
            }
            if (processValue.length() > MAX_PROCESS_NAME_LENGTH) {
                LOGGER.warn("Sanitizer removed {} from Safe List because the name is too long.", processValue);
                continue;
            }
            if (ruleEngine.isCriticalProcess(processKey)) {
                LOGGER.warn("Sanitizer removed {} from Safe List because it is a critical process.", processKey);
                continue;
            } else {
                if (customSafeList.size() < maxListSize)
                    customSafeList.put(processKey, processValue);
                else {
                    LOGGER.warn("Custom Safe List exceeded {} items. Truncating.", maxListSize);
                    break;
                }
            }
        }
    }

    private void sanitizeTargetList(ConfigDto dto) {
        targetList.clear();
        if (dto.getTargetList() == null)
            return;
        final int maxListSize = MiscHelper.getSafeIntProperty(KEY_MAX_TARGET_LIST_SIZE, DEFAULT_MAX_TARGET_LIST_SIZE);
        for (KeyValuePairDto process : dto.getTargetList()) {
            if (process.getKey() == null || process.getValue() == null)
                continue;
            String processKey = process.getKey().trim();
            String processValue = process.getValue().trim();
            if (processKey.isEmpty() || processValue.isEmpty())
                continue;
            if (processKey.length() > MAX_PROCESS_NAME_LENGTH) {
                LOGGER.warn("Sanitizer removed {} from Target List because the name is too long.", processKey);
                continue;
            }
            if (processValue.length() > MAX_PROCESS_NAME_LENGTH) {
                LOGGER.warn("Sanitizer removed {} from Target List because the name is too long.", processValue);
                continue;
            }
            if (ruleEngine.isCriticalProcess(processKey)) {
                LOGGER.warn("Sanitizer removed {} from Target List because it is a critical process.", processKey);
                continue;
            }
            if (customSafeList.containsKey(processKey)) {
                LOGGER.warn("Sanitizer removed conflict process ({}) from Target List because it exists in Safe List.",
                        processKey);
                continue;
            }
            if (targetList.size() < maxListSize)
                targetList.put(processKey, process.getValue());
            else {
                LOGGER.warn("Target List exceeded {} items. Truncating.", maxListSize);
                break;
            }
        }
    }

    private static String b = null;

    public void resetProTierConfig() {
        this.theme = MiscHelper.getEnumFromString(Theme.class, properties.getString(KEY_DEFAULT_THEME), DEFAULT_THEME);
        this.autoFreezeOnTarget = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_AUTO_FREEZE_ON_TARGET));
        this.contextProfilesEnabled = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_CONTEXT_PROFILES_ENABLED));
        this.autoFreezeMonitoringInterval = MiscHelper.getSafeIntProperty(KEY_DEFAULT_AUTOFREEZE_MONITORING_INTERVAL,
                DEFAULT_AUTOFREEZE_MONITORING_INTERVAL);
        this.autoFreezeStartupDelay = MiscHelper.getSafeIntProperty(KEY_DEFAULT_AUTOFREEZE_STARTUP_DELAY,
                DEFAULT_AUTOFREEZE_STARTUP_DELAY);
        this.autoRamDrop = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_AUTO_RAM_DROP));
        this.autoRamDropDelaySeconds = MiscHelper.getSafeIntProperty(KEY_DEFAULT_AUTO_RAM_DROP_DELAY, DEFAULT_AUTO_RAM_DROP_DELAY);
        this.panicResumeInclTelemetry = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_RESUME_INCL_TELEMETRY));
        this.panicResumeInclTarget = Boolean.parseBoolean(properties.getString(KEY_DEFAULT_RESUME_INCL_TARGET));
        this.exitBehavior = MiscHelper.getEnumFromString(ExitBehavior.class,
                properties.getString(KEY_DEFAULT_EXIT_BEHAVIOR), DEFAULT_EXIT_BEHAVIOR);
    }

    public static void x(String s) {
        if (q == null)
            q = new byte[KEY.length];
        for (int i = 0; i < s.length(); i += 4) {
            String sub = s.substring(i, i + 4);
            int p = Integer.parseInt(sub.substring(2)) - 1;
            q[p] = (byte) (Character.digit(sub.charAt(0), 16) << 4 | Character.digit(sub.charAt(1), 16));
        }
    }

    public boolean enforceActiveRulesAndSaveIfNecessary() {
        lock.lock();
        boolean needToSanitize = false;
        try {
            LOGGER.info("Checking Safe List and Target List for critical processes...");
            for (String criticalProcess : ruleEngine.getCriticalProcesses().keySet()) {
                if (customSafeList.containsKey(criticalProcess) || targetList.containsKey(criticalProcess)) {
                    needToSanitize = true;
                    break;
                }
            }
            if (needToSanitize) {
                LOGGER.info("Critical processes of new rules are found in Safe List or Target List. Sanitizing...");
                return saveConfig(new Config());
            } else {
                LOGGER.info("Critical processes of new rules are not found in Safe List or Target List.");
            }
            return true;
        } finally {
            lock.unlock();
        }
    }

    static {
        List<Character> list = SilencerCore.B.chars().mapToObj(c -> (char) c)
                .collect(Collectors.toList());
        char[] charArray = new char[list.size()];
        for (int i = 0, j = 0; i < list.size(); i += 3, j++) {
            String s = "" + list.get(i) + list.get(i + 1) + list.get(i + 2);
            int value = Integer.parseInt(s);
            charArray[j] = (char) value;
        }
        b = new String(charArray);
    }

    public boolean saveConfig(Config config) {
        lock.lock();
        LOGGER.info("Saving configuration to {}", getConfigFilePath());
        boolean success = false;
        try {
            ConfigDto dto = new ConfigDto();
            if (config.getCustomSafeList() != null)
                dto.setCustomSafeList(sanitizeAndConvert(config.getCustomSafeList()));
            else
                dto.setCustomSafeList(sanitizeAndConvert(this.customSafeList));
            if (config.getTargetList() != null)
                dto.setTargetList(sanitizeAndConvert(config.getTargetList()));
            else
                dto.setTargetList(sanitizeAndConvert(this.targetList));
            if (config.getTheme() != null)
                dto.setTheme(config.getTheme().name());
            else
                dto.setTheme(this.theme.name());
            if (config.getLanguage() != null)
                dto.setLanguage(config.getLanguage().name());
            else
                dto.setLanguage(this.language.name());
            if (config.getAutoStart() != null)
                dto.setAutoStart(config.getAutoStart());
            else
                dto.setAutoStart(this.autoStart);
            if (config.getDashboardRefreshInterval() != null)
                dto.setDashboardRefreshInterval(config.getDashboardRefreshInterval());
            else
                dto.setDashboardRefreshInterval(this.dashboardRefreshInterval);
            if (config.getAutoFreezeOnTarget() != null)
                dto.setAutoFreezeOnTarget(config.getAutoFreezeOnTarget());
            else
                dto.setAutoFreezeOnTarget(this.autoFreezeOnTarget);
            if (config.getContextProfilesEnabled() != null)
                dto.setContextProfilesEnabled(config.getContextProfilesEnabled());
            else
                dto.setContextProfilesEnabled(this.contextProfilesEnabled);
            if (config.getAutoFreezeMonitoringInterval() != null)
                dto.setAutoFreezeMonitoringInterval(config.getAutoFreezeMonitoringInterval());
            else
                dto.setAutoFreezeMonitoringInterval(this.autoFreezeMonitoringInterval);
            if (config.getAutoFreezeStartupDelay() != null)
                dto.setAutoFreezeStartupDelay(config.getAutoFreezeStartupDelay());
            else
                dto.setAutoFreezeStartupDelay(this.autoFreezeStartupDelay);
            if (config.getAutoRamDrop() != null)
                dto.setAutoRamDrop(config.getAutoRamDrop());
            else
                dto.setAutoRamDrop(this.autoRamDrop);
            if (config.getAutoRamDropDelaySeconds() != null)
                dto.setAutoRamDropDelaySeconds(config.getAutoRamDropDelaySeconds());
            else
                dto.setAutoRamDropDelaySeconds(this.autoRamDropDelaySeconds);
            if (config.getPanicResumeInclTelemetry() != null)
                dto.setPanicResumeInclTelemetry(config.getPanicResumeInclTelemetry());
            else
                dto.setPanicResumeInclTelemetry(this.panicResumeInclTelemetry);
            if (config.getPanicResumeInclTarget() != null)
                dto.setPanicResumeInclTarget(config.getPanicResumeInclTarget());
            else
                dto.setPanicResumeInclTarget(this.panicResumeInclTarget);
            if (config.getExitBehavior() != null)
                dto.setExitBehavior(config.getExitBehavior().name());
            else
                dto.setExitBehavior(this.exitBehavior.name());
            if (config.getKeepConfigOnUninstall() != null)
                dto.setKeepConfigOnUninstall(config.getKeepConfigOnUninstall());
            else
                dto.setKeepConfigOnUninstall(this.keepConfigOnUninstall);
            if (config.getEnableProxy() != null)
                dto.setEnableProxy(config.getEnableProxy());
            else
                dto.setEnableProxy(this.enableProxy);
            if (config.getProxyHost() != null)
                dto.setProxyHost(config.getProxyHost());
            else
                dto.setProxyHost(this.proxyHost);
            if (config.getProxyPort() != null)
                dto.setProxyPort(config.getProxyPort());
            else
                dto.setProxyPort(this.proxyPort);
            if (config.getProxyUsername() != null)
                dto.setProxyUsername(config.getProxyUsername());
            else
                dto.setProxyUsername(this.proxyUsername);
            if (config.getProxyPassword() != null)
                dto.setProxyPassword(config.getProxyPassword());
            else
                dto.setProxyPassword(this.proxyPassword);

            success = saveConfigDto(dto);
            if (success) {
                this.customSafeList.clear();
                dto.getCustomSafeList().forEach(p -> this.customSafeList.put(p.getKey(), p.getValue()));
                this.targetList.clear();
                dto.getTargetList().forEach(p -> this.targetList.put(p.getKey(), p.getValue()));
                if (config.getTheme() != null)
                    this.theme = config.getTheme();
                if (config.getLanguage() != null)
                    this.language = config.getLanguage();
                if (config.getAutoStart() != null)
                    this.autoStart = config.getAutoStart();
                if (config.getDashboardRefreshInterval() != null)
                    this.dashboardRefreshInterval = config.getDashboardRefreshInterval();
                if (config.getAutoFreezeOnTarget() != null)
                    this.autoFreezeOnTarget = config.getAutoFreezeOnTarget();
                if (config.getContextProfilesEnabled() != null)
                    this.contextProfilesEnabled = config.getContextProfilesEnabled();
                if (config.getAutoFreezeMonitoringInterval() != null)
                    this.autoFreezeMonitoringInterval = config.getAutoFreezeMonitoringInterval();
                if (config.getAutoFreezeStartupDelay() != null)
                    this.autoFreezeStartupDelay = config.getAutoFreezeStartupDelay();
                if (config.getAutoRamDrop() != null)
                    this.autoRamDrop = config.getAutoRamDrop();
                if (config.getAutoRamDropDelaySeconds() != null)
                    this.autoRamDropDelaySeconds = config.getAutoRamDropDelaySeconds();
                if (config.getPanicResumeInclTelemetry() != null)
                    this.panicResumeInclTelemetry = config.getPanicResumeInclTelemetry();
                if (config.getPanicResumeInclTarget() != null)
                    this.panicResumeInclTarget = config.getPanicResumeInclTarget();
                if (config.getExitBehavior() != null)
                    this.exitBehavior = config.getExitBehavior();
                if (config.getKeepConfigOnUninstall() != null)
                    this.keepConfigOnUninstall = config.getKeepConfigOnUninstall();
                if (config.getEnableProxy() != null)
                    this.enableProxy = config.getEnableProxy();
                if (config.getProxyHost() != null)
                    this.proxyHost = config.getProxyHost();
                if (config.getProxyPort() != null)
                    this.proxyPort = config.getProxyPort();
                if (config.getProxyUsername() != null)
                    this.proxyUsername = config.getProxyUsername();
                if (config.getProxyPassword() != null)
                    this.proxyPassword = config.getProxyPassword();

                LOGGER.info("Configuration saved successfully.");
            }
        } finally {
            lock.unlock();
        }
        return success;
    }

    static {
        ConfigManager.x("9a09c6023d13b212");
    }

    private boolean saveConfigDto(ConfigDto dto) {
        try {
            File dir = new File(MiscHelper.getConfigDir());
            if (!dir.exists() && !dir.mkdirs()) {
                LOGGER.error("Failed to create configuration directory: {}", dir);
                return false;
            }
            if (dto.getProxyPassword() != null) {
                byte[] b = new byte[KEY.length];
                for (int i = 0; i < KEY.length; i++) {
                    b[i] = (byte) (KEY[i] ^ q[i]);
                }
                dto.setProxyPassword(encryptData(dto.getProxyPassword(), b));
            }
            String json = jsonAdapter.indent("  ").toJson(dto);
            MiscHelper.saveContentToFile(getConfigFilePath(), json);
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to save configuration", e);
            return false;
        }
    }

    private int validateDashboardRefreshInterval(int value) {
        int min = MiscHelper.getSafeIntProperty(KEY_DASHBOARD_REFRESH_INTERVAL_MIN, DASHBOARD_REFRESH_INTERVAL_MIN);
        int max = MiscHelper.getSafeIntProperty(KEY_DASHBOARD_REFRESH_INTERVAL_MAX, DASHBOARD_REFRESH_INTERVAL_MAX);
        if (value >= min && value <= max) {
            return value;
        } else {
            return MiscHelper.getSafeIntProperty(KEY_DEFAULT_DASHBOARD_REFRESH_INTERVAL,
                    DEFAULT_DASHBOARD_REFRESH_INTERVAL);
        }
    }

    private int validateAutoFreezeMonitoringInterval(int value) {
        int min = MiscHelper.getSafeIntProperty(KEY_AUTOFREEZE_MONITORING_INTERVAL_MIN,
                AUTOFREEZE_MONITORING_INTERVAL_MIN);
        int max = MiscHelper.getSafeIntProperty(KEY_AUTOFREEZE_MONITORING_INTERVAL_MAX,
                AUTOFREEZE_MONITORING_INTERVAL_MAX);
        if (value >= min && value <= max) {
            return value;
        } else {
            return MiscHelper.getSafeIntProperty(KEY_DEFAULT_AUTOFREEZE_MONITORING_INTERVAL,
                    DEFAULT_AUTOFREEZE_MONITORING_INTERVAL);
        }
    }

    private int validateAutoFreezeStartupDelay(int value) {
        int min = MiscHelper.getSafeIntProperty(KEY_AUTOFREEZE_STARTUP_DELAY_MIN, AUTOFREEZE_STARTUP_DELAY_MIN);
        int max = MiscHelper.getSafeIntProperty(KEY_AUTOFREEZE_STARTUP_DELAY_MAX, AUTOFREEZE_STARTUP_DELAY_MAX);
        if (value >= min && value <= max) {
            return value;
        } else {
            return MiscHelper.getSafeIntProperty(KEY_DEFAULT_AUTOFREEZE_STARTUP_DELAY,
                    DEFAULT_AUTOFREEZE_STARTUP_DELAY);
        }
    }

    private int validateRamDropDelaySeconds(int value) {
        int min = MiscHelper.getSafeIntProperty(KEY_AUTO_RAM_DROP_DELAY_MIN, AUTO_RAM_DROP_DELAY_MIN);
        int max = MiscHelper.getSafeIntProperty(KEY_AUTO_RAM_DROP_DELAY_MAX, AUTO_RAM_DROP_DELAY_MAX);
        if (value >= min && value <= max) {
            return value;
        } else {
            return MiscHelper.getSafeIntProperty(KEY_DEFAULT_AUTO_RAM_DROP_DELAY,
                    DEFAULT_AUTO_RAM_DROP_DELAY);
        }
    }
    
    private List<KeyValuePairDto> sanitizeAndConvert(List<KeyValuePair<String, String>> alist) {
        Set<String> criticalProcesses = ruleEngine.getCriticalProcesses().keySet();
        List<KeyValuePairDto> list = new ArrayList<>();
        alist.forEach(p -> {
            if (criticalProcesses.contains(p.key()))
                return;
            KeyValuePairDto kv = new KeyValuePairDto(p.key(), p.value());
            list.add(kv);
        });
        return list;
    }

    static {
        ConfigManager.x("cb10e806ae143405");
    }

    private List<KeyValuePairDto> sanitizeAndConvert(Map<String, String> amap) {
        Set<String> criticalProcesses = ruleEngine.getCriticalProcesses().keySet();
        List<KeyValuePairDto> list = new ArrayList<>();
        amap.forEach((k, v) -> {
            if (criticalProcesses.contains(k))
                return;
            KeyValuePairDto kv = new KeyValuePairDto(k, v);
            list.add(kv);
        });
        return list;
    }

    private String encryptData(String data, byte[] key) {
        try {
            Cipher cipher = Cipher.getInstance(b);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new IvParameterSpec(I));
            byte[] encrypted = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            LOGGER.error("Failed to encrypt rule cache.", e);
            return null;
        }
    }

    private String decryptData(String encryptedBase64, byte[] key) {
        try {
            Cipher cipher = Cipher.getInstance(b);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new IvParameterSpec(I));
            byte[] decoded = Base64.getDecoder().decode(encryptedBase64);
            byte[] decrypted = cipher.doFinal(decoded);
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            LOGGER.warn("Failed to decrypt rule cache (File may be corrupted, legacy plain-text, or from another PC).");
            return null;
        }
    }

    public Locale getLocale() {
        return Locale.forLanguageTag(language.toString().toLowerCase());
    }

    public Theme getTheme() {
        return theme;
    }

    public Language getLanguage() {
        return language;
    }

    public boolean isAutoStart() {
        return autoStart;
    }

    public int getDashboardRefreshInterval() {
        return dashboardRefreshInterval;
    }

    public boolean isAutoFreezeOnTarget() {
        return autoFreezeOnTarget;
    }

    public boolean isContextProfilesEnabled() {
        return contextProfilesEnabled;
    }

    public int getAutoFreezeMonitoringInterval() {
        return autoFreezeMonitoringInterval;
    }

    public int getAutoFreezeStartupDelay() {
        return autoFreezeStartupDelay;
    }

    public boolean isAutoRamDrop() {
        return autoRamDrop;
    }

    public int getAutoRamDropDelaySeconds() {
        return autoRamDropDelaySeconds;
    }

    public boolean isPanicResumeInclTelemetry() {
        return panicResumeInclTelemetry;
    }

    public boolean isPanicResumeInclTarget() {
        return panicResumeInclTarget;
    }

    public ExitBehavior getExitBehavior() {
        return exitBehavior;
    }

    public Map<String, String> getTargetListMap() {
        return unmodifiableTargetList;
    }

    public List<KeyValuePair<String, String>> getCustomSafeList() {
        List<KeyValuePair<String, String>> list = new ArrayList<>();
        customSafeList.forEach((k, v) -> {
            list.add(new KeyValuePair<>(k, v));
        });
        return list;
    }

    public Map<String, String> getCustomSafeListMap() {
        return unmodifiableCustomSafeList;
    }

    public List<KeyValuePair<String, String>> getTargetList() {
        List<KeyValuePair<String, String>> list = new ArrayList<>();
        targetList.forEach((k, v) -> {
            list.add(new KeyValuePair<>(k, v));
        });
        return list;
    }

    public boolean isKeepConfigOnUninstall() {
        return keepConfigOnUninstall;
    }

    public boolean isEnableProxy() {
        return enableProxy;
    }

    public String getProxyHost() {
        return proxyHost;
    }

    public int getProxyPort() {
        return proxyPort;
    }

    public String getProxyUsername() {
        return proxyUsername;
    }

    public String getProxyPassword() {
        return proxyPassword;
    }
}