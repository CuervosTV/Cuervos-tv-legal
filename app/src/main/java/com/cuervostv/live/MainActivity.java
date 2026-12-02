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
 private Button live, mic, periodQuick, zoomReset, drawerHandle;
 private DrawerRoot drawerRoot;
 private LinearLayout controlDrawer;
 private PopupWindow drawerPopup;
 private TextView liveBadge;
 private boolean drawerOpen=false;
 private int drawerWidth=0;
 private String eventTitle="",eventSubtitle="";
 private int eventColor=0xffc91e35;
 private long eventStarted=0,eventUntil=0,advertUntil=0;
 private boolean autoGoal=true,pinchGesture=false;
 private String lastBitrateText="";
 private float previewTouchX,previewTouchY;
 private final Handler handler = new Handler(Looper.getMainLooper());
 private static final String FB_SERVER="rtmps://live-api-s.facebook.com:443/rtmp/";
 private String home="LOCAL", away="VISITA", endpoint="", streamServer=FB_SERVER;
 private long lastBitrateUpdate=0;
 private static final String[] DESIGNS={"Rojo Cuervos","Azul deportivo","Verde cancha","Cuervos Original (doble fila)","Estadio Pro","Minimal HD","Nocturno Gold","Arena Neon","Liga Elite","Clásico vertical","Panorámico TV","Copa Diamante"};
 private static final String[] PERIODS={"1T","MT","2T","FT","TE1","TE2","PEN"};
 private static final String[] COLOR_NAMES={"Rojo","Azul","Verde","Amarillo","Blanco","Negro","Morado","Naranja","Turquesa"};
 private static final int[] COLORS={0xffe53935,0xff2563eb,0xff16a34a,0xfffacc15,0xfff5f5f5,0xff202124,0xff9333ea,0xfff97316,0xff06b6d4};
 private int period=0,homeColor=0,awayColor=4,position=0,scalePercent=100;
 private boolean visibleScore=true,showPeriod=true,showSponsor=false;
 private String sponsor="";
 private float zoomLevel=1f;
 private static final String[] LOGO_FILES={"liga.png","local.png","visitante.png","patrocinador.png"};
 private final Bitmap[] logos=new Bitmap[LOGO_FILES.length];
 private int a=0,b=0, style=0, quality=1;
 private long elapsed=0, startedAt=0;
 private boolean ticking=false, surface=false, active=false, muted=false, stopping=false, connecting=false;
 private int lastSecond=-1;
 private final Runnable ticker=new Runnable(){ public void run(){
  long now=SystemClock.elapsedRealtime();
  boolean graphic=eventUntil>0||advertUntil>0;
  if(eventUntil>0&&now>=eventUntil){eventUntil=0;eventTitle="";eventSubtitle="";}
  if(advertUntil>0&&now>=advertUntil)advertUntil=0;
  int second=seconds();
  if(graphic||(ticking&&second!=lastSecond)){lastSecond=second;refresh();}
  handler.postDelayed(this,graphic?160:250);
 }};
 private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setGravity(Gravity.CENTER);return t;}
 private Button button(String s,Runnable action){
  Button v=new Button(this);v.setText(s);v.setAllCaps(false);v.setTextSize(13);v.setTextColor(Color.WHITE);v.setMinHeight(dp(38));v.setMinimumHeight(dp(38));v.setMinWidth(0);v.setMinimumWidth(0);v.setPadding(dp(5),dp(5),dp(5),dp(5));
  android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xff263142);bg.setCornerRadius(dp(8));
  v.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),bg,null));
  v.setOnClickListener(w->action.run());return v;
 }
 private void buttonColor(Button v,int color){
  android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(color);bg.setCornerRadius(dp(8));
  v.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),bg,null));
 }
 private Button actionButton(String label,Runnable action,int color){Button v=button(label,action);buttonColor(v,color);return v;}
 private void stack(LinearLayout parent,View v){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(2),0,dp(2));parent.addView(v,lp);}
 private LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER);return r;}
 private void add(LinearLayout r,View v){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),dp(2),dp(2),dp(2));r.addView(v,lp);}
 @Override public void onCreate(Bundle s){super.onCreate(s);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);restoreMatch();loadLogos();fullScreen();
 drawerRoot=new DrawerRoot();drawerRoot.setBackgroundColor(0xff0d1118);setContentView(drawerRoot);
 preview=new OpenGlView(this);preview.setZOrderOnTop(false);preview.setZOrderMediaOverlay(false);drawerRoot.addView(preview,new FrameLayout.LayoutParams(-1,-1));camera=new RtmpCamera2(preview,this);preview.getHolder().addCallback(this);
 preview.setOnTouchListener((view,event)->{
  int action=event.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){pinchGesture=false;previewTouchX=event.getX();previewTouchY=event.getY();return true;}
  if(action==MotionEvent.ACTION_POINTER_DOWN)pinchGesture=true;
  if(camera==null||(!camera.isOnPreview()&&!camera.isStreaming()))return true;
  if(event.getPointerCount()>1&&action==MotionEvent.ACTION_MOVE){try{camera.setZoom(event);updateZoomLabel();}catch(Exception ignored){}}
  if(action==MotionEvent.ACTION_UP&&!pinchGesture&&Math.abs(event.getX()-previewTouchX)<dp(15)&&Math.abs(event.getY()-previewTouchY)<dp(15)){try{camera.tapToFocus(view,event);}catch(Exception ignored){}}
  return true;
 });
 liveBadge=text("",11);liveBadge.setPadding(dp(9),dp(5),dp(9),dp(5));liveBadge.setBackgroundColor(0xe8a51d32);liveBadge.setVisibility(View.GONE);liveBadge.setOnClickListener(v->setDrawerOpen(true));
 FrameLayout.LayoutParams badgeParams=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT);badgeParams.setMargins(0,dp(10),dp(10),0);drawerRoot.addView(liveBadge,badgeParams);
 drawerHandle=button("‹",()->setDrawerOpen(true));drawerHandle.setTextSize(22);drawerHandle.setContentDescription("Abrir controles");buttonColor(drawerHandle,0x99263142);
 FrameLayout.LayoutParams handleParams=new FrameLayout.LayoutParams(dp(34),dp(64),Gravity.RIGHT|Gravity.CENTER_VERTICAL);handleParams.rightMargin=dp(3);drawerRoot.addView(drawerHandle,handleParams);
 controlDrawer=new DrawerPanel();controlDrawer.setOrientation(1);controlDrawer.setBackgroundColor(0xff0d1118);controlDrawer.setPadding(dp(8),dp(5),dp(8),dp(5));controlDrawer.setClickable(true);
 drawerPopup=new PopupWindow(controlDrawer,dp(300),-1,true);drawerPopup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xff0d1118));drawerPopup.setTouchable(true);drawerPopup.setOutsideTouchable(true);drawerPopup.setAnimationStyle(0);drawerPopup.setElevation(dp(12));drawerPopup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
 drawerPopup.setOnDismissListener(()->{drawerOpen=false;drawerHandle.setVisibility(View.VISIBLE);updateLiveBadge();});
 LinearLayout header=row();controlDrawer.addView(header);TextView title=text("CUERVOS TV · CONTROLES",12);title.setTextColor(0xff9caec6);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));Button close=button("›",()->setDrawerOpen(false));close.setTextSize(20);close.setContentDescription("Ocultar controles");header.addView(close,new LinearLayout.LayoutParams(dp(44),dp(38)));
 status=text("CUERVOS TV  •  Cámara pendiente",12);controlDrawer.addView(status);
 ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);controlDrawer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);scroll.addView(panel);
 score=text("",19);panel.addView(score);clock=text("",16);clock.setTextColor(0xffd6e5f6);panel.addView(clock);
 LinearLayout fast=row();panel.addView(fast);add(fast,actionButton("Gol local",()->addGoal(true),0xff9d2635));add(fast,actionButton("Gol visita",()->addGoal(false),0xff205e8a));
 LinearLayout correction=row();panel.addView(correction);add(correction,button("Local −",()->correctGoal(true)));add(correction,button("Visita −",()->correctGoal(false)));
 LinearLayout controls=row();panel.addView(controls);add(controls,actionButton("Reloj ▶/Ⅱ",this::toggleClock,0xff1d694e));periodQuick=button("1T / 2T",this::quickPeriod);add(controls,periodQuick);
 live=actionButton("Transmitir",()->{if(camera.isStreaming()||connecting)stop("Transmisión finalizada");else confirmStart();},0xffb51e38);stack(panel,live);
 LinearLayout lr=row();panel.addView(lr);add(lr,button("Cámara",()->{if(camera.isOnPreview()||camera.isStreaming()){try{camera.switchCamera();updateZoomLabel();}catch(Exception e){say("No se pudo cambiar de cámara");}}}));mic=button("Micrófono ON",()->{muted=!muted;applyMute();});add(lr,mic);
 LinearLayout zr=row();panel.addView(zr);add(zr,button("Zoom −",()->changeZoom(-0.25f)));zoomReset=button("1.0×",()->changeZoom(0f));add(zr,zoomReset);add(zr,button("Zoom +",()->changeZoom(0.25f)));stack(panel,button("Ajustes de imagen",this::cameraDialog));
 stack(panel,button("Eventos y tarjetas",this::eventsDialog));stack(panel,button("Quitar gráfico / publicidad",()->{clearGraphics();refresh();}));
 stack(panel,button("Tiempo · ajuste de reloj",this::periodDialog));stack(panel,button("Equipos y diseño",this::teamsDialog));stack(panel,button("Posición, tamaño y colores",this::appearanceDialog));stack(panel,button("Publicidad y patrocinador",this::sponsorDialog));stack(panel,button("Escudos y logotipo",this::logosDialog));stack(panel,button("Servidor y calidad",this::serverDialog));
 stack(panel,button("Reiniciar partido",()->new AlertDialog.Builder(this).setMessage("¿Reiniciar goles y reloj? Se conservan equipos y diseño.").setNegativeButton("Cancelar",null).setPositiveButton("Reiniciar",(d,w)->{a=b=0;elapsed=0;ticking=false;period=0;clearGraphics();refresh();saveMatch();}).show()));
 stack(panel,button("Privacidad",()->open("privacidad.html")));stack(panel,button("Eliminación de datos",()->open("eliminacion.html")));
 drawerRoot.addOnLayoutChangeListener((v,l,t,rr,bb,ol,ot,orr,obb)->{int width=rr-l,height=bb-t;if(width<=0||height<=0)return;drawerWidth=Math.min(dp(360),Math.min(Math.max(dp(270),Math.round(width*.40f)),Math.round(width*.57f)));if(drawerPopup.isShowing())drawerPopup.update(drawerWidth,height);});
 refresh();handler.post(ticker);askPermissions();}
 private void setDrawerOpen(boolean open){
  if(drawerPopup==null||drawerOpen==open)return;
  if(!open){if(drawerPopup.isShowing())drawerPopup.dismiss();else{drawerOpen=false;drawerHandle.setVisibility(View.VISIBLE);updateLiveBadge();}return;}
  if(!drawerRoot.isAttachedToWindow()||drawerRoot.getHeight()<=0)return;
  try{
   drawerPopup.setWidth(drawerWidth>0?drawerWidth:dp(300));drawerPopup.setHeight(drawerRoot.getHeight());
   drawerPopup.showAtLocation(drawerRoot,Gravity.TOP|Gravity.RIGHT,0,0);
   drawerOpen=drawerPopup.isShowing();drawerHandle.setVisibility(drawerOpen?View.GONE:View.VISIBLE);updateLiveBadge();
  }catch(WindowManager.BadTokenException e){drawerOpen=false;drawerHandle.setVisibility(View.VISIBLE);updateLiveBadge();}
 }
 private final class DrawerPanel extends LinearLayout{
  private float x,y;private boolean horizontal,multi;
  DrawerPanel(){super(MainActivity.this);}
  @Override public boolean onInterceptTouchEvent(MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:x=e.getX();y=e.getY();horizontal=false;multi=false;break;
    case MotionEvent.ACTION_POINTER_DOWN:multi=true;break;
    case MotionEvent.ACTION_MOVE:
     float dx=e.getX()-x,dy=e.getY()-y;
     if(!multi&&dx>dp(24)&&dx>Math.abs(dy)*1.6f){horizontal=true;return true;}break;
    case MotionEvent.ACTION_CANCEL:case MotionEvent.ACTION_UP:horizontal=false;break;
   }
   return super.onInterceptTouchEvent(e);
  }
  @Override public boolean onTouchEvent(MotionEvent e){
   if(horizontal){if(e.getActionMasked()==MotionEvent.ACTION_UP){if(e.getX()-x>dp(32))setDrawerOpen(false);horizontal=false;}else if(e.getActionMasked()==MotionEvent.ACTION_CANCEL)horizontal=false;return true;}
   return super.onTouchEvent(e);
  }
 }
 private void updateLiveBadge(){
  if(liveBadge==null)return;boolean streaming=camera!=null&&camera.isStreaming();
  boolean show=!drawerOpen&&(connecting||streaming);
  liveBadge.setText(connecting?"CONECTANDO":streaming?"● RTMPS ACTIVO":"");liveBadge.setVisibility(show?View.VISIBLE:View.GONE);
 }
 @Override public void onBackPressed(){if(drawerOpen){setDrawerOpen(false);return;}if(connecting||(camera!=null&&camera.isStreaming())){setDrawerOpen(true);return;}super.onBackPressed();}
 private final class DrawerRoot extends FrameLayout{
  private float downX,downY;private boolean candidate,opening,swiping,multi;
  DrawerRoot(){super(MainActivity.this);}
  @Override public boolean onInterceptTouchEvent(MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     downX=e.getX();downY=e.getY();swiping=false;multi=false;opening=!drawerOpen;
     candidate=opening?downX>=getWidth()-dp(52):downX>=getWidth()-Math.max(dp(270),drawerWidth);
     break;
    case MotionEvent.ACTION_POINTER_DOWN: multi=true;candidate=false;break;
    case MotionEvent.ACTION_MOVE:
     float dx=e.getX()-downX,dy=e.getY()-downY;
     if(candidate&&!multi&&Math.abs(dx)>dp(24)&&Math.abs(dx)>Math.abs(dy)*1.6f&&(opening?dx<0:dx>0)){swiping=true;return true;}
     if(Math.abs(dy)>dp(18)&&Math.abs(dy)>Math.abs(dx))candidate=false;
     break;
    case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:candidate=false;break;
   }
   return false;
  }
  @Override public boolean onTouchEvent(MotionEvent e){
   if(!swiping)return super.onTouchEvent(e);
   if(e.getActionMasked()==MotionEvent.ACTION_UP){float dx=e.getX()-downX;if(opening?dx<-dp(32):dx>dp(32))setDrawerOpen(opening);swiping=false;candidate=false;}
   if(e.getActionMasked()==MotionEvent.ACTION_CANCEL){swiping=false;candidate=false;}
   return true;
  }
 }
 private void fullScreen(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);}
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)fullScreen();}
 private void restoreMatch(){android.content.SharedPreferences p=getSharedPreferences("match",MODE_PRIVATE);home=team(p.getString("home","LOCAL"),"LOCAL");away=team(p.getString("away","VISITA"),"VISITA");a=Math.max(0,Math.min(99,p.getInt("homeScore",0)));b=Math.max(0,Math.min(99,p.getInt("awayScore",0)));style=Math.max(0,Math.min(DESIGNS.length-1,p.getInt("style",0)));elapsed=Math.max(0L,p.getLong("elapsed",0L));ticking=false;period=clamp(p.getInt("period",0),0,PERIODS.length-1);homeColor=clamp(p.getInt("homeColor",0),0,COLORS.length-1);awayColor=clamp(p.getInt("awayColor",4),0,COLORS.length-1);position=clamp(p.getInt("position",0),0,5);scalePercent=clamp(p.getInt("scalePercent",100),50,150);visibleScore=p.getBoolean("visibleScore",true);showPeriod=p.getBoolean("showPeriod",true);showSponsor=p.getBoolean("showSponsor",false);autoGoal=p.getBoolean("autoGoal",true);sponsor=p.getString("sponsor","");quality=Math.max(0,Math.min(2,getSharedPreferences("settings",MODE_PRIVATE).getInt("quality",1)));}
 private void saveMatch(){getSharedPreferences("match",MODE_PRIVATE).edit().putString("home",home).putString("away",away).putInt("homeScore",a).putInt("awayScore",b).putInt("style",style).putInt("period",period).putInt("homeColor",homeColor).putInt("awayColor",awayColor).putInt("position",position).putInt("scalePercent",scalePercent).putBoolean("visibleScore",visibleScore).putBoolean("showPeriod",showPeriod) .putBoolean("showSponsor",showSponsor).putBoolean("autoGoal",autoGoal).putString("sponsor",sponsor).putLong("elapsed",elapsed+(ticking?SystemClock.elapsedRealtime()-startedAt:0L)).apply();}
 private void open(String page){startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://cuervostv.github.io/Cuervos-tv-legal/"+page)));}
 private void say(String s){if(status!=null)status.setText("CUERVOS TV  •  "+s);updateLiveBadge();}
 private boolean permitted(){return checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;}
 private void askPermissions(){if(!permitted())requestPermissions(new String[]{Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO},10);}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(permitted())startPreview();else say("Autoriza cámara y micrófono en Ajustes");}
 @Override protected void onResume(){super.onResume();active=true;startPreview();}
 @Override protected void onPause(){active=false;setDrawerOpen(false);saveMatch();clearGraphics();stop("Cámara pausada");if(camera!=null&&camera.isOnPreview())camera.stopPreview();overlay=null;super.onPause();}
 @Override protected void onDestroy(){handler.removeCallbacks(ticker);setDrawerOpen(false);super.onDestroy();}
 @Override public void surfaceCreated(SurfaceHolder h){surface=true;startPreview();}
 @Override public void surfaceChanged(SurfaceHolder h,int f,int w,int z){startPreview();}
 @Override public void surfaceDestroyed(SurfaceHolder h){surface=false;stop("Vista cerrada");if(camera!=null&&camera.isOnPreview())camera.stopPreview();overlay=null;}
 private void startPreview(){if(camera==null||!surface||!active||!permitted()||camera.isOnPreview()||camera.isStreaming())return;try{camera.startPreview();attachOverlay();updateZoomLabel();say("Vista previa");}catch(Exception e){say("Cámara no disponible");}}
 private int seconds(){return (int)((elapsed+(ticking?SystemClock.elapsedRealtime()-startedAt:0))/1000);}
 private String time(){int s=seconds();return String.format(Locale.US,"%02d:%02d",s/60,s%60);}
 private void refresh(){score.setText(home+"  "+a+" : "+b+"  "+away);clock.setText(PERIODS[period]+"  ·  "+time());if(periodQuick!=null)periodQuick.setText(PERIODS[period]+" ↔");if(overlay!=null)updateOverlay();}
 private void attachOverlay(){overlay=new ImageObjectFilterRender();updateOverlay();camera.getGlInterface().setFilter(overlay);}
 private void updateOverlay(){
  long now=SystemClock.elapsedRealtime();
  boolean ad=advertUntil>now,event=eventUntil>now;
  Bitmap img=visibleScore?renderScore(style,home,away):null;
  float base=style==3||style==9?25f:style==6||style==8||style==11?48f:style==5?46f:65f;
  float ratio=img==null?1f:16f/9f*img.getHeight()/img.getWidth();
  float w=Math.min(Math.min(96f,94f/ratio),base*scalePercent/100f),h=w*ratio;
  float x=position%3==0?2f:position%3==1?(100f-w)/2f:98f-w,y=position<3?3f:97f-h;
  if(!ad&&!event){
   if(img==null){overlay.setImage(Bitmap.createBitmap(2,2,Bitmap.Config.ARGB_8888));overlay.setScale(1,1);overlay.setPosition(0,0);}
   else{overlay.setImage(img);overlay.setScale(w,h);overlay.setPosition(Math.max(0,x),Math.max(0,y));}
   return;
  }
  Bitmap canvas=Bitmap.createBitmap(1280,720,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(canvas);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  if(ad){
   c.drawColor(0xff101820);Paint grad=new Paint(Paint.ANTI_ALIAS_FLAG);grad.setShader(new LinearGradient(0,0,1280,720,new int[]{0xff111827,0xff263752,0xff101820},null,Shader.TileMode.CLAMP));c.drawRect(0,0,1280,720,grad);
   rect(c,p,0,0,1280,12,0xffd6af55);rect(c,p,0,708,1280,720,0xffd6af55);
   word(c,p,"CUERVOS TV  ·  PRESENTADO POR",640,80,38,1180,0xffd6af55,true);
   if(logos[3]!=null)logo(c,p,logos[3],190,130,1090,520);
   if(!sponsor.isEmpty())word(c,p,sponsor,640,logos[3]==null?340:585,logos[3]==null?100:64,1130,Color.WHITE,true);
   word(c,p,"Gracias por apoyar el deporte",640,665,30,1180,0xffb6c7dd,false);
  }else{
   if(img!=null)c.drawBitmap(img,null,new RectF(x*12.8f,y*7.2f,(x+w)*12.8f,(y+h)*7.2f),p);
   float anim=Math.min(1f,(now-eventStarted)/350f);float offset=(1f-anim)*70f;
   int top=position>=3?32:560;
   c.save();c.translate(0,offset);round(c,p,210,top,1070,top+120,16,0xf51a2230);round(c,p,210,top,1070,top+60,16,eventColor);
   word(c,p,eventTitle,640,top+30,46,800,Color.WHITE,true);word(c,p,eventSubtitle,640,top+90,33,800,Color.WHITE,true);c.restore();
  }
  if(img!=null)img.recycle();overlay.setImage(canvas);overlay.setScale(100f,100f);overlay.setPosition(0f,0f);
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
  boolean original=design==3;int w=960,ht=original?450:design==9?340:design==6||design==8||design==11?180:120;
  Bitmap img=Bitmap.createBitmap(w,ht,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(img);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  int white=Color.WHITE,black=Color.BLACK,light=0xffeeeeee;String scoreText=a+"  –  "+b;String stamp=showPeriod?PERIODS[period]+"  ·  "+time():time();
  if(original){
   c.drawColor(black);
   rect(c,p,0,0,380,225,0xffff4145);rect(c,p,0,225,380,450,light);
   if(logos[0]!=null)logo(c,p,logos[0],20,15,360,210);else{word(c,p,"CUERVOS",190,85,65,350,white,true);word(c,p,"TV",190,160,78,350,white,true);}
   word(c,p,stamp,190,337,90,355,black,false);
   if(logos[1]!=null){logo(c,p,logos[1],400,15,635,165);word(c,p,h,517,192,35,230,white,true);}else word(c,p,h,517,112,42,230,white,true);
   if(logos[2]!=null){logo(c,p,logos[2],400,240,635,390);word(c,p,v,517,416,35,230,white,true);}else word(c,p,v,517,337,42,230,white,true);
   rect(c,p,655,0,960,450,light);
   rect(c,p,655,0,680,225,COLORS[homeColor]);rect(c,p,655,225,680,450,COLORS[awayColor]);
   rect(c,p,692,223,948,227,black);word(c,p,String.valueOf(a),820,112,175,260,black,true);word(c,p,String.valueOf(b),820,337,175,260,black,true);
  }else if(design<=2){
   int accent=design==0?0xffc91e35:design==1?0xff174b99:0xff146b48;
   round(c,p,0,0,960,120,14,0xee111111);round(c,p,0,0,960,28,10,accent);
   word(c,p,"CUERVOS TV  •  "+stamp,480,14,21,520,white,true);
   logo(c,p,logos[0],12,2,42,26);logo(c,p,logos[1],16,38,86,110);logo(c,p,logos[2],874,38,944,110);
   word(c,p,h,205,76,34,232,white,true);word(c,p,v,755,76,34,232,white,true);word(c,p,scoreText,480,77,48,250,white,true);
  }else if(design==4){
   round(c,p,0,0,960,120,12,0xff102744);rect(c,p,0,0,960,8,0xff00d2ff);
   rect(c,p,340,8,620,84,0xfff4f7fa);rect(c,p,340,84,620,120,0xff00d2ff);
   logo(c,p,logos[1],12,25,85,106);logo(c,p,logos[2],875,25,948,106);
   word(c,p,h,215,62,40,235,white,true);word(c,p,v,745,62,40,235,white,true);word(c,p,scoreText,480,47,55,260,black,true);word(c,p,stamp,480,101,27,270,black,true);
  }else if(design==5){
   round(c,p,0,15,960,105,18,0xeef5f5f5);round(c,p,337,15,623,105,18,0xff101820);
   logo(c,p,logos[1],10,24,80,96);logo(c,p,logos[2],880,24,950,96);
   word(c,p,h,210,60,40,240,black,true);word(c,p,v,750,60,40,240,black,true);
   word(c,p,scoreText,480,47,48,265,white,true);word(c,p,stamp,480,83,23,250,0xffc9d2da,false);
  }else if(design==6){
   round(c,p,0,0,960,180,15,0xf5101010);rect(c,p,0,0,960,6,0xffd6af55);rect(c,p,0,174,960,180,0xffd6af55);
   logo(c,p,logos[0],12,10,100,50);word(c,p,"CUERVOS TV  •  "+stamp,480,33,30,700,0xffe6c56f,true);
   rect(c,p,340,59,620,165,0xff222222);logo(c,p,logos[1],15,70,108,162);logo(c,p,logos[2],852,70,945,162);
   word(c,p,h,220,112,38,210,white,true);word(c,p,v,740,112,38,210,white,true);word(c,p,scoreText,480,112,70,270,0xffe6c56f,true);
  }else if(design==7){
   round(c,p,0,0,960,120,20,0xff15162d);
   Paint neon=new Paint(Paint.ANTI_ALIAS_FLAG);neon.setShader(new LinearGradient(0,0,960,120,new int[]{0xffed26bd,0xff6424ef,0xff00d8e8},null,Shader.TileMode.CLAMP));
   c.drawRoundRect(0,0,960,7,4,4,neon);c.drawRoundRect(0,113,960,120,4,4,neon);
   round(c,p,340,14,620,106,16,0xff252344);
   logo(c,p,logos[1],16,18,96,103);logo(c,p,logos[2],864,18,944,103);
   word(c,p,h,218,60,37,220,white,true);word(c,p,v,742,60,37,220,white,true);
   word(c,p,scoreText,480,42,54,260,white,true);word(c,p,stamp,480,82,26,260,0xff65f4ff,true);
  }else if(design==8){
   round(c,p,0,0,960,180,14,0xff082b39);
   rect(c,p,0,0,960,46,0xfff3f6f4);logo(c,p,logos[0],12,4,96,42);
   word(c,p,"LIGA ELITE  •  "+stamp,480,23,30,720,0xff082b39,true);
   rect(c,p,20,60,468,165,0xff125244);rect(c,p,492,60,940,165,0xff125244);
   logo(c,p,logos[1],27,70,105,154);logo(c,p,logos[2],855,70,933,154);
   word(c,p,h,218,112,38,210,white,true);word(c,p,v,742,112,38,210,white,true);
   rect(c,p,360,60,600,165,0xff0a1b20);word(c,p,scoreText,480,112,62,225,white,true);
  }else if(design==9){
   round(c,p,0,0,960,340,14,0xff161c24);rect(c,p,0,0,960,66,0xfff2f4f7);
   logo(c,p,logos[0],15,8,115,58);word(c,p,stamp,510,33,42,790,0xff161c24,true);
   rect(c,p,0,66,24,203,COLORS[homeColor]);rect(c,p,0,203,24,340,COLORS[awayColor]);
   logo(c,p,logos[1],36,76,160,194);logo(c,p,logos[2],36,213,160,331);
   word(c,p,h,405,135,56,455,white,true);word(c,p,v,405,271,56,455,white,true);
   rect(c,p,735,66,960,340,0xfff2f4f7);rect(c,p,735,201,960,205,0xff161c24);
   word(c,p,String.valueOf(a),847,135,98,210,black,true);word(c,p,String.valueOf(b),847,271,98,210,black,true);
  }else if(design==10){
   round(c,p,0,0,960,120,7,0xff0d172b);
   rect(c,p,0,0,150,120,0xffeaeef5);word(c,p,stamp,75,60,32,135,black,true);
   logo(c,p,logos[1],164,21,235,99);logo(c,p,logos[2],725,21,796,99);
   word(c,p,h,323,60,34,165,white,true);word(c,p,v,637,60,34,165,white,true);
   rect(c,p,410,8,550,112,0xffeaeef5);word(c,p,scoreText,480,60,44,130,black,true);
   logo(c,p,logos[0],806,15,946,105);if(logos[0]==null)word(c,p,"CUERVOS",880,60,26,135,white,true);
  }else{
   round(c,p,0,0,960,180,25,0xff241b48);
   Paint grad=new Paint(Paint.ANTI_ALIAS_FLAG);grad.setShader(new LinearGradient(0,0,960,180,new int[]{0xff513b98,0xff1c2856,0xff4656a6},null,Shader.TileMode.CLAMP));c.drawRoundRect(0,0,960,180,25,25,grad);
   round(c,p,310,12,650,168,22,0xffeef5ff);word(c,p,stamp,480,43,30,320,0xff27325a,true);
   word(c,p,scoreText,480,109,68,320,0xff27325a,true);
   logo(c,p,logos[1],104,12,206,109);logo(c,p,logos[2],754,12,856,109);
   word(c,p,h,155,137,39,285,white,true);word(c,p,v,805,137,39,285,white,true);
  }
  if(!original&&design!=9){rect(c,p,12,ht-7,Math.min(220,w),ht,COLORS[homeColor]);rect(c,p,w-220,ht-7,w-12,ht,COLORS[awayColor]);}
  if(showSponsor&&(!sponsor.isEmpty()||logos[3]!=null)){
   int sh=original||design==9?92:68;
   Bitmap combined=Bitmap.createBitmap(w,ht+sh,Bitmap.Config.ARGB_8888);Canvas cc=new Canvas(combined);cc.drawBitmap(img,0,0,null);img.recycle();
   round(cc,p,0,ht+4,w,ht+sh,12,0xee101820);logo(cc,p,logos[3],12,ht+8,155,ht+sh-4);
   word(cc,p,sponsor.isEmpty()?"PATROCINADOR":"Presentado por "+sponsor,logos[3]==null?480:550,ht+sh/2f,original||design==9?40:30,logos[3]==null?920:780,white,true);
   return combined;
  }
  return img;
 }
 private void loadLogos(){for(int i=0;i<logos.length;i++){java.io.File f=new java.io.File(getFilesDir(),LOGO_FILES[i]);if(f.isFile())logos[i]=BitmapFactory.decodeFile(f.getAbsolutePath());}}
 private void logosDialog(){
  if(camera.isStreaming()||connecting){say("Selecciona los escudos antes de transmitir");return;}
  LinearLayout l=dialogBox();String[] labels={"Logo de la liga","Escudo local","Escudo visitante","Logo patrocinador"};
  for(int i=0;i<logos.length;i++){final int n=i;l.addView(button(labels[i]+(logos[i]!=null?" ✓":""),()->{Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("image/*");try{startActivityForResult(intent,80+n);}catch(Exception e){say("No se pudo abrir el selector");}}));}
  new AlertDialog.Builder(this).setTitle("Escudos y logotipo").setView(l).setNegativeButton("Cerrar",null).setNeutralButton("Quitar todos",(d,w)->{for(int i=0;i<logos.length;i++){deleteFile(LOGO_FILES[i]);logos[i]=null;}refresh();say("Escudos eliminados");}).show();
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);int n=request-80;
  if(n<0||n>=logos.length||result!=RESULT_OK||data==null||data.getData()==null)return;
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
 private int clamp(int value,int min,int max){return Math.max(min,Math.min(max,value));}
 private void updateZoomLabel(){try{zoomLevel=camera.getZoom();if(zoomReset!=null)zoomReset.setText(String.format(Locale.US,"%.1f×",zoomLevel));}catch(Exception ignored){}}
 private void changeZoom(float delta){
  if(camera==null||(!camera.isOnPreview()&&!camera.isStreaming())){say("Activa la cámara");return;}
  try{android.util.Range<Float> range=camera.getZoomRange();float current=camera.getZoom();float next=delta==0?1f:current+delta;camera.setZoom(range==null?Math.max(1f,next):Math.max(range.getLower(),Math.min(range.getUpper(),next)));updateZoomLabel();}
  catch(Exception e){if(!camera.isStreaming())say("Zoom no disponible en esta cámara");}
 }
 private void cameraDialog(){
  if(camera==null||(!camera.isOnPreview()&&!camera.isStreaming())){say("Activa la cámara");return;}
  LinearLayout l=dialogBox();try{
   int min=camera.getMinExposure(),max=camera.getMaxExposure();
   if(max>min){int current=Math.max(min,Math.min(max,camera.getExposure()));TextView ev=text("Compensación de exposición: "+current,14);SeekBar bar=new SeekBar(this);bar.setMax(max-min);bar.setProgress(current-min);l.addView(ev);l.addView(bar);
    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int value,boolean user){ev.setText("Compensación de exposición: "+(value+min));if(user)try{camera.setExposure(value+min);}catch(Exception ignored){}}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
   }else l.addView(text("Exposición manual no disponible en esta cámara",14));
  }catch(Exception e){l.addView(text("Exposición no disponible",14));}
  l.addView(button("Activar enfoque automático",()->{try{camera.enableAutoFocus();Toast.makeText(this,"Enfoque automático solicitado",Toast.LENGTH_SHORT).show();}catch(Exception ignored){}}));
  l.addView(button("Activar exposición automática",()->{try{camera.enableAutoExposure();Toast.makeText(this,"Exposición automática solicitada",Toast.LENGTH_SHORT).show();}catch(Exception ignored){}}));
  l.addView(text("Toca la vista previa para enfocar. Los ajustes dependen de la cámara.",13));
  new AlertDialog.Builder(this).setTitle("Ajustes de imagen").setView(l).setPositiveButton("Cerrar",null).show();
 }
 private void toggleClock(){if(ticking){elapsed+=SystemClock.elapsedRealtime()-startedAt;ticking=false;}else{startedAt=SystemClock.elapsedRealtime();ticking=true;}refresh();saveMatch();}
 private void quickPeriod(){
  int next=period==0?1:period==1?2:period==2?3:0;
  new AlertDialog.Builder(this).setTitle("Cambiar a "+PERIODS[next]).setMessage("Conserva los goles. El reloj se pausa; ajusta su tiempo en el menú si lo necesitas.").setNegativeButton("Cancelar",null).setPositiveButton("Cambiar",(d,w)->{if(ticking){elapsed+=SystemClock.elapsedRealtime()-startedAt;ticking=false;}period=next;refresh();saveMatch();}).show();
 }
 private void clearGraphics(){eventUntil=0;advertUntil=0;eventTitle="";eventSubtitle="";}
 private void showEvent(String title,String subtitle,int color){advertUntil=0;eventTitle=title;eventSubtitle=subtitle;eventColor=color;eventStarted=SystemClock.elapsedRealtime();eventUntil=eventStarted+5000;refresh();}
 private void addGoal(boolean local){
  if(local){if(a>=99)return;a++;}else{if(b>=99)return;b++;}
  if(autoGoal)showEvent("¡GOL!",(local?home:away)+"  ·  "+a+" – "+b,0xff176b4c);else refresh();saveMatch();
 }
 private void correctGoal(boolean local){if(local)a=Math.max(0,a-1);else b=Math.max(0,b-1);clearGraphics();refresh();saveMatch();}
 private void eventsDialog(){
  LinearLayout l=dialogBox();CheckBox auto=new CheckBox(this);auto.setText("Animación automática al sumar gol");auto.setChecked(autoGoal);auto.setOnCheckedChangeListener((v,c)->{autoGoal=c;saveMatch();});l.addView(auto);
  Spinner side=choices(new String[]{home,away},0);l.addView(side);
  EditText player=field("","Jugador o dorsal (opcional)");player.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});l.addView(player);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Eventos del partido").setView(l).setNegativeButton("Cerrar",null).create();
  String[] labels={"Tarjeta amarilla","Tarjeta roja","Cambio de jugador","Gol (solo gráfico)"};
  int[] colors={0xff886400,0xffa31627,0xff245a94,0xff176b4c};
  for(int i=0;i<labels.length;i++){final int n=i;l.addView(actionButton(labels[i],()->{String detail=(side.getSelectedItemPosition()==0?home:away);String name=player.getText().toString().trim();if(!name.isEmpty())detail+="  ·  "+name;showEvent(n==3?"¡GOL!":labels[n].toUpperCase(Locale.ROOT),detail,colors[n]);d.dismiss();},colors[i]));}
  l.addView(button("Quitar gráfico de inmediato",()->{clearGraphics();refresh();d.dismiss();}));d.show();
 }
 private void periodDialog(){
  LinearLayout l=dialogBox();Spinner p=choices(new String[]{"1T · Primer tiempo","MT · Medio tiempo","2T · Segundo tiempo","FT · Final","TE1 · Extra 1","TE2 · Extra 2","PEN · Penaltis"},period);
  EditText minutes=field(String.valueOf(seconds()/60),"Minutos");minutes.setInputType(InputType.TYPE_CLASS_NUMBER);
  EditText secs=field(String.valueOf(seconds()%60),"Segundos");secs.setInputType(InputType.TYPE_CLASS_NUMBER);
  CheckBox show=new CheckBox(this);show.setText("Mostrar periodo en el marcador");show.setChecked(showPeriod);
  l.addView(p);l.addView(text("Ajustar reloj (se pausa al guardar)",14));LinearLayout rr=row();add(rr,minutes);add(rr,secs);l.addView(rr);
  LinearLayout presets=row();add(presets,button("00:00",()->{minutes.setText("0");secs.setText("0");}));add(presets,button("45:00",()->{minutes.setText("45");secs.setText("0");}));add(presets,button("90:00",()->{minutes.setText("90");secs.setText("0");}));l.addView(presets);l.addView(show);
  ScrollView sc=new ScrollView(this);sc.addView(l);AlertDialog d=new AlertDialog.Builder(this).setTitle("Tiempo del partido").setView(sc).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).create();
  d.setOnShowListener(x->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   try{int m=Integer.parseInt(minutes.getText().toString().trim()),sec=Integer.parseInt(secs.getText().toString().trim());
    if(m<0||m>999||sec<0||sec>59){secs.setError("Minutos 0–999, segundos 0–59");return;}
    period=p.getSelectedItemPosition();elapsed=(m*60L+sec)*1000L;ticking=false;showPeriod=show.isChecked();refresh();saveMatch();d.dismiss();
   }catch(NumberFormatException e){minutes.setError("Introduce minutos y segundos válidos");}
  }));d.show();
 }
 private void appearanceDialog(){
  LinearLayout l=dialogBox();Spinner pos=choices(new String[]{"Arriba izquierda","Arriba centro","Arriba derecha","Abajo izquierda","Abajo centro","Abajo derecha"},position);
  Spinner hc=choices(COLOR_NAMES,homeColor),ac=choices(COLOR_NAMES,awayColor);
  TextView size=text("Tamaño "+scalePercent+"%",14);SeekBar bar=new SeekBar(this);bar.setMax(100);bar.setProgress(scalePercent-50);
  bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int value,boolean user){size.setText("Tamaño "+(value+50)+"%");}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  CheckBox visible=new CheckBox(this);visible.setText("Mostrar marcador");visible.setChecked(visibleScore);
  l.addView(text("Ubicación",14));l.addView(pos);l.addView(size);l.addView(bar);l.addView(text("Color local",14));l.addView(hc);l.addView(text("Color visitante",14));l.addView(ac);l.addView(visible);
  ScrollView sc=new ScrollView(this);sc.addView(l);
  new AlertDialog.Builder(this).setTitle("Apariencia del marcador").setView(sc).setNegativeButton("Cancelar",null).setPositiveButton("Aplicar",(d,w)->{position=pos.getSelectedItemPosition();scalePercent=50+bar.getProgress();homeColor=hc.getSelectedItemPosition();awayColor=ac.getSelectedItemPosition();visibleScore=visible.isChecked();refresh();saveMatch();}).show();
 }
 private void sponsorDialog(){
  LinearLayout l=dialogBox();EditText name=field(sponsor,"Nombre del patrocinador");name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)});
  CheckBox show=new CheckBox(this);show.setText("Mostrar franja de patrocinador");show.setChecked(showSponsor);
  Spinner duration=choices(new String[]{"5 segundos","10 segundos","15 segundos"},1);
  l.addView(name);l.addView(show);l.addView(duration);l.addView(text("Importa el logo desde Escudos y logotipo. La placa completa tapa temporalmente la cámara, pero no corta la conexión ni silencia el micrófono.",13));
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Publicidad del partido").setView(l).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(dialog,w)->{sponsor=name.getText().toString().trim();showSponsor=show.isChecked();refresh();saveMatch();}).create();
  l.addView(actionButton("Mostrar placa a pantalla completa",()->{
   String value=name.getText().toString().trim();if(value.isEmpty()&&logos[3]==null){name.setError("Agrega nombre o logo");return;}
   new AlertDialog.Builder(this).setTitle("Mostrar publicidad").setMessage("La placa ocultará la imagen de cámara durante el tiempo elegido. El audio mantiene su estado actual.").setNegativeButton("Cancelar",null).setPositiveButton("Mostrar",(dialog,w)->{sponsor=value;showSponsor=show.isChecked();saveMatch();clearGraphics();advertUntil=SystemClock.elapsedRealtime()+(duration.getSelectedItemPosition()+1)*5000L;refresh();d.dismiss();}).show();
  },0xff855b21));
  l.addView(button("Volver a la cámara ahora",()->{clearGraphics();refresh();d.dismiss();}));d.show();
 }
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
 private void start(){if(connecting||camera.isStreaming())return;connecting=true;lastBitrateUpdate=0;lastBitrateText="";clearGraphics();live.setText("Cancelar conexión");updateLiveBadge();try{int[] widths={854,1280,1920},heights={480,720,1080},bits={1200000,2500000,4000000};overlay=null;if(camera.isOnPreview())camera.stopPreview();if(!camera.prepareVideo(widths[quality],heights[quality],30,bits[quality],0)||!camera.prepareAudio()){connecting=false;live.setText("Transmitir");startPreview();say("Calidad no compatible; prueba 480p");return;}camera.startStream(endpoint);attachOverlay();applyMute();say("Conectando…");}catch(Exception e){stop("No se pudo iniciar");startPreview();}}
 private void applyMute(){if(camera!=null){if(muted)camera.disableAudio();else camera.enableAudio();}if(mic!=null)mic.setText(muted?"Micrófono OFF":"Micrófono ON");}
 private void stop(String message){if(camera==null||stopping)return;stopping=true;connecting=false;try{if(camera.isStreaming())camera.stopStream();}catch(Exception ignored){}finally{stopping=false;}if(live!=null)live.setText("Transmitir");if(status!=null)say(message);}
 @Override public void onConnectionStarted(String url){runOnUiThread(()->say("Conectando…"));}
 @Override public void onConnectionSuccess(){runOnUiThread(()->{if(camera.isStreaming()){connecting=false;live.setText("Detener");buttonColor(live,0xffa51d32);say("Servidor conectado • confirma la vista en Facebook");}});}
 @Override public void onConnectionFailed(String reason){runOnUiThread(()->{stop("Conexión fallida; revisa servidor y red");if(active&&surface&&!camera.isOnPreview()){startPreview();say("Conexión fallida; revisa servidor y red");}});}
 @Override public void onNewBitrate(long bitrate){runOnUiThread(()->{long now=SystemClock.elapsedRealtime();if(active&&!connecting&&camera.isStreaming()&&now-lastBitrateUpdate>=1000){lastBitrateUpdate=now;double mbps=Math.max(0,bitrate)/1000000.0;double expected=new double[]{1.2,2.5,4.0}[quality];String state=mbps<expected*.5?"Caudal bajo":"Conectado";lastBitrateText=String.format(Locale.US,"%s • %.2f Mbps",state,mbps);say(lastBitrateText);}});}
 @Override public void onDisconnect(){runOnUiThread(()->{if(!camera.isStreaming()){connecting=false;live.setText("Transmitir");say("Desconectado");}});}
 @Override public void onAuthError(){runOnUiThread(()->stop("Autorización rechazada"));}
 @Override public void onAuthSuccess(){}
}
