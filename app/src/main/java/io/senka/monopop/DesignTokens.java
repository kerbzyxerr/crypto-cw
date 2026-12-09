package io.senka.monopop;

import android.graphics.Color;
import me.tatarka.google.material.hct.Hct;

/** Immutable semantic ARGB snapshot. Opacity is applied to surface roles, never to text or art. */
final class DesignTokens {
    static final int OUTER=26, COMPACT_OUTER=22, LARGE_MODULE=18, MEDIUM_MODULE=14, SMALL_MODULE=10;
    static final int SPACE_XS=4, SPACE_SM=8, SPACE_MD=12, SPACE_LG=16, SPACE_XXL=20, SPACE_XL=24;
    static final int RADIUS_SM=SMALL_MODULE,RADIUS_MD=MEDIUM_MODULE,RADIUS_LG=OUTER;
    static final int TYPE_LABEL=12,TYPE_BODY=14,TYPE_TITLE=18,TYPE_DISPLAY=44;
    final int surface, raised, container, variant, accent, onAccent, secondary, onSecondary,
        text, textSecondary, textMuted, outline, track, disabled, positive, negative, warning, transparent;
    final boolean light;
    private DesignTokens(int[] v,boolean light){
        surface=v[0];raised=v[1];container=v[2];variant=v[3];accent=v[4];onAccent=v[5];
        secondary=v[6];onSecondary=v[7];text=v[8];textSecondary=v[9];textMuted=v[10];
        outline=v[11];track=v[12];disabled=v[13];positive=v[14];negative=v[15];warning=v[16];
        transparent=Color.TRANSPARENT;this.light=light;
    }
    private static final int[] DARK={0xff292c32,0xff3b414b,0xff30343c,0xff454b56,0xffc1cde0,
        0xff303744,0xffa9b5c8,0xff252b35,0xffeef0f4,0xffb9c3d2,0xff929aa7,0xff59616d,
        0xff454b56,0xff747b87,0xffa9d6bb,0xffe6aaa8,0xffe4c990};
    private static final int[] LIGHT={0xfff1f3f6,0xffe2e7ee,0xffe9edf3,0xffd8dfe8,0xff475b78,
        0xffffffff,0xff576a83,0xffffffff,0xff181d25,0xff414d5e,0xff596577,0xff788494,
        0xffc9d2dd,0xff8c96a3,0xff30684a,0xff9a4543,0xff806123};
    static DesignTokens graphite(boolean light){return new DesignTokens(light?LIGHT:DARK,light);}
    static DesignTokens create(int seed,boolean light,String mode,int intensity,String backdrop){
        return create(seed,seed,light,mode,intensity,backdrop);
    }
    static DesignTokens create(int seed,int companion,boolean light,String mode,int intensity,String backdrop){
        int[] base=light?LIGHT:DARK;
        if("Graphite".equals(mode)||intensity<=0)return withBackdrop(new DesignTokens(base,light),backdrop);
        Hct source=Hct.fromInt(seed), secondarySource=Hct.fromInt(companion);
        boolean neutral=source.getChroma()<8;
        double hue=source.getHue();
        double secondaryHue=neutral?hue:compatibleHue(hue,secondarySource.getHue(),secondarySource.getChroma());
        double neutralChroma=neutral?0:Math.min(7,source.getChroma()*.22);
        double primaryChroma=neutral?0:"Tonal".equals(mode)?Math.min(7,source.getChroma()*.3):Math.max(18,Math.min(32,source.getChroma()));
        double secondChroma=neutral?0:"Tonal".equals(mode)?Math.min(5,source.getChroma()*.2):Math.max(10,Math.min(22,secondarySource.getChroma()));
        int[] target={
            tone(hue,neutralChroma,light?94:15),tone(hue,neutral?0:Math.min(10,neutralChroma+3),light?88:22),
            tone(hue,neutralChroma,light?92:18),tone(hue,neutral?0:Math.min(10,neutralChroma+4),light?83:27),
            tone(hue,primaryChroma,light?40:80),tone(hue,neutral?0:2,light?99:12),
            tone(secondaryHue,secondChroma,light?46:72),tone(secondaryHue,neutral?0:2,light?99:12),
            tone(hue,neutral?0:2,light?12:96),tone(hue,neutral?0:4,light?36:78),
            tone(hue,neutral?0:5,light?43:70),tone(hue,neutral?0:6,light?57:47),
            tone(hue,neutral?0:6,light?77:34),tone(hue,neutral?0:4,light?60:55),
            tone(145,20,light?38:76),tone(20,25,light?40:78),tone(75,24,light?40:78)};
        double factor=Math.max(0,Math.min(100,intensity))/100d;
        int[] result=new int[target.length];
        for(int i=0;i<result.length;i++)result[i]=blendHct(base[i],target[i],factor);
        result[8]=ensureContrast(result[8],result[0],4.5,light);
        result[9]=ensureContrast(result[9],result[0],4.5,light);
        result[5]=ensureContrast(result[5],result[4],4.5,!light);
        result[7]=ensureContrast(result[7],result[6],4.5,!light);
        return withBackdrop(new DesignTokens(result,light),backdrop);
    }
    private static DesignTokens withBackdrop(DesignTokens t,String backdrop){
        if(!"transparent".equals(backdrop))return t;
        int[] v=t.array();v[0]=Color.TRANSPARENT;return new DesignTokens(v,t.light);
    }
    private int[] array(){return new int[]{surface,raised,container,variant,accent,onAccent,secondary,onSecondary,
        text,textSecondary,textMuted,outline,track,disabled,positive,negative,warning};}
    private static double compatibleHue(double primary,double other,double chroma){
        if(chroma<8)return primary;
        double delta=((other-primary+540)%360)-180;
        return (primary+Math.max(-45,Math.min(45,delta))*.45+360)%360;
    }
    static int blendHct(int a,int b,double t){
        Hct x=Hct.fromInt(a),y=Hct.fromInt(b);
        double delta=((y.getHue()-x.getHue()+540)%360)-180;
        return tone((x.getHue()+delta*t+360)%360,x.getChroma()+(y.getChroma()-x.getChroma())*t,
            x.getTone()+(y.getTone()-x.getTone())*t);
    }
    static int tone(double hue,double chroma,double tone){return Hct.from((hue+360)%360,Math.max(0,chroma),Math.max(0,Math.min(100,tone))).toInt();}
    static int ensureContrast(int fg,int bg,double minimum,boolean preferDark){
        if(contrast(fg,bg)>=minimum)return fg;
        Hct h=Hct.fromInt(fg);
        for(int i=0;i<=100;i++){
            double candidate=preferDark?Math.max(0,h.getTone()-i):Math.min(100,h.getTone()+i);
            int color=tone(h.getHue(),h.getChroma(),candidate);
            if(contrast(color,bg)>=minimum)return color;
        }
        return preferDark?Color.BLACK:Color.WHITE;
    }
    static double contrast(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    private static double luminance(int color){
        double[] rgb={Color.red(color)/255d,Color.green(color)/255d,Color.blue(color)/255d};
        for(int i=0;i<3;i++)rgb[i]=rgb[i]<=.04045?rgb[i]/12.92:Math.pow((rgb[i]+.055)/1.055,2.4);
        return .2126*rgb[0]+.7152*rgb[1]+.0722*rgb[2];
    }
}
