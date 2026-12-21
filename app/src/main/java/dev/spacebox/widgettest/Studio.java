package dev.spacebox.widgettest;

import android.app.*;
import android.content.*;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.*;
import java.util.*;
import org.json.*;

final class Studio {
    static final List<String> DEMOS=Arrays.asList("archipel_vesper","archipel_grove","archipel_harbor");

    static void addDemos(List<String> list,Set<String> hidden){
        for(String id:DEMOS)if(!hidden.contains(id)&&!list.contains(id))list.add(id);
    }

    static Pack demo(Context c,String id)throws Exception{
        byte[] json=Rooms.read(c,"islands/"+id+".json").getBytes("UTF-8");
        Pack p=Pack.parse(new ByteArrayInputStream(Pack.normalize(json)));
        if(!p.card.id.equals(id))throw new IOException();
        return p;
    }

    static byte[] export(Pack pack)throws Exception{
        // Export original inputs only. Live cache, receipts and device state are separate.
        byte[] json=new JSONObject().put("widget",pack.config).put("data",pack.data)
                .put("html",pack.html).toString(2).getBytes("UTF-8");
        if(json.length>1024*1024)json=new JSONObject().put("widget",pack.config)
                .put("data",pack.data).put("html",pack.html).toString().getBytes("UTF-8");
        if(json.length>1024*1024)throw new IOException();
        Pack.parse(new ByteArrayInputStream(Pack.normalize(json)));
        return json;
    }

    static void share(Activity a,String id){
        if(Rooms.known(id)||!Library.ids(a).contains(id))return;
        new AlertDialog.Builder(a).setTitle(Lang.t("分享作品")+" · "+id)
            .setMessage(Lang.t("分享原始 HTML、資料和 API 網址。請先確認沒有私人內容或金鑰。"))
            .setNegativeButton(Lang.t("取消"),null).setPositiveButton(Lang.t("繼續"),(d,i)->new Thread(()->{
                try{
                    byte[] bytes=export(Library.load(a,id));
                    File dir=new File(a.getCacheDir(),"outgoing");
                    dir.mkdirs();
                    File[] old=dir.listFiles();
                    if(old!=null)for(File f:old)if(System.currentTimeMillis()-f.lastModified()>86400000L)f.delete();
                    File file=File.createTempFile(id+"-", ".json",dir);
                    try(FileOutputStream out=new FileOutputStream(file)){out.write(bytes);}
                    android.net.Uri uri=FileProvider.getUriForFile(a,a.getPackageName()+".exports",file);
                    Intent send=new Intent(Intent.ACTION_SEND).setType("application/json")
                        .putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    send.setClipData(ClipData.newRawUri(id,uri));
                    a.runOnUiThread(()->{
                        if(!a.isDestroyed()&&!a.isFinishing())a.startActivity(Intent.createChooser(send,Lang.t("分享作品")));
                    });
                }catch(Exception ex){a.runOnUiThread(()->Toast.makeText(a,Lang.t("分享失敗"),Toast.LENGTH_LONG).show());}
            }).start()).show();
    }

    static void prompt(Activity a){
        ClipboardManager clipboard=(ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("Archipel",Lang.t("用我的語言設計一座原創浮島。")+"\n"+Rooms.read(a,"creator.txt")));
        Toast.makeText(a,Lang.t("已複製創作指令"),Toast.LENGTH_SHORT).show();
    }
}
