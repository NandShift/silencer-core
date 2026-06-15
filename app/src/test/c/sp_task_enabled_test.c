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
    const int singleThreadApartment = 0x2;
    PBOOL enabled = (PBOOL)malloc(sizeof(BOOL)); 
    BOOL success = IsTaskEnabled(taskName, enabled, singleThreadApartment);
    if (success)
        printf("Task (%ls) is enabled: %d\n", taskName, *enabled);
    else
        printf("IsTaskEnabled (%ls) failed.", taskName);
    success = IsTaskEnabled(invalidTaskName, enabled, singleThreadApartment);
    if (success)
        printf("Task (%ls) is enabled: %d\n", invalidTaskName, *enabled);
    else
        printf("IsTaskEnabled (%ls) failed.", invalidTaskName);

    fflush(stdout);
    free(enabled);

    return SUCCESS;
}