package dev.spacebox.widgettest;

import org.json.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.Assert.*;

public class GasTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private static final String URL="https://script.google.com/macros/s/demo-01/exec";
    private static final String TOKEN="simulated-credential-for-local-tests-only";
    private final Map<String,byte[]> remote=new LinkedHashMap<>();
    private int downloads;
    private boolean spoof;
    private Inbox inbox;
    private byte[] json;
    private GasApi api;
    @Before public void setup()throws Exception {
        inbox=new Inbox(temp.newFolder("cache"));
        json=Files.readAllBytes(Paths.get("../examples/Douliu-Live.json"));
        remote.put("f1",json);
        api=new GasApi(URL,"test-uuid",(url,body)->{
            assertEquals(URL,url);assertEquals("test-uuid",body.getString("deviceId"));
            assertEquals(1,body.getInt("v"));
            JSONObject out=new JSONObject().put("ok",true);
            if(body.getString("action").equals("pair")){
                assertFalse(body.has("token"));
                if("001234".equals(body.getString("code")))return out.put("token",TOKEN);
                return out.put("ok",false).put("error","INVALID_CODE");
            }
            assertFalse(body.has("code"));
            if(!TOKEN.equals(body.getString("token")))return out.put("ok",false).put("error","REVOKED");
            if(body.getString("action").equals("list")){
                JSONArray list=new JSONArray();
                for(String id:remote.keySet()){
                    byte[] bytes=remote.get(id);
                    list.put(new JSONObject().put("fileId",id).put("name",id+(bytes[0]=='P'?".zip":".json"))
                        .put("sha256",GasApi.sha(bytes)));
                }
                return out.put("rooms",list);
            }
            assertEquals("download",body.getString("action"));downloads++;
            byte[] bytes=remote.get(body.getString("fileId"));
            assertEquals(GasApi.sha(bytes),body.getString("sha256"));
            return out.put("base64",Base64.getEncoder().encodeToString(spoof?new byte[]{1,2}:bytes));
        });
    }
    private JSONArray pull() throws Exception {
        return inbox.pull(api,TOKEN,Base64.getDecoder()::decode,()->{});
    }
    @Test public void pilotFileUpdatesWithoutExecutingHtml() throws Exception {
        byte[] pilot=Files.readAllBytes(Paths.get("../examples/Cloud-Check.json"));
        remote.put("f1",pilot);
        JSONObject row=pull().getJSONObject(0);
        Inbox.Candidate a=inbox.read(row.getString("hash"));
        assertEquals("01",a.pack.card.lines[0]);
        JSONObject ticket=new JSONObject().put("fileId","f1").put("signature",a.signature).put("trusted",true);
        String second=new String(pilot,StandardCharsets.UTF_8).replace("01","02").replace("第一批","第二批");
        remote.put("f1",second.getBytes(StandardCharsets.UTF_8));
        JSONObject changed=pull().getJSONObject(0);
        Inbox.Candidate b=inbox.read(changed.getString("hash"));
        assertTrue(Inbox.canAuto(ticket,changed,b));
        assertEquals("02",b.pack.card.lines[0]);
        assertEquals("第二批已收到",b.pack.card.lines[1]);
    }

    @Test public void pairAndAuth() throws Exception {
        assertEquals(TOKEN,api.pair("001234"));
        assertEquals("INVALID_CODE",assertThrows(GasApi.Problem.class,()->api.pair("wrong")).code);
        assertEquals("REVOKED",assertThrows(GasApi.Problem.class,()->api.list("expired")).code);
    }
    @Test public void trustedHostsOnly() throws Exception {
        assertThrows(GasApi.Problem.class,()->new GasApi(URL+"?code=1","x",null));
        assertThrows(GasApi.Problem.class,()->new GasApi(URL.replace("https","http"),"x",null));
        assertThrows(GasApi.Problem.class,()->new GasApi(URL.replace(".com/",".com.example.org/"),"x",null));
        assertThrows(GasApi.Problem.class,()->GasApi.replyUrl("https://accounts.google.com/login"));
        assertThrows(GasApi.Problem.class,()->GasApi.replyUrl("https://script.googleusercontent.com@evil.example/path"));
        assertEquals("script.googleusercontent.com",GasApi.replyUrl("https://script.googleusercontent.com/macros/echo?k=value").getHost());
    }
    @Test public void downloadOnlyChangesAndRetainOffline() throws Exception {
        remote.put("f2",Pack.normalize(new String(json,StandardCharsets.UTF_8).replace("douliu_feels","demo_zip").getBytes(StandardCharsets.UTF_8)));
        JSONArray first=pull();
        assertEquals(2,downloads);assertEquals("demo_zip",first.getJSONObject(1).getString("id"));
        pull();assertEquals(2,downloads);
        GasApi offline=new GasApi(URL,"d",(u,b)->{throw new IOException();});
        assertThrows(IOException.class,()->inbox.pull(offline,TOKEN,Base64.getDecoder()::decode,()->{}));
        String oldHash=first.getJSONObject(0).getString("hash");
        assertEquals("douliu_feels",inbox.read(oldHash).pack.card.id);
        remote.remove("f1");
        JSONArray current=pull();inbox.prune(current);
        assertEquals(1,current.length());
        assertThrows(IOException.class,()->inbox.read(oldHash));
    }
    @Test public void tamperDuplicateAndInvalid() throws Exception {
        spoof=true;
        assertEquals("HASH",pull().getJSONObject(0).getString("error"));
        spoof=false;
        remote.put("f2",json);
        remote.put("f3","{}".getBytes(StandardCharsets.UTF_8));
        JSONArray results=pull();
        for(int i=0;i<2;i++)assertEquals("DUPLICATE",results.getJSONObject(i).getString("error"));
        assertEquals("INVALID",results.getJSONObject(2).getString("error"));
    }
    @Test public void consentOnlyAppliesToSameSourceAndSameCode() throws Exception {
        JSONObject first=pull().getJSONObject(0);
        Inbox.Candidate original=inbox.read(first.getString("hash"));
        JSONObject receipt=new JSONObject().put("signature",original.signature).put("fileId","f1");
        JSONObject updated=Pack.json(new String(json,StandardCharsets.UTF_8));
        updated.getJSONObject("data").put("temp",27);
        remote.put("f1",updated.toString().getBytes(StandardCharsets.UTF_8));
        JSONObject row=pull().getJSONObject(0);
        Inbox.Candidate next=inbox.read(row.getString("hash"));
        assertFalse(Inbox.canAuto(receipt,row,next));
        receipt.put("trusted",true);
        assertTrue(Inbox.canAuto(receipt,row,next));
        assertEquals(2,downloads);
        assertFalse(Inbox.canAuto(receipt,new JSONObject(row.toString()).put("fileId","other"),next));
        updated.put("html","<h1>changed</h1>");
        assertFalse(Inbox.canAuto(receipt,row,new Inbox.Candidate(updated.toString().getBytes(StandardCharsets.UTF_8))));
        updated.put("html",original.pack.html);
        updated.getJSONObject("widget").getJSONObject("refresh").put("minutes",90);
        assertFalse(Inbox.canAuto(receipt,row,new Inbox.Candidate(updated.toString().getBytes(StandardCharsets.UTF_8))));
    }
}
