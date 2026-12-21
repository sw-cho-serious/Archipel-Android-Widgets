# Archipel 0.8.3

套件 dev.spacebox.widgettest，versionCode 83。支援 Android 6 以上。使用本次交付的 APK 直接更新同簽章 Archipel 0.8.2，保留原有 Provider、桌面綁定、匯入作品、待辦與快取。請勿先解除安裝。widgetlab 和 widgetkit 是先前不同套件的測試版，資料不會自動合併。

## V0.8.3 雲端作品庫

雲端作品庫與配對頁沿用大廳的淺色樣式。右上角可立即同步，待確認項目仍排在前面。預覽使用已下載的作品，不執行 HTML。

## V0.8.2 Archipel 群島

App 和小工具選單統一顯示 Archipel。浮島圖示支援 Android 8 自適應遮罩和 Android 13 主題圖示。既有作品 ID、SpaceWidget 元件、雲端設定與資料格式維持相容。

## V0.8.1 選作品時看縮圖

從桌面加入或重新設定小工具時，每列左邊都會顯示預覽。場景卡沿用作品庫繪圖，數值卡顯示本機數值，清單卡以縮略清單呈現。點圖或文字都會綁定這一格。預覽不額外連網，作品格式和 GAS 維持原樣。

## V0.8 群島與本機移除

請先讀 [地圖、作品移除與還原](MAP.md)。從底部「世界」進入地圖，點作品庫的 ••• 管理已匯入的作品。無需改 GAS。此原始碼不含私人作品、帳號或簽章。自行建置的 APK 可能無法覆蓋原簽章版本。

## V0.7 世界環境

作者請讀 [WORLD.md](WORLD.md)。匯入 [星港觀測站](examples/world_beacon.json)，新增桌面格子，插電後按 ↻ 看水晶出現閃電。無需改 GAS。舊內建 Space 工具箱示範卡退出作品庫及新增清單，保留舊桌面綁定。App 名稱不變。

## V0.6.1 首頁主視覺

長按首頁天氣約半秒，或點設定 → 首頁主視覺。輕點仍開啟斗六天氣。選完按套用，設定保存在這台手機，不更動桌面 Widget、作品 JSON 或雲端。

- 指定作品可固定本機場景卡或使用內建天空城。
- 每日隨機依手機日期選擇收藏場景，有多件時避免連兩天相同。
- 收藏輪播在開啟或從背景回到大廳時換圖，靜態預覽不會定時輪播。
- 情境切換可指定雨天、白天及夜晚。斗六目前天氣文字含雨或雷時優先使用雨景。其他時間依手機時鐘，06:00 至 17:59 為白天。作品圖片使用各自的資料。
- 極簡模式隱藏圖案。沒有可用場景或收藏時，其他模式退回內建天空城。

## V0.6 浮島大廳

- 首頁使用本機時間與斗六天氣快取繪製天空城。進入首頁時，若氣象資料已超過 30 分鐘，會請求更新。點天空城開啟天氣詳情。
- 我的桌面列出已綁定的格子。點右側調整圖示可預覽外觀、套用設定或換作品。選新作品後立即綁定，原作仍留在作品庫。新增格子請長按手機桌面。
- 作品庫可搜尋標題、ID、依模板篩選與加星。收藏只存在手機。匯入使用系統檔案選擇器。
- 收件匣沿用 GAS 配對和審核。設定可管理連線、背景同步與手動匯入。此版沒有新增整機備份或還原。
- 新大廳使用 APK 本地 lobby.html。只有大廳可使用 Lobby.java 的操作介面。外部作品依舊在獨立頁面執行。桌面依舊使用原生 RemoteViews。作品格式與 GAS 不用更新。
- 測試命令為 ./gradlew assembleDebug testDebugUnitTest。若要跑 localCompatibilityFixtures，設定 SPACE_FIXTURES 指向含 baishuihu_marine.zip、dotline_daily_quote.json、dot_oxalis.json 的資料夾。這三個舊作品並未隨原始碼附上。

## V0.5 每格外觀

點桌面小工具的 ◐，或從 App 首頁的「我的桌面」選擇要修改的格子。場景卡有圖文、純文字、純場景、極簡浮字四種模式。舊作品不用改 JSON。詳見 [MODES.md](MODES.md)。

## V0.4 通用圖層

[圖層語法、範例與 AI 提示詞](LAYERS.md) · [港邊工廠](examples/spark_lamp_works.json) · [鹿眠湖](examples/muse_lake.json)

兩件作品分別匯入，無需修改 GAS。design/make.py 可重建作品，design/check.py 會使用 Python jsonschema 核對所有範例。preview/Gallery.java 使用相同圖層引擎繪製桌面端預覽，未打入 APK。

## 場景卡 scene_card

