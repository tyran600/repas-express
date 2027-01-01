package fr.repas.express;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import org.json.JSONObject;
public class Main extends Activity {
  WebView w; String pending;
  @Override protected void onCreate(Bundle b){
    super.onCreate(b);
    w=new WebView(this); w.setBackgroundColor(0xff0b0b0e);
    WebSettings s=w.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setTextZoom(100);
    w.setWebViewClient(new WebViewClient(){ @Override public boolean shouldOverrideUrlLoading(WebView v,String u){ return true; }});
    w.addJavascriptInterface(new Api(),"RepasNative");
    setContentView(w); w.loadDataWithBaseURL("file:///android_asset/index.html",page(),"text/html","UTF-8",null);
  }
  void js(final String c){ runOnUiThread(new Runnable(){ public void run(){ w.evaluateJavascript(c,null); }}); }
  @Override public void onBackPressed(){
    w.evaluateJavascript("window.onBack&&onBack()",new ValueCallback<String>(){ public void onReceiveValue(String r){ if(!"true".equals(r)) finish(); }});
  }
  @Override protected void onActivityResult(int q,int r,Intent d){
    super.onActivityResult(q,r,d);
    Uri u=(r==RESULT_OK&&d!=null)?d.getData():null;
    if(q==1){ boolean ok=false;
      if(u!=null&&pending!=null) try(OutputStream o=getContentResolver().openOutputStream(u,"w")){ o.write(pending.getBytes("UTF-8")); ok=true; }catch(Exception e){}
      pending=null; js("onSaved("+ok+")"); }
    if(q==2&&u!=null){ String t="";
      try(InputStream i=getContentResolver().openInputStream(u)){ ByteArrayOutputStream o=new ByteArrayOutputStream(); byte[] k=new byte[8192]; int n; while((n=i.read(k))>0&&o.size()<5000000) o.write(k,0,n); t=o.toString("UTF-8"); }catch(Exception e){}
      js("onImport("+JSONObject.quote(t)+")"); }
  }
  /* Mises à jour : la page vient de GitHub, sa somme SHA-256 est vérifiée, et si une nouvelle page ne démarre pas
     l'appli revient toute seule à celle d'origine. */
  static final String BASE="https://raw.githubusercontent.com/tyran600/repas-express/main/";
  static final int ASSET_BUILD=3;
  android.content.SharedPreferences up(){ return getSharedPreferences("maj",0); }
  static byte[] all(InputStream i) throws IOException { try{ ByteArrayOutputStream o=new ByteArrayOutputStream(); byte[] k=new byte[16384]; int n; while((n=i.read(k))>0){ o.write(k,0,n); if(o.size()>8000000) throw new IOException(); } return o.toByteArray(); } finally { i.close(); } }
  static byte[] get(String f) throws IOException { HttpURLConnection h=(HttpURLConnection)new URL(BASE+f+"?t="+System.currentTimeMillis()).openConnection(); h.setConnectTimeout(15000); h.setReadTimeout(30000); try{ if(h.getResponseCode()!=200) throw new IOException(); return all(h.getInputStream()); } finally { h.disconnect(); } }
  static String sha(byte[] b) throws Exception { StringBuilder s=new StringBuilder(); for(byte x:MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x",x&255)); return s.toString(); }
  String page(){
    try{ int b=up().getInt("build",0); File f=new File(getFilesDir(),"page.html");
      if(b>ASSET_BUILD&&b!=up().getInt("bad",0)&&f.exists()){
        int tries=up().getInt("tries",0);
        if(tries>=2) up().edit().putInt("bad",b).putInt("tries",0).commit();
        else { up().edit().putInt("tries",tries+1).commit(); return new String(all(new FileInputStream(f)),"UTF-8"); }
      } }catch(Exception e){}
    try{ return new String(all(getAssets().open("index.html")),"UTF-8"); }catch(IOException e){ return ""; }
  }
  void check(int cur){ String r="error";
    try{ JSONObject v=new JSONObject(new String(get("version.json"),"UTF-8")); int b=v.getInt("build");
      int app=getPackageManager().getPackageInfo(getPackageName(),0).versionCode;
      if(v.optInt("android",0)>app) r="app";
      else if(b<=cur||b==up().getInt("bad",0)) r="none";
      else { byte[] p=get("index.html"); if(!sha(p).equals(v.getString("sha256"))) throw new IOException();
        File t=new File(getFilesDir(),"page.tmp"); try(FileOutputStream o=new FileOutputStream(t)){ o.write(p); o.getFD().sync(); }
        if(!t.renameTo(new File(getFilesDir(),"page.html"))) throw new IOException();
        up().edit().putInt("build",b).putInt("tries",0).commit(); r="ready"; }
    }catch(Exception e){}
    js("window.onUpdate&&onUpdate('"+r+"')");
  }
  class Api {
    @JavascriptInterface public void pageOk(int b){ up().edit().putInt("tries",0).apply(); }
    @JavascriptInterface public void checkUpdate(final int b){ new Thread(new Runnable(){ public void run(){ check(b); }}).start(); }
    @JavascriptInterface public void restart(){ runOnUiThread(new Runnable(){ public void run(){ recreate(); }}); }
    @JavascriptInterface public void openDownload(){ startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/tyran600/repas-express/raw/main/RepasExpress.apk"))); }
    @JavascriptInterface public String load(){ return getSharedPreferences("repas",0).getString("d",""); }
    @JavascriptInterface public void save(String j){ getSharedPreferences("repas",0).edit().putString("d",j).apply(); }
    @JavascriptInterface public void share(String t){ startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,t),"Envoyer la liste")); }
    @JavascriptInterface public void exportFile(String n,String j){ pending=j; startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE,n),1); }
    @JavascriptInterface public void importFile(){ startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),2); }
  }
}
