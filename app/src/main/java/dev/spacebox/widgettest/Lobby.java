package dev.spacebox.widgettest;

import android.appwidget.*;
import android.content.*;
import android.graphics.Bitmap;
import android.os.Build;
import android.util.Base64;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** Trusted local UI only. User works are always opened in separate activities. */
final class Lobby {
    private final PickerActivity a;
    private final WebView web;
    private final SharedPreferences stars;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile int revision;
    private boolean ready,closed;
    int tab;
    private final SharedPreferences.OnSharedPreferenceChangeListener changes=(p,k)->{
        if(k==null||k.endsWith(".data")||k.startsWith("installed.")||k.endsWith(".generation")||k.equals("rows")||k.equals("last")||k.equals("weather.data")||k.equals("weather.failed")||k.equals("weather.busy")){
            webReload();
        }
    };
    private void webReload(){
        if(!closed){web.removeCallbacks(refresh);web.postDelayed(refresh,350);}
    }
    private final Runnable refresh=this::reload;
    private boolean internal,background,modal;
    private final boolean restored;

    void stopped(){background=!internal;}
    void resumed(){
        if(background&&ready)web.evaluateJavascript("newVisit()",null);
        background=false;
        internal=false;
        reload();
    }

    Lobby(PickerActivity activity,boolean restoring,int initial){
        restored=restoring;
        a=activity;tab=initial;
        stars=a.getSharedPreferences("lobby-stars",0);
        FrameLayout root=new FrameLayout(a);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(a.getColor(R.color.ui_bg));
        Window w=a.getWindow();
        w.setStatusBarColor(a.getColor(R.color.ui_bg));
        boolean dark=(a.getResources().getConfiguration().uiMode & 48)==32;
        int flags=dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if(Build.VERSION.SDK_INT>=26&&!dark){
            flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            w.setNavigationBarColor(0xffffffff);
        }
        w.getDecorView().setSystemUiVisibility(flags);
        web=new WebView(a);
        web.setBackgroundColor(a.getColor(R.color.ui_bg));
        root.addView(web);a.setContentView(root);
        WebSettings s=web.getSettings();
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setBlockNetworkLoads(true);s.setJavaScriptEnabled(true);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,String url){return true;}
            @Override public void onPageFinished(WebView v,String url){
                if(closed)return;
                ready=true;
                if((tab==0||tab==4) && System.currentTimeMillis()-Live.cache(a).getLong("weather.time",0)>1800000)
                    Live.now(a,"weather");
                v.evaluateJavascript("restored="+restored+";go("+tab+")",null);
                reload();
            }
        });
        web.addJavascriptInterface(new Actions(),"Native");
        web.loadDataWithBaseURL("https://lobby.invalid/",Lang.t(Rooms.read(a,"lobby.html")).replace("<html lang=",dark?"<html class=dark lang=":"<html lang=").replace("zh-Hant",Lang.tag()),"text/html","UTF-8",null);
        Live.cache(a).registerOnSharedPreferenceChangeListener(changes);
        Cloud.prefs(a).registerOnSharedPreferenceChangeListener(changes);
    }
    void close(){
        closed=true;revision++;worker.shutdownNow();
        Live.cache(a).unregisterOnSharedPreferenceChangeListener(changes);
        Cloud.prefs(a).unregisterOnSharedPreferenceChangeListener(changes);
        web.removeCallbacks(refresh);web.removeJavascriptInterface("Native");
        ((ViewGroup)web.getParent()).removeView(web);web.destroy();
    }
    void library(){tab=1;web.evaluateJavascript("libraryReset()",null);reload();}
    boolean back(){
        if(modal){web.evaluateJavascript("closeSheet()",null);return true;}
        if(tab==4){web.evaluateJavascript("worldBack()",null);return true;}
        if(tab==0)return false;tab=0;web.evaluateJavascript("go(0)",null);return true;}
    private int[] widgets(){
        return AppWidgetManager.getInstance(a).getAppWidgetIds(new ComponentName(a,SpaceWidget.class));
    }
    private String bitmap(Card card,int width){
        if(card.sceneData==null)return "";
        Oxalis state=card.layers==null?new Oxalis(card.sceneData,Calendar.getInstance()):null;
        Bitmap b=SceneCanvas.bitmap(width,state,card.layers);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.PNG,100,bytes);b.recycle();
        return Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP);
    }
    private JSONObject snapshot(int gen)throws Exception{
        Rooms rooms=new Rooms(a);
        JSONObject weather=rooms.data("weather");
        JSONObject data=new JSONObject().put("language",Archipel.language(a)).put("city",Archipel.city(a))
            .put("rainy",weather.optInt("code",0)>=51&&weather.optInt("code",0)<=67||weather.optInt("code",0)>=95||weather.optInt("code",0)>=80&&weather.optInt("code",0)<=82).put("temp",weather.optString("temp","—"))
            .put("sky",weather.optString("sky")).put("status",Live.status(a,"weather"))
            .put("connected",Cloud.connected(a)).put("auto",Cloud.automatic(a))
            .put("pending",Cloud.pending(a)).put("last",Cloud.prefs(a).getLong("last",0));
        JSONArray cards=new JSONArray(),tiles=new JSONArray(),inbox=new JSONArray();
        int[] ids=widgets();Arrays.sort(ids);
        for(String key:Library.ids(a)){
            if(gen!=revision)return null;
            try{
                Card c=SpaceWidget.readCard(a,rooms,key);
                JSONObject item=new JSONObject().put("id",key).put("name",c.title).put("kind",c.kind())
                    .put("fav",!"toolbox".equals(key)&&stars.getBoolean(key,false)).put("pic",bitmap(c,180))
                    .put("source",Rooms.known(key)||Studio.DEMOS.contains(key)&&!new java.io.File(a.getDir("works",0),key+".zip").exists()?Lang.t("內建"):Cloud.receipt(a,key)!=null?Lang.t("雲端"):Lang.t("匯入"));
                if(c.sceneData!=null)item.put("status",c.status).put("detail",c.lines[0])
                        .put("stamp",c.refresh!=null?Live.status(a,key):c.worldWeather?Live.status(a,"weather"):"");
                cards.put(item);
                for(int id:ids)if(key.equals(SpaceWidget.bound(a,id))){
                    int style=Display.effective(SpaceWidget.style(a,id),c);
                    tiles.put(new JSONObject().put("id",key).put("wid",id)
                        .put("mode",c.sceneData==null?c.kind():Lang.t(Display.labels[Display.mode(style)]))
                        .put("alpha",PanelStyle.transparency(style)));
                }
            }catch(Exception ex){cards.put(new JSONObject().put("id",key).put("name",key).put("kind",Lang.t("請重新匯入")).put("broken",true));}
        }
        for(int id:ids){
            String key=SpaceWidget.bound(a,id);
            if(key==null)continue;
            boolean found=false;
            for(int i=0;i<tiles.length();i++)if(tiles.getJSONObject(i).optInt("wid")==id){found=true;break;}
            if(!found)tiles.put(new JSONObject().put("id",key).put("wid",id)
                    .put("mode",Lang.t("作品失效")).put("alpha",PanelStyle.transparency(SpaceWidget.style(a,id))));
        }
        JSONArray rows=Cloud.rows(a);
        for(int i=0;i<rows.length();i++){
            JSONObject r=rows.optJSONObject(i);
            if(r!=null&&!r.has("error")&&!Cloud.installed(a,r)&&!Cloud.skipped(a,r))
                inbox.put(new JSONObject().put("id",r.optString("id"))
                    .put("title",Lang.title(r,r.optString("title",r.optString("name",r.optString("id"))),Lang.tag())));
        }
        return data.put("cards",cards).put("tiles",tiles).put("inbox",inbox);
    }
    void reload(){
        if(!ready||closed)return;
        int gen=++revision;
        worker.execute(()->{
            try{
                JSONObject data=snapshot(gen);
                if(data==null)return;
                String encoded=Base64.encodeToString(data.toString().getBytes(StandardCharsets.UTF_8),Base64.NO_WRAP);
                a.runOnUiThread(()->{if(gen==revision)web.evaluateJavascript("receive('"+encoded+"')",null);});
            }catch(Exception e){
                a.runOnUiThread(()->{if(gen==revision)web.evaluateJavascript("failed()",null);});
            }
        });
    }
    private void artwork(String key,int ticket){
        if(!key.matches("[a-z][a-z0-9_-]{0,39}"))return;
        worker.execute(()->{
            try{
                String pic=bitmap(SpaceWidget.readCard(a,new Rooms(a),key),720);
                if(!pic.isEmpty())a.runOnUiThread(()->{
                    if(!closed)web.evaluateJavascript("upgrade("+ticket+",'"+pic+"')",null);
                });
            }catch(Exception ignored){ /* Keep the thumbnail until the next snapshot. */ }
        });
    }
    private void confirmDelete(String key){
        if(key==null||!key.matches("[a-z][a-z0-9_-]{0,39}")||Rooms.known(key)||!Library.ids(a).contains(key))return;
        String name=key;
        try{name=Library.load(a,key).card.title;}catch(Exception ignored){}
        StringBuilder ids=new StringBuilder();
        for(int id:widgets())if(key.equals(SpaceWidget.bound(a,id)))ids.append(" #").append(id);
        String effect=ids.length()==0?Lang.t("目前未綁定桌面。"):Lang.t("桌面")+ids+Lang.t(" 將顯示重新選擇作品的入口。");
        long generation=Live.cache(a).getLong(key+".generation",0);
        new android.app.AlertDialog.Builder(a).setTitle(Lang.t("從手機刪除「")+name+"」？")
            .setMessage(key+"\n\n"+effect+Lang.t("\n\n會移除已安裝的作品、收藏、資料快取與自動更新授權。雲端原檔與匯入來源保留。本機作品請先確認有備份。"))
            .setNegativeButton(Lang.t("取消"),null).setPositiveButton(Lang.t("從手機刪除"),(dialog,which)->{
                try{
                    synchronized(Cloud.class){
                        if(generation!=Live.cache(a).getLong(key+".generation",0)){
                            Toast.makeText(a,Lang.t("作品剛更新，請重新確認"),Toast.LENGTH_LONG).show();reload();return;
                        }
                        Library.remove(a,key);
                    }
                    web.evaluateJavascript("forgetIsland('"+key+"')",null);
                    Toast.makeText(a,Lang.t("已從手機移除"),Toast.LENGTH_SHORT).show();
                }catch(Exception e){Toast.makeText(a,Lang.t("未能完整移除，請檢查作品庫"),Toast.LENGTH_LONG).show();}
                reload();
            }).show();
    }
    private void island(String key,int ticket){
        if(!key.matches("[a-z][a-z0-9_-]{0,39}"))return;
        int gen=revision;
        worker.execute(()->{
            if(gen!=revision)return;
            try{
                Pack pack=Library.load(a,key);
                JSONObject local=Environment.local(a,pack.config,Live.data(a,key,pack.data));
                Card card=new Card(pack.config,local);
                if(card.sceneData==null)return;
                Calendar time=Calendar.getInstance();
                int preview=ticket%10;
                if(preview==1||preview==2)time.set(Calendar.HOUR_OF_DAY,preview==1?12:22);
                Layers layers=card.layers==null?null:new Layers(pack.config.getJSONObject("scene"),card.sceneData,time,key);
                Oxalis ox=layers==null?new Oxalis(card.sceneData,time):null;
                Bitmap b=SceneCanvas.bitmap(640,ox,layers);
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                b.compress(Bitmap.CompressFormat.PNG,100,bytes);b.recycle();
                String src=Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP);
                a.runOnUiThread(()->{if(!closed&&gen==revision)web.evaluateJavascript("islandPic("+ticket+",'"+src+"')",null);});
            }catch(Exception ignored){/* keep preview */}
        });
    }
    private final class Actions {
        @JavascriptInterface public String atlas(){
            return a.getSharedPreferences("atlas",0).getString("layout","{}");
        }
        @JavascriptInterface public String preferences(){
            return a.getSharedPreferences("lobby-hero",0).getString("choice","{}");
        }
        @JavascriptInterface public void send(String op,String key,int id){
            a.runOnUiThread(()->{
                if(closed||a.isFinishing())return;
                if(Arrays.asList("open","edit","bind","cloud","review","import").contains(op))internal=true;
                switch(op){
                case "share":Studio.share(a,key);break;
                case "prompt":Studio.prompt(a);break;
                case "demos":
                    Archipel.prefs(a).edit().remove("hiddenDemos").apply();
                    library();break;
                case "language":Archipel.languages(a);break;
                case "city":Archipel.cityDialog(a);break;
                case "hero":
                    if(key.length()<1024)a.getSharedPreferences("lobby-hero",0).edit().putString("choice",key).apply();
                    break;
                case "modal":modal=id==1;break;
                case "artwork":artwork(key,id);break;
                case "layout":
                    if(key.length()<131072)a.getSharedPreferences("atlas",0).edit().putString("layout",key).apply();
                    break;
                case "island":island(key,id);break;
                case "delete":confirmDelete(key);break;
                case "tab": if(id>=0&&id<=4)tab=id;break;
                case "retry":reload();break;
                case "import":a.importFile();break;
                case "review":a.startActivity(new Intent(a,CloudActivity.class).putExtra("review",key));break;
                case "cloud":a.startActivity(new Intent(a,CloudActivity.class));break;
                case "star":
                    if(key.matches("[a-z][a-z0-9_-]{0,39}"))
                        stars.edit().putBoolean(key,id==1).apply();
                    break;
                case "open":
                    if(!Library.ids(a).contains(key))return;
                    a.startActivity(Rooms.known(key)?new Intent(a,WebViewActivity.class).putExtra("room",key)
                        :new Intent(a,ImportedActivity.class).putExtra("id",key));
                    break;
                case "edit":case "bind":
                    for(int own:widgets())if(own==id&&key.equals(SpaceWidget.bound(a,id))){
                        a.startActivity(op.equals("edit")?WidgetManagerActivity.editor(a,id):
                            new Intent(a,PickerActivity.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));
                        break;
                    }
                    break;
                }
            });
        }
    }
}
