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
#include <ole2.h>
#include <taskschd.h>
#include <stdbool.h>
#include <stdio.h>

DllExport BOOL IsTaskEnabled(LPCWSTR taskName, PBOOL isEnabled, DWORD dwCoInit) {
    HRESULT hr;
    ITaskService *pService = NULL;
    ITaskFolder *pRootFolder = NULL;
    IRegisteredTask *pTask = NULL;

    BOOL bSuccess = FALSE;
    *isEnabled = FALSE;

    // Initialize COM (Required per thread)
    BOOL bNeedUninit = FALSE;
    hr = CoInitializeEx(NULL, dwCoInit);
    if (SUCCEEDED(hr)) {
        bNeedUninit = TRUE;
    } else if (hr == RPC_E_CHANGED_MODE) {
        // COM is already initialized in a different apartment by the caller. 
    } else {
        return FALSE; // Genuine COM failure
    }

    // Create the Task Service instance
    hr = CoCreateInstance(&CLSID_TaskScheduler,
                          NULL,
                          CLSCTX_INPROC_SERVER,
                          &IID_ITaskService,
                          (void**)&pService);
    if (FAILED(hr)) {
        if (bNeedUninit) CoUninitialize();
        return FALSE;
    }

    // Connect to the local Task Service
    VARIANT varEmpty;
    VariantInit(&varEmpty); 
    hr = pService->lpVtbl->Connect(pService, varEmpty, varEmpty, varEmpty, varEmpty);
    if (FAILED(hr)) {
        pService->lpVtbl->Release(pService);
        if (bNeedUninit) CoUninitialize();
        return FALSE;
    }

    // Get the Root Folder ("\")
    BSTR bstrRoot = SysAllocString(L"\\");
    hr = pService->lpVtbl->GetFolder(pService, bstrRoot, &pRootFolder);
    SysFreeString(bstrRoot);
    if (FAILED(hr)) {
        pService->lpVtbl->Release(pService);
        if (bNeedUninit) CoUninitialize();
        return FALSE;
    }

    // Get the specific Task by name
    BSTR bstrTaskName = SysAllocString(taskName);
    hr = pRootFolder->lpVtbl->GetTask(pRootFolder, bstrTaskName, &pTask);
    SysFreeString(bstrTaskName);
    
    // Check if it is enabled (Only if the task was successfully found)
    if (SUCCEEDED(hr)) {
        VARIANT_BOOL varEnabled;
        hr = pTask->lpVtbl->get_Enabled(pTask, &varEnabled);
        if (SUCCEEDED(hr)) {
            *isEnabled = (varEnabled == VARIANT_TRUE);
            bSuccess = TRUE;
        }
        pTask->lpVtbl->Release(pTask);
    }

    // Clean up all COM pointers and uninitialize
    pRootFolder->lpVtbl->Release(pRootFolder);
    pService->lpVtbl->Release(pService);
    if (bNeedUninit) CoUninitialize();

    return bSuccess;
}

