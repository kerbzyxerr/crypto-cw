package io.senka.monopop;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.widget.RemoteViews;
import java.util.List;

/** Shared production/preview path. Legacy drawings are nodes until exact specs replace them. */
final class CorePipeline {
    static boolean supports(String type){return type.equals("clock")||type.equals("music")||type.equals("calendar")||type.equals("screen")||type.equals("focus");}
    static RenderPlan plan(Context c,int id,String type,int w,int h){
        WidgetState state=WidgetState.capture(c,type,id);
        WidgetAppearance appearance=WidgetAppearance.resolve(c,type,id);
        return LayoutResolver.resolve(LayoutConstraints.from(c,w,h),appearance,state);
    }
    static RemoteViews build(Context c,int id,String type,int w,int h){
        RenderPlan plan=plan(c,id,type,w,h);
        List<String> errors=LayoutValidator.validate(plan,null);
        if(!errors.isEmpty()&&(c.getApplicationInfo().flags&ApplicationInfo.FLAG_DEBUGGABLE)!=0)
            throw new IllegalStateException("RenderPlan: "+errors);
        RemoteViews views=Widgets.buildLegacy(c,id,type,w,h);
        int root=type.equals("clock")?R.id.clock_root:
            !type.equals("music")&&w>=120&&h>=120&&w<h*1.6f?R.id.quiet_root:R.id.root;
        // XML backgrounds cannot leak through translucent or absent widget surfaces.
        views.setInt(root,"setBackgroundColor",Color.TRANSPARENT);
        views.setContentDescription(root,Widgets.LABELS[Widgets.index(type)]);
        return views;
    }
}
