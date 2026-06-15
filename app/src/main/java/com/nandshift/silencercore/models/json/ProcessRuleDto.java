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
public class ProcessRuleDto {
    private String name;
    private int min_build;
    private int max_build;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getMin_build() {
        return min_build;
    }

    public void setMin_build(int min_build) {
        this.min_build = min_build;
    }

    public int getMax_build() {
        return max_build;
    }

    public void setMax_build(int max_build) {
        this.max_build = max_build;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((name == null) ? 0 : name.hashCode());
        result = prime * result + min_build;
        result = prime * result + max_build;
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
        ProcessRuleDto other = (ProcessRuleDto) obj;
        if (name == null) {
            if (other.name != null)
                return false;
        } else if (!name.equals(other.name))
            return false;
        if (min_build != other.min_build)
            return false;
        if (max_build != other.max_build)
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "ProcessRuleDto [name=" + name + ", min_build=" + min_build + ", max_build=" + max_build + "]";
    }

}