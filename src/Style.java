package sa.sakina.home;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
public class Style extends Drawable {
 Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 Path path=new Path();
 Shader bg;
 Bitmap backdrop;
 boolean dirty=true, cachedDim;
 final Paint filter=new Paint(Paint.FILTER_BITMAP_FLAG);
 boolean dim;
 int tint=0xff103a40;
 protected void onBoundsChange(Rect r){
  float w=r.width(), h=r.height();
  if(w<=0||h<=0)return;
  dirty=true;
  bg=new LinearGradient(0,0,w,h,new int[]{tint,0xff0a2132,0xff071320},null,Shader.TileMode.CLAMP);
  path.reset();
  for(int side=0;side<2;side++){
   float x=side*w,y=h*(side==0?.79f:.09f);
   for(int n=1;n<=4;n++)for(int j=0;j<16;j++){
    double angle=j*Math.PI/8;
    float a=h*.056f*n;
    for(int k=0;k<5;k++){
     double t=angle+(k==1?-.19635:k==3?.19635:0);
     float d=k==0||k==4?a*.60f:k==2?a:a*.78f;
     float u=x+d*(float)Math.cos(t),v=y+d*(float)Math.sin(t);
     if(k==0)path.moveTo(u,v);else path.lineTo(u,v);
    }
   }
  }
 }
 final java.util.Map<View,Drawable> panels=new java.util.LinkedHashMap<>();
 void layout(FrameLayout root){
  for(java.util.Map.Entry<View,Drawable> e:panels.entrySet()){
   View v=e.getKey(); Rect bounds=new Rect();
   if(v.isShown()&&v.getWidth()>0){
    v.getDrawingRect(bounds);root.offsetDescendantRectToMyCoords(v,bounds);
   }
   if(!bounds.equals(e.getValue().getBounds())){
    e.getValue().setBounds(bounds);dirty=true;invalidateSelf();
   }
  }
 }
 public void draw(Canvas target){
  Rect bounds=getBounds();
  if(bounds.isEmpty())return;
  // Cache only the static artwork, bounded to about 2 MiB at 16:9.
  float factor=Math.min(1f,960f/Math.max(bounds.width(),bounds.height()));
  int w=Math.max(1,Math.round(bounds.width()*factor));
  int h=Math.max(1,Math.round(bounds.height()*factor));
  if(backdrop==null||backdrop.getWidth()!=w||backdrop.getHeight()!=h){
   backdrop=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
   backdrop.setHasAlpha(false);
   dirty=true;
  }
  if(dirty||cachedDim!=dim){
   Canvas layer=new Canvas(backdrop);
   layer.scale(w/(float)bounds.width(),h/(float)bounds.height());
   render(layer);
   cachedDim=dim;
   dirty=false;
  }
  target.drawBitmap(backdrop,null,bounds,filter);
 }
 private void render(Canvas c){
  p.setColor(0xffffffff);p.setStyle(Paint.Style.FILL);p.setShader(bg);c.drawRect(0,0,getBounds().width(),getBounds().height(),p);
  p.setShader(null);p.setColor(0x30f9dca0);p.setStrokeWidth(1.3f);p.setStyle(Paint.Style.STROKE);c.drawPath(path,p);if(dim)c.drawColor(0x38071320);
  for(Drawable shape:panels.values())if(!shape.getBounds().isEmpty())shape.draw(c);
 }
 public int getOpacity(){return PixelFormat.OPAQUE;}
 public void setAlpha(int a){}
 public void setColorFilter(ColorFilter f){}
 static GradientDrawable shape(float d,int start,int end,int line,int weight){
  GradientDrawable g=start==end?new GradientDrawable():new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});
  if(start==end)g.setColor(start);
  g.setCornerRadius(14*d);g.setStroke(Math.max(1,Math.round(weight*d)),line);return g;
 }
}