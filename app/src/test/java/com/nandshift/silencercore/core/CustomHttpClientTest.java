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
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;

public class CustomHttpClientTest {

    @Test
    void testInitializeAndGetInstance() throws Exception {
        @SuppressWarnings("null")
        ConfigManager configManager = mock(ConfigManager.class);
        when(configManager.isEnableProxy()).thenReturn(false);

        CustomHttpClient.initialize(configManager);
        CustomHttpClient client = CustomHttpClient.getInstance();

        assertNotNull(client);
        assertNotNull(client.getClient());
    }

    @Test
    void testProxyEnabledWithoutHost() throws Exception {
        @SuppressWarnings("null")
        ConfigManager configManager = mock(ConfigManager.class);
        when(configManager.isEnableProxy()).thenReturn(true);
        when(configManager.getProxyHost()).thenReturn("");

        CustomHttpClient.initialize(configManager);
        CustomHttpClient client = CustomHttpClient.getInstance();

        assertNotNull(client.getClient());
    }

    @Test
    void testProxyEnabledWithHost() throws Exception {
        @SuppressWarnings("null")
        ConfigManager configManager = mock(ConfigManager.class);
        when(configManager.isEnableProxy()).thenReturn(true);
        when(configManager.getProxyHost()).thenReturn("127.0.0.1");
        when(configManager.getProxyPort()).thenReturn(8080);
        when(configManager.getProxyUsername()).thenReturn("user");
        when(configManager.getProxyPassword()).thenReturn("pass");

        CustomHttpClient.initialize(configManager);
        CustomHttpClient client = CustomHttpClient.getInstance();

        assertNotNull(client.getClient());
    }
}
