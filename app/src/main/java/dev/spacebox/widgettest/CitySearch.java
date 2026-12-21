package dev.spacebox.widgettest;

import android.app.*;
import android.net.Uri;
import android.widget.*;
import org.json.*;
import java.util.*;

final class CitySearch {
    static String[] option(JSONObject city) throws JSONException {
        double lat=city.getDouble("latitude"),lon=city.getDouble("longitude");
        String name=city.getString("name").trim();
        if(name.isEmpty() || !(Math.abs(lat)<=90 && Math.abs(lon)<=180))throw new JSONException("location");
        String region=city.optString("admin1",""),country=city.optString("country","");
        String label=name+(region.isEmpty()||region.equals(name)?"":" · "+region)
            +(country.isEmpty()?"":" · "+country)+"\n"+lat+", "+lon;
        return new String[]{label,name,Double.toString(lat),Double.toString(lon)};
    }
    static void attach(Activity a,LinearLayout form,EditText[] fields){
        Button search=new Button(a);
        search.setText(Lang.t("搜尋城市"));search.setAllCaps(false);
        form.addView(search,2);
        search.setOnClickListener(v->{
            String q=fields[0].getText().toString().trim();
            if(q.length()<2||q.length()>80){fields[0].setError("2–80");return;}
            String lang=Lang.tag().equals("zh-Hant")?"zh":Lang.tag();
            String url="https://geocoding-api.open-meteo.com/v1/search?count=8&language="+lang+"&name="+Uri.encode(q);
            search.setEnabled(false);search.setText(Lang.t("搜尋中…"));
            new Thread(()->{
                List<String[]> matches=new ArrayList<>();
                try{
                    JSONObject query=new JSONObject().put("url",url).put("minutes",30).put("fields",new JSONObject().put("cities","results"));
                    JSONArray result=RefreshWorker.request(query).optJSONArray("results");
                    if(result!=null)for(int i=0;i<Math.min(result.length(),8);i++)matches.add(option(result.getJSONObject(i)));
                }catch(Exception ignored){}
                a.runOnUiThread(()->{
                    if(a.isFinishing()||a.isDestroyed()||!search.isAttachedToWindow())return;
                    search.setEnabled(true);search.setText(Lang.t("搜尋城市"));
                    if(!fields[0].getText().toString().trim().equals(q))return;
                    if(matches.isEmpty()){fields[0].setError(Lang.t("找不到城市或無法連線，可手動填入座標。"));return;}
                    String[] names=new String[matches.size()];
                    for(int i=0;i<names.length;i++)names[i]=matches.get(i)[0];
                    new AlertDialog.Builder(a).setTitle(Lang.t("搜尋城市")).setItems(names,(d,index)->{
                        for(int i=0;i<3;i++)fields[i].setText(matches.get(index)[i+1]);
                    }).show();
                });
            }).start();
        });
    }
}
