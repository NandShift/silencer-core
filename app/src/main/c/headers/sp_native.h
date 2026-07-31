/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

#ifndef SP_NATIVE_H
#define SP_NATIVE_H

#include "sp_common.h"
#include <windows.h>

// The flat DTO mapped directly to Java FFM
typedef struct {
    int pid;
    int parentPid;
    int suspendStatus;     // 1 = Suspended, 0 = Running, 2 = Mixed wait reasons, requires deep check.
    int numOfThreads;      // Maps to NumberOfThreads
    int sessionId;         // 0 = Service/Driver, >0 User App 
    long long memoryBytes; // Maps to WorkingSetPrivateSize
    long long createTime;  // Maps to CreateTime.QuadPart
    long long cpuTime;     // Maps to UserTime.QuadPart + KernelTime.QuadPard
    char exeName[260];     // MAX_PATH buffer for the name (UTF-8 encoding)
} ProcessTransferData;
 
DllExport void InitNativeEngine(ULONG processInfoOffset);
DllExport int FetchAllProcessData(ProcessTransferData* buffer, int maxCapacity);
DllExport BOOL CheckProcessSuspendCount(ULONG pid, PBOOL isSuspended);
DllExport BOOL IsTaskEnabled(LPCWSTR taskName, PBOOL isEnabled, DWORD dwCoInit);
DllExport BOOL IsTaskRegistered(LPCWSTR taskName, PBOOL isRegistered, DWORD dwCoInit);
DllExport BOOL SetTaskEnabled(LPCWSTR taskName, BOOL enabled, DWORD dwCoInit);
 
#endif // SP_NATIVE_H