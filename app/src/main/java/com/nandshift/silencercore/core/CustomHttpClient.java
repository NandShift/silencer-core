/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import java.net.Authenticator;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.ProxySelector;
import java.net.http.HttpClient;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;

public class CustomHttpClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(CustomHttpClient.class);
    private static final String KEY_HTTPCLIENT_CONNECTION_TIMEOUT_SEC = "httpclient.connection.timeout.sec";
    private static final int DEFAULT_HTTPCLIENT_CONNECTION_TIMEOUT_SEC = 10;
    private ConfigManager configManager;
    private HttpClient httpClient;

    private static final CustomHttpClient INSTANCE = new CustomHttpClient();

    private CustomHttpClient() {
    }

    public static CustomHttpClient getInstance() {
        if (INSTANCE.httpClient == null)
            throw new IllegalStateException("CustomHttpClient is not initilized yet.");
        return INSTANCE;
    }

    public static void initialize(ConfigManager configManager) throws InitializeException {
        try {
            LOGGER.info("Initializing CustomHttpClient...");
            INSTANCE.configManager = configManager;
            INSTANCE.buildHttpClient();
            LOGGER.info("CustomHttpClient initialized.");
        } catch (Throwable e) {
            throw new InitializeException(DefinitionUpdater.class.getName(), e);
        }
    }

    public synchronized void buildHttpClient() {
        LOGGER.info("Building HTTP Client...");
        HttpClient.Builder builder = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .connectTimeout(Duration.ofSeconds(MiscHelper.getSafeIntProperty(KEY_HTTPCLIENT_CONNECTION_TIMEOUT_SEC,
                        DEFAULT_HTTPCLIENT_CONNECTION_TIMEOUT_SEC)));
        if (!configManager.isEnableProxy()) {
            LOGGER.info("Proxy is disabled.");
        } else if (MiscHelper.isNotBlank(configManager.getProxyHost())) {
            builder.proxy(ProxySelector
                    .of(new InetSocketAddress(configManager.getProxyHost(), configManager.getProxyPort())));
            LOGGER.info("Proxy Host: {}, Proxy Port: {}", configManager.getProxyHost(), configManager.getProxyPort());
            if (MiscHelper.isNotBlank(configManager.getProxyUsername())) {
                builder.authenticator(new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(
                                configManager.getProxyUsername(),
                                MiscHelper.isNotBlank(configManager.getProxyPassword())
                                        ? configManager.getProxyPassword().toCharArray()
                                        : new char[0]);
                    }
                });
                LOGGER.info("Proxy Username: {}", configManager.getProxyUsername());
            } else {
                LOGGER.info("Proxy Username is not set.");
            }
        } else {
            LOGGER.info("Proxy is enabled but proxy host is not set.");
        }
        httpClient = builder.build();
    }

    public HttpClient getClient() {
        return httpClient;
    }

}
