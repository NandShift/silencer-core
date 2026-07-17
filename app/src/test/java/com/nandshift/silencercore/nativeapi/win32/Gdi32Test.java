/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import com.nandshift.silencercore.nativeapi.win32.struct.BitmapInfoHeader;
import com.nandshift.silencercore.nativeapi.win32.struct.IconInfo;
import com.nandshift.silencercore.nativeapi.win32.struct.ShFileInfoW;

@EnabledOnOs(OS.WINDOWS)
public class Gdi32Test {

    @Test
    void testGdi32Functions() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            Shell32 shell32 = Shell32.getInstance();
            User32 user32 = User32.getInstance();
            Gdi32 gdi32 = Gdi32.getInstance();

            // 1. Get an icon to get a bitmap
            String path = "C:\\Windows\\System32\\kernel32.dll";
            MemorySegment pszPath = arena.allocateFrom(path, StandardCharsets.UTF_16LE);
            MemorySegment psfi = arena.allocate(ShFileInfoW.STRUCT);
            Win32Const.SHGetFileInfoFlags uFlags = Win32Const.SHGetFileInfoFlags.SHGFI_ICON; // SHGFI_ICON

            long result = shell32.shGetFileInfoW(pszPath, 0, psfi, (int) ShFileInfoW.STRUCT.byteSize(), uFlags);
            assertNotEquals(0, result);

            MemorySegment hIcon = (MemorySegment) ShFileInfoW.VH_H_ICON.get(psfi, 0L);
            assertNotNull(hIcon);

            MemorySegment pIconInfo = arena.allocate(IconInfo.STRUCT);
            user32.getIconInfo(hIcon, pIconInfo);

            MemorySegment hbmColor = (MemorySegment) IconInfo.VH_HBM_COLOR.get(pIconInfo, 0L);
            MemorySegment hbmMask = (MemorySegment) IconInfo.VH_HBM_MASK.get(pIconInfo, 0L);

            // 2. Test CreateCompatibleDC
            MemorySegment hdc = gdi32.createCompatibleDC(MemorySegment.NULL);
            assertNotNull(hdc);
            assertNotEquals(0L, hdc.address(), "HDC should be valid");

            // 3. Test GetDIBits (Just getting info first)
            if (hbmColor != null && hbmColor.address() != 0) {
                MemorySegment bmi = arena.allocate(BitmapInfoHeader.STRUCT);
                BitmapInfoHeader.VH_BI_SIZE.set(bmi, 0L, (int) BitmapInfoHeader.STRUCT.byteSize());

                // usage = 0 (DIB_RGB_COLORS)
                int lines = gdi32.getDIBits(hdc, hbmColor, 0, 0, MemorySegment.NULL, bmi,
                        Win32Const.GetDIBitsColorType.DIB_RGB_COLORS);
                assertNotEquals(0, lines, "GetDIBits should succeed in getting info");

                int biWidth = (int) BitmapInfoHeader.VH_BI_WIDTH.get(bmi, 0L);
                int biHeight = (int) BitmapInfoHeader.VH_BI_HEIGHT.get(bmi, 0L);
                assertTrue(biWidth > 0);
                assertTrue(biHeight != 0);
            }

            // 4. Test DeleteDC
            assertTrue(gdi32.deleteDC(hdc), "DeleteDC should succeed");

            // 5. Test DeleteObject
            if (hbmColor != null && hbmColor.address() != 0) {
                assertTrue(gdi32.deleteObject(hbmColor), "DeleteObject hbmColor should succeed");
            }
            if (hbmMask != null && hbmMask.address() != 0) {
                assertTrue(gdi32.deleteObject(hbmMask), "DeleteObject hbmMask should succeed");
            }

            user32.destroyIcon(hIcon);
        }
    }
}
