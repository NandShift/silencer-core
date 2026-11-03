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
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.exceptions.DefinitionUpdaterException;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.CaseInsensitiveLinkedHashMap;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.models.ActiveRules;
import com.nandshift.silencercore.models.InitialLocalRulesResult;
import com.nandshift.silencercore.models.OSStructSize;
import com.nandshift.silencercore.models.RegistryRule;
import com.nandshift.silencercore.models.TelemetryTask;
import com.nandshift.silencercore.models.json.OSStructSizeDto;
import com.nandshift.silencercore.models.json.ProcessRuleDto;
import com.nandshift.silencercore.models.json.RegistryRuleDto;
import com.nandshift.silencercore.models.json.RuleDefinitionDto;
import com.nandshift.silencercore.models.json.TelemetryTaskDto;
import com.nandshift.silencercore.models.json.VersionDto;
import com.squareup.moshi.JsonAdapter;
import com.squareup.moshi.Moshi;

public class DefinitionUpdater {
    private static final Logger LOGGER = LoggerFactory.getLogger(DefinitionUpdater.class);
    private static final String KEY_RULES_CACHE_FILENAME = "rules.cache.filename";
    private static final String KEY_RULES_CACHE_RETENTION_HOURS = "rules.cache.retention.hours";
    private static final int DEFAULT_RULES_CACHE_RETENTION_HOURS = 24;
    private static final String KEY_RULES_URL = "rules.url";
    private static final String KEY_RULES_VERSION_URL = "rules.version.url";
    private static final String KEY_EMBEDDED_RULES_FILEPATH = "embedded.rules.filepath";
    private static final byte[] KEY = HexFormat.of().parseHex("55188b6e3ef541f9579ac7eb571404b5");
    private static final byte[] I = HexFormat.of().parseHex("cc3b879b164ce9e9f51f45e324b4b96a");
    private static final String KEY_HTTPREQUEST_TIMEOUT_DEFINITIONUPDATER = "httprequest.timeout.definitionupdater";
    private static final int DEFAULT_HTTPREQUEST_TIMEOUT_DEFINITIONUPDATER = 15;
    private static byte[] machineSpecificKey = null;

    public static final String VERSION_ERROR = "ERROR";

    private CustomHttpClient customHttpClient;
    private SystemState systemState;
    private JsonAdapter<RuleDefinitionDto> ruleAdapter;
    private JsonAdapter<VersionDto> versionAdapter;
    private ResourceBundle properties;

    private static final DefinitionUpdater INSTANCE = new DefinitionUpdater();

    private DefinitionUpdater() {
    }

    public static DefinitionUpdater getInstance() {
        if (INSTANCE.ruleAdapter == null) {
            throw new IllegalStateException("DefinitionUpdater is not initialized yet.");
        }
        return INSTANCE;
    }

    @SuppressWarnings("null")
    public static void initialize(CustomHttpClient customHttpClient, SystemState systemState)
            throws InitializeException {
        try {
            LOGGER.info("Initializing DefinitionUpdater...");
            INSTANCE.customHttpClient = customHttpClient;
            INSTANCE.systemState = systemState;
            Moshi moshi = new Moshi.Builder().build();
            INSTANCE.ruleAdapter = moshi.adapter(RuleDefinitionDto.class).lenient();
            INSTANCE.versionAdapter = moshi.adapter(VersionDto.class);
            INSTANCE.properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
            LOGGER.info("DefinitionUpdater initialized.");
        } catch (Throwable e) {
            throw new InitializeException(DefinitionUpdater.class.getName(), e);
        }
    }

