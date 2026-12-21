# Space V0.7 ｜ Spark、Muse 與其他作者的世界欄位

沿用 version 1、scene_card、scene.kind = layers。使用既有 when、repeat.count、status 或 footer 的 {{欄位}}。不新增 widget 頂層參數。資料屬於原生場景繪圖，請勿假定外部 HTML 的 SPACE_DATA 能讀到電量或世界欄位。無資料時，圖層的比較一律不成立，文字顯示「—」。底圖請無條件繪製。

## 可直接貼給作者

請保留作品 ID，依 Space V0.7 的 WORLD.md 與 widget.schema.json 製作場景。使用下列全域欄位，不要寫入 data 冒充全域資料。修改 widget 或 HTML 後須重新確認，僅改 data 時遵守既有同檔案信任規則。不覆寫原作，先交測試檔。

| 欄位 | 型別與意義 |
|---|---|
| _battery / _charging | 整數 0–100、布林。充電中或接電已滿為 true，無法判斷時缺值 |
| _rain | 布林。斗六 Open-Meteo current.precipitation 大於零，包含其他降水，與今日降雨機率不同 |
| _temperature / _humidity | 斗六氣溫 °C、相對濕度百分比，數字 |
| _weather_at / _weather_age_minutes | 最近成功取得斗六氣象的 Unix 毫秒、已過完整分鐘 |
| _weather_stale | 未取到、抓取失敗、快取滿 90 分鐘或資料不全時為 true。斷線保留前值。圖文版可顯示更新時間，有獨立 API 時時間戳優先顯示作品 API，請在 footer 自行加氣象年齡 |
| _weekend | 週六、日為 true，補班不改這個欄位 |
| _holiday / _holiday_known | 台灣政府機關辦公日曆休假日含一般週休、補休，補班為 false。2024–2027 以外 _holiday 缺值且 _holiday_known 為 false。以手機當地日期查表，不含臨時停班，不代表個別廠休日 |
| _seed | 0–9999 整數，每個作品 ID 每個本機日固定，非安全用途。小於 100 約 1% 機率 |
| _age_minutes | 從 data.updated_at 起算完整分鐘，缺漏、不合法或未來時間不提供 |
| _event_active | 在有效期限內為 true。data.event_ttl_minutes 選填整數 1–10080，預設 60。未設定時間不升旗。到期後下次重繪消失 |
| _year / _month / _day / _weekday / _hour | 本機年月日，週一 1 至週日 7，0–23 時 |
| _night / _season / _moon | 夜間 18–05 時，春夏秋冬字串，月面照明估算 0–100 |

## Spark 的小旗與港口

data 中放 updated_at，例如 "2026-12-20T11:15:00+08:00"。也接受 Unix 秒、毫秒和無時區的 YYYY-MM-DD HH:mm（台灣時間）。範例的 updated_at 預設留空，測試時換成當下時間。只需在事件發生時更新此欄。港口原有海況 refresh 繼續負責波浪，_rain 專指斗六，不代表海上天氣。

```json
{"shape":"polygon","color":"#FF7043","points":[363,58,427,73,363,93],"when":[{"field":"_event_active","op":"eq","value":true}]}
```

## Muse 的雨菇與螢火蟲

```json
[
  {"shape":"circle","color":"#E99768","points":[180,290,12],"when":[{"field":"_rain","op":"eq","value":true},{"field":"_weather_stale","op":"eq","value":false}]},
  {"shape":"circle","color":"#FFEA87","points":[510,212,4],"when":[{"field":"_charging","op":"eq","value":true},{"field":"_night","op":"eq","value":true}]}
]
```

每層 when 最多 8 條，全部符合才畫。支援 eq、ne、lt、lte、gt、gte。布林請用 true / false。整件最多 256 層、展開 768 個圖形。

## 何時重畫

手動 ↻、App 重開重讀、作品同步、場景每小時排程、系統日期時間變化或共用氣象刷新。Android 可延後背景工作，充電與事件到期不保證即時變化。插線後要立刻看，請按桌面 ↻。引用氣象欄位的桌面作品共用內建斗六 30 分鐘工作及快取。舊作品若已設定自己的 refresh，仍照原設定執行。未改作品的舊場景不會自動多出雨或燈光。

## 維護

日曆整理來源 https://github.com/ruyut/TaiwanCalendar/tree/master/data ，依 2024 至 2027 年 date / isHoliday 產生 TaiwanDays.java。每年核對行政院人事行政總處新表後，依日期排序核對全年無漏日，將逐日休假 1、上班 0 的字串加入 TaiwanDays 並更新測試與文件。APK 不會自行下載新日曆。
