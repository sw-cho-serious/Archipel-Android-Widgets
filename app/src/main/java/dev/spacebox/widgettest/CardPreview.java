package dev.spacebox.widgettest;

import android.graphics.*;

/** Local-only thumbnail shared by cloud and desktop pickers. */
final class CardPreview {
    static Bitmap draw(Card card){
        try {
            if(card.sceneData!=null){
                Oxalis state=card.layers==null?new Oxalis(card.sceneData,java.util.Calendar.getInstance()):null;
                return SceneCanvas.bitmap(216,state,card.layers);
            }
            if(card.metric)return null;
            Bitmap b=Bitmap.createBitmap(216,150,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(b);
            Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
            pen.setStrokeCap(Paint.Cap.ROUND);
            pen.setStrokeWidth(8);
            int accent=SpaceWidget.contrast(card.accent,0xff84f2ca);
            for(int i=0;i<3;i++){
                float y=38+i*37;
                String item=card.lines[i];
                pen.setColor(accent);
                if(item.startsWith("✓")){
                    canvas.drawLine(30,y,37,y+7,pen);
                    canvas.drawLine(37,y+7,50,y-9,pen);
                }else canvas.drawCircle(40,y,7,pen);
                pen.setColor(0xc0ffffff);
                canvas.drawLine(70,y,120+Math.min(64,item.length()*5),y,pen);
            }
            return b;
        }catch(RuntimeException ignored){
            // A failed preview must never prevent binding.
            return null;
        }
    }

}
