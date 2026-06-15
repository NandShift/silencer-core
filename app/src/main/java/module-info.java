/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

module com.nandshift.silencercore {
    exports com.nandshift.silencercore;

    // Allowing reflection
    opens com.nandshift.silencercore.ui to javafx.fxml;
    opens com.nandshift.silencercore.models.json to com.squareup.moshi;

    // JavaFX core modules
    requires javafx.base;
    requires javafx.controls;
    requires javafx.fxml;
    requires transitive javafx.graphics; // SilencerCore.java has the reference of javafx.stage.Stage
    requires javafx.swing;
    requires java.desktop;

    // UI Libraries
    requires atlantafx.base;
    requires org.kordamp.ikonli.core;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.fluentui;

    // Logging, Serialization
    requires org.slf4j;
    requires com.squareup.moshi;
    requires ch.qos.logback.classic;

    // moshi needs below to work
    requires okio;
    requires kotlin.stdlib;

    // HTTP Client
    requires java.net.http;

    requires java.management;
    requires org.jspecify;
}
