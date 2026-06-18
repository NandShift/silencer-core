/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ResourceBundle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.models.json.LatestReleaseDto;
import com.squareup.moshi.JsonAdapter;
import com.squareup.moshi.Moshi;

public class AppVersionChecker {
    private static final Logger LOGGER = LoggerFactory.getLogger(AppVersionChecker.class);
    private static final String KEY_LATEST_RELEASE_URL = "latest.release.url";
    private static final String KEY_HTTPREQUEST_TIMEOUT_APPVERSIONCHECKER = "httprequest.timeout.appversionchecker";
    private static final int DEFAULT_HTTPREQUEST_TIMEOUT_APPVERSIONCHECKER = 15;

    private CustomHttpClient customHttpClient;
    private JsonAdapter<LatestReleaseDto> jsonAdapter;
    private ResourceBundle properties;
    private SystemState systemState;

    private static final AppVersionChecker INSTANCE = new AppVersionChecker();

    private AppVersionChecker() {
    }

    public static AppVersionChecker getInstance() {
        if (INSTANCE.customHttpClient == null)
            throw new IllegalStateException("AppVersionChecker is not initialized yet");
        return INSTANCE;
    }

    @SuppressWarnings("null")
    public static void initialize(CustomHttpClient customHttpClient, SystemState systemState)
            throws InitializeException {
        try {
            LOGGER.info("Initializing AppVersionChecker...");
            INSTANCE.customHttpClient = customHttpClient;
            Moshi moshi = new Moshi.Builder().build();
            INSTANCE.jsonAdapter = moshi.adapter(LatestReleaseDto.class);
            INSTANCE.properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
            INSTANCE.systemState = systemState;
            LOGGER.info("AppVersionChecker initialized");
        } catch (Throwable e) {
            throw new InitializeException(AppVersionChecker.class.getName(), e);
        }
    }

    public LatestReleaseDto fetchLatestRelease() {
        LOGGER.info("Fetching latest release from cloud...");
        LatestReleaseDto dto = null;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getString(KEY_LATEST_RELEASE_URL)))
                    .timeout(Duration.ofSeconds(MiscHelper.getSafeIntProperty(KEY_HTTPREQUEST_TIMEOUT_APPVERSIONCHECKER,
                            DEFAULT_HTTPREQUEST_TIMEOUT_APPVERSIONCHECKER)))
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = customHttpClient.getClient().send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                try {
                    dto = jsonAdapter.fromJson(response.body());
                } catch (Exception e) {
                    LOGGER.warn("Failed to parse latest release payload.", e);
                }
            } else {
                LOGGER.warn("Failed to download latest release payload. HTTP {}", response.statusCode());
            }
        } catch (Exception e) {
            LOGGER.warn("Network request failed (Offline?). Reason: {}", e.getMessage(), e);
        }
        return dto;
    }

    public boolean isUpdateAvailable(LatestReleaseDto dto) {
        if (dto == null)
            return false;
        int appVersion = MiscHelper.extractNumber(systemState.getAppVersion());
        int latestVersion = MiscHelper.extractNumber(dto.getTag_name());
        return latestVersion > appVersion;
    }
}
