# Silencer Core - Project Context

## Project Overview
**Silencer Core** is a specialized Windows utility (Windows 10 Build 10240+ required) developed by **NandShift** to optimize system privacy and resource usage. It identifies and manages (freezes/resumes) background processes, reclaims RAM, blocks telemetry via registry and Windows Scheduled Task manipulations, and enforces dynamic OS-specific system rules.

The project is a hybrid application combining high-level Java logic with low-level C native components (`sp_native.dll`) for direct Windows API and COM interaction.

## Core Technologies
- **Runtime:** Java 25 (utilizing the Foreign Function & Memory API for native interop)
- **UI Framework:** JavaFX (`25.0.3`) with [AtlantaFX](https://github.com/mkpaz/atlantafx) (`2.1.0`, Windows 11 Fluent / Primer theme) and [Ikonli](https://github.com/kordamp/ikonli) (`12.4.0`, Fluent UI icons)
- **Native Component:** C (`sp_native.c`, `sp_task.c` compiled into `sp_native.dll` with MSVC NMake; links `ntdll`, `advapi32`, `ole32`, `oleaut32`, `taskschd`)
- **Build & Packaging:** Gradle (Modular Java/JPMS) with `org.beryx.jlink` (`4.0.0`) for custom runtime images and MSI installer packaging (`jpackage` + WiX Toolset)
- **JSON Serialization:** Moshi (`1.15.2`)
- **Logging:** SLF4J (`2.0.20`) + Logback (`1.6.6`)
- **Testing:** JUnit 5 (`5.12.1`), Mockito (`5.18.0`), AssertJ (`3.27.7`)
- **Annotations:** JSpecify (`1.0.0`)

## Architecture & Structure
The application follows a modular architecture (`com.nandshift.silencercore`):

- **Entry Point (`com.nandshift.silencercore.SilencerCore`):**
    - Handles `--uninstall-cleanup` (and `--is-upgrade`) CLI arguments to resume frozen processes and optionally wipe or preserve user data during uninstallation/upgrades.
    - Manages OS compatibility checks (minimum Windows 10 Build 10240).
    - Ensures single-instance execution via a Windows Mutex (`Nandshift_SilencerCore_Instance_Mutex`).
    - Handles AUMID registration (`Com.NandShift.SilencerCore`) for Windows shell integration.
    - Orchestrates ordered initialization of singletons, JVM shutdown hooks, and graceful resource disposal.
- **Core Logic (`com.nandshift.silencercore.core`):**
    - `ConfigManager`: Manages user configuration (`config.json`), including custom safe/target process lists, localization (`EN`, `JA`, `ZH`), theme (`LIGHT`, `DARK`), refresh intervals, Pro-tier feature settings, and encrypted HTTP proxy credentials.
    - `CustomHttpClient`: Configures the shared HTTP/2 client with timeouts and optional proxy/authentication settings from `ConfigManager`.
    - `SystemState`: Tracks application-wide runtime state (administrator privilege detection via token elevation, OS/app version info, license validity).
    - `DefinitionUpdater`: Loads initial rule definitions on startup from the machine-bound encrypted local cache or embedded encrypted defaults (`basic_rule_definitions.enc`) without blocking on network I/O (`loadInitialLocalRules`). Performs background/manual remote rule updates respecting cache retention (`checkForUpdates`) and filters rules by the host Windows build number.
    - `RuleEngine`: Segregates processes into rules (`CRITICAL`, `FIXED_SAFE`, `CUSTOM_SAFE`, `INHERITED_SAFE`, `TELEMETRY_SAFE`, `TARGET`, `TELEMETRY_TARGET`, `TELEMETRY`, `BLANK`) and holds active OS struct sizes, VBS zero-thread processes, registry rules, and telemetry task definitions. Supports hot-swapping rules (`updateActiveRules`) with clean telemetry unblock/re-block transitions.
    - `TelemetryBlocker`: Neutralizes or restores Windows telemetry via Registry `DWORD` rules (`Advapi32`) and Windows Task Scheduler tasks (`SpNative`).
    - `ProcessManager`: Orchestrates process enumeration, suspension/resumption (`NtSuspendProcess`/`NtResumeProcess`), VBS zero-thread suspension checks, CPU usage calculation, and persistence of owned/suspended processes and RAM baselines (`state.json`).
    - `ProcessAssetFetcher`: Extracts and caches (LRU up to 2,000 entries) native process icons (`Shell32`/`User32`/`Gdi32` `HICON` to JavaFX `Image`) and file descriptions (`Version.dll`).
    - `AppVersionChecker`: Queries the remote release endpoint to detect available application updates.
    - `UiPrefsStore`: Persists and restores window size and coordinates (`ui_prefs.json`) for the Dashboard and Settings stages.
- **OS Abstraction (`com.nandshift.silencercore.core.os`):**
    - `SystemController`: Defines the interface for all OS, process, and telemetry operations.
    - `WindowsSystemController` & `MockSystemController`: Provides production and mock implementations, resolved via `SystemControllerLocator` (selectable via `-Dcontroller=mock` for safe UI/logic testing).
- **Helpers, Models & Exceptions (`com.nandshift.silencercore.helper`, `.models`, `.exceptions`):**
    - Contains shared utilities (`MiscHelper`, `ProcessHelper`, `WindowsScheduledTaskHelper` for managing the `"NandShift Silencer Core"` auto-start scheduled task), case-insensitive collections (`CaseInsensitiveLinkedHashMap`, `CaseInsensitiveLinkedHashSet`), domain models, Moshi JSON DTOs (`.models.json`), and custom exceptions.
- **Native Interop (`com.nandshift.silencercore.nativeapi.win32`):**
    - Java bindings using the FFM API (`NativeLoader`) for standard Windows DLLs (`Kernel32`, `Advapi32`, `Ntdll`, `Shell32`, `User32`, `Gdi32`, `Version`), Win32 constants (`Win32Const`), native memory layout structs (`.struct`), and `SpNative` (`sp_native.dll`).
- **Native Source (`app/src/main/c`):**
    - `sp_native.c`: Performance-critical process enumeration, thread state analysis, and thread suspend count inspection using `NtQuerySystemInformation` and `NtQueryInformationThread`, plus `SeDebugPrivilege` elevation.
    - `sp_task.c`: Native COM (`ITaskService`) functions (`IsTaskEnabled`, `IsTaskRegistered`, `SetTaskEnabled`) for fast, console-free Windows Task Scheduler management.
- **UI (`com.nandshift.silencercore.ui`):**
    - JavaFX FXML-based undecorated views and controllers (`BaseController`, `MainDashboardController`, `SettingsController`) managed by `WindowManager`, with custom resize/drag support (`WindowResizeHelper`), UI icon caching (`ImageBundle`), and `GlobalExceptionHandler`.
    - **Background Services**: Uses JavaFX `ScheduledService` (`CheckForUpdateService`, `DashboardRefreshService`) for non-blocking background updates and metrics polling. `CheckForUpdateService` waits for the Windows desktop shell (`Shell_TrayWnd`) to be ready before running update checks and applies rule hot-swaps asynchronously.
    - **System Tray (`WindowsSystemTray`)**: Hybrid integration using a dedicated native Win32 message-loop thread (`Shell_NotifyIconW`, `TaskbarCreated` message handling, and background retry until the taskbar is ready) paired with a JavaFX `ContextMenu`.

## Building and Running

### Prerequisites
- **JDK 25**
- **Visual Studio Build Tools (MSVC):** `nmake` must be in the `PATH` (typically run from "x64 Native Tools Command Prompt").

### Key Commands
- **Build everything (requires MSVC):**
  ```powershell
  ./gradlew build
  ```
- **Run the application:**
  ```powershell
  ./gradlew run
  ```
- **Compile native C library only:**
  ```powershell
  ./gradlew nmakeCompile
  ```
- **Run tests:**
  ```powershell
  ./gradlew test
  ```
- **Package for distribution (MSI, requires WiX Toolset):**
  ```powershell
  ./gradlew jpackage
  ```
- **Write the following in a cmd file and execute it as Administrator after building the application:**
  ```powershell
  cd {project directory}
  ./gradlew run -x nmakeCompile --no-daemon
  ```

## Development Conventions

### Native Access
- The application uses the **Foreign Function & Memory (FFM) API**.
- Application execution includes the JVM flag: `--enable-native-access=com.nandshift.silencercore,javafx.graphics`.

### Modularity (JPMS)
- All source code is within the `com.nandshift.silencercore` module (`module-info.java`).
- UI controllers (`com.nandshift.silencercore.ui`) are `open` to `javafx.fxml`.
- JSON DTOs (`com.nandshift.silencercore.models.json`) are `open` to `com.squareup.moshi`.

### Testing Strategy
- Java unit tests are located in `app/src/test/java` (with C native test harnesses in `app/src/test/c`).
- Tests run on the **classpath** (not module-path) with `-javaagent` configured for Mockito's byte-buddy agent.
- FFM access is enabled for tests via `--enable-native-access=ALL-UNNAMED`.
- Comprehensive coverage is achieved using **Mockito** (including `mockStatic` for singleton services and static helpers) and **AssertJ**.
- Complex native dependencies can be bypassed during testing using `MockSystemController` and by mocking `Kernel32`/`Advapi32`/`User32`/`Shell32`/`SpNative` methods handling native structs and pointers.

### Windows Integration
- **Single-Instance Mutex:** `Nandshift_SilencerCore_Instance_Mutex`
- **Application User Model ID (AUMID):** `Com.NandShift.SilencerCore`
- **Auto-Start Scheduled Task:** `NandShift Silencer Core`
- **App Data Directory:** `%LOCALAPPDATA%\NandShift\SilencerCore` (stores `config.json`, `license.json`, `state.json`, `ui_prefs.json`, encrypted rules cache, and logs)
