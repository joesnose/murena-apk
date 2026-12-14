package local.murena.workspace;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.content.Intent;
import android.net.Uri;
import android.app.DownloadManager;
import android.os.Environment;
public class MainActivity extends Activity {
 private WebView web;
 private ValueCallback<Uri[]> picker;
 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  web = new WebView(this); setContentView(web);
  web.setFitsSystemWindows(true);
  WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(false); s.setAllowContentAccess(true); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  CookieManager.getInstance().setAcceptCookie(true);
  web.setWebViewClient(new WebViewClient(){ @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r){ Uri u=r.getUrl(); if("https".equals(u.getScheme())) return false; if("mailto".equals(u.getScheme()) || "tel".equals(u.getScheme())) {try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception ignored){}} return true; }});
  web.setWebChromeClient(new WebChromeClient(){ @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p){ if(picker!=null)picker.onReceiveValue(null); picker=cb; try{startActivityForResult(p.createIntent(),42);return true;}catch(Exception e){picker=null;cb.onReceiveValue(null);return true;} }});
  web.setDownloadListener((url,ua,disposition,mime,length)->{ try{if(!"https".equals(Uri.parse(url).getScheme()))return; DownloadManager.Request r=new DownloadManager.Request(Uri.parse(url)); String cookies=CookieManager.getInstance().getCookie(url); if(cookies!=null)r.addRequestHeader("Cookie",cookies);r.addRequestHeader("User-Agent",ua);r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,URLUtil.guessFileName(url,disposition,mime));((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(r);}catch(Exception e){android.widget.Toast.makeText(this,"Download unavailable",0).show();}});
  if(state==null || web.restoreState(state)==null)web.loadUrl("https://murena.io/apps/murena-dashboard/");
 }
 @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==42&&picker!=null){picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));picker=null;}}
 @Override protected void onSaveInstanceState(Bundle b){web.saveState(b);super.onSaveInstanceState(b);}
 @Override protected void onPause(){CookieManager.getInstance().flush();super.onPause();}
 @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
}
