/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

#include "sp_native.h"
#include "sp_common.h"
#include <windows.h>
#include <winternl.h>
#include <tlhelp32.h>
#include <stdio.h>
#include <string.h>

// Linking libraries
#pragma comment(lib, "ntdll.lib")

// Define the Thread Information struct to check suspension status
typedef struct _SYSTEM_THREAD_INFORMATION_FULL
{
    LARGE_INTEGER KernelTime;
    LARGE_INTEGER UserTime;
    LARGE_INTEGER CreateTime;
    ULONG WaitTime;
    PVOID StartAddress;
    CLIENT_ID ClientId;
    KPRIORITY Priority;
    LONG BasePriority;
    ULONG ContextSwitches;
    ULONG ThreadState;
    ULONG WaitReason;
} SYSTEM_THREAD_INFO_FULL;

// Define the full Process Information struct exposing WorkingSetPrivateSize
typedef struct _SYSTEM_PROCESS_INFO_FULL
{
    ULONG NextEntryOffset;
    ULONG NumberOfThreads;
    LARGE_INTEGER WorkingSetPrivateSize;
    ULONG HardFaultCount;
    ULONG NumberOfThreadsHighWatermark;
    ULONGLONG CycleTime;
    LARGE_INTEGER CreateTime;
    LARGE_INTEGER UserTime;
    LARGE_INTEGER KernelTime;
    UNICODE_STRING ImageName;
    KPRIORITY BasePriority;
    HANDLE UniqueProcessId;
    HANDLE InheritedFromUniqueProcessId;
    ULONG HandleCount;
    ULONG SessionId;
    ULONG_PTR UniqueProcessKey;
    SIZE_T PeakVirtualSize;
    SIZE_T VirtualSize;
    ULONG PageFaultCount;
    SIZE_T PeakWorkingSetSize;
    SIZE_T WorkingSetSize;
    SIZE_T QuotaPeakPagedPoolUsage;
    SIZE_T QuotaPagedPoolUsage;
    SIZE_T QuotaPeakNonPagedPoolUsage;
    SIZE_T QuotaNonPagedPoolUsage;
    SIZE_T PagefileUsage;
    SIZE_T PeakPagefileUsage;
    SIZE_T PrivatePageCount;
    LARGE_INTEGER ReadOperationCount;
    LARGE_INTEGER WriteOperationCount;
    LARGE_INTEGER OtherOperationCount;
    LARGE_INTEGER ReadTransferCount;
    LARGE_INTEGER WriteTransferCount;
    LARGE_INTEGER OtherTransferCount;
} SYSTEM_PROCESS_INFO_FULL, *PSYSTEM_PROCESS_INFO_FULL;

// https://learn.microsoft.com/en-us/windows/win32/api/winternl/nf-winternl-ntquerysysteminformation
// Function Pointer
typedef NTSTATUS(WINAPI *PNT_QUERY_SYSTEM_INFORMATION)(
    SYSTEM_INFORMATION_CLASS SystemInformationClass,
    PVOID SystemInformation,
    ULONG SystemInformationLength,
    PULONG ReturnLength);

static ULONG f_ProcessInfoOffset = 0;
void EnableDebugPrivilege();

DllExport void InitNativeEngine(ULONG processInfoOffset)
{
    EnableDebugPrivilege();
    f_ProcessInfoOffset = processInfoOffset;
}

