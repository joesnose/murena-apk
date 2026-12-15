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
 EditText user,uid,password; CheckBox photos,videos,contacts,wifi; TextView status,folders; SharedPreferences p;
 void button(LinearLayout l,String title,Runnable r){Button b=new Button(this);b.setText(title);b.setOnClickListener(v->r.run());b.setAllCaps(false);b.setTextColor(android.graphics.Color.WHITE);b.setBackground(shape(0xff087f8c,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,8,0,8);l.addView(b,lp);}
 android.graphics.drawable.GradientDrawable shape(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(radius*getResources().getDisplayMetrics().density);return d;}
 void heading(LinearLayout l,String t){TextView v=new TextView(this);v.setText(t);v.setTextSize(18);v.setTextColor(0xff087f8c);v.setPadding(0,24,0,8);l.addView(v);}
 EditText field(LinearLayout l,String hint,String value){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setText(value);l.addView(e);return e;}
 CheckBox check(LinearLayout l,String title,String key,boolean def){CheckBox b=new CheckBox(this);b.setText(title);b.setChecked(p.getBoolean(key,def));l.addView(b);return b;}
 public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("sync",0);ScrollView sc=new ScrollView(this);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(0xfff4f8f9);l.setPadding(32,32,32,32);sc.addView(l);setContentView(sc);
 TextView title=new TextView(this);title.setText("Murena Companion");title.setTextSize(30);title.setTextColor(0xff123b45);l.addView(title);heading(l,"Account");
 user=field(l,"Murena login",p.getString("user",""));uid=field(l,"WebDAV user ID (optional)",p.getString("uid",""));password=field(l,"App password (blank to retain)","");password.setInputType(129);
 heading(l,"Automatic backup");photos=check(l,"Back up photos","photos",true);videos=check(l,"Back up videos","videos",true);contacts=check(l,"Back up contacts (VCF snapshot)","contacts",false);wifi=check(l,"Wi-Fi / unmetered only","wifi",true);
 heading(l,"Selected folders");folders=new TextView(this);l.addView(folders);showFolders();button(l,"Add folder",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,77);});button(l,"Remove selected folder",()->{String[] a=trees().toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Remove folder from backup").setItems(a,(d,n)->{java.util.Set<String> t=trees();t.remove(a[n]);p.edit().putStringSet("trees",t).apply();showFolders();}).show();});heading(l,"Backup controls");button(l,"Save and enable automatic backup",()->save(false));button(l,"Back up now",()->save(true));button(l,"Stop automatic backup",()->{WorkManager.getInstance(this).cancelUniqueWork("murena-periodic");WorkManager.getInstance(this).cancelUniqueWork("murena-now");p.edit().putString("status","Backup stopped").apply();refresh();});
 button(l,"Open Murena Workspace",()->startActivity(new Intent(this,MainActivity.class)));
 button(l,"Set up two-way contacts and calendar (DAVx5)",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.davx5.com/tested-with/nextcloud"))));
 heading(l,"Sync status");status=new TextView(this);status.setPadding(20,20,20,20);status.setBackground(shape(0xffe0eff1,12));l.addView(status);refresh();}
 java.util.Set<String> trees(){return new java.util.HashSet<>(p.getStringSet("trees",java.util.Collections.emptySet()));}
 void showFolders(){folders.setText(trees().isEmpty()?"No extra folders selected":android.text.TextUtils.join("\n",trees()));}
 protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==77&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri u=data.getData();try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);java.util.Set<String> t=trees();t.add(u.toString());p.edit().putStringSet("trees",t).apply();showFolders();}catch(Exception e){Toast.makeText(this,"Folder permission unavailable",0).show();}}}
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
