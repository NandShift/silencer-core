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
public class OSStructSizeDto {
    private String struct_name;
    private int bytes;
    private int min_build;
    private int max_build;

    public String getStruct_name() {
        return struct_name;
    }

    public void setStruct_name(String struct_name) {
        this.struct_name = struct_name;
    }

    public int getBytes() {
        return bytes;
    }

    public void setBytes(int bytes) {
        this.bytes = bytes;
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
        result = prime * result + ((struct_name == null) ? 0 : struct_name.hashCode());
        result = prime * result + bytes;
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
        OSStructSizeDto other = (OSStructSizeDto) obj;
        if (struct_name == null) {
            if (other.struct_name != null)
                return false;
        } else if (!struct_name.equals(other.struct_name))
            return false;
        if (bytes != other.bytes)
            return false;
        if (min_build != other.min_build)
            return false;
        if (max_build != other.max_build)
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "OSStructSizeDto [struct_name=" + struct_name + ", bytes=" + bytes + ", min_build=" + min_build
                + ", max_build=" + max_build + "]";
    }
    
}
