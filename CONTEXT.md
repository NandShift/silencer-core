# Silencer Core - Project Context

## Project Overview
**Silencer Core** is a specialized Windows utility (Windows 10+ required) developed by **NandShift** to optimize system privacy and resource usage. It identifies and manages background processes, blocks telemetry, and enforces system rules via registry and memory manipulations.

The project is a hybrid application combining high-level Java logic with low-level C native components for direct Windows API interaction.

## Core Technologies
- **Runtime:** Java 25 (utilizing Foreign Function & Memory API for native interop)
- **UI Framework:** JavaFX with [AtlantaFX](https://github.com/mkpaz/atlantafx) (Windows 11 Fluent theme) and [Ikonli](https://github.com/kordamp/ikonli) (Fluent icons)
- **Native Component:** C (compiled with MSVC NMake)
- **Build System:** Gradle (Modular Java/JPMS)
- **JSON Serialization:** Moshi
- **Logging:** SLF4J + Logback
- **Testing:** JUnit 5, Mockito, AssertJ

## Architecture & Structure
The application follows a modular architecture (`com.nandshift.silencercore`):

- **Entry Point:** `com.nandshift.silencercore.SilencerCore`
    - Manages OS compatibility checks (min build 10240).
    - Ensures single-instance execution via a Windows Mutex.
    - Handles AUMID registration for Windows integration.
- **Core Logic (`com.nandshift.silencercore.core`):**
    - `ProcessManager`: Orchestrates process monitoring and control, including persisting reclaimed RAM state.
    - `RuleEngine`: Evaluates and applies process/registry rules dynamically based on definition files.
    - `TelemetryBlocker`: Specific logic for identifying and neutralizing telemetry services.
    - `SystemState`: Manages application-wide state (admin privileges, license status).
- **OS Abstraction (`com.nandshift.silencercore.core.os`):**
    - `SystemController`: Defines the interface for all native OS interactions.
    - `WindowsSystemController` & `MockSystemController`: Provides real and mock implementations, resolved via `SystemControllerLocator` for safe UI/logic testing.
- **Helpers & Models (`com.nandshift.silencercore.helper`, `.models`):**
    - Contains shared utilities (`MiscHelper`, `ProcessHelper`), standard JSON DTOs, and runtime process models.
- **Native Interop (`com.nandshift.silencercore.nativeapi.win32`):**
    - Java bindings using the FFM API (`NativeLoader`) for standard Windows DLLs (`Kernel32`, `Advapi32`, `Ntdll`, etc.) and the custom `sp_native.dll`.
- **Native Source (`app/src/main/c`):**
    - `sp_native.c`: Performance-critical process enumeration and thread state analysis using `NtQuerySystemInformation`.
- **UI (`com.nandshift.silencercore.ui`):**
    - JavaFX FXML-based controllers and views.
    - **Background Services**: Uses `ScheduledService` (`CheckForUpdateService`, `DashboardRefreshService`) for non-blocking I/O and metrics polling.
    - **System Tray**: Hybrid integration using native FFM calls for the tray icon/messages paired with a JavaFX ContextMenu (`WindowsSystemTray`).

## Building and Running

### Prerequisites
- **JDK 25**
- **Visual Studio Build Tools (MSVC):** `nmake` must be in the `PATH` (typically run from "x64 Native Tools Command Prompt").

### Key Commands
- **Build everything (This needs MSVC.):**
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
- **Package for distribution (MSI). Needs Wix Toolset.:**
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
- Any execution (run/test) must include the JVM flag: `--enable-native-access=com.nandshift.silencercore`.

### Modularity (JPMS)
- All source code is within the `com.nandshift.silencercore` module.
- FXML controllers must be `open` to `javafx.fxml`.
- JSON DTOs must be `open` to `com.squareup.moshi`.

### Testing Strategy
- Unit tests are located in `app/src/test`.
- Tests run on the **classpath** (not module-path) to ensure compatibility with Mockito's byte-buddy agent.
- FFM access is enabled for tests via `--enable-native-access=ALL-UNNAMED`.
- Comprehensive coverage is achieved using **Mockito's `mockStatic`** for singleton services and static native API wrappers.
- Complex native dependencies can be bypassed during testing using `MockSystemController` and by safely mocking `Kernel32`/`Shell32` methods handling native structs and pointers.

### Windows Integration
- The app uses a Windows Mutex named `Nandshift_SilencerCore_Instance_Mutex`.
- Application User Model ID (AUMID): `Com.NandShift.SilencerCore`.
