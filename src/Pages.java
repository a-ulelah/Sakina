package sa.sakina.home;
import android.widget.*;
import android.view.*;
import android.text.*;
import java.util.*;
public class Pages implements Runnable {
 int rows=3;

 final TextView t; final String full; final ArrayList<String> parts=new ArrayList<>(); int i;
 Pages(TextView v,String s){t=v; full=s;}
 int chosen;
 void prepare(TextPaint paint,int w,int h,int min,int size,int margin){
   StaticLayout l=null;
   int hi=size,lo=min,best=min;
   while(lo<=hi){
    int trial=hi==size?hi:(lo+hi)/2;
    paint.setTextSize(trial);
    StaticLayout candidate=StaticLayout.Builder.obtain(full,0,full.length(),paint,Math.max(1,w-margin))
     .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL).setIncludePad(true)
     .setLineSpacing(1,1.09f).setBreakStrategy(0).setHyphenationFrequency(0).build();
    if(candidate.getHeight()<=h-margin&&candidate.getLineCount()<=4){
     best=trial;l=candidate;lo=trial+1;
    }else{
     if(trial==min)l=candidate;
     hi=trial-1;
    }
   }
   size=best;
   chosen=size;
   rows=1;
   while(rows<Math.min(8,l.getLineCount())&&l.getLineBottom(rows)+Math.abs(l.getBottomPadding())<=h-margin)rows++;
   if(l.getHeight()<=h-margin)rows=Math.min(8,l.getLineCount());
   rows=Math.min(rows,4);
   int pages=(l.getLineCount()+rows-1)/rows;
   rows=(l.getLineCount()+pages-1)/pages;


   for(int n=0;n<l.getLineCount();n+=rows){
    int a=l.getLineStart(n),b=l.getLineEnd(Math.min(n+rows-1,l.getLineCount()-1));
    parts.add(full.substring(a,b).trim());
   }
  }
 void display(){
  Object old=t.getTag(0x7f090072);
  if(old instanceof Pages)t.removeCallbacks((Pages)old);
  t.setTag(0x7f090072,this);
  t.setContentDescription(full);
  if(t.getAutoSizeTextType()!=TextView.AUTO_SIZE_TEXT_TYPE_NONE)t.setAutoSizeTextTypeWithDefaults(0);
  t.setBreakStrategy(0);t.setHyphenationFrequency(0);t.setIncludeFontPadding(true);
  t.setLineSpacing(1,1.09f);t.setEllipsize(null);
  if(t.getMaxLines()!=rows)t.setMaxLines(rows);
  if(t.getTextSize()!=chosen)t.setTextSize(0,chosen);
  run();
 }
 public void run(){
  if(t.getTag(0x7f090072)!=this)return;
  if(i>0&&!t.hasWindowFocus()){if(t.isAttachedToWindow())t.postDelayed(this,1500);return;}
  if(i<parts.size()){
   t.setText(parts.get(i++));
   t.post(()->{
    if(t.getTag(0x7f090072)!=this||t.getLayout()==null)return;
    Layout layout=t.getLayout();
    if(layout.getHeight()>t.getHeight()||layout.getLineEnd(layout.getLineCount()-1)<t.length())
     t.setAutoSizeTextTypeUniformWithConfiguration(((Home)t.getContext()).dp(10),chosen,1,0);
   });
   TextView header=t.getRootView().findViewById(t.getId()==0x7f090072?0x7f090070:0x7f090067);
   if(header!=null&&parts.size()>1){
    String label=header.getText().toString().split("  ·  ")[0];
    header.setText(parts.size()>1?label+"  ·  "+i+" من "+parts.size():label);
   }
   if(i<parts.size())t.postDelayed(this,11500);
  }
 }
}




