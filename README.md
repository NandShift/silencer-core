<div align="center">

# NandShift Silencer Core ⚙️

![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)
![Platform](https://img.shields.io/badge/platform-Windows_10%20%7C%2011-lightgrey.svg)
![Java](https://img.shields.io/badge/Java-25_FFM-orange.svg)
![License](https://img.shields.io/badge/license-Proprietary-red.svg)

[English](README.md) | [简体中文](README.zh-CN.md) | [日本語](README.ja.md)

**Stop taskkill whack-a-mole. Freeze heavy background apps and block Windows telemetry natively.**

</div>

**Silencer Core** is a lightweight Windows utility built on Java 25 FFM that uses native kernel thread suspension (`NtSuspendProcess` / `NtResumeProcess`) to pause non-essential background processes and enforce OS-level telemetry blocking. 

Instead of forcefully terminating applications—which corrupts state, causes data loss, and triggers immediate OS restarts—Silencer Core freezes threads directly in memory, dropping their active CPU utilization to `0.0%` while preserving their exact operational state.

> **Need automated Context-Aware Silencing (Auto-Game Mode)?** Check out the commercial tier, **[Silencer Pro](https://silencerpro.dev/purchase)**.

<p align="center">
  <img src="assets/dashboard.png" alt="NandShift Silencer Core Main Dashboard" width="600" />
</p>

## 💻 System Requirements

* **Operating System:** Windows 10 or Windows 11 (Build 10240 or newer, 64-bit / x64).
* **Permissions:** Requires **System Administrator Privileges** (Run as Administrator) to enable `SeDebugPrivilege`, interface with the native Windows kernel, modify local registry policies, and manage Windows Scheduled Tasks.
* **Environment:** An active, interactive desktop user session is required for the system tray and dashboard interface.

## 🔆 Installation & Documentation

* **Download Installer (`.msi`):** Available on the [Official Silencer Core Download Page](https://silencerpro.dev/core) and the [GitHub Releases Page](https://github.com/NandShift/silencer-core/releases/latest).
* **Security Verification (`v1.0.0` `.msi`):** Review the public [VirusTotal Scan Report](https://www.virustotal.com/gui/file/b0289fad55ba51e9c92bef457f9e43358a21cfd91e22a78cb94ab2c6cde9e19d) (SHA-256: `b0289fad55ba51e9c92bef457f9e43358a21cfd91e22a78cb94ab2c6cde9e19d`).
* **Documentation:** Read the [Getting Started Guide](https://silencerpro.dev/docs/core/getting-started) and [Frequently Asked Questions (FAQ)](https://silencerpro.dev/faq) for setup instructions and usage examples.

## ✨ Core Features

* **On-Demand & Batch Process Suspension:** Pause individual background processes or use **Silence Targets** and **Resume All** to batch-manage your custom Target List and reclaim CPU and I/O cycles.
* **Force Block OS Telemetry:** Reversibly neutralizes Windows diagnostic reporting by enforcing local Group Policy `DWORD` overrides in the Windows Registry and disabling telemetry-related Windows Scheduled Tasks—without requiring a system reboot.
* **Custom & Inherited Safe Lists:** Protect essential applications in your Safe List (`CUSTOM_SAFE`, `TELEMETRY_SAFE`) with automatic **Inherited Protection** (`INHERITED_SAFE`) for child processes spawned by a safe parent application.
* **Encrypted Cloud Rule Synchronization:** Loads machine-bound encrypted local rules on startup with zero network blocking, periodically synchronizes build-specific OS safety definitions in the background, and hot-swaps rules at runtime.
* **State Persistence & Safe Lifecycle Cleanup:** Tracks owned suspended processes and RAM baselines across restarts (`state.json`), enforces configurable exit/shutdown behaviors, and automatically resumes frozen processes during uninstallation or upgrades (`--uninstall-cleanup`).
* **Multilingual Fluent UI:** Undecorated Windows 11 Fluent interface supporting English (`EN`), Japanese (`JA`), and Simplified Chinese (`ZH`).

## 🛠️ Tech Stack & Architecture

Silencer Core is architected as a modular Java Platform Module System (JPMS) application (`com.nandshift.silencercore`) that leverages the Java 25 Foreign Function & Memory (FFM) API to interface directly with low-level Windows APIs without JNI or JNA overhead.

* **Language Runtime:** Java 25 (`--enable-native-access=com.nandshift.silencercore,javafx.graphics`).
* **Build & Packaging:** Gradle with `org.beryx.jlink` (`4.0.0`) for custom runtime image generation and `jpackage` + WiX Toolset for `.msi` installer packaging.
* **UI Framework:** JavaFX (`25.0.3`) paired with [AtlantaFX](https://github.com/mkpaz/atlantafx) (`2.1.0`) themes, [Ikonli](https://github.com/kordamp/ikonli) (`12.4.0`, Fluent UI icon pack), and a hybrid native Win32 System Tray (`Shell_NotifyIconW` with `TaskbarCreated` explorer-restart recovery).
* **Native Interop Layer (FFM):** Direct downcalls and memory layout struct mappings for `Ntdll`, `Kernel32`, `Advapi32`, `User32`, `Shell32`, `Gdi32`, and `Version`.
* **Companion Native Library (`sp_native.dll`):** Custom C library (`sp_native.c`, `sp_task.c`) compiled with MSVC NMake (linking `ntdll`, `advapi32`, `ole32`, `oleaut32`, `taskschd`) for high-speed process enumeration (`NtQuerySystemInformation`), deep thread suspend-count verification (`NtQueryInformationThread`), `SeDebugPrivilege` elevation, and console-free COM `ITaskService` scheduled task management.
* **Data Serialization & Logging:** JSON serialization powered by Moshi (`1.15.2`); logging via SLF4J (`2.0.20`) and size-capped rolling Logback (`1.6.6`) policies.

## 🛡️ The Evaluation Hierarchy (Safety Gates)

To ensure that Silencer Core cannot induce system instability or a Blue Screen of Death (BSOD), every process is evaluated through a strict sequence of validation gates before `NtSuspendProcess` is ever invoked:

1. **OS Core & VBS Zero-Thread Isolation (`CRITICAL`):** Cross-references cloud-synchronized, OS-build-filtered structural definitions to lock critical Windows processes and Virtualization-Based Security (VBS) zero-thread processes (such as `Secure System`, `Registry`, and `Memory Compression`).
2. **Session 0 & Service Child Isolation (`FIXED_SAFE`):** Protects `Session 0` system services and their `Session 1` helper children (such as audio and GPU tray utilities), while explicitly carving out known telemetry processes so they remain manageable.
3. **Self & Launcher Protection (`FIXED_SAFE`):** Prevents the application from targeting its own PID or its parent launcher process.
4. **User Safe List & Parent Inheritance (`CUSTOM_SAFE` / `INHERITED_SAFE`):** Blocks suspension of any executable in the user's Safe List as well as child processes spawned by a `CUSTOM_SAFE` parent.
5. **`IsProcessCritical` Kernel Gateway & Amnesty Recovery:** Queries the Windows kernel via `IsProcessCritical` immediately prior to suspension, and automatically wakes any previously frozen process (`Amnesty`) if a dynamic rule update reclassifies it as `CRITICAL` or `FIXED_SAFE`.

## ⚠️ Known Behaviors & Edge Cases

Because Silencer Core interacts directly with the Windows kernel to freeze process threads, suspending certain third-party applications will trigger expected Windows OS timeout behaviors:

* **File Explorer Delays:** If you suspend cloud storage applications (such as Google Drive, OneDrive, or iCloud) and then open File Explorer or the Recycle Bin, **the window may hang until Windows times out the underlying shell/COM request.** This is normal Windows behavior because `explorer.exe` waits for registered cloud sync shell extensions to respond. To browse files immediately, resume your cloud storage processes.
* **Keyboard & Mouse Stuttering:** Suspending peripheral input drivers, screen-recording overlays, or GPU tuning utilities (such as Razer Synapse, ASUS GPU Tweak, or Logitech G Hub) may cause temporary input lag or stuttering. These applications register Global Windows Hooks (`SetWindowsHookEx`), and suspending their threads forces Windows to wait for the low-level hook timeout before bypassing the frozen hook. Add such utilities to your **Safe List**.

## 📦 Compilation & Setup

Detailed instructions covering prerequisites (JDK 25, MSVC Build Tools `nmake`, WiX Toolset), native compilation, JPMS module flags, unit testing (`JUnit 5`, `Mockito`, `AssertJ`, and `-Dcontroller=mock`), and `.msi` installer generation via `jpackage` are documented in [CONTEXT.md](CONTEXT.md).

## ⚠️ Disclaimer & Warranty

Silencer Core interfaces directly with native Windows kernel subsystems to suspend process threads in memory, modify local registry policies, and toggle scheduled tasks.

* **No Performance Guarantees:** Because the Windows kernel retains absolute authority over thread scheduling and process protection levels (such as PPL/Protected Process Light), there is no explicit or implied guarantee that every background process can be suspended under all runtime conditions.
* **Use at Your Own Risk:** Suspending application threads can cause unexpected behavior, desynchronization, or timeouts in third-party software. NandShift assumes no liability for system instability, application crashes, or data loss resulting from the use of this software.

## 📄 License

Silencer Core is source-available for personal, non-commercial use and security auditing under a proprietary license. Please refer to [EULA.md](EULA.md) in the root of this repository or the [Official Online EULA](https://nandshift.com/legal/eula/silencer-core) for full licensing terms, usage conditions, and restrictions.