package dev.spacebox.widgettest;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** Client for the read-only GAS-API.md protocol. Error strings never include response bodies. */
final class GasApi {
    interface Transport { JSONObject post(String endpoint,JSONObject body) throws Exception; }
    interface Decode { byte[] decode(String base64); }
    static final class Problem extends IOException {
        final String code;
        Problem(String code){super(code);this.code=code;}
    }
    static final class Item {
        final String fileId,name,hash;
        Item(JSONObject r) throws Exception {
            fileId=r.getString("fileId");
            name=r.getString("name");
            hash=r.getString("sha256").toLowerCase(Locale.ROOT);
            if(!fileId.matches("[a-zA-Z0-9_-]{1,200}") || !hash.matches("[0-9a-f]{64}") ||
                name.length()>255 || !name.toLowerCase(Locale.ROOT).matches(".+[.](zip|json)"))
                throw new Problem("BAD_LIST");
        }
    }

    private final String endpoint,device;
    private final Transport transport;
    GasApi(String url,String device,Transport transport) throws Problem {
        if(!url.matches("https://script[.]google[.]com/macros/s/[a-zA-Z0-9_-]{1,400}/exec"))
            throw new Problem("ENDPOINT");
        this.endpoint=url;
        this.device=device;
        this.transport=transport;
    }

    private JSONObject call(String action,JSONObject body) throws Exception {
        JSONObject result=transport.post(endpoint,body.put("v",1).put("action",action).put("deviceId",device));
        if(!Boolean.TRUE.equals(result.opt("ok")))throw new Problem(result.optString("error","BAD_RESPONSE"));
        return result;
    }
    String pair(String code) throws Exception {
        Object token=call("pair",new JSONObject().put("code",code)).get("token");
        if(!(token instanceof String) || ((String)token).trim().length()<32 || ((String)token).length()>512)
            throw new Problem("BAD_TOKEN");
        return (String)token;
    }

    List<Item> list(String token) throws Exception {
        JSONArray rows=call("list",new JSONObject().put("token",token)).getJSONArray("rooms");
        if(rows.length()>100)throw new Problem("BAD_LIST");
        Set<String> seen=new HashSet<>();
        List<Item> result=new ArrayList<>();
        for(int i=0;i<rows.length();i++){
            Item entry=new Item(rows.getJSONObject(i));
            if(!seen.add(entry.fileId))throw new Problem("BAD_LIST");
            result.add(entry);
        }
        return result;
    }

    byte[] download(String token,Item item,Decode decoder) throws Exception {
        JSONObject result=call("download",new JSONObject().put("token",token)
                .put("fileId",item.fileId).put("sha256",item.hash));
        String raw=result.getString("base64");
        if(raw.length()>1398104)throw new Problem("TOO_LARGE");
        byte[] bytes=decoder.decode(raw);
        verify(item.hash,bytes);
        return bytes;
    }

    static void verify(String hash,byte[] bytes) throws Exception {
        if(bytes.length>1048576)throw new Problem("TOO_LARGE");
        if(!hash.equals(sha(bytes)))throw new Problem("HASH");
    }
    static String sha(byte[] bytes) throws Exception {
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(bytes);
        StringBuilder out=new StringBuilder();
        for(byte b:digest)out.append(Integer.toHexString(256+(b&255)).substring(1));
        return out.toString();
    }

    static URL replyUrl(String location) throws Exception {
        if(location==null)throw new Problem("REDIRECT");
        URI uri=new URI(location);
        if(!"https".equals(uri.getScheme()) || !"script.googleusercontent.com".equalsIgnoreCase(uri.getHost())
            || uri.getUserInfo()!=null || (uri.getPort()!=-1 && uri.getPort()!=443))
            throw new Problem("REDIRECT");
        return uri.toURL();
    }

    static JSONObject post(String endpoint,JSONObject body) throws Exception {
        URL url=new URL(endpoint);
        for(int hop=0;hop<2;hop++){
            HttpsURLConnection conn=(HttpsURLConnection)url.openConnection();
            try {
                conn.setRequestProperty("Accept","application/json");
                conn.setConnectTimeout(12000);
                conn.setReadTimeout(30000);
                conn.setInstanceFollowRedirects(false);
                conn.setUseCaches(false);
                if(hop==0){
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type","application/json; charset=UTF-8");
                    byte[] bytes=body.toString().getBytes(StandardCharsets.UTF_8);
                    conn.setFixedLengthStreamingMode(bytes.length);
                    try(OutputStream output=conn.getOutputStream()){output.write(bytes);}
                }else conn.setRequestMethod("GET");
                int status=conn.getResponseCode();
                if(hop==0 && (status==302 || status==303)){
                    url=replyUrl(conn.getHeaderField("Location"));
                    continue;
                }
                if(status!=200)throw new Problem(status==429?"RATE_LIMITED":"HTTP");
                try(InputStream input=conn.getInputStream()){
                    ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                    byte[] buffer=new byte[8192];
                    int n;
                    while((n=input.read(buffer))!=-1){
                        if(bytes.size()+n>1600000)throw new Problem("TOO_LARGE");
                        bytes.write(buffer,0,n);
                    }
                    String text=bytes.toString("UTF-8").trim();
                    if(!text.startsWith("{"))throw new Problem("BAD_RESPONSE");
                    return Pack.json(text);
                }
            } finally {conn.disconnect();}
        }
        throw new Problem("REDIRECT");
    }
}
