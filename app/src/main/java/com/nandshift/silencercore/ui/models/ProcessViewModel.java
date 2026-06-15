/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui.models;

import com.nandshift.silencercore.models.ProcessAsset;
import com.nandshift.silencercore.models.ProcessCompositeKey;
import com.nandshift.silencercore.models.ProcessInfo;
import com.nandshift.silencercore.models.ProcessRule;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.LongProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.image.Image;

public class ProcessViewModel {
    // UI Properties
    private final ObjectProperty<Image> icon = new SimpleObjectProperty<>();
    private final StringProperty name = new SimpleStringProperty();
    private final ObjectProperty<ProcessRule> rule = new SimpleObjectProperty<>();
    private final IntegerProperty pid = new SimpleIntegerProperty();
    private final DoubleProperty cpuUsage = new SimpleDoubleProperty();
    private final LongProperty ramUsageBytes = new SimpleLongProperty();
    private final ObjectProperty<ProcessStatus> status = new SimpleObjectProperty<>();
    private final ObjectProperty<ProcessFreezeToggle> freezeToggle = new SimpleObjectProperty<>();
    private final StringProperty friendlyName = new SimpleStringProperty();
    private final StringProperty inheritedFromExeName = new SimpleStringProperty();

    // Non-UI Properties
    private final long createTime;
    private boolean isSuspended;
    private boolean isSilencedByUs;

    public ProcessViewModel(int pid, long createTime, String name, ProcessRule rule, double cpuUsage,
            long ramUsageBytes,
            boolean isSuspended, boolean isSilencedByUs) {
        this.pid.set(pid);
        this.createTime = createTime;
        this.name.set(name);
        this.rule.set(rule);
        this.cpuUsage.set(cpuUsage);
        this.ramUsageBytes.set(ramUsageBytes);
        setSuspendedAndSilencedByUs(isSuspended, isSilencedByUs);
    }

    public void setProcessAsset(ProcessAsset asset) {
        if (asset == null)
            return;
        this.icon.set(asset.icon());
        this.friendlyName.set(asset.friendlyName());
    }

    public ObjectProperty<Image> iconProperty() {
        return icon;
    }

    public StringProperty nameProperty() {
        return name;
    }

    public ObjectProperty<ProcessRule> ruleProperty() {
        return rule;
    }

    public IntegerProperty pidProperty() {
        return pid;
    }

    public long getCreateTime() {
        return createTime;
    }

    public DoubleProperty cpuUsageProperty() {
        return cpuUsage;
    }

    public LongProperty ramUsageProperty() {
        return ramUsageBytes;
    }

    public ObjectProperty<ProcessStatus> statusProperty() {
        return status;
    }

    public ObjectProperty<ProcessFreezeToggle> freezeToggleProperty() {
        return freezeToggle;
    }

    public StringProperty friendlyNameProperty() {
        return friendlyName;
    }

    public StringProperty inheritedFromExeNameProperty() {
        return inheritedFromExeName;
    }

    public ProcessCompositeKey getCompositeKey() {
        return new ProcessCompositeKey(pid.get(), createTime);
    }

    public void setSuspendedAndSilencedByUs(boolean isSuspended, boolean isSilencedByUs) {
        this.isSuspended = isSuspended;
        this.isSilencedByUs = isSilencedByUs;
        status.set(determineProcessStatus());
        freezeToggle.set(determineFreezeToggle());
    }

    private ProcessStatus determineProcessStatus() {
        if (isSuspended) {
            if (isSilencedByUs)
                return ProcessStatus.FROZEN;
            else
                return ProcessStatus.SUSPENDED;
        } else {
            return ProcessStatus.RUNNING;
        }
    }

    private ProcessFreezeToggle determineFreezeToggle() {
        if (ProcessInfo.isFreezeLocked(rule.get())) {
            return ProcessFreezeToggle.LOCKED;
        } else if (isSuspended) {
            return ProcessFreezeToggle.ON;
        }
        return ProcessFreezeToggle.OFF;
    }

}
