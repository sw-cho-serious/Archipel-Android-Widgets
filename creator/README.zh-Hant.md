# Archipel 浮島創作工具包

從 templates 挑一張卡，連同 AI_PROMPT.md 與工具包或專案根目錄的 widget.schema.json 交給 AI。試試「蓋一座充電時會亮燈的浮空咖啡廳」。

1. 使用新 ID，保留 widget、data、html，存成 UTF-8 JSON。規格檔只檢查 widget。
2. 在含 validator 的目錄執行 `python3 -m pip install jsonschema`，再執行 `python3 validator/check.py templates/*.json`。把萬用字元路徑換成你的檔名即可驗證新作。
3. 先解壓作品合集，進 Archipel 點「匯入」，一次選一個 JSON。確認內容可信後啟用，再從桌面新增 Archipel 小工具。點島開啟詳細頁。

單件作品 ZIP 的根目錄須有 widget.json、data.json 與 index.html。驗證器只檢查格式，無法保證 HTML 安全或手機顯示結果。
