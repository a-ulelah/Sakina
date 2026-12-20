package sa.sakina.home;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.Random;

/** Static procedural landscapes. Repaint only when a scene changes. */
final class Hills extends Drawable {
 int scene=-1;
 final android.content.Context context;
 Bitmap photo;
 int selected=-1;
 final android.os.Handler ui=new android.os.Handler(android.os.Looper.getMainLooper());
 Hills(android.content.Context c){context=c.getApplicationContext();paint.setFilterBitmap(true);}
 void load(int id){
  if(selected==id)return;
  selected=id;
  if(id<0||Shelf.preview(context)){photo=null;return;}
  new Thread(()->{
   try(java.io.InputStream stream=context.getAssets().open("scene"+id+".jpg")){
    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inPreferredConfig=Bitmap.Config.RGB_565;opts.inMutable=true;
    Bitmap image=BitmapFactory.decodeStream(stream,null,opts);
    if(image!=null){
    new Canvas(image).drawColor(0xa804101d);
    image.prepareToDraw();
   }
   ui.post(()->{if(selected==id&&getCallback()!=null){photo=image;invalidateSelf();}});
   }catch(Exception e){Data.log(e);}
  },"Scenery").start();
 }
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Path path=new Path();
 static final int[][] sky={{0xff081c30,0xff355a6c,0xffe1a173},{0xff0f1c38,0xff564362,0xffdb927a},{0xff061b27,0xff20515c,0xffadc9af},{0xff060f25,0xff183358,0xff52738a}};
 void scene(int i){int hour=java.time.LocalTime.now(Data.zone).getHour();
  boolean black=context.getSharedPreferences("home",0).getBoolean("black",false)&&(hour>=22||hour<5);
  int id=black?-2:(i/2)%3;
  if(scene==i&&selected==id)return;scene=i;load(id);invalidateSelf();}
 public void draw(Canvas c){
  if(selected==-2){c.drawColor(Color.BLACK);return;}
  if(photo!=null){c.drawBitmap(photo,null,getBounds(),null);return;}
  int k=Math.max(0,scene)%4; Random r=new Random(scene/4+19);
  c.save();c.scale(getBounds().width()/960f,getBounds().height()/540f);
  Paint p=paint;
  p.setShader(new LinearGradient(0,0,0,445,sky[k],null,Shader.TileMode.CLAMP));c.drawRect(0,0,960,540,p);p.setShader(null);
  p.setColor(0x96fff8cb);for(int i=0;i<90;i++)c.drawCircle(r.nextInt(960),r.nextInt(210),r.nextFloat()*1.15f,p);
  float x=k%2==0?115:845,y=94+26*k;
  p.setShader(new RadialGradient(x,y,103,0x78ffdd99,0x00ffcc77,Shader.TileMode.CLAMP));c.drawCircle(x,y,103,p);p.setShader(null);
  p.setColor(0xffffe6bf);c.drawCircle(x,y,25,p);
  if(k==3){p.setColor(0xff193659);c.drawCircle(x-10,y-8,24,p);}
  for(int layer=0;layer<5;layer++){
   int base=320+layer*39;
   p.setColor(new int[]{0xff425b69,0xff294655,0xff193748,0xff112b3b,0xff081c2b}[layer]);
   path.reset();path.moveTo(0,550);path.lineTo(0,base-43);
   for(int j=0;j<=960;j+=80){
    int yy=base+r.nextInt(37)-(int)(Math.abs(480-j)*.19f);
    if(k==1||k==2)path.quadTo(j+40,yy-30,j+80,yy);
    else {path.lineTo(j+44,yy-26-r.nextInt(55));path.lineTo(j+80,yy);}
   }
   path.lineTo(1040,550);path.close();c.drawPath(path,p);
  }
  if(k!=1){
   p.setShader(new LinearGradient(0,448,0,540,0xff315364,0xff0a1927,Shader.TileMode.CLAMP));c.drawRect(0,448,960,540,p);p.setShader(null);
   for(int i=0;i<150;i++){int ry=449+r.nextInt(91);float rx=x+(r.nextFloat()-.5f)*(ry-420)*1.6f;p.setColor(0x35ffddaa);c.drawRect(rx,ry,rx+r.nextInt(27),ry+1,p);}
  }
  p.setShader(new LinearGradient(0,0,960,0,new int[]{0x28020c13,0xc9061421,0xc9061421,0x28020c13},new float[]{0,.24f,.76f,1},Shader.TileMode.CLAMP));c.drawRect(0,0,960,540,p);p.setShader(null);c.restore();
 }
 public void setAlpha(int a){}
 public void setColorFilter(ColorFilter f){}
 public int getOpacity(){return PixelFormat.OPAQUE;}
}
