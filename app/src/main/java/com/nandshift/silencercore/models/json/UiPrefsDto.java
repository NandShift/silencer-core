/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models.json;

public class UiPrefsDto {

    private Double dashboardX;
    private Double dashboardY;
    private Double dashboardWidth;
    private Double dashboardHeight;
    private Double settingsX;
    private Double settingsY;
    private Double settingsWidth;
    private Double settingsHeight;

    public Double getDashboardX() {
        return dashboardX;
    }

    public void setDashboardX(Double dashboardX) {
        this.dashboardX = dashboardX;
    }

    public Double getDashboardY() {
        return dashboardY;
    }

    public void setDashboardY(Double dashboardY) {
        this.dashboardY = dashboardY;
    }

    public Double getDashboardWidth() {
        return dashboardWidth;
    }

    public void setDashboardWidth(Double dashboardWidth) {
        this.dashboardWidth = dashboardWidth;
    }

    public Double getDashboardHeight() {
        return dashboardHeight;
    }

    public void setDashboardHeight(Double dashboardHeight) {
        this.dashboardHeight = dashboardHeight;
    }

    public Double getSettingsX() {
        return settingsX;
    }

    public void setSettingsX(Double settingsX) {
        this.settingsX = settingsX;
    }

    public Double getSettingsY() {
        return settingsY;
    }

    public void setSettingsY(Double settingsY) {
        this.settingsY = settingsY;
    }

    public Double getSettingsWidth() {
        return settingsWidth;
    }

    public void setSettingsWidth(Double settingsWidth) {
        this.settingsWidth = settingsWidth;
    }

    public Double getSettingsHeight() {
        return settingsHeight;
    }

    public void setSettingsHeight(Double settingsHeight) {
        this.settingsHeight = settingsHeight;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((dashboardX == null) ? 0 : dashboardX.hashCode());
        result = prime * result + ((dashboardY == null) ? 0 : dashboardY.hashCode());
        result = prime * result + ((dashboardWidth == null) ? 0 : dashboardWidth.hashCode());
        result = prime * result + ((dashboardHeight == null) ? 0 : dashboardHeight.hashCode());
        result = prime * result + ((settingsX == null) ? 0 : settingsX.hashCode());
        result = prime * result + ((settingsY == null) ? 0 : settingsY.hashCode());
        result = prime * result + ((settingsWidth == null) ? 0 : settingsWidth.hashCode());
        result = prime * result + ((settingsHeight == null) ? 0 : settingsHeight.hashCode());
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
        UiPrefsDto other = (UiPrefsDto) obj;
        if (dashboardX == null) {
            if (other.dashboardX != null)
                return false;
        } else if (!dashboardX.equals(other.dashboardX))
            return false;
        if (dashboardY == null) {
            if (other.dashboardY != null)
                return false;
        } else if (!dashboardY.equals(other.dashboardY))
            return false;
        if (dashboardWidth == null) {
            if (other.dashboardWidth != null)
                return false;
        } else if (!dashboardWidth.equals(other.dashboardWidth))
            return false;
        if (dashboardHeight == null) {
            if (other.dashboardHeight != null)
                return false;
        } else if (!dashboardHeight.equals(other.dashboardHeight))
            return false;
        if (settingsX == null) {
            if (other.settingsX != null)
                return false;
        } else if (!settingsX.equals(other.settingsX))
            return false;
        if (settingsY == null) {
            if (other.settingsY != null)
                return false;
        } else if (!settingsY.equals(other.settingsY))
            return false;
        if (settingsWidth == null) {
            if (other.settingsWidth != null)
                return false;
        } else if (!settingsWidth.equals(other.settingsWidth))
            return false;
        if (settingsHeight == null) {
            if (other.settingsHeight != null)
                return false;
        } else if (!settingsHeight.equals(other.settingsHeight))
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "UiPrefsDto [dashboardX=" + dashboardX + ", dashboardY=" + dashboardY + ", dashboardWidth="
                + dashboardWidth + ", dashboardHeight=" + dashboardHeight + ", settingsX=" + settingsX + ", settingsY="
                + settingsY + ", settingsWidth=" + settingsWidth + ", settingsHeight=" + settingsHeight + "]";
    }

}
