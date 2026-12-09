package io.senka.monopop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Registers composition policies by stable design ID and responsive class. */
final class LayoutResolver {
    interface Strategy { RenderPlan resolve(LayoutConstraints space,WidgetAppearance appearance,WidgetState state); }
    private static final Map<String,Strategy> overrides=new HashMap<>();
    static synchronized void register(String designId,String layoutClass,Strategy strategy){
        overrides.put(designId+"/"+layoutClass,strategy);
    }
    static RenderPlan resolve(LayoutConstraints space,WidgetAppearance appearance,WidgetState state){
        Strategy strategy;
        synchronized(LayoutResolver.class){strategy=overrides.get(appearance.designId+"/"+space.layoutClass);}
        if(strategy!=null)return strategy.resolve(space,appearance,state);
        // Existing compositions enter as a single production content node. Exact modules can replace it incrementally.
        List<RenderPlan.Element> elements=new ArrayList<>();
        float w=space.widthDp,h=space.heightDp;
        elements.add(new RenderPlan.Element("surface.outer","surface",0,0,w,h,0,"Surface","OuterSurface",
            appearance.surfaceMode.equals("bare")||appearance.surfaceMode.equals("floating")?0:appearance.outerOpacity/100f,
            "outer",null,0,"root","Внешняя поверхность",0,0,0,0,0,0));
        elements.add(new RenderPlan.Element("content.production","legacy",0,0,w,h,1,"TextPrimary","FunctionalGraphic",
            1,"bounds",null,100,"root",state.title,0,0,appearance.fontWeight,1,0,0));
        elements.add(new RenderPlan.Element("action.open","interaction",0,0,w,h,2,"Transparent","InteractiveSurface",
            appearance.interactiveOpacity/100f,"bounds","open",100,"root","Открыть "+state.type,0,0,0,0,48,0));
        return new RenderPlan(w,h,state.type,appearance.designId,space.layoutClass,elements);
    }
}
