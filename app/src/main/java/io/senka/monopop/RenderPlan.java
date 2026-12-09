package io.senka.monopop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Small, inspectable contract for a MonoPop composition, before RemoteViews inflation. */
final class RenderPlan {
    final float width, height;
    final String widgetType, designId, layoutClass;
    final List<Element> elements;
    RenderPlan(float width,float height,String type,String design,String layout,List<Element> elements){
        this.width=width;this.height=height;widgetType=type;designId=design;layoutClass=layout;
        this.elements=Collections.unmodifiableList(new ArrayList<>(elements));
    }
    static final class Element {
        final String id, kind, colorRole, surfaceRole, clip, actionId, accessibility, overlapGroup;
        final float x,y,w,h,opacity,textSize,minTextSize,aspectRatio;
        final int z,priority,minHitSize,fontWeight,maxLines;
        Element(String id,String kind,float x,float y,float w,float h,int z,String color,String surface,
                float opacity,String clip,String action,int priority,String overlap,String accessibility,
                float textSize,float minTextSize,int fontWeight,int maxLines,int minHitSize,float aspectRatio){
            this.id=id;this.kind=kind;this.x=x;this.y=y;this.w=w;this.h=h;this.z=z;this.colorRole=color;
            this.surfaceRole=surface;this.opacity=opacity;this.clip=clip;this.actionId=action;this.priority=priority;
            this.overlapGroup=overlap;this.accessibility=accessibility;this.textSize=textSize;
            this.minTextSize=minTextSize;this.fontWeight=fontWeight;this.maxLines=maxLines;
            this.minHitSize=minHitSize;this.aspectRatio=aspectRatio;
        }
        boolean intersects(Element b){return x<b.x+b.w&&x+w>b.x&&y<b.y+b.h&&y+h>b.y;}
    }
    JSONObject json() throws JSONException {
        JSONObject root=new JSONObject().put("widthDp",width).put("heightDp",height).put("widgetType",widgetType)
            .put("designId",designId).put("layoutClass",layoutClass);
        JSONArray array=new JSONArray();
        for(Element e:elements)array.put(new JSONObject().put("id",e.id).put("kind",e.kind)
            .put("x",e.x).put("y",e.y).put("width",e.w).put("height",e.h).put("z",e.z)
            .put("colorRole",e.colorRole).put("surfaceRole",e.surfaceRole).put("opacity",e.opacity)
            .put("clip",e.clip).put("actionId",e.actionId).put("priority",e.priority)
            .put("allowOverlapGroup",e.overlapGroup).put("accessibility",e.accessibility)
            .put("textSizeSp",e.textSize).put("minTextSizeSp",e.minTextSize)
            .put("fontWeight",e.fontWeight).put("maxLines",e.maxLines)
            .put("minHitSizeDp",e.minHitSize).put("aspectRatio",e.aspectRatio));
        return root.put("elements",array);
    }
}
