package sa.sakina.home;
import java.net.*;
import java.io.*;
import java.util.*;
import android.app.*;
import android.content.*;
import java.security.SecureRandom;

// Short-lived, foreground-only settings form for a trusted LAN.
final class Remote {
 final Home h; ServerSocket server; String address,code;
 volatile boolean closed; int attempts; AlertDialog dialog;
 final Map<String,String[]> opts=new LinkedHashMap<>();
 final ArrayList<String> apps;
 Remote(Home h){
  this.h=h;apps=new ArrayList<>(h.packages);
  opts.put("city",Data.cities);opts.put("theme",Home.themes);opts.put("size",Home.sizes);opts.put("reader",Home.readers);opts.put("timeout",Home.timeout);
  for(int i:new int[]{0,2,3,4,5})opts.put("azan"+i,Home.adhan);
 }
 void open()throws Exception{
  InetAddress local=null;
  for(NetworkInterface n:Collections.list(NetworkInterface.getNetworkInterfaces()))if(n.isUp()&&(n.getName().startsWith("wlan")||n.getName().startsWith("eth")))
   for(InetAddress ip:Collections.list(n.getInetAddresses()))if(ip instanceof Inet4Address&&ip.isSiteLocalAddress())local=ip;
  if(local==null)throw new IOException();
  server=new ServerSocket(0,3,local);address=local.getHostAddress()+":"+server.getLocalPort();
  code=String.valueOf(100000+new SecureRandom().nextInt(900000));
  dialog=new AlertDialog.Builder(h).setTitle("التحكم بالجوال").setMessage("افتح على شبكة منزلية موثوقة فقط\n\nhttp://"+address+"\n\nرمز مؤقت   "+code+"\n\nاتصال محلي غير مشفّر. تنتهي الجلسة خلال دقيقتين أو بعد الحفظ.").setNegativeButton("إغلاق",null).create();
  dialog.setOnDismissListener(d->close());dialog.show();
  h.ui.postDelayed(expiry,120000);
  new Thread(()->{while(!closed)try(Socket s=server.accept()){s.setSoTimeout(3500);if(s.getInetAddress().isSiteLocalAddress())handle(s);}catch(Exception ignored){}},"LocalSettings").start();
 }
 final Runnable expiry=this::close;
 void close(){h.ui.removeCallbacks(expiry);closed=true;try{if(server!=null)server.close();}catch(Exception ignored){}if(dialog!=null&&dialog.isShowing())dialog.dismiss();}
 String page(){
  StringBuilder html=new StringBuilder("<!doctype html><html lang=ar dir=rtl><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><title>سَكينة</title><style>*{box-sizing:border-box}body{background:linear-gradient(150deg,#113944,#071520 45%);color:#eef9f6;font:16px system-ui;max-width:650px;margin:auto;padding:24px 16px 60px;color-scheme:dark}select,button,input{font:inherit;background:#123440;color:white;border:1px solid #497276;border-radius:10px;padding:9px;max-width:58%}label{display:flex;align-items:center;justify-content:space-between;gap:10px;padding:12px 6px;border-bottom:1px solid #ffffff17}label:has(input[type=checkbox]){justify-content:start}input[type=checkbox]{width:22px;height:22px;accent-color:#71dfbb}h1,h3{color:#ffe1ac}button{position:sticky;bottom:16px;max-width:100%;width:100%;margin-top:16px;background:#ffda96;color:#071e23;font-weight:700;padding:14px}small{color:#bed9db}details{background:#0e2835;border:1px solid #2e4c57;border-radius:16px;padding:14px;margin:12px 0}summary{cursor:pointer;font-size:18px;color:#ffe1ac}</style><h1>سَكينة <small>٢٫٠</small></h1><small>إعدادات التلفزيون  /  جلسة مؤقتة</small><form method=post><input type=hidden name=pin value="+code+"><details open><summary>العرض والقراءة</summary>");
  SharedPreferences shelf=h.getSharedPreferences("shelf1",0);
  html.append("<label>هدف الورد اليومي<input type=number name=goal min=1 max=100 value="+h.opt("goal")+"></label><label><input type=checkbox name=all"+(shelf.getBoolean("all",false)?" checked":"")+">عرض الآيات بترتيب المصحف</label>");
  String[] names={"المدينة","المظهر","الحجم","القارئ","الخمول","الفجر","الظهر","العصر","المغرب","العشاء"};int x=0;
  for(String k:opts.keySet()){
   if(x==5)html.append("</details><details><summary>الأذان ومستوى الصوت</summary>");
   html.append("<label>"+names[x++]+" <select name="+k+">");
   int i=0;for(String title:opts.get(k)){html.append("<option value="+i+(h.opt(k)==i?" selected":"")+">"+title+"</option>");i++;}
   html.append("</select></label>");
   if(k.startsWith("azan")){
    String vol="volume"+k.substring(4);
    html.append("<label>الصوت ٪<input type=number name="+vol+" min=0 max=100 value="+h.opt(vol)+"></label>");
   }
  }
  html.append("</details><details><summary>البطاقات والطاقة</summary>");
  for(int i=0;i<Home.keys.length;i++)html.append("<label><input type=checkbox name="+Home.keys[i]+(h.on(Home.keys[i])?" checked":"")+"> "+Home.labels[i]+"</label>");
  html.append("</details><details><summary>ترتيب التطبيقات</summary><p>اختر رقمًا مختلفًا لكل تطبيق.</p>");
  for(int i=0;i<apps.size();i++)html.append("<label><input style='width:55px' type=number min=1 max="+apps.size()+" name=rank"+i+" value="+(i+1)+">"+android.text.TextUtils.htmlEncode(h.titles.get(apps.get(i)))+"</label>");
  return html+"</details><label>نسخة الإعدادات<select name=backup><option value=0>دون تغيير</option><option value=1>حفظ نسخة بعد التعديل</option><option value=2>استعادة السابقة فقط</option></select></label><button>حفظ وإغلاق الجلسة</button></form></html>";
 }
 String limited(BufferedReader r)throws IOException{
  StringBuilder b=new StringBuilder();int c;
  while((c=r.read())!=-1&&c!=10){if(c!=13)b.append((char)c);if(b.length()>4096)throw new IOException();}
  return b.toString();
 }
 void handle(Socket s)throws Exception{
  BufferedReader r=new BufferedReader(new InputStreamReader(s.getInputStream(),"US-ASCII"));String line=limited(r);
  if(line==null||!(line.equals("GET / HTTP/1.1")||line.equals("POST / HTTP/1.1")))return;
  boolean post=line.startsWith("POST"),host=false;int len=0;
  for(int i=0;i<50;i++){String row=limited(r);if(row==null)return;if(row.isEmpty())break;
   String l=row.toLowerCase(Locale.ROOT);if(l.startsWith("host:"))host=l.substring(5).trim().equals(address);
   if(l.startsWith("origin:")&&!l.substring(7).trim().equals("http://"+address))return;
   if(l.startsWith("content-length:"))len=Integer.parseInt(l.substring(15).trim());
  }
  if(!host||len<0||len>4096||closed)return;
  String result="";boolean ok=false;int backup=0;
  if(!post)result="<!DOCTYPE html><html lang=ar dir=rtl><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><style>body{background:#081f2a;color:#fff;font:20px system-ui;max-width:450px;margin:auto;padding:40px}input,button{padding:14px;margin:8px;border:1px solid #46938a;border-radius:12px;font:inherit;color:#ffdb96;background:#143d42}</style><h1>سَكينة</h1><form method=post><input type=password inputmode=numeric pattern='[0-9]{6}' name=pin placeholder='رمز التلفزيون' autocomplete=off required><input type=hidden name=login value=1><button>دخول</button></form></html>";
  else{
   char[] data=new char[len];int read=0;while(read<len){int n=r.read(data,read,len-read);if(n<0)return;read+=n;}
   HashMap<String,String> values=new HashMap<>();
   for(String pair:new String(data).split("&")){String[] kv=pair.split("=",2);if(kv.length==2)values.put(kv[0],kv[1]);}
   if(!code.equals(values.get("pin"))){attempts++;result="رمز غير صحيح. ارجع للمحاولة مجددًا.";}
   else if("1".equals(values.get("login"))){result=page();}
   else{
    backup=Integer.parseInt(values.getOrDefault("backup","0"));
    SharedPreferences.Editor edit=h.p.edit();
    int goal=Integer.parseInt(values.get("goal"));if(goal<1||goal>100)return;edit.putInt("goal",goal);
    for(int j:new int[]{0,2,3,4,5}){String v="volume"+j;int vol=Integer.parseInt(values.get(v));if(vol<0||vol>100)return;edit.putInt(v,vol);}
    
    for(String k:opts.keySet()){int n=Integer.parseInt(values.get(k));if(n<0||n>=opts.get(k).length)return;edit.putInt(k,n);}
    for(String k:Home.keys)edit.putBoolean(k,values.containsKey(k));
    ArrayList<String> order=new ArrayList<>(apps);
    order.sort((a,b)->Integer.compare(Integer.parseInt(values.get("rank"+apps.indexOf(a))),Integer.parseInt(values.get("rank"+apps.indexOf(b)))));
    edit.putString("order",String.join(",",order));
    if(closed)return;
    if(backup==2&&!h.getSharedPreferences("homeBackup",0).contains("saved"))result="لا توجد نسخة محفوظة";
    else{
     if(backup!=2){edit.apply();h.getSharedPreferences("shelf1",0).edit().putBoolean("all",values.containsKey("all")).apply();}
     ok=true;result=backup==2?"تم طلب الاستعادة":"تم حفظ الإعدادات";
    }
   }
  }
  byte[] bytes=result.getBytes("UTF-8");
  OutputStream out=s.getOutputStream();
  out.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nCache-Control: no-store\r\nX-Frame-Options: DENY\r\nContent-Security-Policy: default-src 'none'; style-src 'unsafe-inline'; form-action 'self'\r\nConnection: close\r\nContent-Length: "+bytes.length+"\r\n\r\n").getBytes("US-ASCII"));out.write(bytes);out.flush();
  if(ok){final int op=backup;closed=true;h.runOnUiThread(()->{close();if(op!=0)h.backup(op-1);h.build();h.appsDirty=true;h.reloadApps.run();});}else if(attempts>=5){closed=true;h.runOnUiThread(this::close);}
 }
}

