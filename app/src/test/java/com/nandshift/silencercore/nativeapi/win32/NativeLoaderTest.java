/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

@EnabledOnOs(OS.WINDOWS)
public class NativeLoaderTest {

    @Test
    void testLoadLibrary() {
        try (Arena arena = Arena.ofConfined()) {
            // kernel32 should always be present on Windows
            SymbolLookup lib = NativeLoader.load("kernel32", arena);
            assertNotNull(lib, "Library lookup should not be null");

            // Verify we can find a known symbol
            assertTrue(lib.find("GetCurrentProcessId").isPresent(), "Should find GetCurrentProcessId symbol");
        }
    }

    @Test
    void testLoadInGlobalArena() {
        SymbolLookup lib = NativeLoader.loadInGlobalArena("kernel32");
        assertNotNull(lib);
        assertTrue(lib.find("GetCurrentProcessId").isPresent());
    }

    @Test
    void testDowncall() throws Throwable {
        SymbolLookup lib = NativeLoader.loadInGlobalArena("kernel32");
        MethodHandle getCurrentProcessId = NativeLoader.downcall(lib, "GetCurrentProcessId",
                FunctionDescriptor.of(ValueLayout.JAVA_INT));
        int pid = (int) getCurrentProcessId.invokeExact();
        assertTrue(pid > 0);
    }

    @Test
    void testDowncallWithCapture() throws Throwable {
        SymbolLookup lib = NativeLoader.loadInGlobalArena("kernel32");
        MethodHandle getCurrentProcessId = NativeLoader.downcallWithCapture(lib, "GetCurrentProcessId",
                FunctionDescriptor.of(ValueLayout.JAVA_INT));

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment capturedState = arena.allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
            int pid = (int) getCurrentProcessId.invokeExact(capturedState);
            assertTrue(pid > 0);
            int lastError = (int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L);
            // GetCurrentProcessId doesn't usually set an error on success
            assertEquals(0, lastError);
        }
    }

    /**
     * Test upcall using a dummy function pointer logic.
     * We'll use MethodHandle to simulate an upcall stub.
     */
    @Test
    void testUpcallStub() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            MethodHandle handle = java.lang.invoke.MethodHandles.lookup().findStatic(
                    NativeLoaderTest.class, "dummyUpcall",
                    MethodType.methodType(int.class, int.class));

            FunctionDescriptor fd = FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT);
            MemorySegment stub = NativeLoader.upcallStub(handle, fd, arena);
            assertNotNull(stub);
            assertNotEquals(0L, stub.address());
        }
    }

    @Test
    void testUpcallStaticStub() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            FunctionDescriptor fd = FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT);
            MemorySegment stub = NativeLoader.upcallStaticStub(
                    NativeLoaderTest.class, "dummyUpcall",
                    MethodType.methodType(int.class, int.class),
                    fd, arena);
            assertNotNull(stub);
        }
    }

    @Test
    void testUpcallVirtualStub() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            FunctionDescriptor fd = FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT);
            MemorySegment stub = NativeLoader.upcallVirtualStub(
                    NativeLoaderTest.class, "dummyVirtualUpcall",
                    MethodType.methodType(int.class, int.class),
                    this,
                    fd, arena);
            assertNotNull(stub);
        }
    }

    public static int dummyUpcall(int value) {
        return value * 2;
    }

    public int dummyVirtualUpcall(int value) {
        return value + 1;
    }

    private static void assertNotEquals(long illegal, long actual) {
        if (illegal == actual) {
            throw new AssertionError("Values are equal: " + illegal);
        }
    }
}
