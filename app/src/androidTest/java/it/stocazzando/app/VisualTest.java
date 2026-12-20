package it.stocazzando.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.LinearLayout;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Runs offline in the Android emulator, using a local fixture rather than the live service. */
public class VisualTest extends Instrumentation {
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    private Field field(String n)throws Exception{Field f=MainActivity.class.getDeclaredField(n);f.setAccessible(true);return f;}
    private Object get(MainActivity a,String n)throws Exception{return field(n).get(a);}
    private void put(MainActivity a,String n,Object value)throws Exception{field(n).set(a,value);}
    private void call(MainActivity a,String n,Class<?>[] types,Object... args)throws Exception{Method m=MainActivity.class.getDeclaredMethod(n,types);m.setAccessible(true);m.invoke(a,args);}
    private interface Check{void run()throws Exception;}
    private void main(Check c)throws Exception{AtomicReference<Throwable> fail=new AtomicReference<>();runOnMainSync(()->{try{c.run();}catch(Throwable e){fail.set(e);}});if(fail.get()!=null)throw new RuntimeException(fail.get());}
    private void ensure(boolean b,String why){if(!b)throw new AssertionError(why);}
    private View find(View v,String text){if(v instanceof TextView&&((TextView)v).getText().toString().equals(text))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View a=find(g.getChildAt(i),text);if(a!=null)return a;}}return null;}
    private void shot(String name)throws Exception{waitForIdleSync();Thread.sleep(500);Bitmap b=getUiAutomation().takeScreenshot();ensure(b!=null,"screen capture");File f=new File(getTargetContext().getFilesDir(),name+".png");try(FileOutputStream s=new FileOutputStream(f)){b.compress(Bitmap.CompressFormat.PNG,100,s);}b.recycle();}
    private JSONObject person(String id,String name,int t,int w,int d,int pts,String avatar)throws Exception{return new JSONObject().put("id",id).put("name",name).put("total",t).put("week",w).put("day",d).put("points",pts).put("week_points",w).put("avatar",avatar).put("title",t>=10?"Veterano":"").put("theme","neon");}
    @Override public void onStart(){
        Bundle out=new Bundle();MainActivity a=null;
        try{
            Intent i=new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);a=(MainActivity)startActivitySync(i);final MainActivity app=a;
            shot("onboarding");
            main(()->{
                put(app,"foreground",false);
                JSONObject me=person("a","Fra",12,4,0,15,"⚡"),b=person("b","Gabri",8,8,2,11,"🔥"),c=person("c","Emma",3,2,1,3,"🦊");
                JSONObject session=new JSONObject().put("id","a").put("token","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa").put("name","Fra").put("group","I soliti sospetti").put("code","DEADBEEF12345678");
                JSONArray trophies=new JSONArray().put(new JSONObject().put("threshold",1).put("label","Prima volta").put("title","Recluta").put("unlocked",true)).put(new JSONObject().put("threshold",10).put("label","Dieci su dieci").put("title","Veterano").put("unlocked",true)).put(new JSONObject().put("threshold",50).put("label","Mezzo secolo").put("title","Leggenda").put("unlocked",false));
                JSONObject state=new JSONObject().put("me",me).put("group",new JSONObject().put("name","I soliti sospetti")).put("members",new JSONArray().put(me).put(b).put(c)).put("summary",new JSONObject().put("total",23).put("points",29).put("day",3).put("week",14)).put("shield","available").put("shieldReadyAt",0).put("achievements",trophies).put("serverTime",System.currentTimeMillis()).put("events",new JSONArray()).put("personal",new JSONArray()).put("hall",new JSONArray()).put("contests",new JSONArray()).put("rivalries",new JSONArray());
                put(app,"session",session);put(app,"state",state);call(app,"render",new Class<?>[0]);
            });
            shot("classifica");
            main(()->{
                View root=(View)get(app,"root"),period=find(root,"7g");ensure(period!=null,"7g filter exists");period.performClick();
                ensure(get(app,"root")==root,"filter replaced root");ensure("week".equals(get(app,"period")),"period selected");ensure(((Map<?,?>)get(app,"rankPositions")).get("b").equals(0),"weekly ranking");find(root,"24h").performClick();ensure("day".equals(get(app,"period")),"24h filter");
                call(app,"newTab",new Class<?>[]{String.class},"stats");
                ensure(find((View)get(app,"root"),"Statistiche")!=null,"stats mounted");
            });
            shot("statistiche");
            main(()->{
                call(app,"newTab",new Class<?>[]{String.class},"profile");call(app,"setDraft",new Class<?>[]{String.class,String.class},"theme","paper");call(app,"render",new Class<?>[0]);ensure("paper".equals(get(app,"themeId")),"theme preview");
            });
            shot("tema_chiaro");
            main(()->{call(app,"setDraft",new Class<?>[]{String.class,String.class},"theme","midnight");call(app,"render",new Class<?>[0]);ensure("midnight".equals(get(app,"themeId")),"second theme preview");});
            shot("tema_scuro");
            main(()->{call(app,"newTab",new Class<?>[]{String.class},"rank");put(app,"foreground",true);call(app,"celebrate",new Class<?>[]{String.class,String.class,String.class,int.class},"combo","COMBO +2","Gabri",0xffffa04f);ensure(get(app,"burst")!=null,"combo overlay created");put(app,"foreground",false);});
            Thread.sleep(340);Bitmap fx=getUiAutomation().takeScreenshot();if(fx!=null){try(FileOutputStream file=new FileOutputStream(new File(getTargetContext().getFilesDir(),"combo.png"))){fx.compress(Bitmap.CompressFormat.PNG,100,file);}fx.recycle();}Thread.sleep(1500);
            main(()->{ensure(get(app,"burst")==null,"animation overlay removed");app.finish();});
            out.putString("stream","\nPASS: onboarding, ranking, period filters, statistics, themes, effects cleanup.\n");finish(Activity.RESULT_OK,out);
        }catch(Throwable e){out.putString("stream","\nFAIL: "+android.util.Log.getStackTraceString(e)+"\n");finish(Activity.RESULT_CANCELED,out);}
    }
}
