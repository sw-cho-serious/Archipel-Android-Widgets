package dev.spacebox.widgettest;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.WindowCompat;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.*;
import android.widget.*;
import java.nio.charset.StandardCharsets;

/** Separate WebView, with no JavaScript interface and no access to built-in data. */
public final class ImportedActivity extends Activity {
    private WebView web;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}

    private Button action(String text,int icon,int size){
        Button b=new Button(this,null,android.R.attr.borderlessButtonStyle);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextSize(size);
        b.setSingleLine(true);
        b.setMinWidth(dp(48));
        b.setMinimumWidth(dp(48));
        b.setMinHeight(dp(48));
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(8),0,dp(8),0);
        if(icon!=0){
            b.setCompoundDrawablesRelativeWithIntrinsicBounds(icon,0,0,0);
            b.setCompoundDrawablePadding(dp(4));
        }
        return b;
    }

    private void theme(LinearLayout root,LinearLayout bar,int bg,int accent){
        int contrast=ColorUtils.calculateContrast(Color.WHITE,bg)>=4.5?Color.WHITE:Color.BLACK;
        int ink=ColorUtils.calculateContrast(accent,bg)>=4.5?accent:contrast;
        root.setBackgroundColor(bg);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(android.os.Build.VERSION.SDK_INT<26 && contrast==Color.BLACK?Color.BLACK:bg);
        androidx.core.view.WindowInsetsControllerCompat bars=
            WindowCompat.getInsetsController(getWindow(),root);
        bars.setAppearanceLightStatusBars(contrast==Color.BLACK);
        bars.setAppearanceLightNavigationBars(contrast==Color.BLACK);
        for(int i=0;i<bar.getChildCount();i++){
            if(!(bar.getChildAt(i) instanceof Button))continue;
            Button b=(Button)bar.getChildAt(i);
            b.setTextColor(ink);
            for(Drawable icon:b.getCompoundDrawablesRelative())if(icon!=null)icon.mutate().setTint(ink);
            b.setBackground(new RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(ink,45)),null,null));
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Pack pack;
        try { pack=Library.load(this,getIntent().getStringExtra("id")); }
        catch(Exception e) {
            Toast.makeText(this,Lang.t("作品無法開啟，請重新匯入"),Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        String target=getIntent().getStringExtra("anchor");
        final String anchor=target!=null && target.matches("#[a-zA-Z][a-zA-Z0-9_-]{0,39}")?target.substring(1):"";
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        setTitle(pack.card.title);
        int background=Color.parseColor(pack.card.background);
        int accent=Color.parseColor(pack.card.accent);
        LinearLayout bar=new LinearLayout(this);
        bar.setPadding(dp(6),0,dp(12),0);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Button back=action(Lang.t("返回"),R.drawable.detail_back,15);
        back.setOnClickListener(v->finish());
        bar.addView(back);
        bar.addView(new Space(this),new LinearLayout.LayoutParams(0,1,1));
        int widgetId=getIntent().getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
        if(widgetId>0 && pack.card.id.equals(SpaceWidget.bound(this,widgetId))){
            if(pack.card.sceneData!=null && !Display.show(Display.effective(SpaceWidget.style(this,widgetId),pack.card),Display.TOOLS)){
                if(pack.card.cycle!=null){
                    Button next=action("›",0,24);
                    next.setContentDescription(Lang.t("切換這格桌面小工具到下一筆"));
                    next.setOnClickListener(v->{
                        SpaceWidget.nextFromDetail(this,widgetId,pack.card.id);
                        finish();
                    });
                    bar.addView(next);
                }
                if(pack.card.refresh!=null){
                    Button refresh=action("↻",0,20);
                    refresh.setContentDescription(Lang.t("刷新桌面資料"));
                    refresh.setOnClickListener(v->{
                        if(pack.card.id.equals(SpaceWidget.bound(this,widgetId)))Live.now(this,pack.card.id);
                        finish();
                    });
                    bar.addView(refresh);
                }
            }
            Button appearance=action(Lang.t("外觀"),R.drawable.detail_style,15);
            appearance.setContentDescription(Lang.t("小工具外觀"));
            // Keep icon-only actions reachable on compact screens and at large text scales.
            int budget=getResources().getDisplayMetrics().widthPixels-dp(18+48*(bar.getChildCount()-2));
            if(back.getPaint().measureText(back.getText().toString())+
                    appearance.getPaint().measureText(appearance.getText().toString())+dp(90)>budget){
                appearance.setText("");
                appearance.setCompoundDrawablePadding(0);
            }
            appearance.setOnClickListener(v->{
                if(pack.card.id.equals(SpaceWidget.bound(this,widgetId)))
                    startActivity(WidgetManagerActivity.editor(this,widgetId));
            });
            bar.addView(appearance);
        }
        root.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        web=new WebView(this);
        web.setBackgroundColor(background);
        root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        theme(root,bar,background,accent);
        WebSettings s=web.getSettings();
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBlockNetworkLoads(true);
        s.setGeolocationEnabled(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptEnabled(true);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,String url) { return true; }
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r) { return true; }
            @Override public void onPageFinished(WebView v,String url) {
                v.evaluateJavascript("(function(){var c=getComputedStyle(document.body).backgroundColor;"+
                    "return c.indexOf('rgb(')===0?c:getComputedStyle(document.documentElement).backgroundColor})()",
                    value->{
                        if(isFinishing()||isDestroyed()||v!=web)return;
                        int color=DetailColor.parse(value,background);
                        if(color!=background)theme(root,bar,color,accent);
                    });
                if(!anchor.isEmpty()) v.evaluateJavascript("(function(){var e=document.getElementById('"+anchor+"');if(e)e.scrollIntoView()})()",null);
            }
        });
        String data=Base64.encodeToString(Live.data(this,pack.card.id,pack.data).toString().getBytes(StandardCharsets.UTF_8),Base64.NO_WRAP);
        String html="<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'>"
                +"<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data:; base-uri 'none'; form-action 'none'\">"
                +"<script>window.ARCHIPEL_LANG='"+Lang.tag()+"';window.SPACE_DATA=JSON.parse(decodeURIComponent(Array.from(atob('"+data+"'),function(c){return '%'+('0'+c.charCodeAt(0).toString(16)).slice(-2)}).join('')))</script>"
                +pack.html;
        web.loadData(Base64.encodeToString(html.getBytes(StandardCharsets.UTF_8),Base64.NO_WRAP),"text/html","base64");
    }

    @Override protected void onDestroy() {
        if(web!=null) {
            ((LinearLayout)web.getParent()).removeView(web);
            web.destroy();
        }
        super.onDestroy();
    }
}
