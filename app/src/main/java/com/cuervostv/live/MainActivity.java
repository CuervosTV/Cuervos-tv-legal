package com.cuervostv.live;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import com.pedro.common.ConnectChecker;
import com.pedro.library.rtmp.RtmpCamera2;
import com.pedro.library.view.OpenGlView;
import com.pedro.encoder.input.gl.render.filters.object.ImageObjectFilterRender;
import java.util.Locale;

public class MainActivity extends Activity implements ConnectChecker, SurfaceHolder.Callback {
 private RtmpCamera2 camera;
 private OpenGlView preview;
 private ImageObjectFilterRender overlay;
 private TextView status, score, clock;
 private Button live, mic;
 private final Handler handler = new Handler(Looper.getMainLooper());
 private static final String FB_SERVER="rtmps://live-api-s.facebook.com:443/rtmp/";
 private String home="LOCAL", away="VISITA", endpoint="", streamServer=FB_SERVER;
 private long lastBitrateUpdate=0;
 private static final String[] DESIGNS={"Rojo Cuervos","Azul deportivo","Verde cancha","Cuervos Original (doble fila)","Estadio Pro","Minimal HD","Nocturno Gold"};
 private static final String[] LOGO_FILES={"liga.png","local.png","visitante.png"};
 private final Bitmap[] logos=new Bitmap[3];
 private int a=0,b=0, style=0, quality=1;
 private long elapsed=0, startedAt=0;
 private boolean ticking=false, surface=false, active=false, muted=false, stopping=false, connecting=false;
 private int lastSecond=-1;
 private final Runnable ticker=new Runnable(){ public void run(){if(ticking){int s=seconds(); if(s!=lastSecond){lastSecond=s; refresh();}} handler.postDelayed(this,200);}};
 private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setGravity(Gravity.CENTER);return t;}
 private Button button(String s,Runnable action){Button v=new Button(this);v.setText(s);v.setAllCaps(false);v.setOnClickListener(w->action.run());return v;}
 private LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER);return r;}
 private void add(LinearLayout r,View v){r.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 @Override public void onCreate(Bundle s){super.onCreate(s);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);restoreMatch();loadLogos();fullScreen();
 LinearLayout root=row();root.setBackgroundColor(0xff101010);setContentView(root);
 LinearLayout left=new LinearLayout(this);left.setOrientation(1);root.addView(left,new LinearLayout.LayoutParams(0,-1,2));
 status=text("CUERVOS TV  •  Cámara pendiente",14);left.addView(status);
 preview=new OpenGlView(this);left.addView(preview,new LinearLayout.LayoutParams(-1,0,1));camera=new RtmpCamera2(preview,this);preview.getHolder().addCallback(this);
 LinearLayout lr=row();left.addView(lr);add(lr,button("Cambiar cámara",()->{if(camera.isOnPreview()||camera.isStreaming()){try{camera.switchCamera();}catch(Exception e){say("No se pudo cambiar de cámara");}}}));mic=button("Micrófono ON",()->{muted=!muted;applyMute();});add(lr,mic);live=button("Transmitir",()->{if(camera.isStreaming()||connecting)stop("Transmisión finalizada");else confirmStart();});add(lr,live);
 ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(8),dp(4),dp(8),dp(4));scroll.addView(panel);
 panel.addView(text("CONTROL DEL PARTIDO",16));score=text("",22);panel.addView(score);clock=text("",19);panel.addView(clock);
 LinearLayout r=row();panel.addView(r);add(r,button("Local +",()->{a=Math.min(99,a+1);refresh();saveMatch();}));add(r,button("Visita +",()->{b=Math.min(99,b+1);refresh();saveMatch();}));
 r=row();panel.addView(r);add(r,button("Local −",()->{a=Math.max(0,a-1);refresh();saveMatch();}));add(r,button("Visita −",()->{b=Math.max(0,b-1);refresh();saveMatch();}));
 r=row();panel.addView(r);add(r,button("Iniciar / pausa",()->{if(ticking){elapsed+=SystemClock.elapsedRealtime()-startedAt;ticking=false;}else{startedAt=SystemClock.elapsedRealtime();ticking=true;}refresh();saveMatch();}));add(r,button("Reiniciar",()->new AlertDialog.Builder(this).setMessage("¿Reiniciar marcador y reloj?").setNegativeButton("Cancelar",null).setPositiveButton("Reiniciar",(d,w)->{a=b=0;elapsed=0;ticking=false;refresh();saveMatch();}).show()));
 panel.addView(button("Equipos y diseño",this::teamsDialog));panel.addView(button("Escudos y logotipo",this::logosDialog));panel.addView(button("Servidor y calidad",this::serverDialog));
 panel.addView(button("Privacidad",()->open("privacidad.html")));panel.addView(button("Eliminación de datos",()->open("eliminacion.html")));
 refresh();handler.post(ticker);askPermissions();}
 private void fullScreen(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);}
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)fullScreen();}
 private void restoreMatch(){android.content.SharedPreferences p=getSharedPreferences("match",MODE_PRIVATE);home=team(p.getString("home","LOCAL"),"LOCAL");away=team(p.getString("away","VISITA"),"VISITA");a=Math.max(0,Math.min(99,p.getInt("homeScore",0)));b=Math.max(0,Math.min(99,p.getInt("awayScore",0)));style=Math.max(0,Math.min(DESIGNS.length-1,p.getInt("style",0)));elapsed=Math.max(0L,p.getLong("elapsed",0L));ticking=false;quality=Math.max(0,Math.min(2,getSharedPreferences("settings",MODE_PRIVATE).getInt("quality",1)));}
 private void saveMatch(){getSharedPreferences("match",MODE_PRIVATE).edit().putString("home",home).putString("away",away).putInt("homeScore",a).putInt("awayScore",b).putInt("style",style).putLong("elapsed",elapsed+(ticking?SystemClock.elapsedRealtime()-startedAt:0L)).apply();}
 private void open(String page){startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://cuervostv.github.io/Cuervos-tv-legal/"+page)));}
 private void say(String s){status.setText("CUERVOS TV  •  "+s);}
 private boolean permitted(){return checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;}
 private void askPermissions(){if(!permitted())requestPermissions(new String[]{Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO},10);}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(permitted())startPreview();else say("Autoriza cámara y micrófono en Ajustes");}
 @Override protected void onResume(){super.onResume();active=true;startPreview();}
 @Override protected void onPause(){active=false;saveMatch();stop("Cámara pausada");if(camera!=null&&camera.isOnPreview())camera.stopPreview();overlay=null;super.onPause();}
 @Override protected void onDestroy(){handler.removeCallbacks(ticker);super.onDestroy();}
 @Override public void surfaceCreated(SurfaceHolder h){surface=true;startPreview();}
 @Override public void surfaceChanged(SurfaceHolder h,int f,int w,int z){startPreview();}
 @Override public void surfaceDestroyed(SurfaceHolder h){surface=false;stop("Vista cerrada");if(camera!=null&&camera.isOnPreview())camera.stopPreview();overlay=null;}
 private void startPreview(){if(camera==null||!surface||!active||!permitted()||camera.isOnPreview()||camera.isStreaming())return;try{camera.startPreview();attachOverlay();say("Vista previa");}catch(Exception e){say("Cámara no disponible");}}
 private int seconds(){return (int)((elapsed+(ticking?SystemClock.elapsedRealtime()-startedAt:0))/1000);}
 private String time(){int s=seconds();return String.format(Locale.US,"%02d:%02d",s/60,s%60);}
 private void refresh(){score.setText(home+"  "+a+" : "+b+"  "+away);clock.setText(time());if(overlay!=null)updateOverlay();}
 private void attachOverlay(){overlay=new ImageObjectFilterRender();updateOverlay();camera.getGlInterface().setFilter(overlay);}
 private void updateOverlay(){
  Bitmap img=renderScore(style,home,away);
  overlay.setImage(img);
  float w=style==3?25f:style==6?42f:style==5?46f:65f;
  overlay.setScale(w,w*16f/9f*img.getHeight()/img.getWidth());
  overlay.setPosition(2f,3f);
 }
 private void rect(Canvas c,Paint p,float l,float t,float r,float b,int color){p.setColor(color);c.drawRect(l,t,r,b,p);}
 private void round(Canvas c,Paint p,float l,float t,float r,float b,float radius,int color){p.setColor(color);c.drawRoundRect(l,t,r,b,radius,radius,p);}
 private void word(Canvas c,Paint p,String value,float x,float y,float size,float width,int color,boolean bold){
  p.setColor(color);p.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);
  float measured=p.measureText(value);if(measured>width)p.setTextSize(size*width/measured);
  Paint.FontMetrics m=p.getFontMetrics();c.drawText(value,x,y-(m.ascent+m.descent)/2,p);
 }
 private void logo(Canvas c,Paint p,Bitmap b,float l,float t,float r,float bottom){
  if(b==null)return;float scale=Math.min((r-l)/b.getWidth(),(bottom-t)/b.getHeight());float w=b.getWidth()*scale,h=b.getHeight()*scale,x=(l+r-w)/2,y=(t+bottom-h)/2;
  p.setColor(Color.WHITE);c.drawBitmap(b,null,new RectF(x,y,x+w,y+h),p);
 }
 private Bitmap renderScore(int design,String h,String v){
  boolean original=design==3;int w=960,ht=original?450:design==6?180:120;
  Bitmap img=Bitmap.createBitmap(w,ht,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(img);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  int white=Color.WHITE,black=Color.BLACK,light=0xffeeeeee;String scoreText=a+"  –  "+b;
  if(original){
   c.drawColor(black);
   rect(c,p,0,0,380,225,0xffff4145);rect(c,p,0,225,380,450,light);
   if(logos[0]!=null)logo(c,p,logos[0],20,15,360,210);else{word(c,p,"CUERVOS",190,85,65,350,white,true);word(c,p,"TV",190,160,78,350,white,true);}
   word(c,p,time(),190,337,108,355,black,false);
   if(logos[1]!=null)logo(c,p,logos[1],400,15,635,210);else word(c,p,h,517,112,42,230,white,true);
   if(logos[2]!=null)logo(c,p,logos[2],400,240,635,435);else word(c,p,v,517,337,42,230,white,true);
   rect(c,p,655,0,960,450,light);
   rect(c,p,655,0,680,112.5f,white);rect(c,p,655,112.5f,680,225,Color.RED);
   rect(c,p,655,225,680,337.5f,white);rect(c,p,655,337.5f,680,450,white);
   rect(c,p,692,223,948,227,black);word(c,p,String.valueOf(a),820,112,175,260,black,true);word(c,p,String.valueOf(b),820,337,175,260,black,true);
  }else if(design<=2){
   int accent=design==0?0xffc91e35:design==1?0xff174b99:0xff146b48;
   round(c,p,0,0,960,120,14,0xee111111);round(c,p,0,0,960,28,10,accent);
   word(c,p,"CUERVOS TV  •  "+time(),480,14,21,520,white,true);
   logo(c,p,logos[0],12,2,42,26);logo(c,p,logos[1],16,38,86,110);logo(c,p,logos[2],874,38,944,110);
   word(c,p,h,205,76,34,232,white,true);word(c,p,v,755,76,34,232,white,true);word(c,p,scoreText,480,77,48,250,white,true);
  }else if(design==4){
   round(c,p,0,0,960,120,12,0xff102744);rect(c,p,0,0,960,8,0xff00d2ff);
   rect(c,p,340,8,620,84,0xfff4f7fa);rect(c,p,340,84,620,120,0xff00d2ff);
   logo(c,p,logos[1],12,25,85,106);logo(c,p,logos[2],875,25,948,106);
   word(c,p,h,215,62,40,235,white,true);word(c,p,v,745,62,40,235,white,true);word(c,p,scoreText,480,47,55,260,black,true);word(c,p,time(),480,101,27,270,black,true);
  }else if(design==5){
   round(c,p,0,15,960,105,18,0xeef5f5f5);round(c,p,337,15,623,105,18,0xff101820);
   logo(c,p,logos[1],10,24,80,96);logo(c,p,logos[2],880,24,950,96);
   word(c,p,h,210,60,40,240,black,true);word(c,p,v,750,60,40,240,black,true);
   word(c,p,scoreText,480,47,48,265,white,true);word(c,p,time(),480,83,23,250,0xffc9d2da,false);
  }else{
   round(c,p,0,0,960,180,15,0xf5101010);rect(c,p,0,0,960,6,0xffd6af55);rect(c,p,0,174,960,180,0xffd6af55);
   logo(c,p,logos[0],12,10,100,50);word(c,p,"CUERVOS TV  •  "+time(),480,33,30,700,0xffe6c56f,true);
   rect(c,p,340,59,620,165,0xff222222);logo(c,p,logos[1],15,70,108,162);logo(c,p,logos[2],852,70,945,162);
   word(c,p,h,220,112,38,210,white,true);word(c,p,v,740,112,38,210,white,true);word(c,p,scoreText,480,112,70,270,0xffe6c56f,true);
  }
  return img;
 }
 private void loadLogos(){for(int i=0;i<logos.length;i++){java.io.File f=new java.io.File(getFilesDir(),LOGO_FILES[i]);if(f.isFile())logos[i]=BitmapFactory.decodeFile(f.getAbsolutePath());}}
 private void logosDialog(){
  if(camera.isStreaming()||connecting){say("Selecciona los escudos antes de transmitir");return;}
  LinearLayout l=dialogBox();String[] labels={"Logo de la liga","Escudo local","Escudo visitante"};
  for(int i=0;i<3;i++){final int n=i;l.addView(button(labels[i]+(logos[i]!=null?" ✓":""),()->{Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("image/*");try{startActivityForResult(intent,80+n);}catch(Exception e){say("No se pudo abrir el selector");}}));}
  new AlertDialog.Builder(this).setTitle("Escudos y logotipo").setView(l).setNegativeButton("Cerrar",null).setNeutralButton("Quitar todos",(d,w)->{for(int i=0;i<logos.length;i++){deleteFile(LOGO_FILES[i]);logos[i]=null;}refresh();say("Escudos eliminados");}).show();
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);int n=request-80;
  if(n<0||n>=3||result!=RESULT_OK||data==null||data.getData()==null)return;
  Uri uri=data.getData();
  try{
   BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
   try(java.io.InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}
   if(opt.outWidth<=0||opt.outHeight<=0)throw new java.io.IOException("Invalid image");
   opt.inJustDecodeBounds=false;opt.inSampleSize=1;
   while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>512)opt.inSampleSize*=2;
   Bitmap b;try(java.io.InputStream in=getContentResolver().openInputStream(uri)){b=BitmapFactory.decodeStream(in,null,opt);}
   if(b==null)throw new java.io.IOException("Invalid image");
   java.io.File temp=new java.io.File(getFilesDir(),LOGO_FILES[n]+".tmp");
   try(java.io.FileOutputStream out=new java.io.FileOutputStream(temp)){if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new java.io.IOException("Save failed");}
   if(!temp.renameTo(new java.io.File(getFilesDir(),LOGO_FILES[n])))throw new java.io.IOException("Rename failed");
   logos[n]=b;refresh();say("Logotipo actualizado");
  }catch(Exception e){say("No se pudo cargar la imagen");}
 }
 private EditText field(String value,String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);e.setHint(hint);return e;}
 private LinearLayout dialogBox(){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(20),dp(8),dp(20),dp(8));return box;}
 private Spinner choices(String[] items,int selected){Spinner s=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,items);s.setAdapter(adapter);s.setSelection(selected);return s;}
 private String team(String s,String fallback){s=s.trim();if(s.isEmpty())return fallback;return s.substring(0,Math.min(12,s.length())).toUpperCase(Locale.ROOT);}
 private void teamsDialog(){
  LinearLayout l=dialogBox();EditText h=field(home,"Equipo local"),v=field(away,"Equipo visitante");
  Spinner theme=choices(DESIGNS,style);ImageView sample=new ImageView(this);sample.setScaleType(ImageView.ScaleType.FIT_CENTER);sample.setAdjustViewBounds(true);
  l.addView(h);l.addView(v);l.addView(theme);l.addView(sample,new LinearLayout.LayoutParams(-1,dp(135)));
  theme.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
   @Override public void onItemSelected(android.widget.AdapterView<?> parent,View view,int position,long id){sample.setImageBitmap(renderScore(position,team(h.getText().toString(),"LOCAL"),team(v.getText().toString(),"VISITA")));}
   @Override public void onNothingSelected(android.widget.AdapterView<?> parent){}
  });
  ScrollView scroll=new ScrollView(this);scroll.addView(l);
  new AlertDialog.Builder(this).setTitle("Equipos y diseño del marcador").setView(scroll).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{home=team(h.getText().toString(),"LOCAL");away=team(v.getText().toString(),"VISITA");style=theme.getSelectedItemPosition();refresh();saveMatch();}).show();
 }
 private String facebookServer(String raw){
  try{
   java.net.URI u=new java.net.URI(raw.trim());
   String h=u.getHost();
   if(!"rtmps".equalsIgnoreCase(u.getScheme())||h==null||u.getRawUserInfo()!=null||u.getRawQuery()!=null||u.getRawFragment()!=null)return null;
   h=h.toLowerCase(Locale.ROOT);
   if(!h.equals("live-api-s.facebook.com")&&!h.equals("rtmp-api.facebook.com"))return null;
   if(u.getPort()!=-1&&u.getPort()!=443)return null;
   if(!"/rtmp".equals(u.getRawPath())&&!"/rtmp/".equals(u.getRawPath()))return null;
   return "rtmps://"+h+":443/rtmp/";
  }catch(java.net.URISyntaxException e){return null;}
 }
 private void serverDialog(){
  if(camera.isStreaming()||connecting){say("Detén la transmisión para cambiar calidad");return;}
  LinearLayout l=dialogBox();
  EditText server=field(streamServer,"Servidor RTMPS de Facebook");
  server.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
  EditText key=field("",endpoint.isEmpty()?"Clave de transmisión":"Nueva clave (opcional)");
  key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  if(Build.VERSION.SDK_INT>=26){key.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);}
  Spinner q=choices(new String[]{"480p • 1.2 Mbps","720p • 2.5 Mbps","1080p • 4 Mbps"},quality);
  l.addView(text("Facebook Live · servidor",14));l.addView(server);l.addView(text("Clave privada de transmisión",14));l.addView(key);l.addView(q);
  ScrollView scroll=new ScrollView(this);scroll.addView(l);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Facebook Live")
   .setMessage("Usa una cuenta autorizada. La clave permanece solo en memoria; no se guarda ni se muestra de nuevo.")
   .setView(scroll).setNegativeButton("Cancelar",null)
   .setNeutralButton("Borrar clave",(dialog,w)->{endpoint="";say("Clave eliminada");})
   .setPositiveButton("Guardar",null).create();
  d.setOnShowListener(dialog->{
   if(d.getWindow()!=null)d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
   d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
    String host=facebookServer(server.getText().toString());
    if(host==null){server.setError("Usa una dirección RTMPS válida de Facebook");return;}
    String secret=key.getText().toString().trim();
    if(secret.isEmpty()){
     if(endpoint.isEmpty()||!host.equals(streamServer)){key.setError("Introduce la clave de esta transmisión");return;}
    }else{
     if(!secret.matches("[A-Za-z0-9_-]{1,512}")){key.setError("Introduce solo la clave, sin URL ni espacios");return;}
     endpoint=host+secret;
    }
    streamServer=host;quality=q.getSelectedItemPosition();
    getSharedPreferences("settings",MODE_PRIVATE).edit().putInt("quality",quality).apply();
    key.setText("");say("Facebook configurado");d.dismiss();
   });
  });
  d.show();
 }
 private void confirmStart(){if(!permitted()){askPermissions();return;}if(!surface||!camera.isOnPreview()){say("Activa la vista previa primero");return;}if(endpoint.isEmpty()){serverDialog();return;}new AlertDialog.Builder(this).setTitle("Iniciar transmisión").setMessage("Confirma que tienes permiso para grabar y transmitir este evento, y que tu cuenta cumple las reglas de la plataforma. No muestres información privada.").setNegativeButton("Cancelar",null).setPositiveButton("Transmitir",(d,w)->start()).show();}
 private void start(){if(connecting||camera.isStreaming())return;connecting=true;lastBitrateUpdate=0;live.setText("Cancelar conexión");try{int[] widths={854,1280,1920},heights={480,720,1080},bits={1200000,2500000,4000000};overlay=null;if(camera.isOnPreview())camera.stopPreview();if(!camera.prepareVideo(widths[quality],heights[quality],30,bits[quality],0)||!camera.prepareAudio()){connecting=false;live.setText("Transmitir");startPreview();say("Calidad no compatible; prueba 480p");return;}camera.startStream(endpoint);attachOverlay();applyMute();say("Conectando…");}catch(Exception e){stop("No se pudo iniciar");startPreview();}}
 private void applyMute(){if(camera!=null){if(muted)camera.disableAudio();else camera.enableAudio();}if(mic!=null)mic.setText(muted?"Micrófono OFF":"Micrófono ON");}
 private void stop(String message){if(camera==null||stopping)return;stopping=true;connecting=false;try{if(camera.isStreaming())camera.stopStream();}catch(Exception ignored){}finally{stopping=false;}if(live!=null)live.setText("Transmitir");if(status!=null)say(message);}
 @Override public void onConnectionStarted(String url){runOnUiThread(()->say("Conectando…"));}
 @Override public void onConnectionSuccess(){runOnUiThread(()->{if(camera.isStreaming()){connecting=false;live.setText("Detener");say("Servidor conectado • verifica la vista en Facebook");}});}
 @Override public void onConnectionFailed(String reason){runOnUiThread(()->{stop("Conexión fallida; revisa servidor y red");if(active&&surface&&!camera.isOnPreview()){startPreview();say("Conexión fallida; revisa servidor y red");}});}
 @Override public void onNewBitrate(long bitrate){runOnUiThread(()->{long now=SystemClock.elapsedRealtime();if(active&&!connecting&&camera.isStreaming()&&now-lastBitrateUpdate>=1000){lastBitrateUpdate=now;say(String.format(Locale.US,"Servidor conectado • %.2f Mbps",Math.max(0,bitrate)/1000000.0));}});}
 @Override public void onDisconnect(){runOnUiThread(()->{if(!camera.isStreaming()){connecting=false;live.setText("Transmitir");say("Desconectado");}});}
 @Override public void onAuthError(){runOnUiThread(()->stop("Autorización rechazada"));}
 @Override public void onAuthSuccess(){}
}
