/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.core;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nandshift.silencercore.exceptions.InitializeException;
import com.nandshift.silencercore.helper.MiscHelper;
import com.nandshift.silencercore.helper.ProcessHelper;
import com.nandshift.silencercore.models.ProcessAsset;
import com.nandshift.silencercore.models.ProcessCompositeKey;
import com.nandshift.silencercore.nativeapi.win32.Gdi32;
import com.nandshift.silencercore.nativeapi.win32.Kernel32;
import com.nandshift.silencercore.nativeapi.win32.Shell32;
import com.nandshift.silencercore.nativeapi.win32.User32;
import com.nandshift.silencercore.nativeapi.win32.Version;
import com.nandshift.silencercore.nativeapi.win32.Win32Const;
import com.nandshift.silencercore.nativeapi.win32.struct.BitmapInfoHeader;
import com.nandshift.silencercore.nativeapi.win32.struct.IconInfo;
import com.nandshift.silencercore.nativeapi.win32.struct.ShFileInfoW;

import javafx.scene.image.Image;
import javafx.scene.image.PixelBuffer;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

public class ProcessAssetFetcher {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessAssetFetcher.class);

    private Kernel32 kernel32;
    private Shell32 shell32;
    private User32 user32;
    private Gdi32 gdi32;
    private Version version;

    private final Map<ProcessCompositeKey, ProcessAsset> cache = Collections.synchronizedMap(
            new LinkedHashMap<ProcessCompositeKey, ProcessAsset>(1000, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<ProcessCompositeKey, ProcessAsset> eldest) {
                    // Drop the oldest accessed icons once we track more than 2000 unique processes
                    return size() > 2000;
                }
            });

    private static final ProcessAssetFetcher INSTANCE = new ProcessAssetFetcher();

    private ProcessAssetFetcher() {
    }

    public static ProcessAssetFetcher getInstance() {
        if (INSTANCE.kernel32 == null) {
            throw new IllegalStateException("ProcessAssetFetcher is not initialized yet.");
        }
        return INSTANCE;
    }

    public static void initialize(Kernel32 kernel32, Shell32 shell32, User32 user32, Gdi32 gdi32, Version version)
            throws InitializeException {
        try {
            LOGGER.info("Initializing ProcessAssetFetcher...");
            INSTANCE.kernel32 = kernel32;
            INSTANCE.shell32 = shell32;
            INSTANCE.user32 = user32;
            INSTANCE.gdi32 = gdi32;
            INSTANCE.version = version;
            LOGGER.info("ProcessAssetFetcher initialized.");
        } catch (Throwable e) {
            throw new InitializeException(ProcessAssetFetcher.class.getName(), e);
        }
    }

    public synchronized ProcessAsset fetchAssets(ProcessCompositeKey compositeKey, String fallbackExeName) {
        if (cache.containsKey(compositeKey)) {
            return cache.get(compositeKey);
        }
        ProcessAsset asset = doFetchAsset(compositeKey, fallbackExeName);
        cache.put(compositeKey, asset);
        return asset;
    }

    private ProcessAsset doFetchAsset(ProcessCompositeKey compositeKey, String fallbackExeName) {

        String fullPath = ProcessHelper.getFullPathFromPid(compositeKey.pid(), kernel32);

        if (fullPath == null) {
            LOGGER.warn("Could not get full path for PID: {}. Thus uses fallback name - {}.", compositeKey.pid(),
                    fallbackExeName);
            return new ProcessAsset(fallbackExeName, null);
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment utf16Path = arena.allocateFrom(fullPath, StandardCharsets.UTF_16LE);

            // 1. Get the Immutable Friendly Name via Version.dll
            String friendlyName = getFriendlyName(arena, utf16Path, fallbackExeName, compositeKey.pid());

            // 2. Get the Native Icon via Shell32.dll
            MemorySegment shfi = arena.allocate(ShFileInfoW.STRUCT);
            long result = shell32.shGetFileInfo(
                    utf16Path,
                    0,
                    shfi,
                    (int) ShFileInfoW.STRUCT.byteSize(),
                    Win32Const.SHGetFileInfoFlags.SHGFI_ICON, Win32Const.SHGetFileInfoFlags.SHGFI_SMALLICON);

            Image icon = null;
            if (result != Win32Const.C_BOOL_FALSE) {
                MemorySegment hIcon = (MemorySegment) ShFileInfoW.VH_H_ICON.get(shfi, 0L);
                if (hIcon != null && !MemorySegment.NULL.equals(hIcon)) {
                    icon = createJavaFXImageFromHICON(arena, hIcon, fallbackExeName, compositeKey.pid());
                } else {
                    LOGGER.warn("ShGetFileInfo succeeded but HICON is null. PID: {}, Process: {}", compositeKey.pid(),
                            fallbackExeName);
                }
            } else {
                int lastError = shell32.getLastError();
                LOGGER.warn("ShGetFileInfo failed for PID: {}, Process: {} with error code: {} - {}",
                        compositeKey.pid(), fallbackExeName, lastError,
                        MiscHelper.getErrorMessage(lastError, kernel32));
            }

            return new ProcessAsset(friendlyName, icon);
        } catch (Throwable e) {
            LOGGER.error("Failed to fetch assets for PID: {}. Thus uses fallback name - {}.", compositeKey.pid(),
                    fallbackExeName, e);
            return new ProcessAsset(fallbackExeName, null);
        }
    }

    private String getFriendlyName(Arena arena, MemorySegment utf16Path, String fallbackName, int pid) throws Throwable {
        MemorySegment dwHandle = arena.allocate(ValueLayout.JAVA_INT);
        int size = version.getFileVersionInfoSizeW(utf16Path, dwHandle);

        if (size == 0) {
            int errorCode = version.getLastError();
            LOGGER.warn("GetFileVersionInfoSizeW failed for PID: {} with error code: {} - {}, thus uses fallback name - {}.",
                    pid, errorCode, MiscHelper.getErrorMessage(errorCode, kernel32), fallbackName);
            return fallbackName;
        }
        MemorySegment versionData = arena.allocate(size);
        if (!version.getFileVersionInfoW(utf16Path, 0, size, versionData)) {
            int errorCode = version.getLastError();
            LOGGER.warn("GetFileVersionInfo failed for PID: {} with error code: {} - {}, thus uses fallback name - {}.",
                    pid, errorCode, MiscHelper.getErrorMessage(errorCode, kernel32), fallbackName);
            return fallbackName;
        }

        // 1. Query the Translation block to get Language ID and Code Page
        MemorySegment translationSubBlock = arena.allocateFrom("\\VarFileInfo\\Translation", StandardCharsets.UTF_16LE);
        MemorySegment lplpBuffer = arena.allocate(ValueLayout.ADDRESS);
        MemorySegment puLen = arena.allocate(ValueLayout.JAVA_INT);

        if (!version.verQueryValueW(versionData, translationSubBlock, lplpBuffer, puLen)) {
            LOGGER.warn("VerQueryValueW (\\VarFileInfo\\Translation) failed for PID: {}. Thus uses fallback name - {}.", pid, fallbackName);
            return fallbackName;
        }

        MemorySegment translationPtr = lplpBuffer.get(ValueLayout.ADDRESS, 0);
        int transLen = puLen.get(ValueLayout.JAVA_INT, 0);

        if (translationPtr.address() == 0 || transLen < 4) {
            LOGGER.warn("VerQueryValueW (\\VarFileInfo\\Translation) returned invalid lplpBuffer for PID: {}. Thus uses fallback name - {}.", pid, fallbackName);
            return fallbackName;
        }

        translationPtr = translationPtr.reinterpret(transLen);

        // Extract Language ID and Code Page
        short langId = translationPtr.get(ValueLayout.JAVA_SHORT, 0);
        short codePage = translationPtr.get(ValueLayout.JAVA_SHORT, 2);

        // 2. Construct the dynamic StringFileInfo query
        String dynamicLangCode = String.format("%04x%04x", langId & 0xFFFF, codePage & 0xFFFF);
        String[] langCodesToTry = {
                dynamicLangCode,
                "000004b0", // Language Neutral
                "040904b0", // US English
                "040904e4" // US English (Multilingual) - Another common compiler default
        };

        // 3. Extract the actual FileDescription string
        for (String langCode : langCodesToTry) {
            String subBlockStr = "\\StringFileInfo\\" + langCode + "\\FileDescription";
            MemorySegment fileDescSubBlock = arena.allocateFrom(subBlockStr, StandardCharsets.UTF_16LE);
            if (version.verQueryValueW(versionData, fileDescSubBlock, lplpBuffer, puLen)) {
                MemorySegment fileDescPtr = lplpBuffer.get(ValueLayout.ADDRESS, 0);
                int descLenChars = puLen.get(ValueLayout.JAVA_INT, 0);

                if (!MemorySegment.NULL.equals(fileDescPtr) && descLenChars > 0) {
                    // Read the UTF-16LE string (descLenChars includes the null terminator ?)
                    MemorySegment fileDesc = fileDescPtr.reinterpret(descLenChars * 2L);
                    String description = MiscHelper.getStringSafely(fileDesc, StandardCharsets.UTF_16LE);
                    if (description != null && !description.trim().isEmpty()) {
                        return description.trim();
                    } else {
                        LOGGER.debug("file description string of VerQueryValue is empty. PID: {}, Process: {}", pid, fallbackName);
                    }
                } else {
                    LOGGER.debug("file description string of VerQueryValue is empty. PID: {}, Process: {}", pid, fallbackName);
                }
            } else {
                LOGGER.warn("VerQueryValueW (\\StringFileInfo\\\\{}\\FileDescription) failed. PID: {}, Process: {}", langCode, pid, fallbackName);
            }
        }
        LOGGER.warn("File description string of VerQueryValue is empty for all language codes. PID: {}, Process: {}", pid, fallbackName);
        return fallbackName;
    }

    private Image createJavaFXImageFromHICON(Arena localArena, MemorySegment hIcon, String fallbackName, int pid)
            throws Throwable {
        Image fxImage = null;
        MemorySegment hbmColor = null;
        MemorySegment hbmMask = null;
        MemorySegment hdc = null;
        try {
            MemorySegment iconInfo = localArena.allocate(IconInfo.STRUCT);
            if (!user32.getIconInfo(hIcon, iconInfo)) {
                int errorCode = user32.getLastError();
                LOGGER.warn("GetIconInfo failed with error code: {} - {}. PID: {}, Process: {}", errorCode,
                        MiscHelper.getErrorMessage(errorCode, kernel32), pid, fallbackName);
                return fxImage;
            }

            hbmColor = (MemorySegment) IconInfo.VH_HBM_COLOR.get(iconInfo, 0L);
            hbmMask = (MemorySegment) IconInfo.VH_HBM_MASK.get(iconInfo, 0L);

            hdc = gdi32.createCompatibleDC(MemorySegment.NULL);
            if (hdc == null || MemorySegment.NULL.equals(hdc)) {
                int errorCode = gdi32.getLastError();
                LOGGER.warn("CreateCompatibleDC failed with error code: {} - {}. PID: {}, Process: {}", errorCode,
                        MiscHelper.getErrorMessage(errorCode, kernel32), pid, fallbackName);
                return fxImage;
            }

            MemorySegment bmi = localArena.allocate(BitmapInfoHeader.STRUCT);
            bmi.fill((byte) 0);

            // GetDIBits requires the biSize to be initialized before calling
            BitmapInfoHeader.VH_BI_SIZE.set(bmi, 0L, (int) BitmapInfoHeader.STRUCT.byteSize());

            int gdibResult = gdi32.getDIBits(hdc, hbmColor, 0, 0, MemorySegment.NULL, bmi,
                    Win32Const.GetDIBitsColorType.DIB_RGB_COLORS);
            if (gdibResult == Win32Const.C_BOOL_FALSE) {
                int errorCode = gdi32.getLastError();
                LOGGER.warn("GetDIBits failed with error code: {} - {}. PID: {}, Process: {}", errorCode,
                        MiscHelper.getErrorMessage(errorCode, kernel32), pid, fallbackName);
                return fxImage;
            }

            int width = (int) BitmapInfoHeader.VH_BI_WIDTH.get(bmi, 0L);
            int height = Math.abs((int) BitmapInfoHeader.VH_BI_HEIGHT.get(bmi, 0L));

            // Safeguard against invalid dimensions returned by the OS
            if (width <= 0 || height <= 0) {
                LOGGER.warn("GetDIBits returned invalid dimensions. width: {}, height: {}. PID: {}, Process: {}", width, height,
                        pid, fallbackName);
                return fxImage;
            }

            BitmapInfoHeader.VH_BI_HEIGHT.set(bmi, 0L, -height);
            BitmapInfoHeader.VH_BI_BIT_COUNT.set(bmi, 0L, (short) 32);
            BitmapInfoHeader.VH_BI_COMPRESSION.set(bmi, 0L, 0);

            // Allocate Auto-Managed Memory for JavaFX to prevent GC crashes
            Arena imageArena = Arena.ofAuto();
            MemorySegment pixels = imageArena.allocate(width * height * 4L);

            gdibResult = gdi32.getDIBits(hdc, hbmColor, 0, height, pixels, bmi,
                    Win32Const.GetDIBitsColorType.DIB_RGB_COLORS);
            if (gdibResult == Win32Const.C_BOOL_FALSE) {
                int errorCode = gdi32.getLastError();
                LOGGER.warn("GetDIBits failed with error code: {} - {}. PID: {}, Process: {}", errorCode,
                        MiscHelper.getErrorMessage(errorCode, kernel32), pid, fallbackName);
                return fxImage;
            }

            ByteBuffer byteBuffer = pixels.asByteBuffer();
            PixelFormat<ByteBuffer> pixelFormat = PixelFormat.getByteBgraPreInstance();
            PixelBuffer<ByteBuffer> pixelBuffer = new PixelBuffer<>(width, height, byteBuffer, pixelFormat);
            fxImage = new WritableImage(pixelBuffer);

        } finally {
            gdi32.deleteDCSilently(hdc);
            gdi32.deleteObjectSilently(hbmColor);
            gdi32.deleteObjectSilently(hbmMask);
            user32.destroyIconSilently(hIcon);
        }
        return fxImage;
    }
}
