package sa.sakina.home;
import java.io.*;
public class Monitor extends android.app.Application {
 public void onCreate(){
  super.onCreate();
  Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
   try{
    File file=new File(getFilesDir(),"faults.log");
    try(PrintWriter out=new PrintWriter(new FileOutputStream(file,file.length()<60000))){
     out.println(System.currentTimeMillis()+" "+error.getClass().getName());
     int n=0;
     for(StackTraceElement frame:error.getStackTrace()){
      if(n++>=12)break;
      String s=frame.toString();out.println(s.substring(0,Math.min(240,s.length())));
     }
    }
   }catch(Throwable ignored){}finally{previous.uncaughtException(thread,error);}
  });
 }
}