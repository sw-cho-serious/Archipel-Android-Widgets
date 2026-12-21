package dev.spacebox.widgettest;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import org.json.*;
public class Exhibit {
 public static void main(String[] args)throws Exception{
  BufferedImage b=new BufferedImage(1440,720,BufferedImage.TYPE_INT_RGB);
  Graphics2D g=b.createGraphics();
  g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  g.setPaint(new GradientPaint(0,0,new Color(0x102344),0,720,new Color(0x46597D)));
  g.fillRect(0,0,1440,720);
  g.setColor(new Color(0xebf5ff));g.setFont(new Font("Serif",Font.BOLD,64));
  g.drawString("Archipel",68,98);
  g.setFont(new Font("SansSerif",Font.PLAIN,25));
  g.drawString("Three islands   /   One home screen",70,149);
  g.setFont(new Font("SansSerif",Font.BOLD,19));g.drawString("ANDROID     /     1.0 RC",1140,88);
  int n=0;
  for(String name:new String[]{"vesper","grove","harbor"}){
    Pack p=Pack.parse(new ByteArrayInputStream(Pack.normalize(Files.readAllBytes(Paths.get("app/src/main/assets/islands/archipel_"+name+".json")))));
    for(int j=0;j<2;j++){
     Calendar c=Calendar.getInstance();c.set(2026,9,15,j==1?22:10,30);
     Layers layers=new Layers(p.config.getJSONObject("scene"),p.data,c);
     Graphics2D tile=(Graphics2D)g.create();tile.translate(12+n*472,184+j*229);tile.scale(.63,.44);
     tile.scale(.70,1);tile.translate(155,0);layers.draw(new Preview(tile));tile.dispose();
    }
    String title=p.card.sourceTitle;g.drawString(title,243+n*472-g.getFontMetrics().stringWidth(title)/2,674);n++;
  }
  ImageIO.write(b,"png",new File("exhibit.png"));
 }
}
