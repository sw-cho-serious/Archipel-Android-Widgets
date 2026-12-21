package dev.spacebox.widgettest;

import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.util.*;
import org.json.JSONException;

final class Library {
    private static File file(Context c,String id) {
        if(!id.matches("[a-z][a-z0-9_-]{0,39}")) throw new IllegalArgumentException();
        return new File(c.getDir("works",Context.MODE_PRIVATE),id+".zip");
    }

    static List<String> ids(Context c) {
        List<String> result=new ArrayList<>(Arrays.asList(Rooms.IDS));
        String[] names=c.getDir("works",Context.MODE_PRIVATE).list();
        if(names!=null) {
            Arrays.sort(names);
            for(String n:names) if(n.endsWith(".zip")) result.add(n.substring(0,n.length()-4));
        }
        Studio.addDemos(result,Archipel.prefs(c).getStringSet("hiddenDemos",Collections.emptySet()));
        return result;
    }

    static Pack load(Context c,String id) throws IOException,JSONException {
        try(InputStream in=new AtomicFile(file(c,id)).openRead()) { return Pack.parse(in); }
        catch(FileNotFoundException missing){
            if(!Studio.DEMOS.contains(id)||!ids(c).contains(id))throw missing;
            try{return Studio.demo(c,id);}catch(Exception e){throw new IOException(e);}
        }
    }

    static byte[] read(InputStream in) throws IOException {
        if(in==null) throw new IOException("無法開啟檔案");
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buf=new byte[8192];
        int n;
        while((n=in.read(buf))!=-1) {
            if(out.size()+n>1024*1024) throw new IOException("ZIP 超過 1 MiB");
            out.write(buf,0,n);
        }
        return out.toByteArray();
    }

    static void install(Context c,Pack pack,byte[] bytes) throws IOException {
        synchronized(Live.class) {
            save(c,pack,bytes);
            Live.reset(c,pack.card.id);
        }
        if(Live.active(c,pack.card.id))Live.schedule(c,pack.card,true);
        SpaceWidget.refresh(c,new Rooms(c),pack.card.id);
    }

    static void remove(Context c,String id)throws IOException{
        if(Rooms.known(id))throw new IOException("內建作品無法移除");
        synchronized(Cloud.class){
            synchronized(Live.class){
                AtomicFile zip=new AtomicFile(file(c,id));
                if(Studio.DEMOS.contains(id)){
                    Set<String> hidden=new HashSet<>(Archipel.prefs(c).getStringSet("hiddenDemos",Collections.emptySet()));
                    hidden.add(id);
                    Archipel.prefs(c).edit().putStringSet("hiddenDemos",hidden).apply();
                }
                zip.delete();
                if(zip.getBaseFile().exists()||new File(zip.getBaseFile()+".bak").exists())throw new IOException("無法移除作品檔");
                Cloud.prefs(c).edit().remove("installed."+id).apply();
                org.json.JSONArray rows=Cloud.rows(c);
                for(int i=0;i<rows.length();i++){
                    org.json.JSONObject row=rows.optJSONObject(i);
                    if(row!=null&&id.equals(row.optString("id")))Cloud.skip(c,row,true);
                }
                c.getSharedPreferences("lobby-stars",0).edit().remove(id).apply();
                long gen=Live.cache(c).getLong(id+".generation",0);
                Live.reset(c,id);
                androidx.work.WorkManager.getInstance(c).cancelUniqueWork("now-"+id+"-"+gen);
                SpaceWidget.release(c,id);
                Live.stopUnused(c,id);
            }
        }
    }

    private static void save(Context c,Pack pack,byte[] bytes) throws IOException {
        AtomicFile dest=new AtomicFile(file(c,pack.card.id));
        FileOutputStream out=dest.startWrite();
        try {
            out.write(bytes);
            dest.finishWrite(out);
        } catch(IOException e) {
            dest.failWrite(out);
            throw e;
        }
    }
}
