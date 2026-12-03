<div align="center">

# NandShift Silencer Core ⚙️

![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)
![Platform](https://img.shields.io/badge/platform-Windows_10%20%7C%2011-lightgrey.svg)
![Java](https://img.shields.io/badge/Java-25_FFM-orange.svg)
![License](https://img.shields.io/badge/license-Proprietary-red.svg)

[English](README.md) | [简体中文](README.zh-CN.md) | [日本語](README.ja.md)

**告别永无止境的进程查杀。原生冻结占用资源的后台应用，彻底拦截 Windows 遥测。**

</div>

**Silencer Core** 是一款基于 Java 25 FFM 构建的轻量级 Windows 实用工具。它利用原生内核线程挂起技术（`NtSuspendProcess` / `NtResumeProcess`）安全暂停非必要的后台进程，并强制执行系统级遥测拦截。

强制终止应用程序会导致状态损坏、数据丢失，且操作系统通常会立即重启它们。与此不同，Silencer Core 将进程线程直接冻结在内存中，将其活动 CPU 利用率降至 `0.0%`，同时完整保留其确切的运行状态。

> **需要全自动的上下文感知静音（自动游戏模式）？** 
> 欢迎了解商业版 **[Silencer Pro](https://silencerpro.dev/purchase)**。

<p align="center">
  <img src="assets/dashboard_zh-CN.png" alt="NandShift Silencer Core Main Dashboard" width="600" />
</p>

## 💻 系统要求

* **操作系统：** Windows 10 或 Windows 11（Build 10240 及以上版本，64 位 / x64）。
* **权限：** 需要**系统管理员权限**（以管理员身份运行），才能启用 `SeDebugPrivilege`、与底层 Windows 内核交互、修改本地注册表策略以及管理 Windows 计划任务。
* **环境：** 需要处于活动状态的交互式桌面用户会话，才能使用系统托盘和仪表板界面。

## 🔆 安装与文档

* **下载安装程序 (`.msi`)：** 可在 [Silencer Core 官方下载页面](https://silencerpro.dev/core) 或 [GitHub Releases 页面](https://github.com/NandShift/silencer-core/releases/latest) 获取。
* **安全验证 (`v1.0.0` `.msi`)：** 可查看公开的 [VirusTotal 扫描报告](https://www.virustotal.com/gui/file/b0289fad55ba51e9c92bef457f9e43358a21cfd91e22a78cb94ab2c6cde9e19d)（SHA-256：`b0289fad55ba51e9c92bef457f9e43358a21cfd91e22a78cb94ab2c6cde9e19d`）。
* **在线文档：** 请参阅 [入门指南 (Getting Started)](https://silencerpro.dev/docs/core/getting-started) 与 [常见问题解答 (FAQ)](https://silencerpro.dev/faq) 获取详细的安装说明与使用示例。

## ✨ 核心功能

* **按需与批量进程挂起：** 支持单独暂停后台进程，或使用“**静音目标 (Silence Targets)**”与“**全部恢复 (Resume All)**”批量管理自定义目标列表中的应用程序，回收 CPU 和 I/O 周期。
* **强制拦截操作系统遥测：** 通过在 Windows 注册表中写入本地组策略（`DWORD`）覆盖项，并结合原生 COM 接口禁用遥测相关的 Windows 计划任务，彻底阻断系统诊断数据上报（无需重启系统，且随时可无损还原）。
* **自定义与继承安全列表保护：** 保护安全列表中的关键应用（`CUSTOM_SAFE`、`TELEMETRY_SAFE`），并对由安全列表父进程派生的子进程自动提供**继承保护**（`INHERITED_SAFE`）。
* **加密云端规则同步：** 启动时直接加载绑定机器指纹的加密本地规则，零网络阻塞；后台定期同步按 Windows 版本号过滤的安全规则定义，并支持运行时热切换。
* **状态持久化与生命周期安全清理：** 跨重启持久化记录已挂起的受管进程与内存基线（`state.json`），支持配置程序退出与 Windows 关机时的进程处理行为，并在卸载或升级时自动恢复被冻结的进程（`--uninstall-cleanup`）。
* **多语言 Fluent 界面：** 采用无边框 Windows 11 Fluent 设计风格，英语 (`EN`)／日语 (`JA`)／简体中文 (`ZH`) 多语言切换。

## 🛠️ 技术栈与架构

Silencer Core 采用模块化的 Java 平台模块系统 (JPMS) 架构（`com.nandshift.silencercore`），利用 Java 25 的外部函数和内存 (FFM) API 直接调用底层 Windows API，彻底消除了传统 JNI 或 JNA 的性能开销。

* **语言运行时：** Java 25（启用 `--enable-native-access=com.nandshift.silencercore,javafx.graphics`）。
* **构建与打包系统：** Gradle 配合 `org.beryx.jlink` (`4.0.0`) 生成自定义运行时镜像，并通过 `jpackage` + WiX Toolset 构建 `.msi` 安装包。
* **UI 架构：** JavaFX (`25.0.3`) 搭配 [AtlantaFX](https://github.com/mkpaz/atlantafx) (`2.1.0`) 主题库、[Ikonli](https://github.com/kordamp/ikonli) (`12.4.0`, Fluent UI 图标包)，以及基于独立原生 Win32 消息循环线程的系统托盘实现（支持 `Shell_NotifyIconW` 与 Explorer 重启后的 `TaskbarCreated` 自动恢复）。
* **原生互操作层 (FFM)：** 通过 FFM 内存段与结构体映射，直接对 `Ntdll`、`Kernel32`、`Advapi32`、`User32`、`Shell32`、`Gdi32` 和 `Version` 执行向下调用 (downcalls)。
* **原生 C 扩展组件 (`sp_native.dll`)：** 使用 MSVC NMake 编译的自定义 C 动态库（`sp_native.c`、`sp_task.c`，链接 `ntdll`、`advapi32`、`ole32`、`oleaut32`、`taskschd`），负责 `NtQuerySystemInformation` 高速进程枚举、`NtQueryInformationThread` 线程挂起计数深度验证、`SeDebugPrivilege` 权限提升，以及无控制台弹窗的原生 COM `ITaskService` 计划任务管理。
* **数据序列化与日志系统：** 基于 Moshi (`1.15.2`) 的 JSON 序列化；基于 SLF4J (`2.0.20`) 与带容量上限滚动策略的 Logback (`1.6.6`) 日志系统。

## 🛡️ 评估层级（安全网关）

为确保工具不会引发系统不稳定或蓝屏死机 (BSOD)，在调用 `NtSuspendProcess` 之前，每个进程都必须依次通过以下严格的验证网关：

1. **操作系统核心与 VBS 零线程隔离 (`CRITICAL`)：** 依据云端同步并按系统构建版本过滤的结构化规则定义，锁定关键 Windows 内核／系统组件以及基于虚拟化的安全性 (VBS) 零线程进程（如 `Secure System`、`Registry`、`Memory Compression`）。
2. **Session 0 与服务子进程隔离 (`FIXED_SAFE`)：** 自动保护 `Session 0` 系统服务及其派生的 `Session 1` 辅助子进程（如显卡与声卡托盘程序），同时明确排除已知的遥测进程，确保遥测进程仍可被管控。
3. **自我与启动器保护 (`FIXED_SAFE`)：** 严格阻止应用程序将自身的 PID 或其父启动器进程作为挂起目标。
4. **用户安全列表与父子继承保护 (`CUSTOM_SAFE` / `INHERITED_SAFE`)：** 阻止挂起用户安全列表中的任何可执行文件，以及由 `CUSTOM_SAFE` 父进程派生的所有子进程。
5. **`IsProcessCritical` 内核网关与特赦恢复 (`Amnesty`)：** 在操作线程前调用内核级 `IsProcessCritical` 检查验证系统终止边界；若动态规则热更新将某个已冻结进程重新归类为 `CRITICAL` 或 `FIXED_SAFE`，特赦恢复机制（Amnesty）会立即自动将其唤醒。

## ⚠️ 已知行为与边缘情况

由于 Silencer Core 直接与 Windows 内核交互以冻结进程线程，挂起某些第三方应用程序将触发预期的 Windows 操作系统超时机制：

* **文件资源管理器延迟：** 如果您选择挂起云存储应用程序（如 Google Drive、OneDrive 或 iCloud），随后尝试打开 Windows 文件资源管理器或回收站，**窗口可能会暂时无响应，直到 Windows 操作系统对底层的外壳扩展／COM 请求超时**。这属于正常的 Windows 行为，因为 `explorer.exe` 正在等待被挂起的云同步扩展返回响应。如需立即浏览文件，只需恢复您的云存储进程即可。
* **键盘与鼠标卡顿：** 挂起外设输入驱动、录屏覆盖层或显卡调校工具（如 Razer Synapse、ASUS GPU Tweak、Logitech G Hub）可能会导致暂时但明显的输入卡顿。这是因为此类程序注册了全局 Windows 钩子（`SetWindowsHookEx`）；当其线程被挂起时，Windows 必须等待底层钩子超时并强制绕过该钩子后才能恢复流畅输入。请将此类外设工具添加到**安全列表 (Safe List)** 中。

## 📦 编译与设置

关于构建前提条件（JDK 25、MSVC Build Tools `nmake`、WiX Toolset）、原生 C 代码编译、JPMS 模块参数、单元测试（`JUnit 5`、`Mockito`、`AssertJ` 及 `-Dcontroller=mock`）以及通过 `jpackage` 生成 `.msi` 安装包的详细说明，均完整记录在代码库的 [CONTEXT.md](CONTEXT.md) 文件中。

## ⚠️ 免责声明与保修

Silencer Core 直接与原生 Windows 内核子系统交互，以操作进程内存线程、修改本地注册表策略并控制计划任务。

* **无性能保证：** 由于 Windows 操作系统内核对线程调度和进程保护级别（如 PPL / Protected Process Light）拥有绝对控制权，我们不作任何明示或暗示的保证，以确保本工具在所有运行环境下都能成功挂起每一个后台进程。
* **风险自负：** 挂起应用程序线程有时可能导致第三方软件出现意外行为、状态不同步或超时。对于因使用本软件而导致的系统不稳定、应用程序崩溃或数据丢失，开发者（NandShift）概不承担任何责任。

## 📄 许可证

Silencer Core 采用专有源码可用（Source-Available）许可模式，仅供个人非商业使用与安全审计。请参阅本代码库根目录下的 [EULA.md](EULA.md) 文件或访问 [官方在线最终用户许可协议 (EULA)](https://nandshift.com/legal/eula/silencer-core)，了解完整的许可条款、使用条件及限制说明。