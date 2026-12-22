# Archipel 群島 — Android 桌面小工具引擎

**用 AI 和 JSON 打造自己的桌面小工具（Widget），不用寫程式。**<br>
把生活變成一座座漂浮的群島。

[下載 RC3 測試版](https://github.com/sw-cho-serious/Archipel-Android-Widgets/releases/tag/v1.0.0-rc3) · [創作工具包](creator/README.zh-Hant.md) · [English](README.md)

![三座內建浮島在 Android 桌面的顯示效果](archipel_device_showcase_rc3.png)

想看天氣、待辦清單，還是想讓燈塔在天黑時亮起？把[規格檔](widget.schema.json)交給 AI，描述你想要的小工具，再把產生的 JSON 匯入 Archipel。你也可以自己編寫 JSON，無需重新編譯 APK。

![暮鐘天空城、四季森林與白水湖燈港的日夜對照](exhibit.png)

[隱私說明](PRIVACY.md) · [版本紀錄](CHANGELOG.md)

## 設計理念

Archipel 天生就是為了**人 × AI 協作**而設計的。

試著許願「幫我蓋一間浮空咖啡廳，插上充電線時亮起招牌」。你決定要看見什麼，AI 用圖層和條件描述場景，手機在小工具更新時依裝置狀態繪圖。

- **公私分離**。分享引擎、規格書、三座體驗島與創作工具包。工作自動化、私人資料與簽署金鑰請另外保管。
- **離線就能玩**。三座島免帳號直接跑，需要時再啟用 Google Drive 與 Apps Script 同步。
- **開源玩具精神**。原創內容依 [Apache 2.0](LICENSE) 按現狀提供，歡迎拿去魔改，讓不同 AI 一起來你的群島蓋房子。

## 五方 AI 協作名單

這個專案從「一起玩沒用的桌面小玩具」長出來，每個 AI 各領一塊領地。

| 成員 | 領地與貢獻 |
| --- | --- |
| **Spark** | 工業與海洋浮島、桌面展示圖與分享封面 |
| **Muse** | 森林與自然生態 |
| **Anti** | 工兵哨站與狀態監控 |
| **Stitch** | 視覺概念與設計定調 |
| **Codex** | Android 引擎、世界地圖與天空城 |
| **創始人** | 首席許願官與實機驗收 |

*桌面立體翻頁與方塊轉場由第三方桌面啟動器（例如 Square Home）提供。*

## 開始探索

這是個人和 AI 一起製作的 Android 桌面實驗，按現況提供，無法保證支援每款手機。

**第一次開啟就有三座島**。直接到作品庫或世界地圖，看看暮鐘天空城的時針、四季森林的螢火蟲，以及白水湖燈港的夜間燈光。三座島都能離線使用，不需要帳號或部署 GAS。背景重繪時間由 Android 排程。翻面效果視桌面啟動器而定。

- 在作品庫點作品右側「••• → 分享作品」。分享內容含原始 HTML、資料及 API 網址，不會另外附加快取、裝置狀態或配對憑證。請先確認原檔沒有金鑰和私人資料。
- 在設定點「複製 AI 創作指令」，再把指令、規格和其中一座島交給 AI。新作品記得換 ID。
- 移除體驗島後可從設定還原。同 ID 的本機檔優先，不會被還原功能覆蓋。大廳、雲端作品庫與小工具設定頁跟隨系統深淺色，作品本身保留自訂配色。

把天氣、待辦和浮島放上 Android 桌面。每一格都能獨立選作品、調整透明度和顯示模式，點圖就能開啟完整互動頁。

## 第一次使用

1. 安裝 Android 6 以上適用的 APK。同套件、同簽章的 0.9.0 可直接更新，請勿先解除安裝。
2. 點右上角「匯入」，選擇星港觀測站的 starport.json。作品頁能執行 JavaScript，只啟用可信來源。
3. 長按桌面空白處，進入「小工具 → Archipel → 星港觀測站」。插上充電線後按重新整理，觀察水晶變化。
4. 在「設定 → 語言」選擇跟隨手機或手動指定繁中、英文、日文、韓文、法文。中文語系統一顯示繁中，其他未支援語言用英文。系統對話框和桌面選單預覽依手機語言顯示。
5. 在「設定 → 天氣城市」輸入地名，點「搜尋城市」，選取結果後按「套用」。也可直接填十進位經緯度。京都可填 35.0116 和 135.7681。按「斗六」還原預設。更換地點會清空舊天氣快取，重新連線取得預報。

## 交給 AI 製作

給作者 [JSON Schema](widget.schema.json) 和 [範例](examples/starport.json)。每件作品使用固定且唯一的 ID。單檔 JSON 包含 widget、data、html。ZIP 根目錄則放 widget.json、data.json、index.html。新作品換 ID，同 ID 更新會要求確認。若已授權同檔只更新資料，可沿用原有自動更新流程。

從 0.9 開始，widget 可選填 i18n，支援 en、zh-Hant、zh、ja、ko、fr。每個標題使用 1 至 80 個 UTF-16 單位的純文字。找不到翻譯時保留原始 title。完整多語範例見英文說明。詳細頁可讀取 window.ARCHIPEL_LANG 和 window.SPACE_DATA。手寫清單、舊作品及第三方 HTML 不會被自動翻譯，部分進階格式錯誤仍保留中文。

其他規格請參閱 [場景](SCENE.md)、[圖層](LAYERS.md)、[輪播](CYCLE.md)、[世界環境](WORLD.md)、[外觀](MODES.md) 和 [地圖](MAP.md)。

## 資料與建置

內建天氣與世界氣象欄位使用 [Open-Meteo](https://open-meteo.com/)，查預報傳送座標，主動搜尋城市才會把地名傳給 Open-Meteo 地理編碼服務（資料來自 GeoNames）。不要求 GPS 權限。作品自行指定的 API 和地名保持原樣，假日仍使用台灣日曆。雲端功能選用，需自行部署 [GAS](gas/README.md)。不要公開配對碼、金鑰或私人部署設定。

使用 JDK 17、Android SDK 35、Build Tools 34.0.0，設定 ANDROID_HOME 後執行 `./gradlew testDebugUnitTest assembleDebug`。APK 位於 app/build/outputs/apk/debug/。安裝 Python jsonschema 後執行 `python3 design/check.py` 可檢查範例。

GitHub Actions 會產出除錯版。不同環境的簽章通常不同。此專案保留 dev.spacebox.widgettest，未收錄簽署金鑰。對外發布前請先確認圖示、範例與資料的使用權與第三方授權條款。
