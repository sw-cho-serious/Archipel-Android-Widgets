package dev.spacebox.widgettest;

import java.util.*;
import java.util.regex.*;
import org.json.JSONObject;

/** Locale lookup is also used by headless widget renders. Never translate arbitrary room text. */
final class Lang {
    static final String[] tags={"en","zh-Hant","ja","ko","fr"};
    static final String[] names={"English","繁體中文","日本語","한국어","Français"};
    private static volatile String current="zh-Hant";
    private static final Map<String,String[]> phrases=new HashMap<>();
    private static Pattern pattern;
    static String tag(){return current;}
    static String resolve(String preferred,Locale system){
        if(Arrays.asList(tags).contains(preferred))return preferred;
        String code=system.getLanguage();
        if("zh".equals(code))return "zh-Hant";
        return Arrays.asList(tags).contains(code)?code:"en";
    }
    static void select(String preferred,Locale system){current=resolve(preferred,system);}
    static void load(String catalog){
        List<String> keys=new ArrayList<>();
        for(String row:catalog.split("\n")){
            if(row.isEmpty())continue;
            String[] values=row.split("\\|",-1);
            if(values.length!=5)throw new IllegalArgumentException(row);
            phrases.put(values[0],values);
            keys.add(values[0]);
        }
        Collections.sort(keys,(a,b)->Integer.compare(b.length(),a.length()));
        StringBuilder alternatives=new StringBuilder();
        for(String key:keys){
            if(alternatives.length()>0)alternatives.append('|');
            alternatives.append(Pattern.quote(key));
        }
        pattern=Pattern.compile("(?=[一-鿿])(?:"+alternatives+")");
    }
    static String t(String source){
        String lang=current;
        if(lang.equals("zh-Hant")||pattern==null)return source;
        int col=lang.equals("ja")?2:lang.equals("ko")?3:lang.equals("fr")?4:1;
        // Match only trusted app templates before injecting user data.
        Matcher m=pattern.matcher(source);
        StringBuffer out=new StringBuffer();
        while(m.find()){
            String[] values=phrases.get(m.group());
            m.appendReplacement(out,Matcher.quoteReplacement(values[col].isEmpty()?values[1]:values[col]));
        }
        return m.appendTail(out).toString();
    }
    static String title(JSONObject config,String original,String locale){
        JSONObject map=config.optJSONObject("i18n");
        if(map==null)return original;
        Object value=map.opt(locale);
        if(value==null&&locale.equals("zh-Hant"))value=map.opt("zh");
        if(!(value instanceof String))return original;
        String s=((String)value).trim();
        return s.isEmpty()||s.length()>80||s.contains("{{")||s.contains("\n")?original:s;
    }
}