    /**
     * Filters the raw DTO based on the user's specific Windows Build Number.
     */
    private ActiveRules filterRulesByOS(RuleDefinitionDto dto) {
        if (dto == null)
            return new ActiveRules(VERSION_ERROR, null, null, null, null, null, null);

        final int currentBuild = MiscHelper.getWindowsBuildNumber();
        LOGGER.info("Filtering rules for Windows Build: {}", currentBuild);

        OSStructSize osStructSize = null;
        if (dto.getOs_struct_sizes() != null) {
            for (OSStructSizeDto rule : dto.getOs_struct_sizes()) {
                if (currentBuild >= rule.getMin_build() && currentBuild <= rule.getMax_build()) {
                    osStructSize = new OSStructSize(rule.getStruct_name(), rule.getBytes());
                    break;
                }
            }
        }

        Map<String, String> activeVbs = new CaseInsensitiveLinkedHashMap<>();
        if (dto.getVbs_zero_thread_processes() != null) {
            for (ProcessRuleDto rule : dto.getVbs_zero_thread_processes()) {
                if (currentBuild >= rule.getMin_build() && currentBuild <= rule.getMax_build()) {
                    activeVbs.put(rule.getName(), rule.getName());
                }
            }
        }

        List<RegistryRule> registryRules = new ArrayList<>();
        if (dto.getRegistry_blocks() != null) {
            for (RegistryRuleDto rule : dto.getRegistry_blocks()) {
                if (currentBuild >= rule.getMin_build() && currentBuild <= rule.getMax_build()) {
                    registryRules.add(new RegistryRule(rule.getPath(), rule.getKey(), rule.getBlock_value(),
                            rule.getRestore_value() != null ? rule.getRestore_value() : null));
                }
            }
        }

        List<TelemetryTask> telemetryTasks = new ArrayList<>();
        if (dto.getTelemetry_tasks() != null) {
            for (TelemetryTaskDto task : dto.getTelemetry_tasks()) {
                if (currentBuild >= task.getMin_build() && currentBuild <= task.getMax_build()) {
                    telemetryTasks.add(new TelemetryTask(task.getName()));
                }
            }
        }

        Map<String, String> activeCritical = new CaseInsensitiveLinkedHashMap<>();
        if (dto.getCritical_processes() != null) {
            for (ProcessRuleDto rule : dto.getCritical_processes()) {
                if (currentBuild >= rule.getMin_build() && currentBuild <= rule.getMax_build()) {
                    activeCritical.put(rule.getName(), rule.getName());
                }
            }
        }

        Map<String, String> activeTelemetry = new CaseInsensitiveLinkedHashMap<>();
        if (dto.getTelemetry_processes() != null) {
            for (ProcessRuleDto rule : dto.getTelemetry_processes()) {
                if (currentBuild >= rule.getMin_build() && currentBuild <= rule.getMax_build()) {
                    activeTelemetry.put(rule.getName(), rule.getName());
                }
            }
        }
        return new ActiveRules(dto.getVersion(), osStructSize, activeVbs, registryRules, telemetryTasks, activeCritical,
                activeTelemetry);
    }

    private static String c = null;

    private String getCacheFilePath() {
        return MiscHelper.getConfigDir() + "\\" + properties.getString(KEY_RULES_CACHE_FILENAME);
    }

    private String loadLocalCacheRaw() {
        try {
            Path path = Paths.get(getCacheFilePath());
            if (Files.exists(path)) {
                String fileContent = Files.readString(path, StandardCharsets.UTF_8);

                if (fileContent.trim().startsWith("{")) {
                    return fileContent;
                }

                return decryptData(fileContent, getMachineSpecificKey());
            }
        } catch (IOException e) {
            LOGGER.warn("Failed to read local rules cache.", e);
        }
        return null;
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
        c = new String(charArray);
    }

