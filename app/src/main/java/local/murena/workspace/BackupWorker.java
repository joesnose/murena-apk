package local.murena.workspace;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.provider.ContactsContract;
import androidx.work.*;
import okhttp3.*;
import okio.*;
import java.io.*;
import java.util.concurrent.TimeUnit;
public class BackupWorker extends Worker {
 final Context c; final SharedPreferences p; final OkHttpClient http=new OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).callTimeout(5,TimeUnit.MINUTES).build();String auth; HttpUrl root;
 public BackupWorker(Context c,WorkerParameters w){super(c,w);this.c=c;p=c.getSharedPreferences("sync",0);}
 void status(String s){p.edit().putString("status",s).apply();}
 int request(HttpUrl url,String method,RequestBody body,boolean createOnly)throws IOException{Request.Builder b=new Request.Builder().url(url).header("Authorization",auth).method(method,body);if(createOnly)b.header("If-None-Match","*");try(Response r=http.newCall(b.build()).execute()){return r.code();}}
 HttpUrl child(HttpUrl parent,String name){return parent.newBuilder().addPathSegment(name).build();}
 void folder(HttpUrl u)throws IOException{int n=request(u,"MKCOL",null,false);if(n!=201&&n!=405)throw new IOException("Folder "+u.pathSegments().get(u.pathSegments().size()-1)+" HTTP "+n+(n==409?" (check WebDAV user ID)":""));}
 public Result doWork(){status("Backup running: connecting to Murena");try{String user=p.getString("user",""),uid=p.getString("uid","");if(user.isEmpty())return Result.failure();auth=Credentials.basic(user,Vault.read(c));if(uid.isEmpty()){root=HttpUrl.get("https://murena.io/remote.php/webdav/").newBuilder().addPathSegment("Murena Companion Backup").build();}else{root=HttpUrl.get("https://murena.io/remote.php/dav/files/").newBuilder().addPathSegment(uid).addPathSegment("Murena Companion Backup").build();}folder(root);status("Connected to Murena; checking files");int count=0;
 if(p.getBoolean("photos",true))count+=media(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,"Photos");
 if(p.getBoolean("videos",true))count+=media(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,"Videos");
 if(p.getBoolean("contacts",false))count+=contacts();
 status("Last backup: "+new java.util.Date()+" — "+count+" new items");return Result.success();
 }catch(Exception e){status("Backup incomplete: "+e.getClass().getSimpleName()+" "+(e instanceof IOException?e.getMessage():"Check credentials and permissions"));return Result.retry();}}
 int media(Uri collection,String name)throws Exception{HttpUrl dest=child(root,name);folder(dest);int count=0;String[] columns={"_id","_display_name","_size","date_modified"};try(Cursor cur=c.getContentResolver().query(collection,columns,null,null,"_id ASC")){if(cur==null)throw new IOException("Media unavailable");while(cur.moveToNext()){if(isStopped())throw new IOException("Stopped");long id=cur.getLong(0),size=cur.getLong(2),modified=cur.getLong(3);String filename=cur.getString(1);if(filename==null||size<=0)continue;Uri uri=ContentUris.withAppendedId(collection,id);String key=root.toString()+"/"+name+"/"+id+"-"+modified+"-"+size;if(p.getBoolean(key,false))continue;HttpUrl target=child(dest,id+"-"+modified+"-"+filename);RequestBody body=new RequestBody(){public MediaType contentType(){return MediaType.parse("application/octet-stream");}public long contentLength(){return size;}public void writeTo(BufferedSink sink)throws IOException{try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Cannot open media");try(Source src=Okio.source(in)){sink.writeAll(src);}}}};status("Uploading "+name+": "+filename);int n=request(target,"PUT",body,true);if(n==412){continue;}if(n<200||n>=300)throw new IOException("Upload HTTP "+n);p.edit().putBoolean(key,true).apply();count++;}}return count;}
 int contacts()throws Exception{HttpUrl dest=child(root,"Contacts");folder(dest);ByteArrayOutputStream out=new ByteArrayOutputStream();try(Cursor cur=c.getContentResolver().query(ContactsContract.Contacts.CONTENT_URI,new String[]{ContactsContract.Contacts.LOOKUP_KEY},null,null,null)){if(cur==null)throw new IOException("Contacts unavailable");while(cur.moveToNext()){String key=cur.getString(0);Uri uri=Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_VCARD_URI,Uri.encode(key));try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)continue;byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);out.write('\n');}}}byte[] data=out.toByteArray();if(data.length==0)return 0;String hash=okio.ByteString.of(data).sha256().hex();String key=root.toString()+"/contacts/"+hash;if(p.getBoolean(key,false))return 0;int n=request(child(dest,"contacts-"+hash+".vcf"),"PUT",RequestBody.create(data,MediaType.parse("text/vcard")),true);if(n==412)return 0;if(n<200||n>=300)throw new IOException("Contacts HTTP "+n);p.edit().putBoolean(key,true).apply();return 1;}
}
