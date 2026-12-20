package sa.sakina.home;
import android.widget.*;
import android.view.*;
import android.text.*;
import java.util.*;
public class Pages implements Runnable {
 int rows=3;

 final TextView t; final String full; final ArrayList<String> parts=new ArrayList<>(); int i;
 Pages(TextView v,String s){t=v; full=s;}
 public static void show(TextView t,CharSequence s){
  if(t==null)return;
   t.setGravity(17);
  
  Object old=t.getTag(0x7f090072);
  if(old instanceof Pages)t.removeCallbacks((Pages)old);
  Pages p=new Pages(t,s==null?"":s.toString().replaceAll("(?i)<br */?>"," ").replace("&nbsp;"," ").trim());
  t.setTag(0x7f090072,p);
  t.setContentDescription(p.full);
  t.setBreakStrategy(0); t.setHyphenationFrequency(0);
  t.setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE);t.setMaxLines(8);t.setMinLines(1); t.setEllipsize(null);
  if(t.getWidth()>0)p.run();else {t.setText(s);t.post(p);}
 }
 public void run(){
  if(t.getTag(0x7f090072)!=this)return;
  if(i>0&&!t.hasWindowFocus()){if(t.isAttachedToWindow())t.postDelayed(this,1500);return;}
  if(parts.isEmpty()){
   int w=t.getWidth()-t.getCompoundPaddingLeft()-t.getCompoundPaddingRight();
   if(w<=0 || full.isEmpty()){t.setText(full);return;}
   boolean verse=t.getId()==0x7f090072;
   Home home=(Home)t.getContext();
   int h=t.getHeight()-t.getPaddingTop()-t.getPaddingBottom();
   if(h<=0){t.postDelayed(this,80);return;}
   int min=home.dp((verse?14:13)+home.opt("size"));
   int size=home.dp((verse?20:16)+home.opt("size"));
   android.text.TextPaint paint=new android.text.TextPaint(t.getPaint());
   StaticLayout l=null;
   int hi=size,lo=min,best=min;
   while(lo<=hi){
    int trial=hi==size?hi:(lo+hi)/2;
    paint.setTextSize(trial);
    StaticLayout candidate=StaticLayout.Builder.obtain(full,0,full.length(),paint,Math.max(1,w-home.dp(10)))
     .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL).setIncludePad(true)
     .setLineSpacing(1,1.09f).setBreakStrategy(0).setHyphenationFrequency(0).build();
    if(candidate.getHeight()<=h-home.dp(10)&&candidate.getLineCount()<=4){
     best=trial;l=candidate;lo=trial+1;
    }else{
     if(trial==min)l=candidate;
     hi=trial-1;
    }
   }
   size=best;
   t.setTextSize(0,size);t.setLineSpacing(1,1.09f);t.setIncludeFontPadding(true);
   rows=1;
   while(rows<Math.min(8,l.getLineCount())&&l.getLineBottom(rows)+Math.abs(l.getBottomPadding())<=h-home.dp(10))rows++;
   if(l.getHeight()<=h-home.dp(10))rows=Math.min(8,l.getLineCount());
   rows=Math.min(rows,4);
   int pages=(l.getLineCount()+rows-1)/rows;
   rows=(l.getLineCount()+pages-1)/pages;
   t.setMaxLines(rows);
   t.setAutoSizeTextTypeUniformWithConfiguration(home.dp(10),size,1,0);
   for(int n=0;n<l.getLineCount();n+=rows){
    int a=l.getLineStart(n),b=l.getLineEnd(Math.min(n+rows-1,l.getLineCount()-1));
    parts.add(full.substring(a,b).trim());
   }
  }
  if(i<parts.size()){
   t.setText(parts.get(i++));
   t.post(()->{
    if(t.getTag(0x7f090072)!=this||t.getLayout()==null)return;
    Layout layout=t.getLayout();
    if(layout.getHeight()>t.getHeight()||layout.getLineEnd(layout.getLineCount()-1)<t.length())
     android.util.Log.w("Sakina","Page bounds exceeded");
   });
   TextView header=t.getRootView().findViewById(t.getId()==0x7f090072?0x7f090070:0x7f090067);
   if(header!=null){
    String label=header.getText().toString().split("  ·  ")[0];
    header.setText(parts.size()>1?label+"  ·  "+i+" من "+parts.size():label);
   }
   if(i<parts.size())t.postDelayed(this,11500);
  }
 }
}




