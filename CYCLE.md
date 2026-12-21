# Space Live 0.3.2 桌面輪播

## 給作品作者

沿用 version 1 和現有三檔格式，或以單一 JSON 包裝成 widget、data、html。清單卡可以照下面寫 widget.json。

```json
{
  "version": 1,
  "id": "my_quotes",
  "template": "list_card",
  "title": "今日一句",
  "rows": ["{{quote}}"],
  "cycle": {"target_field":"quote", "items_key":"quotes"}
}
```

data.json 使用同一層的欄位。保留 quote 作為清單缺漏、空白陣列或格式不符時的備用文字。

```json
{
  "quote": "留一點時間給自己。",
  "quotes": ["先喝口水。", "去窗邊看看天。", "今天也可以慢慢來。"]
}
```

- 在 metric_card 可用 subtitle、footer、summary 或 details，list_card 可用 rows 的字串、物件 text 或 badge。每個作品一組輪播，可在多處引用同一欄位。欄位名使用英數底線，陣列存純字串。每列展開後仍須符合 180 字元上限，桌面適合短句。
- 點引用該欄位的文字或右上角 › 換句。該清單列原有的 target 會讓位給輪播。標題與大數字仍開完整頁，其他列照常使用原本的連結。沒有有效陣列時隱藏箭頭，恢復原點擊行為。
- 每格從第 0 筆開始，記住的是位置，清單縮短時取餘數。輪播不改原始 data 或 HTML 內的 SPACE_DATA。點換句不會觸發網路、JS、WebView 或排程，原有背景同步及手動刷新仍照常運作。
- 對已上架作品第一次加入 cycle 會變動 widget，需重新確認一次。後續僅更新 data，保持相同 Drive 檔案 ID、作品 ID、widget 和 HTML，並勾選同檔案資料自動更新，才可沿用授權。無須更動 GAS。
- 完整範例在 examples/Notes-list.json 及 examples/Notes-metric.json。可直接匯入測試，兩者的作品 ID 不同。

## 手機驗收

1. 覆蓋安裝後，在桌面新增兩格相同的今日一句，開啟飛航模式。只點第一格的文字或 › 三次，應回第一句，另一格不變。試 ◐ 再切換，外觀應保留。標題仍開網頁。
2. 斗六天氣已有快取時，點右欄日期看該日高低溫、天氣與最高降雨機率。再點同一列回即時。點 › 或下方摘要依序切換即時與四天預報。日期以最近一次快取為準，離線跨日請留意更新時間。選取的位置跟著預報順序走。這是內建天氣專用功能，外部 cycle 仍是單一字串欄位。
3. 關閉飛航模式，點 ↻ 測試原本的刷新。舊版海況等未使用 cycle 的匯入作品應維持原畫面和原點擊行為。
