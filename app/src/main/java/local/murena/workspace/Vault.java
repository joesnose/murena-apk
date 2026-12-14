package local.murena.workspace;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
class Vault {
 static javax.crypto.SecretKey key() throws Exception {
 KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
 if(!ks.containsAlias("murena-sync")){KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder("murena-sync",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());g.generateKey();}
 return (javax.crypto.SecretKey)ks.getKey("murena-sync",null);
 }
 static void save(Context c,String password)throws Exception{Cipher x=Cipher.getInstance("AES/GCM/NoPadding");x.init(Cipher.ENCRYPT_MODE,key());c.getSharedPreferences("sync",0).edit().putString("secret",Base64.encodeToString(x.doFinal(password.getBytes("UTF-8")),2)).putString("iv",Base64.encodeToString(x.getIV(),2)).commit();}
 static String read(Context c)throws Exception{SharedPreferences p=c.getSharedPreferences("sync",0);Cipher x=Cipher.getInstance("AES/GCM/NoPadding");x.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(p.getString("iv",""),2)));return new String(x.doFinal(Base64.decode(p.getString("secret",""),2)),"UTF-8");}
}
