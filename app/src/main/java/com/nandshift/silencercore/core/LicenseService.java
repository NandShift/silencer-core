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
import java.util.ResourceBundle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.models.json.LicenseKeyDto;
import com.squareup.moshi.JsonAdapter;
import com.squareup.moshi.Moshi;

public class LicenseService {

    private static final String KEY_DEFAULT_LICENSE_KEY = "default.license.key";
    private static final String KEY_LICENSE_FILENAME = "license.filename";
    private static final Logger LOGGER = LoggerFactory.getLogger(LicenseService.class);

    private JsonAdapter<LicenseKeyDto> licenseJsonAdapter;
    private ResourceBundle properties;
    private String licenseKey;

    private static final LicenseService INSTANCE = new LicenseService();

    private LicenseService() {
    }

    public static LicenseService getInstance() {
        if (INSTANCE.licenseJsonAdapter == null) {
            throw new IllegalStateException("LicenseService is not initialized yet.");
        }
        return INSTANCE;
    }

    @SuppressWarnings("null")
    public static void initialize() throws InitializeException {
        try {
            LOGGER.info("Initializing LicenseService...");
            Moshi moshi = new Moshi.Builder().build();
            INSTANCE.licenseJsonAdapter = moshi.adapter(LicenseKeyDto.class);
            INSTANCE.properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
            INSTANCE.licenseKey = INSTANCE.properties.getString(KEY_DEFAULT_LICENSE_KEY);
            if (!INSTANCE.loadLicenseKey()) {
                LOGGER.error("Failed to load license key during startup");
                throw new InitializeException(LicenseService.class.getName(), "Failed to load license key");
            }
            LOGGER.info("LicenseService initialized.");
        } catch (Throwable e) {
            throw new InitializeException(LicenseService.class.getName(), e);
        }
    }

    public synchronized boolean loadLicenseKey() {
        LOGGER.info("Loading license key from {}", getLicenseFilePath());
        Path path = Paths.get(getLicenseFilePath());
        if (!Files.exists(path)) {
            LOGGER.info("License Key file not found. Creating default license.json at {}", path);
            if (saveLicenseKey(licenseKey)) // Generate the file with defaults
                return true;
            else
                return false;
        }
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            LicenseKeyDto dto = licenseJsonAdapter.fromJson(json);
            if (dto != null) {
                this.licenseKey = dto.getLicenseKey() != null ? dto.getLicenseKey()
                        : properties.getString(KEY_DEFAULT_LICENSE_KEY);
            }
            LOGGER.info("License key loaded successfully.");
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to load license key.", e);
            return false;
        }
    }

    public synchronized boolean saveLicenseKey(String licenseKey) {
        if (licenseKey == null) {
            throw new IllegalArgumentException("License key cannot be null.");
        }
        LOGGER.info("Saving license key to {}", getLicenseFilePath());
        LicenseKeyDto dto = new LicenseKeyDto();
        dto.setLicenseKey(licenseKey);
        boolean success = saveLicenseKeyDto(dto);
        if (success) {
            this.licenseKey = licenseKey;
            LOGGER.info("License key saved successfully.");
        }
        return success;
    }

    private boolean saveLicenseKeyDto(LicenseKeyDto dto) {
        try {
            File dir = new File(MiscHelper.getConfigDir());
            if (!dir.exists() && !dir.mkdirs()) {
                LOGGER.error("Failed to create configuration directory: {}", dir);
                return false;
            }
            String json = licenseJsonAdapter.indent("  ").toJson(dto);
            MiscHelper.saveContentToFile(getLicenseFilePath(), json);
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to save license key", e);
            return false;
        }
    }

    private String getLicenseFilePath() {
        return MiscHelper.getConfigDir() + "\\" + properties.getString(KEY_LICENSE_FILENAME);
    }

    public String getLicenseKey() {
        return licenseKey;
    }

    public boolean activateLicense(String key) {
        // method stub
        return false;
    }

    public boolean isValidLicense() {
        // method stub
        return false;
    }
}
