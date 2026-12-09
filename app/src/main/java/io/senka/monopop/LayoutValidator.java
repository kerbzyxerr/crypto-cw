package io.senka.monopop;

import java.util.ArrayList;
import java.util.List;

/** Geometry checks for explicit modules and future imported specs. */
final class LayoutValidator {
    interface TextMeasure { float width(RenderPlan.Element element); float lineHeight(RenderPlan.Element element); }
    static List<String> validate(RenderPlan plan,TextMeasure measure){
        ArrayList<String> errors=new ArrayList<>();
        for(RenderPlan.Element e:plan.elements){
            if(!Float.isFinite(e.x)||!Float.isFinite(e.y)||!Float.isFinite(e.w)||!Float.isFinite(e.h)||e.w<0||e.h<0)
                errors.add(e.id+": invalid bounds");
            else if(e.x<-.5f||e.y<-.5f||e.x+e.w>plan.width+.5f||e.y+e.h>plan.height+.5f)
                errors.add(e.id+": outside widget");
            if(e.opacity<0||e.opacity>1)errors.add(e.id+": invalid opacity");
            if(e.aspectRatio>0&&Math.abs(e.w/Math.max(1,e.h)-e.aspectRatio)>.08f)errors.add(e.id+": aspect ratio");
            if(e.actionId!=null&&Math.min(e.w,e.h)<e.minHitSize)errors.add(e.id+": small hit target");
            if(e.kind.equals("text")&&measure!=null){
                if(measure.width(e)>e.w+.5f)errors.add(e.id+": text too wide");
                if(measure.lineHeight(e)>e.h+.5f)errors.add(e.id+": line too short");
                if(e.textSize<e.minTextSize)errors.add(e.id+": font below minimum");
            }
        }
        for(int i=0;i<plan.elements.size();i++)for(int j=i+1;j<plan.elements.size();j++){
            RenderPlan.Element a=plan.elements.get(i),b=plan.elements.get(j);
            if(a.overlapGroup!=null&&a.overlapGroup.equals(b.overlapGroup))continue;
            if(!a.intersects(b))continue;
            boolean text=a.kind.equals("text")&&b.kind.equals("text");
            boolean action=a.actionId!=null&&b.actionId!=null;
            if(text||action)errors.add(a.id+" / "+b.id+": unexpected overlap");
        }
        return errors;
    }
}
