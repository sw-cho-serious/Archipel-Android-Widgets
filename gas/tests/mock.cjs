// Node 18+ test only. No Google credentials, network, or actual Drive operations.
const fs=require('node:fs'),crypto=require('node:crypto'),vm=require('node:vm'),assert=require('node:assert/strict');
const path=require('node:path');
const root=path.join(__dirname,'..');
const folderId='demo-fixture-folder';
const values={ARCHIPEL_FOLDER_ID:folderId},log=[];
let locked=false,reads=0;
const props={
 getProperty:k=>values[k]??null,setProperty:(k,v)=>{values[k]=v},
 setProperties:obj=>Object.assign(values,obj),deleteProperty:k=>delete values[k],getProperties:()=>({...values})
};
function iter(a){let i=0;return {hasNext:()=>i<a.length,next:()=>a[i++]};}
function file(id,name,bytes,mime='application/json'){
 return {getId:()=>id,getName:()=>name,getSize:()=>bytes.length,getLastUpdated:()=>new Date(0),
 getMimeType:()=>mime,isTrashed:()=>false,getBlob:()=>({getBytes:()=>Array.from(new Int8Array(bytes))}),
 getParents:()=>iter([{getId:()=>folderId}])};
}
const pilot=fs.readFileSync(path.join(root,'Cloud-Check.json'));
const files=[file('demo','Cloud-Check.json',pilot),
 file('shortcut','hidden.zip',pilot,'application/vnd.google-apps.shortcut'),
 file('native','secret.json',pilot,'application/vnd.google-apps.document'),
 file('txt','other.txt',pilot),file('large','large.json',Buffer.alloc(1048577)),
 {...file('trash','trash.json',pilot),isTrashed:()=>true}];
if(process.env.SPACE_TEST_ZIP) files.push(file('marine','marine.zip',fs.readFileSync(process.env.SPACE_TEST_ZIP),'application/zip'));
const gas=vm.createContext({
 console:{log:msg=>log.push(msg)},
 PropertiesService:{getScriptProperties:()=>props},
 LockService:{getScriptLock:()=>({tryLock:()=>{if(locked)return false;locked=true;return true},releaseLock:()=>locked=false})},
 ContentService:{MimeType:{JSON:'application/json'},createTextOutput:text=>({setMimeType:m=>{assert.equal(m,'application/json');return JSON.parse(text)}})},
 Utilities:{getUuid:()=>crypto.randomUUID(),DigestAlgorithm:{SHA_256:'sha256'},
  computeDigest:(a,b)=>Array.from(new Int8Array(crypto.createHash(a).update(Buffer.from(b)).digest())),
  base64Encode:b=>Buffer.from(b).toString('base64')},
 DriveApp:{getFolderById:id=>{assert.equal(id,folderId);reads++;return {isTrashed:()=>false,getName:()=>'Demo folder',getFiles:()=>iter(files)}}}
});
vm.runInContext(fs.readFileSync(path.join(root,'Code.gs'),'utf8'),gas);
const post=body=>gas.doPost({postData:{contents:JSON.stringify(body)}});
if(process.argv.includes('--pipe')){
 gas.createPairingCode();
 console.log(values.SPACE_PAIR_CODE);
 require('node:readline').createInterface({input:process.stdin}).on('line',s=>console.log(JSON.stringify(post(JSON.parse(s)))));
}else{
 const deviceId=crypto.randomUUID();
 const req=(action,extra={})=>post({v:1,deviceId,action,...extra});
 assert.equal(gas.doGet().v,1);
 assert.equal(gas.doPost({postData:{contents:'bad'}}).error,'BAD_REQUEST');
 assert.equal(req('revokeDevice').error,'BAD_REQUEST');
 assert.equal(req('list').error,'UNAUTHORIZED');
 assert.equal(reads,0);
 gas.checkSetup();
 gas.createPairingCode();
 const expired=values.SPACE_PAIR_CODE;
 values.SPACE_PAIR_EXPIRES_MS='1';
 assert.equal(req('pair',{code:expired}).error,'INVALID_CODE');
 gas.createPairingCode();
 for(let i=0;i<5;i++)assert.equal(req('pair',{code:'bad'}).error,i<4?'INVALID_CODE':'RATE_LIMITED');
 assert.equal(values.SPACE_PAIR_CODE,undefined);
 gas.createPairingCode();const code=values.SPACE_PAIR_CODE;
 locked=true;assert.equal(req('pair',{code}).error,'RATE_LIMITED');locked=false;
 const {token}=req('pair',{code});
 assert.match(token,/^[a-f0-9]{64}$/);
 assert(!JSON.stringify(values).includes(token));
 assert.equal(req('pair',{code}).error,'INVALID_CODE');
 assert.equal(req('list',{deviceId:crypto.randomUUID(),token}).error,'UNAUTHORIZED');
 const list=req('list',{token});
 assert.equal(list.rooms.length,process.env.SPACE_TEST_ZIP?2:1);
 const {fileId,sha256}=list.rooms[0];
 const dl=(extra={})=>req('download',{token,fileId,sha256,...extra});
 assert.equal(dl({fileId:'outside'}).error,'NOT_FOUND');
 assert.equal(dl({fileId:'shortcut'}).error,'NOT_FOUND');
 assert.equal(dl({fileId:'large'}).error,'TOO_LARGE');
 assert.equal(dl({sha256:'0'.repeat(64)}).error,'CHANGED');
 assert.equal(dl({token:'bad'}).error,'UNAUTHORIZED');
 assert.deepEqual(Buffer.from(dl().base64,'base64'),pilot);
 files[0].getParents=()=>iter([]);
 assert.equal(dl().error,'NOT_FOUND');
 gas.listDevices();
 props.setProperty('REVOKE_DEVICE_ID',deviceId);gas.revokeDevice();
 assert.equal(req('list',{token}).error,'UNAUTHORIZED');
 assert(!log.join('').includes(token)&&!log.join('').includes(code));
 assert(!locked);
 console.log('PASS: auth, expiry, lock, rate limit, single use, scoped files, raw bytes, changed content, revocation, no secret logged');
}
