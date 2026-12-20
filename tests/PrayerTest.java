package sa.sakina.home;
class PrayerTest {
 public static void main(String[] args){
  for(int i=-100;i<101;i++){
   int v=PrayerClock.index(i);
   assert v==((i==0||i>=2&&i<=5||i==10||i>=12&&i<=15)?i%10:-1);
  }
  for(String bad:new String[]{null,"","1,2,3,4,5","1,2,3,4,5,","1,2,2,3,4,5","-1,2,3,4,5,6","1,2,x,4,5,6","1,2,3,4,5,1440"})assert PrayerClock.parse(bad)==null;
  assert PrayerClock.parse("0,100,500,800,1000,1439")[5]==1439;
  int[] t={308,391,710,888,1028,1118};
  assert PrayerClock.previousStart(t,t,0)==-322*60;
  assert PrayerClock.previousStart(t,null,307)==Integer.MIN_VALUE;
  assert PrayerClock.previous(t,308)==0&&PrayerClock.previous(t,391)==0;
  assert PrayerClock.previous(t,710)==2&&PrayerClock.previous(t,1118)==5;
  assert PrayerClock.previousStart(null,t,10)==Integer.MIN_VALUE;
  System.out.println("PrayerClock OK");
 }
}
