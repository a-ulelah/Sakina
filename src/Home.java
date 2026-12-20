package sa.sakina.home;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import java.util.*;
import java.time.*;
import java.time.chrono.*;
import java.time.temporal.*;
import java.io.*;
import static sa.sakina.home.Data.*;

public class Home extends Activity {
 static final String[] markets={"gold","btc","oil"};
 static final String[] prayers={"الفجر","الشروق","الظهر","العصر","المغرب","العشاء"};
 static final String[] months={"محرم","صفر","ربيع الأول","ربيع الآخر","جمادى الأولى","جمادى الآخرة","رجب","شعبان","رمضان","شوال","ذو القعدة","ذو الحجة"};
 static final String[] days={"الاثنين","الثلاثاء","الأربعاء","الخميس","الجمعة","السبت","الأحد"};
 static final String[] readers={"مشاري العفاسي","الحصري","عبد الباسط"};
 static final String[] voices={"ar.alafasy","ar.husary","ar.abdulbasitmurattal"};
 static final String[] adhan={"مغلق","مشاري العفاسي","منصور الزهراني","أحمد النفيس"};
 static final String[] themes={"تلقائي","زمردي","كحلي","غروب","بنفسجي"};
 static final String[] timeout={"مغلق","دقيقة","3 دقائق","5 دقائق","10 دقائق"};
 static final int[] delay={0,60,180,300,600};
 static final String[] sizes={"عادي","كبير","أكبر"};
 static final String[] keys={"weather","signal","gold","btc","oil","pray","script","reading","night","focus","eco","ramadan","black","notice"};
 static final String[] labels={"الطقس","الشبكة","الذهب","بتكوين","نفط برنت","مواقيت الصلاة","الآيات","الأحاديث والأذكار","تعتيم الليل","وضع الصلاة","توفير الموارد","وضع رمضان التلقائي","سكون أسود من ١٠ مساءً إلى ٥ صباحًا","تذكير صامت قبل الأذان بخمس دقائق"};
 SharedPreferences p;
 Data data;Remote remote;
 final Handler ui=new Handler(Looper.getMainLooper());
 float den;Typeface face;
 FrameLayout root,rest;
 LinearLayout main,strip,pr,books;
 FrameLayout rail; ScrollView appScroll;
 TextView clock,dates,weather,net,market,headline,restTime,restVerse,restPrayer,nextText,hint;
 TextView[] pv=new TextView[6],pt=new TextView[6];
 LinearLayout[] pc=new LinearLayout[6];
 ArrayList<String> packages=new ArrayList<>();
 Map<String,Intent> targets=new HashMap<>();
 Map<String,String> titles=new HashMap<>();
 Style style;
 static Typeface uthman;
 static synchronized Typeface quranFace(android.content.Context c){
  if(uthman==null){
   try{uthman=Typeface.createFromAsset(c.getAssets(),"Hafs.ttf");}
   catch(RuntimeException missing){uthman=Typeface.DEFAULT;}
  }
  return uthman;
 }
 String verse="",nextLine="",lastDate="";
 long idle,lastRefresh,lastNet,lastStats;int current=-1,phase=0;
 boolean resting;volatile boolean active;
 Shelf qs,hs;MediaPlayer player;
 int restIndex=-1; boolean manualPreview; TextView restSource;
 int dp(float n){return Math.round(n*den);}
 int opt(String k){return p.getInt(k,k.equals("timeout")?2:k.equals("goal")?10:k.startsWith("volume")?35:0);}
 boolean on(String k){return p.getBoolean(k,!k.equals("eco")&&!k.equals("black"));}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 LinearLayout box(boolean vertical){
  LinearLayout l=new LinearLayout(this);l.setOrientation(vertical?1:0);l.setGravity(Gravity.CENTER);return l;
 }
 void add(LinearLayout l,View v,int w,int h,float weight,int gap){
  LinearLayout.LayoutParams z=new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h),weight);
  if(l.getOrientation()==1)z.topMargin=dp(gap);else z.setMarginStart(dp(gap));l.addView(v,z);
 }
 TextView text(String s,float size,int color){
  TextView v=new TextView(this);v.setText(s);v.setTextColor(color);v.setTypeface(face);v.setTextSize(0,dp(size));v.setGravity(17);v.setIncludeFontPadding(false);v.setMaxLines(1);v.setEllipsize(TextUtils.TruncateAt.END);return v;
 }
 static final int white=0xfff4f6f3,gold=0xffffd999,muted=0xffbbd5d6;
 void set(TextView v,String s){if(v!=null&&!s.contentEquals(v.getText()))v.setText(s);}
 void paint(View v,int fill,int border){
  int x=v.getPaddingLeft(),y=v.getPaddingTop();
  StateListDrawable bg=new StateListDrawable();
  bg.addState(new int[]{android.R.attr.state_focused},Style.shape(den,0xff157569,0xff157569,gold,3));
  Drawable base=Style.shape(den,fill,fill,border,1);
  if(v==market||v.getId()==0x7f09006f||v.getId()==0x7f090066||Arrays.asList(pc).contains(v)){
   style.panels.put(v,base);
   style.dirty=true;style.invalidateSelf();
   base=new ColorDrawable(Color.TRANSPARENT);
  }
  bg.addState(new int[]{},base);v.setBackground(bg);v.setPadding(x,y,x,y);
 }
 TextView button(String s,Runnable action){
  TextView t=text(s,14,white);t.setFocusable(true);t.setPadding(dp(13),0,dp(13),0);paint(t,0x8e173542,0x558ebaba);
  t.setOnClickListener(v->action.run());return t;
 }
 @Override public void onCreate(Bundle b){
  super.onCreate(b);den=getResources().getDisplayMetrics().widthPixels/960f;
  face=Typeface.create("sans-serif",0);

  p=getSharedPreferences("home",0);data=new Data(this);
  IntentFilter changes=new IntentFilter();
  changes.addAction(Intent.ACTION_PACKAGE_ADDED);
  changes.addAction(Intent.ACTION_PACKAGE_REMOVED);
  changes.addAction(Intent.ACTION_PACKAGE_CHANGED);
  changes.addAction(Intent.ACTION_PACKAGE_REPLACED);
  changes.addDataScheme("package");
  registerReceiver(packageReceiver,changes);
  appsDirty=true;build();

 }
 Health health;
 SharedPreferences diagnostics(){return getSharedPreferences("diagnostics100",0);}
 final Runnable expireMetrics=()->{
  stopMetrics();
  diagnostics().edit().remove("until").apply();
 };
 void stopMetrics(){
  ui.removeCallbacks(expireMetrics);
  if(health!=null){health.pause();health.close();health=null;}
 }
 void resumeMetrics(){
  long now=System.currentTimeMillis(),left=diagnostics().getLong("until",0)-now;
  if(left>0&&left<=86400000L&&active&&health==null){
   health=new Health(this);health.resume();lastStats=0;
   ui.postDelayed(expireMetrics,left);
  }else if(left<=0||left>86400000L)expireMetrics.run();
  worker.execute(()->{
   File dir=getExternalFilesDir(null);
   if(dir==null)return;
   File[] logs=dir.listFiles((folder,name)->name.matches("stability(210|217|218|100-[0-9]+)[.]csv"));
   if(logs!=null)for(File f:logs)if(now-f.lastModified()>7L*86400000L)f.delete();
  });
 }
 void metricsDialog(){
  boolean running=health!=null;
  new AlertDialog.Builder(this).setTitle("مراقبة الأداء")
   .setMessage(running?"المراقبة مفعّلة. يتوقف القياس تلقائيًا بعد ٢٤ ساعة من بدايته.":"تُحفظ إحصاءات الذاكرة والإطارات محليًا أثناء عرض الواجهة لمدة ٢٤ ساعة. تُحذف السجلات بعد أسبوع عند العودة للواجهة.")
   .setPositiveButton(running?"إيقاف الآن":"تشغيل لمدة ٢٤ ساعة",(dialog,which)->{
    if(running)expireMetrics.run();
    else{
     diagnostics().edit().clear().putLong("until",System.currentTimeMillis()+86400000L).apply();
     resumeMetrics();
     if(health!=null){health.sample();lastStats=SystemClock.elapsedRealtime();}
    }
   }).setNegativeButton("إلغاء",null).show();
 }
 final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
 final android.util.LruCache<String,Bitmap> icons=new android.util.LruCache<String,Bitmap>(2097152){
  protected int sizeOf(String key,Bitmap bitmap){return bitmap.getAllocationByteCount();}
 };
 volatile int generation;
 boolean appsDirty;
 final Runnable reloadApps=()->{
  if(!active||rail==null)return;
  appsDirty=false;
  int ticket=++generation;
  worker.execute(()->scan(ticket));
 };
 void applyScan(int ticket,ArrayList<String> list,Map<String,Intent> actions,Map<String,String> labels){
  if(ticket!=generation||isDestroyed())return;
  if(!active){appsDirty=true;return;}
  boolean first=packages.isEmpty();
  packages=list;targets=actions;titles=labels;
  View focused=rail.getFocusedChild();
  int position=focused==null?-1:rail.indexOfChild(focused);
  Object key=focused==null?null:focused.getTag();
  rail.removeAllViews();
  populateRail();
  if(first&&!resting&&rail.getChildCount()>0)rail.getChildAt(0).requestFocus();
  if(position>=0&&!resting&&rail.getChildCount()>0){
   int index=packages.indexOf(key);
   rail.getChildAt(index>=0?index:Math.min(position,rail.getChildCount()-1)).requestFocus();
  }
 };
 final BroadcastReceiver packageReceiver=new BroadcastReceiver(){
  public void onReceive(Context context,Intent intent){
   if(Intent.ACTION_PACKAGE_REMOVED.equals(intent.getAction())&&intent.getBooleanExtra(Intent.EXTRA_REPLACING,false))return;
   generation++;icons.evictAll();appsDirty=true;
   ui.removeCallbacks(reloadApps);
   if(active)ui.postDelayed(reloadApps,400);
  }
 };
 @Override protected void onDestroy(){
  ui.removeCallbacks(reloadApps);
  generation++;worker.shutdownNow();stopMetrics();unregisterReceiver(packageReceiver);
  super.onDestroy();
 }
 void scan(int ticket){
  ArrayList<String> packages=new ArrayList<>();
  Map<String,Intent> targets=new HashMap<>();
  Map<String,String> titles=new HashMap<>();
  PackageManager pm=getPackageManager();
  for(String cat:new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER,Intent.CATEGORY_LAUNCHER})
   for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat),0)){
    String k=r.activityInfo.packageName;if(k.equals(getPackageName())||targets.containsKey(k))continue;
    targets.put(k,new Intent(Intent.ACTION_MAIN).addCategory(cat).setClassName(k,r.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
    titles.put(k,r.loadLabel(pm).toString());
   }
  for(String k:p.getString("order","com.google.android.youtube.tv,com.netflix.ninja,net.mbc.shahidTV,com.nuvio.app,com.amazon.amazonvideo.livingroom,com.disney.disneyplus,com.android.vending").split(","))if(targets.containsKey(k)&&!packages.contains(k))packages.add(k);
  ArrayList<String> rest=new ArrayList<>(targets.keySet());Collections.sort(rest);
  for(String k:rest)if(!packages.contains(k))packages.add(k);
  ui.post(()->applyScan(ticket,packages,targets,titles));
 }
 void bindIcon(ImageView view,String name,Intent intent){
  Bitmap hit=icons.get(name);
  if(hit!=null){view.setImageBitmap(hit);return;}
  int ticket=generation,w=dp(58),h=dp(34);
  worker.execute(()->{
   try{
    Bitmap bitmap=icons.get(name);
    if(bitmap==null){
     PackageManager pm=getPackageManager();
     Drawable dr=pm.getActivityBanner(intent);
     if(dr==null)dr=pm.getApplicationBanner(name);
     if(dr==null)dr=pm.getApplicationIcon(name);
     int x=Math.max(1,dr.getIntrinsicWidth()),y=Math.max(1,dr.getIntrinsicHeight());
     float scale=Math.min((float)w/x,(float)h/y);
     bitmap=Bitmap.createBitmap(Math.max(1,Math.round(x*scale)),Math.max(1,Math.round(y*scale)),Bitmap.Config.ARGB_8888);
     dr.setBounds(0,0,bitmap.getWidth(),bitmap.getHeight());dr.draw(new Canvas(bitmap));bitmap.prepareToDraw();
     if(ticket==generation)icons.put(name,bitmap);
    }
    Bitmap result=bitmap;
    ui.post(()->{if(ticket==generation&&view.isAttachedToWindow())view.setImageBitmap(result);});
   }catch(Exception missing){log(missing);}
  });
 }
 void open(String k){try{startActivity(targets.get(k));}catch(Exception e){toast("تعذر تشغيل التطبيق");}}
 Drawable railSurface(int fill,int border,int weight){
  int w=dp(140),h=dp(46);
  Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
  Drawable shape=Style.shape(den,fill,fill,border,weight);
  shape.setBounds(0,0,w,h);shape.draw(new Canvas(image));image.prepareToDraw();
  BitmapDrawable surface=new BitmapDrawable(getResources(),image);
  surface.setGravity(Gravity.FILL);
  return surface;
 }
 void apps(){
  appScroll=new ScrollView(this);
  appScroll.setVerticalScrollBarEnabled(false);
  appScroll.setSmoothScrollingEnabled(false);
  appScroll.setVerticalFadingEdgeEnabled(false);
  appScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
  appScroll.setFocusable(false);
  rail=new FrameLayout(this);rail.setLayoutDirection(0);
  appScroll.addView(rail,-1,-2);add(main,appScroll,-1,98,0,3);populateRail();
 }
 boolean gridKey(int key){
  int pos=rail.indexOfChild(rail.getFocusedChild()),count=rail.getChildCount();
  if(pos<0)return false;
  int dest=pos;
  switch(key){
   case KeyEvent.KEYCODE_DPAD_UP:if(pos<6)return false;dest-=6;break;
   case KeyEvent.KEYCODE_DPAD_DOWN:if((pos/6+1)*6<count)dest=Math.min(pos+6,count-1);break;
   case KeyEvent.KEYCODE_DPAD_LEFT:if(pos%6!=0)dest--;break;
   case KeyEvent.KEYCODE_DPAD_RIGHT:if(pos%6!=5&&pos+1<count)dest++;break;
   default:return false;
  }
  if(dest!=pos)rail.getChildAt(dest).requestFocus();
  return true;
 }
 void populateRail(){
  ViewGroup.LayoutParams lp=appScroll.getLayoutParams();
  lp.height=dp(packages.size()>6?98:46);appScroll.setLayoutParams(lp);
  appScroll.scrollTo(0,0);
  PackageManager pm=getPackageManager();
  Drawable normal=railSurface(0xff0b202f,0x405b8796,1),selected=railSurface(0xff157569,gold,3);
  int i=0;
  for(String k:packages){
   LinearLayout cell=box(false);cell.setFocusable(true);cell.setPadding(dp(4),dp(4),dp(4),dp(4));StateListDrawable states=new StateListDrawable();
   states.addState(new int[]{android.R.attr.state_focused},selected.getConstantState().newDrawable(getResources()));
   states.addState(new int[]{},normal.getConstantState().newDrawable(getResources()));
   cell.setBackground(states);
   ImageView art=new ImageView(this);art.setScaleType(ImageView.ScaleType.FIT_CENTER);
   String artwork=k;
   bindIcon(art,artwork,targets.get(artwork));
   add(cell,art,58,34,0,3);
   TextView label=text(titles.get(k),12,white);
   label.setMaxLines(2);label.setIncludeFontPadding(true);
   label.setAutoSizeTextTypeUniformWithConfiguration(dp(9),dp(12),1,0);
   add(cell,label,0,-1,1,3);
   cell.setTag(k);cell.setContentDescription(titles.get(k));cell.setOnClickListener(v->open(k));cell.setOnLongClickListener(v->{move(k);return true;});
   FrameLayout.LayoutParams tile=new FrameLayout.LayoutParams(dp(140),dp(46),Gravity.TOP|Gravity.LEFT);
   tile.leftMargin=dp((i%6)*147.2f);tile.topMargin=dp((i/6)*52);
   rail.addView(cell,tile);i++;
  }
 }
 void move(String k){
  String[] names=new String[packages.size()];for(int i=0;i<names.length;i++)names[i]=(i+1)+"   "+titles.get(packages.get(i));
  choose("انقل "+titles.get(k)+" إلى",names,i->{packages.remove(k);packages.add(i,k);p.edit().putString("order",String.join(",",packages)).apply();build();});
 }
 Shelf panel(boolean q){
  LinearLayout card=box(true);card.setFocusable(true);card.setId(q?0x7f09006f:0x7f090066);card.setPadding(dp(12),dp(4),dp(12),dp(4));paint(card,q?0xff124947:0xff17364b,0x6058a89c);
  TextView h=text(q?"قال الله تعالى":"الحديث النبوي الشريف",12,gold),v=text("",(q?15:14)+opt("size"),white),s=text("",11,muted);
  h.setId(q?0x7f090070:0x7f090067);v.setId(q?0x7f090072:0x7f09006a);s.setId(q?0x7f090071:0x7f090069);
  if(q){v.setTypeface(quranFace(this));v.setIncludeFontPadding(true);}v.setTextDirection(View.TEXT_DIRECTION_RTL);

  add(card,h,-1,19,0,0);add(card,v,-1,0,1,0);add(card,s,-1,18,0,0);
  add(books,card,0,-1,1,books.getChildCount()==0?0:10);
  if(!on(q?"script":"reading"))card.setVisibility(8);
  return new Shelf(v);
 }
 void build(){
  ui.removeCallbacks(tick);resting=false;slot=-1;cachedTarget=-1;current=-1;phase=0;lastNet=0;
  root=new FrameLayout(this);root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);style=new Style();getWindow().setBackgroundDrawable(null);root.setBackground(style);setContentView(root);
  Style instance=style;
  root.getViewTreeObserver().addOnGlobalLayoutListener(()->{
   if(instance==style&&!resting)instance.layout(root);
  });
  main=box(true);main.setGravity(Gravity.TOP);main.setPadding(dp(42),dp(12),dp(42),dp(10));root.addView(main,-1,-1);
  LinearLayout top=box(false);add(main,top,-1,56,0,0);
  clock=text("",36,white);add(top,clock,153,-1,0,0);
  LinearLayout info=box(true);add(top,info,0,-1,1,8);
  dates=text("",14,white);weather=text("",12,muted);dates.setGravity(19);weather.setGravity(19);
  add(info,dates,-1,24,0,0);add(info,weather,-1,23,0,0);
  add(top,button("المكتبة",()->qs.menu()),-2,35,0,5);
  add(top,button("الجوال",this::phone),-2,35,0,6);
  add(top,button("الإعدادات",this::settings),-2,35,0,6);
  strip=box(false);add(main,strip,-1,29,0,4);
  net=text("",11,muted);add(strip,net,131,-1,0,0);
  headline=text("",13,gold);add(strip,headline,0,-1,1,0);
  nextText=text("",14,white);add(strip,nextText,on("pray")?375:0,-1,0,0);
  pr=box(false);pr.setLayoutDirection(1);add(main,pr,-1,62,0,5);
  for(int i=0;i<6;i++){
   pc[i]=box(true);pt[i]=text(prayers[i],12,muted);pv[i]=text("—",18,white);
   add(pc[i],pt[i],-1,20,0,0);add(pc[i],pv[i],-1,26,0,0);
   paint(pc[i],0x85102736,0x44628b93);add(pr,pc[i],0,-1,1,i==0?0:7);
  }
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
  progress.setMax(1000);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(gold));
  progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0x55399290));
  add(main,progress,-1,7,0,3);
  if(!on("pray"))pr.setVisibility(8);

  books=box(false);books.setLayoutDirection(1);add(main,books,-1,0,1,7);
  qs=panel(true);hs=panel(false);
  market=text("",13,white);market.setAutoSizeTextTypeUniformWithConfiguration(dp(9),dp(13),1,0);paint(market,0xff0d2230,0x43578990);add(main,market,-1,29,0,6);
  market.setFocusable(true);market.setOnClickListener(v->details());
  LinearLayout sub=box(false);add(main,sub,-1,27,0,4);
  hint=text("اضغط مطوّلًا لترتيب التطبيقات أو فتح المكتبة",11,muted);hint.setGravity(19);add(sub,hint,0,-1,1,4);
  add(sub,button("كل التطبيقات",this::allApps),-2,27,0,0);
  apps();
  if(rail.getChildCount()>0)rail.getChildAt(0).requestFocus();
  idle=SystemClock.elapsedRealtime();if(active){lastRefresh=0;tick.run();}
 }
 ProgressBar progress; int paintedPrior=-2;
 int previousIndex,previousStart=Integer.MIN_VALUE;
 String bothTimes(int sec){
  if(previousStart==Integer.MIN_VALUE||sec<previousStart)return nextLine;
  return "مضى على "+prayers[previousIndex]+"  "+duration(sec-previousStart)+"    •    "+nextLine;
 }
 long slot=-1; int cachedTarget=-1;
 void fastUpdate(){
  if(!active)return;
  long t=System.currentTimeMillis()/1000;
  if(t/60!=slot){update();return;}
  if(cachedTarget>=0&&on("pray")){
   int index=PrayerClock.index(current);
   if(index<0||index>=prayers.length){update();return;}
   int remaining=cachedTarget-(int)(t%86400+10800)%86400;
   if(remaining<=0||(remaining<=300&&current<10&&on("focus"))){update();return;}
   nextLine=prayers[index]+"  بعد  "+duration(remaining);
   set(resting?restPrayer:nextText,bothTimes(cachedTarget-remaining));
  }
 }
 static String duration(int n){return two(n/3600)+":"+two(n/60%60)+":"+two(n%60);}
 static String two(int x){return x<10?"0"+x:""+x;}
 final Runnable redraw=this::update;
 void queueUpdate(){
  ui.removeCallbacks(redraw);if(active)ui.postDelayed(redraw,650);
 }
 void update(){
  ui.removeCallbacks(redraw);
  if(!active||qs==null)return;slot=System.currentTimeMillis()/60000;
  LocalDateTime t=LocalDateTime.now(zone);LocalDate date=t.toLocalDate();
  int sec=t.toLocalTime().toSecondOfDay(),min=sec/60;
  HijrahDate hd=HijrahDate.from(date);int month=hd.get(ChronoField.MONTH_OF_YEAR),day=hd.get(ChronoField.DAY_OF_MONTH);
  String time=t.format(java.time.format.DateTimeFormatter.ofPattern("h:mm",Locale.US))+(sec>=43200?" م":" ص");
  set(clock,time);set(dates,days[date.getDayOfWeek().getValue()-1]+"   "+date.getDayOfMonth()+"/"+date.getMonthValue()+"/"+date.getYear()+"    ·    "+day+" "+months[month-1]+" "+hd.get(ChronoField.YEAR)+" هـ");
  String wk="w"+opt("city");
  set(weather,cities[opt("city")]+(on("weather")?"  ·  "+data.values(wk)+(data.age(wk)>40&&data.p.contains(wk)?"  (قديم)":""):""));
  if(lastNet==0||SystemClock.elapsedRealtime()-lastNet>=30000){lastNet=SystemClock.elapsedRealtime();if(!on("signal"))set(net,"");else{
   TextView label=net;
   worker.execute(()->{try{String info=data.net();ui.post(()->{if(active&&label==net&&on("signal"))set(net,info);});}catch(Exception e){log(e);}});
  }}
  int[] times=data.times(date);int n=-1,left=-1,stage=5;
  if(times!=null){
   for(int i=0;i<6;i++){
    int m=times[i];set(pv[i],f("%d:%02d",((m/60+11)%12)+1,m%60)+(m>=720?" م":" ص"));
    if(m<=min)stage=i;
    if(i==1)continue;
    if(m>min&&n<0){n=i;left=m*60-sec;}
    if(m==min&&sec<7&&opt("azan"+i)>0&&!p.getString("played","").equals(date+"-"+i)){
     p.edit().putString("played",date+"-"+i).apply();play(sound(i),opt("volume"+i)/100f);
    }
   }
   if(n<0){int[] tomorrow=data.times(date.plusDays(1));if(tomorrow!=null){n=0;left=86400+tomorrow[0]*60-sec;}}
  }else for(TextView v:pv)set(v,"—");
  boolean close=left>=0&&left<=300&&on("focus");
  int before=PrayerClock.previous(times,min);
  int prior=times==null?-1:before<0&&data.times(date.minusDays(1))!=null?5:before;
  int priority=n+(close?10:0);
  if(current!=priority||prior!=paintedPrior){paintedPrior=prior;
   current=priority;
   for(int i=0;i<6;i++){
    paint(pc[i],i==n?(close?0xff85572c:0xff574526):i==prior?0xff104940:0xff102736,i==n?gold:i==prior?0xff58c7ac:0x44538690);
    pt[i].setTextColor(i==n?gold:i==prior?0xff90efce:muted);set(pt[i],prayers[i]+(i==n?"   •":""));
    LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)pc[i].getLayoutParams();float w=i==n&&close?1.52f:1f;if(lp.weight!=w){lp.weight=w;pc[i].setLayoutParams(lp);}
   }
  }
  cachedTarget=n<0?-1:sec+left;nextLine=n<0?"بانتظار مواقيت الصلاة":prayers[n]+"  بعد  "+duration(left);

  previousIndex=before<0?5:before;
  previousStart=PrayerClock.previousStart(times,before<0?data.times(date.minusDays(1)):null,min);
  boolean track=on("pray")&&left>0&&previousStart!=Integer.MIN_VALUE;
  progress.setVisibility(track?View.VISIBLE:View.GONE);
  if(track)progress.setProgress((sec-previousStart)*1000/(sec+left-previousStart));
  if(left>0&&left<=300){
   String stamp=opt("city")+"-"+date+"-"+n;
   if(PrayerClock.notifyAt(on("notice")&&on("pray"),left,stamp,p.getString("reminded",""))){
    p.edit().putString("reminded",stamp).apply();
    toast("اقترب أذان "+prayers[n]+" · متبقٍ "+duration(left));
   }
  }
  set(nextText,on("pray")?bothTimes(sec):"");
  String msg="";SharedPreferences r=qs.prefs;
  int done=date.toString().equals(r.getString("day",""))?r.getStringSet("seen",Collections.emptySet()).size():0;
  msg="ورد اليوم   "+done+" من "+opt("goal")+" آيات   ·   "+Math.min(100,done*100/Math.max(1,opt("goal")))+"٪";
  if(month==9&&on("ramadan"))msg="رمضان مبارك"+(times==null?"":"   ·   الإمساك عند الفجر "+pv[0].getText()+"   ·   الإفطار "+pv[4].getText());
  else if(month==12&&day<=10)msg="عشر ذي الحجة   ·   أكثروا من الذكر والتكبير";
  else if(month==1&&day==10)msg="يوم عاشوراء";
  else if(date.getDayOfWeek()==DayOfWeek.FRIDAY)msg="الجمعة   ·   سورة الكهف في المكتبة   ·   اللهم صلِّ وسلم على نبينا محمد";
  else if(min%2==0&&on("ramadan")){HijrahDate ram=HijrahDate.of(hd.get(ChronoField.YEAR)+(month>9?1:0),9,1);msg="باقي على رمضان "+(ram.toEpochDay()-hd.toEpochDay())+" يومًا";}
  set(headline,msg);
  int[] palette={0xff454371,0xff9a663c,0xff185073,0xff395643,0xff8f452c,0xff153352,0xff12564b,0xff123350,0xff884430,0xff543f79};
  int tint=palette[opt("theme")==0?stage:5+opt("theme")];
  if(times!=null&&opt("theme")==0&&!on("eco")&&min>=times[stage]&&min-times[stage]<10)
   tint=android.graphics.Color.valueOf((int)new android.animation.ArgbEvaluator().evaluate((min-times[stage])/10f,palette[(stage+5)%6],tint)).toArgb();
  if(phase!=tint){phase=tint;style.tint=tint;style.onBoundsChange(style.getBounds());style.invalidateSelf();}
  float brightness=on("night")&&(stage==5||stage==0)?.86f:1f; if(style.dim!=(brightness<1)){style.dim=brightness<1;style.invalidateSelf();}
  ArrayList<String> bars=new ArrayList<>();
  for(String k:markets)if(on(k))bars.add(data.compact(k));
  String bar=String.join("     │     ",bars);
  if(!bar.contentEquals(market.getText()))market.setText(colored(bar));
  market.setVisibility(bars.isEmpty()?View.GONE:View.VISIBLE);
  if(resting){
   if(restIndex!=min){
    restIndex=min;
    try{org.json.JSONArray row;
     ((Hills)rest.getBackground()).scene(min/2);
     if(manualPreview){
      org.json.JSONArray sample=Shelf.entry(this,"q",Shelf.preview(this)?0:2149);
      row=new org.json.JSONArray().put(sample.getString(0)).put("﴿ "+sample.getString(1)+" ﴾").put(true);
      manualPreview=false;
     }else row=Quiet.content(this,min+date.getDayOfYear()*1440);restVerse.setTypeface(row.optBoolean(2)?quranFace(this):face);set(restVerse,row.getString(1));set(restSource,row.getString(0));
    }catch(Exception ignored){}
   }
   set(restTime,time);set(restPrayer,on("pray")?bothTimes(sec):"");
   rest.getChildAt(0).setTranslationY(dp(13*(min%3-1)));rest.getChildAt(0).setTranslationX(dp(12*((min/3)%3-1)));
  }
 }
 boolean closeToPrayer(){return current>=10;}
 final Runnable tick=new Runnable(){public void run(){
  if(!active)return;
  long now=SystemClock.elapsedRealtime();
  if(lastRefresh==0||now-lastRefresh>=300000||(System.currentTimeMillis()/60000!=slot&&!date().toString().equals(lastDate))){lastDate=date().toString();lastRefresh=now;data.refresh();}
  if(health!=null&&(lastStats==0||now-lastStats>=60000)){lastStats=now;health.sample();}
  if(!resting&&opt("timeout")>0&&hasWindowFocus()&&now-idle>delay[opt("timeout")]*1000L)saveScreen();
  if(now-idle>180||slot<0)fastUpdate();
  else {ui.postDelayed(this,200);return;}
  int interval=on("eco")&&!closeToPrayer()?5000:1000;
  ui.postDelayed(this,interval-System.currentTimeMillis()%interval+12);
 }};
 void saveScreen(){
  if(resting)return;
  pausePanels();restIndex=-1;resting=true;rest=new FrameLayout(this);rest.setBackground(new Hills(this));LinearLayout content=box(true);rest.addView(content,-1,-1);
  restTime=text("",59,white);restPrayer=text("",23,gold);restVerse=text("",24,white);
  restSource=text("",16,muted);restVerse.setIncludeFontPadding(true);restVerse.setMaxLines(6);restVerse.setAutoSizeTextTypeUniformWithConfiguration(dp(12),dp(24),2,0);restVerse.setText(verse.length()>350?"﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾":verse);
  add(content,restTime,-1,88,0,0);add(content,text(dates.getText().toString(),16,muted),-1,35,0,0);
  add(content,restVerse,750,160,0,6);add(content,restSource,750,30,0,0);add(content,restPrayer,-1,49,0,6);add(content,text(weather.getText().toString(),15,muted),-1,36,0,6);
  main.setVisibility(4);root.setBackground(null);root.addView(rest,-1,-1);update();
 }
 void wake(){idle=SystemClock.elapsedRealtime();if(resting){root.removeView(rest);root.setBackground(style);rest=null;restSource=restVerse=restTime=restPrayer=null;resting=false;slot=-1;main.setVisibility(0);resumePanels();if(rail.getChildCount()>0)rail.getChildAt(0).requestFocus();}}
 boolean consume;
 public boolean dispatchKeyEvent(KeyEvent e){
  idle=SystemClock.elapsedRealtime();
  if(health!=null&&e.getAction()==0&&e.getKeyCode()>=19&&e.getKeyCode()<=22)health.nav();
  if(resting||consume){wake();consume=e.getAction()!=KeyEvent.ACTION_UP;return true;}
  if(e.getKeyCode()==82&&e.getAction()==0){settings();return true;}
  if(e.getAction()==KeyEvent.ACTION_DOWN&&rail!=null&&rail.hasFocus()&&gridKey(e.getKeyCode()))return true;
  return super.dispatchKeyEvent(e);
 }
 @Override public void onBackPressed(){if(player!=null)stop();else if(rail.getChildCount()>0)rail.getChildAt(0).requestFocus();}
 protected void onNewIntent(Intent i){super.onNewIntent(i);wake();if(rail.getChildCount()>0)rail.getChildAt(0).requestFocus();}
 void pausePanels(){
  for(Shelf s:new Shelf[]{qs,hs}){
   s.ticket++;s.t.removeCallbacks(s);
   Object tag=s.t.getTag(0x7f090072);
   if(tag instanceof Pages)s.t.removeCallbacks((Pages)tag);
  }
 }
 void resumePanels(){
  for(Shelf s:new Shelf[]{qs,hs}){s.ticket++;s.t.removeCallbacks(s);
   Object tag=s.t.getTag(0x7f090072);
   if(tag instanceof Pages){
    Pages pages=(Pages)tag;
    s.t.removeCallbacks(pages);
    if(pages.i<pages.parts.size()||pages.parts.isEmpty())s.t.postDelayed(pages,pages.i==0?0:11500);
   }
   s.t.postDelayed(s,(s.book==null?0:12000)+(s.q?0:650));}
 }
 protected void onResume(){super.onResume();active=true;resumeMetrics();if(appsDirty){ui.removeCallbacks(reloadApps);reloadApps.run();}wake();ui.removeCallbacks(tick);slot=-1;tick.run();resumePanels();
 }
 protected void onPause(){stopMetrics();active=false;ui.removeCallbacks(redraw);pausePanels();ui.removeCallbacks(tick);stop();if(remote!=null)remote.close();super.onPause();}
 static CharSequence colored(String value){
  android.text.SpannableString result=new android.text.SpannableString(value);
  for(int i=0;i<value.length();i++){
   char c=value.charAt(i);
   if(c!='▲'&&c!='▼')continue;
   int end=value.indexOf('%',i);
   if(end<0||end-i>32)continue;
   result.setSpan(new android.text.style.ForegroundColorSpan(c=='▲'?0xff58ef9a:0xffff7777),i,end+1,33);
  }
  return result;
 }
 void details(){
  String s=data.net()+"   ·   مواقيت محفوظة "+data.daysReady()+" يومًا\n";
  for(String k:markets)if(on(k))s+=(data.p.contains(k)?data.values(k):k+" —")+"\nوقت الجلب   "+data.fresh(k)+"\n";
  s+="الطقس   "+data.fresh("w"+opt("city"))+"\nالمواقيت   AlAdhan · أم القرى\nالذهب تقديري من العقود الآجلة دون مصنعية · الدولار 3.75 ر.س\nالتغير عن الإغلاق السابق · الأسعار قد تتأخر · Yahoo Finance\nمراقبة الأداء   "+(health==null?"متوقفة":"مفعّلة");
  new AlertDialog.Builder(this).setTitle("حالة البيانات").setMessage(colored(s)).setPositiveButton("إغلاق",null).show();
 }
 interface Pick{void pick(int i);}
 void choose(String title,String[] list,Pick act){new AlertDialog.Builder(this).setTitle(title).setItems(list,(d,i)->act.pick(i)).show();}
 void allApps(){ArrayList<String> packages=new ArrayList<>(this.packages);String[] list=new String[packages.size()];int n=0;for(String k:packages)list[n++]=titles.get(k);choose("التطبيقات",list,i->open(packages.get(i)));}
 void option(String name,String k,String[] list){choose(name,list,i->{p.edit().putInt(k,i).apply();build();});}
 void settings(){
  String[] list={"المدينة   ·   "+cities[opt("city")],"المظهر   ·   "+themes[opt("theme")],"حجم النص   ·   "+sizes[opt("size")],"تخصيص البطاقات والطاقة","شاشة الخمول   ·   "+timeout[opt("timeout")],"معاينة شاشة الخمول","القارئ   ·   "+readers[opt("reader")],"الأذان أثناء عرض الواجهة","هدف الورد   ·   "+opt("goal"),"المكتبة والمفضلة","ترتيب التطبيقات","حالة البيانات والأداء","نسخ الإعدادات واستعادتها","إعدادات الجهاز","عن سَكينة","مراقبة الأداء   ·   "+(health==null?"متوقفة":"مفعّلة")};
  choose("سَكينة   /   الإعدادات",list,i->{
   switch(i){
    case 0:option("المدينة","city",cities);break;
    case 1:option("المظهر","theme",themes);break;
    case 2:option("حجم النص الديني","size",sizes);break;
    case 3:boolean[] flags=new boolean[keys.length];for(int j=0;j<flags.length;j++)flags[j]=on(keys[j]);
     new AlertDialog.Builder(this).setTitle("إظهار الخيارات").setMultiChoiceItems(labels,flags,(d,j,b)->flags[j]=b).setPositiveButton("حفظ",(d,w)->{
      SharedPreferences.Editor e=p.edit();for(int j=0;j<flags.length;j++)e.putBoolean(keys[j],flags[j]);e.apply();build();
     }).show();break;
    case 4:option("شاشة الخمول","timeout",timeout);break;
    case 5:manualPreview=true;saveScreen();break;
    case 6:option("القارئ","reader",readers);break;
    case 7:choose("الأذان داخل الواجهة فقط",new String[]{"الفجر","الظهر","العصر","المغرب","العشاء"},a->{
     int j=a==0?0:a+1;
     choose(prayers[j],adhan,v->{if(v==0){p.edit().putInt("azan"+j,0).apply();return;}
      choose("مستوى الصوت",new String[]{"15%","30%","50%","75%","100%"},u->p.edit().putInt("azan"+j,v).putInt("volume"+j,new int[]{15,30,50,75,100}[u]).apply());});
    });break;
    case 8:choose("عدد الآيات",new String[]{"5","10","20","30","50"},j->p.edit().putInt("goal",new int[]{5,10,20,30,50}[j]).apply());break;
    case 9:qs.menu();break;
    case 10:String[] apps=new String[packages.size()];int n=0;for(String k:packages)apps[n++]=titles.get(k);choose("اختر تطبيقًا",apps,j->move(packages.get(j)));break;
    case 11:details();break;
    case 12:choose("نسخة داخل هذا الجهاز",new String[]{"حفظ نسخة","استعادة النسخة"},this::backup);break;
    case 13:startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));break;
    case 15:metricsDialog();break;
    case 14:new AlertDialog.Builder(this).setTitle("سَكينة   1.0.1").setMessage("القرآن   ·   حفص الإصدار 22   ·   التفسير الميسّر عبر AlQuran Cloud\nالصحيحان   ·   Hadith API\nالأذكار   ·   حصن المسلم\nالمواقيت   ·   أم القرى عبر AlAdhan\nالطقس   ·   Open-Meteo\n\nثبّت التحديثات الموقعة بالمفتاح نفسه للحفاظ على إعداداتك.").setPositiveButton("إغلاق",null).show();
   }
  });
 }
 void backup(int i){
  for(String key:new String[]{"home","shelf1"}){
   SharedPreferences a=getSharedPreferences(key,0),b=getSharedPreferences(key+"Backup",0);
   if(i==1&&!b.contains("saved")){toast("لا توجد نسخة");return;}
   SharedPreferences.Editor e=(i==0?b:a).edit();if(i==0)e.clear().putBoolean("saved",true);else for(String old:a.getAll().keySet())if(!Arrays.asList("peak211","samples211","start","start211","reminded","played","audioTestB").contains(old))e.remove(old);
   for(Map.Entry<String,?> x:(i==0?a:b).getAll().entrySet()){
    String k=x.getKey();if(Arrays.asList("saved","peak211","samples211","start","start211","reminded","played","audioTestB").contains(k))continue;Object o=x.getValue();
    if(o instanceof Boolean)e.putBoolean(k,(Boolean)o);else if(o instanceof String)e.putString(k,(String)o);
    else if(o instanceof Integer)e.putInt(k,(Integer)o);else if(o instanceof Set)e.putStringSet(k,(Set<String>)o);
   }
   e.apply();
  }
  if(i==1)build();toast(i==0?"تم حفظ الإعدادات":"تمت الاستعادة");
 }
 void phone(){try{if(remote!=null)remote.close();remote=new Remote(this);remote.open();}catch(Exception e){toast("تعذّر تشغيل التحكم على الشبكة");log(e);}}
 String recording(int v){return "https://cdn.aladhan.com/audio/adhans/"+new String[]{"","a9","a11-mansour-al-zahrani","a1"}[v]+".mp3";}
 String sound(int i){return recording(opt("azan"+i));}
 String url(int voice,int j){return "https://cdn.islamic.network/quran/audio/"+(voice==2?64:128)+"/"+voices[voice]+"/"+(j+1)+".mp3";}
 void recite(int j){play(url(opt("reader"),j),.65f);}
 void play(String url,float volume){
  stop();try{player=new MediaPlayer();player.setDataSource(url);player.setVolume(volume,volume);
   player.setOnPreparedListener(m->{if(active&&player==m)m.start();});
   player.setOnCompletionListener(m->stop());player.setOnErrorListener((m,a,b)->{toast("تعذر تحميل الصوت");stop();return true;});player.prepareAsync();
  }catch(Exception e){toast("تعذر تشغيل الصوت");stop();}
 }
 void stop(){if(player!=null){player.release();player=null;}}
}



