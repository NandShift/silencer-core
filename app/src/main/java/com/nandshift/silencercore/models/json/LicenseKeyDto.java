/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.models.json;

/**
 * Data Transfer Object (DTO) strictly for Moshi Serialization.
 */
public class LicenseKeyDto {
    private String licenseKey;

    public String getLicenseKey() {
        return licenseKey;
    }

    public void setLicenseKey(String licenseKey) {
        this.licenseKey = licenseKey;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((licenseKey == null) ? 0 : licenseKey.hashCode());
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
        LicenseKeyDto other = (LicenseKeyDto) obj;
        if (licenseKey == null) {
            if (other.licenseKey != null)
                return false;
        } else if (!licenseKey.equals(other.licenseKey))
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "LicenseKeyDto [licenseKey=" + licenseKey + "]";
    }

}
