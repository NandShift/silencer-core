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
    private Boolean autoFreezeOnTarget; // pro
    private Boolean contextProfilesEnabled; // pro
    private Integer autoFreezeMonitoringInterval; // pro
    private Integer autoFreezeStartupDelay; // pro
    private Boolean autoRamDrop; // pro
    private Integer autoRamDropDelaySeconds; // pro
    private Boolean panicResumeInclTelemetry; // pro
    private Boolean panicResumeInclTarget; // pro
    private ExitBehavior exitBehavior; // pro
    private Boolean keepConfigOnUninstall;

    private List<KeyValuePair<String, String>> targetList;
    private List<KeyValuePair<String, String>> customSafeList;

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

    public Boolean getAutoFreezeOnTarget() {
        return autoFreezeOnTarget;
    }

    public void setAutoFreezeOnTarget(Boolean autoFreezeOnTarget) {
        this.autoFreezeOnTarget = autoFreezeOnTarget;
    }

    public Boolean getContextProfilesEnabled() {
        return contextProfilesEnabled;
    }

    public void setContextProfilesEnabled(Boolean contextProfilesEnabled) {
        this.contextProfilesEnabled = contextProfilesEnabled;
    }

    public Integer getAutoFreezeMonitoringInterval() {
        return autoFreezeMonitoringInterval;
    }

    public void setAutoFreezeMonitoringInterval(Integer autoFreezeMonitoringInterval) {
        this.autoFreezeMonitoringInterval = autoFreezeMonitoringInterval;
    }

    public Integer getAutoFreezeStartupDelay() {
        return autoFreezeStartupDelay;
    }

    public void setAutoFreezeStartupDelay(Integer autoFreezeStartupDelay) {
        this.autoFreezeStartupDelay = autoFreezeStartupDelay;
    }

    public Boolean getAutoRamDrop() {
        return autoRamDrop;
    }

    public void setAutoRamDrop(Boolean autoRamDrop) {
        this.autoRamDrop = autoRamDrop;
    }

    public Integer getAutoRamDropDelaySeconds() {
        return autoRamDropDelaySeconds;
    }

    public void setAutoRamDropDelaySeconds(Integer ramDropDelaySeconds) {
        this.autoRamDropDelaySeconds = ramDropDelaySeconds;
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

    public ExitBehavior getExitBehavior() {
        return exitBehavior;
    }

    public void setExitBehavior(ExitBehavior exitBehavior) {
        this.exitBehavior = exitBehavior;
    }

    public Boolean getKeepConfigOnUninstall() {
        return keepConfigOnUninstall;
    }

    public void setKeepConfigOnUninstall(Boolean keepConfigOnUninstall) {
        this.keepConfigOnUninstall = keepConfigOnUninstall;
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
