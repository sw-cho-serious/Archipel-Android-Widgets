package dev.spacebox.widgettest;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.util.*;
import org.json.JSONObject;

/** Desktop-only visual check. Uses RoomArt coordinates without the Android runtime. */
public class Preview extends RoomArt {
    Graphics2D g;
    int stems,leaves,flowers;
    Preview(Graphics2D graphics){g=graphics;}
    Color color(int v){return new Color(v,true);}
    void rect(int c,double x,double y,double w,double h){
        g.setColor(color(c));g.fill(new Rectangle2D.Double(x,y,w,h));
    }
    void disc(int c,double x,double y,double r){
        g.setColor(color(c));g.fill(new Ellipse2D.Double(x-r,y-r,2*r,2*r));
    }
    void gradient(int top,int bottom){
        g.setPaint(new GradientPaint(0,36,color(top),0,336,color(bottom)));g.fillRect(120,36,480,300);
    }
    void glow(){
        g.setPaint(new RadialGradientPaint(55,285,146,new float[]{0,1},new Color[]{color(0x99ffcf74),color(0x00ffcf74)}));
        g.fillOval(-91,139,292,292);
    }
    void heart(int c,double x,double y,double r,double a){
        if(c==0xffffa3c3)flowers++;else leaves++;
        AffineTransform old=g.getTransform();
        g.translate(x,y);g.rotate(a);g.scale(r,r);
        Path2D p=new Path2D.Double();p.moveTo(0,.55);
        p.curveTo(-1,-.15,-.45,-.95,0,-.35);p.curveTo(.45,-.95,1,-.15,0,.55);
        g.setColor(color(c));g.fill(p);g.setTransform(old);
    }
    void stroke(int c,double w,double... q){
        if(c==0xff92dea2)stems++;
        g.setColor(color(c));g.setStroke(new BasicStroke((float)w,1,1));
        Path2D p=new Path2D.Double();p.moveTo(q[0],q[1]);
        if(q.length==4)p.lineTo(q[2],q[3]);
        if(q.length==6)p.quadTo(q[2],q[3],q[4],q[5]);
        if(q.length==8)p.curveTo(q[2],q[3],q[4],q[5],q[6],q[7]);
        g.draw(p);
    }
    void polygon(int c,double... q){
        Path2D p=new Path2D.Double();p.moveTo(q[0],q[1]);
        for(int i=2;i<q.length;i+=2)p.lineTo(q[i],q[i+1]);
        g.setColor(color(c));g.fill(p);
    }
    public static void main(String[] args)throws Exception{
        BufferedImage out=new BufferedImage(1000,1600,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x0b141e));g.fillRect(0,0,1000,1600);
        for(int i=0;i<8;i++){
            int hour=new int[]{9,12,14,17,10,22,13,21}[i];
            Calendar t=Calendar.getInstance(TimeZone.getTimeZone("Asia/Taipei"));
            t.clear();t.set(2026,11,14+Math.min(i,6),hour,0);
            JSONObject d=new JSONObject().put("sunrise","06:35").put("sunset","17:15")
                .put("uv_max",i==1||i==4?7:2).put("wind_speed_10m",i==4?65:6)
                .put("humidity",i==2?98:55).put("rain_prob_tomorrow",i==2||i==7?90:10)
                .put("precipitation",i==2||i==7?1:0);
            Oxalis s=new Oxalis(d,t);
            Graphics2D page=(Graphics2D)g.create(20+490*(i%2),15+395*(i/2),470,385);
            page.setColor(new Color(0x192938));page.fillRoundRect(0,0,470,382,32,32);
            page.setColor(new Color(0xa5f1be));page.setFont(new Font("Noto Sans CJK TC",Font.BOLD,22));
            page.drawString(s.weekday+"   /   "+s.stems+" 支",22,38);
            page.setColor(Color.WHITE);page.drawString(String.format("%02d:00",hour),378,38);
            page.translate(5,50);page.scale(.64,.64);
            Preview renderer=new Preview(page);renderer.draw(s);
            if(renderer.stems!=s.stems||renderer.leaves!=3*s.stems||renderer.flowers!=5*s.flowers)throw new AssertionError();
            page.dispose();
        }
        g.dispose();ImageIO.write(out,"png",new File(args[0]));
    }
}
