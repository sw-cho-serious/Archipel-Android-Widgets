package dev.spacebox.widgettest;

import java.util.*;
import org.json.*;
import static dev.spacebox.widgettest.Card.require;

/** Compile a bounded, flat scene into drawing operations. No expressions, URLs or asset loading. */
final class Layers {
    static final String KIND="layers";
    private static final String FIELD="[a-zA-Z0-9_]{1,48}";
    private final ArrayList<Mark> marks=new ArrayList<>();
    final JSONObject values;
    private final int season;

    private static void keys(JSONObject obj,String names)throws JSONException{
        for(Iterator<String> it=obj.keys();it.hasNext();){
            String k=it.next();
            require(names.contains("|"+k+"|") && !k.contains("|"),"未知場景參數 "+k);
        }
    }
    private static String field(Object name)throws JSONException{
        require(name instanceof String && name.toString().matches(FIELD),"場景欄位名稱不正確");
        return (String)name;
    }
    private static double number(Object v,double lo,double hi)throws JSONException{
        require(v instanceof Number,"場景座標及尺寸須為數字");
        double n=((Number)v).doubleValue();
        require(n>=lo && n<=hi,"場景數字超出範圍");
        return n;
    }
    private static int integer(Object v,int min,int max)throws JSONException{
        double n=number(v,min,max);
        require(n==(int)n,"重複次數及欄數須為整數");
        return (int)n;
    }
    private static int hex(Object raw)throws JSONException{
        require(raw instanceof String && raw.toString().matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?"),"色碼須為 #RRGGBB 或 #AARRGGBB");
        String s=raw.toString().substring(1);
        return (int)Long.parseLong(s.length()==6?"ff"+s:s,16);
    }
    private int color(Object raw)throws JSONException{
        if(!(raw instanceof JSONArray))return hex(raw);
        JSONArray palette=(JSONArray)raw;
        require(palette.length()==4,"四季色票依序為春夏秋冬");
        int c=0;
        for(int i=0;i<4;i++){
            int item=hex(palette.get(i));
            if(i==season)c=item;
        }
        return c;
    }
    private boolean test(JSONObject cond)throws JSONException{
        keys(cond,"|field|op|value|");
        Object actual=values.opt(field(cond.get("field"))),expected=cond.get("value");
        String op=cond.getString("op");
        require(op.matches("eq|ne|gt|gte|lt|lte"),"未知場景條件");
        require(expected instanceof Number || expected instanceof Boolean ||
                (expected instanceof String && expected.toString().length()<=80),"場景條件值錯誤");
        boolean equality=op.equals("eq")||op.equals("ne");
        require(equality||expected instanceof Number,"大小比較需要數字");
        if(actual==null || actual==JSONObject.NULL || actual instanceof JSONObject || actual instanceof JSONArray)return false;
        if(expected instanceof Number){
            if(!(actual instanceof Number))return false;
            double a=((Number)actual).doubleValue(),b=((Number)expected).doubleValue();
            switch(op){
                case "gt":return a>b;
                case "gte":return a>=b;
                case "lt":return a<b;
                case "lte":return a<=b;
                case "eq":return a==b;
                default:return a!=b;
            }
        }
        return expected.equals(actual)==op.equals("eq");
    }

    Layers(JSONObject scene,JSONObject data,Calendar now)throws JSONException{
        this(scene,data,now,null);
    }
    // Only map renders omit explicitly tagged sky layers and known legacy skies.
    Layers(JSONObject scene,JSONObject data,Calendar now,String mapId)throws JSONException{
        keys(scene,"|kind|layers|season_field|");
        values=new JSONObject();
        for(Iterator<String> it=data.keys();it.hasNext();){
            String k=it.next();values.put(k,data.get(k));
        }
        int month=now.get(Calendar.MONTH)+1,hour=now.get(Calendar.HOUR_OF_DAY);
        String seasons="春夏秋冬";
        String override=scene.has("season_field")?data.optString(field(scene.get("season_field")),""):"";
        season=override.length()==1 && seasons.contains(override)?seasons.indexOf(override):(month%12+9)%12/3;
        int dow=(now.get(Calendar.DAY_OF_WEEK)+5)%7+1;
        double age=(now.getTimeInMillis()-Oxalis.NEW_MOON)/86400000.0;
        values.put("_year",now.get(Calendar.YEAR)).put("_month",month).put("_day",now.get(Calendar.DAY_OF_MONTH))
                .put("_hour",hour).put("_weekday",dow).put("_night",hour<6||hour>=18)
                .put("_season",seasons.substring(season,season+1))
                .put("_moon",Math.round(50-50*Math.cos(2*Math.PI*age/Oxalis.PERIOD)));
        JSONArray list=scene.getJSONArray("layers");
        require(list.length()>=1 && list.length()<=256,"場景限 1 到 256 層");
        int budget=0;
        int prefix=mapId==null?0:skyPrefix(mapId,list);
        for(int i=0;i<list.length();i++)if(list.getJSONObject(i).has("scope")){prefix=0;break;}
        for(int i=0;i<list.length();i++){
            try{
                JSONObject l=list.getJSONObject(i);
                boolean skip=mapId!=null&&(i<prefix||"widget".equals(l.optString("scope")));
                budget+=compile(l,skip);
            }
            catch(JSONException e){throw new JSONException("圖層 "+(i+1)+" · "+e.getMessage());}
            require(budget<=768,"展開上限合計不可超過 768 個圖形");
        }
    }

    private static int skyPrefix(String id,JSONArray list)throws JSONException{
        String first=list.getJSONObject(0).getJSONArray("points").toString();
        if((id.equals("mini_factory")||id.equals("mini_factory_v07_test"))&&first.equals("[360,56,52]")&&list.length()>22)return 22;
        if(id.equals("desktop_forest")&&first.equals("[600,100,36]")&&list.length()>7)return 7;
        if(id.equals("baishuihu_harbor_v07")&&first.equals("[560,82,52]")&&list.length()>17)return 17;
        if((id.equals("codex_vesper_port")||id.equals("vesper_stitch_trio"))&&first.equals("[513,111,94]")&&list.length()>13)return 13;
        if(id.equals("space_world_beacon")&&first.equals("[365,216,194]")&&list.length()>17)return 17;
        return 0;
    }
    private int compile(JSONObject layer,boolean skip)throws JSONException{
        keys(layer,"|shape|color|points|width|when|repeat|scope|");
        require(!layer.has("scope")||"all".equals(layer.opt("scope"))||"widget".equals(layer.opt("scope")),"scope 限 all 或 widget");
        String shape=layer.getString("shape");
        JSONArray points=layer.getJSONArray("points");
        int n=points.length();
        require(shape.equals("rect")&&n==4 || shape.equals("circle")&&n==3 ||
                shape.equals("polygon")&&n>=6&&n<=48&&n%2==0 ||
                shape.equals("line")&&(n==4||n==6||n==8),"圖形或座標數量不正確");
        double[] p=new double[n];
        for(int i=0;i<n;i++)p[i]=number(points.get(i),-1440,1440);
        if(shape.equals("rect"))require(p[2]>0&&p[3]>0,"矩形尺寸須為正數");
        if(shape.equals("circle"))require(p[2]>0,"半徑須為正數");
        require(!layer.has("width") || shape.equals("line"),"只有線條能設 width");
        double width=layer.has("width")?number(layer.get("width"),1,80):3;
        int ink=color(layer.get("color"));
        boolean visible=true;
        if(layer.has("when")){
            JSONArray conditions=layer.getJSONArray("when");
            require(conditions.length()>0 && conditions.length()<=8,"條件限 1 到 8 個");
            for(int i=0;i<conditions.length();i++)visible &= test(conditions.getJSONObject(i));
        }
        int count=1,cap=1,columns=1;
        double dx=0,dy=0;
        if(layer.has("repeat")){
            JSONObject r=layer.getJSONObject("repeat");
            keys(r,"|count|max|columns|dx|dy|");
            cap=integer(r.get("max"),1,96);
            columns=r.has("columns")?integer(r.get("columns"),1,96):cap;
            Object source=r.get("count");
            if(source instanceof String){
                Object v=values.opt(field(source));
                count=v instanceof Number?(int)Math.max(0,Math.min(cap,((Number)v).doubleValue())):0;
            }else count=integer(source,0,cap);
            if(r.has("dx"))dx=number(r.get("dx"),-720,720);
            if(r.has("dy"))dy=number(r.get("dy"),-500,500);
        }
        if(visible&&!skip)for(int k=0;k<count;k++){
            double[] q=p.clone();
            int end=shape.equals("rect")||shape.equals("circle")?2:n;
            for(int i=0;i<end;i+=2){
                q[i]+=dx*(k%columns);
                q[i+1]+=dy*(k/columns);
            }
            marks.add(new Mark(shape,ink,width,q));
        }
        return cap;
    }
    int size(){return marks.size();}
    void draw(RoomArt art){
        for(Mark m:marks){
            double[] p=m.p;
            switch(m.shape){
                case "rect":art.rect(m.color,p[0],p[1],p[2],p[3]);break;
                case "circle":art.disc(m.color,p[0],p[1],p[2]);break;
                case "line":art.stroke(m.color,m.width,p);break;
                case "polygon":art.polygon(m.color,p);break;
            }
        }
    }
    private static final class Mark {
        final String shape;
        final int color;
        final double width;
        final double[] p;
        Mark(String shape,int color,double width,double[] p){
            this.shape=shape;this.color=color;this.width=width;this.p=p;
        }
    }
}