安裝 V0.6 後，匯入 [dot_oxalis_scene.json](examples/dot_oxalis_scene.json)，在桌面新增「Archipel」，選取「酢漿草天氣房」。可同時保留原本的 dot_oxalis。這次的測試版只需本機匯入，無須配對、部署或更動 Drive。若手機安裝舊版，請先更新 APK。

原生 Canvas 依星期、裝置時間和 Open-Meteo 天氣畫一張靜態圖片。點場景開完整網頁，點底部短句或 › 輪播，◐ 設定背景，↻ 要求刷新。詳見 [SCENE.md](SCENE.md) 和 [widget.schema.json](widget.schema.json)。

## 桌面輪播

點斗六天氣右欄的日期查預報，再點同一天回到即時。匯入作品可選用 cycle。詳見 [輪播說明與手機驗收](CYCLE.md)。

## 每格小工具的外觀

點桌面卡片右上角的 ◐，選作品原色或黑色，拖動背景透明度後按「套用」。半透明黑預設透明度 35%。只有底色會改變，預覽使用示意桌布。每格獨立記憶，刪除小工具時一併清除。要還原請選「作品原色」並調回 0%。無須修改作品、GAS 或重新配對。

## 第一次配對

1. 依 [GAS-API.md](GAS-API.md) 自行部署 GAS，準備正式 /exec 網址和一次性配對碼。手機只需要這兩項，不要輸入 Google 帳號或密碼。未配對時可繼續使用所有本機功能。
2. 開啟 Archipel → 收件匣 → 開始配對 → 填入網址、配對碼 → 配對並同步。想暫停輪詢可關閉背景同步，保留手動「立即同步」。同一時間只配對一個投遞站。
3. 點待確認作品，核對檔名、內部 ID、版型和外部 API。可信的作品才按啟用。新作品不會自動執行或自動佔用桌面。從桌面加入 Archipel，選擇剛啟用的作品。
4. 更新相同作品 ID 會取代本機版本。可逐件勾選「同檔案只改資料時自動更新」，預設關閉。必須是同一 Drive 檔案 ID、同一作品 ID、HTML 及解析後的 widget 設定均未改變。若 HTML 會將外部資料當作程式碼執行，請不要開啟自動更新。變更卡片、API 或網頁仍需確認。手動匯入同 ID 的本機檔案會清除該件授權。
5. 解除連線會取消作品庫排程並清除本機授權和下載暫存。已啟用的作品、綁定和作品自己的公開 API 更新排程仍保留。若要使裝置憑證失效，請同時在 GAS 端撤銷。裝置識別碼是隨機 UUID。

## 建議用 Cloud-Check.json 驗收

- 將 examples/Cloud-Check.json 放入 GAS 指定目錄。配對同步後，選「雲端報到」，勾選資料自動更新再啟用。加入桌面，預期顯示 01。這一件不需要外部天氣 API。
- 同一份檔案原地修改 data.batch 為字串「02」，data.note 改成「第二批已收到」，保留 Drive 檔案 ID、widget 和 html。按立即同步，原格應更新為 02。再修改 html 確認這次必須先審核。若另存為副本且留著原檔，會收到重複作品 ID 提示。
- 無變動再同步應只查清單。飛航模式下按同步，檢查上次清單和啟用作品仍可用。從雲端移除作品再同步，手機已安裝的版本應保留。
- 背景作品庫同步預設每 30 分鐘檢查，需有網路，可能因 Android 省電延後。每次讀清單，比對 SHA-256，只有新增、快取遺失或內容變動才下載。工作狀態顯示於雲端作品庫。它和下方的單件作品 API 刷新是兩套獨立排程。

## Android 舊功能驗收

1. 安裝後長按桌面空白處，選「小工具」→「Archipel」。同一款拖出三次，各選斗六天氣、今日待辦和 Space 工具箱。可先不開 App 測試。若選單尚未出現，記錄桌面版本並嘗試開一次 App。沒有支援重新設定功能的桌面可移除單格再加入。
2. 天氣第一次連網會從空白佔位值更新。按 ↻，觀察更新時間。確認右側四天預報，分別拉到 4×2 和 4×3 檢查裁切。桌面尺寸依 Sony 的列高與字型而異，預設 4×3。
3. 點天氣開啟內建網頁，滑動溫度曲線下的滑桿查看逐時溫度與降雨機率，向下看十天預報。台灣時間的本小時算第一筆，今天算第一天。
4. 至少成功一次後開飛航模式，再按 ↻。預期保留舊資料與上次成功時間，顯示離線或更新失敗。恢復網路再按 ↻。未成功過不會假造氣溫。
5. 關閉頁面，讓桌面保留天氣格，保持網路並等待至少 30 分鐘，觀察最後更新時間。有省電、待機或背景限制時，Android 可延後執行。請勿強制停止 App。無須保持 WebView 開啟。
6. 點待辦，在頁面新增、勾選或刪除項目，返回桌面核對徽章和最多三列預覽。完整清單存在手機，不會跨日清除。相同作品的多格共享內容，移除一格不影響另一格。
7. 工具箱內含 V0.1 的「今日新增 2 間」固定測試資料。分別點拍照勘景、收藏地圖、Muse 玩法雷達，內建頁面會選中對應房間。再按頁面內的網址，才會透過瀏覽器開啟 example.com、example.org、example.net。
8. 選「匯入作品 ZIP / JSON」可載入 examples/Douliu-Live.json，確認來源後匯入。從桌面再拖一格綁定「斗六體感」，連網後會取得最新資料。這是額外的示範作品，不在 APK 內。從 App 選單預覽尚未綁定的外部作品時只顯示初始或快取值。

