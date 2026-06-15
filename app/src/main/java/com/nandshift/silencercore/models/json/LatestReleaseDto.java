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
public class LatestReleaseDto {

    private String tag_name;
    private String name;
    private String body;
    private String binary_url;

    public String getTag_name() {
        return tag_name;
    }

    public void setTag_name(String tag_name) {
        this.tag_name = tag_name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getBinary_url() {
        return binary_url;
    }

    public void setBinary_url(String binary_url) {
        this.binary_url = binary_url;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((tag_name == null) ? 0 : tag_name.hashCode());
        result = prime * result + ((name == null) ? 0 : name.hashCode());
        result = prime * result + ((body == null) ? 0 : body.hashCode());
        result = prime * result + ((binary_url == null) ? 0 : binary_url.hashCode());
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
        LatestReleaseDto other = (LatestReleaseDto) obj;
        if (tag_name == null) {
            if (other.tag_name != null)
                return false;
        } else if (!tag_name.equals(other.tag_name))
            return false;
        if (name == null) {
            if (other.name != null)
                return false;
        } else if (!name.equals(other.name))
            return false;
        if (body == null) {
            if (other.body != null)
                return false;
        } else if (!body.equals(other.body))
            return false;
        if (binary_url == null) {
            if (other.binary_url != null)
                return false;
        } else if (!binary_url.equals(other.binary_url))
            return false;
        return true;
    }

    @Override
    public String toString() {
        return "LatestReleaseDto [tag_name=" + tag_name + ", name=" + name + ", body=" + body + ", binary_url="
                + binary_url + "]";
    }

}
