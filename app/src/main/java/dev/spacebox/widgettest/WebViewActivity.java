package dev.spacebox.widgettest;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Build;
import android.util.Base64;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.nio.charset.StandardCharsets;

public final class WebViewActivity extends Activity {
    private WebView web;
    private Rooms rooms;
    private String current;
    private String start;
    private String section="";
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener changes=(p,k)->{
        if(web!=null && "weather".equals(current) && k!=null && k.startsWith("weather.")) push();
    };
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener cloudChanges=(p,k)->{
        if(web!=null && "toolbox".equals(current) && k!=null &&
                (k.equals("rows") || k.startsWith("installed.") || k.startsWith("skip."))){
            web.evaluateJavascript("if(typeof updateCloud==='function')updateCloud("+Cloud.connected(this)+","+Cloud.pending(this)+")",null);
        }
    };
    private void push(){
        rooms=new Rooms(this);
        web.evaluateJavascript("if(typeof update==='function')update('"+snapshot()+"')",null);
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        String requested = getIntent().getStringExtra("room");
        String link=getIntent().getStringExtra("section");
        if(link!=null && link.matches("photo|map|radar"))section=link;
        start = Rooms.known(requested) ? requested : "toolbox";
        rooms = new Rooms(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xff111d24);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets area = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(area.left,area.top,area.right,area.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        web = new WebView(this);
        root.addView(web,new FrameLayout.LayoutParams(-1,-1));
        setContentView(root);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.getSettings().setJavaScriptEnabled(true);
        web.setWebViewClient(new WebViewClient(){
            @Override public void onPageFinished(WebView v,String url) {
                if("weather".equals(current))push();
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) { return true; }
        });
        // Only trusted HTML bundled at build time is loaded. Never expose this bridge to external pages.
        web.addJavascriptInterface(new Bridge(),"Space");
        Cloud.prefs(this).registerOnSharedPreferenceChangeListener(cloudChanges);
        Live.cache(this).registerOnSharedPreferenceChangeListener(changes);
        show(saved==null ? start : saved.getString("current",start));
    }

    private String snapshot() {
        try{
            rooms.data("weather").put("status",Live.status(this,"weather"));
            rooms.data("toolbox").put("section",section).put("connected",Cloud.connected(this))
                    .put("pending",Cloud.pending(this));
        } catch(org.json.JSONException e){throw new IllegalStateException(e);}
        return Base64.encodeToString(rooms.state.toString().getBytes(StandardCharsets.UTF_8),Base64.NO_WRAP);
    }

    private void show(String id) {
        current=id;
        rooms=new Rooms(this);
        if(id.equals("weather") && System.currentTimeMillis()-Live.cache(this).getLong("weather.time",0)>1800000)
            Live.now(this,"weather");
        web.setBackgroundColor(Color.parseColor(rooms.data(id).optJSONObject("widget").optString("background")));
        String html = Lang.t(Rooms.read(this,id+"/index.html")).replace("zh-Hant",Lang.tag())
                .replace("/*STYLE*/",Rooms.read(this,"base.css"))
                .replace("/*COMMON*/",Rooms.read(this,"base.js"))
                .replace("__DATA__",snapshot());
        web.loadDataWithBaseURL("https://space.invalid/",html,"text/html","UTF-8",null);
    }

    public final class Bridge {
        @JavascriptInterface public void send(String from, String action, String arg) {
            runOnUiThread(()->{
                if (web==null || !current.equals(from) || arg==null || action==null) return;
                if (action.equals("open") && Rooms.known(arg)) show(arg);
                else if (action.equals("refresh") && current.equals("weather"))Live.now(WebViewActivity.this,"weather");
                else if (action.equals("example") && current.equals("toolbox") && arg.matches("com|org|net")){
                    try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://example."+arg+"/")));}
                    catch(android.content.ActivityNotFoundException ignored){}
                }
                else if (action.equals("appearance") && current.equals("toolbox"))
                    startActivity(new android.content.Intent(WebViewActivity.this, WidgetManagerActivity.class));
                else if (action.equals("cloud") && current.equals("toolbox"))
                    startActivity(new android.content.Intent(WebViewActivity.this, CloudActivity.class));
                else if (action.equals("library")) startActivity(new android.content.Intent(WebViewActivity.this, PickerActivity.class));
                else if (action.equals("close")) back();
                else if (rooms.change(current,action,arg)) {
                    SpaceWidget.refresh(WebViewActivity.this,rooms);
                    web.evaluateJavascript("update('"+snapshot()+"')",null);
                }
            });
        }
    }

    private void back() {
        if (!current.equals(start) && start.equals("toolbox")) show(start);
        else finish();
    }

    @Override public void onBackPressed() { back(); }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("current",current);
    }

    @Override protected void onResume(){
        super.onResume();
        if(web!=null && "toolbox".equals(current))push();
    }

    @Override protected void onDestroy() {
        Cloud.prefs(this).unregisterOnSharedPreferenceChangeListener(cloudChanges);
        Live.cache(this).unregisterOnSharedPreferenceChangeListener(changes);
        web.removeJavascriptInterface("Space");
        ((FrameLayout)web.getParent()).removeView(web);
        web.destroy();
        web=null;
        super.onDestroy();
    }
}
