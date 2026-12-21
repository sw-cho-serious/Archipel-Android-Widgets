package dev.spacebox.widgettest;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
public class Gallery {
    public static void main(String[] args)throws Exception{
        BufferedImage out=new BufferedImage(1500,1740,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x0B171F));g.fillRect(0,0,1500,1740);
        String[] labels={"港邊工廠　／　白天 · 13 盞","港邊工廠　／　夜班 · 24 盞","鹿眠湖　／　春","鹿眠湖　／　夏夜","鹿眠湖　／　秋雨","鹿眠湖　／　冬雪"};
        for(int i=0;i<6;i++){
            String name=i<2?"spark_lamp_works":"muse_lake";
            JSONObject root=new JSONObject(new String(Files.readAllBytes(Paths.get("examples/"+name+".json")),"UTF-8"));
            JSONObject data=root.getJSONObject("data");
            if(i==1)data.put("lights",24);
            if(i==4)data.put("rain",1);
            Calendar t=Calendar.getInstance();
            t.set(2026,new int[]{2,2,2,5,8,11}[i],13,i==1||i==3?21:10,0);
            Layers layers=new Layers(root.getJSONObject("widget").getJSONObject("scene"),data,t);
            Graphics2D page=(Graphics2D)g.create(20+740*(i%2),20+575*(i/2),720,550);
            page.setColor(new Color(i<2?0x112437:0x132E35));page.fillRoundRect(0,0,720,550,40,40);
            page.setColor(new Color(i<2?0xffd98c:0xa5ecd6));page.setFont(new Font("Noto Sans CJK TC",Font.BOLD,28));
            page.drawString(labels[i],26,50);page.translate(0,53);
            layers.draw(new Preview(page));page.dispose();
        }
        g.dispose();ImageIO.write(out,"png",new File(args[0]));
    }
}
