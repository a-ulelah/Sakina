package sa.sakina.home;
import android.app.*;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;
public class Shelf implements Runnable,View.OnClickListener,View.OnLongClickListener,View.OnAttachStateChangeListener {
 final TextView t,header,source;
 final View card;
 final boolean q;
 final Context c;
 final SharedPreferences prefs;
 int ticket; String book;int pos;boolean showing;
 static final String[] groups={"q","b","m","h","zhisn","z1","z25","z28","z29"};
 static final String[] names={"القرآن الكريم والتفسير الميسّر","صحيح البخاري","صحيح مسلم","مختارات الصحيحين","أذكار الصباح والمساء","أذكار الاستيقاظ","أذكار بعد الصلاة","أذكار النوم","الدعاء إذا تقلّبت ليلًا"};
 public static void bind(TextView t){
  if(t==null||t.getTag(0x7f09006f)!=null)return;
  new Shelf(t);
 }
 Shelf(TextView v){
  t=v;c=t.getContext();q=t.getId()==0x7f090072;
  View root=t.getRootView();
  card=root.findViewById(q?0x7f09006f:0x7f090066);
  header=root.findViewById(q?0x7f090070:0x7f090067);
  source=root.findViewById(q?0x7f090071:0x7f090069);
  prefs=c.getSharedPreferences("shelf1",0);
  if(card==null||header==null||source==null)return;
  t.setTag(0x7f09006f,this);card.setOnClickListener(this);card.setOnLongClickListener(this);
  t.addOnAttachStateChangeListener(this);
  if(t.isAttachedToWindow())t.post(this);
 }
 public void onViewAttachedToWindow(View v){t.removeCallbacks(this);t.post(this);}
 public void onViewDetachedFromWindow(View v){t.removeCallbacks(this);Object o=t.getTag(0x7f090072);if(o instanceof Pages)t.removeCallbacks((Pages)o);}
 JSONArray read(String k,int n)throws Exception{return entry(c,k,n);}
 static Boolean limited;
 static synchronized boolean preview(Context c){
  if(limited==null){
   try(AssetFileDescriptor fd=c.getAssets().openFd("shelf/q.bin")){ limited=false; }
   catch(IOException absent){limited=true;}
  }
  return limited;
 }
 static final String[][] verses={
  {"الإخلاص ١","قُلْ هُوَ اللَّهُ أَحَدٌ"},
  {"الإخلاص ٢","اللَّهُ الصَّمَدُ"},
  {"الإخلاص ٣","لَمْ يَلِدْ وَلَمْ يُولَدْ"},
  {"الإخلاص ٤","وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ"},
  {"الشرح ٥","فَإِنَّ مَعَ الْعُسْرِ يُسْرًا"},
  {"الشرح ٦","إِنَّ مَعَ الْعُسْرِ يُسْرًا"}
 };
 static final String[][] sayings={
  {"من حديث في صحيح مسلم ٥٥","الدِّينُ النَّصِيحَةُ"},
  {"من حديث في صحيح البخاري ٦٠١٨","مَن كَانَ يُؤْمِنُ بِاللَّهِ وَالْيَوْمِ الآخِرِ فَلْيَقُلْ خَيْرًا أَوْ لِيَصْمُتْ"}
 };
 static final String[][] remembrance={
  {"تسبيح","سُبْحَانَ اللَّهِ","ذِكر"},
  {"تحميد","الْحَمْدُ لِلَّهِ","ذِكر"},
  {"تكبير","اللَّهُ أَكْبَرُ","ذِكر"}
 };
 static JSONArray entry(Context c,String k,int n)throws Exception{
  if(preview(c)){
   String[][] rows=("q".equals(k)||"p".equals(k))?verses:"h".equals(k)?sayings:remembrance;
   if(n<0)return new JSONArray().put(rows.length);
   if(n>=rows.length)throw new IOException("range");
   if("p".equals(k))return new JSONArray().put(n);
   JSONArray row=new JSONArray();
   for(String field:rows[n])row.put(field);
   return row;
  }
  try(AssetFileDescriptor fd=c.getAssets().openFd("shelf/"+k+".bin"); FileInputStream in=new FileInputStream(fd.getFileDescriptor())){
   java.nio.channels.FileChannel ch=in.getChannel();
   long off=fd.getStartOffset();ch.position(off);
   DataInputStream d=new DataInputStream(in);
   int total=d.readInt(); if(n<0)return new JSONArray().put(total);
   if(n>=total)throw new IOException("range");
   ch.position(off+4L+n*4L);int start=d.readInt(),end=d.readInt();
   if(end>fd.getLength()||start<0||end<=start)throw new IOException("offset");
   ch.position(off+start);byte[] bytes=new byte[end-start];d.readFully(bytes);
   JSONArray row=new JSONArray(new String(bytes,"UTF-8"));
   if("q".equals(k))row.put(1,entry(c,"hafs",n).getString(0));
   return row;
  }
 }
 int size(String k)throws Exception{return read(k,-1).getInt(0);}
 int next(String key)throws Exception{
  int n=size(key), i=prefs.getInt(key+"i",0)%n;
  int a=prefs.getInt(key+"a",1),b=prefs.getInt(key+"b",0);
  if(i==0){
   Random r=new Random();
   do {a=1+r.nextInt(n);}while(gcd(a,n)!=1);
   do {b=r.nextInt(n);}while(n>1&&b==prefs.getInt(key+"last",-1));
  }
  int x=(i*a+b)%n;
  prefs.edit().putInt(key+"i",(i+1)%n).putInt(key+"a",a).putInt(key+"b",b).putInt(key+"last",x).apply();
  return x;
 }
 static int gcd(int a,int b){while(b>0){int r=a%b;a=b;b=r;}return a;}
 public void run(){
  t.removeCallbacks(this);
  if(!t.isAttachedToWindow()||!((Home)c).active)return;
  if(((Home)c).resting||card.getVisibility()==8)return;
  if(showing||!t.isShown()||!t.hasWindowFocus()||t.getWidth()<8){t.postDelayed(this,1200);return;}
  try{
   Object old=t.getTag(0x7f090072);
   if(old instanceof Pages && ((Pages)old).i<((Pages)old).parts.size()){t.postDelayed(this,12000);return;}
   Home home=(Home)c;
   int w=t.getWidth()-t.getCompoundPaddingLeft()-t.getCompoundPaddingRight();
   int h=t.getHeight()-t.getPaddingTop()-t.getPaddingBottom();
   if(w<=0||h<=0){t.postDelayed(this,100);return;}
   int id=++ticket,min=home.dp((q?14:13)+home.opt("size")),max=home.dp((q?20:16)+home.opt("size")),margin=home.dp(10);
   android.text.TextPaint paint=new android.text.TextPaint(t.getPaint());
   home.worker.execute(()->{
    try{
   String book;int pos;
   if(q){book="q";if(prefs.getBoolean("all",false)){pos=prefs.getInt("order",0)%size("q");prefs.edit().putInt("order",pos+1).apply();}else pos=read("p",next("p")).getInt(0);}
   else{
    int hr=Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).get(Calendar.HOUR_OF_DAY);
    boolean dh=prefs.getBoolean("dh",false);prefs.edit().putBoolean("dh",!dh).apply();
    book=!dh?"h":hr>=5&&hr<12?"am":hr>=15&&hr<22?"pm":hr>=22||hr<5?"z28":"z25";
    pos=next(book);
   }
   JSONArray row=read(book,pos);
   String title=q?"قال الله تعالى":book.equals("h")?"الحديث النبوي الشريف":row.getString(2);
   String body=row.getString(1);
   Pages pages=new Pages(t,(q?"﴿ "+body+" ﴾":body).replaceAll("(?i)<br */?>"," ").replace("&nbsp;"," ").trim());
   pages.prepare(paint,w,h,min,max,margin);
   String ref=row.getString(0);
   home.ui.post(()->{
    if(ticket!=id||!home.active||!t.isAttachedToWindow()||home.resting)return;
    if(!t.hasWindowFocus()||showing){t.postDelayed(this,1200);return;}
    this.book=book;this.pos=pos;
    if(q)home.verse=body;
    home.set(header,title);home.set(source,ref);
    pages.display();
    t.postDelayed(this,Math.max(17000,pages.parts.size()*11500));
   });
    }catch(Exception e){
     android.util.Log.e("ShelfLocal","prepare",e);
     home.ui.post(()->{if(id==ticket&&home.active&&t.isAttachedToWindow())t.postDelayed(this,10000);});
    }
   });
  }catch(Exception e){android.util.Log.e("ShelfLocal","read",e);t.postDelayed(this,10000);}
 }
 String bodyText(JSONArray row)throws Exception{return row.getString(1);}
 public void onClick(View v){if(preview(c))menu();else if(book!=null)detail(book,pos);else menu();}
 public boolean onLongClick(View v){menu();return true;}
 void error(Exception e){android.util.Log.e("ShelfLocal","reader",e);Toast.makeText(c,"تعذّر فتح النص",0).show();}
 void menu(){
 if(preview(c)){
  String[] labels={"آيات","أحاديث","أذكار"};
  new AlertDialog.Builder(c).setTitle("مختارات سَكينة").setItems(labels,(d,i)->{
   String[][] items=i==0?verses:i==1?sayings:remembrance;
   StringBuilder text=new StringBuilder();
   for(String[] r:items)text.append(r[1]).append(" — ").append(r[0]).append("\n\n");
   new AlertDialog.Builder(c).setTitle(labels[i]).setMessage(text.toString()).setPositiveButton("عودة",null).show();
  }).show();
  return;
 }
 String[] list={"تصفّح المكتبة","المفضلة","متابعة الورد اليومي","سورة الكهف","خيارات العرض"};
 new AlertDialog.Builder(c).setTitle("مكتبتي").setItems(list,(d,i)->{
   if(i==1)favorites();else if(i==2)detail("q",prefs.getInt("bookmark",0));else if(i==3)detail("q",2140);else books();
 }).show();
 }
 void favorites(){
  ArrayList<String> ids=new ArrayList<>(prefs.getStringSet("fav",Collections.emptySet()));
  if(ids.isEmpty()){Toast.makeText(c,"اضغط خيارات القراءة ثم أضف النص للمفضلة",0).show();return;}
  String[] labels=new String[ids.size()];
  try{
   for(int i=0;i<ids.size();i++){String[] a=ids.get(i).split(":");labels[i]=read(a[0],Integer.parseInt(a[1])).getString(0);}
   new AlertDialog.Builder(c).setTitle("المفضلة").setItems(labels,(d,i)->{String[] a=ids.get(i).split(":");detail(a[0],Integer.parseInt(a[1]));}).show();
  }catch(Exception e){error(e);}
 }
 void actions(String k,int j){
  boolean verse=k.equals("q");String id=k+":"+j;
  HashSet<String> fav=new HashSet<>(prefs.getStringSet("fav",Collections.emptySet()));
  ArrayList<String> options=new ArrayList<>();options.add("المكتبة");options.add(fav.contains(id)?"إزالة من المفضلة":"إضافة إلى المفضلة");
  if(verse){options.add("تلاوة الآية");options.add("قرأت الآية وحفظ موضع الورد");}
  new AlertDialog.Builder(c).setTitle("خيارات القراءة").setItems(options.toArray(new String[0]),(d,i)->{
   if(i==0){menu();return;}
   if(i==1){if(!fav.add(id))fav.remove(id);prefs.edit().putStringSet("fav",fav).apply();}
   if(i==2)((Home)c).recite(j);
   if(i==3){String today=Data.date().toString();Set<String> seen=new HashSet<>();
    if(today.equals(prefs.getString("day","")))seen.addAll(prefs.getStringSet("seen",Collections.emptySet()));
    seen.add(id);prefs.edit().putInt("bookmark",(j+1)%6236).putString("day",today).putStringSet("seen",seen).apply();
    detail(k,(j+1)%6236);return;}
   detail(k,j);
  }).show();
 }
 void books(){
  String[] menuRows=Arrays.copyOf(names,names.length+1);
  menuRows[names.length]=prefs.getBoolean("all",false)?"تبديل العرض إلى مختارات الآيات":"تبديل العرض إلى ترتيب المصحف";
  new AlertDialog.Builder(c).setTitle("المكتبة المحلية").setItems(menuRows,(d,i)->{try{
   if(i==names.length){
    boolean all=!prefs.getBoolean("all",false);prefs.edit().putBoolean("all",all).apply();
    Toast.makeText(c,all?"سيتتابع عرض الآيات بترتيب المصحف":"سيُعرض مختار الآيات",0).show();return;
   }
   String k=groups[i];int n=size(k);
   if(i==0)surahs();else if(n>100)ranges(k,0,n,500,names[i]);else ranges(k,0,n,1,names[i]);
  }catch(Exception e){error(e);}}).show();
 }
 void surahs()throws Exception{
  String[] a=new String[114];
  for(int i=0;i<114;i++)a[i]=(i+1)+"   "+read("s",i).getString(0);
  new AlertDialog.Builder(c).setTitle(names[0]).setItems(a,(d,i)->{try{
   int f=read("s",i).getInt(1),end=i==113?size("q"):read("s",i+1).getInt(1);
   ranges("q",f,end,1,a[i]);
  }catch(Exception e){error(e);}}).show();
 }
 void ranges(String k,int start,int end,int step,String title)throws Exception{
  String[] rows=new String[(end-start+step-1)/step];
  for(int i=0;i<rows.length;i++){
   int j=start+i*step;
   if(k.equals("q"))rows[i]="آية "+(i+1);
   else if(step>1)rows[i]=read(k,j).getString(0)+"   —   "+read(k,Math.min(end,j+step)-1).getString(0);
   else rows[i]=read(k,j).getString(0);
  }
  new AlertDialog.Builder(c).setTitle(title).setItems(rows,(d,i)->{try{
   int j=start+i*step;
   if(step==1)detail(k,j);else ranges(k,j,Math.min(end,j+step),step==500?50:1,title);
  }catch(Exception e){error(e);}}).show();
 }
 void detail(String k,int j){
  try{
   JSONArray row=read(k,j);
   String value=row.getString(1);
   if(k.equals("q"))value="﴿ "+value+" ﴾\n\nالتفسير الميسّر\n"+row.getString(2);
   else if(k.equals("h"))value=row.getString(2)+"\n\n"+row.getString(3)+"\nمختار من الصحيحين";
   else value+="\n\n"+row.getString(2);
   final int n=size(k);
   AlertDialog dialog=new AlertDialog.Builder(c).setTitle(row.getString(0)).setMessage(value)
    .setPositiveButton("التالي",(d,w)->detail(k,(j+1)%n))
    .setNegativeButton("السابق",(d,w)->detail(k,(j+n-1)%n))
    .setNeutralButton("خيارات القراءة",(d,w)->actions(k,j)).create();
   dialog.setOnDismissListener(d->showing=false);showing=true;
   dialog.show();
   android.graphics.drawable.GradientDrawable surface=new android.graphics.drawable.GradientDrawable();
   surface.setColor(0xff0c2935);surface.setCornerRadius(18*c.getResources().getDisplayMetrics().density);
   surface.setStroke(2,0xff387469);
   dialog.getWindow().setBackgroundDrawable(surface);
   dialog.getWindow().setLayout((int)(t.getRootView().getWidth()*.78f),-2);
   for(int btn:new int[]{-1,-2,-3})dialog.getButton(btn).setTextColor(0xffffdc95);
   TextView msg=dialog.findViewById(android.R.id.message);
   if(msg!=null){
    if(k.equals("q")){
     android.text.SpannableString styled=new android.text.SpannableString(value);
     styled.setSpan(new android.text.style.TypefaceSpan(Home.quranFace(c)),0,value.indexOf("﴾")+1,33);
     msg.setText(styled);
    }
    msg.setTextDirection(View.TEXT_DIRECTION_RTL);msg.setGravity(Gravity.RIGHT);msg.setTextSize(20);msg.setLineSpacing(3,1.18f);}
   android.util.Log.i("ShelfLocal","detail "+k+" "+j);
  }catch(Exception e){showing=false;error(e);}
 }
}

