package dev.spacebox.widgettest;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Pure template expansion. Substitutions are always plain text, never code. */
final class Card {
    private static final Pattern FIELD = Pattern.compile("\\{\\{([a-zA-Z0-9_]+)\\}\\}");
    final String id, sourceTitle, title, icon, background, text, accent;
    final boolean metric,worldWeather;
    final JSONObject sceneData;
    final Layers layers;
    final int defaultMode;
    String status="";
    String kind(){return Lang.t(sceneData!=null?"場景卡":metric?"數值卡":"清單卡");}
    final String[] lines = {"","","",""};
    final String[] details = {"","","",""};
    String summary="",badge="";
    final JSONObject refresh;
    final String[] links = {"","","",""};

    final Cycle cycle;

    Card(JSONObject config, JSONObject data) throws JSONException {
        this(config,data,Cycle.parse(config,data),0);
    }

    Card(JSONObject config, JSONObject data,Cycle cycle,int index) throws JSONException {
        this.cycle=cycle;
        if(cycle!=null && !cycle.weather)data=cycle.overlay(index);
        require(config.get("id") instanceof String,"ID 必須是字串");
        id = config.getString("id");
        require(id.matches("[a-z][a-z0-9_-]{0,39}"),"作品 ID 格式錯誤");
        require(Integer.valueOf(1).equals(config.get("version")),"只支援 version 1");
        String template = config.getString("template");
        metric = template.equals("metric_card");
        boolean scene=template.equals("scene_card");
        JSONObject spec=config.optJSONObject("scene");
        worldWeather=scene&&World.weather(config.toString());
        boolean oxalis=scene && spec!=null && Oxalis.NAME.equals(spec.opt("kind"));
        layers=scene && spec!=null && Layers.KIND.equals(spec.opt("kind"))?
                new Layers(spec,data,java.util.Calendar.getInstance()):null;
        boolean known=oxalis || layers!=null;
        if(layers!=null)data=layers.values;
        sceneData=known?data:null;
        defaultMode=known?Display.parse(config.optString("display_mode","mixed")):Display.TEXT;
        require(defaultMode>=0,"display_mode 請選 mixed、text、art 或 overlay");
        if(oxalis)require(spec.length()==1,"場景只接受 kind");
        if(scene){
            JSONObject sparse=new JSONObject();
            for(java.util.Iterator<String> it=data.keys();it.hasNext();){
                String k=it.next(); sparse.put(k,data.get(k));
            }
            java.util.List<String> rawFields=new java.util.ArrayList<>();
            rawFields.add(config.optString("title",""));
            rawFields.add(config.optString("footer",""));
            rawFields.add(config.optString("status",""));
            JSONArray rows=config.optJSONArray("rows");
            if(rows!=null)for(int i=0;i<Math.min(rows.length(),4);i++){
                JSONObject obj=rows.optJSONObject(i);
                rawFields.add(obj==null?rows.optString(i):obj.optString("text"));
            }
            for(String raw:rawFields){
                Matcher fields=FIELD.matcher(raw);
                while(fields.find()){
                    String field=fields.group(1);
                    Object v=sparse.opt(field);
                    if(!(v instanceof Number || v instanceof String || v instanceof Boolean))sparse.put(field,"—");
                }
            }
            data=sparse;
        }
        require(scene || metric || template.equals("list_card"),"未知的卡片範本");
        String allowed="version|id|template|title|i18n|icon|background|text|accent|refresh|cycle|" +
                (scene?"scene|footer|rows|status|display_mode":metric?"value|subtitle|footer|summary|details":"rows|badge");
        java.util.Iterator<String> keys=config.keys();
        while(keys.hasNext()) require(keys.next().matches(allowed),"不支援的範本欄位");
        refresh=config.has("refresh")?config.getJSONObject("refresh"):null;
        if(refresh!=null) Feed.validate(refresh);
        if(config.has("i18n")){
            JSONObject names=config.getJSONObject("i18n");
            for(java.util.Iterator<String> it=names.keys();it.hasNext();){
                String code=it.next();
                Object name=names.get(code);
                require(code.matches("zh|zh-Hant|en|ja|ko|fr") && name instanceof String
                    && !((String)name).trim().isEmpty() && ((String)name).length()<=80
                    && !((String)name).matches("(?s).*[\\p{Cntrl}].*") && !((String)name).contains("{{"),
                    "Invalid i18n title");
            }
        }
        sourceTitle=expand(config,"title",data);
        require(!sourceTitle.trim().isEmpty(),"標題不可空白");
        title=Lang.title(config,sourceTitle,Lang.tag());
        require(!title.trim().isEmpty(),"標題不可空白");
        icon = config.optString("icon","none");
        require(icon.matches("none|spark|check|sun|rain|star|clock"),"未知的圖示");
        background = color(config,"background","#111D24");
        text = color(config,"text","#F1FAFF");
        accent = color(config,"accent","#84F2CA");
        JSONArray fallback=config.optJSONArray("rows");
        if(known || (scene && (fallback==null || fallback.length()==0))){
            if(config.has("status"))status=expand(config,"status",data);
            if(config.has("footer"))lines[0]=expand(config,"footer",data);
            if(!known && lines[0].isEmpty())lines[0]="此版本尚未支援這個場景";
        } else if (metric) {
            if(config.has("summary")) summary=expand(config,"summary",data);
            if(config.has("details")){
                JSONArray a=config.getJSONArray("details");
                require(a.length()<=4,"最多 4 筆明細");
                for(int i=0;i<a.length();i++)details[i]=fill(a.get(i),data);
            }
            lines[0]=expand(config,"value",data);
            require(!lines[0].trim().isEmpty(),"數值不可空白");
            if (config.has("subtitle")) lines[1]=expand(config,"subtitle",data);
            if (config.has("footer")) lines[2]=expand(config,"footer",data);
        } else {
            if(config.has("badge"))badge=expand(config,"badge",data);
            JSONArray rows=config.getJSONArray("rows");
            require(rows.length()>=1 && rows.length()<=4,"清單請提供 1 到 4 列");
            for(int i=0;i<rows.length();i++) {
                Object row=rows.get(i);
                if (row instanceof JSONObject) {
                    JSONObject o=(JSONObject)row;
                    lines[i]=expand(o,"text",data);
                    require(o.length()==1 || (o.length()==2 && o.has("target")),"清單列只支援 text 和 target");
                    if(o.has("target")) require(o.get("target") instanceof String && !o.getString("target").isEmpty(),"目標不可空白");
                    links[i]=o.optString("target","");
                    require(links[i].matches("|#[a-zA-Z][a-zA-Z0-9_-]{0,39}"),"點擊目標只能是頁內 #id");
                } else lines[i]=fill(row,data);
            }
        }
    }

