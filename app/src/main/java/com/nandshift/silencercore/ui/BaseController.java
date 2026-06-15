/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui;

import java.text.MessageFormat;
import java.util.ResourceBundle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.core.SystemState;

import javafx.animation.PauseTransition;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Duration;

public class BaseController {

    private static final Logger LOGGER = LoggerFactory.getLogger(BaseController.class);

    // Window Dragging Offsets
    private double xOffset = 0;
    private double yOffset = 0;

    protected SystemState systemState;

    @FXML
    protected ResourceBundle resources;

    @FXML
    protected VBox rootPane;

    @FXML
    protected Label appTitleLabel;

    @FXML
    protected HBox adminWarningBanner;

    protected PauseTransition statusMessageClearDelay = new PauseTransition(Duration.seconds(10));

    protected void initialize() {
        systemState = SystemState.getInstance();
        appTitleLabel.setText(MessageFormat.format(resources.getString("stage.title"), systemState.getFormattedAppVersion()));
        if (systemState.isAdmin()) {
            adminWarningBanner.setVisible(false);
            adminWarningBanner.setManaged(false);
            LOGGER.info("Application is running with Administrator privileges.");
        } else {
            adminWarningBanner.setVisible(true);
            adminWarningBanner.setManaged(true);
            LOGGER.warn("Application is running WITHOUT Administrator privileges. Features will be locked.");
        }
    }

    @FXML
    private void handleMinimizeWindow() {
        LOGGER.debug("minimizing window...");
        ((Stage) rootPane.getScene().getWindow()).setIconified(true);
    }

    @FXML
    protected void handleCloseWindow() {
        rootPane.requestFocus();
        LOGGER.debug("closing window...");
        ((Stage) rootPane.getScene().getWindow()).close();
    }

    @FXML
    private void handleMousePressed(MouseEvent event) {
        // Capture exact click coordinates when the user presses the title bar
        xOffset = event.getSceneX();
        yOffset = event.getSceneY();
    }

    @FXML
    private void handleMouseDragged(MouseEvent event) {
        // Move the window relative to the screen based on the mouse drag
        Stage stage = (Stage) rootPane.getScene().getWindow();
        double newX = event.getScreenX() - xOffset;
        double newY = event.getScreenY() - yOffset;

        // Find the specific monitor the mouse is currently on
        ObservableList<javafx.stage.Screen> screens = Screen.getScreensForRectangle(event.getScreenX(),
                event.getScreenY(), 1, 1);

        if (!screens.isEmpty()) {
            // Get the usable area of that monitor (accounts for the Windows Taskbar)
            // Rectangle2D bd = screens.get(0).getBounds();
            Rectangle2D bounds = screens.get(0).getVisualBounds();
            
            // LOGGER.debug(String.format("Bounds (minX,minY)=(%f,%f),(maxX,maxY)=(%f,%f)", bd.getMinX(), bd.getMinY(), bd.getMaxX(), bd.getMaxY()));
            // LOGGER.trace(String.format("VisualBounds (minX,minY)=(%f,%f),(maxX,maxY)=(%f,%f)", bounds.getMinX(),
            //        bounds.getMinY(), bounds.getMaxX(), bounds.getMaxY()));

            // The amount of pixels that must remain visible on screen
            final double VISIBLE_MARGIN = 40.0;

            // Clamp X: Ensure the left side doesn't go too far right, and right side doesn't go too far left
            double minX = bounds.getMinX() - stage.getWidth() + VISIBLE_MARGIN;
            double maxX = bounds.getMaxX() - VISIBLE_MARGIN;
            newX = Math.max(minX, Math.min(newX, maxX));

            // Clamp Y: Ensure it never goes above the top, and title bar doesn't go below the bottom
            double minY = bounds.getMinY(); // Strict top boundary
            double maxY = bounds.getMaxY() - VISIBLE_MARGIN;
            newY = Math.max(minY, Math.min(newY, maxY));
        }

        stage.setX(newX);
        stage.setY(newY);
    }

    protected void showStatusMessage(Label statusMessageLabel, String message, Boolean isError) {
        statusMessageLabel.setText(message);
        if (isError == null) {
            statusMessageLabel.setStyle("-fx-text-fill: -color-fg-muted;");
        } else if (isError) {
            statusMessageLabel.setStyle("-fx-text-fill: -color-danger-emphasis;");
        } else {
            statusMessageLabel.setStyle("-fx-text-fill: -color-success-emphasis;");
        }

        statusMessageClearDelay.setOnFinished(e -> {
            statusMessageLabel.setText("");
            statusMessageLabel.setStyle("");
        });
        statusMessageClearDelay.playFromStart(); // Resets the timer if another message fires
    }

    protected void clearStatusMessage(Label statusMessageLabel) {
        statusMessageLabel.setText("");
        statusMessageLabel.setStyle("");
    }

    protected void dispose() {
        systemState = null;
        resources = null;
        if (statusMessageClearDelay != null)
            statusMessageClearDelay.stop();
        statusMessageClearDelay = null;
    }
}
