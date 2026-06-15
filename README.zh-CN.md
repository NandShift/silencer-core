<div align="center">

# NandShift Silencer Core ⚙️

![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)
![Platform](https://img.shields.io/badge/platform-Windows_10%20%7C%2011-lightgrey.svg)
![Java](https://img.shields.io/badge/Java-25_FFM-orange.svg)
![License](https://img.shields.io/badge/license-Proprietary-red.svg)

[English](README.md) | [简体中文](README.zh-CN.md) | [日本語](README.ja.md)

</div>

**Silencer Core** 是一款在 Java 生态系统中开发的轻量级、底层 Windows 资源优化工具。它通过利用原生线程挂起技术安全地暂停非必要的后台进程，并可选择强制执行系统级别的遥测拦截策略，从而最大限度地减少后台资源争用。

与强制终止目标应用程序（这可能导致状态损坏和数据丢失）不同，Silencer Core 在内存中挂起线程，将其活动 CPU 利用率降至 `0.0%`，同时保留其确切的运行状态，以便在它们返回前台时无缝恢复。

<p align="center">
  <img src="assets/dashboard_zh-CN.png" alt="NandShift Silencer Core Main Dashboard" width="600" />
</p>

## 💻 系统要求

* **操作系统：** Windows 10 或 Windows 11 (Build 10240+) (64位)。
* **权限：** 需要**系统管理员权限**（以管理员身份运行），才能成功与底层操作系统内核交互、更改本地注册表策略以及操作进程内存。
* **环境:** 必须有处于活动状态的桌面用户会话才能使用系统托盘界面。

## 🔆 安装

Windows 安装程序 (.msi) 可在 [最新发布页面](https://github.com/NandShift/SilencerCore/releases/latest) 获取。
更多详细信息，请参阅 [入门指南](https://silencerpro.dev/docs/getting-started)。

## ✨ 核心功能

* **智能进程挂起：** 当自定义目标应用程序转入后台时安全地将其暂停，以回收 CPU 和 I/O 周期。
* **强制拦截操作系统遥测：** 在 Windows 注册表中强制执行本地组策略覆盖，彻底禁用操作系统的诊断报告收集。
* **强大的安全网：** 多层防御引擎，主动阻止挂起核心 Windows 子系统、关键 UI 组件和安全服务。

## 🛠️ 技术栈与架构

Silencer Core 采用模块化的 Java 平台模块系统 (JPMS) 架构，利用现代的外部函数和内存 (FFM) API 直接与底层 Windows API 进行交互，且没有 JNI 或 JNA 历史遗留的性能开销。

* **语言运行时：** Java 25 (开启 `--enable-native-access`)
* **构建系统：** Gradle (利用 `org.beryx.jlink` 插件生成自定义运行时环境)
* **UI 架构：** JavaFX 搭配 [AtlantaFX](https://github.com/mkpaz/atlantafx) 主题库与 [Ikonli](https://github.com/kordamp/ikonli) 图标集。
* **原生互操作层：** 通过 FFM 内存段映射，直接对 `Kernel32`、`User32`、`Advapi32` 和 `Shell32` 架构进行向下调用 (downcalls)。
* **自定义驱动程序扩展：** 配合使用 MSVC 工具链编译的自定义 C 语言组件 (`sp_native.dll`)，以管理直接进程查询。
* **数据序列化：** 基于 Moshi 驱动的反射式 JSON 映射。
* **日志系统：** 覆盖在滚动及容量限制 Logback 策略之上的 SLF4J 抽象层。

## 🛡️ 评估层级

为确保该工具不会引发系统不稳定或蓝屏死机 (BSOD)，在执行 `NtSuspendProcess` 调用前，评估循环将通过严格的验证网关序列：

1. **操作系统核心检查：** 引用云同步的结构化 JSON 定义，按构建版本隔离关键系统组件。
2. **Session 0 隔离：** 评估进程执行上下文，以保护系统级后台硬件驱动程序和服务。
3. **自我保护：** 包含结构性限制，防止应用程序将自身的进程树或父进程处理程序作为挂起目标。
4. **`IsProcessCritical` 网关：** 调用原生内核级检查，在操作线程前验证目标是否具备绝对的系统终止边界。

## ⚠️ 已知行为与边缘情况
由于 Silencer Core 直接与 Windows 内核交互以冻结进程线程，挂起某些第三方应用程序将引发预期的 Windows 操作系统超时行为。

* **文件资源管理器延迟：** 如果您选择挂起云存储应用程序（如 Google Drive、OneDrive 或 iCloud），随后尝试打开 Windows 资源管理器或回收站，**该文件夹将无响应，直到 Windows 操作系统对底层的 COM 请求超时**。这属于正常的 Windows 行为，因为 `explorer.exe` 正在等待被挂起的云同步扩展进行回复。要立即浏览文件，只需恢复您的云存储进程即可。
* **键盘与鼠标卡顿：** 挂起外设输入驱动程序或 GPU 调整工具（如 Razer Synapse、ASUS GPU Tweak、Logitech G Hub）可能会导致暂时但严重的输入卡顿。这是因为这些应用程序注册了全局 Windows 钩子 (Global Windows Hooks)。当您挂起它们时，Windows 必须等待超时并强制切断这些钩子，然后才能将流畅的控制权交还给操作系统。

## 📦 编译与设置

关于前提条件、通过 MSVC NMake 的原生编译环境要求、JPMS 架构开关，以及通过 `jpackage` 生成分发包的详细说明，已在代码库的 [CONTEXT.md](CONTEXT.md) 文件中完整记录。

## ⚠️ 免责声明与保修

Silencer Core 直接与原生操作系统子系统交互，以操作进程内存线程和更改本地注册表策略。

* **无性能保证：** 由于 Windows 操作系统内核对线程调度和进程权限拥有绝对控制权，因此我们不提供明示或暗示的保证，确保该工具在所有运行时条件下都能成功挂起每一个后台进程。
* **风险自负：** 挂起应用程序线程有时可能导致第三方软件中出现意外行为、状态不同步或超时。对于使用本软件而导致的系统不稳定、应用程序崩溃或数据丢失，开发者概不负责。

请参阅我们官方在线的最终用户许可协议 (EULA)，了解有关使用和分发的完整法律参数。

## 📄 许可证

请参阅本代码库根目录下的 [EULA.md](EULA.md) 文件，以获取完整的专有许可条款、使用条件及限制说明。