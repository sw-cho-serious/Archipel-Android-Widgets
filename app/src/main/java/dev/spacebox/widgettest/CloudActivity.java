package dev.spacebox.widgettest;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import java.util.concurrent.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;

/** Native pairing and consent UI. Imported WebViews cannot inspect keys or start pairing. */
public final class CloudActivity extends Activity {
    private int INK,MUTED,BLUE,AMBER,BG,TILE;
    private final ExecutorService images=Executors.newSingleThreadExecutor();
    private volatile int generation;
    @Override protected void onDestroy(){
        generation++;
        images.shutdownNow();
        super.onDestroy();
    }
    private LinearLayout root;
    private ScrollView page;
    private boolean pairing;
    private final Runnable redraw=()->{if(!isFinishing()&&!isDestroyed()&&Cloud.connected(this))render();};
    private final SharedPreferences.OnSharedPreferenceChangeListener change=(p,k)->{
        if(root!=null && Cloud.connected(this)){
            root.removeCallbacks(redraw);
            root.postDelayed(redraw,100);
        }
    };
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        BG=getColor(R.color.ui_bg);INK=getColor(R.color.ui_ink);MUTED=getColor(R.color.ui_muted);BLUE=getColor(R.color.ui_blue);TILE=getColor(R.color.ui_tile);AMBER=getColor(R.color.ui_amber);

