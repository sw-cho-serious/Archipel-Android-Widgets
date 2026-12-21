package dev.spacebox.widgettest;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public final class WidgetManagerActivity extends Activity {
    static Intent editor(Context c,int id){
        return new Intent(c,AppearanceActivity.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
    }
    private int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    private LinearLayout body;
    private TextView line(String label,int size,int color){
        TextView v=new TextView(this);
        v.setText(label);v.setTextSize(size);v.setTextColor(color);
        v.setPadding(dp(14),dp(14),dp(14),dp(14));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(8);
        body.addView(v,lp);
        return v;
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(getColor(R.color.ui_bg));
        body=new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16),dp(16),dp(16),dp(24));
        scroll.addView(body);setContentView(scroll);
    }
    @Override protected void onResume(){
        super.onResume();
        body.removeAllViews();
        line(Lang.t("‹  返回工具箱"),16,getColor(R.color.ui_blue)).setOnClickListener(v->finish());
        line(Lang.t("桌面小工具外觀"),24,getColor(R.color.ui_ink));
        AppWidgetManager m=AppWidgetManager.getInstance(this);
        int[] ids=m.getAppWidgetIds(new ComponentName(this,SpaceWidget.class));
        java.util.Arrays.sort(ids);
        Rooms rooms=new Rooms(this);
        int shown=0;
        for(int id:ids){
            String key=SpaceWidget.bound(this,id);
            if(key==null)continue;
            try{
                Card card=SpaceWidget.readCard(this,rooms,key);
                int style=Display.effective(SpaceWidget.style(this,id),card);
                String tag=card.sceneData==null?card.kind():Lang.t(Display.labels[Display.mode(style)]);
                String detail=tag+Lang.t("   ·   透明 ")+PanelStyle.transparency(style)+"%"+
                        (Display.show(style,Display.TOOLS)?"":Lang.t("   ·   工具列已隱藏"));
                TextView item=line(card.label()+"    #"+id+"   ›\n"+detail,16,getColor(R.color.ui_ink));
                android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
                bg.setColor(getColor(R.color.ui_soft));bg.setCornerRadius(dp(16));item.setBackground(bg);
                item.setGravity(Gravity.CENTER_VERTICAL);
                item.setOnClickListener(v->startActivity(editor(this,id)));
                shown++;
            }catch(Exception ex){line(Lang.t("小工具 #")+id+Lang.t(" 暫時無法讀取，請檢查作品。"),15,getColor(R.color.ui_amber));}
        }
        line(shown==0?Lang.t("長按桌面空白處，從小工具選單加入 Archipel，再回來調整。"):
                Lang.t("每一格可獨立設定。若有兩格相同作品，直接點桌面圖片，再點詳細頁的「◐ 外觀」即可選到該格。"),14,getColor(R.color.ui_muted));
    }
}
