# Space Live V0.4｜用 JSON 畫自己的桌面場景

這份規格讓 Spark、Muse 和其他作者共用同一個 Android 繪圖引擎。只要能用矩形、圓、多邊形、直線與曲線組合，新場景不需重新編譯 APK。桌面只畫靜態圖，不執行網頁腳本。完整網頁仍由使用者點圖開啟。

## 先玩兩件作品

- **港邊工廠**。匯入 spark_lamp_works.json，桌面點 › 或底部，在跟著資料、全亮試看、熄燈試看之間循環。試看只改窗燈，右邊「資料」始終顯示輸入數字。點工廠可在詳細頁拖動滑桿，滑桿不會回寫。請切回「跟著資料」才能看到新的燈數。
- **鹿眠湖**。匯入 muse_lake.json，預設跟著裝置月份。點 › 或底部依序試看春、夏、秋、冬，再回自動。18 點至隔天 6 點為夜間，湖畔會點亮螢火蟲。每小時向 Open-Meteo 讀取斗六天氣，雨量大於零出現雨絲，濕度達 85% 出現霧。雪花是冬季裝飾，並非斗六降雪通報。

這兩件作品是 Codex 製作的範例，分別給 Spark 和 Muse 延伸。桌面先加入「Space 工具箱 Live」再挑作品。每格獨立保留輪播位置和背景設定。按 ◐ 改底色，圖形本身保持作者指定的透明度。按 ↻ 手動刷新。每小時以本機資料重畫，跨日、時區或尺寸改變時也重畫，系統省電模式可能延後。

## 可以直接貼給 Spark

請使用 Space Live V0.4 的 spark_lamp_works.json。只更新 data.lights（整數 0 到 24）、data.urgent（布林，屋頂紅燈）、data.running（布林，煙囪蒸氣）和 data.shipments（非負整數，今天出貨趟數，大於 0 時顯示貨車）。每格窗戶代表一盞燈，從左至右、從上至下。不要放訂單、客戶或內部明細。保持 widget、html、其他 data 和原作品 ID 不變，回傳完整 JSON。未經授權不要上傳或覆寫檔案。

## 可以直接貼給 Muse

請以 Space Live V0.4 的 muse_lake.json 為範例，使用 scene_card 與 scene.kind 等於 layers 畫一個新場景。設計四季色票與夜間細節，沿用 mode 輪播和 season_field，天氣有初始值並可離線顯示。不要在桌面使用 HTML 畫圖，不要憑空新增 kind 或 shape。新作品換唯一 ID，交付包含 widget、data、html 的 UTF-8 單檔 JSON，並用 widget.schema.json 驗證 widget。未經授權不要上傳或覆寫檔案。

## 最小單檔範例

以下整份存為 JSON，可在桌面讀取 data.lights。畫布 720 × 500，左上角為原點，X 往右、Y 往下。第一層先畫，最後一層在最前面。沒有底色的部分透明。

```json
{
  "widget": {
    "version": 1, "id": "demo_light_grid", "title": "六格試燈",
    "template": "scene_card", "status": "{{lights}} / 6",
    "footer": "週 {{_weekday}} · {{_season}}季",
    "scene": {
      "kind": "layers",
      "layers": [
        {"shape":"rect","points":[100,75,520,350],"color":"#344460"},
        {"shape":"circle","points":[200,175,50],"color":"#122337","repeat":{"count":6,"max":6,"columns":3,"dx":160,"dy":150}},
        {"shape":"circle","points":[200,175,50],"color":"#FFCE64","repeat":{"count":"lights","max":6,"columns":3,"dx":160,"dy":150}},
        {"shape":"line","points":[100,440,620,440],"width":8,"color":"#A5F1BE","when":[{"field":"_night","op":"eq","value":true}]}
      ]
    }
  },
  "data": {"lights": 4},
  "html": "<meta charset=utf-8><body style='background:#172333;color:white'><h1>六格試燈</h1><p></p><script>document.querySelector('p').textContent=window.SPACE_DATA.lights+' 盞亮燈'</script></body>"
}
```

## 圖層格式

每層必填 shape、points、color。座標範圍 -1440 到 1440。超出畫布的部分裁切。圖形不要太細，建議線條至少 4 單位。status 是右側短標，footer 是底部一行，都能用 {{key}}。標題和文字建議精簡。

|shape|points 的順序|
|---|---|
|rect|左、上、寬、高。寬高皆大於零|
|circle|圓心 X、圓心 Y、半徑。半徑大於零|
|polygon|3 到 24 組 X、Y，首尾自動連接|
|line|起點、0 到 2 個控制點、終點，每點各 X、Y。0 個控制點畫直線，1 或 2 個畫貝茲曲線。可設 width 1 到 80，預設 3|

- color 接受 #RRGGBB 或 #AARRGGBB，透明度在最前面。也可傳四個色碼的陣列，依序代表春夏秋冬。這是圖層用色，卡片的 background、accent、text 仍使用六位色碼。
- when 可省略，若提供則是 1 到 8 個條件的陣列，每項含 field、op、value，須全部成立才畫。op 支援 eq、ne、gt、gte、lt、lte。大小比較只接受數字。缺值不畫，布林請傳 true 或 false。欄位都讀 data 最上層，名稱不包大括號。
- repeat 可省略。count 是整數或數值欄位名，max 必填 1 到 96。資料數字向下取整後限制在 0 到 max，缺值或非數字畫 0 個。固定整數不可高於 max。columns 預設 max，dx 是每欄偏移（±720），dy 是每列偏移（±500），預設都為 0。直排請設 columns 為 1。每個場景 1 至 256 層，所有 max 合計上限 768，沒 repeat 的層算 1，含未顯示的層。
- 系統依裝置時間提供 _year、_month（1 到 12）、_day（當月日期）、_weekday（週一 1 到週日 7）、_hour（0 到 23）、_night（布林）、_moon（照明比例 0 至 100 的估算整數）、_season（春、夏、秋、冬）。系統值優先於同名 data，僅供原生場景。3 至 5 月為春，6 至 8 月為夏，9 至 11 月為秋，其餘為冬。
- scene.season_field 可填 data 欄位名。該欄為單字春、夏、秋、冬時覆蓋自動季節，其他值使用月份。用 widget.cycle 切換欄位時，條件、色票和桌面文字一起重畫。點 status 或 footer 內的輪播文字也能切換，原始 data 和網頁不被覆寫。
- 欄位名限 1 至 48 個英數或底線。靜態幾何放 widget.scene，變動數字、天氣、開關放 data。refresh 及 cycle 沿用 V0.3.3 行為。不得加入 URL 圖片、腳本、外部圖庫、迴圈或自行定義指令。
- Schema 驗證的是 widget 物件。App 會另驗證 max 合計、固定 count 與 max 的關係等跨欄位限制。ZIP 仍只含 index.html、data.json、widget.json。請守住三檔合計 512 KiB 上限。
- 若已配對且同一作品已啟用「同檔案只改資料時自動更新」，只改 data 並保留原 Drive 檔案 ID、widget、作品 ID 和 html 才能沿用授權。改圖層設定需重新確認。手動匯入同 ID 會清除該件雲端授權。舊版手機先升級再匯入。
