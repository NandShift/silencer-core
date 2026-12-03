<div align="center">

# NandShift Silencer Core ⚙️

![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)
![Platform](https://img.shields.io/badge/platform-Windows_10%20%7C%2011-lightgrey.svg)
![Java](https://img.shields.io/badge/Java-25_FFM-orange.svg)
![License](https://img.shields.io/badge/license-Proprietary-red.svg)

[English](README.md) | [简体中文](README.zh-CN.md) | [日本語](README.ja.md)

**タスクキルのもぐらたたきはもう終わり。重いバックグラウンドアプリを凍結し、Windows テレメトリをネイティブにブロックします。**

</div>

**Silencer Core** は、Java 25 FFM を基盤として構築された軽量な Windows ユーティリティです。ネイティブカーネルのスレッドサスペンド技術（`NtSuspendProcess` / `NtResumeProcess`）を用いて不要なバックグラウンドプロセスを一時停止（凍結）し、OS レベルのテレメトリブロックを適用します。

状態の破損や未保存データの損失を引き起こし、すぐに OS によって再起動されてしまう「プロセスの強制終了」とは異なり、Silencer Core はメモリ上のスレッドを直接凍結します。対象アプリのアクティブな CPU 使用率を `0.0%` に抑えつつ、元の動作状態を正確に保持します。

> **コンテキスト認識による自動静音化（オートゲームモード）が必要ですか？** 
> 商用版の **[Silencer Pro](https://silencerpro.dev/purchase)** をチェックしてください。

<p align="center">
  <img src="assets/dashboard_ja.png" alt="NandShift Silencer Core Main Dashboard" width="600" />
</p>

## 💻 システム要件

* **OS:** Windows 10 または Windows 11 (Build 10240 以降、64-bit / x64)。
* **権限:** `SeDebugPrivilege` の有効化、ネイティブ Windows カーネルとの対話、ローカルレジストリポリシーの変更、および Windows タスクスケジューラの制御を行うため、**システム管理者権限**（管理者として実行）が必要です。
* **環境:** システムトレイおよびダッシュボード UI を利用するには、アクティブな対話型デスクトップユーザーセッションが必要です。

## 🔆 インストールとドキュメント

* **インストーラー (`.msi`) のダウンロード:** [Silencer Core 公式ダウンロードページ](https://silencerpro.dev/core) または [GitHub Releases ページ](https://github.com/NandShift/silencer-core/releases/latest) から入手できます。
* **セキュリティ検証 (`v1.0.0` `.msi`):** 公開されている [VirusTotal スキャンレポート](https://www.virustotal.com/gui/file/b0289fad55ba51e9c92bef457f9e43358a21cfd91e22a78cb94ab2c6cde9e19d) を確認できます（SHA-256: `b0289fad55ba51e9c92bef457f9e43358a21cfd91e22a78cb94ab2c6cde9e19d`）。
* **ドキュメント:** セットアップ手順や具体的な活用例については、[はじめに (Getting Started)](https://silencerpro.dev/docs/core/getting-started) および [よくある質問 (FAQ)](https://silencerpro.dev/faq) を参照してください。

## ✨ コア機能

* **オンデマンド＆一括プロセスサスペンド:** 個別のバックグラウンドプロセスを一時停止できるほか、「**ターゲットを静音化 (Silence Targets)**」および「**すべて再開 (Resume All)**」を使用してターゲットリスト内のプロセスを一括制御し、CPU や I/O サイクルを解放します。
* **OS テレメトリの強制ブロック:** Windows レジストリ内のローカルグループポリシー（`DWORD`）のオーバーライドと、ネイティブ COM を介したテレメトリ関連 Windows スケジュールタスクの無効化を同時に行い、OS の診断データ送信を遮断します（再起動不要・いつでも元の状態に復元可能）。
* **カスタム＆継承セーフリスト保護:** 重要なアプリケーションをセーフリスト（`CUSTOM_SAFE`、`TELEMETRY_SAFE`）で保護するだけでなく、セーフリスト内の親プロセスから起動された子プロセスも自動的に継承保護（`INHERITED_SAFE`）します。
* **暗号化クラウドルール同期:** 起動時にネットワーク I/O でブロックすることなくマシン固有鍵で暗号化されたローカルルールを読み込み、バックグラウンドで Windows ビルド番号に応じた最新の安全性定義を同期・ホットスワップします。
* **状態の永続化と安全なライフサイクル管理:** サスペンドした所有プロセスと RAM ベースラインを `state.json` に永続化し、アプリ終了時・Windows シャットダウン時の動作設定や、アンインストール・アップグレード時の自動再開クリーンアップ（`--uninstall-cleanup`）を安全に実行します。
* **多言語対応 Fluent UI:** 英語 (`EN`)・日本語 (`JA`)・簡体字中国語 (`ZH`) の切り替えに対応した Windows 11 Fluent デザイン UI を備えています。

## 🛠️ テックスタックとアーキテクチャ

Silencer Core は、モジュール化された Java Platform Module System (JPMS) アプリケーション（`com.nandshift.silencercore`）として設計されています。Java 25 の Foreign Function & Memory (FFM) API を活用し、JNI や JNA のオーバーヘッドなしに低レベルの Windows API と直接対話します。

* **言語ランタイム:** Java 25 (`--enable-native-access=com.nandshift.silencercore,javafx.graphics`)。
* **ビルド＆パッケージング:** Gradle および `org.beryx.jlink` (`4.0.0`) によるカスタムランタイムイメージ生成、`jpackage` + WiX Toolset による `.msi` インストーラーパッケージング。
* **UI フレームワーク:** JavaFX (`25.0.3`)、[AtlantaFX](https://github.com/mkpaz/atlantafx) (`2.1.0`) テーマ、[Ikonli](https://github.com/kordamp/ikonli) (`12.4.0`, Fluent UI アイコン)、および専用ネイティブ Win32 メッセージループスレッドによるシステムトレイ実装（`Shell_NotifyIconW` および `TaskbarCreated` による Explorer 再起動時の自動復旧）。
* **ネイティブ相互運用層 (FFM):** `Ntdll`、`Kernel32`、`Advapi32`、`User32`、`Shell32`、`Gdi32`、`Version` への直接ダウンコールおよびネイティブメモリ構造体マッピング。
* **カスタムネイティブ拡張 (`sp_native.dll`):** MSVC NMake ツールチェーンでコンパイルされた C ライブラリ（`sp_native.c`、`sp_task.c` / リンク先: `ntdll`、`advapi32`、`ole32`、`oleaut32`、`taskschd`）。`NtQuerySystemInformation` による高速プロセス列挙、`NtQueryInformationThread` によるスレッドサスペンドカウントの深層検証、`SeDebugPrivilege` 特権昇格、およびコンソールウィンドウを出さない COM `ITaskService` タスクスケジューラ制御を担当します。
* **データシリアライゼーション＆ロギング:** Moshi (`1.15.2`) による JSON シリアライズ、および SLF4J (`2.0.20`) + サイズ上限付きローリング Logback (`1.6.6`) によるロギング。

## 🛡️ 評価階層（セーフティゲート）

システムの不安定化やブルースクリーン (BSOD) を確実に防ぐため、`NtSuspendProcess` を呼び出す前にすべてのプロセスは以下の厳格な検証ゲートを通過します。

1. **OS コアおよび VBS ゼロスレッド分離 (`CRITICAL`):** クラウド同期された OS ビルド別の構造化定義を参照し、重要な Windows カーネル／システムプロセス、および仮想化ベースのセキュリティ (VBS) ゼロスレッドプロセス（`Secure System`、`Registry`、`Memory Compression` など）を保護・隔離します。
2. **Session 0 およびサービス子プロセスの分離 (`FIXED_SAFE`):** `Session 0` のシステムサービスと、そこから派生した `Session 1` のヘルパープロセス（GPU やオーディオのトレイユーティリティなど）を自動的に保護します（ただし既知のテレメトリプロセスは除外され、制御対象として維持されます）。
3. **自己およびランチャー保護 (`FIXED_SAFE`):** アプリケーション自身の PID および親ランチャープロセスがサスペンド対象になることを防ぎます。
4. **カスタムセーフリストと親子の継承保護 (`CUSTOM_SAFE` / `INHERITED_SAFE`):** ユーザーがセーフリストに登録した実行ファイルと、`CUSTOM_SAFE` の親プロセスから生成された子プロセスのサスペンドをブロックします。
5. **`IsProcessCritical` カーネルゲートウェイとアムネスティ自動回復:** サスペンド直前に `IsProcessCritical` でカーネルレベルの重要フラグを検証します。また、定義のホットスワップによって既存の凍結プロセスが `CRITICAL` または `FIXED_SAFE` に再分類された場合、アムネスティ（恩赦）パスが自動的にプロセスを再開させます。

## ⚠️ 既知の動作とエッジケース

Silencer Core はプロセススレッドを凍結するために Windows カーネルと直接対話するため、特定のサードパーティ製アプリケーションをサスペンドすると、Windows OS の仕様に基づくタイムアウト動作が発生します。

* **エクスプローラーの応答遅延:** クラウドストレージアプリ（Google Drive、OneDrive、iCloud など）をサスペンドした状態でエクスプローラーやごみ箱を開くと、**基盤となるシェル拡張／COM リクエストが Windows によってタイムアウトされるまで、フォルダの表示が一時的にフリーズ（ハング）します。** これは `explorer.exe` がサスペンド中のクラウド同期拡張機能からの応答を待機するために起こる正常な Windows の動作です。ファイルを即座に閲覧したい場合は、クラウドストレージのプロセスを再開してください。
* **キーボードやマウスのスタッター（カクつき）:** 周辺機器の入力ユーティリティ、画面録画オーバーレイ、または GPU チューニングツール（Razer Synapse、ASUS GPU Tweak、Logitech G Hub など）をサスペンドすると、一時的に激しい入力のカクつきが発生する場合があります。これらのアプリケーションは「グローバル Windows フック（`SetWindowsHookEx`）」を登録しており、スレッドが凍結されると Windows がフックのタイムアウトを待ってからバイパスするためです。これらの常駐ユーティリティは**セーフリスト (Safe List)** に追加してください。

## 📦 コンパイルとセットアップ

前提条件（JDK 25、MSVC Build Tools `nmake`、WiX Toolset）、ネイティブライブラリのコンパイル手順、JPMS モジュール設定、ユニットテスト（`JUnit 5`、`Mockito`、`AssertJ`、`-Dcontroller=mock`）、および `jpackage` による `.msi` インストーラー生成手順の詳細については、リポジトリ内の [CONTEXT.md](CONTEXT.md) を参照してください。

## ⚠️ 免責事項と保証

Silencer Core は、ネイティブの Windows カーネルサブシステムと直接対話してプロセスメモリスレッドを操作し、ローカルレジストリポリシーおよびスケジュールタスクを変更します。

* **動作の無保証:** Windows OS カーネルはスレッドのスケジューリングやプロセス保護レベル（PPL / Protected Process Light など）に対して絶対的な権限を持っているため、あらゆる実行環境においてすべてのバックグラウンドプロセスをサスペンドできるという明示的または黙示的な保証はありません。
* **自己責任での使用:** アプリケーションスレッドのサスペンドは、サードパーティ製ソフトウェアにおいて予期せぬ動作、非同期化、またはタイムアウトを引き起こす場合があります。開発者（NandShift）は、本ソフトウェアの使用に起因するシステムの不安定化、アプリケーションのクラッシュ、またはデータの損失に対して一切の責任を負いません。

## 📄 ライセンス

Silencer Core は、個人の非商用利用およびセキュリティ監査を目的としてソースコード閲覧が可能なプロプライエタリ・ソフトウェアです。完全なライセンス条項、使用条件、および制限事項については、本リポジトリのルートにある [EULA.md](EULA.md) または [公式オンライン EULA](https://nandshift.com/legal/eula/silencer-core) を参照してください。