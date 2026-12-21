package dev.spacebox.widgettest;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import org.json.*;

final class Pack {
    static final int LIMIT=512*1024;
    final String html;
    final JSONObject data, config;
    final Card card;

    private Pack(String source,JSONObject data,JSONObject config) throws JSONException {
        html=source;
        this.data=data;
        this.config=config;
        card=new Card(config,data);
        Card.require(!Rooms.known(card.id),"不能取代內建作品");
        Card.require(!html.trim().isEmpty(),"缺少網頁內容");
    }

    static byte[] normalize(byte[] input) throws IOException,JSONException {
        if(input.length>=2 && input[0]=='P' && input[1]=='K')return input;
        JSONObject bundle=json(new String(input,StandardCharsets.UTF_8));
        Card.require(bundle.get("html") instanceof String,"需要 html、widget、data 三個欄位");
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(out)){
            for(String name:new String[]{"html","data","widget"}){
                String body=name.equals("html")?bundle.getString(name):bundle.getJSONObject(name).toString();
                zip.putNextEntry(new ZipEntry(name.equals("html")?"index.html":name+".json"));
                zip.write(body.getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    static Pack parse(InputStream stream) throws IOException, JSONException {
        Map<String,String> files=new HashMap<>();
        int left=LIMIT;
        try(ZipInputStream zip=new ZipInputStream(stream)) {
            ZipEntry entry;
            while((entry=zip.getNextEntry())!=null) {
                String path=entry.getName();
                Card.require(Arrays.asList("widget.json","data.json","index.html").contains(path)
                        && !files.containsKey(path),"ZIP 根目錄只可放 index.html、data.json、widget.json 各一份");
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                byte[] buf=new byte[8192];
                int n;
                while((n=zip.read(buf))!=-1) {
                    left-=n;
                    Card.require(left>=0,"解壓後超過 512 KiB");
                    bytes.write(buf,0,n);
                }
                String raw=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
                files.put(path,raw.startsWith("\uFEFF")?raw.substring(1):raw);
            }
        }
        Card.require(files.size()==3,"ZIP 根目錄需有三個檔案");
        return new Pack(files.get("index.html"),json(files.get("data.json")),json(files.get("widget.json")));
    }

    static JSONObject json(String raw) throws JSONException {
        int depth=0;
        char quote=0;
        for(int i=0;i<raw.length();i++) {
            char c=raw.charAt(i);
            if(quote!=0) {
                if(c=='\\') i++;
                else if(c==quote) quote=0;
            } else if(c=='"' || c==39) quote=c;
            else if(c=='{' || c=='[') Card.require(++depth<=24,"JSON 層數過多");
            else if(c=='}' || c==']') Card.require(--depth>=0,"JSON 格式錯誤");
        }
        Card.require(depth==0 && quote==0,"JSON 格式錯誤");
        JSONTokener t=new JSONTokener(raw);
        Object value=t.nextValue();
        Card.require(value instanceof JSONObject && t.nextClean()==0,"請使用 JSON 物件");
        return (JSONObject)value;
    }
}
