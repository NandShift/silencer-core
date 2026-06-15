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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;

import com.nandshift.silencercore.models.json.LatestReleaseDto;

public class AppVersionCheckerTest {

    @Test
    @SuppressWarnings({ "unchecked", "null" })
    void testFetchLatestRelease() throws Exception {
        CustomHttpClient customClient = mock(CustomHttpClient.class);
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);

        when(customClient.getClient()).thenReturn(httpClient);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"tag_name\": \"1.0.1\"}");

        SystemState systemState = mock(SystemState.class);

        AppVersionChecker.initialize(customClient, systemState);
        AppVersionChecker checker = AppVersionChecker.getInstance();

        LatestReleaseDto dto = checker.fetchLatestRelease();
        assertNotNull(dto);
        assertEquals("1.0.1", dto.getTag_name());
    }

    @Test
    @SuppressWarnings({ "unchecked", "null" })
    void testFetchLatestReleaseFailure() throws Exception {
        CustomHttpClient customClient = mock(CustomHttpClient.class);
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);

        when(customClient.getClient()).thenReturn(httpClient);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);
        when(response.statusCode()).thenReturn(404);

        SystemState systemState = mock(SystemState.class);

        AppVersionChecker.initialize(customClient, systemState);
        AppVersionChecker checker = AppVersionChecker.getInstance();

        LatestReleaseDto dto = checker.fetchLatestRelease();
        assertNull(dto);
    }

    @SuppressWarnings("null")
    @Test
    void testIsUpdateAvailable() throws Exception {
        SystemState systemState = mock(SystemState.class);
        when(systemState.getAppVersion()).thenReturn("1.0.0");

        CustomHttpClient customClient = mock(CustomHttpClient.class);
        AppVersionChecker.initialize(customClient, systemState);
        AppVersionChecker checker = AppVersionChecker.getInstance();

        LatestReleaseDto dto = new LatestReleaseDto();
        dto.setTag_name("1.0.1");

        assertTrue(checker.isUpdateAvailable(dto));

        dto.setTag_name("1.0.0");
        assertFalse(checker.isUpdateAvailable(dto));

        dto.setTag_name("0.9.9");
        assertFalse(checker.isUpdateAvailable(dto));

        assertFalse(checker.isUpdateAvailable(null));
    }
}
