package it.stocazzando.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.LinearInterpolator;
import java.util.Random;

/** Small, original native vector illustrations and GPU-friendly celebratory effects. */
final class PartyArt {
    static int blend(int a,int b,float f){
        return Color.rgb((int)(Color.red(a)+(Color.red(b)-Color.red(a))*f),(int)(Color.green(a)+(Color.green(b)-Color.green(a))*f),(int)(Color.blue(a)+(Color.blue(b)-Color.blue(a))*f));
    }
    static int alpha(int c,int a){return (c&0xffffff)|(a<<24);}
    static boolean light(int c){return Color.luminance(c)>.45f;}
    static final class Surface extends Drawable {
        final int bg,accent,edge; final String style; final boolean hero;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Surface(int bg,int accent,int edge,String style,boolean hero){this.bg=bg;this.accent=accent;this.edge=edge;this.style=style;this.hero=hero;}
        @Override public void draw(Canvas c){
            Rect b=getBounds();float w=b.width(),h=b.height();if(w<=0||h<=0)return;
            c.save();c.translate(b.left,b.top);RectF r=new RectF(0,0,w,h);
            float corner=hero?Math.min(h*.18f,w*.07f):0;
            Path clip=new Path();clip.addRoundRect(r,corner,corner,Path.Direction.CW);c.clipPath(clip);
            boolean bright=light(bg);
            p.setShader(new LinearGradient(0,0,w,h,new int[]{bg,blend(bg,accent,hero?.14f:bright?.045f:.09f),bg},null,Shader.TileMode.CLAMP));c.drawRect(r,p);
            p.setShader(new RadialGradient(w*(hero?.88f:.9f),h*.13f,Math.max(w*.75f,h*.40f),new int[]{alpha(accent,hero?54:bright?19:36),alpha(accent,0)},null,Shader.TileMode.CLAMP));c.drawRect(r,p);p.setShader(null);
            p.setColor(alpha(accent,hero?47:bright?15:19));p.setStrokeWidth(Math.max(1,w/330));p.setStyle(Paint.Style.STROKE);
            if(style.equals("paper")||style.equals("graphite")||style.equals("neon")||style.equals("arcade")){
                float step=w/(hero?15:13);
                for(float x=hero?w*.54f:0;x<w;x+=step)c.drawLine(x,0,x,h,p);
                for(float y=0;y<h;y+=step)c.drawLine(hero?w*.54f:0,y,w,y,p);
            }else if(style.equals("ocean")||style.equals("ice")||style.equals("forest")){
                for(int k=0;k<8;k++){Path path=new Path();float y=(k*.16f-.1f)*h;path.moveTo(0,y);path.cubicTo(w*.37f,y+h*.18f,w*.69f,y-h*.13f,w,y+h*.02f);c.drawPath(path,p);}
            }else if(style.equals("sunset")||style.equals("royal")||style.equals("cherry")){
                for(int k=1;k<7;k++)c.drawCircle(w*.89f,h*.13f,k*w*.15f,p);
            }else {
                p.setStyle(Paint.Style.FILL);Random random=new Random(76);
                for(int k=0;k<(hero?22:52);k++){float x=(hero?.55f:0)+random.nextFloat()*(hero?.45f:1);c.drawCircle(x*w,random.nextFloat()*h,Math.max(1,w/260)*(k%5==0?2:1),p);}
            }
            p.setStyle(Paint.Style.FILL);
            if(hero){
                p.setColor(alpha(accent,22));c.drawCircle(w*.92f,h*.13f,w*.28f,p);
                p.setColor(alpha(accent,105));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,w/260));c.drawRoundRect(new RectF(1,1,w-1,h-1),corner,corner,p);p.setStyle(Paint.Style.FILL);
            }
            c.restore();
        }
        @Override public void setAlpha(int a){}
        @Override public void setColorFilter(ColorFilter f){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    static final class Glyph extends View {
        final String type; final int color; final boolean animated;
        float phase; ValueAnimator anim;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Glyph(Context context,String type,int color,boolean animated){super(context);this.type=type;this.color=color;this.animated=animated;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(animated&&ValueAnimator.areAnimatorsEnabled()){
            anim=ValueAnimator.ofFloat(0,1);anim.setDuration(1900);anim.setInterpolator(new LinearInterpolator());anim.setRepeatCount(1);anim.addUpdateListener(a->{phase=(float)a.getAnimatedValue();invalidate();});anim.start();
        }}
        @Override protected void onDetachedFromWindow(){if(anim!=null){anim.cancel();anim=null;}super.onDetachedFromWindow();}
        void stroke(Canvas c,Path path,float width){p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(width);p.setColor(color);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float size=Math.min(getWidth(),getHeight());if(size==0)return;
            c.save();c.translate((getWidth()-size)/2,(getHeight()-size)/2);c.scale(size/48,size/48);p.setColor(color);p.setStyle(Paint.Style.FILL);
            Path x=new Path();
            switch(type){
                case "rank":
                    x.moveTo(27,5);x.lineTo(9,27);x.lineTo(22,27);x.lineTo(20,43);x.lineTo(39,20);x.lineTo(26,20);x.close();c.drawPath(x,p);break;
                case "history":
                    p.setStrokeWidth(3.2f);p.setStyle(Paint.Style.STROKE);c.drawCircle(24,24,16,p);
                    x.moveTo(24,13);x.lineTo(24,25);x.lineTo(32,29);stroke(c,x,3.2f);break;
                case "court":
                    x.moveTo(24,7);x.lineTo(24,39);x.moveTo(14,39);x.lineTo(34,39);x.moveTo(9,15);x.lineTo(39,15);x.moveTo(12,15);x.lineTo(5,29);x.lineTo(19,29);x.close();x.moveTo(36,15);x.lineTo(29,29);x.lineTo(43,29);x.close();stroke(c,x,2.7f);break;
                case "stats":
                    c.drawRoundRect(7,28,15,41,3,3,p);c.drawRoundRect(20,19,28,41,3,3,p);c.drawRoundRect(33,8,41,41,3,3,p);break;
                case "profile":
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.2f);c.drawCircle(24,15,8,p);x.moveTo(8,41);x.lineTo(8,35);x.cubicTo(8,22,40,22,40,35);x.lineTo(40,41);stroke(c,x,3.2f);break;
                case "crown": {
                    float lift=(float)Math.sin(phase*Math.PI)*-2.6f;c.translate(0,lift);
                    p.setColor(alpha(color,33));c.drawCircle(24,24,22,p);
                    x.moveTo(5,15);x.lineTo(15,24);x.lineTo(24,8);x.lineTo(33,24);x.lineTo(43,15);x.lineTo(38,35);x.lineTo(10,35);x.close();
                    p.setShader(new LinearGradient(0,8,0,39,new int[]{0xfffff2b1,0xffffc45f,0xffcb7420},null,Shader.TileMode.CLAMP));c.drawPath(x,p);c.drawRoundRect(11,37,37,41,2,2,p);p.setShader(null);
                    p.setColor(0xfffff3c1);for(float xx:new float[]{5,24,43})c.drawCircle(xx,xx==24?8:15,2.8f,p);
                    p.setColor(0xfffff6d5);spark(c,39,7,3+2*(float)Math.sin(phase*Math.PI),p);break;
                }
                case "shield": {
                    p.setColor(alpha(color,30));c.drawCircle(24,24,22,p);
                    x.moveTo(24,5);x.lineTo(40,12);x.lineTo(39,26);x.quadTo(36,38,24,44);x.quadTo(12,38,9,26);x.lineTo(8,12);x.close();
                    p.setShader(new LinearGradient(10,4,36,44,new int[]{blend(color,Color.WHITE,.45f),color,blend(color,0xff162432,.4f)},null,Shader.TileMode.CLAMP));c.drawPath(x,p);p.setShader(null);
                    p.setColor(0xff10263a);Path check=new Path();check.moveTo(16,24);check.lineTo(22,30);check.lineTo(33,18);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.4f);p.setStrokeCap(Paint.Cap.ROUND);c.drawPath(check,p);p.setStyle(Paint.Style.FILL);break;
                }
                case "trophy":
                    p.setColor(alpha(color,36));c.drawCircle(24,24,22,p);x.moveTo(12,8);x.lineTo(36,8);x.lineTo(34,22);x.quadTo(32,30,24,31);x.quadTo(16,30,14,22);x.close();c.drawPath(x,p);c.drawRoundRect(21,29,27,38,2,2,p);c.drawRoundRect(13,38,35,42,2,2,p);x.reset();x.moveTo(13,11);x.lineTo(6,11);x.quadTo(5,25,16,25);x.moveTo(35,11);x.lineTo(42,11);x.quadTo(43,25,32,25);stroke(c,x,3);break;
            }
            p.setShader(null);p.setStyle(Paint.Style.FILL);c.restore();
        }
    }
    static void spark(Canvas c,float x,float y,float s,Paint p){Path path=new Path();path.moveTo(x,y-s);path.quadTo(x+s*.18f,y-s*.18f,x+s,y);path.quadTo(x+s*.18f,y+s*.18f,x,y+s);path.quadTo(x-s*.18f,y+s*.18f,x-s,y);path.quadTo(x-s*.18f,y-s*.18f,x,y-s);path.close();c.drawPath(path,p);}
    /** A finite, non-touch-blocking overlay: points, combo, shield and unlock effects. */
    static final class Burst extends View {
        final String headline,detail,kind;final int color;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final float[] angles=new float[34],speeds=new float[34],spins=new float[34];
        float f;ValueAnimator animator;Runnable completion;
        Burst(Context ctx,String kind,String headline,String detail,int color,Runnable completion){super(ctx);this.kind=kind;this.headline=headline;this.detail=detail;this.color=color;this.completion=completion;setClickable(false);setFocusable(false);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            Random r=new Random(57);for(int i=0;i<angles.length;i++){angles[i]=(float)(r.nextDouble()*Math.PI*2);speeds[i]=.6f+r.nextFloat()*.8f;spins[i]=r.nextFloat()*360;}
        }
        void play(){
            animator=ValueAnimator.ofFloat(0,1);animator.setDuration(kind.equals("trophy")?1750:1200);animator.setInterpolator(new LinearInterpolator());animator.addUpdateListener(a->{f=(float)a.getAnimatedValue();invalidate();});animator.addListener(new AnimatorListenerAdapter(){@Override public void onAnimationEnd(Animator a){if(completion!=null){Runnable r=completion;completion=null;r.run();}}});animator.start();
        }
        @Override protected void onDetachedFromWindow(){completion=null;if(animator!=null)animator.cancel();super.onDetachedFromWindow();}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),cx=w/2,cy=h*.40f,m=Math.min(w,h),density=getResources().getDisplayMetrics().density;
            float fade=Math.max(0,Math.min(1,(1-f)/.24f)),appear=Math.min(1,f/.13f);
            float strength=kind.equals("combo")?1.18f:1;
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(2,5*density*(1-f)));p.setColor(alpha(color,(int)(130*(1-f))));c.drawCircle(cx,cy,m*(.07f+.41f*f),p);
            if(kind.equals("shield")||kind.equals("combo")){p.setColor(alpha(color,(int)(105*(1-f))));c.drawCircle(cx,cy,m*(.04f+.32f*f),p);}
            p.setStyle(Paint.Style.FILL);
            for(int i=0;i<angles.length;i++){
                float rad=m*(.045f+f*.42f)*speeds[i]*strength;
                float px=cx+(float)Math.cos(angles[i])*rad,py=cy+(float)Math.sin(angles[i])*rad+m*.16f*f*f;
                int tint=i%4==0?0xffffe8a4:i%3==0?0xffffffff:color;
                if(kind.equals("combo")&&i%3==0)tint=0xffff7449;
                p.setColor(alpha(tint,(int)(225*fade*appear)));c.save();c.rotate(spins[i]+f*230,px,py);
                float sz=(i%3==0?6:3.5f)*density*(1-.35f*f);
                if(i%3==0)spark(c,px,py,sz*1.6f,p);else c.drawRoundRect(px-sz,py-sz*.55f,px+sz,py+sz*.55f,2,2,p);
                c.restore();
            }
            float boxW=Math.min(w-32*density,300*density),boxH=kind.equals("trophy")?125*density:108*density;
            float bounce=Math.min(1,f/.19f);float scale=.72f+.28f*bounce+.12f*(float)Math.sin(bounce*Math.PI);
            float y=cy-22*density*f;c.save();c.translate(cx,y);c.scale(scale,scale);
            RectF box=new RectF(-boxW/2,-boxH/2,boxW/2,boxH/2);
            p.setColor(alpha(0xff0c121b,(int)(238*fade*appear)));c.drawRoundRect(box,24*density,24*density,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*density);p.setColor(alpha(color,(int)(255*fade*appear)));c.drawRoundRect(box,24*density,24*density,p);p.setStyle(Paint.Style.FILL);
            p.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);p.setTextSize((kind.equals("point")?49:29)*density);while(p.measureText(headline)>boxW-25*density)p.setTextSize(p.getTextSize()*.92f);p.setColor(alpha(color,(int)(255*fade*appear)));c.drawText(headline,0,-1*density,p);
            p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextSize(15*density);String sub=detail;while(sub.length()>1&&p.measureText(sub)>boxW-24*density)sub=sub.substring(0,sub.length()-2)+"…";p.setColor(alpha(0xffffffff,(int)(230*fade*appear)));c.drawText(sub,0,28*density,p);
            c.restore();
        }
    }
}
