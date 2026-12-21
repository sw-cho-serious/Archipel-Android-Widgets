package dev.spacebox.widgettest;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.widget.*;
import android.text.InputType;
import org.json.*;
import java.util.*;

public final class Archipel extends Application {
    public void onCreate(){
        super.onCreate();
        Lang.load(Rooms.read(this,"strings.psv"));
        configure(getResources().getConfiguration());
    }
    private void configure(Configuration c){
        Lang.select(prefs(this).getString("language",""),c.locale);
    }
    @Override public void onConfigurationChanged(Configuration c){
        super.onConfigurationChanged(c);
        configure(c);
    }
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("preferences09",0);}
    static String language(Context c){
        String value=prefs(c).getString("language","");
        return value.isEmpty()?Lang.t("跟隨手機"):Lang.names[Arrays.asList(Lang.tags).indexOf(Lang.tag())];
    }
    static void languages(Activity a){
        String[] menu=new String[6];
        menu[0]=Lang.t("跟隨手機");
        System.arraycopy(Lang.names,0,menu,1,5);
        new AlertDialog.Builder(a).setTitle(Lang.t("語言")).setSingleChoiceItems(menu,
            Arrays.asList(Lang.tags).indexOf(prefs(a).getString("language",""))+1,(dialog,pos)->{
                String tag=pos==0?"":Lang.tags[pos-1];
                prefs(a).edit().putString("language",tag).apply();
                Lang.select(tag,a.getResources().getConfiguration().locale);
                dialog.dismiss();
                SpaceWidget.refresh(a,new Rooms(a),null);
                a.recreate();
            }).show();
    }
    static String city(Context c){return prefs(c).getString("city",Lang.t("斗六"));}
    static void forecast(Context c,JSONObject config)throws JSONException{
        SharedPreferences p=prefs(c);
        if(!p.contains("city"))return;
        JSONObject f=config.getJSONObject("refresh");
        Feed.location(f,p.getString("lat",""),p.getString("lon",""));
    }
    static void cityDialog(Activity a){
        LinearLayout form=new LinearLayout(a);form.setOrientation(LinearLayout.VERTICAL);
        int gap=(int)(20*a.getResources().getDisplayMetrics().density);
        form.setPadding(gap,gap/2,gap,0);
        SharedPreferences p=prefs(a);
        EditText[] fields=new EditText[3];
        String[] defaults={city(a),p.getString("lat","23.7094"),p.getString("lon","120.5433")};
        String[] labels={"城市名稱","緯度","經度"};
        for(int i=0;i<3;i++){
            TextView label=new TextView(a);label.setText(Lang.t(labels[i]));form.addView(label);
            EditText field=fields[i]=new EditText(a);field.setSingleLine(true);
            if(i>0)field.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
            field.setText(defaults[i]);field.setContentDescription(label.getText());form.addView(field);
        }
        CitySearch.attach(a,form,fields);
        TextView note=new TextView(a);note.setText(Lang.t("搜尋會傳送地名給 Open-Meteo，套用後以座標查天氣。也能直接填座標。"));form.addView(note);
        ScrollView scroll=new ScrollView(a);scroll.addView(form);
        AlertDialog d=new AlertDialog.Builder(a).setTitle(Lang.t("天氣城市")).setView(scroll)
            .setNegativeButton(Lang.t("取消"),null).setNeutralButton(Lang.t("斗六"),(x,y)->saveCity(a,null,0,0))
            .setPositiveButton(Lang.t("套用"),null).create();
        d.show();
        d.getButton(-1).setOnClickListener(v->{
            String name=fields[0].getText().toString().trim();
            if(name.isEmpty()||name.length()>30){fields[0].setError("1–30");return;}
            double[] point=new double[2];
            for(int i=0;i<2;i++){
                int limit=i==0?90:180;
                try{
                    double value=Double.parseDouble(fields[i+1].getText().toString().replace(',','.'));
                    if(!(Math.abs(value)<=limit))throw new NumberFormatException();
                    point[i]=value;
                }catch(NumberFormatException e){fields[i+1].setError("−"+limit+" … "+limit);return;}
            }
            d.dismiss();saveCity(a,name,point[0],point[1]);
        });
    }
    private static void saveCity(Activity a,String name,double lat,double lon){
        synchronized(Live.class){
            SharedPreferences.Editor e=prefs(a).edit();
            if(name==null)e.remove("city").remove("lat").remove("lon");
            else e.putString("city",name).putString("lat",Double.toString(lat)).putString("lon",Double.toString(lon));
            e.apply();Live.reset(a,"weather");
        }
        SpaceWidget.refresh(a,new Rooms(a),null);Live.now(a,"weather");a.recreate();
    }
}
