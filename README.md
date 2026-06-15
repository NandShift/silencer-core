<div align="center">

# NandShift Silencer Core ⚙️

![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)
![Platform](https://img.shields.io/badge/platform-Windows_10%20%7C%2011-lightgrey.svg)
![Java](https://img.shields.io/badge/Java-25_FFM-orange.svg)
![License](https://img.shields.io/badge/license-Proprietary-red.svg)

[English](README.md) | [简体中文](README.zh-CN.md) | [日本語](README.ja.md)

</div>

**Silencer Core** is a lightweight, low-level Windows resource optimization utility developed within the Java ecosystem. It minimizes background resource contention by utilizing native thread suspension to safely pause non-essential background processes and optionally enforce OS-level telemetry blocking policies.

Instead of forcefully terminating target applications—which can lead to state corruption and data loss—Silencer Core pauses threads in memory, dropping their active CPU utilization to `0.0%` while preserving their exact operational state for when they return to the foreground.

<p align="center">
  <img src="assets/dashboard.png" alt="NandShift Silencer Core Main Dashboard" width="600" />
</p>

## 💻 System Requirements

* **Operating System:** Windows 10 or Windows 11 (Build 10240+) (64-bit).
* **Permissions:** Requires **System Administrator Privileges** (Run as Administrator) to successfully interface with the native OS kernel, alter local registry policies, and manipulate process memory.
* **Environment:** An active desktop user session is required for the system tray interface.

## 🔆Installation

The Windows Installer (.msi) is available on the [latest release page](https://github.com/NandShift/SilencerCore/releases/latest).
See [Getting Started](https://silencerpro.dev/docs/getting-started) for more details.

## ✨ Core Features

* **Smart Process Suspension:** Safely pauses custom target applications when they migrate to the background to reclaim CPU and I/O cycles.
* **Force Block OS Telemetry:** Enforces local Group Policy overrides within the Windows Registry to completely disable OS diagnostic reporting.
* **Robust Safety Net:** Multi-layered defense engine that actively blocks the suspension of core Windows subsystems, critical UI wrappers, and security services.

## 🛠️ Tech Stack & Architecture

Silencer Core is architected as a modular Java Platform Module System (JPMS) application that leverages the modern Foreign Function & Memory (FFM) API to interface directly with low-level Windows APIs without the historical performance overhead of JNI or JNA.

* **Language Runtime:** Java 25 (with `--enable-native-access`)
* **Build System:** Gradle (utilizing the `org.beryx.jlink` plugin for custom runtime generation)
* **UI Architecture:** JavaFX paired with the [AtlantaFX](https://github.com/mkpaz/atlantafx) themes and [Ikonli](https://github.com/kordamp/ikonli) icon wrappers.
* **Native Interop Layer:** Direct downcalls to `Kernel32`, `User32`, `Advapi32`, and `Shell32` schemas via FFM memory segment mapping.
* **Custom Driver Extension:** Interfaces with a custom companion C component (`sp_native.dll`) compiled via the MSVC toolchain to manage direct process querying.
* **Data Serialization:** Reflective JSON mapping powered by Moshi.
* **Logging System:** SLF4J abstraction layered over rolling, size-capped Logback policies.

## 🛡️ The Evaluation Hierarchy

To guarantee that the utility cannot induce system instability or a Blue Screen of Death (BSOD), the evaluation loop runs through a rigid sequence of validation gates before executing an `NtSuspendProcess` invocation:

1. **OS Core Check:** References cloud-synchronized structural JSON definitions to isolate critical system components by build version.
2. **Session 0 Separation:** Evaluates process execution contexts to protect systemic background hardware drivers and services.
3. **Self-Protection:** Contains structural restrictions preventing the application from targeting its own process tree or parent handlers.
4. **`IsProcessCritical` Gateway:** Invokes native kernel-level checks to verify the target's absolute system termination boundaries before manipulating threads.

## ⚠️ Known Behaviors & Edge Cases
Because Silencer Core interacts directly with the Windows Kernel to freeze process threads, suspending certain third-party applications will result in expected Windows OS timeouts.

* **File Explorer Delays:** If you choose to suspend cloud storage applications (like Google Drive, OneDrive, or iCloud) and then attempt to open Windows Explorer or the Recycle Bin, the folder will hang until the Windows OS times out the underlying COM request. This is a normal Windows behavior, as `explorer.exe` is waiting for the suspended cloud sync extensions to reply. To browse files instantly, simply resume your cloud storage processes.
* **Keyboard & Mouse Stuttering:** Suspending peripheral input drivers or GPU tuning utilities (e.g., Razer Synapse, ASUS GPU Tweak, Logitech G Hub) may cause temporary but severe input stuttering. This occurs because these applications register Global Windows Hooks. When you suspend them, Windows must time-out and forcefully sever those hooks before returning smooth control to the OS.

## 📦 Compilation & Setup

Detailed instructions regarding prerequisites, native compilation environment requirements via MSVC NMake, JPMS architectural switches, and distribution generation via `jpackage` are fully documented in the repository's [CONTEXT.md](CONTEXT.md) file.

## ⚠️ Disclaimer & Warranty

Silencer Core interacts directly with native OS subsystems to manipulate process memory threads and alter local registry policies.

* **No Performance Guarantees:** Because the Windows OS kernel maintains absolute dominion over thread scheduling and process permissions, there is no explicit or implied guarantee that the utility can successfully suspend every background process under all runtime conditions.
* **Use at Your Own Risk:** Suspending application threads can occasionally cause unexpected behavior, desynchronization, or timeouts in third-party software. The developers assume no liability for system instability, application crashes, or data loss resulting from the use of this software.

Please refer to our official online End User License Agreement (EULA) for full legal parameters regarding use and distribution.

## 📄 License

Please refer to the [EULA.md](EULA.md) file located in the root of this repository for full proprietary licensing terms, usage conditions, and restrictions.