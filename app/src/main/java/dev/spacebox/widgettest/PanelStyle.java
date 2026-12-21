package dev.spacebox.widgettest;

final class PanelStyle {
    static final int BLACK = 128;
    static int transparency(int style){ return Math.min(100,style & 127); }
    static int color(int original,int style){
        int rgb=(style & BLACK)==0 ? original & 0xffffff : 0;
        int alpha=Math.round(255*(100-transparency(style))/100f);
        return (alpha << 24) | rgb;
    }
}