## 資料更新

- 斗六使用 Open-Meteo Forecast API，座標 23.7094、120.5433，時區 Asia/Taipei。來源 https://open-meteo.com/ ，資料採 CC BY 4.0，預報為數值模型估算。查詢使用固定座標，不需要手機定位、帳號、AI 或金鑰。降雨為當日最大降雨機率，網頁另提供逐時機率。摘要是本機規則。
- widget.json 的 refresh 設定公開 HTTPS GET 網址 url、整數 minutes（15 至 10080）以及 fields。後者將目標欄位映射到來源 JSON 路徑，例如 {"feel":"current.apparent_temperature","rain":"daily.precipitation_probability_max.0"}。每次以初始 data.json 合併最新對應值。來源需回傳 JSON 物件，不支援重導、登入、私有位址或自訂憑證。請勿放入金鑰。綁定後裝置會直接連線到作品指定的服務，只匯入可信作品。
- 系統以 appWidgetId 保存每格的作品 ID。相同作品共用一份 WorkManager 週期任務和成功快取，最後一格解除後取消週期工作。手動更新透過單次工作排程，Android 12 起優先使用 expedited 工作，配額不足時由一般排程接手。系統可能延後，無秒級保證。待辦、工具箱和沒有 refresh 的作品按 ↻ 只重讀本機。
- 快取只在欄位解析、畫面資料檢查成功後取代。更新失敗時標示最後成功時間。網頁與卡片讀相同快取，內建天氣開啟中可收到更新。外部 HTML 每次開啟時注入目前快取，若背景更新請重開頁面。
- 雲端作品庫只對接自行配對的 GAS，無手機 Google 帳號登入、直接 Drive API、HAKO 或蘭維斯整合。App 宣告 INTERNET 和 ACCESS_NETWORK_STATE。WorkManager 另合併開機、喚醒鎖、前景服務等系統權限。

## 製作外部作品

ZIP 根目錄放 index.html、data.json、widget.json 各一份。也可用單檔 JSON 物件，以 html 字串、data 物件、widget 物件封裝，不能單獨匯入裸 data.json。使用 UTF-8，輸入至多 1 MiB，解壓總共至多 512 KiB。相同 ID 再匯入會在確認後取代完整作品、重設其快取並更新綁定的卡片。

- HTML 使用內嵌 CSS 和 JS，透過 window.SPACE_DATA 讀取資料，請用 textContent 顯示文字。匯入網頁使用獨立 WebView，封鎖網路、外部導覽與檔案存取，沒有原生寫入橋接。由原生工作抓取資料。外部頁面操作不能回寫待辦或直接修改桌面。
- widget.schema.json 描述外部作品的 widget.json。文字使用 {{key}} 讀取最外層純量，替換前後各限 180 個 UTF-16 單位。建議短句，避免單行省略。保留 ID 為 weather、tasks、toolbox。
- metric_card 可提供大數字 value、狀態 subtitle、副資訊 footer、短評 summary 和四項 details。list_card 有 badge 和 1 到 4 列 rows，列的 target 可使用頁內 #id。深色和亮字對比不足時套用預設色。新作品沿用模板可免重裝，新增原生能力仍需升級 APK。
- examples/sunset 和 sunset-list 是同 ID 的兩種離線版型。範例 JSON 直接匯入即可，ZIP 則在對應的資料夾內執行 zip -X ../room.zip index.html data.json widget.json。

## 編譯與測試

設定 JDK 17、ANDROID_HOME、SDK Platform 35、Build Tools 34.0.0。於專案根目錄執行 ./gradlew testDebugUnitTest 和 ./gradlew assembleDebug，Windows 用 gradlew.bat。輸出 app/build/outputs/apk/debug/app-debug.apk。測試使用實際 Open-Meteo 回應快照 app/src/test/resources/douliu.json，快照不打入 APK。

包含 Gradle Wrapper 和 .github/workflows/apk.yml。推送至新私人 repo 或在 Actions 手動執行，測試成功後建置並上傳 Archipel-v0.8.3-debug。專案不含簽署金鑰，其他機器或 Actions 的 debug 簽章可能不同，解除安裝會清除資料。
