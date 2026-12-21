// Archipel optional private deployment. Configure ARCHIPEL_FOLDER_ID in Script Properties.
// 部署前先執行 checkSetup。部署後執行 createPairingCode，在專案設定查看 SPACE_PAIR_CODE。
const SPACE_ = Object.freeze({
  get folder() { return PropertiesService.getScriptProperties().getProperty('ARCHIPEL_FOLDER_ID'); },
  maxBytes: 1048576, maxRooms: 100, pairMs: 10 * 60 * 1000, attempts: 5,
  code: 'SPACE_PAIR_CODE', expiry: 'SPACE_PAIR_EXPIRES_MS',
  tries: 'SPACE_PAIR_TRIES', prefix: 'SPACE_DEVICE_'
});

// ── 只在 Apps Script 編輯器執行的管理功能 ──
function checkSetup() {
  const folder = folder_();
  const stats = {skipped: 0};
  const files = scan_(folder, stats);
  const started = Date.now();
  const rows = files.map(describe_);
  console.log('資料夾：' + folder.getName() + '，符合條件 ' + rows.length +
    ' 件，略過 ' + stats.skipped + ' 件，計算校驗碼耗時 ' + (Date.now()-started) + ' ms。');
  if (stats.skipped) console.log('僅收直屬的 JSON / ZIP，排除空檔、捷徑、Google 原生檔及大於 1 MiB 的檔案。');
}

function createPairingCode() {
  locked_(function() {
    const p = PropertiesService.getScriptProperties();
    const values = {};
    // 顯示給專案擁有者，絕不印在執行記錄或網頁。配對後刪除。
    values[SPACE_.code] = Utilities.getUuid().replace(/-/g,'').substring(0,12).toUpperCase();
    values[SPACE_.expiry] = String(Date.now() + SPACE_.pairMs);
    values[SPACE_.tries] = '0';
    p.setProperties(values, false);
  });
  console.log('已產生新碼。請重整「專案設定 → 指令碼屬性」，複製 SPACE_PAIR_CODE 的值。10 分鐘有效，限用一次。');
}

function cancelPairing() {
  locked_(function(){ clearPair_(PropertiesService.getScriptProperties()); });
  console.log('已清除待用配對碼。');
}

function listDevices() {
  const values = PropertiesService.getScriptProperties().getProperties();
  const ids = Object.keys(values).filter(k => k.indexOf(SPACE_.prefix) === 0);
  console.log('已授權裝置：' + ids.length);
  ids.forEach(k => console.log(k.slice(SPACE_.prefix.length) + '  ' + JSON.parse(values[k]).createdAt));
}

// 先在指令碼屬性新增 REVOKE_DEVICE_ID，值填手機「雲端作品庫」底部的 UUID。
function revokeDevice() {
  locked_(function() {
    const p = PropertiesService.getScriptProperties();
    const id = (p.getProperty('REVOKE_DEVICE_ID') || '').trim();
    if (!deviceId_(id) || !p.getProperty(SPACE_.prefix + id)) throw new Error('請確認 REVOKE_DEVICE_ID 是已授權的裝置 UUID。');
    p.deleteProperty(SPACE_.prefix + id);
    p.deleteProperty('REVOKE_DEVICE_ID');
  });
  console.log('已撤銷該裝置，下次同步將拒絕存取。');
}

// ── Web App 僅接受三個指定動作。GET 只回傳協定狀態 ──
function doGet() {
  return json_({ok:true,service:'Space Live',v:1});
}

function doPost(e) {
  try {
    const raw = e && e.postData && e.postData.contents;
    if (typeof raw !== 'string' || !raw.length || raw.length > 4096) fail_('BAD_REQUEST');
    let body;
    try { body = JSON.parse(raw); } catch (_) { fail_('BAD_REQUEST'); }
    if (!body || body.v !== 1 || !deviceId_(body.deviceId)) fail_('BAD_REQUEST');
    if (body.action === 'pair') return json_(pair_(body));
    if (body.action !== 'list' && body.action !== 'download') fail_('BAD_REQUEST');
    authorize_(body);
    const folder = folder_();
    if (body.action === 'list') {
      return json_({ok:true, rooms:scan_(folder, {skipped:0}).map(describe_)});
    }
    return json_(download_(folder,body));
  } catch (err) {
    // 不傳回平台例外、檔名、網址、請求或憑證。
    return json_({ok:false,error:err instanceof SpaceError_ ? err.message : 'SERVER_ERROR'});
  }
}

