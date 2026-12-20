package sa.sakina.home;
import android.content.*;
import android.service.dreams.DreamService;
import android.widget.*;
import android.view.*;
import java.time.*;
import java.util.Locale;
import org.json.*;
public final class Quiet extends DreamService implements Runnable {
 LinearLayout box;
 Hills hills;
 TextView time,body,title,foot;
 float d;
 static JSONArray content(Context c,int min)throws Exception{
  int hour=min%1440/60;
  boolean q=min%2==0;
  String key=q?"p":hour>=5&&hour<12?"am":hour>=15&&hour<22?"pm":hour>=22||hour<5?"z28":"z25";
  int n=Shelf.entry(c,key,-1).getInt(0);
  for(int i=0;i<n;i++){
   JSONArray ref=Shelf.entry(c,key,(min/2+i)%n);
   if(q)ref=Shelf.entry(c,"q",ref.getInt(0));
   String text=ref.getString(1);
   if(text.length()<240&&!text.contains("..."))return new JSONArray().put(ref.getString(0)).put(q?"﴿ "+text+" ﴾":text).put(q);
  }
  JSONArray first=Shelf.entry(c,"q",0);return new JSONArray().put(first.getString(0)).put(first.getString(1)).put(true);
 }
 TextView add(int h,int size,int color){
  TextView t=new TextView(this);t.setGravity(Gravity.CENTER);t.setTextColor(color);t.setTextSize(0,size*d);
  t.setTextDirection(View.TEXT_DIRECTION_RTL);box.addView(t,(int)(d*760),(int)(h*d));return t;
 }
 public void onAttachedToWindow(){
  super.onAttachedToWindow();setInteractive(false);setFullscreen(true);setScreenBright(false);
  d=getResources().getDisplayMetrics().widthPixels/960f;
  FrameLayout root=new FrameLayout(this);hills=new Hills(this);root.setBackground(hills);
  box=new LinearLayout(this);box.setOrientation(1);box.setGravity(17);root.addView(box,-1,-1);
  time=add(95,56,Home.white);title=add(34,16,Home.gold);body=add(195,28,Home.white);
  body.setAutoSizeTextTypeUniformWithConfiguration((int)(14*d),(int)(29*d),2,0);
  foot=add(54,17,Home.muted);setContentView(root);
 }
 public void onDreamingStarted(){super.onDreamingStarted();run();}
 public void onDreamingStopped(){box.removeCallbacks(this);super.onDreamingStopped();}
 public void onDetachedFromWindow(){if(box!=null)box.removeCallbacks(this);super.onDetachedFromWindow();}
 public void run(){
  LocalDateTime now=LocalDateTime.now(Data.zone);
  int m=now.getHour()*60+now.getMinute(),index=m+1440*now.getDayOfYear();
  hills.scene(index/2);time.setText(now.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm",Locale.US)));
  try{JSONArray item=content(this,index);title.setText(item.getString(0));body.setTypeface(item.optBoolean(2)?Home.quranFace(this):android.graphics.Typeface.DEFAULT);body.setText(item.getString(1));}catch(Exception e){Data.log(e);}
  box.setTranslationX(d*(index%5-2)*9);box.setTranslationY(d*((index/5)%5-2)*7);
  int city=getSharedPreferences("home",0).getInt("city",0);
  SharedPreferences cache=getSharedPreferences("data",0);
  String line=Home.days[now.getDayOfWeek().getValue()-1]+"   ·   "+Data.cities[city]+"   ·   "+now.toLocalDate();
  for(int i=0;i<2;i++){
   String[] rows=cache.getString("day"+city+now.toLocalDate().plusDays(i),"").split(",");
   if(rows.length!=6)break;
   for(int j=0;j<6;j++)if(j!=1&&Integer.parseInt(rows[j])+1440*i>m){
    int t=Integer.parseInt(rows[j]);line+="     •     "+Home.prayers[j]+Data.f("  %02d:%02d",t/60,t%60);i=2;break;
   }
  }
  int[] today=PrayerClock.parse(cache.getString("day"+city+now.toLocalDate(),""));
  int previous=PrayerClock.previous(today,m);
  int start=PrayerClock.previousStart(today,previous<0?PrayerClock.parse(cache.getString("day"+city+now.toLocalDate().minusDays(1),"")):null,m);
  if(start!=Integer.MIN_VALUE&&getSharedPreferences("home",0).getBoolean("pray",true)){
   int elapsed=m-start/60;
   line+="   •   مضى على "+Home.prayers[previous<0?5:previous]+Data.f("  %02d:%02d",elapsed/60,elapsed%60);
  }
  foot.setText(line);box.postDelayed(this,60000-System.currentTimeMillis()%60000);
 }
}
