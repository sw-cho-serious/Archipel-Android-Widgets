package dev.spacebox.widgettest;

import android.content.*;
import android.util.Base64;
import androidx.work.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.json.*;

final class Cloud {
    private static final String TIMER="gas.timer",MANUAL="gas.manual";
    private static final Object SYNC=new Object();
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("gas-v1",Context.MODE_PRIVATE);}
    static String session(Context c){return prefs(c).getString("device","");}
    static boolean connected(Context c){return !session(c).isEmpty();}
    static boolean automatic(Context c){return prefs(c).getBoolean("auto",true);}
    static boolean busy(Context c){return System.currentTimeMillis()-prefs(c).getLong("busy",0)<600000;}
    static JSONArray rows(Context c){
        try{return new JSONArray(prefs(c).getString("rows","[]"));}
        catch(JSONException ignored){return new JSONArray();}
    }
    private static Inbox box(Context c,String device){
        return new Inbox(new File(c.getNoBackupFilesDir(),"gas-"+device));
    }
    private static GasApi api(String url,String id)throws Exception{return new GasApi(url,id,GasApi::post);}

    static void pair(Context c,String url,String code) throws Exception {
        String id=UUID.randomUUID().toString();
        String token=api(url,id).pair(code);
        String secret=DeviceKey.seal(token,url+"|"+id);
        synchronized(Cloud.class){
            if(connected(c))throw new GasApi.Problem("PAIRED");
            if(!prefs(c).edit().clear().putString("endpoint",url).putString("device",id)
                    .putString("secret",secret).putBoolean("auto",true).commit())throw new IOException();
            periodic(c,true);
            now(c);
        }
    }
    static synchronized void disconnect(Context c){
        String old=session(c);
        prefs(c).edit().clear().apply();
        WorkManager work=WorkManager.getInstance(c);
        work.cancelUniqueWork(TIMER);
        work.cancelUniqueWork(MANUAL);
        box(c,old).prune(new JSONArray());
    }
    static void periodic(Context c,boolean enabled){
        prefs(c).edit().putBoolean("auto",enabled).apply();
        WorkManager work=WorkManager.getInstance(c);
        if(!enabled){work.cancelUniqueWork(TIMER);return;}
        Constraints constraint=new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
        work.enqueueUniquePeriodicWork(TIMER,ExistingPeriodicWorkPolicy.UPDATE,
            new PeriodicWorkRequest.Builder(CloudWorker.class,30,TimeUnit.MINUTES)
                .setConstraints(constraint).setInitialDelay(30,TimeUnit.MINUTES).build());
    }
    static void now(Context c){
        WorkManager.getInstance(c).enqueueUniqueWork(MANUAL,ExistingWorkPolicy.KEEP,
                new OneTimeWorkRequest.Builder(CloudWorker.class).build());
    }

    static JSONObject receipt(Context c,String id){
        try{return new JSONObject(prefs(c).getString("installed."+id,""));}
        catch(JSONException ignored){return null;}
    }
    static boolean installed(Context c,JSONObject row){
        JSONObject r=receipt(c,row.optString("id"));
        return r!=null && r.optString("hash").equals(row.optString("hash"))
                && r.optString("fileId").equals(row.optString("fileId"));
    }
    static boolean skipped(Context c,JSONObject row){
        return row.optString("hash").equals(prefs(c).getString("skip."+row.optString("fileId"),""));
    }
    static void skip(Context c,JSONObject row,boolean value) {
        prefs(c).edit().putString("skip."+row.optString("fileId"),value?row.optString("hash"):null).apply();
    }
    static int pending(Context c){
        int n=0;
        JSONArray rows=rows(c);
        for(int i=0;i<rows.length();i++){
            JSONObject r=rows.optJSONObject(i);
            if(!r.has("error")&&!installed(c,r)&&!skipped(c,r))n++;
        }
        return n;
    }
    static Inbox.Candidate inspect(Context c,JSONObject row) throws Exception {
        if(row.has("error")||!connected(c))throw new IOException();
        Inbox.Candidate candidate=box(c,session(c)).read(row.getString("hash"));
        if(!candidate.pack.card.id.equals(row.getString("id")))throw new IOException();
        return candidate;
    }
    static synchronized void approve(Context c,JSONObject row,boolean trust) throws Exception {
        JSONArray index=rows(c);
        for(int i=0;i<index.length();i++){
            JSONObject latest=index.getJSONObject(i);
            if(latest.getString("fileId").equals(row.getString("fileId"))
                  && latest.getString("hash").equals(row.getString("hash"))){
                install(c,latest,inspect(c,latest),trust);
                return;
            }
        }
        throw new GasApi.Problem("CHANGED");
    }
    private static void install(Context c,JSONObject row,Inbox.Candidate candidate,boolean trust) throws Exception {
        Library.install(c,candidate.pack,candidate.zip);
        JSONObject record=new JSONObject().put("fileId",row.getString("fileId")).put("hash",row.getString("hash"))
                .put("trusted",trust).put("signature",candidate.signature);
        prefs(c).edit().putString("installed."+candidate.pack.card.id,record.toString())
            .remove("skip."+row.getString("fileId")).apply();
    }

    static void sync(Context c,CloudWorker worker) {
        synchronized(SYNC){
            SharedPreferences p=prefs(c);
            String device=session(c);
            if(device.isEmpty() || worker.isStopped())return;
            Inbox inbox=box(c,device);
            Inbox.Check check=()->{
                if(!device.equals(session(c)) || worker.isStopped())throw new InterruptedIOException();
            };
            try{
                p.edit().putLong("busy",System.currentTimeMillis()).apply();
                String url=p.getString("endpoint","");
                String token=DeviceKey.open(p.getString("secret",""),url+"|"+device);
                JSONArray index=inbox.pull(api(url,device),token,str->Base64.decode(str,Base64.DEFAULT),check);
                synchronized(Cloud.class){
                    check.run();
                    int applied=0;
                    for(int i=0;i<index.length();i++){
                        JSONObject row=index.getJSONObject(i);
                        if(row.has("error") || installed(c,row) || skipped(c,row))continue;
                        JSONObject r=receipt(c,row.optString("id"));
                        if(r==null || !r.optBoolean("trusted"))continue;
                        Inbox.Candidate candidate=inbox.read(row.getString("hash"));
                        if(Inbox.canAuto(r,row,candidate)){install(c,row,candidate,true);applied++;}
                    }
                    p.edit().putString("rows",index.toString()).putLong("last",System.currentTimeMillis())
                        .putInt("applied",applied).remove("error").apply();
                    inbox.prune(index);
                }
            }catch(Exception ex){
                synchronized(Cloud.class){
                    if(device.equals(session(c)) && !worker.isStopped())
                        p.edit().putString("error",message(ex)).apply();
                }
            }finally{
                synchronized(Cloud.class){
                    if(device.equals(session(c)))p.edit().remove("busy").apply();
                    else inbox.prune(new JSONArray());
                }
            }
        }
    }
    static String message(Exception ex) {
        if(ex instanceof GasApi.Problem)return describe(((GasApi.Problem)ex).code);
        if(ex instanceof java.security.GeneralSecurityException)return Lang.t("無法讀取裝置憑證，請解除後重新配對。");
        if(ex instanceof IOException)return Lang.t("無法連線或讀寫檔案，請檢查網路、空間後重試。");
        return Lang.t("回應格式有誤，請核對 GAS-API.md。");
    }
    static String describe(String code){
        switch(code){
            case "PAIRED":return Lang.t("已配對，請先解除舊連線。");
            case "ENDPOINT":return Lang.t("請填入完整的 GAS 正式部署網址，以 /exec 結尾。");
            case "INVALID_CODE":return Lang.t("配對碼錯誤或已逾期，請取得新碼。");
            case "BAD_TOKEN":return Lang.t("GAS 回傳的裝置憑證長度不符。");
            case "KEY":case "REVOKED":case "UNAUTHORIZED":return Lang.t("授權無效。請檢查配對碼或重新配對。");
            case "RATE_LIMITED":return Lang.t("請求過於頻繁，請稍後再試。");
            case "BAD_LIST":return Lang.t("清單格式不符、檔案 ID 重複或超過 100 件。");
            case "HTTP":case "REDIRECT":case "BAD_RESPONSE":return Lang.t("請檢查部署權限，GAS 必須能直接回傳 JSON。");
            case "INVALID":return Lang.t("作品格式錯誤或使用保留 ID");
            case "DUPLICATE":return Lang.t("雲端作品 ID 重複，請改成不同 ID。");
            case "TOO_LARGE":return Lang.t("檔案過大");
            case "NOT_FOUND":case "CHANGED":case "HASH":return Lang.t("版本變動或校驗失敗，請重新同步。");
            default:return Lang.t("伺服器無法完成要求，請稍後重試。");
        }
    }
}