class SpaceError_ extends Error {
  constructor(code){super(code);this.name='SpaceError';}
}
function fail_(code){ throw new SpaceError_(code); }
function json_(obj){
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}
function locked_(fn){
  const lock=LockService.getScriptLock();
  if(!lock.tryLock(3000)) fail_('RATE_LIMITED');
  try { return fn(); } finally { lock.releaseLock(); }
}
function deviceId_(id){
  return typeof id === 'string' && /^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i.test(id);
}
function digest_(bytes){
  return Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256,bytes)
    .map(b=>('0'+(b&255).toString(16)).slice(-2)).join('');
}
function equal_(a,b){
  if(typeof a!=='string'||typeof b!=='string'||a.length!==b.length) return false;
  let diff=0;
  for(let i=0;i<a.length;i++) diff |= a.charCodeAt(i)^b.charCodeAt(i);
  return diff===0;
}
function clearPair_(p){
  [SPACE_.code,SPACE_.expiry,SPACE_.tries].forEach(k=>p.deleteProperty(k));
}
function pair_(body){
  return locked_(function(){
    const p=PropertiesService.getScriptProperties();
    const expected=p.getProperty(SPACE_.code);
    const expires=Number(p.getProperty(SPACE_.expiry));
    if(!expected) fail_('INVALID_CODE');
    if(!Number.isFinite(expires) || Date.now()>=expires){
      clearPair_(p);
      fail_('INVALID_CODE');
    }
    const supplied=typeof body.code==='string'?body.code.trim().toUpperCase():'';
    if(!equal_(supplied,expected)){
      const tries=Number(p.getProperty(SPACE_.tries)||'0')+1;
      if(tries>=SPACE_.attempts || !Number.isFinite(tries)){
        clearPair_(p);
        fail_('RATE_LIMITED');
      }
      p.setProperty(SPACE_.tries,String(tries));
      fail_('INVALID_CODE');
    }
    const token=digest_(Utilities.getUuid()+Utilities.getUuid()+Utilities.getUuid());
    clearPair_(p);
    p.setProperty(SPACE_.prefix+body.deviceId,JSON.stringify({
      digest:digest_(token),createdAt:new Date().toISOString()
    }));
    return {ok:true,token:token};
  });
}
function authorize_(body){
  if(typeof body.token!=='string'||!/^[a-f0-9]{64}$/.test(body.token)) fail_('UNAUTHORIZED');
  const raw=PropertiesService.getScriptProperties().getProperty(SPACE_.prefix+body.deviceId);
  if(!raw || !equal_(JSON.parse(raw).digest,digest_(body.token)))fail_('UNAUTHORIZED');
}

// ── 唯讀 Drive。絕不依來自網路的 ID 直接開啟任意檔案 ──
function folder_(){
  if (!SPACE_.folder) fail_("NOT_FOUND");
  const folder=DriveApp.getFolderById(SPACE_.folder);
  if(folder.isTrashed())fail_('NOT_FOUND');
  return folder;
}
function eligible_(file){
  const name=file.getName();
  return name.length<=255 && /^.+\.(zip|json)$/i.test(name) &&
    !file.isTrashed() && !file.getMimeType().startsWith('application/vnd.google-apps.');
}
function scan_(folder,stats){
  const files=folder.getFiles(), rows=[];
  while(files.hasNext()){
    const f=files.next();
    if(!eligible_(f) || f.getSize()<1 || f.getSize()>SPACE_.maxBytes){stats.skipped++;continue;}
    if(rows.length>=SPACE_.maxRooms)fail_('BAD_LIST');
    rows.push(f);
  }
  return rows;
}
function bytes_(file){
  if(file.getSize()>SPACE_.maxBytes)fail_('TOO_LARGE');
  const bytes=file.getBlob().getBytes();
  if(bytes.length>SPACE_.maxBytes)fail_('TOO_LARGE');
  if(!bytes.length)fail_('CHANGED');
  return bytes;
}
function describe_(file){
  return {fileId:file.getId(),name:file.getName(),sha256:digest_(bytes_(file)),
          updatedAt:file.getLastUpdated().toISOString()};
}
function download_(folder,body){
  if(typeof body.fileId!=='string'||!/^[a-zA-Z0-9_-]{1,200}$/.test(body.fileId)||
      typeof body.sha256!=='string'||!/^[a-f0-9]{64}$/.test(body.sha256))fail_('BAD_REQUEST');
  const files=folder.getFiles();
  while(files.hasNext()){
    const file=files.next();
    if(file.getId()!==body.fileId)continue;
    if(!eligible_(file))fail_('NOT_FOUND');
    const bytes=bytes_(file);
    if(!equal_(digest_(bytes),body.sha256))fail_('CHANGED');
    const parents=file.getParents();
    while(parents.hasNext()){
      if(parents.next().getId()===SPACE_.folder && !file.isTrashed())
        return {ok:true,base64:Utilities.base64Encode(bytes)};
    }
    fail_('NOT_FOUND');
  }
  fail_('NOT_FOUND');
}
