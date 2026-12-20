package sa.sakina.home;
import android.os.*;
import android.view.*;
import android.content.*;
import java.io.*;

final class Health {
 final Home home;
 final HandlerThread thread=new HandlerThread("SakinaMetrics",android.os.Process.THREAD_PRIORITY_BACKGROUND);
 final Handler handler;
 final SharedPreferences prefs;
 final long end;
 volatile long lastKey;
 long[] counts=new long[12];
 volatile long since;long boot;
 final Window.OnFrameMetricsAvailableListener listener;
 Health(Home h){
  home=h;thread.start();handler=new Handler(thread.getLooper());
  prefs=h.diagnostics();end=prefs.getLong("until",0);
  boot=android.provider.Settings.Global.getInt(h.getContentResolver(),"boot_count",-1);
  long fallback=Math.round(1e9/h.getWindowManager().getDefaultDisplay().getRefreshRate());
  listener=(window,m,dropped)->{
   long t=m.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP);
   long delta=t-lastKey;
   int group=t<since+2000000000L?8:delta>=-17000000L&&delta<300000000L?0:4;
   long budget=Build.VERSION.SDK_INT>=31?m.getMetric(FrameMetrics.DEADLINE):fallback;
   if(budget<=0)budget=fallback;
   counts[group]++;
   if(m.getMetric(FrameMetrics.TOTAL_DURATION)>budget)counts[group+1]++;
   counts[group+2]+=dropped;
   if(m.getMetric(FrameMetrics.DRAW_DURATION)>budget/2)counts[group+3]++;
  };
 }
 void nav(){lastKey=System.nanoTime();}
 void resume(){since=System.nanoTime();lastKey=0;home.getWindow().addOnFrameMetricsAvailableListener(listener,handler);}
 void pause(){home.getWindow().removeOnFrameMetricsAvailableListener(listener);handler.post(()->write(false));}
 void close(){thread.quitSafely();}
 void sample(){if(prefs.contains("start")&&System.currentTimeMillis()-prefs.getLong("start",0)>=86400000L)return;handler.post(()->write(true));}
 void write(boolean memory){
  long wall=System.currentTimeMillis(),mono=SystemClock.elapsedRealtime();
  long start=prefs.getLong("start",wall),last=prefs.getLong("last",wall);
  if(wall>=end||prefs.getLong("until",0)!=end||wall<1797696000000L||wall<last||wall-start>=86400000L)return;
  long previous=prefs.getLong("mono",mono);
  if(boot>=0&&boot==prefs.getLong("boot",-1)&&Math.abs((wall-last)-(mono-previous))>5000)return;
  if(!memory&&counts[0]+counts[4]+counts[8]==0)return;
  File dir=home.getExternalFilesDir(null);if(dir==null)return;
  File file=new File(dir,"stability100-"+end+".csv");
  if(file.length()>1048064)return;
  Runtime r=Runtime.getRuntime();
  try(PrintWriter w=new PrintWriter(new FileOutputStream(file,true))){
   if(file.length()==0)w.println("wall_ms,elapsed_ms,boot,pid,java_mb,pss_kb,nav,nav_late,nav_lost,nav_draw,nonnav,nonnav_late,nonnav_lost,nonnav_draw,warm,warm_late,warm_lost,warm_draw");
   w.print(wall+","+mono+","+boot+","+android.os.Process.myPid()+","+(memory?(r.totalMemory()-r.freeMemory())/1048576:-1)+","+(memory?Debug.getPss():-1));
   for(long n:counts)w.print(","+n);
   w.println();if(w.checkError())return;
   java.util.Arrays.fill(counts,0);
   prefs.edit().putLong("start",start).putLong("last",wall).putLong("mono",mono).putLong("boot",boot).apply();
  }catch(IOException e){Data.log(e);}
 }
}
