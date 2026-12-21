# scene_card 作品指南 · Space Live 0.3.3
 
V0.4 已新增 layers 通用場景，詳見 [LAYERS.md](LAYERS.md)。下文說明既有酢漿草場景。

桌面只執行 App 內建的固定繪圖邏輯。作品只提供參數。使用 layers 可免改 APK 組合新圖案。完整單檔請看 examples/dot_oxalis_scene.json，擷取其 widget 物件交給 widget.schema.json 驗證。

## 最小範例

以下整份存成 UTF-8 JSON 可用來離線測試。要接斗六實況請用完整範例。version 保持 1。

```json
{
  "widget": {
    "version": 1,
    "id": "garden_demo",
    "template": "scene_card",
    "title": "窗邊小花園",
    "scene": {"kind": "oxalis_weather_room"},
    "footer": "示範 · 濕度 {{humidity}}% · 明日降雨 {{rain_prob_tomorrow}}%"
  },
  "data": {"humidity": 90, "precipitation": 0.5, "rain_prob_tomorrow": 65, "sunrise": "06:35", "sunset": "17:15"},
  "html": "<meta charset='utf-8'><body style='background:#172333;color:white'><h1>窗邊小花園</h1><p>這是離線範例。星期幾就有幾支酢漿草。</p></body>"
}
```

- 酢漿草使用 scene.kind 為 oxalis_weather_room。未知種類不通過作者端 Schema，V0.3.3 執行時則降級顯示 rows 或標題加 footer。舊版 App 不認識新模板，請先升級。
- footer 選填，引用 data 最外層的純文字或數值。可用 cycle 輪播此列，例如完整範例使用 quote 與 quotes。不要為未使用的欄位填寫程式碼。保留可供點擊的 html 詳細頁。
- 圖片與背景是分開的兩層。調整背景透明度能透出桌布，窗戶、葉片與家具仍可見。圖片按桌面提供的尺寸繪製，維持 720 × 500 比例，上限寬 1080 px，並受螢幕記憶體預算限制。
- ➜ 圖片及標題開詳細頁。↻ 使用原本的 refresh 設定，有網路時重新取得資料。無 refresh 時讀本機資料。背景每小時從快取重畫，另處理日期、時間、時區變更及調整大小。WorkManager 和系統廣播會受省電模式及桌面程式影響，無精準整點保證。未更新前顯示作品初始值，斷網保留上次成功快取。留意更新時間。

## 畫面怎麼讀

|資料|畫面|
|---|---|
|裝置星期|週一至週日依序 1 至 7 支。週五及週六 1 朵，週日 2 朵。|
|裝置時間|07:00 至 17:00 展開，17:00 至 19:00 逐漸收攏，夜間摺葉。|
|sunrise、sunset、is_day|採用當地日出日落時刻，日落前後一小時呈橘色。缺資料時參考 is_day，再退回裝置時間。範例天氣時區為台北，建議裝置使用該時區。|
|月相|以 2000-01-06T18:14Z 新月為基準，每 29.53058867 天一輪。夜晚亮燈。|
|precipitation、weather_code|雨量大於零或雨類天氣碼時出現雨痕。|
|humidity|80% 開始起霧，最高遮罩濃度 34%。|
|wind_speed_10m|風速越高，整株向右偏得越遠，沿用原作的示意方向。|
|uv_max|白天達 5 時畫出日光，強度越高光芒越長。|
|rain_prob_tomorrow|明日降雨機率達 50% 時門邊出現紅傘。|

## 六項驗收

1. 桌面直接顯示場景。離線預覽使用同一份 RoomArt 幾何，實際 Android 圖片由 SceneCanvas 繪製。
2. 檢查一整週與週日跨週一的支數。實機調整日期後若桌面未即時收到通知，可按 ↻，測完請恢復自動日期時間。
3. 以模擬回應及 Open-Meteo 快照檢查雨痕、霧與紅傘。手機在連線時按 ↻ 核對時間。
4. 試 ◐ 原色、半透明與全透明，確認只有背景變化。
5. 點場景打開完整頁，再回桌面測試 ↻ 和 ›。
6. 保留原本的斗六天氣、今日一句和白水湖海況，檢查原有的點擊及資料更新功能。

單元測試可用 ./gradlew testDebugUnitTest 執行。若要重跑私人作品的相容性測試，以 SPACE_FIXTURES 指向存有 baishuihu_marine.zip、dotline_daily_quote.json 和 dot_oxalis.json 的目錄，未設定時略過這一項。這三個原檔沒有放入交付包。
