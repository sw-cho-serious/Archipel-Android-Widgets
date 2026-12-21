package dev.spacebox.widgettest;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

public final class AppearanceActivity extends Activity {
    private int BLUE;
    private int id,style,base;
    private Card card;
    private String key;
    private GradientDrawable panel;
    private TextView label,hint;
    private SeekBar slider;
    private LinearLayout body;
    private FrameLayout scene;
    private Button original,black,preset,clear;
    private final Button[] modes=new Button[4];
    private CheckBox title,tools,time,crop;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int size,int color){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setPadding(0,dp(9),0,dp(9));
        body.addView(t);return t;
    }
    private LinearLayout row(){
        LinearLayout r=new LinearLayout(this);
        body.addView(r,-1,-2);return r;
    }
    private Button button(LinearLayout row,String label,Runnable action){
        Button b=new Button(this);
        b.setAllCaps(false);b.setMinHeight(dp(52));b.setText(label);b.setTextSize(13);b.setPadding(dp(3),0,dp(3),0);
        b.setOnClickListener(v->action.run());
        row.addView(b,new LinearLayout.LayoutParams(0,-2,1));
        return b;
    }
    private CheckBox option(LinearLayout r,String label,int mask){
        CheckBox b=new CheckBox(this);
        b.setText(label);b.setTextColor(getColor(R.color.ui_ink));b.setTextSize(14);
        b.setButtonTintList(ColorStateList.valueOf(BLUE));
        b.setOnClickListener(v->{style^=mask;preview();});
        r.addView(b,new LinearLayout.LayoutParams(0,dp(46),1));
        return b;
    }
    private void tint(Button b,boolean active){
        b.setBackgroundTintList(ColorStateList.valueOf(active?BLUE:getColor(R.color.ui_soft)));
        b.setTextColor(active?getColor(R.color.ui_bg):getColor(R.color.ui_blue));b.setSelected(active);
    }
    private void background(int value){
        style=Display.background(style,value);
        boolean dark=(style & PanelStyle.BLACK)!=0;
        int t=PanelStyle.transparency(style);
        tint(original,!dark&&t==0);tint(black,dark&&t==0);
        tint(preset,dark&&t==35);tint(clear,t==100);
        label.setText(Lang.t("背景透明度    ")+t+"%");
        slider.setProgress(t);
        panel.setColor(PanelStyle.color(base,style));
    }
    private void preview(){
        int mode=Display.mode(style);
        for(int i=0;i<4;i++)if(modes[i]!=null)tint(modes[i],i==mode);
        title.setChecked(Display.show(style,Display.TITLE));
        tools.setChecked(Display.show(style,Display.TOOLS));
        time.setChecked(Display.show(style,Display.TIME));
        for(CheckBox b:new CheckBox[]{title,tools,time})b.setVisibility(mode==Display.ART?View.GONE:View.VISIBLE);
        if(card.refresh==null&&!card.worldWeather)time.setVisibility(View.GONE);
        crop.setVisibility(Display.full(style)?View.VISIBLE:View.GONE);
        crop.setChecked(Display.crop(style));
        hint.setText(mode==Display.ART?Lang.t("點圖開詳細頁，再點「◐ 外觀」即可換回圖文。"):
                mode==Display.OVERLAY?Lang.t("左下角保留一行浮字。點圖開詳細頁可再調整。"):
                !tools.isChecked()?Lang.t("工具列已隱藏，可從 App 的「桌面小工具外觀」調回。"):Lang.t("示意桌布 · 設定只套用到這一格"));
        scene.removeAllViews();
        View sample=SpaceWidget.render(this,id,card,style).apply(this,scene);
        ImageView image=sample.findViewById(R.id.panel);
        panel=new GradientDrawable();
        panel.setCornerRadius(dp(18));
        image.setImageDrawable(panel);
        sample.setSaveFromParentEnabled(false);
        sample.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        scene.addView(sample);
        View shield=new View(this);
        shield.setClickable(true);
        shield.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        scene.addView(shield);
        background(style);
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putInt("style",style);
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);BLUE=getColor(R.color.ui_blue);
        id=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
        key=SpaceWidget.bound(this,id);
        if(key==null){finish();return;}
        try{
            card=SpaceWidget.readCard(this,new Rooms(this),key);
            base=SpaceWidget.baseColor(card);
        }catch(Exception e){
            Toast.makeText(this,Lang.t("無法預覽，請確認作品仍在裝置上"),Toast.LENGTH_LONG).show();
            finish();return;
        }
        style=Display.effective(saved==null?SpaceWidget.style(this,id):saved.getInt("style"),card);
        ScrollView scroll=new ScrollView(this);
        scroll.setFitsSystemWindows(true);scroll.setBackgroundColor(getColor(R.color.ui_bg));
        body=new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16),dp(10),dp(16),dp(24));scroll.addView(body);
        text(Lang.t("小工具外觀    #")+id,21,getColor(R.color.ui_ink));
        scene=new FrameLayout(this);
        GradientDrawable sky=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xfff9d69d,0xffac7974,0xff364865});
        sky.setCornerRadius(dp(22));scene.setBackground(sky);
        scene.setPadding(dp(8),dp(8),dp(8),dp(8));
        android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
        Bundle options=AppWidgetManager.getInstance(this).getAppWidgetOptions(id);
        int width=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,320);
        int height=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,180);
        int h=Math.round((metrics.widthPixels-dp(48))*(float)height/Math.max(1,width));
        body.addView(scene,-1,Math.max(dp(150),Math.min(dp(250),h+dp(16))));
        hint=text("",13,getColor(R.color.ui_muted));
        if(card.sceneData!=null){
            for(int i=0;i<4;i+=2){
                LinearLayout r=row();
                for(int n=i;n<i+2;n++){
                    final int mode=n;
                    modes[n]=button(r,Lang.t(Display.labels[n]),()->{style=Display.choose(style,mode);preview();});
                }
            }
        }
        LinearLayout opts=row();
        title=option(opts,Lang.t("標題"),Display.TITLE);
        tools=option(opts,Lang.t("工具列"),Display.TOOLS);
        time=option(opts,Lang.t("更新時間"),Display.TIME);
        crop=option(row(),Lang.t("填滿畫面（置中裁切邊緣）"),Display.CROP);
        label=text("",16,BLUE);
        LinearLayout colors=row();
        original=button(colors,Lang.t("原色"),()->background(0));
        black=button(colors,Lang.t("純黑"),()->background(PanelStyle.BLACK));
        preset=button(colors,Lang.t("半透明"),()->background(PanelStyle.BLACK|35));
        clear=button(colors,Lang.t("全透明"),()->background((style&PanelStyle.BLACK)|100));
        slider=new SeekBar(this);slider.setMax(100);
        slider.setContentDescription(Lang.t("背景透明度百分比"));
        slider.setThumbTintList(ColorStateList.valueOf(BLUE));
        slider.setProgressTintList(ColorStateList.valueOf(BLUE));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int n,boolean user){
                if(user)background((style&PanelStyle.BLACK)|n);
            }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
        body.addView(slider,-1,dp(46));
        LinearLayout actions=row();
        tint(button(actions,Lang.t("取消"),this::finish),false);
        tint(button(actions,Lang.t("還原預設"),()->{style=Display.effective(0,card);preview();}),false);
        tint(button(actions,Lang.t("套用"),()->{
            if(key.equals(SpaceWidget.bound(this,id)))SpaceWidget.saveStyle(this,id,style);
            finish();
        }),true);
        preview();setContentView(scroll);
    }
}
