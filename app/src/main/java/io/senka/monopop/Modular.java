package io.senka.monopop;
import android.graphics.*;
import android.content.*;
import android.os.*;
import java.util.*;
import java.text.*;

/** Individual compositions, shared semantic surfaces. Coordinates match Quiet's live overlays. */
final class Modular {
 final Quiet q; int widgetId; final float h; final Design d; final Context ctx;
 Modular(Quiet q){this.q=q;h=q.h;d=q.d;ctx=q.ctx;}
 int tint(int rgb){return d.light?Design.mix(rgb,0xff222326,.65f):rgb;}
 int panel(int a){return Design.withOpacity(Design.mix(d.tokens.surface,a,.17f),d.innerOpacity);}
 int ink(int a){return Color.luminance(a)>.42f?0xff202124:0xfff5f5f5;}
 void r(float x,float y,float w,float h,float rad,int col){q.rect(x,y,w,h,rad,col);}
 void t(String s,float x,float y,float z,int col,float max){q.txt(s,x,y,z,col,true,max);}
 void label(String s,float x,float y){q.txt(s,x,y,10,d.secondary,false,136);}
 void icon(String kind,float x,float y,int col){
  if(kind.equals("bolt")){q.color(col);Path p=new Path();p.moveTo(x+2,y-9);p.lineTo(x-6,y+1);p.lineTo(x-1,y+1);p.lineTo(x-3,y+9);p.lineTo(x+7,y-3);p.lineTo(x+1,y-3);p.close();q.c.drawPath(p,q.p);}
  else if(kind.equals("play")){q.color(col);Path p=new Path();p.moveTo(x-4,y-7);p.lineTo(x+7,y);p.lineTo(x-4,y+7);p.close();q.c.drawPath(p,q.p);}
  else if(kind.equals("pause")){r(x-5,y-7,4,14,2,col);r(x+2,y-7,4,14,2,col);}
  else if(kind.equals("reset")){q.color(col);q.p.setStyle(Paint.Style.STROKE);q.p.setStrokeWidth(2);q.p.setStrokeCap(Paint.Cap.ROUND);q.c.drawArc(x-6,y-6,x+6,y+6,-85,285,false,q.p);q.p.setStyle(Paint.Style.FILL);q.line(x-6,y-6,x-6,y-1,col,2);q.line(x-6,y-1,x-1,y-1,col,2);}
 }
 void draw(String k,int id){widgetId=id;q.c.drawColor(d.surface);switch(k){
 case "clock":clock();break;case "date":date();break;case "battery":battery();break;case "storage":storage();break;case "focus":focus();break;case "screen":screen();break;case "weather":weather();break;case "calendar":agenda();break;default:q.draw(k,id);}}
 void clock(){int a=tint(0xffc2cce3);r(10,10,140,h-20,25,panel(a));r(18,18,124,27,13,a);q.center(Data.day(),80,36,12,ink(a));if(q.demo)q.center("15:09",80,h/2+13,42,d.text);float y=h-30;for(int i=0;i<12;i++)r(24+i*10,y,5, i%3==0?11:6,2.5f,i==Calendar.getInstance().get(Calendar.HOUR)%12?a:d.track);}
 void date(){Calendar cal=Calendar.getInstance();int day=cal.get(Calendar.DAY_OF_MONTH);int a=tint(0xffc7cce5);r(10,10,140,31,15,a);t(new SimpleDateFormat("LLLL",new Locale("ru")).format(cal.getTime()),20,30,15,ink(a),91);q.center(""+cal.get(Calendar.YEAR),128,29,9,ink(a));cal.set(Calendar.DAY_OF_MONTH,1);int off=(cal.get(Calendar.DAY_OF_WEEK)+5)%7;int count=cal.getActualMaximum(Calendar.DAY_OF_MONTH),weeks=(off+count+6)/7;float dy=(h-66)/weeks;String[] ds={"П","В","С","Ч","П","С","В"};for(int i=0;i<7;i++)q.center(ds[i],20+i*20,55,9,d.secondary);for(int i=1;i<=count;i++){int pos=off+i-1;float x=20+pos%7*20,y=65+dy*(pos/7+.5f);if(i==day)r(x-9,y-dy*.45f,18,dy*.85f,9,a);q.center(""+i,x,y+3,11,i==day?ink(a):pos%7>=5?d.secondary:d.text);}}
 void battery(){Intent b=ctx.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int n=q.demo?86:b==null?0:b.getIntExtra(BatteryManager.EXTRA_LEVEL,0)*100/Math.max(1,b.getIntExtra(BatteryManager.EXTRA_SCALE,100));boolean charging=b!=null&&b.getIntExtra(BatteryManager.EXTRA_STATUS,-1)==BatteryManager.BATTERY_STATUS_CHARGING;int a=tint(n<20?0xffe6aaa1:0xffb8d3b5);label("Батарея",13,23);r(119,10,29,27,13,panel(a));icon("bolt",133,23,a);float top=43,ht=h-57;r(12,top,136,ht,26,panel(a));float fill=ht*n/100f;if(fill>0)r(12,top+ht-fill,136,fill,Math.min(26,fill/2),a);float baseline=top+ht*.63f;r(19,baseline-34,122,44,18,d.surface);t(n+"%",27,baseline,38,d.text,108);if(charging)q.center("Заряжается",80,h-23,10,fill>25?ink(a):d.secondary);}
 void storage(){StatFs fs=new StatFs(Environment.getDataDirectory().getPath());float used=q.demo?.23f:1-fs.getAvailableBytes()/(float)fs.getTotalBytes();int a=tint(0xffc6bce0);label("Хранилище",13,23);t(Data.size(fs.getAvailableBytes()),12,55,25,d.text,136);label("Свободно",13,70);float y=82,ht=h-y-13;r(12,y,136,ht,21,panel(a));float width=136*used;if(width>0)r(12,y,width,ht,Math.min(21,width/2),a);r(38,h-39,84,21,10,d.surface);q.center(Math.round(used*100)+"% занято",80,h-25,10,d.text);}
 void focus(){int a=tint(0xffd8c3a5);float cy=h/2-13;float rad=Math.min(53,(h-76)/2);r(10,10,140,h-61,25,panel(a));q.color(d.track);q.p.setStyle(Paint.Style.STROKE);q.p.setStrokeWidth(13);q.p.setStrokeCap(Paint.Cap.ROUND);q.c.drawArc(80-rad,cy-rad,80+rad,cy+rad,-90,360,false,q.p);q.p.setColor(a);float f=q.demo?.75f:Math.max(0,Math.min(1,Data.focusLeft(ctx,widgetId)/1500000f));if(f>0)q.c.drawArc(80-rad,cy-rad,80+rad,cy+rad,-90,360*f,false,q.p);q.p.setStyle(Paint.Style.FILL);if(q.demo)q.center("18:42",80,cy+8,26,d.text);r(10,h-43,68,33,16,panel(a));r(82,h-43,68,33,16,a);icon("reset",44,h-26,d.text);icon(Data.focusRunning(ctx,widgetId)?"pause":"play",116,h-26,ink(a));}
 void screen(){int a=tint(0xffb7cde6);long ms=q.demo?30780000:Data.usageAllowed(ctx)?Data.usage(ctx):-1;label("Экранное время",13,23);t(ms<0?"—":Data.duration(ms),12,54,27,d.text,136);if(ms<0){r(12,68,136,h-80,22,panel(a));q.center("Открыть доступ",80,h/2+24,12,d.text);return;}float f=Math.min(1,ms/86400000f);float y=68,ht=h-y-35;for(int i=0;i<8;i++){float x=12+i*17.2f;r(x,y,15,ht,7.5f,panel(a));float v=Math.max(0,Math.min(1,f*8-i));if(v>0)r(x,y+ht*(1-v),15,ht*v,Math.min(7.5f,ht*v/2),a);}label("0 ч",13,h-15);q.txt("24 ч",123,h-15,10,d.secondary,false,30);}
 void weather(){int a=tint(0xffb9cde0);String temp=q.demo?"−3°":Data.p(ctx).getString("weather_value","—");String desc=q.demo?"Облачно":Data.p(ctx).getString("weather_desc","Настроить город");r(10,10,140,h-20,25,panel(a));label("Погода",20,29);t(temp,19,h*.53f,47,d.text,120);r(18,h-47,124,29,14,a);q.center(desc.length()>19?desc.substring(0,18)+"…":desc,80,h-29,11,ink(a));}
 void agenda(){int a=tint(0xffc8c0df);String[] rows=q.demo?new String[]{"10:45 · Криптография","12:30 · Базы данных"}:Data.calendar(ctx);label("Ближайшие события",13,23);float rh=(h-44)/Math.min(3,Math.max(1,rows.length));for(int i=0;i<Math.min(3,rows.length);i++){float y=32+i*rh;r(10,y,140,rh-5,17,i==0?a:panel(a));String[] parts=rows[i].split(" · ",2);int col=i==0?ink(a):d.text;t(parts[0],20,y+Math.min(20,rh*.4f),12,col,120);if(parts.length>1)t(parts[1],20,y+Math.min(38,rh*.75f),13,col,120);}}
}
