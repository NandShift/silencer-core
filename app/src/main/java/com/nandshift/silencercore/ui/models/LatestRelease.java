/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui.models;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class LatestRelease {
    private final StringProperty tagName = new SimpleStringProperty();
    private final StringProperty name = new SimpleStringProperty();
    private final StringProperty body = new SimpleStringProperty();
    private final StringProperty binaryUrl = new SimpleStringProperty();

    public LatestRelease(String tagName, String name, String body, String binaryUrl) {
        this.tagName.set(tagName);
        this.name.set(name);
        this.body.set(body);
        this.binaryUrl.set(binaryUrl);
    }

    public StringProperty tagNameProperty() {
        return tagName;
    }

    public StringProperty nameProperty() {
        return name;
    }

    public StringProperty bodyProperty() {
        return body;
    }

    public StringProperty binaryUrlProperty() {
        return binaryUrl;
    }
}
