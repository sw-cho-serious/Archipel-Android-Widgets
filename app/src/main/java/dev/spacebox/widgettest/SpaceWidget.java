package dev.spacebox.widgettest;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;
import java.util.HashMap;

public final class SpaceWidget extends AppWidgetProvider {
    private static final String ACTION_CYCLE_NEXT="dev.spacebox.widgettest.CYCLE_NEXT";

    private static SharedPreferences bindings(Context c) {
        return c.getSharedPreferences("widget-bindings",Context.MODE_PRIVATE);
    }

    static String bound(Context c,int id) {
        return bindings(c).getString(String.valueOf(id),null);
    }

    static void bind(Context c,int id,Card card) {
        String old=bound(c,id);
        SharedPreferences.Editor editor=bindings(c).edit();
        if(old!=null && !old.equals(card.id))editor.remove(Cycle.key(id,old))
                .putInt("style."+id,style(c,id)&Display.BACKGROUND);
        editor.remove("vacant."+id).putString(String.valueOf(id),card.id).apply();
        AppWidgetManager.getInstance(c).updateAppWidget(id,render(c,id,card));
        Live.schedule(c,card,true);
        if(!card.id.equals(old))Live.stopUnused(c,old);
    }

    static void release(Context c,String key){
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        for(int id:m.getAppWidgetIds(new ComponentName(c,SpaceWidget.class))){
            if(!key.equals(bound(c,id)))continue;
            bindings(c).edit().remove(String.valueOf(id)).remove("style."+id).remove(Cycle.key(id,key))
                    .putBoolean("vacant."+id,true).apply();
            vacant(c,m,id);
        }
    }
    private static void vacant(Context c,AppWidgetManager m,int id){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.list_card);
        v.setTextViewText(R.id.heading,Lang.t("作品已移除"));
        v.setTextViewText(R.id.one,Lang.t("點此選擇其他作品"));
        for(int slot:new int[]{R.id.two,R.id.three,R.id.four,R.id.badge,R.id.styleButton,R.id.reload,R.id.nextPage})
            v.setViewVisibility(slot,View.GONE);
        Intent pick=new Intent(c,PickerActivity.class).setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        v.setOnClickPendingIntent(R.id.surface,PendingIntent.getActivity(c,id*8+6,pick,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        m.updateAppWidget(id,v);
    }

    @Override public void onDeleted(Context c,int[] ids) {
        SharedPreferences.Editor e=bindings(c).edit();
        java.util.Set<String> removed=new java.util.HashSet<>();
        for(int id:ids) {removed.add(bound(c,id));e.remove("vacant."+id).remove(String.valueOf(id)).remove("style."+id).remove(Cycle.key(id,bound(c,id)));}
        e.apply();
        for(String key:removed)Live.stopUnused(c,key);
    }

    @Override public void onRestored(Context c,int[] oldIds,int[] newIds) {
        SharedPreferences.Editor e=bindings(c).edit();
        for(int id:oldIds) e.remove("vacant."+id).remove(String.valueOf(id)).remove("style."+id).remove(Cycle.key(id,bound(c,id)));
        for(int i=0;i<oldIds.length;i++){
            String room=bound(c,oldIds[i]);
            if(room!=null)e.putString(String.valueOf(newIds[i]),room).putInt("style."+newIds[i],style(c,oldIds[i]))
                    .putInt(Cycle.key(newIds[i],room),bindings(c).getInt(Cycle.key(oldIds[i],room),0));
        }
        e.apply();
    }

    @Override public void onReceive(Context c,Intent in){
        if(Intent.ACTION_LOCALE_CHANGED.equals(in.getAction())){ refresh(c,new Rooms(c),null);return; }
        if(Intent.ACTION_DATE_CHANGED.equals(in.getAction()) || Intent.ACTION_TIME_CHANGED.equals(in.getAction())
                || Intent.ACTION_TIMEZONE_CHANGED.equals(in.getAction())){
            AppWidgetManager manager=AppWidgetManager.getInstance(c);
            java.util.Set<String> scenes=new java.util.HashSet<>();
            for(int id:manager.getAppWidgetIds(new ComponentName(c,SpaceWidget.class))){
                String key=bound(c,id);
                if(key!=null && Live.cache(c).getBoolean("scene-clock-"+key,false))scenes.add(key);
            }
            for(String key:scenes)refresh(c,new Rooms(c),key);
            return;
        }
        if(ACTION_CYCLE_NEXT.equals(in.getAction())){
            int id=in.getIntExtra("widget",-1);
            String room=bound(c,id);
            if(room==null || !room.equals(in.getStringExtra("room")))return;
            try {
                Card card=readCard(c,new Rooms(c),room);
                if(card.cycle!=null){
                    String key=Cycle.key(id,room);
                    int next=card.cycle.next(bindings(c).getInt(key,0),in.getIntExtra("day",0));
                    bindings(c).edit().putInt(key,next).apply();
                }
                // No schedule, refresh or WebView on this path.
                AppWidgetManager.getInstance(c).updateAppWidget(id,render(c,id,card));
            } catch(Exception e){
                android.widget.Toast.makeText(c,Lang.t("暫時無法切換，請檢查本機作品"),android.widget.Toast.LENGTH_SHORT).show();
            }
            return;
        }
        if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(in.getAction())){
            AppWidgetManager m=AppWidgetManager.getInstance(c);
            onUpdate(c,m,m.getAppWidgetIds(new ComponentName(c,SpaceWidget.class)));
        } else if("dev.spacebox.widgettest.REFRESH".equals(in.getAction())){
            int id=in.getIntExtra("widget",-1);
            String key=bound(c,id);
            if(key==null)return;
            if(Environment.needs(c,key))Live.now(c,"weather");
            if(in.getBooleanExtra("live",false)) Live.now(c,key);
            else {
                draw(c,AppWidgetManager.getInstance(c),new int[]{id},new Rooms(c),null);
                android.widget.Toast.makeText(c,Lang.t("已讀取本機資料"),android.widget.Toast.LENGTH_SHORT).show();
            }
        } else super.onReceive(c,in);
    }

    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle options){
        draw(c,m,new int[]{id},new Rooms(c),null);
    }

    @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids) {
        draw(c,manager,ids,new Rooms(c),null);
    }

    static void refresh(Context c,Rooms rooms) { refresh(c,rooms,""); }

    static void refresh(Context c,Rooms rooms,String imported) {
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        draw(c,manager,manager.getAppWidgetIds(new ComponentName(c,SpaceWidget.class)),rooms,imported);
    }

    // null updates every card, empty string updates built-ins, otherwise only the replaced pack.
    private static void draw(Context c,AppWidgetManager manager,int[] ids,Rooms rooms,String filter) {
        HashMap<String,Card> cache=new HashMap<>();
        for(int id:ids) {
            String key=bound(c,id);
            if(key==null){if(bindings(c).getBoolean("vacant."+id,false))vacant(c,manager,id);continue;}
            boolean builtin=Rooms.known(key);
            if(filter!=null && !(filter.isEmpty()?builtin:filter.equals(key))) continue;
            try {
                Card card=cache.get(key);
                if(card==null) {
                    card=readCard(c,rooms,key);
                    if(filter==null && (card.refresh!=null || card.sceneData!=null))Live.schedule(c,card,false);
                    cache.put(key,card);
                }
                manager.updateAppWidget(id,render(c,id,card));
            } catch(Exception ex) {
                RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.list_card);
                v.setTextViewText(R.id.heading,Lang.t("作品暫時無法讀取"));
                v.setTextViewText(R.id.one,Lang.t("點此重新選擇作品"));
                v.setTextViewText(R.id.two,"");
                v.setTextViewText(R.id.four,"");
                v.setTextViewText(R.id.badge,"");
                v.setTextViewText(R.id.three,"");
                Intent fix=new Intent(c,PickerActivity.class).setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
                v.setOnClickPendingIntent(R.id.surface,PendingIntent.getActivity(c,id*8+6,fix,
                        PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
                manager.updateAppWidget(id,v);
            }
        }
    }

    private static PendingIntent click(Context c,int id,int slot,String key,String link) {
        Intent intent;
        if(Rooms.known(key)) {
            intent=link.equals("library") ? new Intent(c,PickerActivity.class) :
                    new Intent(c,WebViewActivity.class).putExtra("room",key).putExtra("section",link);
        } else {
            intent=new Intent(c,ImportedActivity.class).putExtra("id",key).putExtra("anchor",link).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        }
        intent.setData(new Uri.Builder().scheme("space").authority("widget")
                .appendPath(String.valueOf(id)).appendPath(key).appendPath(String.valueOf(slot)).fragment(link).build());
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
        return PendingIntent.getActivity(c,id*8+slot,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }

    static Card readCard(Context c,Rooms rooms,String key) throws Exception {
        if(Rooms.known(key))return Builtins.get(rooms,key);
        Pack p=Library.load(c,key);
        return new Card(p.config,Environment.local(c,p.config,Live.data(c,key,p.data)));
    }

    static int style(Context c,int id){
        return bindings(c).getInt("style."+id,0);
    }

    static void saveStyle(Context c,int id,int value){
        String key=bound(c,id);
        if(key==null)return;
        bindings(c).edit().putInt("style."+id,value).apply();
        draw(c,AppWidgetManager.getInstance(c),new int[]{id},new Rooms(c),key);
    }

    static int baseColor(Card card){
        int bg=Color.parseColor(card.background);
        return androidx.core.graphics.ColorUtils.calculateLuminance(bg)<=0.08f?bg:0xff111d24;
    }

    static void nextFromDetail(Context c,int id,String key){
        if(!key.equals(bound(c,id)))return;
        try{advance(c,id,key,0).send();}
        catch(PendingIntent.CanceledException ignored){}
    }

    private static PendingIntent advance(Context c,int id,String room,int day){
        Intent in=new Intent(c,SpaceWidget.class).setAction(ACTION_CYCLE_NEXT)
                .setData(Uri.parse("space://cycle/"+id+"/"+room+"/"+day))
                .putExtra("widget",id).putExtra("room",room).putExtra("day",day);
        return PendingIntent.getBroadcast(c,~(id*8+day),in,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }

    static RemoteViews render(Context c,int id,Card card) {
        return render(c,id,card,Display.effective(style(c,id),card));
    }

    static RemoteViews render(Context c,int id,Card card,int appearance) {
        Cycle cycle=card.cycle;
        int index=0;
        if(cycle!=null){
            index=cycle.normalize(bindings(c).getInt(Cycle.key(id,card.id),0));
            if(index!=0){
                try {card=cycle.page(index);}
                catch(org.json.JSONException invalid){index=0;}
            }
        }
        int mode=Display.mode(appearance);
        boolean full=Display.full(appearance);
        boolean tools=Display.show(appearance,Display.TOOLS);
        boolean title=Display.show(appearance,Display.TITLE);
        RemoteViews v=new RemoteViews(c.getPackageName(),full?R.layout.scene_full:card.sceneData!=null?R.layout.scene_card:card.metric?R.layout.metric_card:R.layout.list_card);
        Bitmap panel=Bitmap.createBitmap(320,180,Bitmap.Config.ARGB_8888);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(PanelStyle.color(baseColor(card),appearance));
        Intent edit=new Intent(c,AppearanceActivity.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)
                .setData(Uri.parse("space://style/"+id)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.styleButton,PendingIntent.getActivity(c,id*8+7,edit,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        new Canvas(panel).drawRoundRect(0,0,320,180,24,24,paint);
        v.setImageViewBitmap(R.id.panel,panel);
        v.setContentDescription(R.id.reload,Lang.t("重新整理"));
        v.setContentDescription(R.id.styleButton,Lang.t("小工具外觀"));
        int height=AppWidgetManager.getInstance(c).getAppWidgetOptions(id)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,160);
        boolean compact=height<150;
        int sp=android.util.TypedValue.COMPLEX_UNIT_SP;
        v.setTextViewTextSize(R.id.heading,sp,compact?14:17);
        v.setTextViewTextSize(R.id.reload,sp,compact?15:21);
        if(!full)v.setTextViewTextSize(R.id.badge,sp,compact?10:12);
        int accent=contrast(card.accent,0xff84f2ca);
        int ink=contrast(card.text,0xfff4faff);
        v.setTextColor(R.id.heading,accent);
        if(!full)v.setTextColor(R.id.badge,accent);
        v.setTextColor(R.id.reload,accent);
        v.setTextColor(R.id.styleButton,accent);
        v.setTextViewText(R.id.heading,card.label());
        v.setViewVisibility(R.id.heading,title?View.VISIBLE:View.GONE);
        v.setViewVisibility(R.id.styleButton,tools?View.VISIBLE:View.GONE);
        v.setViewVisibility(R.id.reload,tools?View.VISIBLE:View.GONE);
        boolean row=card.sceneData==null?(title || tools || !card.badge.isEmpty()):full?(title||tools):tools;
        v.setViewVisibility(R.id.controlRow,row?View.VISIBLE:View.GONE);
        if(!full){
            v.setTextViewText(R.id.badge,card.badge);
            v.setViewVisibility(R.id.badge,card.badge.isEmpty()?View.GONE:View.VISIBLE);
        }
        boolean live=card.refresh!=null;
        v.setTextViewText(R.id.stamp,live?Live.status(c,card.id):card.worldWeather?Live.status(c,"weather"):"");
        v.setViewVisibility(R.id.stamp,(live||card.worldWeather)&&Display.show(appearance,Display.TIME)?View.VISIBLE:View.GONE);
        PendingIntent open=click(c,id,0,card.id,"");
        PendingIntent next=cycle==null?null:advance(c,id,card.id,0);
        v.setOnClickPendingIntent(R.id.surface,open);
        v.setViewVisibility(R.id.nextPage,!tools||cycle==null?View.GONE:View.VISIBLE);
        if(cycle!=null){
            v.setTextColor(R.id.nextPage,accent);
            v.setOnClickPendingIntent(R.id.nextPage,next);
            v.setContentDescription(R.id.nextPage,Lang.t("下一筆，目前第 ")+(index+1)+Lang.t(" 筆，共 ")+cycle.size+Lang.t(" 筆"));
        }
        if(!full)v.setOnClickPendingIntent(R.id.badge,cycle!=null && cycle.matches("badge",0)?next:open);
        Intent reload=new Intent(c,SpaceWidget.class).setAction("dev.spacebox.widgettest.REFRESH")
                .setData(Uri.parse("space://reload/"+id+"/"+card.id)).putExtra("widget",id).putExtra("live",live);
        v.setOnClickPendingIntent(R.id.reload,PendingIntent.getBroadcast(c,id*8+5,reload,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        if(card.sceneData!=null){
            Oxalis state=card.layers!=null?null:new Oxalis(card.sceneData,java.util.Calendar.getInstance());
            boolean crop=Display.crop(appearance);
            int art=crop?R.id.cropped:R.id.art;
            if(full)v.setViewVisibility(R.id.cropped,crop?View.VISIBLE:View.GONE);
            v.setViewVisibility(R.id.art,crop||mode==Display.TEXT?View.GONE:View.VISIBLE);
            if(mode!=Display.TEXT){
                v.setImageViewBitmap(art,SceneCanvas.render(c,id,state,card.layers,appearance));
                v.setContentDescription(art,state==null?card.title+" "+card.status+" "+card.lines[0]:state.description());
                v.setOnClickPendingIntent(art,open);
            }
            boolean text=mode==Display.TEXT;
            v.setTextViewTextSize(R.id.heading,sp,text?17:compact?12:15);
            v.setTextViewTextSize(R.id.sceneInfo,sp,text?(compact?18:23):compact?12:15);
            String status=state==null || !card.status.isEmpty()?card.status:state.weekday+" · "+state.stems+Lang.t(" 支  ")+state.temp;
            boolean useFooter=full && status.isEmpty() && !card.lines[0].isEmpty();
            if(useFooter)status=card.lines[0];
            if(status.isEmpty() && (full || (text && !title && card.lines[0].isEmpty())))status=card.title;
            v.setTextViewText(R.id.sceneInfo,status);
            v.setViewVisibility(R.id.sceneInfo,mode==Display.ART||status.isEmpty()?View.GONE:View.VISIBLE);
            v.setOnClickPendingIntent(R.id.sceneInfo,cycle!=null && cycle.matches(useFooter?"footer":"status",0)?next:open);
            v.setTextColor(R.id.sceneInfo,ink);
            if(!full){
                v.setTextColor(R.id.one,ink);
                v.setTextViewText(R.id.one,card.lines[0]);
                v.setViewVisibility(R.id.one,card.lines[0].isEmpty()?View.GONE:View.VISIBLE);
                v.setOnClickPendingIntent(R.id.one,cycle!=null && cycle.matches("footer",0)?next:open);
            }
            return v;
        }
        int[] lines={R.id.one,R.id.two,R.id.three,R.id.four};
        for(int i=0;i<(card.metric?3:4);i++) {
            v.setTextViewText(lines[i],card.lines[i]);
            v.setTextColor(lines[i],ink);
            v.setTextViewTextSize(lines[i],sp,card.metric?(i==0?(compact?21:30):(compact?11:13)):(compact?12:15));
            if(!card.metric)v.setViewVisibility(lines[i],card.lines[i].isEmpty()?View.GONE:View.VISIBLE);
            boolean cycles=cycle!=null && (card.metric
                    ? i>0 && cycle.matches(i==1?"subtitle":"footer",0)
                    : cycle.matches("rows",i));
            v.setOnClickPendingIntent(lines[i],cycles?next:click(c,id,i+1,card.id,card.links[i]));
        }
        if(card.metric) {
            int[] days={R.id.day0,R.id.day1,R.id.day2,R.id.day3};
            for(int i=0;i<4;i++){
                v.setTextViewText(days[i],card.details[i]);
                v.setTextColor(days[i],ink);
                PendingIntent tap=open;
                if(cycle!=null && cycle.weather && i+1<cycle.size){
                    tap=advance(c,id,card.id,i+1);
                    if(index==i+1)v.setTextColor(days[i],accent);
                } else if(cycle!=null && cycle.matches("details",i))tap=next;
                v.setOnClickPendingIntent(days[i],tap);
                v.setTextViewTextSize(days[i],sp,compact?11:12);
            }
            v.setTextViewText(R.id.summary,card.summary);
            v.setTextColor(R.id.summary,accent);
            v.setOnClickPendingIntent(R.id.summary,cycle!=null && cycle.matches("summary",0)?next:open);
        }
        return v;
    }

    static int contrast(String color,int fallback){
        int value=Color.parseColor(color);
        return androidx.core.graphics.ColorUtils.calculateLuminance(value)>=0.60f?value:fallback;
    }
}
