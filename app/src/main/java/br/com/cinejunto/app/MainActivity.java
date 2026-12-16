package br.com.cinejunto.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.view.View;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.FrameLayout;
import android.widget.Toast;

public final class MainActivity extends Activity {
 private static final String HOME="https://cinejunto-vm.vercel.app";
 private static final int CHOOSE=51;
 private FrameLayout root; private WebView web; private View fullscreen;
 private WebChromeClient.CustomViewCallback fullCallback;
 private ValueCallback<Uri[]> fileCallback;
 private boolean allowed(Uri uri){return uri!=null && "https".equals(uri.getScheme()) && "cinejunto-vm.vercel.app".equals(uri.getHost()) && uri.getPort()==-1;}
 @Override public void onCreate(Bundle state){
  super.onCreate(state); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
  root=new FrameLayout(this);root.setBackgroundColor(Color.rgb(17,16,26));setContentView(root);
  web=new WebView(this);web.setBackgroundColor(Color.rgb(17,16,26));root.addView(web,new FrameLayout.LayoutParams(-1,-1));
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setMediaPlaybackRequiresUserGesture(false);s.setAllowFileAccess(false);s.setAllowContentAccess(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSupportMultipleWindows(false);
  web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return r.isForMainFrame()&&!allowed(r.getUrl());}});
  web.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){
    if(fileCallback!=null)fileCallback.onReceiveValue(null);fileCallback=cb;
    try{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("video/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,CHOOSE);return true;}
    catch(Exception e){fileCallback.onReceiveValue(null);fileCallback=null;Toast.makeText(MainActivity.this,"Não foi possível abrir o seletor",Toast.LENGTH_SHORT).show();return true;}
   }
   @Override public void onShowCustomView(View view,CustomViewCallback callback){if(fullscreen!=null){callback.onCustomViewHidden();return;}fullscreen=view;fullCallback=callback;web.setVisibility(View.INVISIBLE);root.addView(view,new FrameLayout.LayoutParams(-1,-1));getWindow().getDecorView().setSystemUiVisibility(5894);}
   @Override public void onHideCustomView(){exitFullscreen();}
  });
  if(state==null){Uri u=getIntent().getData();web.loadUrl(allowed(u)?u.toString():HOME);}else if(web.restoreState(state)==null)web.loadUrl(HOME);
 }
 private void exitFullscreen(){if(fullscreen==null)return;root.removeView(fullscreen);fullscreen=null;web.setVisibility(View.VISIBLE);getWindow().getDecorView().setSystemUiVisibility(0);if(fullCallback!=null){fullCallback.onCustomViewHidden();fullCallback=null;}}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==CHOOSE&&fileCallback!=null){fileCallback.onReceiveValue(result==RESULT_OK&&data!=null&&data.getData()!=null?new Uri[]{data.getData()}:null);fileCallback=null;}}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);Uri u=intent.getData();if(allowed(u))web.loadUrl(u.toString());}
 @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);web.saveState(out);}
 @Override public void onBackPressed(){if(fullscreen!=null)exitFullscreen();else if(web.canGoBack())web.goBack();else super.onBackPressed();}
 @Override protected void onDestroy(){if(fileCallback!=null)fileCallback.onReceiveValue(null);if(web!=null){root.removeView(web);web.destroy();}super.onDestroy();}
}