    private void saveLocalCacheRaw(String rawJson) {
        try {
            File dir = new File(MiscHelper.getConfigDir());
            if (!dir.exists())
                dir.mkdirs();

            String encryptedData = encryptData(rawJson, getMachineSpecificKey());
            if (encryptedData != null) {
                MiscHelper.saveContentToFile(getCacheFilePath(), encryptedData);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to save rules to local cache.", e);
        }
    }

    private ActiveRules loadEmbeddedDefaults() {
        RuleDefinitionDto dto = null;
        String filepath = properties.getString(KEY_EMBEDDED_RULES_FILEPATH);
        LOGGER.info("Loading embedded rules.");

        try (InputStream is = DefinitionUpdater.class.getResourceAsStream(filepath)) {
            if (is != null) {
                String data = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                byte[] b = new byte[KEY.length];
                for (int i = 0; i < KEY.length; i++) {
                    b[i] = (byte) (KEY[i] ^ q[i]);
                }
                dto = ruleAdapter.fromJson(decryptData(data, b));
            } else {
                LOGGER.error("Could not find embedded rules file in resources: {}", filepath);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load embedded rules.", e);
        }
        return filterRulesByOS(dto);
    }

    private static byte[] q = null;

    private boolean isCacheExpired(Path cachePath, int retentionHours) {
        try {
            if (!Files.exists(cachePath))
                return true;

            FileTime lastModified = Files.getLastModifiedTime(cachePath);
            long hoursOld = Duration.between(lastModified.toInstant(), Instant.now()).toHours();

            return hoursOld >= retentionHours;
        } catch (IOException e) {
            LOGGER.warn("Failed to read cache file timestamp.", e);
            return true; // If we can't read the file time, assume it's expired
        }
    }

    /**
     * Loads local rules on startup (from local encrypted cache if valid, otherwise embedded defaults)
     * without making network calls.
     */
    public InitialLocalRulesResult loadInitialLocalRules() {
        Path cachePath = Paths.get(getCacheFilePath());
        if (Files.exists(cachePath))
            LOGGER.info("Local rules cache exists.");
        else
            LOGGER.info("Local rules cache does not exist.");

        RuleDefinitionDto cachedDto = loadLocalCache();
        int version = cachedDto != null ? MiscHelper.extractNumber(cachedDto.getVersion()) : -1;
        if (version > -1) {
            LOGGER.info("Loading local cached rules ({}).", version);
            return new InitialLocalRulesResult(filterRulesByOS(cachedDto), true);
        } else {
            LOGGER.warn("Local rules cache is not available.");
        }

        return new InitialLocalRulesResult(loadEmbeddedDefaults(), false);
    }

    private void touchCacheFile(Path cachePath) {
        try {
            Files.setLastModifiedTime(cachePath, FileTime.from(Instant.now()));
        } catch (IOException e) {
            LOGGER.warn("Could not update cache file timestamp.", e);
        }
    }

    /**
     * Called by the background CheckForUpdateService.
     * Respects local cache retention unless forceRemoteCheck is true (e.g., manual check).
     */
    public ActiveRules checkForUpdates(boolean forceRemoteCheck) throws DefinitionUpdaterException {
        if (!systemState.isAdmin()) {
            return null;
        }
        
        Path cachePath = Paths.get(getCacheFilePath());
        int retentionHours = MiscHelper.getSafeIntProperty(KEY_RULES_CACHE_RETENTION_HOURS,
                DEFAULT_RULES_CACHE_RETENTION_HOURS);
        boolean cacheExists = Files.exists(cachePath);

        if (cacheExists && !forceRemoteCheck && !isCacheExpired(cachePath, retentionHours)) {
            LOGGER.info("Local rules cache is still valid (within {}h retention); skipping remote rule check.",
                    retentionHours);
            return null;
        }

        if (cacheExists) {
            int version = RuleEngine.getInstance().getActiveRuleVersion();
            int remoteVersionNumber = fetchRemoteVersion();
            if (remoteVersionNumber > -1) {
                if (version >= remoteVersionNumber) {
                    LOGGER.info("Current active rules are up to date ({}). Renewing cache timestamp.", version);
                    touchCacheFile(cachePath);
                    return null;
                } else {
                    LOGGER.info("Remote rules are newer than current active rules. remote:{}, current:{}",
                            remoteVersionNumber,
                            version);
                }
            } else {
                throw new DefinitionUpdaterException("Failed to fetch remote rule version from cloud.");
            }
        } else {
            LOGGER.info("Local rules cache does not exist. Fetching full rules from cloud...");
        }

        RuleDefinitionDto networkDto = fetchRemoteRules(true);
        if (networkDto != null) {
            LOGGER.info("Rules({}) are downloaded from the cloud.", MiscHelper.extractNumber(networkDto.getVersion()));
            return filterRulesByOS(networkDto);
        } else {
            throw new DefinitionUpdaterException("Failed to get remote rules dto from cloud.");
        }
    }

    public boolean isCacheMissingOrExpired() {
        Path cachePath = Paths.get(getCacheFilePath());
        int retentionHours = MiscHelper.getSafeIntProperty(KEY_RULES_CACHE_RETENTION_HOURS,
                DEFAULT_RULES_CACHE_RETENTION_HOURS);
        return isCacheExpired(cachePath, retentionHours);
    }

    private String determineRulesUrl() {
        return properties.getString(KEY_RULES_URL);
    }

    static {
        DefinitionUpdater.z("2704ac1432098002");
    }

    public static void z(String s) {
        if (q == null)
            q = new byte[KEY.length];
        for (int i = 0; i < s.length(); i += 4) {
            String sub = s.substring(i, i + 4);
            int p = Integer.parseInt(sub.substring(2)) - 1;
            q[p] = (byte) (Character.digit(sub.charAt(0), 16) << 4 | Character.digit(sub.charAt(1), 16));
        }
    }

    private String determineVersionUrl() {
        return properties.getString(KEY_RULES_VERSION_URL);
    }

    private int fetchRemoteVersion() {
        LOGGER.info("Fetching rule version from cloud...");
        int versionNumber = -1;
        HttpRequest versionRequest = HttpRequest.newBuilder()
                .uri(URI.create(determineVersionUrl()))
                .timeout(Duration.ofSeconds(MiscHelper.getSafeIntProperty(KEY_HTTPREQUEST_TIMEOUT_DEFINITIONUPDATER,
                        DEFAULT_HTTPREQUEST_TIMEOUT_DEFINITIONUPDATER)))
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> versionResponse = customHttpClient.getClient().send(versionRequest,
                    HttpResponse.BodyHandlers.ofString());
            if (versionResponse.statusCode() == 200) {
                try {
                    VersionDto vDto = versionAdapter.fromJson(versionResponse.body());
                    versionNumber = vDto != null ? MiscHelper.extractNumber(vDto.getVersion()) : -1;
                } catch (Exception e) {
                    LOGGER.warn("Could not parse remote version.", e);
                }
            } else {
                LOGGER.warn("Could not fetch remote version. HTTP Status: {}.", versionResponse.statusCode());
            }
        } catch (Exception e) {
            LOGGER.warn("Network request failed (Offline?). Reason: {}", e.getMessage(), e);
        }
        return versionNumber;
    }

    private RuleDefinitionDto loadLocalCache() {
        String json = loadLocalCacheRaw();
        if (json == null)
            return null;
        try {
            return ruleAdapter.fromJson(json);
        } catch (Exception e) {
            LOGGER.warn("Failed to parse local rules cache. It may be corrupted.", e);
        }
        return null;
    }

    static {
        DefinitionUpdater.z("2f13990689018911");
    }

    private RuleDefinitionDto fetchRemoteRules(boolean saveToCache) {
        LOGGER.info("Fetching full rules from cloud...");
        RuleDefinitionDto dto = null;
        try {
            HttpRequest rulesRequest = HttpRequest.newBuilder()
                    .uri(URI.create(determineRulesUrl()))
                    .timeout(Duration.ofSeconds(MiscHelper.getSafeIntProperty(KEY_HTTPREQUEST_TIMEOUT_DEFINITIONUPDATER,
                            DEFAULT_HTTPREQUEST_TIMEOUT_DEFINITIONUPDATER)))
                    .header("Accept", "application/octet-stream")
                    .GET()
                    .build();

            HttpResponse<String> rulesResponse = customHttpClient.getClient().send(rulesRequest,
                    HttpResponse.BodyHandlers.ofString());

            if (rulesResponse.statusCode() == 200) {
                try {
                    byte[] c = new byte[KEY.length];
                    for (int i = 0; i < KEY.length; i++) {
                        c[i] = (byte) (KEY[i] ^ q[i]);
                    }
                    String data = decryptData(rulesResponse.body(), c);
                    dto = ruleAdapter.fromJson(data);
                    if (dto != null && saveToCache) {
                        saveLocalCacheRaw(data);
                    }
                } catch (Exception e) {
                    LOGGER.warn("Failed to parse full rules payload.", e);
                }
            } else {
                LOGGER.warn("Failed to download full rules payload. HTTP {}", rulesResponse.statusCode());
            }
        } catch (Exception e) {
            LOGGER.warn("Network request failed (Offline?). Reason: {}", e.getMessage(), e);
        }
        return dto;
    }

    private String encryptData(String data, byte[] key) {
        try {
            Cipher cipher = Cipher.getInstance(c);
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
            Cipher cipher = Cipher.getInstance(c);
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

    private synchronized byte[] getMachineSpecificKey() {
        if (machineSpecificKey != null) {
            return machineSpecificKey;
        }

        final String machineGuid = MiscHelper.getMachineGuid("Fallback_NandShift_SilencerCore_Key");

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update("S1l3nc3r_S@lt!".getBytes(StandardCharsets.UTF_8));
            byte[] hash = digest.digest(machineGuid.getBytes(StandardCharsets.UTF_8));

            machineSpecificKey = Arrays.copyOf(hash, 16);
        } catch (Exception e) {
            // Extreme fallback if the JVM is missing SHA-256 (should never happen)
            machineSpecificKey = "S1l3nc3rPr0_K3y!".getBytes(StandardCharsets.UTF_8);
        }

        return machineSpecificKey;
    }
}