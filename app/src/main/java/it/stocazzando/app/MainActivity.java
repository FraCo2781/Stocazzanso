package it.stocazzando.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.InputFilter;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String[] AVATARS={"⚡","👑","🔥","😈","👻","🦊","🐸","💀","🤡","🐱","🐉","🌙","💎","🦄","🦖","🐙"};
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private JSONObject session=new JSONObject(),state=null,draft=null;
    private LinearLayout root,content,nav,rankRows;
    private final List<TextView> rankFilters=new ArrayList<>();
    private static final String[] PERIODS={"total","week","day","points"};
    private ScrollView scroll;
    private boolean foreground=false,busy=false,refreshing=false,joining=false;
    private String tab="rank",period="total",joinCode="",error="";
    private String stateHash="";
    private int accent=Color.rgb(197,251,80),bg=Color.rgb(16,18,16),panel=Color.rgb(27,30,26),line=Color.rgb(52,57,51),white=Color.rgb(244,246,237),muted=Color.rgb(163,170,158);
    private int ink=Color.rgb(20,25,15);
    private static final int PICK_PHOTO=10,NOTIFICATION_PERMISSION=11;
    private final Runnable tick=new Runnable(){@Override public void run(){if(foreground){if(Store.hasSession(session)&&!busy)refresh(false);ui.postDelayed(this,5000);}}};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        session=Store.active(this);
        readInvite(getIntent());
        getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        if(Store.hasSession(session))render();
        else render();
        Notify.schedule(this);
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);readInvite(i);render();}
    private void readInvite(Intent i){
        Uri u=i.getData();if(u==null||!"stocazzando".equals(u.getScheme())||!"join".equals(u.getHost()))return;
        String code=u.getQueryParameter("code");if(code==null||!code.matches("[A-Fa-f0-9]{16}"))return;
        for(JSONObject s:Store.sessions(this))if(s.optString("code").equalsIgnoreCase(code)){select(s);return;}
        Store.leave(this);session=new JSONObject();state=null;joining=true;joinCode=code.toUpperCase(Locale.ROOT);error="";
    }
    @Override protected void onResume(){super.onResume();foreground=true;ui.removeCallbacks(tick);ui.post(tick);}
    @Override protected void onPause(){foreground=false;ui.removeCallbacks(tick);super.onPause();}
    @Override protected void onDestroy(){ui.removeCallbacksAndMessages(null);executor.shutdownNow();super.onDestroy();}
    private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private JSONObject obj(JSONObject j,String key){JSONObject k=j==null?null:j.optJSONObject(key);return k==null?new JSONObject():k;}
    private JSONArray arr(JSONObject j,String key){JSONArray a=j==null?null:j.optJSONArray(key);return a==null?new JSONArray():a;}
    private List<JSONObject> items(JSONArray a){List<JSONObject> list=new ArrayList<>();for(int i=0;i<a.length();i++){JSONObject p=a.optJSONObject(i);if(p!=null)list.add(p);}return list;}
    private JSONObject me(){return obj(state,"me");}
    private String text(JSONObject j,String key){return j.optString(key,"");}
    private String fmt(int n){return String.format(Locale.ITALY,"%,d",n);}
    private GradientDrawable shape(int color,int radius,int border){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(border!=0)d.setStroke(dp(1),border);return d;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private void gap(LinearLayout parent,int h){parent.addView(new View(this),lp(1,h));}
    private TextView label(String t,float size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setIncludeFontPadding(true);if(bold)v.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));return v;
    }
    private void line(LinearLayout parent){View v=new View(this);v.setBackgroundColor(line);parent.addView(v,lp(-1,1));}
    private TextView button(String t,boolean primary,Runnable action){
        TextView b=label(t,15,primary?ink:white,true);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(48));b.setPadding(dp(13),dp(10),dp(13),dp(10));b.setBackground(shape(primary?accent:panel,12,primary?0:line));b.setClickable(true);b.setFocusable(true);b.setOnClickListener(v->{if(!busy)action.run();else toast("Operazione in corso…");});return b;
    }
    private void full(LinearLayout p,String t,boolean primary,Runnable action){p.addView(button(t,primary,action),lp(-1,-2));gap(p,8);}
    private LinearLayout card(LinearLayout p){LinearLayout c=col();c.setPadding(dp(15),dp(15),dp(15),dp(15));c.setBackground(shape(panel,18,line));p.addView(c,lp(-1,-2));gap(p,12);return c;}
    private void title(LinearLayout p,String t,String subtitle){p.addView(label(t,25,white,true));if(!subtitle.isEmpty())p.addView(label(subtitle,14,muted,false));gap(p,12);}
    private void caption(LinearLayout p,String t){p.addView(label(t,12,muted,true));gap(p,4);}
    private EditText input(LinearLayout p,String name,String hint,String value,int max,boolean multi){
        p.addView(label(name,14,white,true));gap(p,4);EditText e=new EditText(this);e.setTextColor(white);e.setHintTextColor(muted);e.setTextSize(16);e.setHint(hint);e.setText(value);e.setPadding(dp(13),dp(10),dp(13),dp(10));e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setSingleLine(!multi);e.setBackground(shape(bg,10,line));if(multi)e.setMinLines(3);else e.setMinHeight(dp(48));p.addView(e,lp(-1,-2));gap(p,12);return e;
    }
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    // id, label, unlock threshold, accent, background, surface, border, text, secondary, button text
    private static final String[][] THEMES={
        {"neon","Neon", "0","#C5FB50","#101210","#1B1E1A","#343933","#F4F6ED","#A3AA9E","#14190F"},
        {"midnight","Mezzanotte","0","#AC9CFF","#101024","#1E1D37","#454463","#F5F2FF","#B5B1D0","#17152B"},
        {"cherry","Rosso ciliegia","0","#FF7893","#211015","#361920","#653040","#FFEEF0","#D3A7AF","#2B0D18"},
        {"forest","Foresta","0","#8DE5B0","#0E1E17","#182F25","#355948","#EEFFF3","#A1C2AE","#12251A"},
        {"sunset","Tramonto","0","#FFAB61","#231812","#39261C","#704936","#FFF4E6","#DABB9E","#351D0D"},
        {"ice","Ghiaccio","0","#83D7FF","#101D2A","#1A2E40","#385A76","#ECF8FF","#A6C4DB","#0D2335"},
        {"graphite","Grafite","0","#E0E2E9","#151619","#23252A","#44474F","#F7F7FA","#B6BAC5","#151619"},
        {"paper","Carta","0","#255DCE","#F5F4F0","#FFFFFF","#D9DDE7","#1A2639","#556174","#FFFFFF"},
        {"lavender","Lavanda","0","#7944BD","#F6F0FC","#FFFFFF","#E1D4EF","#30213D","#685577","#FFFFFF"},
        {"arcade","Arcade rosa","10","#FF84CD","#190F1E","#28192F","#4D2F53","#FFF0FC","#CBB0D4","#2A1226"},
        {"ocean","Oceano blu","50","#4FDEF7","#0A1620","#11222E","#254757","#EEFBFF","#A3C7D5","#0A2028"},
        {"royal","Regale oro","100","#FFCE5D","#161018","#261A29","#463249","#FFF3D1","#C8B2CC","#2D2010"}
    };
    private String[] palette(String t){for(String[] p:THEMES)if(p[0].equals(t))return p;return THEMES[0];}
    private void theme(String t){
        String[] p=palette(t);
        accent=Color.parseColor(p[3]);bg=Color.parseColor(p[4]);panel=Color.parseColor(p[5]);line=Color.parseColor(p[6]);white=Color.parseColor(p[7]);muted=Color.parseColor(p[8]);ink=Color.parseColor(p[9]);
        getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        int flags=getWindow().getDecorView().getSystemUiVisibility();
        boolean light=t.equals("paper")||t.equals("lavender");
        int mask=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(light?flags|mask:flags&~mask);
    }
    private void render(){
        int old=scroll==null?0:scroll.getScrollY();
        theme(tab.equals("profile")&&draft!=null?draft.optString("theme","neon"):me().optString("theme","neon"));
        if(root==null){
        root=col();
        setContentView(root);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets a=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);}
            else v.setPadding(0,insets.getSystemWindowInsetTop(),0,insets.getSystemWindowInsetBottom());
            return insets;
        });
        root.requestApplyInsets();
        }else root.removeAllViews();
        root.setBackgroundColor(bg);
        LinearLayout head=row();head.setPadding(dp(16),dp(14),dp(16),dp(14));
        ImageView bolt=new ImageView(this);bolt.setImageResource(R.drawable.ic_launcher);bolt.setScaleType(ImageView.ScaleType.CENTER_CROP);bolt.setBackground(shape(Color.rgb(197,251,80),11,0));bolt.setClipToOutline(true);head.addView(bolt,lp(42,42));
        TextView brand=label("  STO CAZZANDO.",19,white,true);head.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        if(Store.hasSession(session)){TextView invite=button("Invita",false,this::share);head.addView(invite,lp(-2,42));}
        root.addView(head,lp(-1,-2));line(root);
        scroll=new ScrollView(this);scroll.setFillViewport(true);content=col();content.setPadding(dp(15),dp(18),dp(15),dp(24));scroll.addView(content,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(!Store.hasSession(session)){onboarding(content);}
        else if(state==null){title(content,session.optString("group","Il tuo gruppo"),"Ciao, "+session.optString("name"));if(!error.isEmpty()){content.addView(label(error,15,0xffffa7a7,false));full(content,"Riprova",true,()->refresh(true));}else{ProgressBar progress=new ProgressBar(this);content.addView(progress,lp(45,45));gap(content,12);content.addView(label("Caricamento…",16,muted,false));}full(content,"Cambia gruppo",false,this::switchGroup);}
        else {
            if(!error.isEmpty()){content.addView(label(error,15,0xffffa7a7,false));full(content,"Riprova",false,()->refresh(true));}
            switch(tab){case "history":history(content);break;case "court":court(content);break;case "stats":stats(content);break;case "profile":profile(content);break;default:ranking(content);}
            bottomNav();
        }
        ScrollView currentScroll=scroll;currentScroll.post(()->currentScroll.scrollTo(0,old));
    }
    private void newTab(String t){if(t.equals(tab))return;tab=t;draft=null;scroll=null;render();}
    private void bottomNav(){
        line(root);nav=row();nav.setPadding(dp(4),dp(5),dp(4),dp(5));String[] tabs={"rank","history","court","stats","profile"};String[] names={"⚡\nContatore","◷\nStorico","⚖\nTribunale","▥\nStatistiche","☺\nProfilo"};
        for(int i=0;i<tabs.length;i++){
            final String key=tabs[i];TextView b=label(names[i],12,tab.equals(key)?accent:muted,true);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(56));b.setBackground(shape(tab.equals(key)?panel:bg,10,0));b.setOnClickListener(v->newTab(key));nav.addView(b,new LinearLayout.LayoutParams(0,-2,1));
        }root.addView(nav,lp(-1,-2));
    }
    private void onboarding(LinearLayout p){
        TextView hero=label("Chi è stato\nsto cazzato?",36,white,true);hero.setLineSpacing(0,.92f);p.addView(hero);gap(p,16);
        LinearLayout c=card(p);title(c,joining?"Entra nel gruppo":"Crea un gruppo","");
        LinearLayout modes=row();TextView create=button("Crea",!joining,()->{joining=false;error="";render();});TextView join=button("Unisciti",joining,()->{joining=true;error="";render();});modes.addView(create,new LinearLayout.LayoutParams(0,-2,1));modes.addView(join,new LinearLayout.LayoutParams(0,-2,1));c.addView(modes);gap(c,12);
        EditText name=input(c,"Soprannome","Es. Fra","",30,false);
        EditText group=input(c,joining?"Codice gruppo":"Nome del gruppo",joining?"Codice di 16 caratteri":"Es. I soliti sospetti",joining?joinCode:"",joining?32:45,false);
        full(c,joining?"Entra nel gruppo":"Crea gruppo",true,()->enter(joining?"join":"create",Api.object("name",name.getText().toString(),joining?"code":"group",group.getText().toString())));
        if(!error.isEmpty())c.addView(label(error,14,0xffffa7a7,false));if(busy)c.addView(label("Attendi…",14,muted,false));
        List<JSONObject> saved=Store.sessions(this);if(!saved.isEmpty()){caption(p,"I TUOI GRUPPI");for(JSONObject s:saved)full(p,s.optString("group")+" · "+s.optString("name"),false,()->select(s));}
        full(p,"Recupera un profilo",false,()->prompt("Recupera profilo","Incolla il tuo codice personale di recupero. Non è il codice del gruppo.","Codice personale",64,code->enter("recover",Api.object("token",code.trim()))));
    }
    private void select(JSONObject s){
        Store.select(this,s);session=s;state=null;draft=null;stateHash="";busy=false;error="";tab="rank";period="total";scroll=null;render();refresh(true);Notify.schedule(this);
    }
    private void switchGroup(){Store.leave(this);session=new JSONObject();state=null;draft=null;stateHash="";error="";tab="rank";joining=false;joinCode="";scroll=null;render();}
    private void enter(String action,JSONObject args){
        if(busy)return;busy=true;error="";String token=action.equals("recover")?args.optString("token"):"";toast("Connessione…");
        executor.execute(()->{try{JSONObject s=Api.request(action,token,args);ui.post(()->{busy=false;select(s);askNotification();});}catch(Exception e){ui.post(()->{busy=false;error=e.getMessage();toast(error);});}});
    }
    private void askNotification(){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&!Store.prefs(this).getBoolean("asked",false)){Store.prefs(this).edit().putBoolean("asked",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIFICATION_PERMISSION);}}
    private void refresh(boolean forced){
        if(busy||refreshing||!Store.hasSession(session))return;
        final JSONObject s=session;refreshing=true;
        executor.execute(()->{try{JSONObject response=Api.request("state",s.optString("token"),new JSONObject());ui.post(()->{refreshing=false;if(!s.optString("id").equals(session.optString("id")))return;accept(response,forced);});}
        catch(Exception e){ui.post(()->{refreshing=false;if(!s.optString("id").equals(session.optString("id")))return;if(state==null||forced){error=e.getMessage();render();}});}});
    }
    private void accept(JSONObject response,boolean force){
        JSONObject old=state;state=response;error="";
        Notify.check(this,session,response,foreground);
        try{
            JSONObject filtered=new JSONObject(response.toString());filtered.remove("serverTime");
            String next=filtered.toString();boolean changed=!next.equals(stateHash);stateHash=next;
            if(old!=null&&foreground){
                long last=old.optLong("serverTime");
                for(JSONObject e:items(arr(response,"events")))if(e.optLong("created_at")>last&&e.optString("target").equals(session.optString("id"))&&!e.optString("actor").equals(session.optString("id"))&&e.optInt("blocked")==0){toast("⚡ "+e.optString("actor_name")+" ti ha sto cazzato!");break;}
            }
            if(force||old==null||(changed&&!tab.equals("profile")))render();
        }catch(Exception e){render();}
    }
    private interface Done{void run(JSONObject data);}
    private void mutate(String action,JSONObject args,String message,Done done){
        if(busy||!Store.hasSession(session)){toast("Attendi…");return;}final JSONObject s=session;busy=true;
        executor.execute(()->{try{JSONObject resp=Api.request(action,s.optString("token"),args);ui.post(()->{
            if(!s.optString("id").equals(session.optString("id")))return;busy=false;if(action.equals("profile"))draft=null;
            accept(resp,true);if(!message.isEmpty())toast(message);if(done!=null)done.run(resp);
        });}catch(Exception e){ui.post(()->{if(!s.optString("id").equals(session.optString("id")))return;busy=false;toast(e.getMessage()==null?"Errore di rete":e.getMessage());});}});
    }
    private void share(){
        String code=session.optString("code");String msg="Unisciti a "+session.optString("group")+" su Sto Cazzando!\nCodice gruppo: "+code+"\nSe hai l'app: stocazzando://join?code="+code;
        Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,msg);startActivity(Intent.createChooser(i,"Invita gli amici"));
    }
    private void copy(String value,String description){ClipboardManager cm=getSystemService(ClipboardManager.class);if(cm!=null){cm.setPrimaryClip(ClipData.newPlainText(description,value));toast("Copiato");}}
    private View avatar(JSONObject member,int size){
        String photo=member.optString("photo");
        if(photo.startsWith("data:image/jpeg;base64,"))try{
            byte[] data=Base64.decode(photo.substring(photo.indexOf(',')+1),Base64.DEFAULT);Bitmap b=BitmapFactory.decodeByteArray(data,0,data.length);if(b!=null){ImageView v=new ImageView(this);v.setImageBitmap(b);v.setScaleType(ImageView.ScaleType.CENTER_CROP);v.setBackground(shape(accent,12,0));v.setClipToOutline(true);v.setLayoutParams(lp(size,size));return v;}
        }catch(Exception ignored){}
        TextView view=label(member.optString("avatar","⚡"),size*.48f,ink,true);view.setGravity(Gravity.CENTER);view.setBackground(shape(accent,12,0));view.setLayoutParams(lp(size,size));return view;
    }
    private String when(long ms){return DateTimeFormatter.ofPattern("d MMM · HH:mm",Locale.ITALIAN).withZone(ZoneId.of("Europe/Rome")).format(Instant.ofEpochMilli(ms));}
    private void ranking(LinearLayout p){
        title(p,obj(state,"group").optString("name"),arr(state,"members").length()+" partecipanti");
        JSONObject summary=obj(state,"summary");
        LinearLayout stat=col();stat.setBackground(shape(accent,19,0));stat.setPadding(dp(18),dp(15),dp(18),dp(15));stat.addView(label("STO CAZZATE",13,ink,true));stat.addView(label(fmt(summary.optInt("total")),55,ink,true));stat.addView(label(fmt(summary.optInt("points"))+" punti",15,ink,true));p.addView(stat,lp(-1,-2));gap(p,11);
        LinearLayout periods=row();for(String[] a:new String[][]{{"ULTIME 24 ORE","day"},{"ULTIMI 7 GIORNI","week"}}){LinearLayout k=col();k.setBackground(shape(panel,14,line));k.setPadding(dp(12),dp(12),dp(12),dp(12));k.addView(label(a[0],11,muted,true));k.addView(label(fmt(summary.optInt(a[1])),30,white,true));LinearLayout.LayoutParams kparams=new LinearLayout.LayoutParams(0,-2,1);kparams.setMargins(dp(3),0,dp(3),0);periods.addView(k,kparams);}p.addView(periods);gap(p,15);
        String shield=state.optString("shield","available");LinearLayout sc=card(p);
        LinearLayout shieldLine=row();LinearLayout description=col();description.addView(label("🛡 Scudo",19,white,true));
        long ready=state.optLong("shieldReadyAt",0);
        String reload=ready>0?" · "+when(ready):"";
        description.addView(label(shield.equals("available")?"1 blocco ogni 72 ore":shield.equals("active")?"Attivo"+(ready>0?" fino al "+when(ready):""):"Ricarica"+reload,13,muted,false));
        shieldLine.addView(description,new LinearLayout.LayoutParams(0,-2,1));
        if(shield.equals("available"))shieldLine.addView(button("Attiva",true,()->mutate("shield",new JSONObject(),"Scudo attivo!",null)),lp(-2,-2));
        else shieldLine.addView(label(shield.equals("active")?"✓":"🔒",19,accent,true),lp(-2,-2));
        sc.addView(shieldLine);
        List<JSONObject> members=items(arr(state,"members"));
        List<JSONObject> weekly=new ArrayList<>(members);weekly.sort(Comparator.comparingInt((JSONObject a)->a.optInt("week_points")).reversed());
        if(!weekly.isEmpty()&&weekly.get(0).optInt("week_points")>0){
            LinearLayout champ=card(p);caption(champ,"👑 RE DELLA SETTIMANA");JSONObject lead=weekly.get(0);LinearLayout r=row();r.addView(avatar(lead,51));LinearLayout c=col();c.setPadding(dp(10),0,0,0);c.addView(label(lead.optString("name"),22,white,true));c.addView(label(fmt(lead.optInt("week_points"))+" punti",14,accent,true));r.addView(c,new LinearLayout.LayoutParams(0,-2,1));champ.addView(r);
        }
        LinearLayout c=card(p);title(c,"Classifica","");
        LinearLayout filters=row();String[] labels={"Sempre","7g","24h","Punti"};
        rankFilters.clear();
        for(int i=0;i<PERIODS.length;i++){
            final String key=PERIODS[i];TextView b=button(labels[i],period.equals(key),()->{});
            b.setPadding(dp(6),dp(10),dp(6),dp(10));b.setOnClickListener(v->{if(!period.equals(key)){period=key;updateRankRows();}});
            rankFilters.add(b);filters.addView(b,new LinearLayout.LayoutParams(0,-2,1));
        }
        c.addView(filters);gap(c,8);rankRows=col();c.addView(rankRows,lp(-1,-2));updateRankRows();
    }
    private void updateRankRows(){
        if(rankRows==null||state==null)return;
        for(int i=0;i<rankFilters.size();i++){boolean selected=period.equals(PERIODS[i]);TextView b=rankFilters.get(i);b.setTextColor(selected?ink:white);b.setBackground(shape(selected?accent:panel,12,selected?0:line));}
        LinearLayout c=rankRows;c.removeAllViews();List<JSONObject> members=items(arr(state,"members"));
        members.sort(Comparator.comparingInt((JSONObject a)->a.optInt(period)).reversed().thenComparing(a->a.optString("name")));
        int index=0;for(JSONObject m:members){line(c);LinearLayout r=row();r.setPadding(0,dp(11),0,dp(11));TextView rank=label(index==0&&m.optInt(period)>0?"👑":String.valueOf(index+1),12,muted,true);r.addView(rank,lp(25,-2));r.addView(avatar(m,39));LinearLayout who=col();who.setPadding(dp(8),0,dp(3),0);who.addView(label(m.optString("name")+(m.optString("id").equals(session.optString("id"))?" (tu)":""),15,white,true));String t=m.optString("title");if(!t.isEmpty())who.addView(label(t,12,accent,false));r.addView(who,new LinearLayout.LayoutParams(0,-2,1));TextView number=label(fmt(m.optInt(period)),24,white,true);number.setGravity(Gravity.END);r.addView(number,lp(-2,-2));
            TextView note=button("📝",false,()->prompt("Segna +1 a "+m.optString("name"),"Puoi aggiungere una nota facoltativa.","Nota",180,n->add(m,n)));LinearLayout.LayoutParams notelp=lp(43,44);notelp.setMargins(dp(5),0,dp(5),0);r.addView(note,notelp);TextView add=button("+1",true,()->add(m,""));r.addView(add,lp(53,44));c.addView(r,lp(-1,-2));index++;}
        if(members.size()<2)full(c,"Invita gli amici",true,this::share);
    }
    private void add(JSONObject target,String note){
        String id=UUID.randomUUID().toString();
        mutate("add",Api.object("target",target.optString("id"),"note",note,"eventId",id),"",data->{
            JSONObject match=null;for(JSONObject e:items(arr(data,"events")))if(e.optString("id").equals(id)){match=e;break;}
            if(match==null){toast("Segnalazione inviata.");return;}
            if(match.optInt("blocked")==1){toast("🛡 Scudo! Punto bloccato.");return;}
            boolean combo=match.optInt("points")>1;effect(combo);toast(combo?"🔥 COMBO! +2 punti di gioco":"💥 "+target.optString("name")+" è stato sto cazzato!");
        });
    }
    private void effect(boolean combo){
        if(Store.prefs(this).getBoolean("sound",true))try{ToneGenerator t=new ToneGenerator(AudioManager.STREAM_MUSIC,60);t.startTone(combo?ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD:ToneGenerator.TONE_PROP_ACK,combo?220:120);ui.postDelayed(t::release,300);}catch(Exception ignored){}
        if(Store.prefs(this).getBoolean("vibrate",true))try{Vibrator v=getSystemService(Vibrator.class);if(v!=null&&v.hasVibrator())v.vibrate(VibrationEffect.createOneShot(combo?180:70,VibrationEffect.DEFAULT_AMPLITUDE));}catch(Exception ignored){}
        TextView flash=label(combo?"🔥 COMBO! +2":"⚡ +1!",39,ink,true);flash.setGravity(Gravity.CENTER);flash.setBackground(shape(accent,20,0));flash.setAlpha(0f);FrameLayout decor=findViewById(android.R.id.content);FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(dp(220),dp(108),Gravity.CENTER);decor.addView(flash,fp);flash.animate().alpha(1).scaleX(1.08f).scaleY(1.08f).setDuration(120).withEndAction(()->flash.animate().alpha(0).setStartDelay(350).setDuration(260).withEndAction(()->decor.removeView(flash)).start()).start();
    }
    private interface TextDone{void done(String s);}
    private void prompt(String title,String message,String hint,int max,TextDone cb){
        LinearLayout body=col();body.setPadding(dp(20),dp(6),dp(20),0);EditText e=input(body,hint,hint,"",max,true);
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setView(body).setNegativeButton("Annulla",null).setPositiveButton("Conferma",(d,w)->cb.done(e.getText().toString().trim())).show();
    }
    private void confirm(String title,String message,Runnable action){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("No",null).setPositiveButton("Sì",(d,w)->action.run()).show();}
    private void history(LinearLayout p){
        title(p,"Storico","");
        List<JSONObject> events=items(arr(state,"events"));if(events.isEmpty()){LinearLayout c=card(p);c.addView(label("Lo storico è vuoto.",18,white,true));return;}
        for(JSONObject e:events){
            LinearLayout c=card(p);boolean blocked=e.optInt("blocked")==1;
            c.addView(label(e.optString("target_name")+(blocked?"  🛡 BLOCCATO":"  +1")+(e.optInt("points")>1&&!blocked?"  🔥 COMBO":""),18,blocked?muted:accent,true));
            c.addView(label("Da "+e.optString("actor_name")+" · "+when(e.optLong("created_at")),13,muted,false));
            if(!e.optString("note").isEmpty()){gap(c,8);c.addView(label(e.optString("note"),16,white,false));}
            String status=e.optString("contest_status","");if(!status.isEmpty()&&!status.equals("null")){gap(c,8);c.addView(label("Tribunale: "+courtStatus(status),13,accent,true));}
            gap(c,8);
            if(!blocked&&e.optString("actor").equals(session.optString("id"))&&!status.equals("open"))full(c,"Annulla segnalazione",false,()->confirm("Annullare il punto?","Il conteggio condiviso verrà aggiornato.",()->mutate("undo",Api.object("id",e.optString("id")),"Punto annullato",null)));
            if(!blocked&&e.optString("target").equals(session.optString("id"))&&(status.isEmpty()||status.equals("null")))full(c,"⚖ Contesta",false,()->prompt("Apri un processo","Il gruppo voterà entro 24 ore. Motivazione obbligatoria.","Motivazione",180,reason->{if(reason.isEmpty()){toast("Scrivi una motivazione.");return;}mutate("contest",Api.object("id",e.optString("id"),"reason",reason),"Processo aperto!",data->newTab("court"));}));
        }
    }
    private String courtStatus(String s){return s.equals("open")?"In corso":s.equals("cancelled")?"Punto annullato":"Punto confermato";}
    private void court(LinearLayout p){
        title(p,"Tribunale","Voto a maggioranza · 24 ore");
        List<JSONObject> cases=items(arr(state,"contests"));if(cases.isEmpty()){LinearLayout c=card(p);c.addView(label("Nessuna contestazione",20,white,true));c.addView(label("Puoi contestare una sto cazzata ricevuta dalla scheda Storico.",15,muted,false));return;}
        for(JSONObject k:cases){LinearLayout c=card(p);caption(c,courtStatus(k.optString("status")).toUpperCase(Locale.ITALY));c.addView(label(k.optString("target_name")+" vs "+k.optString("actor_name"),21,white,true));gap(c,7);c.addView(label("Motivazione: "+k.optString("reason"),16,white,false));if(!k.optString("note").isEmpty())c.addView(label("Nota originale: "+k.optString("note"),14,muted,false));gap(c,10);
            int yes=k.optInt("confirm_votes"),no=k.optInt("cancel_votes"),eligible=k.optInt("electorate");c.addView(label("Conferma "+yes+"  ·  Annulla "+no+"  ·  "+eligible+" aventi diritto",14,accent,true));gap(c,10);
            if(k.optString("status").equals("open")&&(k.isNull("my_vote")||k.optString("my_vote").isEmpty())&&k.optInt("eligible")==1){LinearLayout r=row();r.addView(button("Conferma punto",false,()->vote(k,"confirm")),new LinearLayout.LayoutParams(0,-2,1));r.addView(button("Annulla punto",true,()->vote(k,"cancel")),new LinearLayout.LayoutParams(0,-2,1));c.addView(r);}
            else if(!k.isNull("my_vote")&&!k.optString("my_vote").isEmpty())c.addView(label("Hai votato: "+(k.optString("my_vote").equals("confirm")?"conferma":"annulla"),14,muted,false));
        }
    }
    private void vote(JSONObject k,String choice){confirm("Confermi il voto?","Il tuo voto non potrà essere modificato.",()->mutate("vote",Api.object("id",k.optString("id"),"choice",choice),"Voto registrato",null));}
    private void stats(LinearLayout p){
        title(p,"Statistiche","");
        JSONObject self=me();LinearLayout summary=card(p);summary.addView(label(fmt(self.optInt("total"))+"  sto cazzate",30,white,true));summary.addView(label(fmt(self.optInt("points"))+" punti di gioco · "+self.optInt("week")+" negli ultimi 7 giorni",14,accent,false));
        LinearLayout graph=card(p);title(graph,"Ultimi 7 giorni","Sto cazzate ricevute");
        List<JSONObject> days=items(arr(state,"personal"));long today=state.optLong("serverTime",System.currentTimeMillis())/86400000L;int max=1;
        for(JSONObject day:days)max=Math.max(max,day.optInt("total"));
        for(long date=today-6;date<=today;date++){int value=0;for(JSONObject d:days)if(d.optLong("day")==date)value=d.optInt("total");LinearLayout r=row();String d=DateTimeFormatter.ofPattern("EEE d",Locale.ITALIAN).withZone(ZoneId.of("UTC")).format(Instant.ofEpochMilli(date*86400000L));r.addView(label(d,12,muted,false),lp(66,-2));LinearLayout track=row();track.setBackground(shape(bg,5,0));View bar=new View(this);bar.setBackground(shape(accent,5,0));track.addView(bar,new LinearLayout.LayoutParams(0,dp(16),(float)value/max));track.addView(new View(this),new LinearLayout.LayoutParams(0,dp(16),Math.max(.0001f,1f-(float)value/max)));r.addView(track,new LinearLayout.LayoutParams(0,dp(16),1));TextView n=label("  "+value,14,white,true);n.setGravity(Gravity.END);r.addView(n,lp(40,-2));graph.addView(r,lp(-1,34));}
        LinearLayout trophies=card(p);title(trophies,"🏆 Trofei","");
        for(JSONObject a:items(arr(state,"achievements"))){boolean unlocked=a.optBoolean("unlocked");LinearLayout r=row();TextView icon=label(unlocked?"🏆":"🔒",26,unlocked?accent:muted,true);r.addView(icon,lp(43,46));LinearLayout desc=col();desc.addView(label(a.optString("label"),17,unlocked?white:muted,true));desc.addView(label(a.optInt("threshold")+" sto cazzate · "+a.optString("title"),13,muted,false));r.addView(desc,new LinearLayout.LayoutParams(0,-2,1));r.addView(label(unlocked?"✔":self.optInt("total")+"/"+a.optInt("threshold"),13,unlocked?accent:muted,true));trophies.addView(r);line(trophies);}
        LinearLayout rival=card(p);title(rival,"🔥 Rivalità","");
        if(arr(state,"rivalries").length()==0)rival.addView(label("Nessuna rivalità registrata.",14,muted,false));
        for(JSONObject x:items(arr(state,"rivalries"))){LinearLayout r=row();r.addView(label(x.optString("actor_name")+" → "+x.optString("target_name"),15,white,true),new LinearLayout.LayoutParams(0,-2,1));r.addView(label(fmt(x.optInt("total")),19,accent,true));rival.addView(r,lp(-1,43));line(rival);}
        LinearLayout hall=card(p);title(hall,"👑 Hall of Fame","Campioni mensili");
        if(arr(state,"hall").length()==0)hall.addView(label("Nessun campione mensile.",15,muted,false));
        for(JSONObject h:items(arr(state,"hall"))){LinearLayout r=row();LinearLayout desc=col();desc.addView(label(h.optString("name"),19,white,true));desc.addView(label(h.optString("month")+" · "+h.optInt("total")+" sto cazzate",13,muted,false));r.addView(desc,new LinearLayout.LayoutParams(0,-2,1));r.addView(label(h.optInt("points")+" pt",19,accent,true));hall.addView(r,lp(-1,-2));gap(hall,10);line(hall);}
    }
    private void setDraft(String k,String v){if(draft==null)draft=new JSONObject();try{draft.put(k,v);}catch(Exception ignored){}}
    private void profile(LinearLayout p){
        if(draft==null){JSONObject m=me();draft=Api.object("name",m.optString("name",session.optString("name")),"avatar",m.optString("avatar","⚡"),"photo",m.optString("photo",""),"theme",m.optString("theme","neon"),"title",m.optString("title",""));}
        title(p,"Profilo","");
        LinearLayout c=card(p);LinearLayout a=row();a.addView(avatar(draft,72));LinearLayout text=col();text.setPadding(dp(13),0,0,0);text.addView(label(draft.optString("name"),22,white,true));text.addView(label(draft.optString("title"),14,accent,true));a.addView(text,new LinearLayout.LayoutParams(0,-2,1));c.addView(a);gap(c,14);
        EditText name=input(c,"Soprannome","Soprannome",draft.optString("name"),30,false);name.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){setDraft("name",s.toString());}public void afterTextChanged(android.text.Editable editable){}});
        full(c,"Scegli una foto dal telefono",false,()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,PICK_PHOTO);}catch(Exception e){toast("Selettore foto non disponibile.");}});
        caption(c,"AVATAR");
        for(int i=0;i<AVATARS.length;i+=4){LinearLayout r=row();for(int j=i;j<Math.min(i+4,AVATARS.length);j++){String emoji=AVATARS[j];TextView b=button(emoji,draft.optString("avatar").equals(emoji)&&draft.optString("photo").isEmpty(),()->{setDraft("avatar",emoji);setDraft("photo","");render();});b.setTextSize(25);r.addView(b,new LinearLayout.LayoutParams(0,-2,1));}c.addView(r);gap(c,4);}
        gap(c,8);caption(c,"TITOLO");
        List<String> titles=new ArrayList<>();titles.add("");for(JSONObject ach:items(arr(state,"achievements")))if(ach.optBoolean("unlocked"))titles.add(ach.optString("title"));
        full(c,draft.optString("title").isEmpty()?"Nessun titolo ▾":draft.optString("title")+" ▾",false,()->{String[] names=new String[titles.size()];for(int idx=0;idx<titles.size();idx++)names[idx]=titles.get(idx).isEmpty()?"Nessun titolo":titles.get(idx);new AlertDialog.Builder(this).setTitle("Scegli titolo").setItems(names,(d,w)->{setDraft("title",titles.get(w));render();}).show();});
        gap(c,8);caption(c,"TEMA");
        for(int i=0;i<THEMES.length;i+=2){
            LinearLayout r=row();
            for(int j=i;j<Math.min(i+2,THEMES.length);j++){
                String[] t=THEMES[j];boolean unlocked=me().optInt("total")>=Integer.parseInt(t[2]);
                boolean selected=draft.optString("theme").equals(t[0]);
                LinearLayout tile=row();tile.setPadding(dp(9),dp(9),dp(9),dp(9));tile.setMinimumHeight(dp(54));
                tile.setBackground(shape(Color.parseColor(t[5]),12,selected?Color.parseColor(t[3]):Color.parseColor(t[6])));
                View dot=new View(this);dot.setBackground(shape(Color.parseColor(t[3]),9,0));tile.addView(dot,lp(20,20));
                TextView nameLabel=label((selected?"✓ ":"")+t[1]+(unlocked?"":" 🔒 "+t[2]),13,Color.parseColor(t[7]),true);
                nameLabel.setPadding(dp(7),0,0,0);tile.addView(nameLabel,new LinearLayout.LayoutParams(0,-2,1));
                tile.setContentDescription(t[1]+(selected?" selezionato":"")+(unlocked?"":" bloccato"));
                tile.setOnClickListener(v->{if(!unlocked){toast("Sblocca a "+t[2]+" sto cazzate.");return;}setDraft("theme",t[0]);render();});
                LinearLayout.LayoutParams tileParams=new LinearLayout.LayoutParams(0,-2,1);tileParams.setMargins(dp(2),dp(3),dp(2),dp(3));r.addView(tile,tileParams);
            }
            c.addView(r,lp(-1,-2));
        }
        gap(c,8);
        full(c,"Salva profilo",true,()->{JSONObject copy=draft;mutate("profile",copy,"Profilo aggiornato!",data->{try{session.put("name",me().optString("name"));Store.select(this,session);}catch(Exception ignored){}});});
        LinearLayout settings=card(p);title(settings,"Impostazioni","");
        toggle(settings,"Effetti sonori","sound");toggle(settings,"Vibrazione","vibrate");toggle(settings,"Notifiche","notifications");
        LinearLayout group=card(p);title(group,session.optString("group"),"");group.addView(label(session.optString("code"),20,accent,true));gap(group,9);full(group,"Copia codice gruppo",false,()->copy(session.optString("code"),"Codice gruppo"));full(group,"Condividi invito",true,this::share);full(group,"Cambia gruppo",false,this::switchGroup);
        LinearLayout account=card(p);title(account,"Recupero profilo","Salva il codice segreto prima di disinstallare.");
        full(account,"Mostra codice personale",false,()->new AlertDialog.Builder(this).setTitle("Codice personale segreto").setMessage(session.optString("token")).setPositiveButton("Copia",(d,w)->copy(session.optString("token"),"Codice personale")).setNegativeButton("Chiudi",null).show());
    }
    private void toggle(LinearLayout p,String text,String key){android.widget.Switch sw=new android.widget.Switch(this);sw.setText(text);sw.setTextColor(white);sw.setTextSize(16);sw.setPadding(0,dp(9),0,dp(9));sw.setChecked(Store.prefs(this).getBoolean(key,true));sw.setOnCheckedChangeListener((btn,checked)->{Store.prefs(this).edit().putBoolean(key,checked).apply();if(key.equals("notifications")){if(checked){Notify.schedule(this);if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIFICATION_PERMISSION);}else Notify.cancel(this);}});p.addView(sw,lp(-1,-2));}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);if(requestCode!=PICK_PHOTO||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();executor.execute(()->{
            try{
                BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,bounds);}
                BitmapFactory.Options opts=new BitmapFactory.Options();int sample=1;while(Math.max(bounds.outWidth,bounds.outHeight)/sample>512)sample*=2;opts.inSampleSize=sample;Bitmap bitmap;try(InputStream in=getContentResolver().openInputStream(uri)){bitmap=BitmapFactory.decodeStream(in,null,opts);}
                if(bitmap==null)throw new Exception("Foto non valida");
                int edge=Math.min(bitmap.getWidth(),bitmap.getHeight());Bitmap square=Bitmap.createBitmap(bitmap,(bitmap.getWidth()-edge)/2,(bitmap.getHeight()-edge)/2,edge,edge);
                Bitmap scaled=Bitmap.createScaledBitmap(square,160,160,true);ByteArrayOutputStream o=new ByteArrayOutputStream();scaled.compress(Bitmap.CompressFormat.JPEG,78,o);
                String photo="data:image/jpeg;base64,"+Base64.encodeToString(o.toByteArray(),Base64.NO_WRAP);
                if(photo.length()>65000)throw new Exception("Foto troppo grande");
                ui.post(()->{setDraft("photo",photo);render();});
            }catch(Exception e){ui.post(()->toast("Impossibile leggere la foto."));}
        });
    }
}
