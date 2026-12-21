# Archipel｜GAS 對接規格 v1

手機只需要一個 Web App 部署網址和一組一次性配對碼。所有動作都是 HTTPS POST 到同一個網址。手機不登入 Google，不會上傳手機作品或傳送 Android ID。GAS 端由你部署。

## 部署與權限

- 使用獨立 GAS 專案。Web App 以擁有者身分執行，須允許未登入 Google 的客戶端送出請求，並由下述配對機制驗證。若組織禁止匿名存取，本版不能直接使用該部署。Drive 資料夾仍維持私人或原來的共用權限。
- 部署網址必須是 https://script.google.com/macros/s/部署ID/exec 。使用正式 /exec，更新時編輯同一部署並選新版本。不要使用 /dev、縮網址、登入頁或含查詢參數的網址。
- 伺服器端只列出與讀取指定資料夾直屬的 .json、.zip，略過捷徑、資料夾和垃圾桶。請在指令碼屬性設定 ARCHIPEL_FOLDER_ID，填入你的專用資料夾 ID。每次下載都要重新核對檔案仍在允許的目錄，不能讓任意 fileId 直接讀取其他檔案。優先使用 Drive 唯讀 scope，專案本身可讀範圍可能大於指定資料夾。
- doPost(e) 讀取 JSON.parse(e.postData.contents)，Content-Type 為 application/json。使用 ContentService.createTextOutput(JSON.stringify(result)).setMimeType(ContentService.MimeType.JSON) 回傳。手機接受直接 HTTP 200，也處理 Google ContentService 轉往 script.googleusercontent.com 的 302 或 303，以 GET 讀結果，不再傳送憑證。
- 下列例子的字串為占位示意，實作要換成真值。v 為數字 1，ok 是布林值。金鑰、token、配對碼不放在網址、作品、共用資料夾或日誌。

## 1. 配對 pair

手機每次配對產生新的隨機 UUID。code 是字串，保留前導零。

```json
{"v":1,"action":"pair","deviceId":"隨機UUID","code":"一次性配對碼"}
```

成功時回傳

```json
{"ok":true,"token":"伺服器產生的每台裝置專屬隨機字串，32到512個字元"}
```

建議配對碼使用短效、高熵隨機值，限制失敗次數，驗證與消耗配對碼要加鎖。token 建議使用至少 32 個隨機位元組的 Base64URL 字串，伺服器只保存 token 雜湊和 deviceId 對應，可單獨撤銷。手機會以 Android Keystore 加密保存 token。解除連線清除手機端憑證，伺服器端撤銷由你管理。

## 2. 作品清單 list

```json
{"v":1,"action":"list","deviceId":"同一UUID","token":"配對時取得的token"}
```

成功時回傳整份清單。空資料夾請回傳 {"ok":true,"rooms":[]}。最多 100 件，fileId 是 Drive 檔案 ID，與作品內的 widget.id 無關。name 是含副檔名的檔名。sha256 必填，為原始檔案位元組的 SHA-256 十六進位字串（64 位）。updatedAt 是可選的 ISO 時間。GAS 不必拆 ZIP。請勿用 Google 原生文件存放這些作品。

```json
{"ok":true,"rooms":[{"fileId":"檔案ID","name":"baishuihu_marine.zip","sha256":"64位十六進位","updatedAt":"2026-12-15T15:45:00Z"}]}
```

GAS 計算方式

```javascript
const bytes = file.getBlob().getBytes();
const sha256 = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, bytes)
  .map(b => ('0' + (b & 255).toString(16)).slice(-2)).join('');
```

## 3. 下載 download

```json
{"v":1,"action":"download","deviceId":"同一UUID","token":"配對時取得的token","fileId":"檔案ID","sha256":"清單上的64位十六進位"}
```

成功時回傳

```json
{"ok":true,"base64":"原始位元組的標準Base64"}
```

使用 Utilities.base64Encode(bytes)，不加 data URL 前綴。JSON 和 ZIP 都用同一種傳法。不可重新格式化 JSON。若內容已改，回傳 CHANGED，等下次掃描。每份原始檔至多 1 MiB，解包三檔總和至多 512 KiB。手機會驗證雜湊、作品格式、內建保留 ID 和重複 ID。

## 錯誤與測試

失敗一律回 JSON，例如 {"ok":false,"error":"UNAUTHORIZED"}。可用 INVALID_CODE、UNAUTHORIZED、REVOKED、NOT_FOUND、CHANGED、TOO_LARGE、RATE_LIMITED、SERVER_ERROR。驗證失敗不得附檔案內容。list 和 download 均需核對 deviceId 及 token。

首次可只放一份已知 ZIP。配對後應依序收到 pair、list、download。再按同步，若原始位元組沒變只應收到 list。更換同一檔案內容後應再收到 download。移除雲端檔案不會刪除手機已啟用的作品。請勿將真實配對碼或 token 貼入聊天。
