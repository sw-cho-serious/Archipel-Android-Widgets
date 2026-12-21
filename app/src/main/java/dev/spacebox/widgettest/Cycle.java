package dev.spacebox.widgettest;

import org.json.*;
import java.util.Iterator;

/** An immutable choice of data source. Never change the imported data or its approval signature. */
final class Cycle {
    private final JSONObject config,data;
    private final String field;
    private final JSONArray items;
    final boolean weather;
    final int size;

    private Cycle(JSONObject cfg,JSONObject source,String target,JSONArray values,boolean forecast){
        config=cfg; data=source; field=target; items=values; weather=forecast;
        size=weather?Math.min(5,items.length()):items.length();
    }

    static Cycle parse(JSONObject cfg,JSONObject data) throws JSONException {
        if(!cfg.has("cycle"))return null;
        JSONObject c=cfg.getJSONObject("cycle");
        Card.require(c.length()==2,"cycle 只接受 target_field 與 items_key");
        for(String k:new String[]{"target_field","items_key"})
            Card.require(c.get(k) instanceof String && c.getString(k).matches("[a-zA-Z0-9_]+"),"cycle 欄位名錯誤");
        String target=c.getString("target_field");
        JSONArray values=data.optJSONArray(c.getString("items_key"));
        if(values==null || values.length()==0)return null;
        for(int i=0;i<values.length();i++){
            Object item=values.opt(i);
            if(!(item instanceof String) || ((String)item).length()>180)return null;
        }
        return new Cycle(cfg,data,target,values,false);
    }

    static Cycle weather(JSONObject cfg,JSONObject data){
        JSONArray days=data.optJSONArray("days");
        if(!data.optBoolean("ready") || days==null || days.length()<2)return null;
        return new Cycle(cfg,data,null,days,true);
    }

    static String key(int id,String room){return id+"_"+room;}
    int normalize(int index){return index<0?0:index%size;}
    int next(int index,int day){
        if(weather && day>0 && day<size)return normalize(index)==day?0:day;
        return (normalize(index)+1)%size;
    }

    JSONObject overlay(int index) throws JSONException {
        JSONObject copy=new JSONObject();
        for(Iterator<String> it=data.keys();it.hasNext();){
            String k=it.next();
            copy.put(k,data.get(k));
        }
        return copy.put(field,items.getString(normalize(index)));
    }

    boolean matches(String slot,int i){
        if(weather)return slot.equals("summary");
        Object raw=config.opt(slot);
        if(raw instanceof JSONArray)raw=((JSONArray)raw).opt(i);
        if(raw instanceof JSONObject)raw=((JSONObject)raw).opt("text");
        return raw instanceof String && ((String)raw).contains("{{"+field+"}}");
    }

    Card page(int index) throws JSONException {
        int n=normalize(index);
        if(!weather)return new Card(config,data,this,n);
        Card result=new Card(config,data,this,0);
        if(n>0){
            JSONObject day=items.getJSONObject(n);
            result.lines[0]=day.getInt("low")+"–"+day.getInt("high")+"°";
            result.lines[1]=day.getString("date")+"  "+day.getString("sky");
            result.lines[2]=Lang.t("降雨機率 ")+day.getInt("rain")+"%";
            result.details[n-1]="● "+result.details[n-1];
            result.summary=Lang.t("點選同一天回到即時");
        }
        return result;
    }
}
