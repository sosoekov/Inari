package app.local.koshelek;
import android.content.*;
import android.net.Uri;
import android.database.*;
import android.os.ParcelFileDescriptor;
import java.io.*;
public class ApkProvider extends ContentProvider {
 static final Uri URI=Uri.parse("content://app.local.koshelek.update/Inari.apk");
 static File file(Context c){return new File(c.getCacheDir(),"Inari.apk");}
 public boolean onCreate(){return true;}
 public String getType(Uri u){return "application/vnd.android.package-archive";}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
  if(!URI.equals(u)||!"r".equals(mode))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(file(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Cursor query(Uri u,String[] p,String s,String[] args,String sort){
  if(!URI.equals(u))return null;
  if(p==null)p=new String[]{"_display_name","_size"};
  MatrixCursor c=new MatrixCursor(p);MatrixCursor.RowBuilder b=c.newRow();
  for(String col:p){
   if("_display_name".equals(col))b.add("Inari.apk");
   else if("_size".equals(col))b.add(file(getContext()).length());
   else b.add(null);
  }
  return c;
 }
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
