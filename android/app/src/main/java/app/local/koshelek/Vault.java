package app.local.koshelek;
import android.security.keystore.*;
import android.util.AtomicFile;
import java.io.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.util.Arrays;
import org.json.*;
class Vault {
 AtomicFile file;
 Key key;
 Vault(File dir){file=new AtomicFile(new File(dir,"budget.bin"));}
 JSONArray open() throws Exception {
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");
  ks.load(null);
  key=ks.getKey("budget1",null);
  if(!file.getBaseFile().exists() && !new File(file.getBaseFile()+".bak").exists()){
   if(key==null){
    KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
    g.init(new KeyGenParameterSpec.Builder("budget1",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build());
    key=g.generateKey();
   }
   return new JSONArray();
  }
  byte[] b=file.readFully();
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
  c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Arrays.copyOf(b,12)));
  return new JSONArray(new String(c.doFinal(b,12,b.length-12),"UTF-8"));
 }
 void save(JSONArray data)throws Exception {
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
  c.init(Cipher.ENCRYPT_MODE,key);
  byte[] b=c.doFinal(data.toString().getBytes("UTF-8"));
  if(c.getIV().length!=12)throw new IOException();
  FileOutputStream out=file.startWrite();
  try{out.write(c.getIV());out.write(b);file.finishWrite(out);}
  catch(Exception e){file.failWrite(out);throw e;}
 }
}