DllExport BOOL IsTaskRegistered(LPCWSTR taskName, PBOOL isRegistered, DWORD dwCoInit) {
    HRESULT hr;
    ITaskService *pService = NULL;
    ITaskFolder *pRootFolder = NULL;
    IRegisteredTask *pTask = NULL;

    *isRegistered = FALSE;

    // Initialize COM (Required per thread)
    BOOL bNeedUninit = FALSE;
    hr = CoInitializeEx(NULL, dwCoInit);
    if (SUCCEEDED(hr)) {
        bNeedUninit = TRUE;
    } else if (hr == RPC_E_CHANGED_MODE) {
        // COM is already initialized in a different apartment by the caller. 
    } else {
        return FALSE; // Genuine COM failure
    }

    // Create the Task Service instance
    hr = CoCreateInstance(&CLSID_TaskScheduler,
                          NULL,
                          CLSCTX_INPROC_SERVER,
                          &IID_ITaskService,
                          (void**)&pService);
    if (FAILED(hr)) {
        if (bNeedUninit) CoUninitialize();
        return FALSE;
    }

    // Connect to the local Task Service
    VARIANT varEmpty;
    VariantInit(&varEmpty); 
    hr = pService->lpVtbl->Connect(pService, varEmpty, varEmpty, varEmpty, varEmpty);
    if (FAILED(hr)) {
        pService->lpVtbl->Release(pService);
        if (bNeedUninit) CoUninitialize();
        return FALSE;
    }

    // Get the Root Folder ("\")
    BSTR bstrRoot = SysAllocString(L"\\");
    hr = pService->lpVtbl->GetFolder(pService, bstrRoot, &pRootFolder);
    SysFreeString(bstrRoot);
    if (FAILED(hr)) {
        pService->lpVtbl->Release(pService);
        if (bNeedUninit) CoUninitialize();
        return FALSE;
    }

    // Get the specific Task by name
    BSTR bstrTaskName = SysAllocString(taskName);
    hr = pRootFolder->lpVtbl->GetTask(pRootFolder, bstrTaskName, &pTask);
    SysFreeString(bstrTaskName);
    
    // Check if it is enabled (Only if the task was successfully found)
    if (SUCCEEDED(hr)) {
        *isRegistered = TRUE;
        pTask->lpVtbl->Release(pTask);
    } else {
        *isRegistered = FALSE;
    }

    // Clean up all COM pointers and uninitialize
    pRootFolder->lpVtbl->Release(pRootFolder);
    pService->lpVtbl->Release(pService);
    if (bNeedUninit) CoUninitialize();

    return TRUE;
}

DllExport BOOL SetTaskEnabled(LPCWSTR taskName, BOOL enabled, DWORD dwCoInit) {
    HRESULT hr;
    ITaskService *pService = NULL;
    ITaskFolder *pRootFolder = NULL;
    IRegisteredTask *pTask = NULL;

    BOOL bSuccess = FALSE;

    // Initialize COM (Required per thread)
    BOOL bNeedUninit = FALSE;
    hr = CoInitializeEx(NULL, dwCoInit);
    if (SUCCEEDED(hr)) {
        bNeedUninit = TRUE;
    } else if (hr == RPC_E_CHANGED_MODE) {
        // COM is already initialized in a different apartment by the caller. 
    } else {
        return FALSE; // Genuine COM failure
    }

    // Create the Task Service instance
    hr = CoCreateInstance(&CLSID_TaskScheduler,
                          NULL,
                          CLSCTX_INPROC_SERVER,
                          &IID_ITaskService,
                          (void**)&pService);
    if (FAILED(hr)) {
        if (bNeedUninit) CoUninitialize();
        return FALSE;
    }

    // Connect to the local Task Service
    VARIANT varEmpty;
    VariantInit(&varEmpty); 
    hr = pService->lpVtbl->Connect(pService, varEmpty, varEmpty, varEmpty, varEmpty);
    if (FAILED(hr)) {
        pService->lpVtbl->Release(pService);
        if (bNeedUninit) CoUninitialize();
        return FALSE;
    }

    // Get the Root Folder ("\")
    BSTR bstrRoot = SysAllocString(L"\\");
    hr = pService->lpVtbl->GetFolder(pService, bstrRoot, &pRootFolder);
    SysFreeString(bstrRoot);
    if (FAILED(hr)) {
        pService->lpVtbl->Release(pService);
        if (bNeedUninit) CoUninitialize();
        return FALSE;
    }

    // Get the specific Task by name
    BSTR bstrTaskName = SysAllocString(taskName);
    hr = pRootFolder->lpVtbl->GetTask(pRootFolder, bstrTaskName, &pTask);
    SysFreeString(bstrTaskName);
    
    // Set enabled (Only if the task was successfully found)
    if (SUCCEEDED(hr)) {
        VARIANT_BOOL varEnabled = enabled ? VARIANT_TRUE : VARIANT_FALSE;
        hr = pTask->lpVtbl->put_Enabled(pTask, varEnabled);
        if (SUCCEEDED(hr)) {
            bSuccess = TRUE;
        }
        pTask->lpVtbl->Release(pTask);
    }

    // Clean up all COM pointers and uninitialize
    pRootFolder->lpVtbl->Release(pRootFolder);
    pService->lpVtbl->Release(pService);
    if (bNeedUninit) CoUninitialize();

    return bSuccess;
}