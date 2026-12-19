package br.com.cinejunto.app;

import android.app.Activity;
import android.Manifest;
import android.content.pm.PackageManager;
import android.app.AlertDialog;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.*;

public final class MainActivity extends Activity {
 private static final String HOME="https://cinejunto-vm.vercel.app";
 private static final int CHOOSE=51, MIC_PERMISSION=52, CAMERA_PERMISSION=53;
 private static final long MAX=10L*1024*1024*1024;
 private FrameLayout root; private LinearLayout body, toolbar; private TextView info; private WebView web; private View fullscreen;
 private WebChromeClient.CustomViewCallback fullCallback; private ValueCallback<Uri[]> fileCallback;
 private PermissionRequest pendingMediaRequest;
 private String pendingResource;
 private int pendingPermissionCode;
 private SharedPreferences prefs; private final AtomicBoolean importing=new AtomicBoolean(false), cancelled=new AtomicBoolean(false);
 private boolean allowed(Uri u){return u!=null&&"https".equals(u.getScheme())&&"cinejunto-vm.vercel.app".equals(u.getHost())&&u.getPort()==-1;}
 private boolean https(String s){try{Uri u=Uri.parse(s);return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443);}catch(Exception e){return false;}}
 private boolean webLink(String s){try{Uri u=Uri.parse(s);return ("http".equalsIgnoreCase(u.getScheme())||"https".equalsIgnoreCase(u.getScheme()))&&u.getHost()!=null&&u.getUserInfo()==null;}catch(Exception e){return false;}}
 private File dir(){File d=new File(getCacheDir(),"imports");d.mkdirs();return d;}
 private File prepared(){String n=prefs.getString("file","");if(n.isEmpty()||!n.matches("[a-zA-Z0-9._-]{1,180}"))return null;File f=new File(dir(),n);return f.isFile()?f:null;}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 private void updateInfo(){File f=prepared();String l=prefs.getString("link","");info.setText(f!=null?"Vídeo preparado • "+(f.length()/1024/1024)+" MB":!l.isEmpty()?"Link salvo • importar quando quiser":"Importar vídeo ou link");}
 private TextView label(String text,int color){TextView t=new TextView(this);t.setText(text);t.setTextColor(color);t.setTextSize(12);return t;}
 private Button button(String text){Button b=new Button(this);b.setText(text);b.setAllCaps(false);return b;}
 @Override public void onCreate(Bundle state){
  super.onCreate(state);prefs=getSharedPreferences("cine-import",MODE_PRIVATE);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
  root=new FrameLayout(this);root.setBackgroundColor(Color.rgb(17,16,26));setContentView(root);
  body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);root.addView(body,new FrameLayout.LayoutParams(-1,-1));
  toolbar=new LinearLayout(this);toolbar.setGravity(Gravity.CENTER_VERTICAL);toolbar.setPadding(12,0,8,0);toolbar.setBackgroundColor(Color.rgb(33,26,53));info=label("",0xffddd2ff);toolbar.addView(info,new LinearLayout.LayoutParams(0,-2,1));Button imports=button("Importar / link");toolbar.addView(imports);imports.setOnClickListener(x->menu());body.addView(toolbar,new LinearLayout.LayoutParams(-1,-2));updateInfo();
  web=new WebView(this);web.setBackgroundColor(Color.rgb(17,16,26));body.addView(web,new LinearLayout.LayoutParams(-1,0,1));
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setMediaPlaybackRequiresUserGesture(false);s.setAllowFileAccess(false);s.setAllowContentAccess(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSupportMultipleWindows(false);
  web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return r.isForMainFrame()&&!allowed(r.getUrl());}});
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onPermissionRequest(PermissionRequest request){
    runOnUiThread(()->{
     String[] resources=request.getResources();
     if(!allowed(request.getOrigin())||web==null||!allowed(Uri.parse(web.getUrl()==null?"":web.getUrl()))||resources.length!=1){request.deny();return;}
     String resource=resources[0]; String permission; int code;
     if(PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)){permission=Manifest.permission.RECORD_AUDIO;code=MIC_PERMISSION;}
     else if(PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)){permission=Manifest.permission.CAMERA;code=CAMERA_PERMISSION;}
     else{request.deny();return;}
     if(checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED){request.grant(new String[]{resource});return;}
     if(pendingMediaRequest!=null){request.deny();return;}
     pendingMediaRequest=request;pendingResource=resource;pendingPermissionCode=code;requestPermissions(new String[]{permission},code);
    });
   }
   @Override public void onPermissionRequestCanceled(PermissionRequest request){runOnUiThread(()->{if(pendingMediaRequest==request){pendingMediaRequest=null;pendingResource=null;pendingPermissionCode=0;}});}
   @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){
    if(fileCallback!=null)fileCallback.onReceiveValue(null);fileCallback=cb;
    if(prepared()!=null)new AlertDialog.Builder(MainActivity.this).setTitle("Enviar vídeo à sala").setItems(new String[]{"Usar vídeo importado","Escolher outro arquivo"},(d,i)->{if(i==0)deliver();else choose();}).setOnCancelListener(d->clearCallback()).show();else choose();return true;
   }
   @Override public void onShowCustomView(View view,CustomViewCallback cb){if(fullscreen!=null){cb.onCustomViewHidden();return;}fullscreen=view;fullCallback=cb;body.setVisibility(View.INVISIBLE);root.addView(view,new FrameLayout.LayoutParams(-1,-1));getWindow().getDecorView().setSystemUiVisibility(5894);}
   @Override public void onHideCustomView(){exitFullscreen();}
  });
  if(state==null){Uri u=getIntent().getData();web.loadUrl(allowed(u)?u.toString():HOME);handle(getIntent());}else if(web.restoreState(state)==null)web.loadUrl(HOME);
 }
 private void clearCallback(){if(fileCallback!=null){fileCallback.onReceiveValue(null);fileCallback=null;}}
 private void choose(){try{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("video/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,CHOOSE);}catch(Exception e){clearCallback();toast("Não foi possível abrir o seletor.");}}
 private void deliver(){File f=prepared();if(f==null){clearCallback();toast("O vídeo não está mais disponível. Importe novamente.");return;}if(fileCallback!=null){Uri u=Uri.parse("content://br.com.cinejunto.app.imports/"+f.getName());fileCallback.onReceiveValue(new Uri[]{u});fileCallback=null;}}
 private void menu(){
  if(importing.get()){new AlertDialog.Builder(this).setTitle("Preparação em andamento").setMessage("O vídeo está sendo copiado. Você pode continuar usando a sala.").setPositiveButton("Voltar",null).setNegativeButton("Cancelar importação",(d,w)->cancelled.set(true)).show();return;}
  new AlertDialog.Builder(this).setTitle("Importar vídeo").setItems(new String[]{"Colar / editar link","Copiar link salvo","Preparar link salvo para a sala","Como enviar o vídeo preparado","Limpar importação salva"},(d,i)->{
   String link=prefs.getString("link","");
   if(i==0)linkDialog(link);
   if(i==1){if(link.isEmpty())toast("Nenhum link salvo.");else{((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Link CineJunto",link));toast("Link copiado.");}}
   if(i==2){if(link.isEmpty())linkDialog("");else confirmLink(link);}
   if(i==3)new AlertDialog.Builder(this).setTitle("Enviar para a sala").setMessage("Entre como anfitrião em uma sala existente ou crie uma nova. Toque em Enviar filme e escolha Usar vídeo importado. Se ainda não preparou o link, faça isso primeiro.").setPositiveButton("OK",null).show();
   if(i==4)new AlertDialog.Builder(this).setMessage("Remover o link e a cópia temporária deste celular? Os vídeos já enviados à VM não serão apagados.").setPositiveButton("Limpar",(a,b)->{File f=prepared();if(f!=null)f.delete();prefs.edit().remove("link").remove("file").apply();updateInfo();}).setNegativeButton("Cancelar",null).show();
  }).show();
 }
 private void linkDialog(String value){EditText input=new EditText(this);input.setText(value);input.setHint("https://.../video.mp4");input.setSingleLine(true);input.setInputType( android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);new AlertDialog.Builder(this).setTitle("Link de vídeo").setView(input).setMessage("Link direto HTTPS para MP4 ou WebM, sem DRM. Pode salvar agora e preparar depois.").setPositiveButton("Salvar",(d,i)->saveLink(input.getText().toString().trim(),false)).setNeutralButton("Preparar agora",(d,i)->saveLink(input.getText().toString().trim(),true)).setNegativeButton("Cancelar",null).show();}
 private void saveLink(String value,boolean prepare){if(!webLink(value)){toast("Informe um link HTTP ou HTTPS válido.");return;}prefs.edit().putString("link",value).apply();updateInfo();if(prepare)confirmLink(value);else toast("Link salvo. Abra Importar / link quando quiser.");}
 private void confirmLink(String link){if(!https(link)){toast("O link foi salvo. Para enviar à sala, use um link HTTPS direto compatível.");return;}new AlertDialog.Builder(this).setTitle("Preparar vídeo do link?").setMessage("O vídeo será baixado para o celular e depois enviado à sua sala, sem reduzir a qualidade durante a importação. Use apenas links que você tem autorização para compartilhar. Até 10 GiB, conforme espaço disponível.").setPositiveButton("Preparar",(d,i)->importMedia(null,link)).setNegativeButton("Agora não",null).show();}
 private void handle(Intent i){
  if(i==null)return;String action=i.getAction();Uri u=i.getData();
  if(Intent.ACTION_SEND.equals(action)){u=i.getParcelableExtra(Intent.EXTRA_STREAM);if(u==null&&i.getClipData()!=null&&i.getClipData().getItemCount()>0)u=i.getClipData().getItemAt(0).getUri();if(u==null){CharSequence t=i.getCharSequenceExtra(Intent.EXTRA_TEXT);if(t!=null){Matcher m=Pattern.compile("https?://[^\\s<>]+").matcher(t);if(m.find()){saveLink(m.group(),false);menu();}else toast("Nenhum link HTTP ou HTTPS encontrado.");}return;}}
  if(u==null){CharSequence extra=i.getCharSequenceExtra(Intent.EXTRA_TEXT);if(extra!=null){Matcher m=Pattern.compile("https?://[^\\s<>]+").matcher(extra);if(m.find()){saveLink(m.group(),false);menu();}}return;}if(allowed(u))return;
  if(webLink(u.toString())){saveLink(u.toString(),false);menu();return;}
  if("content".equals(u.getScheme())||"file".equals(u.getScheme())){if("br.com.cinejunto.app.imports".equals(u.getAuthority())){toast("Este vídeo já pertence ao CineJunto.");return;}if("file".equals(u.getScheme())){try{String p=new File(u.getPath()).getCanonicalPath();if(!p.startsWith("/storage/emulated/")&&!p.startsWith("/storage/")&&!p.startsWith("/sdcard/")){toast("Arquivo fora do armazenamento compartilhado.");return;}}catch(Exception e){toast("Arquivo inválido.");return;}}final Uri source=u;new AlertDialog.Builder(this).setTitle("Importar vídeo recebido").setMessage("Criar uma cópia temporária para enviar à sala? Você pode entrar ou criar a sala depois.").setPositiveButton("Importar",(d,w)->importMedia(source,null)).setNegativeButton("Cancelar",null).show();}else toast("Formato de link não suportado.");
 }
 private static String filename(String name,String mime)throws IOException{
  String n=name==null?"video":name.replaceAll("[^a-zA-Z0-9._-]","_");if(n.length()>120)n=n.substring(n.length()-120);String lower=n.toLowerCase(Locale.ROOT);
  String type=mime==null?"":mime.split(";")[0].trim().toLowerCase(Locale.ROOT);
  if(type.equals("video/mp4")){if(!lower.endsWith(".mp4"))n+=".mp4";}
  else if(type.equals("video/webm")){if(!lower.endsWith(".webm"))n+=".webm";}
  else if((type.isEmpty()||type.equals("application/octet-stream")||type.equals("video/*"))&&(lower.endsWith(".mp4")||lower.endsWith(".webm"))){}
  else throw new IOException("Use um arquivo ou link direto MP4 ou WebM. HLS, DRM e páginas de vídeo não são suportados.");
  return UUID.randomUUID()+"_"+n;
 }
 private void importMedia(Uri uri,String link){if(!importing.compareAndSet(false,true)){toast("Já existe uma importação em andamento.");return;}cancelled.set(false);info.setText("Preparando vídeo…");
  new Thread(()->{File part=null;HttpURLConnection conn=null;try{
   InputStream in;String mime,name;long size=-1;
   if(uri!=null){mime=getContentResolver().getType(uri);name=uri.getLastPathSegment();try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE},null,null,null)){if(c!=null&&c.moveToFirst()){if(!c.isNull(0))name=c.getString(0);if(!c.isNull(1))size=c.getLong(1);}}catch(Exception ignored){}in=getContentResolver().openInputStream(uri);}
   else{String current=link;for(int hops=0;;hops++){if(hops>5||!https(current))throw new IOException("Redirecionamento HTTPS inválido.");URL url=new URL(current);for(InetAddress a:InetAddress.getAllByName(url.getHost()))if(a.isAnyLocalAddress()||a.isLoopbackAddress()||a.isLinkLocalAddress()||a.isSiteLocalAddress()||a.isMulticastAddress())throw new IOException("Endereço privado não permitido.");conn=(HttpURLConnection)url.openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(15000);conn.setReadTimeout(30000);conn.setRequestProperty("Accept","video/mp4, video/webm, application/octet-stream");int code=conn.getResponseCode();if(code>=300&&code<400){String loc=conn.getHeaderField("Location");if(loc==null)throw new IOException("Redirecionamento inválido.");current=new URL(url,loc).toString();conn.disconnect();conn=null;continue;}if(code!=200)throw new IOException("O servidor do vídeo respondeu "+code+".");break;}mime=conn.getContentType();name=Uri.parse(current).getLastPathSegment();size=conn.getContentLengthLong();in=conn.getInputStream();}
   try(InputStream input=in){if(input==null)throw new IOException("Não foi possível ler o vídeo.");String fn=filename(name,mime);if(size>MAX)throw new IOException("Vídeo maior que 10 GiB.");if(size>0&&dir().getUsableSpace()<size+64*1024*1024L)throw new IOException("Espaço insuficiente no celular.");part=new File(dir(),fn+".part");long total=0,last=0;byte[] buf=new byte[256*1024];
    try(OutputStream out=new FileOutputStream(part)){int count;while((count=input.read(buf))!=-1){if(cancelled.get())throw new IOException("Importação cancelada.");total+=count;if(total>MAX)throw new IOException("Limite de 10 GiB.");if(dir().getUsableSpace()<64*1024*1024L)throw new IOException("Espaço insuficiente no celular.");out.write(buf,0,count);if(System.currentTimeMillis()-last>700){last=System.currentTimeMillis();final String progress="Preparando "+(total/1024/1024)+" MB"+(size>0?" • "+Math.min(100,total*100/size)+"%":"");runOnUiThread(()->info.setText(progress));}}}
    if(total<=0||(size>=0&&size!=total))throw new IOException("Download incompleto.");File ready=new File(dir(),fn);if(!part.renameTo(ready))throw new IOException("Não foi possível salvar vídeo.");part=null;prefs.edit().putString("file",ready.getName()).apply();
   }
   runOnUiThread(()->{updateInfo();toast("Vídeo preparado. Na sua sala, toque em Enviar filme e escolha Usar vídeo importado.");});
  }catch(Exception e){final String msg=e.getMessage();runOnUiThread(()->{updateInfo();toast(msg==null?"Não foi possível importar.":msg);});}finally{if(part!=null)part.delete();if(conn!=null)conn.disconnect();importing.set(false);}
 }).start();}
 private void exitFullscreen(){if(fullscreen==null)return;root.removeView(fullscreen);fullscreen=null;body.setVisibility(View.VISIBLE);getWindow().getDecorView().setSystemUiVisibility(0);if(fullCallback!=null){fullCallback.onCustomViewHidden();fullCallback=null;}}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==CHOOSE&&fileCallback!=null){fileCallback.onReceiveValue(result==RESULT_OK&&data!=null&&data.getData()!=null?new Uri[]{data.getData()}:null);fileCallback=null;}}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);Uri u=i.getData();if(allowed(u))web.loadUrl(u.toString());else handle(i);}
 @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);web.saveState(out);}
 @Override public void onBackPressed(){if(fullscreen!=null)exitFullscreen();else if(web.canGoBack())web.goBack();else super.onBackPressed();}
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
  super.onRequestPermissionsResult(request,permissions,results);
  if(request==pendingPermissionCode&&pendingMediaRequest!=null){
   PermissionRequest p=pendingMediaRequest;String resource=pendingResource;
   pendingMediaRequest=null;pendingResource=null;pendingPermissionCode=0;
   if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED&&web!=null&&allowed(p.getOrigin())&&allowed(Uri.parse(web.getUrl()==null?"":web.getUrl())))p.grant(new String[]{resource});else p.deny();
  }
 }
 @Override protected void onResume(){super.onResume();if(web!=null)web.evaluateJavascript("if(window.cineCameraResume)window.cineCameraResume()",null);}
 @Override protected void onStop(){if(web!=null)web.evaluateJavascript("if(window.cineVoiceStop)window.cineVoiceStop();if(window.cineCameraStop)window.cineCameraStop()",null);super.onStop();}
 @Override protected void onDestroy(){if(pendingMediaRequest!=null){pendingMediaRequest.deny();pendingMediaRequest=null;pendingResource=null;pendingPermissionCode=0;}clearCallback();cancelled.set(true);if(web!=null){body.removeView(web);web.destroy();}super.onDestroy();}
}
