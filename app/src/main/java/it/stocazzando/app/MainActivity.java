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
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.animation.ValueAnimator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.text.TextUtils;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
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
    private String themeId="neon";
    private final Map<String,Integer> rankPositions=new HashMap<>(),rankScores=new HashMap<>();
    private String rankSnapshotPeriod="";
    private int displayedTotal=-1;
    private PartyArt.Burst burst;
    private boolean animateRankChange=false;
    private boolean motion(){return Store.prefs(this).getBoolean("motion",true)&&ValueAnimator.areAnimatorsEnabled();}
    private int mix(int a,int b,float f){return PartyArt.blend(a,b,f);}
    private GradientDrawable gradient(int start,int end,int radius,int border){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});d.setCornerRadius(dp(radius));if(border!=0)d.setStroke(dp(1),border);return d;}
    private RippleDrawable tap(GradientDrawable d,int c){return new RippleDrawable(ColorStateList.valueOf(PartyArt.alpha(c,44)),d,null);}
    private void press(View v){if(!motion())return;v.animate().cancel();v.setScaleX(.95f);v.setScaleY(.95f);v.animate().scaleX(1).scaleY(1).setDuration(240).setInterpolator(new OvershootInterpolator(2f)).start();}
    private void countTo(TextView v,int old,int value){if(!motion()||old<0||old==value){v.setText(fmt(value));return;}ValueAnimator a=ValueAnimator.ofInt(old,value);a.setDuration(430);a.setInterpolator(new DecelerateInterpolator());a.addUpdateListener(x->{if(v.isAttachedToWindow())v.setText(fmt((int)x.getAnimatedValue()));});a.start();}
    private PartyArt.Glyph glyph(String type,int color,boolean animate){return new PartyArt.Glyph(this,type,color,animate&&motion());}
    private void resetRank(){rankPositions.clear();rankScores.clear();rankSnapshotPeriod="";displayedTotal=-1;animateRankChange=false;}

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
        TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setIncludeFontPadding(false);v.setLineSpacing(dp(2),1f);v.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return v;
    }
    private void line(LinearLayout parent){View v=new View(this);v.setBackgroundColor(line);parent.addView(v,lp(-1,1));}
    private TextView button(String t,boolean primary,Runnable action){
        TextView b=label(t,15,primary?ink:white,true);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(48));b.setPadding(dp(13),dp(10),dp(13),dp(10));
        b.setBackground(tap(primary?gradient(mix(accent,Color.WHITE,.12f),accent,15,PartyArt.alpha(white,36)):gradient(mix(panel,accent,.07f),panel,15,line),primary?ink:accent));
        b.setClickable(true);b.setFocusable(true);b.setOnClickListener(v->{if(!busy){press(b);action.run();}else toast("Operazione in corso…");});return b;
    }
    private void full(LinearLayout p,String t,boolean primary,Runnable action){p.addView(button(t,primary,action),lp(-1,-2));gap(p,8);}
    private LinearLayout card(LinearLayout p){LinearLayout c=col();c.setPadding(dp(16),dp(16),dp(16),dp(16));c.setBackground(gradient(mix(panel,accent,.045f),panel,22,line));c.setElevation(dp(2));p.addView(c,lp(-1,-2));gap(p,12);return c;}
    private void title(LinearLayout p,String t,String subtitle){p.addView(label(t,25,white,true));if(!subtitle.isEmpty()){gap(p,4);p.addView(label(subtitle,13,muted,false));}gap(p,14);}
    private void caption(LinearLayout p,String t){p.addView(label(t,12,muted,true));gap(p,4);}
    private EditText input(LinearLayout p,String name,String hint,String value,int max,boolean multi){
        p.addView(label(name,14,white,true));gap(p,4);EditText e=new EditText(this);e.setTextColor(white);e.setHintTextColor(muted);e.setTextSize(16);e.setHint(hint);e.setText(value);e.setPadding(dp(13),dp(10),dp(13),dp(10));e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setSingleLine(!multi);e.setBackground(shape(mix(bg,panel,.45f),14,line));if(multi)e.setMinLines(3);else e.setMinHeight(dp(48));p.addView(e,lp(-1,-2));gap(p,12);return e;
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
        themeId=t;String[] p=palette(t);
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
        root.setBackground(new PartyArt.Surface(bg,accent,line,themeId,false));
        LinearLayout head=row();head.setPadding(dp(17),dp(10),dp(17),dp(11));
        ImageView bolt=new ImageView(this);bolt.setImageResource(R.drawable.ic_launcher);bolt.setScaleType(ImageView.ScaleType.CENTER_CROP);bolt.setBackground(shape(Color.rgb(197,251,80),13,0));bolt.setClipToOutline(true);head.addView(bolt,lp(42,42));
        TextView brand=label("Sto Cazzando",22,white,true);brand.setPadding(dp(10),0,dp(8),0);brand.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));brand.setMaxLines(1);brand.setEllipsize(TextUtils.TruncateAt.END);head.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        if(Store.hasSession(session)){TextView invite=button("＋ Invita",false,this::share);invite.setTextSize(13);head.addView(invite,lp(-2,46));}
        root.addView(head,lp(-1,-2));
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);content=col();content.setPadding(dp(16),dp(8),dp(16),dp(26));scroll.addView(content,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(!Store.hasSession(session)){onboarding(content);}
        else if(state==null){title(content,session.optString("group","Il tuo gruppo"),"Ciao, "+session.optString("name"));if(!error.isEmpty()){content.addView(label(error,15,0xffffa7a7,false));full(content,"Riprova",true,()->refresh(true));}else{ProgressBar progress=new ProgressBar(this);content.addView(progress,lp(45,45));gap(content,12);content.addView(label("Caricamento…",16,muted,false));}full(content,"Cambia gruppo",false,this::switchGroup);}
        else {
            if(!error.isEmpty()){content.addView(label(error,15,0xffffa7a7,false));full(content,"Riprova",false,()->refresh(true));}
            switch(tab){case "history":history(content);break;case "court":court(content);break;case "stats":stats(content);break;case "profile":profile(content);break;default:ranking(content);}
            bottomNav();
        }
        ScrollView currentScroll=scroll;currentScroll.post(()->currentScroll.scrollTo(0,old));
    }
    private void newTab(String t){if(t.equals(tab))return;tab=t;draft=null;scroll=null;animateRankChange=false;render();
        if(motion()&&content!=null){content.setTranslationY(dp(9));content.setAlpha(.76f);content.animate().translationY(0).alpha(1).setDuration(190).setInterpolator(new DecelerateInterpolator()).start();}
    }
    private void bottomNav(){
        nav=row();nav.setPadding(dp(7),dp(7),dp(7),dp(6));nav.setBackground(gradient(mix(panel,bg,.1f),bg,0,line));
        String[] tabs={"rank","history","court","stats","profile"};String[] names={"Contatore","Storico","Tribunale","Statistiche","Profilo"};
        for(int i=0;i<tabs.length;i++){
            final String key=tabs[i];boolean active=tab.equals(key);
            LinearLayout b=col();b.setGravity(Gravity.CENTER);b.setPadding(0,dp(5),0,dp(5));b.setMinimumHeight(dp(60));
            b.setBackground(tap(shape(active?mix(panel,accent,.12f):Color.TRANSPARENT,17,active?PartyArt.alpha(accent,62):0),accent));
            b.addView(glyph(key,active?accent:muted,false),lp(25,25));gap(b,4);
            TextView title=label(names[i],10.5f,active?accent:muted,active);title.setGravity(Gravity.CENTER);title.setSingleLine();b.addView(title);
            b.setContentDescription(names[i]);b.setSelected(active);b.setClickable(true);b.setFocusable(true);b.setOnClickListener(v->newTab(key));
            LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,-2,1);q.setMargins(dp(2),0,dp(2),0);nav.addView(b,q);
        }root.addView(nav,lp(-1,-2));
    }
    private void onboarding(LinearLayout p){
        LinearLayout welcome=row();welcome.setPadding(dp(16),dp(20),dp(12),dp(20));welcome.setBackground(new PartyArt.Surface(panel,accent,line,themeId,true));
        LinearLayout words=col();TextView hero=label("Chi è stato\nsto cazzato?",31,white,true);hero.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));hero.setLineSpacing(0,.96f);words.addView(hero);
        welcome.addView(words,new LinearLayout.LayoutParams(0,-2,1));ImageView art=new ImageView(this);art.setImageResource(R.drawable.ic_launcher);art.setBackground(shape(bg,22,0));art.setClipToOutline(true);welcome.addView(art,lp(94,94));p.addView(welcome,lp(-1,-2));gap(p,15);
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
        resetRank();Store.select(this,s);session=s;state=null;draft=null;stateHash="";busy=false;error="";tab="rank";period="total";scroll=null;render();refresh(true);Notify.schedule(this);
    }
    private void switchGroup(){resetRank();Store.leave(this);session=new JSONObject();state=null;draft=null;stateHash="";error="";tab="rank";joining=false;joinCode="";scroll=null;render();}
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
            String earned=null;JSONObject received=null;
            if(old!=null&&foreground&&changed){
                Set<String> seenEvents=new HashSet<>();for(JSONObject e:items(arr(old,"events")))seenEvents.add(e.optString("id"));
                for(JSONObject e:items(arr(response,"events")))if(!seenEvents.contains(e.optString("id"))&&e.optLong("created_at")>=old.optLong("serverTime")&&e.optString("target").equals(session.optString("id"))&&!e.optString("actor").equals(session.optString("id"))){received=e;break;}
                Set<Integer> unlocked=new HashSet<>();for(JSONObject a:items(arr(old,"achievements")))if(a.optBoolean("unlocked"))unlocked.add(a.optInt("threshold"));
                for(JSONObject a:items(arr(response,"achievements")))if(a.optBoolean("unlocked")&&!unlocked.contains(a.optInt("threshold")))earned=a.optString("label");
            }
            if(force||old==null||(changed&&!tab.equals("profile"))){animateRankChange=old!=null&&changed&&tab.equals("rank");render();animateRankChange=false;}
            if(received!=null){boolean blocked=received.optInt("blocked")==1;String actor=received.optString("actor_name");celebrate(blocked?"shield":"point",blocked?"SCUDO!":"+1",blocked?"Punto bloccato":actor+" ti ha sto cazzato!",blocked?0xff83d7ff:accent);toast(blocked?"Scudo: punto bloccato":actor+" ti ha sto cazzato!");}
            if(earned!=null){String title=earned;String member=session.optString("id");ui.postDelayed(()->{if(foreground&&member.equals(session.optString("id"))){celebrate("trophy","TROFEO!",title,0xffffcb63);toast("Trofeo sbloccato: "+title);}},received!=null||busy?1500:700);}
        }catch(Exception e){animateRankChange=false;render();}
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
        TextView view=label(member.optString("avatar","⚡"),size*.48f,ink,true);view.setGravity(Gravity.CENTER);view.setBackground(gradient(mix(accent,Color.WHITE,.16f),accent,14,PartyArt.alpha(white,48)));view.setLayoutParams(lp(size,size));return view;
    }
    private String when(long ms){return DateTimeFormatter.ofPattern("d MMM · HH:mm",Locale.ITALIAN).withZone(ZoneId.of("Europe/Rome")).format(Instant.ofEpochMilli(ms));}
    private void ranking(LinearLayout p){
        title(p,obj(state,"group").optString("name"),arr(state,"members").length()+" partecipanti");
        JSONObject summary=obj(state,"summary");
        LinearLayout hero=col();hero.setPadding(dp(17),dp(14),dp(17),dp(14));hero.setBackground(new PartyArt.Surface(panel,accent,line,themeId,true));
        LinearLayout top=row();LinearLayout numbers=col();
        TextView eyebrow=label("STO CAZZATE",12,muted,true);eyebrow.setLetterSpacing(.1f);numbers.addView(eyebrow);gap(numbers,4);
        TextView total=label(fmt(summary.optInt("total")),55,accent,true);total.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));numbers.addView(total);countTo(total,animateRankChange?displayedTotal:-1,summary.optInt("total"));displayedTotal=summary.optInt("total");
        top.addView(numbers,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout score=col();score.setGravity(Gravity.END);score.addView(glyph("rank",accent,false),lp(29,29));gap(score,3);score.addView(label(fmt(summary.optInt("points"))+" pt",21,white,true));top.addView(score,lp(-2,-2));hero.addView(top);gap(hero,12);
        LinearLayout metrics=row();
        for(String[] a:new String[][]{{"24 ore","day"},{"7 giorni","week"}}){
            LinearLayout k=row();k.setGravity(Gravity.CENTER_VERTICAL);k.setBackground(shape(mix(bg,panel,.42f),12,PartyArt.alpha(accent,40)));k.setPadding(dp(11),dp(9),dp(11),dp(9));
            k.addView(label(a[0],13,muted,true),new LinearLayout.LayoutParams(0,-2,1));k.addView(label(fmt(summary.optInt(a[1])),23,white,true));
            LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,-2,1);q.setMargins(dp(2),0,dp(2),0);metrics.addView(k,q);
        }hero.addView(metrics);p.addView(hero,lp(-1,-2));gap(p,12);
        String shield=state.optString("shield","available");LinearLayout sc=card(p);
        LinearLayout shieldLine=row();boolean active=shield.equals("active");int shieldColor=active?0xff83d7ff:accent;
        shieldLine.addView(glyph("shield",shieldColor,active),lp(39,44));LinearLayout description=col();description.setPadding(dp(10),0,dp(8),0);description.addView(label("Scudo",17,white,true));gap(description,4);
        long ready=state.optLong("shieldReadyAt",0);String reload=ready>0?" · "+when(ready):"";
        description.addView(label(shield.equals("available")?"1 blocco / 72 ore":active?"Attivo"+(ready>0?" · "+when(ready):""):"Ricarica"+reload,12,muted,false));
        shieldLine.addView(description,new LinearLayout.LayoutParams(0,-2,1));
        if(shield.equals("available"))shieldLine.addView(button("Attiva",true,()->mutate("shield",new JSONObject(),"Scudo attivo!",data->celebrate("shield","SCUDO ATTIVO","Prossimo punto bloccato",0xff83d7ff))),lp(-2,-2));
        else shieldLine.addView(label(active?"✓":"🔒",17,accent,true),lp(-2,-2));sc.addView(shieldLine);
        LinearLayout c=card(p);title(c,"Classifica","");
        LinearLayout filters=row();filters.setPadding(dp(3),dp(3),dp(3),dp(3));filters.setBackground(shape(bg,16,line));String[] labels={"Sempre","7g","24h","Punti"};
        rankFilters.clear();
        for(int i=0;i<PERIODS.length;i++){
            final String key=PERIODS[i];TextView b=label(labels[i],13,muted,true);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(42));b.setPadding(dp(4),dp(9),dp(4),dp(9));b.setClickable(true);b.setFocusable(true);
            b.setOnClickListener(v->{if(!period.equals(key)){period=key;updateRankRows(true);}});
            rankFilters.add(b);filters.addView(b,new LinearLayout.LayoutParams(0,-2,1));
        }
        c.addView(filters);gap(c,10);rankRows=col();c.addView(rankRows,lp(-1,-2));updateRankRows(animateRankChange);
        List<JSONObject> weekly=items(arr(state,"members"));weekly.sort(Comparator.comparingInt((JSONObject a)->a.optInt("week_points")).reversed());
        if(!weekly.isEmpty()&&weekly.get(0).optInt("week_points")>0){
            LinearLayout champ=card(p);champ.setBackground(gradient(mix(panel,0xffffcb63,.13f),panel,22,mix(line,0xffffcb63,.6f)));
            JSONObject lead=weekly.get(0);LinearLayout r=row();FrameLayout crowned=new FrameLayout(this);View a=avatar(lead,57);FrameLayout.LayoutParams av=new FrameLayout.LayoutParams(dp(57),dp(57),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);crowned.addView(a,av);
            PartyArt.Glyph crown=glyph("crown",0xffffcb63,true);FrameLayout.LayoutParams co=new FrameLayout.LayoutParams(dp(46),dp(46),Gravity.TOP|Gravity.CENTER_HORIZONTAL);crowned.addView(crown,co);r.addView(crowned,lp(70,87));
            LinearLayout info=col();info.setPadding(dp(11),0,0,0);info.addView(label("Re della settimana",12,muted,true));gap(info,5);info.addView(label(lead.optString("name"),24,white,true));gap(info,5);info.addView(label(fmt(lead.optInt("week_points"))+" punti",15,PartyArt.light(bg)?0xff86510b:0xffffcb63,true));r.addView(info,new LinearLayout.LayoutParams(0,-2,1));champ.addView(r);
        }
    }
    private void updateRankRows(boolean animate){
        if(rankRows==null||state==null)return;
        for(int i=0;i<rankFilters.size();i++){boolean selected=period.equals(PERIODS[i]);TextView b=rankFilters.get(i);b.setSelected(selected);b.setTextColor(selected?ink:muted);b.setBackground(tap(shape(selected?accent:Color.TRANSPARENT,12,0),selected?ink:accent));}
        boolean samePeriod=period.equals(rankSnapshotPeriod);
        Map<String,Integer> oldPositions=new HashMap<>(rankPositions),oldValues=new HashMap<>(rankScores);rankPositions.clear();rankScores.clear();
        LinearLayout c=rankRows;c.removeAllViews();List<JSONObject> members=items(arr(state,"members"));
        members.sort(Comparator.comparingInt((JSONObject a)->a.optInt(period)).reversed().thenComparing(a->a.optString("name")));
        int index=0;
        for(JSONObject m:members){
            final String id=m.optString("id");int value=m.optInt(period);Integer previous=oldPositions.get(id),previousScore=oldValues.get(id);
            LinearLayout r=row();r.setMinimumHeight(dp(69));r.setPadding(dp(7),dp(9),dp(7),dp(9));
            boolean leader=index==0&&value>0;int frame=leader?mix(line,accent,.5f):line;r.setBackground(gradient(mix(panel,accent,leader?.075f:.025f),mix(bg,panel,.75f),17,frame));
            TextView rank=label(String.format(Locale.ITALY,"%02d",index+1),12,leader?accent:muted,true);rank.setGravity(Gravity.CENTER);r.addView(rank,lp(23,-2));
            View portrait=avatar(m,40);r.addView(portrait);LinearLayout who=col();who.setPadding(dp(9),0,dp(3),0);
            TextView name=label(m.optString("name")+(id.equals(session.optString("id"))?" (tu)":""),15,white,true);name.setMaxLines(2);name.setEllipsize(TextUtils.TruncateAt.END);who.addView(name);
            String t=m.optString("title");if(!t.isEmpty()){gap(who,3);who.addView(label(t,11,accent,false));}r.addView(who,new LinearLayout.LayoutParams(0,-2,1));
            TextView number=label(fmt(value),24,white,true);number.setGravity(Gravity.END);r.addView(number,lp(-2,-2));if(animate&&samePeriod&&previousScore!=null)countTo(number,previousScore,value);
            TextView note=button("✎",false,()->prompt("Segna +1 a "+m.optString("name"),"Nota facoltativa.","Nota",180,n->add(m,n)));note.setContentDescription("Aggiungi una nota a "+m.optString("name"));note.setTextSize(19);note.setPadding(0,0,0,0);LinearLayout.LayoutParams notelp=lp(38,48);notelp.setMargins(dp(5),0,dp(5),0);r.addView(note,notelp);
            TextView add=button("+1",true,()->add(m,""));add.setTextSize(19);add.setPadding(0,0,0,0);add.setContentDescription("Segna +1 a "+m.optString("name"));r.addView(add,lp(49,48));
            c.addView(r,lp(-1,-2));gap(c,7);rankPositions.put(id,index);rankScores.put(id,value);
            if(animate&&motion()&&previous!=null&&previous!=index){float delta=Math.max(-140,Math.min(140,(previous-index)*76));r.setTranslationY(dp(delta));r.setAlpha(.8f);r.animate().translationY(0).alpha(1).setDuration(390).setInterpolator(new DecelerateInterpolator()).start();}
            else if(animate&&motion()&&samePeriod&&previousScore!=null&&previousScore!=value){number.setScaleX(1.18f);number.setScaleY(1.18f);number.animate().scaleX(1).scaleY(1).setDuration(380).setInterpolator(new OvershootInterpolator()).start();}
            index++;
        }
        rankSnapshotPeriod=period;
        if(members.size()<2)full(c,"Invita gli amici",true,this::share);
    }
    private void add(JSONObject target,String note){
        String id=UUID.randomUUID().toString();
        mutate("add",Api.object("target",target.optString("id"),"note",note,"eventId",id),"",data->{
            JSONObject match=null;for(JSONObject e:items(arr(data,"events")))if(e.optString("id").equals(id)){match=e;break;}
            if(match==null){toast("Segnalazione inviata.");return;}
            if(match.optInt("blocked")==1){celebrate("shield","SCUDO!","Punto bloccato",0xff83d7ff);toast("Scudo! Punto bloccato.");return;}
            boolean combo=match.optInt("points")>1;effect(combo,target.optString("name"));toast(combo?"Combo! +2 punti di gioco":target.optString("name")+" è stato sto cazzato!");
        });
    }
    private void effect(boolean combo,String name){
        if(Store.prefs(this).getBoolean("sound",true))try{ToneGenerator t=new ToneGenerator(AudioManager.STREAM_MUSIC,60);t.startTone(combo?ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD:ToneGenerator.TONE_PROP_ACK,combo?220:120);ui.postDelayed(t::release,300);}catch(Exception ignored){}
        if(Store.prefs(this).getBoolean("vibrate",true))try{Vibrator v=getSystemService(Vibrator.class);if(v!=null&&v.hasVibrator())v.vibrate(VibrationEffect.createOneShot(combo?180:70,VibrationEffect.DEFAULT_AMPLITUDE));}catch(Exception ignored){}
        celebrate(combo?"combo":"point",combo?"COMBO +2":"+1",name,combo?0xffffa04f:accent);
    }
    private void celebrate(String kind,String headline,String detail,int color){
        if(!motion()||!foreground||isFinishing()||isDestroyed())return;
        if(Color.luminance(color)<.23f)color=mix(color,Color.WHITE,.44f);
        FrameLayout decor=findViewById(android.R.id.content);
        if(burst!=null){decor.removeView(burst);burst=null;}
        final PartyArt.Burst[] holder=new PartyArt.Burst[1];PartyArt.Burst b=new PartyArt.Burst(this,kind,headline,detail,color,()->{decor.removeView(holder[0]);if(burst==holder[0])burst=null;});holder[0]=b;
        burst=b;decor.addView(b,new FrameLayout.LayoutParams(-1,-1));b.play();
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
        for(long date=today-6;date<=today;date++){int value=0;for(JSONObject d:days)if(d.optLong("day")==date)value=d.optInt("total");LinearLayout r=row();String d=DateTimeFormatter.ofPattern("EEE d",Locale.ITALIAN).withZone(ZoneId.of("UTC")).format(Instant.ofEpochMilli(date*86400000L));r.addView(label(d,12,muted,false),lp(66,-2));LinearLayout track=row();track.setBackground(shape(bg,5,0));View bar=new View(this);bar.setBackground(gradient(mix(accent,Color.WHITE,.16f),accent,7,0));track.addView(bar,new LinearLayout.LayoutParams(0,dp(16),(float)value/max));track.addView(new View(this),new LinearLayout.LayoutParams(0,dp(16),Math.max(.0001f,1f-(float)value/max)));r.addView(track,new LinearLayout.LayoutParams(0,dp(16),1));TextView n=label("  "+value,14,white,true);n.setGravity(Gravity.END);r.addView(n,lp(40,-2));graph.addView(r,lp(-1,34));}
        LinearLayout trophies=card(p);title(trophies,"🏆 Trofei","");
        for(JSONObject a:items(arr(state,"achievements"))){boolean unlocked=a.optBoolean("unlocked");LinearLayout r=row();View icon=unlocked?glyph("trophy",PartyArt.light(bg)?0xff9a5d11:0xffffcb63,true):label("🔒",23,muted,true);r.addView(icon,lp(43,46));LinearLayout desc=col();desc.addView(label(a.optString("label"),17,unlocked?white:muted,true));desc.addView(label(a.optInt("threshold")+" sto cazzate · "+a.optString("title"),13,muted,false));r.addView(desc,new LinearLayout.LayoutParams(0,-2,1));r.addView(label(unlocked?"✔":self.optInt("total")+"/"+a.optInt("threshold"),13,unlocked?accent:muted,true));trophies.addView(r);line(trophies);}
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
        LinearLayout c=card(p);LinearLayout a=row();a.addView(avatar(draft,72));LinearLayout text=col();text.setPadding(dp(13),0,0,0);text.addView(label(draft.optString("name"),22,white,true));if(!draft.optString("title").isEmpty()){gap(text,5);text.addView(label(draft.optString("title"),14,accent,true));}a.addView(text,new LinearLayout.LayoutParams(0,-2,1));c.addView(a);gap(c,14);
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
                tile.setBackground(gradient(Color.parseColor(t[5]),Color.parseColor(t[4]),15,selected?Color.parseColor(t[3]):Color.parseColor(t[6])));
                View dot=new View(this);dot.setBackground(new PartyArt.Surface(Color.parseColor(t[5]),Color.parseColor(t[3]),Color.parseColor(t[6]),t[0],true));tile.addView(dot,lp(32,32));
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
        toggle(settings,"Animazioni","motion");toggle(settings,"Effetti sonori","sound");toggle(settings,"Vibrazione","vibrate");toggle(settings,"Notifiche","notifications");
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
                ui.post(()->{if(!tab.equals("profile")||draft==null)return;setDraft("photo",photo);render();});
            }catch(Exception e){ui.post(()->toast("Impossibile leggere la foto."));}
        });
    }
}
