package fr.repas.express;
import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.Camera;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.List;
@SuppressWarnings("deprecation")
public class Scan extends Activity implements SurfaceHolder.Callback, Camera.PreviewCallback {
  Camera cam; SurfaceView sv; FrameLayout root; HandlerThread th; Handler work; final Handler ui=new Handler(Looper.getMainLooper()); Code code; String last; int same; volatile boolean done, ready; boolean qr, lit; int pw,ph;
  @Override protected void onCreate(Bundle b){
    super.onCreate(b); qr="pair".equals(getIntent().getStringExtra("mode")); code=new Code(qr); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    root=new FrameLayout(this); root.setBackgroundColor(0xff0b0b0e); sv=new SurfaceView(this); root.addView(sv,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
    final float d=getResources().getDisplayMetrics().density; final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4*d); p.setColor(0xffffc83d);
    View frame=new View(this){ @Override protected void onDraw(Canvas c){ float w=getWidth()*.84f,h=qr?w:w*.55f,x=(getWidth()-w)/2,y=(getHeight()-h)/2; c.drawRoundRect(x,y,x+w,y+h,18*d,18*d,p); } }; root.addView(frame);
    TextView t=new TextView(this); t.setText(qr?"Vise le code affiché sur le PC":"Vise le code-barres du produit"); t.setTextColor(-1); t.setTextSize(18); t.setGravity(Gravity.CENTER); t.setShadowLayer(8,0,0,0xff000000); FrameLayout.LayoutParams l=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP); l.topMargin=(int)(70*d); root.addView(t,l);
    LinearLayout bar=new LinearLayout(this); bar.setGravity(Gravity.CENTER);
    bar.addView(btn("Lampe",d,new View.OnClickListener(){ public void onClick(View v){ torch(); }})); bar.addView(btn("Fermer",d,new View.OnClickListener(){ public void onClick(View v){ finish(); }}));
    FrameLayout.LayoutParams m=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM); m.bottomMargin=(int)(36*d); root.addView(bar,m);
    setContentView(root); sv.getHolder().addCallback(this);
    if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.CAMERA},1);
  }
  TextView btn(String s,float d,View.OnClickListener c){ TextView b=new TextView(this); b.setText(s); b.setTextSize(17); b.setTextColor(0xff121014); b.setGravity(Gravity.CENTER); b.setPadding((int)(26*d),(int)(14*d),(int)(26*d),(int)(14*d));
    android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable(); g.setColor(0xfff5f4f0); g.setCornerRadius(14*d); b.setBackground(g); b.setOnClickListener(c); LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-2,-2); l.setMargins((int)(8*d),0,(int)(8*d),0); b.setLayoutParams(l); return b; }
  @Override public void onRequestPermissionsResult(int q,String[] p,int[] r){ if(r.length>0&&r[0]==PackageManager.PERMISSION_GRANTED) open(); else if(r.length>0){ Toast.makeText(this,"Autorise l'appareil photo pour scanner",Toast.LENGTH_LONG).show(); finish(); } }
  public void surfaceCreated(SurfaceHolder h){ ready=true; open(); }
  public void surfaceChanged(SurfaceHolder h,int f,int w,int g){}
  public void surfaceDestroyed(SurfaceHolder h){ ready=false; close(); }
  void open(){
    if(cam!=null||!ready||checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED) return;
    try{ int id=0; Camera.CameraInfo ci=new Camera.CameraInfo(); for(int i=0;i<Camera.getNumberOfCameras();i++){ Camera.getCameraInfo(i,ci); if(ci.facing==Camera.CameraInfo.CAMERA_FACING_BACK){ id=i; break; } } Camera.getCameraInfo(id,ci);
      cam=Camera.open(id); Camera.Parameters p=cam.getParameters(); Camera.Size best=null;
      for(Camera.Size s:p.getSupportedPreviewSizes()) if(s.width<=1280&&s.height<=960&&(best==null||s.width*s.height>best.width*best.height)) best=s;
      if(best!=null) p.setPreviewSize(best.width,best.height); p.setPreviewFormat(ImageFormat.NV21);
      List<String> fm=p.getSupportedFocusModes(); if(fm!=null) for(String m:new String[]{"continuous-picture","continuous-video","macro","auto"}) if(fm.contains(m)){ p.setFocusMode(m); break; }
      cam.setParameters(p); Camera.Size s=cam.getParameters().getPreviewSize(); pw=s.width; ph=s.height;
      int rot=getWindowManager().getDefaultDisplay().getRotation()*90; cam.setDisplayOrientation((ci.orientation-rot+360)%360);
      int W=root.getWidth(),H=root.getHeight(); float k=Math.max((float)W/ph,(float)H/pw); sv.setLayoutParams(new FrameLayout.LayoutParams(Math.round(ph*k),Math.round(pw*k),Gravity.CENTER)); // remplit l'écran sans déformer
      th=new HandlerThread("scan"); th.start(); work=new Handler(th.getLooper());
      cam.setPreviewDisplay(sv.getHolder()); cam.startPreview(); cam.setOneShotPreviewCallback(this);
    }catch(Exception e){ close(); Toast.makeText(this,"Appareil photo indisponible",Toast.LENGTH_LONG).show(); finish(); }
  }
  void close(){ if(cam!=null){ try{ cam.setOneShotPreviewCallback(null); cam.stopPreview(); }catch(Exception e){} cam.release(); cam=null; } if(th!=null){ th.quit(); th=null; work=null; } }
  void torch(){ try{ Camera.Parameters p=cam.getParameters(); lit=!lit; p.setFlashMode(lit?"torch":"off"); cam.setParameters(p); }catch(Exception e){} }
  public void onPreviewFrame(final byte[] y,Camera c){ if(done||work==null) return; final int w=pw,h=ph; work.post(new Runnable(){ public void run(){ final String t=code.read(y,w,h); ui.post(new Runnable(){ public void run(){ got(t); }}); }}); }
  void got(String t){ if(done) return; if(t!=null){ same=t.equals(last)?same+1:1; last=t; // deux lectures identiques pour éviter une erreur
      if(qr||same>=2){ done=true; try{ root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); }catch(Exception e){} setResult(RESULT_OK,new Intent().putExtra("code",t)); finish(); return; } }
    if(cam!=null) try{ cam.setOneShotPreviewCallback(this); }catch(Exception e){} }
}
