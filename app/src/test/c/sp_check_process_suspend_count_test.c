/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

#include "sp_native.h"
#include <windows.h>
#include <stdio.h>
#include <stdlib.h>

#define SUCCESS 0
#define FAILURE 1

int main() {
    int testFailed = 0;
    BOOL isSuspended = FALSE;
    BOOL success = FALSE;

    printf("Running unit tests for CheckProcessSuspendCount...\n\n");

    // ------------------------------------------------------------------
    // Test 1: Check Current Process (Self PID)
    // ------------------------------------------------------------------
    DWORD currentPid = GetCurrentProcessId();
    isSuspended = -1;
    success = CheckProcessSuspendCount(currentPid, &isSuspended);

    printf("Test 1 - Current Process (PID: %lu):\n", currentPid);
    if (!success) {
        printf("  [FAIL] CheckProcessSuspendCount returned FALSE.\n");
        testFailed = 1;
    } else if (isSuspended != 0) {
        printf("  [FAIL] Expected isSuspended = 0 (Running), but got %d.\n", isSuspended);
        testFailed = 1;
    } else {
        printf("  [PASS] Returned success = TRUE, isSuspended = %d (Running).\n", isSuspended);
    }
    printf("\n");

    // ------------------------------------------------------------------
    // Test 2: Check Invalid/Non-existent PID
    // ------------------------------------------------------------------
    ULONG invalidPid = 999999;
    isSuspended = -1;
    success = CheckProcessSuspendCount(invalidPid, &isSuspended);

    printf("Test 2 - Non-existent Process (PID: %lu):\n", invalidPid);
    if (!success) {
        printf("  [FAIL] CheckProcessSuspendCount returned FALSE for invalid PID.\n");
        testFailed = 1;
    } else if (isSuspended != 0) {
        printf("  [FAIL] Expected isSuspended = 0 for invalid PID, but got %d.\n", isSuspended);
        testFailed = 1;
    } else {
        printf("  [PASS] Returned success = TRUE, isSuspended = %d.\n", isSuspended);
    }
    printf("\n");

    // ------------------------------------------------------------------
    // Test 3: Check System Process (PID: 4)
    // ------------------------------------------------------------------
    ULONG systemPid = 4;
    isSuspended = -1;
    success = CheckProcessSuspendCount(systemPid, &isSuspended);

    printf("Test 3 - System Process (PID: 4):\n");
    if (!success) {
        printf("  [FAIL] CheckProcessSuspendCount returned FALSE for System process.\n");
        testFailed = 1;
    } else {
        printf("  [PASS] Returned success = TRUE, isSuspended = %d.\n", isSuspended);
    }
    printf("\n");

    // ------------------------------------------------------------------
    // Test 4: Check Suspended Process (Spawned with CREATE_SUSPENDED)
    // ------------------------------------------------------------------
    PROCESS_INFORMATION pi;
    STARTUPINFOW si;
    ZeroMemory(&si, sizeof(si));
    si.cb = sizeof(si);
    ZeroMemory(&pi, sizeof(pi));

    wchar_t cmdLine[] = L"cmd.exe /c ping -n 20 127.0.0.1 > NUL";

    BOOL childCreated = CreateProcessW(
        NULL,
        cmdLine,
        NULL,
        NULL,
        FALSE,
        CREATE_SUSPENDED,
        NULL,
        NULL,
        &si,
        &pi
    );

    if (!childCreated) {
        printf("Test 4 - Suspended Child Process:\n");
        printf("  [SKIP/FAIL] Failed to create child process (Error: %lu).\n\n", GetLastError());
        testFailed = 1;
    } else {
        ULONG childPid = pi.dwProcessId;
        printf("Test 4 - Suspended Child Process (PID: %lu):\n", childPid);

        // Verify it is reported as suspended (1)
        isSuspended = -1;
        success = CheckProcessSuspendCount(childPid, &isSuspended);
        if (!success) {
            printf("  [FAIL] CheckProcessSuspendCount returned FALSE for suspended child.\n");
            testFailed = 1;
        } else if (isSuspended != 1) {
            printf("  [FAIL] Expected isSuspended = 1 (Suspended), but got %d.\n", isSuspended);
            testFailed = 1;
        } else {
            printf("  [PASS] Correctly detected suspended process (isSuspended = 1).\n");
        }

        // --------------------------------------------------------------
        // Test 5: Resume the Child Process and Verify isSuspended changes to 0
        // --------------------------------------------------------------
        printf("Test 5 - Resuming Child Process (PID: %lu):\n", childPid);
        ResumeThread(pi.hThread);
        Sleep(100); // Allow thread state update

        isSuspended = -1;
        success = CheckProcessSuspendCount(childPid, &isSuspended);
        if (!success) {
            printf("  [FAIL] CheckProcessSuspendCount returned FALSE for resumed child.\n");
            testFailed = 1;
        } else if (isSuspended != 0) {
            printf("  [FAIL] Expected isSuspended = 0 (Running), but got %d after resume.\n", isSuspended);
            testFailed = 1;
        } else {
            printf("  [PASS] Correctly detected resumed process (isSuspended = 0).\n");
        }

        // Cleanup child process
        TerminateProcess(pi.hProcess, 0);
        CloseHandle(pi.hThread);
        CloseHandle(pi.hProcess);
        printf("\n");
    }

    // ------------------------------------------------------------------
    // Summary
    // ------------------------------------------------------------------
    fflush(stdout);
    if (testFailed) {
        printf("Result: SOME TESTS FAILED.\n");
        return FAILURE;
    }

    printf("Result: ALL TESTS PASSED SUCCESSFULLY.\n");
    return SUCCESS;
}
