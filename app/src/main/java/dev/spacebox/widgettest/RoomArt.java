package dev.spacebox.widgettest;

import static java.lang.Math.*;

/** Fixed artwork in the original 720x500 coordinates. Only numeric inputs control the scene. */
abstract class RoomArt {
    abstract void rect(int color,double x,double y,double w,double h);
    abstract void disc(int color,double x,double y,double radius);
    abstract void gradient(int top,int bottom);
    abstract void glow();
    abstract void heart(int color,double x,double y,double radius,double angle);
    // Each additional pair adds a control point: line, quadratic, or cubic.
    abstract void stroke(int color,double width,double... points);
    abstract void polygon(int color,double... points);
    private static double random(int i,int seed){
        double v=sin(i*127.1+seed*311.7)*43758.5453;
        return v-floor(v);
    }
    private static final int[] LEAVES={0xff57c98a,0xff319963,0xff90e4aa};

    final void draw(Oxalis s){
        boolean day=s.sky==Oxalis.Sky.DAY,night=s.sky==Oxalis.Sky.NIGHT;
        gradient(day?0xff70bdf2:night?0xff101e34:0xff455889,
                 day?0xffe1f6ff:night?0xff364d67:0xffffac6a);
        if(day){
            disc(0xffffd94d,500,105,34);
            if(s.rays) for(int i=0;i<8;i++){
                double a=i*PI/4,r=58+s.uv*2;
                stroke(0xffffbf32,5,500+44*cos(a),105+44*sin(a),500+r*cos(a),105+r*sin(a));
            }
        }else if(night){
            for(int i=0;i<19;i++)disc(0xffdce9ff,145+random(i,21)*310,50+random(i,19)*112,1.7);
            // Trace the bright limb and the elliptical terminator, reversing at full moon.
            disc(0xff263951,512,102,32);
            double[] moon=new double[132];
            for(int i=0;i<=32;i++){
                double a=PI*i/32,dx=(s.age<Oxalis.PERIOD/2?1:-1)*32*sin(a);
                moon[2*i]=512+dx;
                moon[130-2*i]=512+dx*(1-2*s.illumination);
                moon[2*i+1]=moon[131-2*i]=102-32*cos(a);
            }
            polygon(0xfffff3cc,moon);
        }else disc(0xffffbb66,467,196,29);
        for(int i=0;i<9;i++){
            int bx=128+51*i;
            double h=38+random(i,3)*66;
            rect(day?0xff7193a4:0xff243449,bx,300-h,43,h);
            for(int k=0;k<6;k++)if(random(i,k+11)>.48)
                rect(day?0xffb4d0dc:0xfff3c176,bx+6+k%3*12,308-h+k/3*15,5,7);
        }
        rect(day?0xff83bd69:night?0xff254737:0xff476d56,120,299,480,37);
        if(s.fog>0)rect(((int)round(255*s.fog)<<24)|0xe6f0f8,120,36,480,300);
        if(s.raining)for(int i=0;i<70;i++){
            double rx=130+random(i,7)*460,ry=45+random(i,8)*262;
            stroke(0xb3d9edff,2.7,rx,ry,rx-4,ry+14);
        }
        for(int i=0;i<=8;i++)rect(0xc4dce4eb,118+i*60,36,4,300);
        rect(0xdcdce4eb,120,182,480,5);
        rect(0xff995d38,108,24,504,14);
        rect(0xff79462c,104,334,512,14);
        for(int x:new int[]{86,600}){
            rect(0xffb85c38,x,24,34,329);
            rect(0xffd88351,x+5,24,6,329);
            rect(0xff913f2a,x+23,24,6,329);
        }
        if(night)glow();
        rect(0xff82766b,52,300,6,120);
        rect(0xff514948,32,416,46,6);
        polygon(night?0xffffda85:0xffccac82,22,300,88,300,69,249,41,249);
        rect(0xff8d5431,90,424,540,16);
        rect(0xffd29059,90,424,540,4);
        for(int x:new int[]{120,586})rect(0xff73432c,x,440,14,52);
        stroke(0xffbf4633,6,506,398,536,389,536,420,506,418);
        rect(0xffde5038,468,392,44,32);
        for(int x:new int[]{480,494})stroke(0xbfffffff,3,x,386,x-7,372,x+7,364,x,353);
        rect(0xff493324,248,374,158,12);
        // One continuous stalk per plant, with staggered leaf clusters to keep seven countable.
        double bend=min(75,s.wind*.7);
        for(int j=0;j<s.stems;j++){
            double offset=j-(s.stems-1)/2.0,bx=327+offset*20;
            double tx=327+offset*57+bend,ty=208+abs(offset)*14+(j%2==0?0:55);
            stroke(0xff174832,7,bx,378,(bx+tx)/2-6,308,tx,ty);
            stroke(0xff92dea2,3.8,bx,378,(bx+tx)/2-6,308,tx,ty);
            double size=27+random(j,5)*6;
            for(int k=0;k<3;k++){
                double angle=-PI/2+(k-1)*2*PI/3*(1-s.fold)+s.fold*(PI+(k-1)*.39);
                heart(LEAVES[(j+k)%3],tx+cos(angle)*size*.56,ty+sin(angle)*size*.56,size,angle+PI/2);
            }
        }
        for(int f=0;f<s.flowers;f++){
            double offset=s.stems==5?0:s.stems==6?-.5:f==0?-1:1;
            double x=327+offset*57+bend,y=171+abs(offset)*14;
            stroke(0xff66ae72,3,x,y+37,x,y);
            for(int k=0;k<5;k++){
                double a=k*2*PI/5;
                heart(0xffffa3c3,x+cos(a)*10,y+sin(a)*10,14,a+PI/2);
            }
            disc(0xffffd166,x,y,5);
        }
        polygon(0xffb66a44,248,390,406,390,396,424,258,424);
        rect(0xffdc8559,240,382,174,14);
        if(s.umbrella){
            stroke(0xffccd1d9,5,667,350,667,445);
            stroke(0xffccd1d9,5,667,445,667,462,647,462,647,445);
            polygon(0xffed514c,628,393,635,374,651,361,667,358,683,361,699,374,706,393,687,388,667,393,647,388);
            stroke(0xffb42c3d,3,647,388,650,363,667,358);
            stroke(0xffb42c3d,3,687,388,684,363,667,358);
        }
    }
}