        if(android.os.Build.VERSION.SDK_INT>=26 && BG==0xfffafaf8){
            getWindow().setNavigationBarColor(BG);
            View decor=getWindow().getDecorView();
            decor.setSystemUiVisibility(decor.getSystemUiVisibility() |
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        page=new ScrollView(this);
        page.setFitsSystemWindows(true);
        page.setBackgroundColor(BG);
        root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20),dp(12),dp(20),dp(48));
        page.addView(root);
        setContentView(page);
        render();
        String request=getIntent().getStringExtra("review");
        if(saved==null && request!=null && Cloud.connected(this)){
            JSONArray rows=Cloud.rows(this);
            for(int i=0;i<rows.length();i++){
                JSONObject row=rows.optJSONObject(i);
                if(row!=null && !row.has("error") && request.equals(row.optString("id"))
                        && !Cloud.installed(this,row) && !Cloud.skipped(this,row)){
                    review(row);
                    break;
                }
            }
        }
    }
    @Override protected void onStart(){
        super.onStart();
        Cloud.prefs(this).registerOnSharedPreferenceChangeListener(change);
        if(Cloud.connected(this))render();
    }
    @Override protected void onStop(){
        Cloud.prefs(this).unregisterOnSharedPreferenceChangeListener(change);
        root.removeCallbacks(redraw);
        super.onStop();
    }

    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void add(View v,int space){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(space);
        root.addView(v,lp);
    }
    private TextView text(String s,int size,int color,int space){
        TextView label=new TextView(this);
        label.setText(s);label.setTextColor(color);label.setTextSize(size);
        label.setLineSpacing(dp(3),1);
        add(label,space);
        return label;
    }
    private void box(View v,int bg){
        GradientDrawable d=new GradientDrawable();
        d.setColor(bg);d.setCornerRadius(dp(16));v.setBackground(d);
        v.setPadding(dp(16),dp(14),dp(16),dp(14));
    }
    private TextView button(String s,boolean primary,View.OnClickListener click){
        TextView b=text(s,16,primary?BG:INK,12);
        box(b,primary?BLUE:TILE);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(50));
        b.setOnClickListener(click);
        return b;
    }
    private EditText input(String hint,int type){
        EditText field=new EditText(this);
        field.setInputType(type);
        field.setTextColor(INK);field.setHintTextColor(MUTED);field.setTextSize(15);
        field.setSingleLine(true);field.setHint(hint);field.setSaveEnabled(false);
        if(android.os.Build.VERSION.SDK_INT>=26)field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        box(field,TILE);add(field,8);
        return field;
    }
    private void message(String msg){
        if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this)
                .setMessage(msg).setPositiveButton(Lang.t("知道了"),null).show();
    }
    private void pairForm(){
        text(Lang.t("連接 GAS 投遞站"),20,INK,22);
        text(Lang.t("配對後每 30 分鐘檢查一次，作品先下載到手機，經你確認才啟用。"),15,MUTED,6);
        text(Lang.t("Web App 部署網址"),14,BLUE,22);
        EditText url=input("https://script.google.com/macros/s/…/exec",
                InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        text(Lang.t("一次性配對碼"),14,BLUE,16);
        EditText code=input(Lang.t("輸入 GAS 產生的配對碼"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        button(Lang.t("配對並同步"),true,v->{
            if(pairing)return;
            String address=url.getText().toString().trim(),pin=code.getText().toString().trim();
            if(pin.isEmpty()||pin.length()>256){code.setError(Lang.t("請輸入有效配對碼"));return;}
            pairing=true;
            code.setText("");
            ((TextView)v).setText(Lang.t("正在配對…"));
            new Thread(()->{
                String error=null;
                try{Cloud.pair(getApplicationContext(),address,pin);}
                catch(Exception ex){error=Cloud.message(ex);}
                String result=error;
                runOnUiThread(()->{
                    pairing=false;
                    if(isFinishing()||isDestroyed())return;
                    if(result==null)render();
                    else {((TextView)v).setText(Lang.t("配對並同步"));message(result);}
                });
            }).start();
        });
        text(Lang.t("只貼上你信任的部署網址。配對碼只用一次，裝置憑證會加密保存。"),13,MUTED,12);
    }
    private TextView label(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    private LinearLayout line(int margin){
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        add(row,margin);
        return row;
    }
    private TextView action(LinearLayout row,String title,View.OnClickListener click){
        TextView t=label(title,15,BLUE,true);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(dp(48));t.setMinWidth(dp(56));
        t.setOnClickListener(click);t.setFocusable(true);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x18214dd7),null,null));
        row.addView(t);return t;
    }
    private void work(JSONObject r,String title,String id,String state,boolean installed,boolean skipped){
        LinearLayout row=line(0);
        row.setPadding(0,dp(12),0,dp(12));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(0x12214dd7),null,
                new android.graphics.drawable.ColorDrawable(Color.WHITE)));
        row.setFocusable(true);row.setOnClickListener(v->review(r));
        FrameLayout thumb=new FrameLayout(this);
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(getColor(R.color.ui_soft));shape.setCornerRadius(dp(13));
        thumb.setBackground(shape);thumb.setClipToOutline(true);
        row.addView(thumb,dp(72),dp(54));
        TextView mark=label("✦",21,BLUE,true);
        mark.setGravity(Gravity.CENTER);
        thumb.addView(mark,-1,-1);
        LinearLayout labels=new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(dp(13),0,dp(6),0);
        row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        TextView name=label(title,16,INK,true);
        name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        labels.addView(name);
        TextView meta=label(state+"  ·  "+id,13,installed||skipped?MUTED:AMBER,false);
        meta.setPadding(0,dp(4),0,0);meta.setSingleLine(true);
        meta.setEllipsize(android.text.TextUtils.TruncateAt.END);
        labels.addView(meta);
        row.addView(label("›",24,MUTED,false));
        row.setContentDescription(title+"，"+state+"，"+id);
        View rule=new View(this);rule.setBackgroundColor(getColor(R.color.ui_rule));
        root.addView(rule,-1,1);
        int ticket=generation;
        images.execute(()->{
            if(ticket!=generation)return;
            try{
                Card card=Cloud.inspect(this,r).pack.card;
                Bitmap bitmap=CardPreview.draw(card);
                runOnUiThread(()->{
                    if(ticket!=generation||isFinishing()||isDestroyed())return;
                    if(bitmap==null){
                        if(card.metric){mark.setText(card.lines[0]);mark.setTextSize(14);mark.setMaxLines(2);}
                        return;
                    }
                    shape.setColor(card.sceneData!=null?0xff35496e:SpaceWidget.baseColor(card));
                    ImageView art=new ImageView(this);
                    art.setImageBitmap(bitmap);thumb.removeAllViews();thumb.addView(art,-1,-1);
                });
            }catch(Exception ignored){ /* Keep placeholder and review action. */ }
        });
    }
    private void render(){
        generation++;
        root.removeAllViews();
        LinearLayout top=line(0);
        action(top,Lang.t("‹  返回"),v->finish());
        top.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        text(Lang.t("雲端作品庫"),26,INK,5).setTypeface(Typeface.DEFAULT_BOLD);
        if(!Cloud.connected(this)){
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            pairForm();return;
        }
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        SharedPreferences p=Cloud.prefs(this);
        long last=p.getLong("last",0);
        String time=last==0?Lang.t("尚未成功同步"):Lang.t("上次同步 ")+new SimpleDateFormat("MM/dd HH:mm",Locale.TAIWAN).format(new Date(last));
        JSONArray rows=Cloud.rows(this);
        int n=Cloud.pending(this),applied=p.getInt("applied",0);
        LinearLayout info=line(14);
        box(info,getColor(R.color.ui_soft));
        LinearLayout summary=new LinearLayout(this);
        summary.setOrientation(LinearLayout.VERTICAL);
        info.addView(summary,new LinearLayout.LayoutParams(0,-2,1));
        summary.addView(label(Lang.t("雲端 ")+rows.length()+Lang.t(" 件    ·    待確認 ")+n+Lang.t(" 件"),16,INK,true));
        TextView detail=label(time+(applied>0?Lang.t("  ·  已更新 ")+applied+Lang.t(" 件"):""),13,MUTED,false);
        detail.setPadding(0,dp(4),0,0);summary.addView(detail);
        info.addView(label(Lang.t("已配對"),13,BLUE,true));
        if(p.contains("error"))text(p.getString("error","")+Lang.t(" 本機作品已保留。"),14,AMBER,12);
        boolean busy=Cloud.busy(this);
        TextView now=action(top,busy?Lang.t("同步中…"):Lang.t("↻  立即同步"),v->{
            Cloud.now(this);((TextView)v).setText(Lang.t("已排入同步"));v.setEnabled(false);
            root.postDelayed(redraw,3500);
        });
        now.setEnabled(!busy);now.setAlpha(busy?.6f:1f);
        Switch timer=new Switch(this);
        timer.setText(Lang.t("背景同步  ·  每 30 分鐘"));timer.setTextColor(INK);timer.setTextSize(15);
        timer.setChecked(Cloud.automatic(this));timer.setMinHeight(dp(48));
        timer.setOnCheckedChangeListener((b,on)->Cloud.periodic(this,on));add(timer,8);
        if(rows.length()==0)text(last==0?Lang.t("首次同步後會在這裡顯示作品。"):Lang.t("投遞站目前沒有作品。"),15,MUTED,14);
        else text(Lang.t("雲端作品"),18,INK,16).setTypeface(Typeface.DEFAULT_BOLD);
        for(int pass=0;pass<2;pass++){
            for(int i=0;i<rows.length();i++){
                JSONObject r=rows.optJSONObject(i);
                boolean installed=Cloud.installed(this,r),skipped=Cloud.skipped(this,r);
                if((pass==1)!=(installed||skipped))continue;
                String id=r.optString("id");
                String title=Lang.title(r,r.optString("title",r.optString("name")),Lang.tag());
                if(r.has("error")){
                    box(text(title+"\n"+Cloud.describe(r.optString("error")),14,AMBER,10),TILE);
                    continue;
                }
                String state=installed?Lang.t("已啟用"):skipped?Lang.t("已略過"):Library.ids(this).contains(id)?Lang.t("更新待確認"):Lang.t("新作品");
                work(r,title,id,state,installed,skipped);
            }
        }
        text(Lang.t("裝置識別碼  ·  ")+Cloud.session(this),12,MUTED,26);
        text(Lang.t("只從已配對的投遞站讀取。解除後保留已啟用的作品和桌面綁定。"),13,MUTED,8);
        button(Lang.t("解除連線"),false,v->new AlertDialog.Builder(this).setTitle(Lang.t("解除這台手機的連線？"))
            .setMessage(Lang.t("將停止雲端同步並清除手機憑證和待確認檔案。若要撤銷授權，也請在 GAS 端撤銷此裝置。"))
            .setNegativeButton(Lang.t("取消"),null).setPositiveButton(Lang.t("解除"),(d,i)->{
                Cloud.disconnect(this);render();page.scrollTo(0,0);
            }).show());
    }

    private void review(JSONObject r){
        try {
            Inbox.Candidate candidate=Cloud.inspect(this,r);
            Card card=candidate.pack.card;
            boolean active=Cloud.installed(this,r),exists=Library.ids(this).contains(card.id);
            String network=card.refresh==null?Lang.t("不設定外部 API"):Lang.t("每 ")+card.refresh.getInt("minutes")+Lang.t(" 分鐘讀取\n")+card.refresh.getString("url");
            String description=r.getString("name")+"\n"+card.id+"  ·  "+card.kind()
                    +"\n\n"+network+"\n\n"+(active?Lang.t("已安裝此版本。"):
                     (exists?Lang.t("會取代同 ID 本機作品並保留桌面綁定。"):Lang.t("確認後會加入本機作品庫。"))+Lang.t("網頁會執行 JavaScript，只啟用可信作品。"));
            AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(card.title).setMessage(description)
                    .setNegativeButton(Lang.t("取消"),null);
            CheckBox trust=new CheckBox(this);
            trust.setText(Lang.t("同檔案只改資料時自動更新"));
            trust.setPadding(dp(8),dp(10),dp(8),dp(10));
            JSONObject receipt=Cloud.receipt(this,card.id);
            trust.setChecked(active && receipt!=null && receipt.optBoolean("trusted"));
            dialog.setView(trust);
            if(active){
                dialog.setPositiveButton(Lang.t("儲存設定"),(d,i)->{
                    if(!Cloud.installed(this,r))return;
                    try {
                        receipt.put("trusted",trust.isChecked());
                        Cloud.prefs(this).edit().putString("installed."+card.id,receipt.toString()).apply();
                    }catch(JSONException ignored){}
                });
                dialog.setNeutralButton(Lang.t("開啟"), (d,i)->startActivity(new Intent(this,ImportedActivity.class).putExtra("id",card.id)));
            }else{
                dialog.setPositiveButton(exists?Lang.t("確認更新"):Lang.t("啟用"),(d,i)->{
                    try{
                        Cloud.approve(this,r,trust.isChecked());
                        render();
                        Toast.makeText(this,Lang.t("已啟用，可在桌面選擇此作品"),Toast.LENGTH_LONG).show();
                    }catch(Exception ex){message(Cloud.message(ex));}
                });
                if(!Cloud.skipped(this,r))dialog.setNeutralButton(Lang.t("略過此版"),(d,i)->Cloud.skip(this,r,true));
            }
            dialog.show();
        }catch(Exception e){message(Lang.t("無法讀取待確認作品，請重新同步。"));}
    }
}
