package dev.spacebox.widgettest;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Validated downloads remain inert until the user approves them. */
final class Inbox {
    interface Check { void run() throws Exception; }
    static final class Candidate {
        final byte[] zip;
        final Pack pack;
        final String signature;
        Candidate(byte[] raw) throws Exception {
            zip=Pack.normalize(raw);
            pack=Pack.parse(new ByteArrayInputStream(zip));
            signature=GasApi.sha((GasApi.sha(pack.html.getBytes(StandardCharsets.UTF_8))+
                    pack.config.toString()).getBytes(StandardCharsets.UTF_8));
        }
    }
    private final File dir;
    Inbox(File dir){this.dir=dir;}

    private File path(String hash) throws IOException {
        if(!hash.matches("[0-9a-f]{64}"))throw new IOException();
        return new File(dir,hash);
    }
    Candidate read(String hash) throws Exception {
        byte[] bytes;
        try(FileInputStream in=new FileInputStream(path(hash))){bytes=Library.read(in);}
        GasApi.verify(hash,bytes);
        return new Candidate(bytes);
    }
    private void save(String hash,byte[] bytes) throws IOException {
        if(!dir.isDirectory() && !dir.mkdirs())throw new IOException();
        File tmp=File.createTempFile("pending","tmp",dir);
        try {
            try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);}
            if(!tmp.renameTo(path(hash)))throw new IOException();
        } finally {if(tmp.exists())tmp.delete();}
    }
    void prune(JSONArray rows) {
        Set<String> keep=new HashSet<>();
        for(int i=0;i<rows.length();i++)keep.add(rows.optJSONObject(i).optString("hash"));
        File[] files=dir.listFiles();
        if(files!=null)for(File f:files)if(!keep.contains(f.getName()))f.delete();
    }

    JSONArray pull(GasApi api,String token,GasApi.Decode decode,Check check) throws Exception {
        List<GasApi.Item> items=api.list(token);
        JSONArray rows=new JSONArray();
        Map<String,JSONObject> byId=new HashMap<>();
        for(GasApi.Item e:items){
            check.run();
            JSONObject row=new JSONObject().put("fileId",e.fileId).put("name",e.name).put("hash",e.hash);
            rows.put(row);
            try {
                Candidate next=null;
                if(path(e.hash).exists()){
                    try{next=read(e.hash);}catch(Exception ignored){}
                }
                if(next==null){
                    byte[] bytes=api.download(token,e,decode);
                    next=new Candidate(bytes);
                    check.run();
                    save(e.hash,bytes);
                }
                Card card=next.pack.card;
                row.put("id",card.id).put("i18n",next.pack.config.optJSONObject("i18n")).put("title",card.sourceTitle).put("metric",card.metric);
                JSONObject same=byId.put(card.id,row);
                if(same!=null){same.put("error","DUPLICATE");row.put("error","DUPLICATE");}
            } catch(GasApi.Problem ex){
                if(Arrays.asList("HASH","CHANGED","TOO_LARGE","NOT_FOUND").contains(ex.code))
                    row.put("error",ex.code);
                else throw ex;
            } catch(JSONException | IllegalArgumentException | java.util.zip.ZipException | java.io.EOFException ex){
                row.put("error","INVALID");
            }
        }
        return rows;
    }

    static boolean canAuto(JSONObject receipt,JSONObject row,Candidate candidate) {
        return !row.has("error") && receipt!=null && receipt.optBoolean("trusted")
                && receipt.optString("fileId").equals(row.optString("fileId"))
                && candidate.pack.card.id.equals(row.optString("id"))
                && candidate.signature.equals(receipt.optString("signature"));
    }
}
