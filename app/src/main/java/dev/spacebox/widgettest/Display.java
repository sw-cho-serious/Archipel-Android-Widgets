package dev.spacebox.widgettest;

/** Low byte is the V0.3 background. Upper bits belong to this installed widget only. */
final class Display {
    static final int MIXED=0, TEXT=1, ART=2, OVERLAY=3;
    static final int TITLE=1<<10, TOOLS=1<<11, TIME=1<<12, CROP=1<<13, CUSTOM=1<<14;
    static final int BACKGROUND=255;
    static final String[] labels={"圖文","純文字","純場景","極簡浮字"};
    static int parse(String name){
        switch(name){
            case "mixed":return MIXED;
            case "text":return TEXT;
            case "art":return ART;
            case "overlay":return OVERLAY;
            default:return -1;
        }
    }
    static int choose(int style,int mode){
        int flags=mode==OVERLAY||mode==ART?TITLE|TOOLS|TIME:0;
        return CUSTOM|(style&BACKGROUND)|(mode<<8)|flags|(mode>=ART?style&CROP:0);
    }
    static int effective(int saved,Card card){
        if((saved&CUSTOM)==0)return choose(saved,card.defaultMode);
        if(card.sceneData==null && mode(saved)!=TEXT)return choose(saved,TEXT);
        return saved;
    }
    static int mode(int style){return (style>>8)&3;}
    static int background(int style,int color){return (style&~BACKGROUND)|(color&BACKGROUND);}
    static boolean show(int style,int flag){return mode(style)!=ART && (style&flag)==0;}
    static boolean full(int style){return mode(style)>=ART;}
    static boolean crop(int style){return full(style) && (style&CROP)!=0;}
}
