/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ResourceBundle;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nandshift.silencercore.SilencerCore;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.models.InitialLocalRulesResult;

public class DefinitionUpdaterTest {

    @BeforeEach
    void setUp() throws Exception {
        ResourceBundle properties = ResourceBundle
                .getBundle(SilencerCore.CONSTANT_PROPERTIES);
        String cacheFile = MiscHelper.getConfigDir() + "\\" + properties.getString("rules.cache.filename");
        Files.deleteIfExists(Paths.get(cacheFile));
    }

    @Test
    @SuppressWarnings({ "unchecked", "null" })
    void testLoadInitialRulesSync() throws Exception {
        CustomHttpClient customClient = mock(CustomHttpClient.class);
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        SystemState systemState = mock(SystemState.class);

        when(customClient.getClient()).thenReturn(httpClient);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);
        when(response.statusCode()).thenReturn(404); // force fallback

        DefinitionUpdater.initialize(customClient, systemState);
        DefinitionUpdater updater = DefinitionUpdater.getInstance();

        InitialLocalRulesResult result = updater.loadInitialLocalRules();
        assertNotNull(result.rules());
    }

}
