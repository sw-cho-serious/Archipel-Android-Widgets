package dev.spacebox.widgettest;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Deterministic, data-free launcher artwork generated from the bundled Vesper scene. */
public class WidgetPreview {
    static void ridge(Graphics2D g, int color, int... ys){
        Path2D path=new Path2D.Double();
        path.moveTo(0,400);
        for(int i=0;i<ys.length;i++)path.lineTo(i*720.0/(ys.length-1),ys[i]);
        path.lineTo(720,400);
        path.closePath();
        g.setColor(new Color(color));
        g.fill(path);
    }
    public static void main(String[] args)throws Exception{
        BufferedImage b=new BufferedImage(720,400,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new LinearGradientPaint(0,0,0,400,new float[]{0,.6f,1},
                new Color[]{new Color(0x101D43),new Color(0x445BA2),new Color(0xF1AD97)}));
        g.fillRect(0,0,720,400);
        Random rng=new Random(27);
        for(int i=0;i<95;i++){
            int x=rng.nextInt(720),y=rng.nextInt(246),r=rng.nextInt(3)+1;
            g.setColor(new Color(255,253,219,90+rng.nextInt(150)));g.fillOval(x,y,r,r);
        }
        g.setPaint(new RadialGradientPaint(565,85,107,new float[]{0,1},new Color[]{new Color(0x60FFE9AF,true),new Color(0x00FFE9AF,true)}));
        g.fillRect(455,0,220,200);
        ridge(g,0x606EAB,210,157,238,217,264,201,253,215,164,225);
        ridge(g,0x364C87,198,259,223,293,319,260,288,244,180);
        ridge(g,0x223967,241,287,338,322,355,333,279,307,239);
        ridge(g,0x142746,324,352,375,394,373,351,305);
        byte[] raw=Files.readAllBytes(Paths.get("app/src/main/assets/islands/archipel_vesper.json"));
        Pack p=Pack.parse(new ByteArrayInputStream(Pack.normalize(raw)));
        Calendar time=Calendar.getInstance();
        time.set(2026,9,15,22,0);
        Graphics2D art=(Graphics2D)g.create();
        art.translate(115,15);art.scale(.68,.68);
        org.json.JSONObject scene=p.config.getJSONObject("scene");
        org.json.JSONArray marks=scene.getJSONArray("layers");
        for(int i=0;i<marks.length();i++){
            org.json.JSONObject mark=marks.getJSONObject(i);
            org.json.JSONArray xy=mark.getJSONArray("points");
            if("widget".equals(mark.optString("scope")) && "circle".equals(mark.optString("shape")) && xy.getInt(0)==536)xy.put(0,662);
        }
        new Layers(scene,p.data,time).draw(new Preview(art));
        art.dispose();
        g.setComposite(AlphaComposite.DstIn);
        BufferedImage mask=new BufferedImage(720,400,BufferedImage.TYPE_INT_ARGB);
        Graphics2D m=mask.createGraphics();
        m.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        m.fillRoundRect(0,0,720,400,88,88);m.dispose();
        g.drawImage(mask,0,0,null);g.dispose();
        ImageIO.write(b,"png",new File("app/src/main/res/drawable-xhdpi/island_preview.png"));
    }
}
