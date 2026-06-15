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
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <p>
 *  Advapi32.dll Wrapper
 * </p>
 */
public final class Advapi32 {
    private static final Logger LOGGER = LoggerFactory.getLogger(Advapi32.class);
    private static final SymbolLookup LIB = NativeLoader.loadInGlobalArena("advapi32");
    private static final ThreadLocal<Integer> LAST_ERROR = ThreadLocal.withInitial(() -> 0);

    /**
     * <p>
     *  LSTATUS RegOpenKeyExW (
     *      [in] HKEY hKey,
     *      [in, optional] LPCWSTR lpSubKey,
     *      [in] DWORD ulOptions,
     *      [in] REGSAM samDesired,
     *      [out] PHKEY phkResult
     *  );
     * </p>
     */
    private static final MethodHandle HL_REG_OPEN_KEY_EX_W = NativeLoader.downcall(LIB, "RegOpenKeyExW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    /**
     * <p>
     *  LSTATUS RegCreateKeyExW(
     *      [in]            HKEY                        hKey,
     *      [in]            LPCWSTR                     lpSubKey,
     *                      DWORD                       Reserved,
     *      [in, optional]  LPWSTR                      lpClass,
     *      [in]            DWORD                       dwOptions,
     *      [in]            REGSAM                      samDesired,
     *      [in, optional]  const LPSECURITY_ATTRIBUTES lpSecurityAttributes,
     *      [out]           PHKEY                       phkResult,
     *      [out, optional] LPDWORD                     lpdwDisposition
     *  );
     * </p> 
     */
    private static final MethodHandle HL_REG_CREATE_KEY_EX_W = NativeLoader.downcall(LIB, "RegCreateKeyExW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS));

    /**
     * <p>
     *  LSTATUS RegCloseKey (
     *      [in] HKEY hKey
     *  );
     * </p>
     */
    private static final MethodHandle HL_REG_CLOSE_KEY = NativeLoader.downcall(LIB, "RegCloseKey",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

    /**
     * <p>
     *  LSTATUS RegGetValueW (
     *      [in] HKEY hkey,
     *      [in, optional] LPCWSTR lpSubKey,
     *      [in, optional] LPCWSTR lpValue,
     *      [in, optional] DWORD dwFlags,
     *      [out, optional] LPDWORD pdwType,
     *      [out, optional] PVOID pvData,
     *      [in, out, optional] LPDWORD pcbData
     *  );
     * </p>
     */
    private static final MethodHandle HL_REG_GET_VALUE_W = NativeLoader.downcall(LIB, "RegGetValueW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS));
    /**
     * <p>
     *  LSTATUS RegSetValueExW (
     *      [in] HKEY hKey,
     *      [in, optional] LPCWSTR lpValueName,
     *      DWORD Reserved,
     *      [in] DWORD dwType,
     *      [in] const BYTE *lpData,
     *      [in] DWORD cbData
     *  );
     * </p>
     */
    private static final MethodHandle HL_REG_SET_VALUE_EX_W = NativeLoader.downcall(LIB, "RegSetValueExW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT));

    /**
     * <p>
     *  LSTATUS RegDeleteKeyW(
     *      [in] HKEY    hKey,
     *      [in] LPCWSTR lpSubKey
     *  );
     * </p>
     */
    private static final MethodHandle HL_REG_DELETE_KEY_W = NativeLoader.downcall(LIB, "RegDeleteKeyW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    /**
     * <p>
     *  BOOL CreateWellKnownSid (
     *      [in] WELL_KNOWN_SID_TYPE WellKnownSidType,
     *      [in, optional] PSID DomainSid,
     *      [out, optional] PSID pSid,
     *      [in, out] DWORD *cbSid
     *  );
     * </p>
     */
    private static final MethodHandle HL_CREATE_WELL_KNOWN_SID = NativeLoader.downcallWithCapture(LIB,
            "CreateWellKnownSid",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS));
    /**
     * <p>
     *  BOOL CheckTokenMembership (
     *      [in, optional] HANDLE TokenHandle,
     *      [in] PSID SIDToCheck,
     *      [out] PBOOL IsMember
     *  );
     * </p>
     */
    private static final MethodHandle HL_CHECK_TOKEN_MEMBERSHIP = NativeLoader.downcallWithCapture(LIB,
            "CheckTokenMembership",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    /**
     * <p>
     *  LSTATUS RegDeleteValueW(
     *      [in]           HKEY    hKey,
     *      [in, optional] LPCWSTR lpValueName
     *  );
     * </p>
     */
    private static final MethodHandle HL_REG_DELETE_VALUE_W = NativeLoader.downcall(LIB,
            "RegDeleteValueW", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    private static final Advapi32 INSTANCE = new Advapi32();

    public static Advapi32 getInstance() {
        return INSTANCE;
    }

    private Advapi32() {
    }

    /**
     * <p>
     *  GetLastError<br>
     *  Returns the last error captured by a native call in this thread.
     * </p>
     *  
     * @return 
     * @throws Throwable
     */
    public int getLastError() {
        return LAST_ERROR.get();
    }

    /**
     * Advapi32 RegOpenKeyExW
     * 
     * @param hKey
     * @param lpSubKey UTF-16LE
     * @param ulOptions
     * @param samDesired
     * @param phkResult
     * @return true if success
     * @throws Throwable
     */
    public boolean regOpenKeyExW(MemorySegment hKey, MemorySegment lpSubKey, int ulOptions,
            Win32Const.RegistryKeyAccess samDesired, MemorySegment phkResult) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "RegOpenKeyExW");
        int result = (int) HL_REG_OPEN_KEY_EX_W.invokeExact(hKey, lpSubKey, ulOptions,
                samDesired.getValue(),
                phkResult);
        if (Win32Const.ERROR_SUCCESS != result) {
            LAST_ERROR.set(result);
        }
        return Win32Const.ERROR_SUCCESS == result;
    }

    /**
     * Advapi32 RegCreateKeyExW
     * 
     * @param hKey
     * @param lpSubKey
     * @param Reserved
     * @param lpClass
     * @param dwOptions
     * @param samDesired
     * @param lpSecurityAttributes
     * @param phkResult
     * @param lpdwDisposition
     * @return true if success
     * @throws Throwable
     */
    public boolean regCreateKeyExW(MemorySegment hKey, MemorySegment lpSubKey, int Reserved,
            MemorySegment lpClass, int dwOptions, Win32Const.RegistryKeyAccess samDesired,
            MemorySegment lpSecurityAttributes, MemorySegment phkResult, MemorySegment lpdwDisposition)
            throws Throwable {
        LOGGER.debug("Invoking the method: {}", "regCreateKeyExW");
        int result = (int) HL_REG_CREATE_KEY_EX_W.invokeExact(hKey, lpSubKey, Reserved, lpClass,
                dwOptions,
                samDesired.getValue(), lpSecurityAttributes, phkResult, lpdwDisposition);
        if (Win32Const.ERROR_SUCCESS != result) {
            LAST_ERROR.set(result);
        }
        return Win32Const.ERROR_SUCCESS == result;
    }

    /**
     * Advapi32 RegCloseKey
     * 
     * @param hKey
     * @return true if success
     * @throws Throwable
     */
    public boolean regCloseKey(MemorySegment hKey) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "RegCloseKey");
        int result = (int) HL_REG_CLOSE_KEY.invokeExact(hKey);
        if (Win32Const.ERROR_SUCCESS != result) {
            LAST_ERROR.set(result);
        }
        return Win32Const.ERROR_SUCCESS == result;
    }

    /**
     * Helper method for Advapi32 RegCloseKey
     * 
     * @param hKey
     */
    public void regCloseKeySilently(MemorySegment hKey) {
        try {
            if (hKey != null && !MemorySegment.NULL.equals(hKey)) {
                regCloseKey(hKey);
            }
        } catch (Throwable e) {
            LOGGER.error("RegCloseKey failed. errorCode: {}", getLastError(), e);
        }
    }

    /**
     * Advapi32 RegGetValueW
     * 
     * If the function does not succeed, you can get a system error code by calling getLastError.
     *
     * @param hKey
     * @param lpSubKey UTF-16LE
     * @param lpValue UTF-16LE
     * @param dwFlags
     * @param pdwType
     * @param pvData
     * @param pcbData
     * @return true if success
     * @throws Throwable
     */
    public boolean regGetValueW(MemorySegment hKey, MemorySegment lpSubKey, MemorySegment lpValue,
            Win32Const.RegGetValueFlags dwFlags, MemorySegment pdwType, MemorySegment pvData, MemorySegment pcbData)
            throws Throwable {
        LOGGER.debug("Invoking the method: {}", "RegGetValueW");
        int result = (int) HL_REG_GET_VALUE_W.invokeExact(hKey, lpSubKey, lpValue, dwFlags.getValue(),
                pdwType, pvData, pcbData);
        if (Win32Const.ERROR_SUCCESS != result) {
            LAST_ERROR.set(result);
        }
        return Win32Const.ERROR_SUCCESS == result;
    }

    /**
     * Advapi32 RegSetValueExW
     * 
     * @param hKey
     * @param lpValueName UTF-16LE
     * @param reserved
     * @param dwType
     * @param lpData
     * @param cbData
     * @return true if success
     * @throws Throwable
     */
    public boolean regSetValueExW(MemorySegment hKey, MemorySegment lpValueName, int reserved,
            Win32Const.RegistryValueType dwType, MemorySegment lpData, int cbData) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "RegSetValueExW");
        int result = (int) HL_REG_SET_VALUE_EX_W.invokeExact(hKey, lpValueName, reserved,
                dwType.getValue(),
                lpData, cbData);
        if (Win32Const.ERROR_SUCCESS != result) {
            LAST_ERROR.set(result);
        }
        return Win32Const.ERROR_SUCCESS == result;
    }

    /**
     * Advapi32 CreateWellKnownSid
     * 
     * @param WellKnownSidType
     * @param DomainSid
     * @param pSid
     * @param cbSid
     * @return
     * @throws Throwable
     */
    public boolean createWellKnownSid(Win32Const.WellKnownSidType WellKnownSidType, MemorySegment DomainSid,
            MemorySegment pSid, MemorySegment cbSid) throws Throwable {
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_CREATE_WELL_KNOWN_SID.invokeExact(capturedState, WellKnownSidType.getValue(), DomainSid,
                pSid, cbSid);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Advapi32 CheckTokenMembership
     * 
     * @param TokenHandle
     * @param SIDToCheck
     * @param IsMember
     * @return
     * @throws Throwable
     */
    public boolean checkTokenMembership(MemorySegment TokenHandle, MemorySegment SIDToCheck, MemorySegment IsMember)
            throws Throwable {
        MemorySegment capturedState = Arena.ofAuto().allocate(NativeLoader.CAPTURED_STATE_LAYOUT);
        int result = (int) HL_CHECK_TOKEN_MEMBERSHIP.invokeExact(capturedState, TokenHandle, SIDToCheck, IsMember);
        LAST_ERROR.set((int) NativeLoader.VH_GET_LAST_ERROR.get(capturedState, 0L));
        return result != Win32Const.C_BOOL_FALSE;
    }

    /**
     * Advapi32 RegDeleteKeyW
     * 
     * @param hKey
     * @param lpSubKey UTF-16LE
     * @return true if success
     * @throws Throwable
     */
    public boolean regDeleteKeyW(MemorySegment hKey, MemorySegment lpSubKey) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "RegDeleteKeyW");
        int result = (int) HL_REG_DELETE_KEY_W.invokeExact(hKey, lpSubKey);
        if (Win32Const.ERROR_SUCCESS != result) {
            LAST_ERROR.set(result);
        }
        return Win32Const.ERROR_SUCCESS == result;
    }

    /**
     * Advapi32 RegDeleteValueW
     *
     * @param hKey
     * @param lpValueName
     * @return
     * @throws Throwable
     */
    public boolean regDeleteValueW(MemorySegment hKey, MemorySegment lpValueName) throws Throwable {
        LOGGER.debug("Invoking the method: {}", "RegDeleteValueW");
        int result = (int) HL_REG_DELETE_VALUE_W.invokeExact(hKey, lpValueName);
         if (Win32Const.ERROR_SUCCESS != result) {
            LAST_ERROR.set(result);
        }
        return Win32Const.ERROR_SUCCESS == result;
    }
}