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
    const LPCWSTR taskName = L"NandShift Silencer Core";
    const LPCWSTR invalidTaskName = L"NandShift Silencer Cor";
    const int multiThreadApartment = 0x0;
    PBOOL registered = (PBOOL)malloc(sizeof(BOOL)); 
    BOOL success = IsTaskRegistered(taskName, registered, multiThreadApartment);
    if (success)
        printf("Task (%ls) is registered: %d\n", taskName, *registered);
    else
        printf("IsTaskRegistered (%ls) failed.", taskName);
    fflush(stdout);

    success = IsTaskRegistered(invalidTaskName, registered, multiThreadApartment);
    if (success)
        printf("Task (%ls) is registered: %d\n", invalidTaskName, *registered);
    else
        printf("IsTaskRegistered (%ls) failed.", invalidTaskName);
 
    fflush(stdout);

    free(registered);

    return SUCCESS;
}