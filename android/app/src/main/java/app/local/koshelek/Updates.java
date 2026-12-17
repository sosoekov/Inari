package app.local.koshelek;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.Arrays;
import java.io.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import java.security.MessageDigest;
import org.json.*;

final class Updates {
 static final String BASE="https://github.com/sosoekov/Inari/releases/";
 static final String API="https://api.github.com/repos/sosoekov/Inari/releases/latest";
 static final AtomicBoolean busy=new AtomicBoolean();
 static SharedPreferences prefs(Main a){return a.getSharedPreferences("updates",0);}
 static void auto(Main a){
  if(prefs(a).getBoolean("auto",false)&&System.currentTimeMillis()-prefs(a).getLong("checked",0)>86400000L)check(a,false);
 }
 static void menu(Main a,LinearLayout p){
  String version="";
  try{version=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;}catch(Exception ignored){}
  a.label(p,"Inari "+version+" · Обновления",18,a.ink).setTypeface(a.subheading);
  Switch sw=new Switch(a);sw.setTypeface(a.regular);sw.setText("Проверять при запуске раз в сутки");sw.setTextColor(a.ink);
  sw.setChecked(prefs(a).getBoolean("auto",false));p.addView(sw);
  sw.setOnCheckedChangeListener((v,on)->prefs(a).edit().putBoolean("auto",on).apply());
  a.label(p,"Проверка обращается к GitHub. Данные бюджета остаются на телефоне.",14,a.grey);
  a.button(a.box(p,false,0,0),"Проверить обновления",a.white,a.accent,()->check(a,true));
  a.button(a.box(p,false,0,0),"История версий",a.accent,a.white,()->{
   try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(BASE)));}catch(Exception e){say(a,"Нет браузера");}
  });
 }
 static void say(Main a,String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
 static boolean alive(Main a){return !a.isFinishing()&&!a.isDestroyed();}
 static byte[] read(String url,int limit)throws Exception{
  for(int n=0;n<5;n++){
   URL u=new URL(url);
   if(!"https".equals(u.getProtocol())||!Arrays.asList("api.github.com","github.com","release-assets.githubusercontent.com","objects.githubusercontent.com","raw.githubusercontent.com").contains(u.getHost()))throw new IOException();
   HttpsURLConnection c=(HttpsURLConnection)u.openConnection();
   try{
    c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(20000);
    c.setUseCaches(false);c.setRequestProperty("User-Agent","Inari-Android");
    int status=c.getResponseCode();
    if(status>=300&&status<400){url=new URL(u,c.getHeaderField("Location")).toString();continue;}
    if(status!=200)throw new IOException();
    try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
     byte[] b=new byte[8192];int k;
     while((k=in.read(b))!=-1){if(out.size()+k>limit)throw new IOException();out.write(b,0,k);}
     return out.toByteArray();
    }
   }finally{c.disconnect();}
  }
  throw new IOException();
 }
 static boolean newer(String tag,String current)throws IOException{
  if(!tag.matches("v[0-9]{1,6}([.][0-9]{1,6}){1,2}"))throw new IOException();
  String[] x=tag.substring(1).split("[.]"),y=current.split("[.]");
  for(int i=0;i<3;i++){
   int d=(i<x.length?Integer.parseInt(x[i]):0)-(i<y.length?Integer.parseInt(y[i]):0);
   if(d!=0)return d>0;
  }
  return false;
 }
 static void check(Main a,boolean manual){
  if(!busy.compareAndSet(false,true)){if(manual)say(a,"Проверка или загрузка уже идёт");return;}
  if(manual)say(a,"Проверяем GitHub…");
  new Thread(()->{
   try{
    JSONObject j=new JSONObject(new String(read(API,512000),"UTF-8"));
    String tag=j.getString("tag_name");
    boolean update=newer(tag,a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName);
    JSONArray assets=j.getJSONArray("assets");String digest="";
    for(int i=0;i<assets.length();i++){
     JSONObject asset=assets.getJSONObject(i);
     if("Inari.apk".equals(asset.optString("name")))digest=asset.optString("digest");
    }
    boolean fromRepo=digest.isEmpty();
    if(fromRepo){for(String line:j.optString("body","").split("\n"))if(line.trim().matches("sha256:[a-f0-9]{64}"))digest=line.trim();}
    if(update&&!digest.matches("sha256:[a-f0-9]{64}"))throw new IOException();
    final String hash=digest; final boolean raw=fromRepo;
    prefs(a).edit().putLong("checked",System.currentTimeMillis()).apply();
    a.runOnUiThread(()->{
     if(!alive(a)||!manual&&!prefs(a).getBoolean("auto",false))return;
     if(!update){if(manual)say(a,"Установлена актуальная версия");return;}
     String notes=j.optString("body","");
     new AlertDialog.Builder(a).setTitle("Доступна Inari "+tag).setMessage(notes.substring(0,Math.min(1500,notes.length())))
      .setPositiveButton("Обновить",(d,i)->begin(a,tag,hash,raw)).setNegativeButton("Позже",null).show();
    });
   }catch(Exception e){if(manual)a.runOnUiThread(()->say(a,"Не удалось проверить релиз GitHub. Попробуйте позже."));}
   finally{busy.set(false);}
  }).start();
 }
 static void begin(Main a,String tag,String hash,boolean raw){
  if(!a.getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(a).setTitle("Разрешение Android").setMessage("Разрешите установку из Inari. После возврата нажмите «Проверить обновления» ещё раз.")
    .setPositiveButton("Настройки",(d,i)->{
     try{a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())));}catch(Exception e){say(a,"Откройте настройки установки приложений Android");}
    }).setNegativeButton("Отмена",null).show();return;
  }
  if(!busy.compareAndSet(false,true))return;
  say(a,"Загружаем и проверяем APK…");
  new Thread(()->{
   File tmp=new File(a.getCacheDir(),"update-tmp.apk");
   try{
    byte[] b=read(raw?"https://raw.githubusercontent.com/sosoekov/Inari/"+tag+"/Inari.apk":BASE+"download/"+tag+"/Inari.apk",8388608);
    StringBuilder actual=new StringBuilder("sha256:");
    for(byte x:MessageDigest.getInstance("SHA-256").digest(b))actual.append(String.format(java.util.Locale.US,"%02x",x&255));
    if(!hash.equals(actual.toString()))throw new IOException();
    try(FileOutputStream out=new FileOutputStream(tmp)){out.write(b);}
    PackageManager pm=a.getPackageManager();
    PackageInfo old=pm.getPackageInfo(a.getPackageName(),PackageManager.GET_SIGNATURES);
    PackageInfo apk=pm.getPackageArchiveInfo(tmp.getAbsolutePath(),PackageManager.GET_SIGNATURES);
    if(apk==null||!old.packageName.equals(apk.packageName)||apk.versionCode<=old.versionCode||
       !tag.equals("v"+apk.versionName)||old.signatures==null||old.signatures.length!=1||
       !Arrays.equals(old.signatures,apk.signatures)||!tmp.renameTo(ApkProvider.file(a)))throw new IOException();
    a.runOnUiThread(()->{
     if(!alive(a))return;
     try{a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(ApkProvider.URI,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}
     catch(Exception e){say(a,"Не удалось открыть установщик Android");}
    });
   }catch(Exception e){a.runOnUiThread(()->say(a,"Загрузка или проверка APK не удалась. Установка отменена."));}
   finally{tmp.delete();busy.set(false);}
  }).start();
 }
}
