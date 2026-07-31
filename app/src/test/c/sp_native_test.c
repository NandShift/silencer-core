/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

#include "sp_native.h"
#include <stdio.h>
#include <stdlib.h>

#define SUCCESS 0
#define FAILURE 1
 
int main() {
    int maxCapacity = 2000;
    InitNativeEngine(256);
    ProcessTransferData *buffer = (ProcessTransferData *) malloc(sizeof(ProcessTransferData) * maxCapacity);
    if (buffer == NULL) {
        printf("Failed to allocate test buffer.\n");
        return FAILURE;
    }
    memset(buffer, 0, sizeof(ProcessTransferData) * maxCapacity);

    printf("Calling FetchAllProcessData...\n");

    // Set a breakpoint on the line below to step into the DLL
    int count = FetchAllProcessData(buffer, maxCapacity);

    printf("Successfully retrieved %d processes.\n\n", count);
    printf("%-8s | %-8s | %-9s | %-8s | %-9s | %-14s | %-19s | %-19s | %s\n", "PID", "PPID", "SuspendStatus", "nThreads", "SessionId",  "Private WS (B)", "CreateTime", "CPU Time", "Executable");
    printf("-----------------------------------------------------------------------------------------------------------------------------------------------------\n");

    for (int i = 0; i < count; i++) {
        printf("%-8d | %-8d | %-9d | %-8d | %-9d | %-14lld | %-19lld | %-19lld | %s\n",
            buffer[i].pid,
            buffer[i].parentPid,
            buffer[i].suspendStatus,
            buffer[i].numOfThreads,
            buffer[i].sessionId,
            buffer[i].memoryBytes,   
            buffer[i].createTime,   
            buffer[i].cpuTime,   
            buffer[i].exeName);
    } 

    printf("\n");
    fflush(stdout);

    free(buffer);

    return SUCCESS;
}