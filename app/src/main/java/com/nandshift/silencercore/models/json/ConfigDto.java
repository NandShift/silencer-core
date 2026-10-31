/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models.json;

import java.util.List;

/**
 * Data Transfer Object (DTO) strictly for Moshi Serialization.
 */
public class ConfigDto {
    private String theme; // pro
    private String language;
    private boolean autoStart;
    private int dashboardRefreshInterval;
    private boolean autoFreezeOnTarget; // pro
    private boolean contextProfilesEnabled; // pro
    private int autoFreezeMonitoringInterval; // pro
    private int autoFreezeStartupDelay; // pro
    private boolean autoRamDrop; // pro
    private int autoRamDropDelaySeconds; // pro
    private boolean panicResumeInclTelemetry; // pro
    private boolean panicResumeInclTarget; // pro
    private String exitBehavior; // pro
    private boolean keepConfigOnUninstall;

    private List<KeyValuePairDto> targetList;
    private List<KeyValuePairDto> customSafeList;

    private boolean enableProxy;
    private String proxyHost;
    private int proxyPort;
    private String proxyUsername;
    private String proxyPassword;

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public boolean isAutoStart() {
        return autoStart;
    }

    public void setAutoStart(boolean autoStart) {
        this.autoStart = autoStart;
    }

    public int getDashboardRefreshInterval() {
        return dashboardRefreshInterval;
    }

    public void setDashboardRefreshInterval(int dashboardRefreshInterval) {
        this.dashboardRefreshInterval = dashboardRefreshInterval;
    }

    public boolean isAutoFreezeOnTarget() {
        return autoFreezeOnTarget;
    }

    public void setAutoFreezeOnTarget(boolean autoFreezeOnTarget) {
        this.autoFreezeOnTarget = autoFreezeOnTarget;
    }

    public boolean isContextProfilesEnabled() {
        return contextProfilesEnabled;
    }

    public void setContextProfilesEnabled(boolean contextProfilesEnabled) {
        this.contextProfilesEnabled = contextProfilesEnabled;
    }

    public int getAutoFreezeMonitoringInterval() {
        return autoFreezeMonitoringInterval;
    }

    public void setAutoFreezeMonitoringInterval(int autoFreezeMonitoringInterval) {
        this.autoFreezeMonitoringInterval = autoFreezeMonitoringInterval;
    }

    public int getAutoFreezeStartupDelay() {
        return autoFreezeStartupDelay;
    }

    public void setAutoFreezeStartupDelay(int autoFreezeStartupDelay) {
        this.autoFreezeStartupDelay = autoFreezeStartupDelay;
    }

    public boolean isAutoRamDrop() {
        return autoRamDrop;
    }

    public void setAutoRamDrop(boolean autoRamDrop) {
        this.autoRamDrop = autoRamDrop;
    }

    public int getAutoRamDropDelaySeconds() {
        return autoRamDropDelaySeconds;
    }

    public void setAutoRamDropDelaySeconds(int autoRamDropDelaySeconds) {
        this.autoRamDropDelaySeconds = autoRamDropDelaySeconds;
    }

    public boolean isPanicResumeInclTelemetry() {
        return panicResumeInclTelemetry;
    }

    public void setPanicResumeInclTelemetry(boolean panicResumeInclTelemetry) {
        this.panicResumeInclTelemetry = panicResumeInclTelemetry;
    }

    public boolean isPanicResumeInclTarget() {
        return panicResumeInclTarget;
    }

    public void setPanicResumeInclTarget(boolean panicResumeInclTarget) {
        this.panicResumeInclTarget = panicResumeInclTarget;
    }

    public String getExitBehavior() {
        return exitBehavior;
    }

    public void setExitBehavior(String exitBehavior) {
        this.exitBehavior = exitBehavior;
    }

    public boolean isKeepConfigOnUninstall() {
        return keepConfigOnUninstall;
    }

    public void setKeepConfigOnUninstall(boolean keepConfigOnUninstall) {
        this.keepConfigOnUninstall = keepConfigOnUninstall;
    }

    public List<KeyValuePairDto> getTargetList() {
        return targetList;
    }

    public void setTargetList(List<KeyValuePairDto> targetList) {
        this.targetList = targetList;
    }

    public List<KeyValuePairDto> getCustomSafeList() {
        return customSafeList;
    }

    public void setCustomSafeList(List<KeyValuePairDto> customSafeList) {
        this.customSafeList = customSafeList;
    }

    public boolean isEnableProxy() {
        return enableProxy;
    }

    public void setEnableProxy(boolean enableProxy) {
        this.enableProxy = enableProxy;
    }

    public String getProxyHost() {
        return proxyHost;
    }

    public void setProxyHost(String proxyHost) {
        this.proxyHost = proxyHost;
    }

    public int getProxyPort() {
        return proxyPort;
    }