DllExport int FetchAllProcessData(ProcessTransferData *buffer, int maxCapacity)
{
    if (buffer == NULL || maxCapacity <= 0 || f_ProcessInfoOffset <= 0)
        return 0;

    HMODULE ntdll = GetModuleHandleW(L"ntdll.dll");
    if (!ntdll)
        return 0;

    PNT_QUERY_SYSTEM_INFORMATION NtQuerySystemInformation = (PNT_QUERY_SYSTEM_INFORMATION)GetProcAddress(ntdll, "NtQuerySystemInformation");
    if (!NtQuerySystemInformation)
        return 0;

    ULONG bufferSize = 1024 * 1024; // 1MB initial buffer
    PVOID pBuffer = VirtualAlloc(NULL, bufferSize, MEM_COMMIT | MEM_RESERVE, PAGE_READWRITE);
    if (!pBuffer)
        return 0;

    ULONG returnLength = 0;
    NTSTATUS status;

    // Loop until buffer is larget enough for the OS process table
    while ((status = NtQuerySystemInformation((SYSTEM_INFORMATION_CLASS)5, pBuffer, bufferSize, &returnLength)) == 0xC0000004)
    {
        VirtualFree(pBuffer, 0, MEM_RELEASE);
        bufferSize *= 2;
        pBuffer = VirtualAlloc(NULL, bufferSize, MEM_COMMIT | MEM_RESERVE, PAGE_READWRITE);
        if (!pBuffer)
            return 0;
    }

    if (status != ERROR_SUCCESS)
    {
        VirtualFree(pBuffer, 0, MEM_RELEASE);
        return 0;
    }

    PSYSTEM_PROCESS_INFO_FULL pProcessInfo = (PSYSTEM_PROCESS_INFO_FULL)pBuffer;
    int processCount = 0;

    while (processCount < maxCapacity)
    {
        if (pProcessInfo->ImageName.Buffer != NULL)
        {
            // Populate the Struct
            buffer[processCount].pid = (int)(ULONG_PTR)pProcessInfo->UniqueProcessId;
            buffer[processCount].parentPid = (int)(ULONG_PTR)pProcessInfo->InheritedFromUniqueProcessId;
            buffer[processCount].numOfThreads = pProcessInfo->NumberOfThreads;
            buffer[processCount].sessionId = pProcessInfo->SessionId;
            buffer[processCount].memoryBytes = pProcessInfo->WorkingSetPrivateSize.QuadPart;
            buffer[processCount].createTime = pProcessInfo->CreateTime.QuadPart;
            buffer[processCount].cpuTime = pProcessInfo->UserTime.QuadPart + pProcessInfo->KernelTime.QuadPart;
            WideCharToMultiByte(CP_UTF8, 0, pProcessInfo->ImageName.Buffer,
                                pProcessInfo->ImageName.Length / sizeof(WCHAR),
                                buffer[processCount].exeName, sizeof(buffer[processCount].exeName) - 1, NULL, NULL);
            buffer[processCount].exeName[sizeof(buffer[processCount].exeName) - 1] = '\0'; // Ensure null-terminated

            // Check Suspended State (Check if ALL threads are waiting/suspended)
            SYSTEM_THREAD_INFO_FULL *threads = (SYSTEM_THREAD_INFO_FULL *)((PUCHAR)pProcessInfo + f_ProcessInfoOffset);
            int suspendedThreads = 0;
            for (ULONG i = 0; i < pProcessInfo->NumberOfThreads; i++)
            {
                if (threads[i].ThreadState == 5 && threads[i].WaitReason == 5)
                {
                    suspendedThreads++;
                }
            }

            buffer[processCount].isSuspended = (suspendedThreads == pProcessInfo->NumberOfThreads) ? 1 : 0;
            processCount++;
        }

        if (pProcessInfo->NextEntryOffset == 0)
            break;
        pProcessInfo = (PSYSTEM_PROCESS_INFO_FULL)((PUCHAR)pProcessInfo + pProcessInfo->NextEntryOffset);
    }

    VirtualFree(pBuffer, 0, MEM_RELEASE);
    return processCount;
}

DllExport BOOL CheckProcessSuspendCount(ULONG pid, PBOOL isSuspended)
{
    HANDLE hThreadSnap = INVALID_HANDLE_VALUE;
    THREADENTRY32 te32;
    *isSuspended = 0;

    hThreadSnap = CreateToolhelp32Snapshot(TH32CS_SNAPTHREAD, 0);
    if (hThreadSnap == INVALID_HANDLE_VALUE) {
        return FALSE;
    }

    te32.dwSize = sizeof(THREADENTRY32);

    if (Thread32First(hThreadSnap, &te32)) {
        do {
            if (te32.th32OwnerProcessID == pid) {
                
                HANDLE hThread = OpenThread(THREAD_SUSPEND_RESUME, FALSE, te32.th32ThreadID);
                if (hThread != NULL) {
                    DWORD prevCount = SuspendThread(hThread);
                    
                    if (prevCount != (DWORD)-1) {
                        ResumeThread(hThread); 

                        if (prevCount > 0) {
                            *isSuspended = 1; 
                            CloseHandle(hThread);
                            break;
                        }
                    }
                    CloseHandle(hThread);
                }
            }
        } while (Thread32Next(hThreadSnap, &te32));
    }

    CloseHandle(hThreadSnap);
    
    return TRUE; 
}

void EnableDebugPrivilege() {
    HANDLE hToken;
    LUID luid;
    TOKEN_PRIVILEGES tp;

    // Open the current process token to adjust privileges
    if (OpenProcessToken(GetCurrentProcess(), TOKEN_ADJUST_PRIVILEGES | TOKEN_QUERY, &hToken)) {
        // Look up the LUID for the SeDebugPrivilege
        if (LookupPrivilegeValue(NULL, SE_DEBUG_NAME, &luid)) {
            tp.PrivilegeCount = 1;
            tp.Privileges[0].Luid = luid;
            tp.Privileges[0].Attributes = SE_PRIVILEGE_ENABLED;

            // Apply the privilege to the token
            AdjustTokenPrivileges(hToken, FALSE, &tp, sizeof(TOKEN_PRIVILEGES), NULL, NULL);
        }
        CloseHandle(hToken);
    }
}