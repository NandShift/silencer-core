/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.ui;

import javafx.scene.Cursor;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

public class WindowResizeHelper {
   private static final int RESIZE_MARGIN = 6; // Pixels from the edge to trigger resize cursor
    
    private boolean isResizing = false;
    private Cursor currentCursor = Cursor.DEFAULT;
    private double startX, startY;
    private double startScreenX, startScreenY;
    private double startWidth, startHeight;

    public static void attach(Stage stage, Region root) {
        WindowResizeHelper helper = new WindowResizeHelper();
        double minWidth = root.getMinWidth();
        double minHeight = root.getMinHeight();
        
        // Use EventFilters to intercept events BEFORE the title bar consumes them
        root.addEventFilter(MouseEvent.MOUSE_MOVED, event -> helper.handleMouseMoved(event, root));
        root.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> helper.handleMousePressed(event, stage));
        root.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> helper.handleMouseDragged(event, stage, minWidth, minHeight));
        root.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> helper.isResizing = false);
    }

    private void handleMouseMoved(MouseEvent event, Region root) {
        double x = event.getX();
        double y = event.getY();
        double width = root.getWidth();
        double height = root.getHeight();

        boolean top = y < RESIZE_MARGIN;
        boolean bottom = y > height - RESIZE_MARGIN;
        boolean left = x < RESIZE_MARGIN;
        boolean right = x > width - RESIZE_MARGIN;

        if (top && left) currentCursor = Cursor.NW_RESIZE;
        else if (top && right) currentCursor = Cursor.NE_RESIZE;
        else if (bottom && left) currentCursor = Cursor.SW_RESIZE;
        else if (bottom && right) currentCursor = Cursor.SE_RESIZE;
        else if (top) currentCursor = Cursor.N_RESIZE;
        else if (bottom) currentCursor = Cursor.S_RESIZE;
        else if (left) currentCursor = Cursor.W_RESIZE;
        else if (right) currentCursor = Cursor.E_RESIZE;
        else currentCursor = Cursor.DEFAULT;

        root.setCursor(currentCursor);
    }

    private void handleMousePressed(MouseEvent event, Stage stage) {
        if (currentCursor != Cursor.DEFAULT) {
            isResizing = true;
            startWidth = stage.getWidth();
            startHeight = stage.getHeight();
            startX = stage.getX();
            startY = stage.getY();
            startScreenX = event.getScreenX();
            startScreenY = event.getScreenY();
            event.consume(); // Prevent title bar drag from firing
        }
    }

    private void handleMouseDragged(MouseEvent event, Stage stage, double minWidth, double minHeight) {
        if (!isResizing) return;

        double dx = event.getScreenX() - startScreenX;
        double dy = event.getScreenY() - startScreenY;

        // East / Right
        if (currentCursor == Cursor.E_RESIZE || currentCursor == Cursor.SE_RESIZE || currentCursor == Cursor.NE_RESIZE) {
            stage.setWidth(Math.max(minWidth, startWidth + dx));
        }
        // South / Bottom
        if (currentCursor == Cursor.S_RESIZE || currentCursor == Cursor.SE_RESIZE || currentCursor == Cursor.SW_RESIZE) {
            stage.setHeight(Math.max(minHeight, startHeight + dy));
        }
        // West / Left (Requires adjusting X coordinate)
        if (currentCursor == Cursor.W_RESIZE || currentCursor == Cursor.SW_RESIZE || currentCursor == Cursor.NW_RESIZE) {
            double newW = startWidth - dx;
            if (newW >= minWidth) {
                stage.setX(startX + dx);
                stage.setWidth(newW);
            } else {
                stage.setX(startX + (startWidth - minWidth));
                stage.setWidth(minWidth);
            }
        }
        // North / Top (Requires adjusting Y coordinate)
        if (currentCursor == Cursor.N_RESIZE || currentCursor == Cursor.NW_RESIZE || currentCursor == Cursor.NE_RESIZE) {
            double newH = startHeight - dy;
            if (newH >= minHeight) {
                stage.setY(startY + dy);
                stage.setHeight(newH);
            } else {
                stage.setY(startY + (startHeight - minHeight));
                stage.setHeight(minHeight);
            }
        }
        event.consume(); // Prevent title bar drag from fighting the resize
    } 
}
