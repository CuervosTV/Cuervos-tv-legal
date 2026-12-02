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
 @Override public void onCreate(Bundle s){super.onCreate(s);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);restoreMatch();fullScreen();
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
 panel.addView(button("Equipos y diseño",this::teamsDialog));panel.addView(button("Servidor y calidad",this::serverDialog));
 panel.addView(button("Privacidad",()->open("privacidad.html")));panel.addView(button("Eliminación de datos",()->open("eliminacion.html")));
 refresh();handler.post(ticker);askPermissions();}
 private void fullScreen(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);}
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)fullScreen();}
 private void restoreMatch(){android.content.SharedPreferences p=getSharedPreferences("match",MODE_PRIVATE);home=team(p.getString("home","LOCAL"),"LOCAL");away=team(p.getString("away","VISITA"),"VISITA");a=Math.max(0,Math.min(99,p.getInt("homeScore",0)));b=Math.max(0,Math.min(99,p.getInt("awayScore",0)));style=Math.max(0,Math.min(2,p.getInt("style",0)));elapsed=Math.max(0L,p.getLong("elapsed",0L));ticking=false;quality=Math.max(0,Math.min(2,getSharedPreferences("settings",MODE_PRIVATE).getInt("quality",1)));}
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
 private void refresh(){score.setText(home+"  "+a+" : "+b+"  "+away);clock.setText(time());if(overlay!=null)overlay.setImage(makeOverlay());}
 private void attachOverlay(){overlay=new ImageObjectFilterRender();overlay.setImage(makeOverlay());overlay.setScale(65f,14f);overlay.setPosition(2f,3f);camera.getGlInterface().setFilter(overlay);}
 private Bitmap makeOverlay(){Bitmap img=Bitmap.createBitmap(900,110,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(img);Paint p=new Paint(3);int accent=style==0?0xffc91e35:style==1?0xff174b99:0xff146b48;p.setColor(0xee111111);c.drawRoundRect(0,0,900,110,14,14,p);p.setColor(accent);c.drawRoundRect(0,0,900,26,10,10,p);p.setColor(Color.WHITE);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(20);c.drawText("CUERVOS TV  •  "+time(),450,20,p);p.setTextSize(31);c.drawText(home,170,78,p);c.drawText(away,730,78,p);p.setTextSize(43);c.drawText(a+"  –  "+b,450,83,p);return img;}
 private EditText field(String value,String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);e.setHint(hint);return e;}
 private LinearLayout dialogBox(){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(20),dp(8),dp(20),dp(8));return box;}
 private Spinner choices(String[] items,int selected){Spinner s=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,items);s.setAdapter(adapter);s.setSelection(selected);return s;}
 private String team(String s,String fallback){s=s.trim();if(s.isEmpty())return fallback;return s.substring(0,Math.min(12,s.length())).toUpperCase(Locale.ROOT);}
 private void teamsDialog(){LinearLayout l=dialogBox();EditText h=field(home,"Equipo local"),v=field(away,"Equipo visitante");Spinner theme=choices(new String[]{"Rojo Cuervos","Azul deportivo","Verde cancha"},style);l.addView(h);l.addView(v);l.addView(theme);new AlertDialog.Builder(this).setTitle("Equipos y marcador").setView(l).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{home=team(h.getText().toString(),"LOCAL");away=team(v.getText().toString(),"VISITA");style=theme.getSelectedItemPosition();refresh();saveMatch();}).show();}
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
