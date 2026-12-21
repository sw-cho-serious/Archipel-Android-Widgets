package dev.spacebox.widgettest;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;

/** System configuration and in-app library share a picker, only a valid configuration can bind. */
public final class PickerActivity extends Activity {
    private static final int PICK=41;
    private int widgetId;
    private boolean configuring;
    private LinearLayout list;
    private Lobby lobby;
    private ExecutorService previews;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setResult(RESULT_CANCELED);
        configuring=getIntent().hasExtra(AppWidgetManager.EXTRA_APPWIDGET_ID) || AppWidgetManager.ACTION_APPWIDGET_CONFIGURE.equals(getIntent().getAction());
        widgetId=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
        if(configuring && !validWidget()) { finish(); return; }
        if(!configuring){
            lobby=new Lobby(this,saved!=null,saved==null?(Intent.ACTION_MAIN.equals(getIntent().getAction())?0:1):saved.getInt("tab"));
            return;
        }
        ScrollView scroll=new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(getColor(R.color.ui_bg));
        list=new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(20),dp(24),dp(20),dp(36));
        scroll.addView(list);
        setContentView(scroll);
    }
    @Override protected void onStop(){
        if(lobby!=null)lobby.stopped();
        super.onStop();
    }
    @Override protected void onResume(){
        super.onResume();
        if(lobby!=null)lobby.resumed();
        if(list!=null)populate();
    }
    @Override public void onBackPressed(){
        if(lobby!=null && lobby.back())return;
        super.onBackPressed();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        if(lobby!=null)out.putInt("tab",lobby.tab);
    }
    @Override protected void onDestroy(){
        if(previews!=null)previews.shutdownNow();
        if(lobby!=null)lobby.close();
        super.onDestroy();
    }
    void importFile(){
        try {startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),PICK);}
        catch(ActivityNotFoundException e){message(Lang.t("找不到系統檔案選擇器"));}
    }

    private boolean validWidget() {
        AppWidgetProviderInfo info=AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId);
        return info!=null && new ComponentName(this,SpaceWidget.class).equals(info.provider);
    }

    private int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }

    private TextView line(String s,int size,int color) {
        TextView text=new TextView(this);
        text.setText(s);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(0,dp(6),0,dp(6));
        list.addView(text);
        return text;
    }

    private void tile(TextView text,int color) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(18));
        text.setBackground(d);
        text.setPadding(dp(18),dp(16),dp(18),dp(16));
        ((LinearLayout.LayoutParams)text.getLayoutParams()).topMargin=dp(12);
        text.setMaxLines(3);
    }

    private void populate() {
        list.removeAllViews();
        line("ARCHIPEL    /    1.0 RC3",13,getColor(R.color.ui_blue));
        line(configuring?Lang.t("這一格要放什麼？"):Lang.t("我的作品"),26,getColor(R.color.ui_ink));
        line(configuring?Lang.t("點選作品即可綁定。其他桌面小工具會保留原設定。"):Lang.t("點選作品可預覽網頁。長按桌面加入「Archipel」，再選作品。"),15,getColor(R.color.ui_muted));
        int pending=Cloud.pending(this);
        TextView cloud=line(Lang.t("☁   雲端作品庫")+(pending>0?"    ·    "+pending+Lang.t(" 件待確認"):""),17,getColor(R.color.ui_blue));
        tile(cloud,getColor(R.color.ui_soft));
        cloud.setOnClickListener(v->startActivity(new Intent(this,CloudActivity.class)));
        TextView add=line(Lang.t("＋   匯入作品 ZIP / JSON"),17,getColor(R.color.ui_bg));
        tile(add,getColor(R.color.ui_blue));
        add.setOnClickListener(v->{
            Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            try { startActivityForResult(pick,PICK); }
            catch(ActivityNotFoundException e) { message(Lang.t("找不到系統檔案選擇器")); }
        });
        if(previews!=null)previews.shutdownNow();
        ExecutorService batch=previews=Executors.newSingleThreadExecutor();
        String bound=SpaceWidget.bound(this,widgetId);
        Rooms rooms=new Rooms(this);
        for(String id:Library.ids(this)) {
            if("toolbox".equals(id))continue;
            LinearLayout row=new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10),dp(10),dp(14),dp(10));
            row.setMinimumHeight(dp(74));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
            params.topMargin=dp(10);
            list.addView(row,params);
            batch.execute(()->{
                Card card;
                try { card=SpaceWidget.readCard(this,rooms,id); }
                catch(Exception e){
                    runOnUiThread(()->{
                        if(batch!=previews || isDestroyed() || isFinishing())return;
                        row.addView(caption(id+Lang.t(" 無法讀取，請重新匯入。"),14,getColor(R.color.ui_amber)));
                    });
                    return;
                }
                Bitmap image=CardPreview.draw(card);
                runOnUiThread(()->{
                    if(batch!=previews || isDestroyed() || isFinishing())return;
                    showRow(row,card,image,id.equals(bound));
                });
            });
        }
        TextView cancel=line(configuring?Lang.t("取消"):Lang.t("返回"),17,getColor(R.color.ui_muted));
        cancel.setGravity(Gravity.CENTER);
        cancel.setMinHeight(dp(60));
        cancel.setOnClickListener(v->finish());
    }

    private TextView caption(String value,int sp,int color){
        TextView view=new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setMaxLines(2);
        return view;
    }

    private GradientDrawable rounded(int color,int radius){
        GradientDrawable shape=new GradientDrawable();
        shape.setCornerRadius(dp(radius));
        shape.setColor(color);
        return shape;
    }

    private void showRow(LinearLayout row,Card card,Bitmap image,boolean selected){
        GradientDrawable base=rounded(selected?getColor(R.color.ui_soft):getColor(R.color.ui_tile),16);
        if(selected)base.setStroke(dp(1),getColor(R.color.ui_blue));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(0x15214dd7),base,null));
        int accent=SpaceWidget.contrast(card.accent,0xff84f2ca);
        View thumb;
        if(image!=null){
            ImageView art=new ImageView(this);
            art.setImageBitmap(image);
            thumb=art;
        }else{
            TextView value=caption(card.metric?card.lines[0]:"✦",17,accent);
            value.setGravity(Gravity.CENTER);
            value.setTypeface(Typeface.DEFAULT_BOLD);
            value.setPadding(dp(3),0,dp(3),0);
            thumb=value;
        }
        thumb.setBackground(rounded(card.sceneData!=null?0xff35496e:SpaceWidget.baseColor(card),12));
        thumb.setClipToOutline(true);
        row.addView(thumb,dp(78),dp(54));
        LinearLayout labels=new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(dp(12),0,0,0);
        row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        TextView name=caption(card.title,16,getColor(R.color.ui_ink));
        name.setTypeface(Typeface.DEFAULT_BOLD);
        labels.addView(name);
        String info=(selected?Lang.t("目前綁定 · "):"")+card.kind()+" · "+(Rooms.known(card.id)?Lang.t("內建"):card.id);
        TextView meta=caption(info,12,selected?getColor(R.color.ui_blue):getColor(R.color.ui_muted));
        meta.setPadding(0,dp(3),0,0);
        labels.addView(meta);
        row.setContentDescription(card.title+"，"+info);
        row.setFocusable(true);
        row.setOnClickListener(v->choose(card));
    }

    private void choose(Card card) {
        if(configuring) {
            if(!validWidget()) { finish(); return; }
            if(!Rooms.known(card.id)){
                try {
                    card=SpaceWidget.readCard(this,new Rooms(this),card.id);
                } catch(Exception e){message(Lang.t("作品讀取失敗"));return;}
            }
            SpaceWidget.bind(this,widgetId,card);
            setResult(RESULT_OK,new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,widgetId));
            finish();
        } else if(Rooms.known(card.id)) {
            startActivity(new Intent(this,WebViewActivity.class).putExtra("room",card.id));
        } else {
            startActivity(new Intent(this,ImportedActivity.class).putExtra("id",card.id));
        }
    }

    private void message(String msg) {
        new AlertDialog.Builder(this).setMessage(msg).setPositiveButton(Lang.t("知道了"),null).show();
    }

    @Override protected void onActivityResult(int request,int result,Intent intent) {
        super.onActivityResult(request,result,intent);
        if(request!=PICK || result!=RESULT_OK || intent==null || intent.getData()==null) return;
        if(!"content".equals(intent.getData().getScheme())) { message(Lang.t("請用系統檔案選擇器選擇 ZIP。"));return; }
        new Thread(()->{
            try(InputStream in=getContentResolver().openInputStream(intent.getData())) {
                byte[] bytes=Pack.normalize(Library.read(in));
                Pack pack=Pack.parse(new ByteArrayInputStream(bytes));
                String network=pack.card.refresh==null?"":Lang.t("\n綁定後每 ")+pack.card.refresh.optInt("minutes")+Lang.t(" 分鐘查詢\n")+pack.card.refresh.optString("url");
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed()) return;
                    boolean exists=Library.ids(this).contains(pack.card.id);
                    new AlertDialog.Builder(this).setTitle(exists?Lang.t("更新同 ID 的作品？"):Lang.t("匯入這個作品？"))
                            .setMessage(pack.card.label()+"\n"+pack.card.id+"  ·  "+pack.card.kind()
                            +network+Lang.t("\n\n網頁會執行本機 JavaScript，請只匯入可信來源。")
                            +(exists?Lang.t("同 ID 的檔案和已綁定的卡片都會更新。"):""))
                            .setNegativeButton(Lang.t("取消"),null).setPositiveButton(exists?Lang.t("更新"):Lang.t("匯入"),(dialog,choice)->{
                                try {
                                    synchronized(Cloud.class){
                                        Library.install(this,pack,bytes);
                                        Cloud.prefs(this).edit().remove("installed."+pack.card.id).apply();
                                    }
                                    if(lobby!=null)lobby.library();else populate();
                                    Toast.makeText(this,configuring?Lang.t("已匯入，請點選作品綁定"):Lang.t("已加入我的作品"),Toast.LENGTH_SHORT).show();
                                } catch(IOException e) { message(Lang.t("儲存失敗，請檢查可用空間。")); }
                            }).show();
                });
            } catch(Exception ex) {
                String detail=String.valueOf(ex.getMessage());
                runOnUiThread(()->{
                    if(!isFinishing()&&!isDestroyed()) message(Lang.t("匯入失敗。請檢查 ZIP 內容與格式。\n")+detail.substring(0,Math.min(detail.length(),120)));
                });
            }
        }).start();
    }
}
