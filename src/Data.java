package sa.sakina.home;
import android.content.*;
import android.net.*;
import android.net.wifi.*;
import java.io.*;
import java.util.*;
import java.time.*;
import java.time.format.*;
import java.net.*;
import org.json.*;

final class Data {
 static final String[] cities={"الرياض","جدة","مكة المكرمة","المدينة المنورة","الدمام","أبها","تبوك","بريدة","الطائف","حائل","الخبر","جازان"};
 static final String[] en={"Riyadh","Jeddah","Makkah","Madinah","Dammam","Abha","Tabuk","Buraidah","Taif","Hail","Khobar","Jazan"};
 static final String[] coords={"24.714,46.675","21.49,39.19","21.42,39.83","24.47,39.61","26.42,50.09","18.22,42.5","28.38,36.57","26.36,43.98","21.27,40.42","27.52,41.69","26.22,50.2","16.89,42.55"};
 static final String[] fields={"Fajr","Sunrise","Dhuhr","Asr","Maghrib","Isha"};
 static final ZoneId zone=ZoneId.of("Asia/Riyadh");
 static LocalDate date(){return LocalDate.now(zone);}
 final Home home; final SharedPreferences p;
 volatile boolean running;
 Data(Home h){home=h;p=h.getSharedPreferences("data",0);}
 static String get(String u)throws Exception{
  HttpURLConnection x=(HttpURLConnection)new URL(u).openConnection();
  x.setConnectTimeout(5500);x.setReadTimeout(8500);x.setRequestProperty("User-Agent","Mozilla/5.0 SakinaTV/1.0");
  try(BufferedReader br=new BufferedReader(new InputStreamReader(x.getInputStream(),"UTF-8"))){
   StringBuilder b=new StringBuilder();String line;
   while((line=br.readLine())!=null){b.append(line);if(b.length()>900000)throw new IOException();}
   return b.toString();
  } finally{x.disconnect();}
 }
 static String f(String fmt,Object...args){return String.format(Locale.US,fmt,args);}
 String net(){
  ConnectivityManager cm=home.getSystemService(ConnectivityManager.class);
  NetworkCapabilities cap=cm.getNetworkCapabilities(cm.getActiveNetwork());
  if(cap==null||!cap.hasCapability(16))return "دون إنترنت";
  if(!cap.hasTransport(1))return "متصل";
  int v=home.getApplicationContext().getSystemService(WifiManager.class).getConnectionInfo().getRssi();
  return v<=-120?"واي فاي":"واي فاي  "+v+" dBm";
 }
 String key(LocalDate day){return "day"+home.opt("city")+day;}
 int[] times(LocalDate d){
  return PrayerClock.parse(p.getString(key(d),""));
 }
 void prayers(int city,LocalDate day)throws Exception{
  String k="day"+city+day;if(PrayerClock.parse(p.getString(k,""))!=null)return;
  String date=day.format(DateTimeFormatter.ofPattern("dd-MM-yyyy",Locale.US));
  JSONObject data=new JSONObject(get("https://api.aladhan.com/v1/timingsByCity/"+date+"?city="+en[city]+"&country=Saudi%20Arabia&method=4")).getJSONObject("data");
  if(!data.getJSONObject("date").getJSONObject("gregorian").getString("date").equals(date))throw new IOException();
  JSONObject t=data.getJSONObject("timings");
  StringJoiner s=new StringJoiner(",");int last=-1;
  for(String name:fields){int m=LocalTime.parse(t.getString(name).substring(0,5)).toSecondOfDay()/60;if(m<=last)throw new IOException();last=m;s.add(""+m);}
  p.edit().putString(k,s.toString()).apply();
  home.queueUpdate();
 }
 long age(String k){return (System.currentTimeMillis()-p.getLong(k+"Stamp",0))/60000;}
 void put(String k,String s){p.edit().putString(k,s).putLong(k+"Stamp",System.currentTimeMillis()).apply();home.queueUpdate();}
 String fresh(String k){long stamp=p.getLong(k+"Stamp",0);return stamp==0?"لم تتوفر البيانات":(age(k)>40?"قديم · ":"")+Instant.ofEpochMilli(stamp).atZone(zone).toLocalTime().toString().substring(0,5);}
 String values(String k){return p.getString(k,"—");}
 void market(String k)throws Exception{
  if(p.contains(k+"Short")&&age(k)<(home.on("eco")?30:15))return;
  String symbol=k.equals("gold")?"GC=F":k.equals("btc")?"BTC-USD":"BZ=F";
  JSONObject m=null;
  for(String host:new String[]{"query1","query2"}){
   if(!home.active)return;
   try{
    JSONObject candidate=new JSONObject(get("https://"+host+".finance.yahoo.com/v8/finance/chart/"+symbol.replace("=","%3D")+"?interval=1d&range=1d")).getJSONObject("chart").getJSONArray("result").getJSONObject(0).getJSONObject("meta");
    if(!symbol.equals(candidate.optString("symbol"))||!"USD".equals(candidate.optString("currency"))||!(candidate.optDouble("regularMarketPrice")>0&&candidate.optDouble("chartPreviousClose")>0&&candidate.optLong("regularMarketTime")>0))throw new IOException("Bad quote");
    m=candidate;break;
   }catch(Exception e){log(e);}
  }
  if(m==null){
   if(!home.active)return;
   if(k.equals("oil")){
    String csv=get("https://fred.stlouisfed.org/graph/fredgraph.csv?id=DCOILBRENTEU&cosd="+date().minusDays(20));
    LocalDate last=null;double latest=0,prior=0;
    for(String line:csv.split("\n")){
     String[] cells=line.trim().split(",");
     if(cells.length!=2||!cells[0].matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||cells[1].equals(".")||cells[1].isEmpty())continue;
     LocalDate day=LocalDate.parse(cells[0]);double v=Double.parseDouble(cells[1]);
     if(v>0&&Double.isFinite(v)&&!day.isAfter(date())&&(last==null||day.isAfter(last))){last=day;prior=latest;latest=v;}
    }
    if(last!=null&&prior>0){
     String label=f("برنت فوري %.2f $",latest)+(latest==prior?" ثابت":(latest>prior?" ▲ ":" ▼ ")+f("%.2f%%",Math.abs(latest-prior)*100/prior));
     store(k,label+" · FRED · "+last+" · تغير يومي",label,last.atStartOfDay(zone).toEpochSecond(),0,0);
    }
    return;
   }
   String asset=k.equals("gold")?"XAU":"BTC";
   JSONObject spot=new JSONObject(get("https://api.gold-api.com/price/"+asset));
   double value=spot.getDouble("price");
   if(!asset.equals(spot.getString("symbol"))||!"USD".equals(spot.getString("currency"))||!(value>0))return;
   long at=Instant.parse(spot.getString("updatedAt")).getEpochSecond();
   String label=k.equals("gold")?f("ذهب فوري ٢١  %.1f ر.س",value*3.75*21/24/31.1034768):f("بتكوين  %,.0f ر.س",value*3.75);
   store(k,label+" · مصدر بديل Gold API",label,at,0,0);
   return;
  }
  double price=m.getDouble("regularMarketPrice"),prev=m.getDouble("chartPreviousClose");
  long when=m.getLong("regularMarketTime");
  if(!"USD".equals(m.getString("currency"))||!symbol.equals(m.getString("symbol"))||!(price>0&&prev>0&&when>0))throw new IOException("Invalid quote "+symbol);
  double pct=Math.abs(price-prev)*100/prev;
  String change=price==prev?"ثابت":(price>prev?"▲ ارتفاع ":"▼ نزول ")+(pct<0.005?"أقل من 0.01%":f("%.2f%%",pct));
  String time=Instant.ofEpochSecond(when).atZone(zone).format(DateTimeFormatter.ofPattern("dd/MM HH:mm",Locale.US));
  double g=price*3.75/31.1034768;
  String label=k.equals("gold")?f("ذهب الغرام   ع٢٤ %.1f  |  ع٢٢ %.1f  |  ع٢١ %.1f  |  ع١٨ %.1f ر.س",g,g*22/24,g*21/24,g*.75):
    k.equals("btc")?f("بتكوين  %,.0f ر.س",price*3.75):f("برنت  %.2f دولار/برميل",price);
  JSONObject periods=m.optJSONObject("currentTradingPeriod");
  JSONObject regular=periods==null?null:periods.optJSONObject("regular");
  String shortName=k.equals("gold")?f("ذهب ٢١  %.1f ر.س",g*21/24):k.equals("oil")?f("برنت  %.2f $",price):label;
  store(k,label+"   "+change+"   ·   "+time,shortName+" "+change.replace("ارتفاع ","").replace("نزول ",""),when,regular==null?0:regular.optLong("start"),regular==null?0:regular.optLong("end"));
 }
 void store(String k,String full,String small,long when,long open,long close){
  if(when<p.getLong(k+"At",0))return;
  p.edit().putString(k,full).putString(k+"Short",small).putLong(k+"At",when).putLong(k+"Open",open).putLong(k+"Close",close).putLong(k+"Stamp",System.currentTimeMillis()).putBoolean(k+"Daily",true).apply();
  home.queueUpdate();
 }
 String compact(String k){
  long now=System.currentTimeMillis()/1000,at=p.getLong(k+"At",0),open=p.getLong(k+"Open",0),end=p.getLong(k+"Close",0);
  if(at==0)return (k.equals("gold")?"ذهب":k.equals("oil")?"برنت":"بتكوين")+" —";
  String state=k.equals("btc")?"مستمر":open<=0||end<=open?"غير محدد":now>=open&&now<end?"مفتوح":now>end+86400?"غير محدد":"مغلق";
  String time=Instant.ofEpochSecond(at).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm",Locale.US));
  if(k.equals("oil")&&open==0)return p.getString(k+"Short","—")+"  "+Instant.ofEpochSecond(at).atZone(zone).toLocalDate()+" متأخر";
  return p.getString(k+"Short","—")+"  "+state+" "+time+(now-at>2400?" قديم":"");
 }
 int daysReady(){
  LocalDate day=date();int i=0;while(i<31&&times(day.plusDays(i))!=null)i++;return i;
 }
 void month(int city,YearMonth month)throws Exception{
  String mark="cal_"+city+"_"+month;
  if(p.getBoolean(mark,false)){
   boolean complete=true;
   for(int i=1;i<=month.lengthOfMonth();i++)if(PrayerClock.parse(p.getString("day"+city+month.atDay(i),""))==null){complete=false;break;}
   if(complete)return;
  }
  String base="https://api.aladhan.com/v1/calendarByCity/"+month.getYear()+"/"+month.getMonthValue();
  JSONArray rows=new JSONObject(get(base+"?city="+en[city]+"&country=Saudi%20Arabia&method=4")).getJSONArray("data");
  if(rows.length()!=month.lengthOfMonth())throw new IOException("Short calendar");
  SharedPreferences.Editor editor=p.edit();
  for(int i=0;i<rows.length();i++){
   JSONObject entry=rows.getJSONObject(i);
   LocalDate day=month.atDay(i+1);
   if(!entry.getJSONObject("date").getJSONObject("gregorian").getString("date").equals(day.format(DateTimeFormatter.ofPattern("dd-MM-yyyy",Locale.US))))throw new IOException("Calendar day mismatch");
   JSONObject t=entry.getJSONObject("timings");StringJoiner values=new StringJoiner(",");
   for(String field:fields)values.add(""+(LocalTime.parse(t.getString(field).substring(0,5)).toSecondOfDay()/60));
   if(PrayerClock.parse(values.toString())==null)throw new IOException("Order");
   editor.putString("day"+city+day,values.toString());
  }
  editor.putBoolean(mark,true).apply();home.queueUpdate();
 }
 void calendar(int city){
  LocalDate day=date();
  for(YearMonth m=YearMonth.from(day);!m.isAfter(YearMonth.from(day.plusDays(30)))&&home.active&&city==home.opt("city");m=m.plusMonths(1))
   try{month(city,m);}catch(Exception e){log(e);}
  SharedPreferences.Editor clean=p.edit();
  for(String key:p.getAll().keySet()){
   if(key.matches("day[0-9]+[0-9]{4}-[0-9]{2}-[0-9]{2}")&&key.substring(key.length()-10).compareTo(day.minusDays(40).toString())<0)clean.remove(key);
   if(key.startsWith("cal_")&&key.substring(key.lastIndexOf('_')+1).compareTo(YearMonth.from(day).minusMonths(2).toString())<0)clean.remove(key);
  }
  clean.apply();
 }
 void refresh(){
  if(running||!home.active)return;
  running=true;int city=home.opt("city");
  new Thread(()->{
   try{
    for(int i:new int[]{0,1,-1})try{if(home.active)prayers(city,date().plusDays(i));}catch(Exception e){log(e);}
    if(home.active)calendar(city);
    String w="w"+city;
    if(home.active&&home.on("weather")&&age(w)>=15)try{
     JSONObject r=new JSONObject(get("https://api.open-meteo.com/v1/forecast?latitude="+coords[city].replace(",","&longitude=")+"&current=temperature_2m,relative_humidity_2m,apparent_temperature&hourly=precipitation_probability&forecast_hours=1"));
     JSONObject a=r.getJSONObject("current");
     put(w,f("%.0f°   المحسوسة %.0f°   رطوبة %d%%   مطر %d%%",a.getDouble("temperature_2m"),a.getDouble("apparent_temperature"),a.getInt("relative_humidity_2m"),r.getJSONObject("hourly").getJSONArray("precipitation_probability").getInt(0)));
    }catch(Exception e){log(e);}
    for(String k:Home.markets)if(home.active&&home.on(k))try{market(k);}catch(Exception e){
     log(e);
    }
   }finally{running=false;home.runOnUiThread(()->{if(city!=home.opt("city"))refresh();});}
  },"Refresh").start();
 }
 static void log(Exception e){android.util.Log.w("Sakina",e.toString());}
}
