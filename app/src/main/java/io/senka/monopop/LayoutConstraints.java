package io.senka.monopop;

import android.content.Context;

/** Host-reported dp space. Insets are explicit and never guessed from launcher cell counts. */
final class LayoutConstraints {
    final float widthDp,heightDp,density,fontScale,insetLeft,insetTop,insetRight,insetBottom;
    final float availableWidth,availableHeight,aspectRatio;
    final String layoutClass,orientation;
    LayoutConstraints(float w,float h,float density,float fontScale,float left,float top,float right,float bottom){
        widthDp=Math.max(1,w);heightDp=Math.max(1,h);this.density=density;this.fontScale=fontScale;
        insetLeft=Math.max(0,left);insetTop=Math.max(0,top);insetRight=Math.max(0,right);insetBottom=Math.max(0,bottom);
        availableWidth=Math.max(1,widthDp-insetLeft-insetRight);
        availableHeight=Math.max(1,heightDp-insetTop-insetBottom);
        aspectRatio=availableWidth/availableHeight;
        orientation=aspectRatio>1.08f?"landscape":aspectRatio<.92f?"portrait":"square";
        layoutClass=classify(availableWidth,availableHeight);
    }
    static LayoutConstraints from(Context c,int w,int h){
        android.util.DisplayMetrics m=c.getResources().getDisplayMetrics();
        return new LayoutConstraints(w,h,m.density,c.getResources().getConfiguration().fontScale,0,0,0,0);
    }
    static String classify(float w,float h){
        if(h<104)return "compact";
        float ratio=w/h;
        if(w>=265&&h>=185)return "expanded";
        if(ratio>1.7f)return "wide";
        if(ratio>1.18f)return "horizontal";
        if(ratio<.84f)return "tall";
        return "square";
    }
}