    public void setProxyPort(int proxyPort) {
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

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((theme == null) ? 0 : theme.hashCode());
        result = prime * result + ((language == null) ? 0 : language.hashCode());
        result = prime * result + (autoStart ? 1231 : 1237);
        result = prime * result + dashboardRefreshInterval;
        result = prime * result + (autoFreezeOnTarget ? 1231 : 1237);
        result = prime * result + (contextProfilesEnabled ? 1231 : 1237);
        result = prime * result + autoFreezeMonitoringInterval;
        result = prime * result + autoFreezeStartupDelay;
        result = prime * result + (autoRamDrop ? 1231 : 1237);
        result = prime * result + autoRamDropDelaySeconds;
        result = prime * result + (panicResumeInclTelemetry ? 1231 : 1237);
        result = prime * result + (panicResumeInclTarget ? 1231 : 1237);
        result = prime * result + ((exitBehavior == null) ? 0 : exitBehavior.hashCode());
        result = prime * result + (keepConfigOnUninstall ? 1231 : 1237);
        result = prime * result + ((targetList == null) ? 0 : targetList.hashCode());
        result = prime * result + ((customSafeList == null) ? 0 : customSafeList.hashCode());
        result = prime * result + (enableProxy ? 1231 : 1237);
        result = prime * result + ((proxyHost == null) ? 0 : proxyHost.hashCode());
        result = prime * result + proxyPort;
        result = prime * result + ((proxyUsername == null) ? 0 : proxyUsername.hashCode());
        result = prime * result + ((proxyPassword == null) ? 0 : proxyPassword.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        ConfigDto other = (ConfigDto) obj;
        if (theme == null) {
            if (other.theme != null)
                return false;
        } else if (!theme.equals(other.theme))
            return false;
        if (language == null) {
            if (other.language != null)
                return false;
        } else if (!language.equals(other.language))
            return false;
        if (autoStart != other.autoStart)
            return false;
        if (dashboardRefreshInterval != other.dashboardRefreshInterval)
            return false;
        if (autoFreezeOnTarget != other.autoFreezeOnTarget)
            return false;
        if (contextProfilesEnabled != other.contextProfilesEnabled)
            return false;
        if (autoFreezeMonitoringInterval != other.autoFreezeMonitoringInterval)
            return false;
        if (autoFreezeStartupDelay != other.autoFreezeStartupDelay)
            return false;
        if (autoRamDrop != other.autoRamDrop)
            return false;
        if (autoRamDropDelaySeconds != other.autoRamDropDelaySeconds)
            return false;
        if (panicResumeInclTelemetry != other.panicResumeInclTelemetry)
            return false;
        if (panicResumeInclTarget != other.panicResumeInclTarget)
            return false;
        if (exitBehavior == null) {
            if (other.exitBehavior != null)
                return false;
        } else if (!exitBehavior.equals(other.exitBehavior))
            return false;
        if (keepConfigOnUninstall != other.keepConfigOnUninstall)
            return false;
        if (targetList == null) {
            if (other.targetList != null)
                return false;
        } else if (!targetList.equals(other.targetList))
            return false;
        if (customSafeList == null) {
            if (other.customSafeList != null)
                return false;
        } else if (!customSafeList.equals(other.customSafeList))
            return false;
        if (enableProxy != other.enableProxy)
            return false;
        if (proxyHost == null) {
            if (other.proxyHost != null)
                return false;
        } else if (!proxyHost.equals(other.proxyHost))
            return false;
        if (proxyPort != other.proxyPort)
            return false;
        if (proxyUsername == null) {
            if (other.proxyUsername != null)
                return false;
        } else if (!proxyUsername.equals(other.proxyUsername))
            return false;
        if (proxyPassword == null) {
            if (other.proxyPassword != null)
                return false;
        } else if (!proxyPassword.equals(other.proxyPassword))
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "ConfigDto [theme=" + theme + ", language=" + language + ", autoStart=" + autoStart
                + ", dashboardRefreshInterval=" + dashboardRefreshInterval + ", autoFreezeOnTarget="
                + autoFreezeOnTarget + ", contextProfilesEnabled=" + contextProfilesEnabled
                + ", autoFreezeMonitoringInterval=" + autoFreezeMonitoringInterval + ", autoFreezeStartupDelay="
                + autoFreezeStartupDelay + ", autoRamDrop=" + autoRamDrop + ", autoRamDropDelaySeconds="
                + autoRamDropDelaySeconds + ", panicResumeInclTelemetry=" + panicResumeInclTelemetry
                + ", panicResumeInclTarget=" + panicResumeInclTarget + ", exitBehavior=" + exitBehavior
                + ", keepConfigOnUninstall=" + keepConfigOnUninstall + ", targetList=" + targetList
                + ", customSafeList=" + customSafeList + ", enableProxy=" + enableProxy + ", proxyHost=" + proxyHost
                + ", proxyPort=" + proxyPort + ", proxyUsername=" + proxyUsername + ", proxyPassword=" + proxyPassword
                + "]";
    }

}
