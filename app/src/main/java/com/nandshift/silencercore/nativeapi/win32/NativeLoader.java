/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.StructLayout;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.VarHandle;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <p>
 *  Base Linker Utility Class
 * </p>
 */
public final class NativeLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger(NativeLoader.class);

    private static final Linker LINKER = Linker.nativeLinker();

    public static final StructLayout CAPTURED_STATE_LAYOUT = Linker.Option.captureStateLayout();
    public static final VarHandle VH_GET_LAST_ERROR = CAPTURED_STATE_LAYOUT.varHandle(
            MemoryLayout.PathElement.groupElement("GetLastError"));

    /**
     * Load the specified native library
     * @param libraryName
     * @param arena
     * @return
     */
    public static SymbolLookup load(String libraryName, Arena arena) {
        LOGGER.debug("Loading library: {}", libraryName);
        return SymbolLookup.libraryLookup(libraryName, arena);
    }

    /**
     * Load the specified native library in global arena
     * @param libraryName
     * @return
     */
    public static SymbolLookup loadInGlobalArena(String libraryName) {
        LOGGER.debug("Loading library in global arena: {}", libraryName);
        return SymbolLookup.libraryLookup(libraryName, Arena.global());
    }

    /**
     * Load the specified native library in global arena
     * @param path relative path to the library 
     * @return
     */
    public static SymbolLookup loadInGlobalArenaByPath(String path) {
        Path p = Path.of(path).toAbsolutePath();
        LOGGER.debug("Loading library from path: {} in global arena", p);
        return SymbolLookup.libraryLookup(p, Arena.global());
    }

    /**
     * Invokes a native function
     * 
     * @param lib
     * @param name
     * @param fd
     * @return
     */
    public static MethodHandle downcall(SymbolLookup lib, String name, FunctionDescriptor fd) {
        return LINKER.downcallHandle(lib.find(name).orElseThrow(), fd);
    }

    /**
     * 
     * Invokes a native function with captured state (GetLastError)
     * 
     * <p>
     *  _Post_equals_last_error_ DWORD GetLastError(); 
     * </p>
     * 
     * @see <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/foreign/Linker.Option.html">Linker.Option</a>
     * 
     * @param lib
     * @param name
     * @param fd
     * @return
     */
    public static MethodHandle downcallWithCapture(SymbolLookup lib, String name, FunctionDescriptor fd) {
        return LINKER.downcallHandle(lib.find(name).orElseThrow(), fd, Linker.Option.captureCallState("GetLastError"));
    }

    /**
     * Gets a function pointer
     * 
     * @param handle
     * @param fd
     * @param arena
     * @return
     */
    public static MemorySegment upcallStub(MethodHandle handle, FunctionDescriptor fd, Arena arena) {
        return LINKER.upcallStub(handle, fd, arena);
    }

    /**
     * Gets a function pointer for a virtual method
     * 
     * @param clazz
     * @param methodName
     * @param methodType
     * @param instance
     * @param fd
     * @param arena
     * @return
     * @throws Throwable
     */
    public static MemorySegment upcallVirtualStub(Class<?> clazz, String methodName, MethodType methodType,
            Object instance, FunctionDescriptor fd, Arena arena) throws Throwable {
        MethodHandle methodHandle = MethodHandles.lookup().findVirtual(
                clazz, methodName, methodType).bindTo(instance);
        return LINKER.upcallStub(methodHandle, fd, arena);
    }

    /**
     * Gets a function pointer for a static method
     * 
     * @param clazz
     * @param methodName
     * @param methodType
     * @param fd
     * @param arena
     * @return
     * @throws Throwable
     */
    public static MemorySegment upcallStaticStub(Class<?> clazz, String methodName, MethodType methodType,
            FunctionDescriptor fd, Arena arena) throws Throwable {
        MethodHandle methodHandle = MethodHandles.lookup().findStatic(
                clazz, methodName, methodType);
        return LINKER.upcallStub(methodHandle, fd, arena);
    }
}
