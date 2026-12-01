# SOUL KNIGHT AI BOT — Android starter 0.1.0

這是 Android 原生 App 起始專案，目標為手機獨立運作（無需電腦常駐）。

## 不使用 Android Studio：透過 GitHub 雲端編譯 APK

1. 在 GitHub 建立一個新的 Repository（可設為 Private）。
2. 將本 ZIP 解壓縮，把資料夾內所有檔案與 `.github` 資料夾一起上傳到 Repository 根目錄。
   - 注意：GitHub 網頁上傳時，請確認 `.github/workflows/build-apk.yml` 也有上傳。
3. 開啟 Repository 的 **Actions** 頁面。
4. 選擇 **Build Android APK**，按 **Run workflow**（若 push 到 main 也會自動執行）。
5. 等待工作流程完成，打開成功的執行紀錄，在 **Artifacts** 下載 `SoulKnightAIBot-debug-APK`。
6. 解壓縮 Artifact，取得 `app-debug.apk`，傳到 Android 16 手機安裝。
7. 手機可能會要求允許該來源安裝 App；只對自己信任且確認來源的 APK 開啟此權限。

## 已建立
- Android 16 / API 36 專案設定
- MediaProjection 使用者授權流程與前景服務骨架
- AccessibilityService 註冊與手勢能力宣告
- 基本控制首頁
- GitHub Actions 雲端 APK 編譯流程

## 尚未實作
- ImageReader 畫面影格擷取與縮放
- OpenCV / TensorFlow Lite 模型
- 元氣騎士畫面分類與狀態機
- 使用者確認後的操作策略、暫停與停止控制
- 自動戰鬥、刷資源或闖關邏輯

## 本機建置需求（選用）
- JDK 17
- Gradle 8.11.1
- Android SDK Platform 36
- Android Build Tools 36.0.0

## Android 權限提醒
螢幕擷取必須由使用者逐次同意，並在系統通知中顯示前景服務。Accessibility 權限需由使用者到系統設定手動開啟。請只在自己有權操作的遊戲環境使用，並遵守遊戲規則；不要用於繞過反作弊、付費限制或其他安全機制。
