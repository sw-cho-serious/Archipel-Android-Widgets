package dev.spacebox.widgettest;

import java.util.regex.*;

/** Accept only an opaque sRGB value returned by the local document. */
final class DetailColor {
    private static final Pattern RGB=Pattern.compile("\"rgb\\( *(\\d{1,3}) *, *(\\d{1,3}) *, *(\\d{1,3}) *\\)\"");
    static int parse(String value,int fallback){
        if(value==null || value.length()>40)return fallback;
        Matcher m=RGB.matcher(value);
        if(!m.matches())return fallback;
        int color=255;
        for(int i=1;i<=3;i++){
            int n=Integer.parseInt(m.group(i));
            if(n>255)return fallback;
            color=(color<<8)|n;
        }
        return color;
    }
}
