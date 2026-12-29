# Android 俄羅斯方塊 闖關版 (AndroidTetris)

這是一款專為 Android 手機設計的原生 Kotlin 俄羅斯方塊闖關遊戲，支援**觸控面板手勢 + 螢幕虛擬按鍵**雙模式操作、**10 個漸進難度預設關卡**、**依難度動態擴充新關卡**，以及**內建即時合成音效引擎**（包含截然不同的闖關成功勝利號角與闖關失敗音效）。

---

## 核心特色

1. **10 個初始漸進關卡（`assets/levels.json`）**
   - **LV 1–3（簡單 EASY）**：慢速上手 → 逐步加入 1～2 層底部障礙方塊。
   - **LV 4–6（普通 NORMAL）**：導入倒數限時、定時底部抬升垃圾行與高牆障礙。
   - **LV 7–8（困難 HARD）**：高速下落、垃圾行壓迫，以及關閉落點虛影（盲降試煉）。
   - **LV 9–10（專家 EXPERT / 大師 MASTER）**：多層障礙 + 持續垃圾行抬升 + 限時 + 無落點虛影的終極考驗。

2. **依難易度輕鬆擴充新關卡**
   - **方式 A（在 App 內即時新增）**：在主畫面點擊 **「＋ 依難度新增關卡」**，選擇難度（`簡單 / 普通 / 困難 / 專家 / 大師`）並可自訂名稱，系統會透過 `LevelGenerator` 自動推算速度、目標行數、初始障礙、垃圾行間隔與限時參數，並永久儲存於手機（長按自訂關卡可刪除）。
   - **方式 B（編輯設定檔擴充內建關卡）**：直接編輯 `app/src/main/assets/levels.json`，在 `levels` 陣列中新增 JSON 物件即可擴充預設關卡。

3. **完整 Touch Panel 觸控體驗（雙模式並行）**
   - **面板直接觸控手勢**（`TetrisBoardView`）：
     - **左右滑動**：平滑逐格移動方塊
     - **單擊畫面**：順時針旋轉方塊（支援 SRS 踢牆修正）
     - **向下拖曳**：加速緩降（Soft Drop）
     - **快速向下揮動**：瞬間直落到底（Hard Drop）
     - **向上滑動**：暫存／交換方塊（Hold）
   - **螢幕底部虛擬觸控按鈕**（支援長按連發 DAS/ARR，可點擊上方 `🎮` 隨時隱藏或顯示）：
     - `◀` 左移、`▼` 緩降、`▶` 右移、`⬇` 直落、`↻` 旋轉，以及點擊右側「暫存」卡片進行 Hold。

4. **闖關成功與失敗專屬音效（`SoundEngine.kt`）**
   - 使用 Android 原生 `AudioTrack` 即時合成 16-bit PCM 波形，**不依賴任何外部 mp3/wav 檔案**，離線即可運作：
     - **闖關成功（`playLevelClear()`）**：明亮上行大調凱旋號角與和弦尾音。
     - **闖關失敗（`playGameOver()`）**：明顯下行半音與滑音墜落的經典失敗旋律。
     - 同時內建移動、旋轉、暫存、硬降落、消除 1～4 行（含 Tetris 特別音效）與垃圾行警告音效，並搭配觸覺震動回饋。

---

## 方法一：免裝 Android Studio，透過 GitHub Actions 雲端自動打包 APK（推薦）

本專案已內建 `.github/workflows/build-apk.yml`，可直接在 GitHub 免費雲端主機編譯並下載 `.apk`：

1. 登入 [GitHub](https://github.com) 並點右上角 **＋ → New repository** 建立新專案（例如命名為 `AndroidTetris`，Public 或 Private 皆可）。
2. 將 `AndroidTetris` 資料夾內的**所有檔案與資料夾**（包含 `.github`、`app`、`gradle`、`build.gradle.kts`、`settings.gradle.kts`、`gradle.properties`）上傳到該 Repository：
   - 可在 GitHub 網頁點 **uploading an existing file** 直接拖曳資料夾內容並按 **Commit changes**（請確認 `.github/workflows/build-apk.yml` 有一起上傳）；或使用 GitHub Desktop / Git 推送。
3. 上傳完成後，切到 Repository 上方的 **Actions** 分頁，您會看到 **Build Android APK** 自動開始執行（約 2～4 分鐘）。
4. 執行成功顯示綠色勾勾 ✅ 後，點進該次執行紀錄，拉到最下方 **Artifacts** 區塊，下載 **AndroidTetris-APK**（解壓縮後即為 `app-debug.apk`）。
5. 將 `app-debug.apk` 傳到 Android 手機（透過 USB、雲端硬碟或 LINE/Email），點擊安裝（若系統提示「安裝未知應用程式」，允許一次即可開始遊玩）。

---

## 方法二：在 Android Studio 本機編譯並安裝到手機

1. 開啟 **Android Studio**（建議 Ladybug 2024.2 或更新版本）。
2. 點選 **Open**，選擇本專案目錄 `AndroidTetris`。
3. 等待 Gradle 自動同步（若本機尚無 Gradle Wrapper JAR，Android Studio 會自動使用內建 Gradle 8.9 同步專案）。
4. 將 Android 手機開啟「開發人員選項 → USB 偵錯」並連接電腦（或啟動 Android Emulator，Android 8.0 / API 26 以上）。
5. 點擊工具列綠色 **Run ▶** 按鈕，即可直接編譯並安裝到手機遊玩。
6. 若要打包成 APK 檔：於選單選擇 **Build → Build Bundle(s) / APK(s) → Build APK(s)**。

---

## 專案結構

```text
app/src/main/
├── AndroidManifest.xml
├── assets/
│   └── levels.json                     # 10 個初始關卡設定檔（可直接擴充）
├── java/com/example/tetris/
│   ├── model/
│   │   ├── Difficulty.kt               # 5 階難度參數定義
│   │   ├── LevelConfig.kt              # 關卡資料模型與 JSON 序列化
│   │   ├── Tetromino.kt                # 7 種標準方塊與 SRS 踢牆表
│   │   └── GameState.kt                # 遊戲狀態與失敗原因
│   ├── level/
│   │   ├── LevelGenerator.kt           # 依難度動態產生新關卡
│   │   └── LevelRepository.kt          # 載入內建/自訂關卡與星級進度
│   ├── engine/
│   │   └── TetrisEngine.kt             # 核心遊戲引擎（7-bag、障礙、垃圾行、限時、計分）
│   ├── audio/
│   │   └── SoundEngine.kt              # AudioTrack 即時合成音效（成功/失敗/操作）
│   └── ui/
│       ├── LevelSelectActivity.kt      # 關卡選擇與新增關卡介面
│       ├── LevelAdapter.kt             # 關卡卡片列表 Adapter
│       ├── GameActivity.kt             # 遊戲主畫面與結算對話框
│       ├── TetrisBoardView.kt          # 棋盤繪製與觸控手勢處理
│       ├── MiniPieceView.kt            # Next / Hold 方塊預覽元件
│       └── RepeatTouchListener.kt      # 觸控按鍵長按連發處理
└── res/                                # 版面、顏色、圖示與主題資源
```
