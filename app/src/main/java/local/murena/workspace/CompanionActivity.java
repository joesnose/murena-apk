package local.murena.workspace;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.*;
import androidx.work.*;
import java.util.concurrent.TimeUnit;
public class CompanionActivity extends Activity {
 EditText user,uid,password; CheckBox photos,videos,contacts,wifi; TextView status; SharedPreferences p;
 void button(LinearLayout l,String title,Runnable r){Button b=new Button(this);b.setText(title);b.setOnClickListener(v->r.run());l.addView(b);}
 EditText field(LinearLayout l,String hint,String value){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setText(value);l.addView(e);return e;}
 CheckBox check(LinearLayout l,String title,String key,boolean def){CheckBox b=new CheckBox(this);b.setText(title);b.setChecked(p.getBoolean(key,def));l.addView(b);return b;}
 public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("sync",0);ScrollView sc=new ScrollView(this);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(32,32,32,32);sc.addView(l);setContentView(sc);
 TextView title=new TextView(this);title.setText("Murena Companion");title.setTextSize(26);l.addView(title);
 user=field(l,"Murena login",p.getString("user",""));uid=field(l,"WebDAV user ID (optional)",p.getString("uid",""));password=field(l,"App password (blank to retain)","");password.setInputType(129);
 photos=check(l,"Back up photos","photos",true);videos=check(l,"Back up videos","videos",true);contacts=check(l,"Back up contacts as VCF (not two-way)","contacts",false);wifi=check(l,"Wi-Fi / unmetered only","wifi",true);
 button(l,"Save and enable automatic backup",()->save(false));button(l,"Back up now",()->save(true));button(l,"Stop automatic backup",()->{WorkManager.getInstance(this).cancelUniqueWork("murena-periodic");WorkManager.getInstance(this).cancelUniqueWork("murena-now");p.edit().putString("status","Backup stopped").apply();refresh();});
 button(l,"Open Murena Workspace",()->startActivity(new Intent(this,MainActivity.class)));
 button(l,"Set up two-way contacts and calendar (DAVx5)",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.davx5.com/tested-with/nextcloud"))));
 status=new TextView(this);l.addView(status);refresh();}
 final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper()); final Runnable poll=new Runnable(){public void run(){refresh();handler.postDelayed(this,1000);}};
 void refresh(){if(status!=null)status.setText(p.getString("status","Not backed up yet"));}
 protected void onResume(){super.onResume();handler.removeCallbacks(poll);handler.post(poll);}
 void save(boolean now){if(user.getText().toString().trim().isEmpty()){Toast.makeText(this,"Enter Murena login",0).show();return;}try{if(password.length()>0){Vault.save(this,password.getText().toString());password.setText("");}else Vault.read(this);}catch(Exception e){Toast.makeText(this,"Enter an app password",0).show();return;}
 p.edit().putString("user",user.getText().toString().trim()).putString("uid",uid.getText().toString().trim()).putBoolean("photos",photos.isChecked()).putBoolean("videos",videos.isChecked()).putBoolean("contacts",contacts.isChecked()).putBoolean("wifi",wifi.isChecked()).apply();
 java.util.ArrayList<String> perms=new java.util.ArrayList<>();if(Build.VERSION.SDK_INT>=33){if(photos.isChecked())perms.add("android.permission.READ_MEDIA_IMAGES");if(videos.isChecked())perms.add("android.permission.READ_MEDIA_VIDEO");}else if(photos.isChecked()||videos.isChecked())perms.add("android.permission.READ_EXTERNAL_STORAGE");if(contacts.isChecked())perms.add("android.permission.READ_CONTACTS");perms.removeIf(x->checkSelfPermission(x)==PackageManager.PERMISSION_GRANTED);if(!perms.isEmpty()){pendingNow=now;requestPermissions(perms.toArray(new String[0]),9);}else schedule(now);}
 protected void onPause(){handler.removeCallbacks(poll);super.onPause();}
 boolean pendingNow;
 public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==9){for(int x:g)if(x!=PackageManager.PERMISSION_GRANTED){Toast.makeText(this,"Grant selected backup permissions",0).show();return;}schedule(pendingNow);}}
 void schedule(boolean now){Constraints c=new Constraints.Builder().setRequiredNetworkType(wifi.isChecked()?NetworkType.UNMETERED:NetworkType.CONNECTED).build();WorkManager w=WorkManager.getInstance(this);w.enqueueUniquePeriodicWork("murena-periodic",ExistingPeriodicWorkPolicy.UPDATE,new PeriodicWorkRequest.Builder(BackupWorker.class,1,TimeUnit.HOURS).setConstraints(c).build());p.edit().putString("status","Backup scheduled; waiting for Android").apply();if(now)w.enqueueUniqueWork("murena-now",ExistingWorkPolicy.REPLACE,new OneTimeWorkRequest.Builder(BackupWorker.class).setConstraints(c).setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST).build());refresh();}
}
