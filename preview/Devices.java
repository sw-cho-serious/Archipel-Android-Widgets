package dev.spacebox.widgettest;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Calendar;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;

public class Devices {
 public static void main(String[] args)throws Exception{
  BufferedImage b=new BufferedImage(1440,780,BufferedImage.TYPE_INT_RGB);
  Graphics2D g=b.createGraphics();
  g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  g.setPaint(new GradientPaint(0,0,new Color(0xf3efe6),1440,780,new Color(0xc9d8ee)));
  g.fillRect(0,0,1440,780);
  String[] names={"grove","harbor","vesper"};
  String[] time={"08:15","16:30","22:45"};
  int[] top={0x508884,0xaf6469,0x172749},bottom={0xd6e9b2,0xffce91,0x788cca};
  for(int i=0;i<3;i++){
   Graphics2D d=(Graphics2D)g.create(); d.translate(150+i*410,60);
   d.setColor(new Color(0,20,55,24)); d.fillRoundRect(6,13,322,660,62,62);
   d.setColor(new Color(0x132034)); d.fillRoundRect(0,0,320,660,62,62);
   d.setPaint(new GradientPaint(0,0,new Color(top[i]),0,650,new Color(bottom[i])));
   d.fillRoundRect(9,9,302,642,50,50);
   d.setColor(new Color(0x132034));d.fillOval(154,21,12,12);
   d.setColor(Color.WHITE);d.setFont(new Font("SansSerif",0,60));
   d.drawString(time[i],160-d.getFontMetrics().stringWidth(time[i])/2,158);
   Pack p=Pack.parse(new ByteArrayInputStream(Pack.normalize(Files.readAllBytes(Paths.get("app/src/main/assets/islands/archipel_"+names[i]+".json")))));
   Calendar c=Calendar.getInstance(); c.set(2026,9,15,new int[]{8,16,22}[i],15+i*15);
   Graphics2D tile=(Graphics2D)d.create();tile.translate(16,243);tile.scale(.40,.40);
   new Layers(p.config.getJSONObject("scene"),p.data,c).draw(new Preview(tile));tile.dispose();
   d.setFont(new Font("SansSerif",1,16));String title=p.card.sourceTitle;
   d.setColor(new Color(0x182943));if(i==2)d.setColor(Color.WHITE);
   d.drawString(title,160-d.getFontMetrics().stringWidth(title)/2,495);
   d.fillRoundRect(112,626,96,4,4,4);d.dispose();
  }
  ImageIO.write(b,"png",new File("archipel_device_showcase.png"));
 }
}
