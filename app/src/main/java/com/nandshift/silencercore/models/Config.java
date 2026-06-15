/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models;

import java.util.List;

public class Config {
    private Theme theme; // pro
    private Language language;
    private Boolean autoStart;
    private Integer dashboardRefreshInterval;
    private String globalHotkey; // pro
    private Boolean autoFreezeOnTarget; // pro
    private Boolean autoInstantRamDrop; // pro
    private Boolean panicResumeInclTelemetry; // pro
    private Boolean panicResumeInclTarget; // pro

    private List<KeyValuePair<String, String>> targetList;
    private List<KeyValuePair<String, String>> customSafeList;

    private Boolean keepConfigOnUninstall;

    private Boolean enableProxy;
    private String proxyHost;
    private Integer proxyPort;
    private String proxyUsername;
    private String proxyPassword;

    public Theme getTheme() {
        return theme;
    }

    public void setTheme(Theme theme) {
        this.theme = theme;
    }

    public Language getLanguage() {
        return language;
    }

    public void setLanguage(Language language) {
        this.language = language;
    }

    public Boolean getAutoStart() {
        return autoStart;
    }

    public void setAutoStart(Boolean autoStart) {
        this.autoStart = autoStart;
    }

    public Integer getDashboardRefreshInterval() {
        return dashboardRefreshInterval;
    }

    public void setDashboardRefreshInterval(Integer dashboardRefreshInterval) {
        this.dashboardRefreshInterval = dashboardRefreshInterval;
    }

    public String getGlobalHotkey() {
        return globalHotkey;
    }

    public void setGlobalHotkey(String globalHotkey) {
        this.globalHotkey = globalHotkey;
    }

    public Boolean getAutoFreezeOnTarget() {
        return autoFreezeOnTarget;
    }

    public void setAutoFreezeOnTarget(Boolean autoFreezeOnTarget) {
        this.autoFreezeOnTarget = autoFreezeOnTarget;
    }

    public Boolean getAutoInstantRamDrop() {
        return autoInstantRamDrop;
    }

    public void setAutoInstantRamDrop(Boolean autoInstantRamDrop) {
        this.autoInstantRamDrop = autoInstantRamDrop;
    }

    public Boolean getPanicResumeInclTelemetry() {
        return panicResumeInclTelemetry;
    }

    public void setPanicResumeInclTelemetry(Boolean panicResumeInclTelemetry) {
        this.panicResumeInclTelemetry = panicResumeInclTelemetry;
    }

    public Boolean getPanicResumeInclTarget() {
        return panicResumeInclTarget;
    }

    public void setPanicResumeInclTarget(Boolean panicResumeInclTarget) {
        this.panicResumeInclTarget = panicResumeInclTarget;
    }

    public List<KeyValuePair<String, String>> getTargetList() {
        return targetList;
    }

    public void setTargetList(List<KeyValuePair<String, String>> targetList) {
        this.targetList = targetList;
    }

    public List<KeyValuePair<String, String>> getCustomSafeList() {
        return customSafeList;
    }

    public void setCustomSafeList(List<KeyValuePair<String, String>> customSafeList) {
        this.customSafeList = customSafeList;
    }

    public Boolean getKeepConfigOnUninstall() {
        return keepConfigOnUninstall;
    }

    public void setKeepConfigOnUninstall(Boolean keepConfigOnUninstall) {
        this.keepConfigOnUninstall = keepConfigOnUninstall;
    }

    public Boolean getEnableProxy() {
        return enableProxy;
    }

    public void setEnableProxy(Boolean enableProxy) {
        this.enableProxy = enableProxy;
    }

    public String getProxyHost() {
        return proxyHost;
    }

    public void setProxyHost(String proxyHost) {
        this.proxyHost = proxyHost;
    }

    public Integer getProxyPort() {
        return proxyPort;
    }

    public void setProxyPort(Integer proxyPort) {
        this.proxyPort = proxyPort;
    }

    public String getProxyUsername() {
        return proxyUsername;
    }
    
    public void setProxyUsername(String proxyUsername) {
        this.proxyUsername = proxyUsername;
    }

    public String getProxyPassword() {
        return proxyPassword;
    }

    public void setProxyPassword(String proxyPassword) {
        this.proxyPassword = proxyPassword;
    }

}
