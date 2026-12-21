package dev.spacebox.widgettest;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.Bundle;

/** Separate transparent bitmap so background opacity never dims the artwork. */
final class SceneCanvas extends RoomArt {
    private final Canvas canvas;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final Path leaf=new Path();
    private SceneCanvas(Bitmap b){
        canvas=new Canvas(b);
        canvas.scale(b.getWidth()/720f,b.getHeight()/500f);
        leaf.moveTo(0,.55f);
        leaf.cubicTo(-1,-.15f,-.45f,-.95f,0,-.35f);
        leaf.cubicTo(.45f,-.95f,1,-.15f,0,.55f);
        leaf.close();
    }

    static Bitmap render(Context c,int id,Oxalis state,Layers layers,int style){
        Bundle o=AppWidgetManager.getInstance(c).getAppWidgetOptions(id);
        boolean land=c.getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        int w=o.getInt(land?AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH:AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,320);
        int h=o.getInt(land?AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT:AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,170);
        android.util.DisplayMetrics dm=c.getResources().getDisplayMetrics();
        // Budget for both RemoteViews images, including on low-resolution phones.
        int cap=(int)Math.sqrt(Math.max(180*180,(dm.widthPixels*(double)dm.heightPixels*5-320*180*4)*.36));
        float desired=Display.crop(style)?Math.max(w,h*1.44f):Math.min(Display.full(style)?w:w*.59f,h*1.44f);
        int width=Math.min(Math.min(cap,1080),Math.max(180,Math.round(desired*dm.density)));
        return bitmap(width,state,layers);
    }

    static Bitmap bitmap(int width,Oxalis state,Layers layers){
        Bitmap result=Bitmap.createBitmap(width,Math.round(width/1.44f),Bitmap.Config.ARGB_8888);
        SceneCanvas canvas=new SceneCanvas(result);
        if(layers!=null)layers.draw(canvas);
        else canvas.draw(state);
        return result;
    }
    private Paint fill(int color){
        p.setStyle(Paint.Style.FILL);p.setColor(color);p.setShader(null);
        return p;
    }
    void rect(int color,double x,double y,double w,double h){
        canvas.drawRect((float)x,(float)y,(float)(x+w),(float)(y+h),fill(color));
    }
    void disc(int color,double x,double y,double radius){
        canvas.drawCircle((float)x,(float)y,(float)radius,fill(color));
    }
    void gradient(int top,int bottom){
        fill(Color.WHITE).setShader(new LinearGradient(0,36,0,336,top,bottom,Shader.TileMode.CLAMP));
        canvas.drawRect(120,36,600,336,p);
    }
    void glow(){
        fill(Color.WHITE).setShader(new RadialGradient(55,285,146,0x99ffcf74,0x00ffcf74,Shader.TileMode.CLAMP));
        canvas.drawCircle(55,285,146,p);
    }
    void heart(int color,double x,double y,double radius,double angle){
        canvas.save();canvas.translate((float)x,(float)y);
        canvas.rotate((float)Math.toDegrees(angle));canvas.scale((float)radius,(float)radius);
        canvas.drawPath(leaf,fill(color));canvas.restore();
    }
    void stroke(int color,double width,double... q){
        fill(color).setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth((float)width);
        path.rewind();path.moveTo((float)q[0],(float)q[1]);
        if(q.length==4)path.lineTo((float)q[2],(float)q[3]);
        if(q.length==6)path.quadTo((float)q[2],(float)q[3],(float)q[4],(float)q[5]);
        if(q.length==8)path.cubicTo((float)q[2],(float)q[3],(float)q[4],(float)q[5],(float)q[6],(float)q[7]);
        canvas.drawPath(path,p);
    }
    void polygon(int color,double... q){
        path.rewind();path.moveTo((float)q[0],(float)q[1]);
        for(int i=2;i<q.length;i+=2)path.lineTo((float)q[i],(float)q[i+1]);
        path.close();canvas.drawPath(path,fill(color));
    }
}
