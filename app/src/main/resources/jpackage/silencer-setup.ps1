<##
 # Copyright (c) 2026 NandShift. All Rights Reserved.
 # 
 #  This file is part of Silencer Core.
 #  This source code is made available for personal security auditing purposes only.
 #  It may not be copied, modified, compiled, redistributed, or used to create 
 #  derivative works without explicit written permission.
#>

param (
    [Parameter(Mandatory=$true)]
    [ValidateSet("CreateTask", "DeleteTask", "Uninstall", "PerformUninstallCleanup")]
    [string]$Action,

    [Parameter(Mandatory=$true)]
    [string]$InstallDir,

    [Parameter(Mandatory=$false)] 
    [string]$AutoStart,

    [Parameter(Mandatory=$false)] 
    [string]$Upgrading = "",

    [Parameter(Mandatory=$false)] 
    [string]$UserLocalAppData = ""
)

$CleanInstallDir = $InstallDir.TrimEnd('.')
$ExePath = Join-Path $CleanInstallDir "SilencerCore.exe"

$LogFile = Join-Path $env:TEMP "SilencerCore_Setup.log"
Add-Content -Path $LogFile -Value "=== $(Get-Date) - Action: $Action ==="

$CleanUserLocalAppData = $UserLocalAppData.TrimEnd('.').TrimEnd('\')

switch ($Action) {
    "CreateTask" {
        # 1. Dynamically resolve the local OS name for the "Users" group
        $UsersSID = New-Object System.Security.Principal.SecurityIdentifier("S-1-5-32-545")
        $LocalUsersGroup = $UsersSID.Translate([System.Security.Principal.NTAccount]).Value

        # 2. Use Start-Process with explicit backslash-escaped quotes to survive the native Windows parser
        $TaskArgs = "/Create /TN `"NandShift Silencer Core`" /TR `"\`"$ExePath\`"`" /SC ONLOGON /RL HIGHEST /RU `"$LocalUsersGroup`" /F"
        Start-Process schtasks.exe -ArgumentList $TaskArgs -Wait -WindowStyle Hidden
        if ($AutoStart -ne "1") {
            $DisableTaskArgs = "/Change /TN `"NandShift Silencer Core`" /Disable"
            Start-Process schtasks.exe -ArgumentList $DisableTaskArgs -Wait -WindowStyle Hidden
        }
    }
    "DeleteTask" {
        $TaskArgs = "/Delete /TN `"NandShift Silencer Core`" /F"
        Start-Process schtasks.exe -ArgumentList $TaskArgs -Wait -WindowStyle Hidden
    }
    "Uninstall" {
        Add-Content -Path $LogFile -Value "Elevating script to bypass standard user permissions..."
        # Re-launch THIS script as an Administrator using -Verb RunAs
        $elevatedArgs = "-WindowStyle Hidden -ExecutionPolicy Bypass -File `"$PSCommandPath`" -Action PerformUninstallCleanup -InstallDir `"$InstallDir`""
        if (![string]::IsNullOrWhiteSpace($Upgrading)) {
            $elevatedArgs += " -Upgrading `"$Upgrading`""
        }
        if (![string]::IsNullOrWhiteSpace($CleanUserLocalAppData)) {
            $elevatedArgs += " -UserLocalAppData `"$CleanUserLocalAppData`""
        }
        Start-Process powershell.exe -ArgumentList $elevatedArgs -Verb RunAs -Wait
    } 
    "PerformUninstallCleanup" {
        Add-Content -Path $LogFile -Value "Attempting to stop elevated SilencerCore process..."
        
        # Now running as Admin, this will successfully kill the process
        Stop-Process -Name "SilencerCore" -Force -ErrorAction SilentlyContinue
        Start-Sleep -Seconds 1
        
        if (Test-Path $ExePath) {
            Add-Content -Path $LogFile -Value "Executing --uninstall-cleanup hook..."
            try {
                $arguments = "--uninstall-cleanup"
                if (![string]::IsNullOrWhiteSpace($Upgrading)) {
                    $arguments += " --is-upgrade"
                }
                if (![string]::IsNullOrWhiteSpace($UserLocalAppData)) {
                    $env:LOCALAPPDATA = $UserLocalAppData
                }
                # Execute the cleanup routine natively
                Start-Process -FilePath $ExePath -ArgumentList $arguments -WorkingDirectory $CleanInstallDir -Wait
                Add-Content -Path $LogFile -Value "Cleanup hook completed successfully."
            } catch {
                Add-Content -Path $LogFile -Value "CRITICAL ERROR: $_"
            }
        }
    }
}