    static void require(boolean ok,String msg) throws JSONException {
        if (!ok) throw new JSONException(msg);
    }

    private static String color(JSONObject c,String key,String fallback) throws JSONException {
        String value=c.optString(key,fallback);
        require(value.matches("#[0-9A-Fa-f]{6}"),"色碼請使用 #RRGGBB");
        return value;
    }

    private static String expand(JSONObject c,String key,JSONObject data) throws JSONException {
        return fill(c.get(key),data);
    }

    private static String fill(Object raw,JSONObject data) throws JSONException {
        require(raw instanceof String && raw.toString().length()<=180,"請提供 180 字元內的文字");
        Matcher m=FIELD.matcher((String)raw);
        StringBuffer out=new StringBuffer();
        while (m.find()) {
            Object value=data.opt(m.group(1));
            require(value instanceof Number || value instanceof Boolean || value instanceof String,
                    "資料缺少純文字或數字欄位 "+m.group(1));
            require(value.toString().length()<=180,"資料欄位過長");
            m.appendReplacement(out,Matcher.quoteReplacement(value.toString()));
        }
        String value=m.appendTail(out).toString();
        require(value.length()<=180,"卡片文字過長");
        return value;
    }

    String label() {
        String mark;
        switch(icon) {
            case "spark": mark="✦"; break;
            case "check": mark="✓"; break;
            case "clock": mark="◷"; break;
            case "star": mark="★"; break;
            case "rain": mark="☂"; break;
            case "sun": mark="☀"; break;
            default: return title;
        }
        return mark+"  "+title;
    }
}
