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
public class RegistryRuleDto {
    private String path;
    private String key;
    private int block_value;
    private Integer restore_value;
    private int min_build;
    private int max_build;

    // Getters and Setters...
    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public int getBlock_value() {
        return block_value;
    }

    public void setBlock_value(int block_value) {
        this.block_value = block_value;
    }

    public Integer getRestore_value() {
        return restore_value;
    }

    public void setRestore_value(Integer restore_value) {
        this.restore_value = restore_value;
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
        result = prime * result + ((path == null) ? 0 : path.hashCode());
        result = prime * result + ((key == null) ? 0 : key.hashCode());
        result = prime * result + block_value;
        result = prime * result + ((restore_value == null) ? 0 : restore_value.hashCode());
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
        RegistryRuleDto other = (RegistryRuleDto) obj;
        if (path == null) {
            if (other.path != null)
                return false;
        } else if (!path.equals(other.path))
            return false;
        if (key == null) {
            if (other.key != null)
                return false;
        } else if (!key.equals(other.key))
            return false;
        if (block_value != other.block_value)
            return false;
        if (restore_value == null) {
            if (other.restore_value != null)
                return false;
        } else if (!restore_value.equals(other.restore_value))
            return false;
        if (min_build != other.min_build)
            return false;
        if (max_build != other.max_build)
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "RegistryRuleDto [path=" + path + ", key=" + key + ", block_value=" + block_value + ", restore_value="
                + restore_value + ", min_build=" + min_build + ", max_build=" + max_build + "]";
    }

}