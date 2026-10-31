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
import com.nandshift.silencercore.models.UiPrefs;
import com.nandshift.silencercore.models.json.UiPrefsDto;
import com.squareup.moshi.JsonAdapter;
import com.squareup.moshi.Moshi;

public class UiPrefsStore {
    private static final Logger LOGGER = LoggerFactory.getLogger(UiPrefsStore.class);

    private static final String KEY_UI_PREFS_FILENAME = "ui_prefs.filename";

    private ResourceBundle properties;
    private JsonAdapter<UiPrefsDto> jsonAdapter;

    private static final UiPrefsStore INSTANCE = new UiPrefsStore();

    private UiPrefsStore() {

    }

    public static UiPrefsStore getInstance() {
        if (INSTANCE.jsonAdapter == null) {
            throw new IllegalArgumentException("UiPrefsStore is not initialized yet.");
        }
        return INSTANCE;
    }

    @SuppressWarnings("null")
    public static void initialize() throws InitializeException {
        try {
            LOGGER.info("Initializing UiPrefsStore...");
            INSTANCE.properties = ResourceBundle.getBundle(SilencerCore.CONSTANT_PROPERTIES);
            Moshi moshi = new Moshi.Builder().build();
            INSTANCE.jsonAdapter = moshi.adapter(UiPrefsDto.class);
            LOGGER.info("UiPrefsStore initialized.");
        } catch (Throwable e) {
            throw new InitializeException(UiPrefsStore.class.getName(), e);
        }
    }

    private String getUiPrefsFilePath() {
        return MiscHelper.getConfigDir() + "\\" + properties.getString(KEY_UI_PREFS_FILENAME);
    }

    public UiPrefs loadUiPrefs() {
        LOGGER.debug("Loading ui_prefs from {}", getUiPrefsFilePath());
        Path path = Paths.get(getUiPrefsFilePath());
        if (!Files.exists(path)) {
            LOGGER.info("ui_prefs file not found. Creating default ui_prefs at {}", path);
            saveUiPrefsDto(new UiPrefsDto());
            return new UiPrefs();
        }
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            UiPrefsDto dto = jsonAdapter.fromJson(json);
            UiPrefs uiPrefs = new UiPrefs();
            uiPrefs.dashboardX = dto.getDashboardX();
            uiPrefs.dashboardY = dto.getDashboardY();
            uiPrefs.dashboardWidth = dto.getDashboardWidth();
            uiPrefs.dashboardHeight = dto.getDashboardHeight();
            uiPrefs.settingsX = dto.getSettingsX();
            uiPrefs.settingsY = dto.getSettingsY();
            uiPrefs.settingsWidth = dto.getSettingsWidth();
            uiPrefs.settingsHeight = dto.getSettingsHeight();
            return uiPrefs;
        } catch (Exception e) {
            LOGGER.error("Failed to load ui_prefs.", e);
            return new UiPrefs();
        }
    }

    public boolean persistUiPrefs(UiPrefs uiPrefs) {
        UiPrefsDto dto = new UiPrefsDto();
        if (uiPrefs != null) {
            dto.setDashboardX(uiPrefs.dashboardX);
            dto.setDashboardY(uiPrefs.dashboardY);
            dto.setDashboardWidth(uiPrefs.dashboardWidth);
            dto.setDashboardHeight(uiPrefs.dashboardHeight);
            dto.setSettingsX(uiPrefs.settingsX);
            dto.setSettingsY(uiPrefs.settingsY);
            dto.setSettingsWidth(uiPrefs.settingsWidth);
            dto.setSettingsHeight(uiPrefs.settingsHeight);
        }
        return saveUiPrefsDto(dto);
    }

    private boolean saveUiPrefsDto(UiPrefsDto dto) {
        try {
            File dir = new File(MiscHelper.getConfigDir());
            if (!dir.exists() && !dir.mkdirs()) {
                LOGGER.error("Failed to create configuration directory: {}", dir);
                return false;
            }
            String json = jsonAdapter.indent("  ").toJson(dto);
            MiscHelper.saveContentToFile(getUiPrefsFilePath(), json);
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to save ui_prefs", e);
            return false;
        }
    }
}
