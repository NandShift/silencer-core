/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import javafx.scene.image.Image;

public class ImageBundle {
    private static final String ICON_PATH = "/icons/";

    public static final String KEY_SP_24_24 = "SilencerCore24x24.png";
    public static final String KEY_SP_64_64 = "SilencerCore64x64.png";
    public static final String KEY_SP_CRITICAL_PROCESS_24 = "SilencerCoreCriticalProcess24.png";
    public static final String KEY_SP_CUSTOM_SAFE_24 = "SilencerCoreCustomSafe24.png";
    public static final String KEY_SP_FIXED_SAFE_24 = "SilencerCoreFixedSafe24.png";
    public static final String KEY_SP_TELEMETRY_24 = "SilencerCoreTelemetry24.png";

    private static final Map<String, Image> imageMap = new HashMap<>();

    static {
        imageMap.put(KEY_SP_24_24, loadImage(KEY_SP_24_24));
        imageMap.put(KEY_SP_64_64, loadImage(KEY_SP_64_64));
        imageMap.put(KEY_SP_CRITICAL_PROCESS_24, loadImage(KEY_SP_CRITICAL_PROCESS_24));
        imageMap.put(KEY_SP_CUSTOM_SAFE_24, loadImage(KEY_SP_CUSTOM_SAFE_24));
        imageMap.put(KEY_SP_FIXED_SAFE_24, loadImage(KEY_SP_FIXED_SAFE_24));
        imageMap.put(KEY_SP_TELEMETRY_24, loadImage(KEY_SP_TELEMETRY_24));
    }

    private static Image loadImage(String key) {
        URL url = ImageBundle.class.getResource(ICON_PATH + key);
        return new Image(url.toString());
    }

    public static Image getImage(String key) {
        return imageMap.get(key);
    }

    private ImageBundle() {
    }
}
