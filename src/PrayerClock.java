package sa.sakina.home;
final class PrayerClock {
 static boolean notifyAt(boolean enabled,int seconds,String stamp,String previous){
  return enabled&&seconds>240&&seconds<=300&&!stamp.equals(previous);
 }
 static int previous(int[] today,int minute){
  if(today==null)return -1;
  for(int i=5;i>=0;i--)if(i!=1&&today[i]<=minute)return i;
  return -1;
 }
 static int previousStart(int[] today,int[] yesterday,int minute){
  int i=previous(today,minute);
  if(i>=0)return today[i]*60;
  return today!=null&&yesterday!=null?(yesterday[5]-1440)*60:Integer.MIN_VALUE;
 }
 static int index(int priority){
  int i=priority>=10?priority-10:priority;
  return i>=0 && i<6 && i!=1 ? i : -1;
 }
 static int[] parse(String raw){
  if(raw==null)return null;
  String[] parts=raw.split(",",-1);
  if(parts.length!=6)return null;
  int[] result=new int[6];
  int last=-1;
  try{
   for(int i=0;i<6;i++){
    int minute=Integer.parseInt(parts[i]);
    if(minute<=last||minute>=1440)return null;
    result[i]=last=minute;
   }
  }catch(NumberFormatException invalid){return null;}
  return result;
 }
}
