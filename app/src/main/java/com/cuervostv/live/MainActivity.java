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
 private boolean fillPreview=false;
 private ImageObjectFilterRender overlay;
 private TextView status, score, clock;
 private Button live, mic, periodQuick, zoomReset, drawerHandle;
 private DrawerRoot drawerRoot;
 private LinearLayout controlDrawer;
 private PopupWindow drawerPopup;
 private TextView liveBadge;
 private boolean drawerOpen=false;
 private int drawerWidth=0;
 private java.io.File recordingFile, exportFile;
 private final InstantReplayRecorder instantRecorder=new InstantReplayRecorder();
 private boolean instantEnabled=false,instantBusy=false;
 private int instantJob=0,activeReplayStart=0,activeReplayLength=15;
 private java.io.File instantFile;
 private boolean saveHighlights=false;
 private final java.util.ArrayDeque<java.io.File> summaryQueue=new java.util.ArrayDeque<>();
 private boolean summaryRunning=false,summaryAdvance=false;
 private static final long HIGHLIGHT_RESERVE_BYTES=100L*1024*1024;
 private Button instantButton,quickReplayButton,rehearsalButton;
 private boolean rehearsal=false,welcomeShown=false,quickReplay=true,rehearsalMuted=false,rehearsalClock=false,rehearsalRotation=false;
 private int quickReplaySeconds=10;
 private Button recordButton;
 private PlanCatalog.Access planAccess=PlanCatalog.Access.beta();
 private boolean freePlanTest=false;
 private boolean mandatoryWatermark(){return freePlanTest||freeWatermarkTest;}
 private void enforcePlanLimits(){if(!freePlanTest)return;style=PlanCatalog.freeDesign(style);quality=PlanCatalog.freeQuality(quality);scoreOutline=false;scoreOpacity=100;goalAnimation=0;scoreMargin=1;rotateAds=false;rotatingCurrent="";}
 private void selectTestPlan(boolean free){if(busyStudio()||rehearsal)return;freePlanTest=free;planAccess=free?PlanCatalog.Access.free():PlanCatalog.Access.beta();getSharedPreferences("settings",MODE_PRIVATE).edit().putBoolean("freePlanTest070",free).apply();disableInstant();clearGraphics();enforcePlanLimits();saveMatch();saveStudio();getSharedPreferences("settings",MODE_PRIVATE).edit().putInt("quality",quality).apply();refresh();updateQuickReplayButton();say(free?"FREE de prueba activo":"PRO de prueba activo · sin compras");}
 private LinearLayout quickDock,quickScoreBar;
 private Button dockLive,dockClock,dockMic,dockRecord,dockReplay,modeToggle;
 private ScrollView drawerScroll;
 private boolean cleanView=false,advancedView=false,quickScoreOpen=false;
 private int activeSection=-1;
 private long recordStarted=0;
 private android.media.MediaPlayer replayPlayer;
 private com.pedro.encoder.input.gl.render.filters.object.SurfaceFilterRender replayVideo;
 private ImageObjectFilterRender replayLabel;
 private android.view.Surface replaySurface;
 private boolean replayActive=false,replayReady=false;
 private int replayGeneration=0,replayDesign=0,replaySpeed=1,replayStart=0,replayLength=15,replayTransition=1;
 private android.animation.ValueAnimator replayAnimator;
 private boolean replayEnding=false;
 private String replayTitle="REPETICIÓN";
 private boolean replaySponsor=false;
 private final Runnable replayTimeout=()->{if(replayReady)endReplayNaturally();else finishReplay("El clip tardó demasiado en cargar");};
 private String[] rotatingSponsors={"","",""};
 private String rotatingCurrent="";
 private int rotateIndex=0,rotateSeconds=15;
 private boolean rotateAds=false;
 private long nextSponsor=0;
 private String matchTitle="PARTIDO DE FÚTBOL";
 private Bitmap brandBitmap,watermarkBitmap;
 private ImageObjectFilterRender watermarkFilter;
 private boolean freeWatermarkTest=true;
 private boolean watermarkEnabled(){return mandatoryWatermark()||watermark;}
 private boolean watermark=true,scoreOutline=false;
 private int watermarkCorner=1,watermarkOpacity=65,watermarkSize=12,scoreOpacity=100,scoreMargin=1,outlineColor=0;
 private String watermarkText="CUERVOS TV",pendingDocument;
 private final java.util.ArrayList<LinearLayout> menuSections=new java.util.ArrayList<>();
 private final java.util.ArrayList<Button> menuHeaders=new java.util.ArrayList<>();
 private final java.util.ArrayList<String> menuTitles=new java.util.ArrayList<>();
 private final java.util.ArrayDeque<String> diagnosticEvents=new java.util.ArrayDeque<>();
 private final java.util.concurrent.ThreadPoolExecutor thumbnailWorker=new java.util.concurrent.ThreadPoolExecutor(1,1,0L,java.util.concurrent.TimeUnit.MILLISECONDS,new java.util.concurrent.LinkedBlockingQueue<Runnable>(8),new java.util.concurrent.ThreadPoolExecutor.DiscardPolicy());
 private volatile int libraryGeneration=0;
 private String lastDiagnostic="";
 private boolean ecoMode=false,adaptiveRate=true;
 private volatile int encoderFps=0;
 private int thermalStatus=0,batteryPercent=-1,encoderTarget=0;
 private long lastDeviceCheck=0;
 private final BitratePolicy bitratePolicy=new BitratePolicy(2500000);
 private int goalAnimation=2,studioAccent=0,plateSeconds=10;
 private boolean animatePlates=true;
 private long goalPulseStarted=0,plateStarted=0;
 private boolean sessionRequested=false,retrying=false,autoReconnect=true,retryInFlight=false;
 private int retryCount=0,adTheme=0;
 private long connectedSince=0,connectedTotal=0,lastNetworkTick=0;
 private boolean networkHealthy=false;
 private String networkState="Sin conexión";
 private TextView networkInfo;
 private static final String[] STAT_NAMES={"Tiros","A puerta","Córners","Faltas","Amarillas","Rojas"};
 private final int[][] stats=new int[2][STAT_NAMES.length];
 private String[] penalties={"",""},lineups={"",""};
 private int lineupSide=0,matchGraphic=0;
 private long matchGraphicUntil=0;
 private final Runnable connectionWatch=this::connectionTimedOut;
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
 private static final String[] QA_ITEMS={"Menú y vista limpia","Marcador, reloj y diseño","Cámara horizontal y marca de agua FREE / PRO","Ensayo y restauración del partido","Grabación MP4 y audio","Biblioteca y reproducción de clips","Transmisión autorizada y recepción","Menú invisible en vídeo recibido","Reconexión controlada","Repetición instantánea","Guardado de jugadas y recuperación tras reinicio","Resumen consecutivo y cancelación","Partido completo y temperatura","Exportación y conservación de datos","Permisos denegados y revocados","FREE: tres diseños y máximo 720p","FREE: marca obligatoria y bloqueo de repeticiones","PRO beta: acceso y cambio fuera de sesión","Privacidad y eliminación de datos"};
 private static final long RECORD_MIN_BYTES=300L*1024*1024, RECORD_STOP_BYTES=100L*1024*1024;
 private final Runnable ticker=new Runnable(){ public void run(){
  if(!active)return;long now=SystemClock.elapsedRealtime();boolean expired=false;
  if(eventUntil>0&&now>=eventUntil){eventUntil=0;eventTitle="";eventSubtitle="";expired=true;}
  if(advertUntil>0&&now>=advertUntil){advertUntil=0;expired=true;}
  if(matchGraphicUntil>0&&now>=matchGraphicUntil){matchGraphicUntil=0;matchGraphic=0;expired=true;}
  if(now-lastDeviceCheck>=5000){lastDeviceCheck=now;checkDevice();if(camera!=null&&camera.isRecording()&&recordingDir().getUsableSpace()<RECORD_STOP_BYTES){noteDiagnostic("RECORD_LOW_STORAGE");finishRecording(false);say("Grabación detenida por espacio insuficiente");}}if(now-lastNetworkTick>=1000){lastNetworkTick=now;updateNetworkInfo();updateRecordingLabel();rotateSponsor(now);updateInstantBuffer();}
  int second=seconds();boolean animating=!replayActive&&((eventUntil>0&&(now-eventStarted<850||eventUntil-now<350))||(goalPulseStarted>0&&now-goalPulseStarted<950)||(animatePlates&&matchGraphicUntil>now&&(now-plateStarted<900||matchGraphicUntil-now<450)));if(goalPulseStarted>0&&now-goalPulseStarted>=950){goalPulseStarted=0;expired=true;}
  if(expired||animating||(ticking&&second!=lastSecond)){lastSecond=second;refresh();}
  handler.postDelayed(this,animating?(economy()?200:100):(ticking?250:500));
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
 @Override public void onCreate(Bundle s){super.onCreate(s);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);restoreMatch();loadLogos();loadStudio();advancedView=getSharedPreferences("settings",MODE_PRIVATE).getBoolean("advancedView",false);fillPreview=getSharedPreferences("settings",MODE_PRIVATE).getBoolean("fillPreviewSafe053",false);brandBitmap=BitmapFactory.decodeResource(getResources(),R.drawable.cuervos_emblem);watermarkBitmap=transparentEmblem(brandBitmap);freeWatermarkTest=getSharedPreferences("settings",MODE_PRIVATE).getBoolean("freeWatermarkTest",true);freePlanTest=getSharedPreferences("settings",MODE_PRIVATE).getBoolean("freePlanTest070",false);planAccess=freePlanTest?PlanCatalog.Access.free():PlanCatalog.Access.beta();enforcePlanLimits();fullScreen();
 drawerRoot=new DrawerRoot();drawerRoot.setBackgroundColor(0xff0d1118);setContentView(drawerRoot);
 preview=new OpenGlView(this);applyPreviewAspect();preview.setZOrderOnTop(false);preview.setZOrderMediaOverlay(false);drawerRoot.addView(preview,new FrameLayout.LayoutParams(-1,-1));camera=new RtmpCamera2(preview,this);camera.setRecordController(instantRecorder);camera.setFpsListener(fps->{encoderFps=fps;});preview.getHolder().addCallback(this);
 for(java.io.File f:getCacheDir().listFiles()==null?new java.io.File[0]:getCacheDir().listFiles())if(f.getName().startsWith("instant_replay_")&&f.getName().endsWith(".mp4"))f.delete();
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
 drawerHandle=button("‹",()->{if(cleanView){setCleanView(false);return;}setDrawerOpen(true);});drawerHandle.setTextSize(22);drawerHandle.setContentDescription("Abrir controles");buttonColor(drawerHandle,0x99263142);
 FrameLayout.LayoutParams handleParams=new FrameLayout.LayoutParams(dp(34),dp(64),Gravity.RIGHT|Gravity.CENTER_VERTICAL);handleParams.rightMargin=dp(3);drawerRoot.addView(drawerHandle,handleParams);
 quickReplayButton=actionButton("↺",this::quickReplayAction,0xcc182334);quickReplayButton.setContentDescription("Repetición rápida");quickReplayButton.setTextSize(19);FrameLayout.LayoutParams quickParams=new FrameLayout.LayoutParams(dp(76),dp(44),Gravity.RIGHT|Gravity.BOTTOM);quickParams.setMargins(0,0,dp(8),dp(12));drawerRoot.addView(quickReplayButton,quickParams);quickReplayButton.setVisibility(View.GONE);
 buildQuickDock();
 controlDrawer=new DrawerPanel();controlDrawer.setOrientation(1);controlDrawer.setBackgroundColor(0xff0d1118);controlDrawer.setPadding(dp(8),dp(5),dp(8),dp(5));controlDrawer.setClickable(true);
 drawerPopup=new PopupWindow(controlDrawer,dp(300),-1,true);drawerPopup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xff0d1118));drawerPopup.setTouchable(true);drawerPopup.setOutsideTouchable(true);drawerPopup.setAnimationStyle(0);drawerPopup.setElevation(dp(12));drawerPopup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
 drawerPopup.setOnDismissListener(()->{drawerOpen=false;drawerHandle.setVisibility(View.VISIBLE);updateLiveBadge();});
 LinearLayout header=row();controlDrawer.addView(header);TextView title=text("CUERVOS TV · BETA PRO",12);title.setTextColor(0xff9caec6);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));Button close=button("›",()->setDrawerOpen(false));close.setTextSize(20);close.setContentDescription("Ocultar controles");header.addView(close,new LinearLayout.LayoutParams(dp(44),dp(38)));
 LinearLayout modes=row();controlDrawer.addView(modes);modeToggle=button(advancedView?"Modo avanzado":"Modo simple",()->{advancedView=!advancedView;getSharedPreferences("settings",MODE_PRIVATE).edit().putBoolean("advancedView",advancedView).apply();modeToggle.setText(advancedView?"Modo avanzado":"Modo simple");applyMenuMode();});add(modes,modeToggle);add(modes,button("Vista limpia",()->{setDrawerOpen(false);setCleanView(true);}));
 status=text("CUERVOS TV  •  Cámara pendiente",12);controlDrawer.addView(status);networkInfo=text("",11);networkInfo.setTextColor(0xffb7c8da);controlDrawer.addView(networkInfo);
 ScrollView scroll=new ScrollView(this);drawerScroll=scroll;scroll.setFillViewport(false);controlDrawer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);scroll.addView(panel);
 score=text("",19);panel.addView(score);clock=text("",16);clock.setTextColor(0xffd6e5f6);panel.addView(clock);
 LinearLayout fast=row();panel.addView(fast);add(fast,actionButton("Gol local",()->addGoal(true),0xff9d2635));add(fast,actionButton("Gol visita",()->addGoal(false),0xff205e8a));
 LinearLayout correction=row();panel.addView(correction);add(correction,button("Local −",()->correctGoal(true)));add(correction,button("Visita −",()->correctGoal(false)));
 LinearLayout controls=row();panel.addView(controls);add(controls,actionButton("Reloj ▶/Ⅱ",this::toggleClock,0xff1d694e));periodQuick=button("1T / 2T",this::quickPeriod);add(controls,periodQuick);
 live=actionButton("Transmitir",this::dockLiveAction,0xffb51e38);stack(panel,live);
 LinearLayout direct=menuSection(panel,"DIRECTO Y CÁMARA");rehearsalButton=actionButton("Modo de ensayo",this::rehearsalDialog,0xff315d88);stack(direct,rehearsalButton);
 LinearLayout lr=row();direct.addView(lr);add(lr,button("Cámara",()->{if(camera.isOnPreview()||camera.isStreaming()){try{camera.switchCamera();updateZoomLabel();}catch(Exception e){say("No se pudo cambiar de cámara");}}}));mic=button("Micrófono ON",()->{muted=!muted;applyMute();});add(lr,mic);
 LinearLayout zr=row();direct.addView(zr);add(zr,button("Zoom −",()->changeZoom(-0.25f)));zoomReset=button("1.0×",()->changeZoom(0f));add(zr,zoomReset);add(zr,button("Zoom +",()->changeZoom(0.25f)));stack(direct,button("Ajustes de imagen",this::cameraDialog));stack(direct,button("Encuadre de pantalla",this::previewAspectDialog));stack(direct,actionButton("Facebook Connect",this::facebookConnectDialog,0xff1877f2));stack(direct,button("RTMPS manual y calidad",this::serverDialog));stack(direct,button("Lista previa al directo",()->preflight(false)));stack(direct,button("Estado de transmisión",this::connectionDialog));
 LinearLayout match=menuSection(panel,"PARTIDO Y MARCADOR");stack(match,button("Tiempo · ajuste de reloj",this::periodDialog));stack(match,button("Equipos y diseño",this::teamsDialog));stack(match,button("Posición, tamaño y colores",this::appearanceDialog));stack(match,button("Personalización avanzada",this::advancedScoreDialog));stack(match,button("Eventos y tarjetas",this::eventsDialog));stack(match,button("Estadísticas",this::statsDialog));stack(match,button("Alineaciones",this::lineupsDialog));stack(match,button("Tanda de penaltis",this::penaltiesDialog));stack(match,button("Perfiles de equipos",this::profilesDialog));stack(match,button("Reiniciar partido",()->new AlertDialog.Builder(this).setMessage("¿Reiniciar goles, reloj, estadísticas y penaltis? Se conservan equipos, alineaciones y diseño.").setNegativeButton("Cancelar",null).setPositiveButton("Reiniciar",(d,w)->{a=b=0;elapsed=0;ticking=false;period=0;resetMatchStats();clearGraphics();refresh();saveMatch();}).show()));
 LinearLayout media=menuSection(panel,"GRABACIONES Y REPETICIONES");recordButton=actionButton("Grabar MP4",this::recordDialog,0xff7c2638);stack(media,recordButton);stack(media,button("Biblioteca de grabaciones",()->recordingsDialog(false)));stack(media,button("Jugadas destacadas / resumen",this::highlightsDialog));stack(media,button("Repeticiones · estudio",this::replayDialog));instantButton=actionButton("Repetición instantánea",this::instantDialog,0xffa51d32);stack(media,instantButton);
 LinearLayout graphics=menuSection(panel,"IDENTIDAD Y PATROCINIOS");stack(graphics,button("Centro de patrocinadores",this::sponsorsCenter));stack(graphics,button("Marca de agua",this::watermarkDialog));stack(graphics,button("Escudos y logotipo",this::logosDialog));stack(graphics,button("Presentación del partido",this::presentationDialog));stack(graphics,button("Animaciones TV",this::animationDialog));stack(graphics,button("Quitar gráfico / publicidad",()->{finishReplay("");clearGraphics();refresh();}));
 LinearLayout history=menuSection(panel,"HISTORIAL Y EXPORTACIÓN");stack(history,button("Historial de partidos",this::historyDialog));stack(history,button("Guardar resultado actual",this::archiveResult));stack(history,button("Exportar resultados CSV",this::exportResults));
 LinearLayout settings=menuSection(panel,"AJUSTES Y SOPORTE");stack(settings,actionButton("Planes FREE y PRO · beta",this::plansDialog,0xff855b21));stack(settings,actionButton("Validación de lanzamiento",this::validationDialog,0xff315d88));stack(settings,button("Rendimiento y diagnóstico",this::performanceDialog));stack(settings,button("Reporte técnico local",this::diagnosticsDialog));stack(settings,button("Configuraciones favoritas",this::favoritesDialog));stack(settings,button("Bienvenida y tutorial",this::welcomeDialog));stack(settings,button("Restablecer ajustes",this::resetSettingsDialog));stack(settings,button("Privacidad y permisos",this::privacyDialog));stack(settings,button("Términos de uso beta",this::termsDialog));stack(settings,button("Eliminación de datos",this::dataDialog));
 drawerRoot.addOnLayoutChangeListener((v,l,t,rr,bb,ol,ot,orr,obb)->{int width=rr-l,height=bb-t;if(width<=0||height<=0)return;drawerWidth=Math.min(dp(360),Math.min(Math.max(dp(270),Math.round(width*.40f)),Math.round(width*.57f)));if(drawerPopup.isShowing())drawerPopup.update(drawerWidth,height);});
 applyMenuMode();refresh();updateDock();askPermissions();}
 private LinearLayout menuSection(LinearLayout parent,String title){
  LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setVisibility(View.GONE);menuSections.add(content);Button header=actionButton(title+"  +",()->{int index=menuSections.indexOf(content);openMenuSection(activeSection==index?-1:index,false);},0xff263142);menuHeaders.add(header);menuTitles.add(title);header.setTextSize(12);stack(parent,header);parent.addView(content,new LinearLayout.LayoutParams(-1,-2));return content;
 }
 private Button dockButton(String label,String description,Runnable action,int color){
  Button b=actionButton(label,action,color);b.setTextSize(12);b.setContentDescription(description);b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));return b;
 }
 private void dockAdd(LinearLayout parent,Button b){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);lp.setMargins(dp(2),dp(2),dp(2),dp(2));parent.addView(b,lp);
 }
 private void buildQuickDock(){
  quickDock=new LinearLayout(this);quickDock.setOrientation(1);quickDock.setPadding(dp(5),dp(3),dp(5),dp(3));quickDock.setBackgroundColor(0xd9101722);
  FrameLayout.LayoutParams dockParams=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);drawerRoot.addView(quickDock,dockParams);
  quickScoreBar=row();quickDock.addView(quickScoreBar);dockAdd(quickScoreBar,dockButton("Local +","Añadir gol local",()->addGoal(true),0xff9d2635));dockAdd(quickScoreBar,dockButton("Local −","Corregir gol local",()->correctGoal(true),0xff263142));
  dockClock=dockButton("Reloj","Iniciar o pausar reloj",this::toggleClock,0xff1d694e);dockAdd(quickScoreBar,dockClock);dockAdd(quickScoreBar,dockButton("Visita −","Corregir gol visitante",()->correctGoal(false),0xff263142));dockAdd(quickScoreBar,dockButton("Visita +","Añadir gol visitante",()->addGoal(false),0xff205e8a));quickScoreBar.setVisibility(View.GONE);
  LinearLayout nav=row();quickDock.addView(nav);
  dockLive=dockButton("● DIRECTO","Iniciar o detener transmisión",this::dockLiveAction,0xffb51e38);dockAdd(nav,dockLive);
  Button scoreTab=dockButton("Marcador","Mostrar controles rápidos del marcador",()->{quickScoreOpen=!quickScoreOpen;updateDock();},0xff263142);scoreTab.setOnLongClickListener(v->{openMenuSection(1,true);return true;});dockAdd(nav,scoreTab);
  dockReplay=dockButton("Repetir","Repeticiones",this::dockReplayAction,0xff263142);dockAdd(nav,dockReplay);
  dockAdd(nav,dockButton("Diseño","Identidad y patrocinadores",()->openMenuSection(3,true),0xff263142));
  dockAdd(nav,dockButton("Más","Todos los ajustes",()->{openMenuSection(-1,true);},0xff263142));
  dockAdd(nav,dockButton("Ocultar","Ocultar controles locales",()->setCleanView(true),0xff263142));
  LinearLayout extra=row();quickDock.addView(extra);extra.setTag("advancedDock");
  dockMic=dockButton("Mic ON","Activar o silenciar micrófono",()->{muted=!muted;applyMute();updateDock();},0xff263142);dockAdd(extra,dockMic);
  dockRecord=dockButton("Grabar","Iniciar o detener grabación local",()->recordDialog(),0xff7c2638);dockAdd(extra,dockRecord);
  dockAdd(extra,dockButton("Cámara","Cambiar cámara",()->{if(camera!=null&&(camera.isOnPreview()||camera.isStreaming()))try{camera.switchCamera();updateZoomLabel();}catch(Exception e){say("No se pudo cambiar de cámara");}},0xff263142));
  dockAdd(extra,dockButton("Media","Grabaciones y repeticiones",()->openMenuSection(2,true),0xff263142));
  dockAdd(extra,dockButton("Evento","Eventos y tarjetas",this::eventsDialog,0xff263142));
  dockAdd(extra,dockButton("Publicidad","Centro de patrocinadores",this::sponsorsCenter,0xff263142));
 }
 private void dockLiveAction(){
  if(rehearsal){rehearsalDialog();return;}
  if(connecting||camera!=null&&camera.isStreaming()){
   new AlertDialog.Builder(this).setTitle("Finalizar directo").setMessage("¿Detener la transmisión actual?").setNegativeButton("Continuar",null).setPositiveButton("Detener",(d,w)->stop("Transmisión finalizada")).show();
  }else confirmStart();
 }
 private void dockReplayAction(){if(replayActive||rehearsal||quickReplay&&sessionRequested&&camera!=null&&camera.isStreaming()&&!connecting)quickReplayAction();else openMenuSection(2,true);}
 private void setCleanView(boolean value){cleanView=value;if(value)setDrawerOpen(false);updateDock();updateQuickReplayButton();}
 private void updateDock(){
  if(quickDock==null)return;
  quickDock.setVisibility(active&&!drawerOpen&&!cleanView?View.VISIBLE:View.GONE);
  quickScoreBar.setVisibility(quickScoreOpen?View.VISIBLE:View.GONE);
  View extra=quickDock.findViewWithTag("advancedDock");if(extra!=null)extra.setVisibility(advancedView?View.VISIBLE:View.GONE);
  boolean streaming=camera!=null&&camera.isStreaming(),recording=camera!=null&&camera.isRecording();
  String liveText=rehearsal?"Ensayo":connecting?"Cancelar":streaming?"■ DETENER":"● DIRECTO";if(!liveText.contentEquals(dockLive.getText()))dockLive.setText(liveText);
  String replayText=replayActive?"■ Volver":freePlanTest?"Repetir · PRO":"Repetir";if(!replayText.contentEquals(dockReplay.getText()))dockReplay.setText(replayText);
  String clockText=ticking?"Ⅱ Reloj":"▶ Reloj";if(!clockText.contentEquals(dockClock.getText()))dockClock.setText(clockText);
  String micText=muted?"Mic OFF":"Mic ON";if(!micText.contentEquals(dockMic.getText()))dockMic.setText(micText);
  String recText=recording?"■ REC":"Grabar";if(!recText.contentEquals(dockRecord.getText()))dockRecord.setText(recText);
  if(drawerHandle!=null){String handleText=cleanView?"☰":"‹";if(!handleText.contentEquals(drawerHandle.getText())){drawerHandle.setText(handleText);drawerHandle.setContentDescription(cleanView?"Mostrar controles":"Abrir menú");}}
 }
 private void applyMenuMode(){if(menuHeaders.isEmpty())return;for(int n=0;n<menuHeaders.size();n++){boolean visible=true;menuHeaders.get(n).setVisibility(visible?View.VISIBLE:View.GONE);if(!visible)menuSections.get(n).setVisibility(View.GONE);}updateDock();}
 private void openMenuSection(int index,boolean open){
  if(open){cleanView=false;setDrawerOpen(true);}
  activeSection=index;for(int n=0;n<menuSections.size();n++){boolean selected=n==index;menuSections.get(n).setVisibility(selected?View.VISIBLE:View.GONE);menuHeaders.get(n).setText(menuTitles.get(n)+(selected?"  −":"  +"));}
  applyMenuMode();if(index>=0&&index<menuHeaders.size()&&drawerScroll!=null){final Button target=menuHeaders.get(index);drawerScroll.post(()->{if(drawerOpen)drawerScroll.smoothScrollTo(0,target.getTop());});}else if(drawerScroll!=null)drawerScroll.scrollTo(0,0);
 }
 private void setDrawerOpen(boolean open){
  if(drawerPopup==null||drawerOpen==open)return;
  if(open)cleanView=false;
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
  if(liveBadge==null)return;boolean streaming=camera!=null&&camera.isStreaming();boolean recording=camera!=null&&camera.isRecording();
  boolean show=!drawerOpen&&(rehearsal||recording||replayActive||(sessionRequested&&(connecting||streaming)));
  liveBadge.setText(rehearsal?(replayActive?"ENSAYO · REPETICIÓN":"ENSAYO · SIN EMISIÓN"):replayActive?"REPETICIÓN":retrying?"RECONECTANDO "+retryCount+"/3":connecting?"CONECTANDO":streaming?"● RTMPS · "+streamTime()+(recording?" · REC":""):recording?"● REC "+recordTime():"");
  liveBadge.setBackgroundColor(rehearsal?0xee315d88:connecting?0xee855b21:0xe8a51d32);liveBadge.setVisibility(show?View.VISIBLE:View.GONE);updateDock();updateQuickReplayButton();
 }
 @Override public void onBackPressed(){if(drawerOpen){setDrawerOpen(false);return;}if(cleanView){setCleanView(false);return;}if(quickScoreOpen){quickScoreOpen=false;updateDock();return;}if(connecting||(camera!=null&&(camera.isStreaming()||camera.isRecording()))||replayActive){setDrawerOpen(true);return;}super.onBackPressed();}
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
 private void applyPreviewAspect(){if(preview!=null)preview.setAspectRatioMode(com.pedro.encoder.utils.gl.AspectRatioMode.Adjust);}
 private void previewAspectDialog(){new AlertDialog.Builder(this).setTitle("Encuadre seguro").setMessage("Se muestra el vídeo completo 16:9, incluidos marcador, patrocinadores y emblema. En pantallas más anchas pueden quedar franjas laterales. El recorte de pantalla completa queda desactivado hasta validar una vista independiente del vídeo producido.").setPositiveButton("Cerrar",null).show();}
 private void fullScreen(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);}
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)fullScreen();}
 private void restoreMatch(){android.content.SharedPreferences p=getSharedPreferences("match",MODE_PRIVATE);home=team(p.getString("home","LOCAL"),"LOCAL");away=team(p.getString("away","VISITA"),"VISITA");a=Math.max(0,Math.min(99,p.getInt("homeScore",0)));b=Math.max(0,Math.min(99,p.getInt("awayScore",0)));style=Math.max(0,Math.min(DESIGNS.length-1,p.getInt("style",0)));elapsed=Math.max(0L,p.getLong("elapsed",0L));ticking=false;period=clamp(p.getInt("period",0),0,PERIODS.length-1);homeColor=clamp(p.getInt("homeColor",0),0,COLORS.length-1);awayColor=clamp(p.getInt("awayColor",4),0,COLORS.length-1);position=clamp(p.getInt("position",0),0,5);scalePercent=clamp(p.getInt("scalePercent",100),50,150);visibleScore=p.getBoolean("visibleScore",true);showPeriod=p.getBoolean("showPeriod",true);showSponsor=p.getBoolean("showSponsor",false);autoGoal=p.getBoolean("autoGoal",true);sponsor=p.getString("sponsor","");adTheme=clamp(p.getInt("adTheme",0),0,2);autoReconnect=getSharedPreferences("settings",MODE_PRIVATE).getBoolean("autoReconnect",true);for(int t=0;t<2;t++){for(int i=0;i<STAT_NAMES.length;i++)stats[t][i]=clamp(p.getInt("stat_"+t+"_"+i,0),0,999);String kicks=p.getString("pen_"+t,"");penalties[t]=kicks!=null&&kicks.matches("[GF]{0,20}")?kicks:"";lineups[t]=p.getString("lineup_"+t,"");}quality=Math.max(0,Math.min(2,getSharedPreferences("settings",MODE_PRIVATE).getInt("quality",1)));}
 private void saveMatch(){if(rehearsal)return;android.content.SharedPreferences.Editor edit=getSharedPreferences("match",MODE_PRIVATE).edit().putString("home",home).putString("away",away).putInt("homeScore",a).putInt("awayScore",b).putInt("style",style).putInt("period",period).putInt("homeColor",homeColor).putInt("awayColor",awayColor).putInt("position",position).putInt("scalePercent",scalePercent).putBoolean("visibleScore",visibleScore).putBoolean("showPeriod",showPeriod) .putBoolean("showSponsor",showSponsor).putBoolean("autoGoal",autoGoal).putString("sponsor",sponsor).putLong("elapsed",elapsed+(ticking?SystemClock.elapsedRealtime()-startedAt:0L)).putInt("adTheme",adTheme);for(int t=0;t<2;t++){for(int i=0;i<STAT_NAMES.length;i++)edit.putInt("stat_"+t+"_"+i,stats[t][i]);edit.putString("pen_"+t,penalties[t]).putString("lineup_"+t,lineups[t]);}edit.apply();}
 private void open(String page){if(busyStudio()||rehearsal){say("Consulta el documento fuera de una sesión");return;}try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://cuervostv.github.io/Cuervos-tv-legal/"+page)));}catch(android.content.ActivityNotFoundException e){say("No hay navegador disponible");}}
 private void privacyDialog(){
  LinearLayout l=dialogBox();l.addView(text("Aviso de privacidad de la beta 0.9.0",18));
  l.addView(text("Cámara y micrófono: se usan para la vista previa, grabación y transmisión que inicies. Los permisos pueden revocarse en Ajustes de Android. No se solicitan contactos ni ubicación.\n\nTransmisión: al iniciar un directo autorizado, el vídeo y el audio habilitado se envían a Facebook mediante RTMPS. Facebook trata ese contenido conforme a sus propios términos. La clave se mantiene en memoria y no se guarda en preferencias.\n\nDatos locales: resultados, equipos, escudos, ajustes y clips permanecen en el almacenamiento de la app. La memoria de repetición es opcional y no contiene audio. Los clips guardados permanecen hasta su eliminación. Las exportaciones salen del almacenamiento privado por elección del usuario.\n\nDiagnóstico: el reporte técnico es local y su exportación es voluntaria. No hay compras reales, cuentas propias ni publicidad de terceros integrada en esta beta.",14));
  ScrollView sc=new ScrollView(this);sc.addView(l);new AlertDialog.Builder(this).setTitle("Privacidad y permisos").setView(sc).setNegativeButton("Cerrar",null).setNeutralButton("Aviso web",(d,w)->open("privacidad.html")).setPositiveButton("Gestionar permisos",(d,w)->{if(busyStudio()||rehearsal){say("Finaliza la sesión antes de abrir Ajustes");return;}try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}catch(Exception e){say("Abre Ajustes de Android");}}).show();
 }
 private void termsDialog(){
  LinearLayout l=dialogBox();l.addView(text("Condiciones de uso de prueba",18));l.addView(text("Usa CUERVOS TV solo para eventos que tengas derecho a grabar y retransmitir. Respeta la privacidad, los derechos de imagen, propiedad intelectual y reglas del organizador y la plataforma. No compartas claves privadas.\n\nLa aplicación es una beta: pueden existir fallos, interrupciones o pérdidas de archivos. Comprueba el audio y vídeo en el receptor antes de un evento y conserva copias de tus grabaciones importantes.\n\nFREE y PRO son modalidades de prueba sin compras ni renovaciones. El precio mostrado es una propuesta; no hay contratación comercial. La publicación comercial requiere revisión y datos reales del responsable.",14));ScrollView sc=new ScrollView(this);sc.addView(l);new AlertDialog.Builder(this).setTitle("Términos de uso beta").setView(sc).setPositiveButton("Cerrar",null).show();
 }
 private void dataDialog(){
  if(busyStudio()||rehearsal){say("Gestiona tus datos fuera de una sesión");return;}
  LinearLayout l=dialogBox();l.addView(text("Puedes borrar clips individuales desde la biblioteca. Para eliminar preferencias, historial, escudos y archivos privados, usa Ajustes de Android > Aplicaciones > CUERVOS TV > Almacenamiento > Borrar datos. Esta acción es irreversible. No borra exportaciones externas ni vídeos publicados en Facebook.",14));l.addView(button("Abrir biblioteca MP4",()->recordingsDialog(false)));l.addView(button("Borrar clave de transmisión de memoria",()->{if(busyStudio()||rehearsal)return;endpoint="";say("Clave eliminada");}));l.addView(button("Abrir instrucciones web",()->open("eliminacion.html")));new AlertDialog.Builder(this).setTitle("Eliminación de datos").setView(l).setPositiveButton("Cerrar",null).show();
 }
 private void say(String s){if(status!=null)status.setText("CUERVOS TV  •  "+s);updateLiveBadge();}
 private boolean permitted(){return checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;}
 private void askPermissions(){if(permitted())return;new AlertDialog.Builder(this).setTitle("Permisos de cámara y micrófono").setMessage("CUERVOS TV necesita cámara y micrófono para la vista previa y las funciones de producción. No inicia una transmisión ni guarda una grabación automáticamente. Puedes cancelar o gestionar los permisos desde Ajustes de Android.").setNegativeButton("Ahora no",null).setPositiveButton("Continuar",(d,w)->requestPermissions(new String[]{Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO},10)).show();}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(permitted()){startPreview();if(!welcomeShown&&!studio().getBoolean("welcomeDone",false)){welcomeShown=true;welcomeDialog();}}else say("Autoriza cámara y micrófono en Ajustes");}
 @Override protected void onResume(){super.onResume();active=true;handler.removeCallbacks(ticker);handler.post(ticker);startPreview();updateDock();handler.postDelayed(()->{if(active&&permitted()&&!welcomeShown&&!studio().getBoolean("welcomeDone",false)){welcomeShown=true;welcomeDialog();}},500);}
 @Override protected void onPause(){active=false;handler.removeCallbacks(ticker);updateDock();setDrawerOpen(false);finishReplay("");finishRecording(false);if(rehearsal)endRehearsal();saveMatch();clearGraphics();stop("Cámara pausada");if(camera!=null&&camera.isOnPreview())camera.stopPreview();overlay=null;super.onPause();}
 @Override protected void onDestroy(){handler.removeCallbacks(ticker);handler.removeCallbacks(connectionWatch);handler.removeCallbacks(replayTimeout);disableInstant();finishReplay("");finishRecording(false);setDrawerOpen(false);libraryGeneration++;thumbnailWorker.shutdownNow();super.onDestroy();}
 @Override public void surfaceCreated(SurfaceHolder h){surface=true;startPreview();}
 @Override public void surfaceChanged(SurfaceHolder h,int f,int w,int z){startPreview();}
 @Override public void surfaceDestroyed(SurfaceHolder h){surface=false;finishReplay("");finishRecording(false);if(rehearsal)endRehearsal();stop("Vista cerrada");if(camera!=null&&camera.isOnPreview())camera.stopPreview();overlay=null;}
 private void startPreview(){if(camera==null||!surface||!active||!permitted()||camera.isOnPreview()||camera.isStreaming())return;try{camera.startPreview(camera.getCameraFacing(),1280,720,30,0);attachOverlay();updateZoomLabel();say("Vista previa");}catch(Exception e){noteDiagnostic("PREVIEW_FAILED");say("Cámara no disponible");}}
 private int seconds(){return (int)((elapsed+(ticking?SystemClock.elapsedRealtime()-startedAt:0))/1000);}
 private String time(){int s=seconds();return String.format(Locale.US,"%02d:%02d",s/60,s%60);}
 private void refresh(){score.setText(home+"  "+a+" : "+b+"  "+away);clock.setText(PERIODS[period]+"  ·  "+time());if(periodQuick!=null)periodQuick.setText(PERIODS[period]+" ↔");if(overlay!=null&&!replayActive){updateOverlay();applyWatermarkFilter();}updateDock();}
 private void attachOverlay(){overlay=new ImageObjectFilterRender();updateOverlay();camera.getGlInterface().clearFilters();camera.getGlInterface().addFilter(overlay);watermarkFilter=new ImageObjectFilterRender();watermarkFilter.setImage(watermarkBitmap.copy(Bitmap.Config.ARGB_8888,false));applyWatermarkFilter();camera.getGlInterface().addFilter(watermarkFilter);}
 private void applyWatermarkFilter(){if(watermarkFilter==null)return;float w=mandatoryWatermark()?12:watermarkSize;float h=w*16f/9f*watermarkBitmap.getHeight()/watermarkBitmap.getWidth();int corner=mandatoryWatermark()?1:watermarkCorner;watermarkFilter.setScale(w,h);watermarkFilter.setPosition(corner%2==0?2:98-w,corner<2?2:98-h);watermarkFilter.setAlpha(watermarkEnabled()?(mandatoryWatermark()?.75f:watermarkOpacity/100f):0f);}
 private Bitmap transparentEmblem(Bitmap source){int w=source.getWidth(),h=source.getHeight();float factor=Math.min(1f,512f/Math.max(w,h));Bitmap small=Bitmap.createScaledBitmap(source,Math.max(1,Math.round(w*factor)),Math.max(1,Math.round(h*factor)),true);w=small.getWidth();h=small.getHeight();int[] pixels=new int[w*h],queue=new int[w*h];boolean[] seen=new boolean[w*h];small.getPixels(pixels,0,w,0,0,w,h);int tail=0;for(int i=0;i<pixels.length;i++){if(i<w||i>=w*(h-1)||i%w==0||i%w==w-1){seen[i]=true;queue[tail++]=i;}}for(int front=0;front<tail;front++){int i=queue[front],v=pixels[i];if(Math.max(Color.red(v),Math.max(Color.green(v),Color.blue(v)))>35)continue;pixels[i]=0;int x=i%w;int[] ns={x>0?i-1:-1,x<w-1?i+1:-1,i-w,i+w};for(int n:ns)if(n>=0&&n<pixels.length&&!seen[n]){seen[n]=true;queue[tail++]=n;}}int l=w,t=h,r=-1,b=-1;for(int i=0;i<pixels.length;i++)if(Color.alpha(pixels[i])>0){l=Math.min(l,i%w);r=Math.max(r,i%w);t=Math.min(t,i/w);b=Math.max(b,i/w);}Bitmap out=Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);if(r>=l&&b>=t)return Bitmap.createBitmap(out,l,t,r-l+1,b-t+1);return out;}
 private void updateOverlay(){
  long now=SystemClock.elapsedRealtime();
  boolean ad=advertUntil>now,event=eventUntil>now,graphic=matchGraphicUntil>now;
  boolean penMode=period==6&&visibleScore&&!ad&&!event&&!graphic;
  Bitmap img=visibleScore&&!ad&&!graphic?(penMode?renderPenalties():renderScore(style,home,away)):null;
  float base=penMode?52f:style==3||style==9?25f:style==6||style==8||style==11?48f:style==5?46f:65f;
  float ratio=img==null?1f:16f/9f*img.getHeight()/img.getWidth();
  float safeMargin=Math.max(1f,scoreMargin);float limit=100f-2*safeMargin;float w=Math.min(Math.min(limit,limit/ratio),base*scalePercent/100f),h=w*ratio;
  float pulse=goalPulseStarted>0&&goalAnimation>0?1f+0.065f*(float)Math.sin(Math.PI*Math.max(0,Math.min(1,(now-goalPulseStarted)/850f))):1f;w=Math.min(Math.min(limit,limit/ratio),w*pulse);h=w*ratio;
  float x=position%3==0?safeMargin:position%3==1?(100f-w)/2:100f-safeMargin-w,y=position<3?safeMargin:100f-safeMargin-h;
  boolean composite=scoreOutline||scoreOpacity<100;
  if(!ad&&!event&&!graphic&&!composite){
   if(img==null){overlay.setImage(Bitmap.createBitmap(2,2,Bitmap.Config.ARGB_8888));overlay.setScale(1,1);overlay.setPosition(0,0);}
   else{overlay.setImage(img);overlay.setScale(w,h);overlay.setPosition(Math.max(0,x),Math.max(0,y));}
   return;
  }
  int canvasW=economy()?960:1280;Bitmap canvas=Bitmap.createBitmap(canvasW,canvasW*9/16,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(canvas);c.scale(canvasW/1280f,canvasW/1280f);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  if(ad){
   int[][] palettes={{0xff111827,0xff263752,0xff101820,0xffd6af55},{0xff360e1a,0xff7d182d,0xff14090f,0xfff9a8b8},{0xff092a32,0xff164d56,0xff081b20,0xff6ee7d5}};
   int[] palette=palettes[adTheme];c.drawColor(palette[0]);Paint grad=new Paint(Paint.ANTI_ALIAS_FLAG);grad.setShader(new LinearGradient(0,0,1280,720,new int[]{palette[0],palette[1],palette[2]},null,Shader.TileMode.CLAMP));c.drawRect(0,0,1280,720,grad);
   rect(c,p,0,0,1280,12,palette[3]);rect(c,p,0,708,1280,720,palette[3]);
   word(c,p,"CUERVOS TV  ·  PRESENTADO POR",640,80,38,1180,palette[3],true);
   if(logos[3]!=null)logo(c,p,logos[3],190,130,1090,520);
   if(!sponsor.isEmpty())word(c,p,sponsor,640,logos[3]==null?340:585,logos[3]==null?100:64,1130,Color.WHITE,true);
   word(c,p,"Gracias por apoyar el deporte",640,665,30,1180,0xffb6c7dd,false);
  }else if(graphic){drawMatchGraphic(c,p);if(animatePlates&&matchGraphic>=3){float progress=Math.min(1f,(now-plateStarted)/850f);float out=Math.max(0f,1f-(matchGraphicUntil-now)/450f);if(progress<1f||out>0f)drawBrandWipe(c,p,Math.max(1f-progress,out));}}
  else{
   if(img!=null)drawAdvancedScore(c,p,img,new RectF(x*12.8f,y*7.2f,(x+w)*12.8f,(y+h)*7.2f));

   if(event){float anim=Math.min(1f,(now-eventStarted)/350f);float offset=(1f-anim)*70f+Math.max(0,1f-(eventUntil-now)/350f)*150f;
   int top=position>=3?32:560;
   c.save();c.translate(0,position>=3?-offset:offset);
   if(goalAnimation==2&&"¡GOL!".equals(eventTitle)){
    int accent=studioColor();round(c,p,150,top,1130,top+128,12,0xf5101722);rect(c,p,150,top,1130,top+7,accent);
    logo(c,p,brandBitmap,166,top+12,315,top+120);
    word(c,p,"¡GOL!",715,top+43,58,780,Color.WHITE,true);word(c,p,eventSubtitle,715,top+96,34,780,Color.WHITE,true);
   }else{round(c,p,210,top,1070,top+120,16,0xf51a2230);round(c,p,210,top,1070,top+60,16,eventColor);
    word(c,p,eventTitle,640,top+30,46,800,Color.WHITE,true);word(c,p,eventSubtitle,640,top+90,33,800,Color.WHITE,true);}
   c.restore();}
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
  String bannerName=rotateAds&&!rotatingCurrent.isEmpty()?rotatingCurrent:sponsor;
  if(showSponsor&&(!bannerName.isEmpty()||(!rotateAds&&logos[3]!=null))){
   int sh=original||design==9?92:68;
   Bitmap combined=Bitmap.createBitmap(w,ht+sh,Bitmap.Config.ARGB_8888);Canvas cc=new Canvas(combined);cc.drawBitmap(img,0,0,null);img.recycle();
   round(cc,p,0,ht+4,w,ht+sh,12,0xee101820);if(!rotateAds)logo(cc,p,logos[3],12,ht+8,155,ht+sh-4);
   word(cc,p,bannerName.isEmpty()?"PATROCINADOR":"Presentado por "+bannerName,logos[3]==null||rotateAds?480:550,ht+sh/2f,original||design==9?40:30,logos[3]==null||rotateAds?920:780,white,true);
   return combined;
  }
  return img;
 }
 private void loadLogos(){for(int i=0;i<logos.length;i++){java.io.File f=new java.io.File(getFilesDir(),LOGO_FILES[i]);if(f.isFile())logos[i]=BitmapFactory.decodeFile(f.getAbsolutePath());}}
 private void logosDialog(){
  if(rehearsal){say("Finaliza el ensayo para modificar archivos de escudos");return;}
  if(camera.isStreaming()||connecting||camera.isRecording()||replayActive){say("Selecciona los escudos antes de transmitir o grabar");return;}
  LinearLayout l=dialogBox();String[] labels={"Logo de la liga","Escudo local","Escudo visitante","Logo patrocinador"};
  for(int i=0;i<logos.length;i++){final int n=i;l.addView(button(labels[i]+(logos[i]!=null?" ✓":""),()->{Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("image/*");try{startActivityForResult(intent,80+n);}catch(Exception e){say("No se pudo abrir el selector");}}));}
  new AlertDialog.Builder(this).setTitle("Escudos y logotipo").setView(l).setNegativeButton("Cerrar",null).setNeutralButton("Quitar todos",(d,w)->{for(int i=0;i<logos.length;i++){deleteFile(LOGO_FILES[i]);logos[i]=null;}refresh();say("Escudos eliminados");}).show();
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);if(request==191){String value=pendingDocument;pendingDocument=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&value!=null)writeLocalDocument(data.getData(),value);return;}if(request==190){if(result==RESULT_OK&&data!=null&&data.getData()!=null&&exportFile!=null)exportRecording(data.getData(),exportFile);exportFile=null;return;}int n=request-80;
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
 private void clearGraphics(){eventUntil=0;advertUntil=0;matchGraphicUntil=0;matchGraphic=0;eventTitle="";eventSubtitle="";goalPulseStarted=0;plateStarted=0;}
 private void showEvent(String title,String subtitle,int color){if(replayActive)return;advertUntil=0;matchGraphicUntil=0;matchGraphic=0;eventTitle=title;eventSubtitle=subtitle;eventColor=color;eventStarted=SystemClock.elapsedRealtime();eventUntil=eventStarted+5000;refresh();}
 private void addGoal(boolean local){
  if(local){if(a>=99)return;a++;}else{if(b>=99)return;b++;}
  if(goalAnimation>0&&!replayActive)goalPulseStarted=SystemClock.elapsedRealtime();if(autoGoal)showEvent("¡GOL!",(local?home:away)+"  ·  "+a+" – "+b,0xff176b4c);else refresh();saveMatch();
 }
 private void correctGoal(boolean local){if(local)a=Math.max(0,a-1);else b=Math.max(0,b-1);clearGraphics();refresh();saveMatch();}
 private void eventsDialog(){
  LinearLayout l=dialogBox();CheckBox auto=new CheckBox(this);auto.setText("Animación automática al sumar gol");auto.setChecked(autoGoal);auto.setOnCheckedChangeListener((v,c)->{autoGoal=c;saveMatch();});l.addView(auto);
  Spinner side=choices(new String[]{home,away},0);l.addView(side);
  EditText player=field("","Jugador o dorsal (opcional)");player.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});l.addView(player);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Eventos del partido").setView(l).setNegativeButton("Cerrar",null).create();
  String[] labels={"Tarjeta amarilla","Tarjeta roja","Cambio de jugador","Gol (solo gráfico)"};
  int[] colors={0xff886400,0xffa31627,0xff245a94,0xff176b4c};
  for(int i=0;i<labels.length;i++){final int n=i;l.addView(actionButton(labels[i],()->{String detail=(side.getSelectedItemPosition()==0?home:away);String name=player.getText().toString().trim();if(!name.isEmpty())detail+="  ·  "+name;if(n<2){int t=side.getSelectedItemPosition();stats[t][n+4]=Math.min(999,stats[t][n+4]+1);saveMatch();}showEvent(n==3?"¡GOL!":labels[n].toUpperCase(Locale.ROOT),detail,colors[n]);d.dismiss();},colors[i]));}
  l.addView(button("Quitar gráfico de inmediato",()->{clearGraphics();refresh();d.dismiss();}));d.show();
 }
 private void resetMatchStats(){for(int t=0;t<2;t++){java.util.Arrays.fill(stats[t],0);penalties[t]="";}}
 private void showMatchGraphic(int type){if(!requirePlan(PlanCatalog.Feature.PREMIUM_GRAPHICS))return;if(replayActive){say("Termina la repetición primero");return;}clearGraphics();matchGraphic=type;plateStarted=SystemClock.elapsedRealtime();matchGraphicUntil=plateStarted+(type==6?3000:type>=3?plateSeconds*1000L:10000);refresh();}
 private int penaltyGoals(int t){int n=0;for(int i=0;i<penalties[t].length();i++)if(penalties[t].charAt(i)=='G')n++;return n;}
 private Bitmap renderPenalties(){
  Bitmap bm=Bitmap.createBitmap(960,250,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(bm);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  round(c,p,0,0,960,250,18,0xf5101825);rect(c,p,0,0,960,8,0xffd6af55);
  word(c,p,"PENALES  ·  PARTIDO "+a+" – "+b,480,35,27,900,0xffe6c56f,true);
  for(int t=0;t<2;t++){float y=92+t*98;String name=t==0?home:away;logo(c,p,logos[t+1],12,y-39,86,y+39);word(c,p,name,202,y,36,220,Color.WHITE,true);word(c,p,String.valueOf(penaltyGoals(t)),885,y,67,130,Color.WHITE,true);
   int start=Math.max(0,penalties[t].length()-10),end=Math.max(5,penalties[t].length()-start);
   for(int i=0;i<end;i++){char v=i+start<penalties[t].length()?penalties[t].charAt(i+start):' ';float cx=352+i*46;p.setColor(v=='G'?0xff28ae71:v=='F'?0xffd4434b:0xff495465);c.drawCircle(cx,y,17,p);if(v!=' ')word(c,p,v=='G'?"✓":"×",cx,y,24,32,Color.WHITE,true);}
  }
  return bm;
 }
 private void penaltiesDialog(){
  LinearLayout l=dialogBox();TextView summary=text("",16);l.addView(summary);
  Runnable refreshText=()->summary.setText(home+"  "+penaltyGoals(0)+" – "+penaltyGoals(1)+"  "+away+"\nTiros: "+penalties[0].length()+" / "+penalties[1].length()+" · G=gol, F=fallo");refreshText.run();
  for(int t=0;t<2;t++){final int team=t;l.addView(text(t==0?home:away,14));LinearLayout rr=row();l.addView(rr);for(char v:new char[]{'G','F'}){final char value=v;add(rr,actionButton(v=='G'?"Anotado":"Fallado",()->{if(penalties[team].length()>=20)return;penalties[team]+=value;saveMatch();refreshText.run();refresh();},v=='G'?0xff176b4c:0xffa31627));}add(rr,button("Deshacer",()->{String p=penalties[team];if(!p.isEmpty())penalties[team]=p.substring(0,p.length()-1);saveMatch();refreshText.run();refresh();}));}
  l.addView(button("Activar marcador PEN",()->{if(ticking){elapsed+=SystemClock.elapsedRealtime()-startedAt;ticking=false;}period=6;saveMatch();refresh();}));
  l.addView(button("Reiniciar tanda",()->new AlertDialog.Builder(this).setMessage("¿Borrar solo los penaltis?").setNegativeButton("Cancelar",null).setPositiveButton("Borrar",(d,w)->{penalties[0]=penalties[1]="";saveMatch();refreshText.run();refresh();}).show()));
  ScrollView sc=new ScrollView(this);sc.addView(l);new AlertDialog.Builder(this).setTitle("Tanda de penaltis · independiente del marcador").setView(sc).setPositiveButton("Cerrar",null).show();
 }
 private void statsDialog(){
  if(!requirePlan(PlanCatalog.Feature.ADVANCED_STATS))return;
  LinearLayout l=dialogBox();l.addView(text(home+"  /  "+away,15));
  for(int i=0;i<STAT_NAMES.length;i++){final int index=i;l.addView(text(STAT_NAMES[i],13));LinearLayout rr=row();l.addView(rr);for(int t=0;t<2;t++){final int team=t;TextView value=text(String.valueOf(stats[t][i]),16);add(rr,button("−",()->{stats[team][index]=Math.max(0,stats[team][index]-1);value.setText(String.valueOf(stats[team][index]));saveMatch();}));add(rr,value);add(rr,button("+",()->{stats[team][index]=Math.min(999,stats[team][index]+1);value.setText(String.valueOf(stats[team][index]));saveMatch();}));}}
  ScrollView sc=new ScrollView(this);sc.addView(l);new AlertDialog.Builder(this).setTitle("Estadísticas manuales").setView(sc).setNegativeButton("Cerrar",null).setPositiveButton("Mostrar gráfico",(d,w)->showMatchGraphic(1)).show();
 }
 private void lineupsDialog(){
  LinearLayout l=dialogBox();Spinner side=choices(new String[]{home,away},lineupSide);l.addView(side);
  EditText roster=new EditText(this);roster.setHint("Un jugador o dorsal por línea");roster.setMinLines(4);roster.setMaxLines(11);roster.setGravity(Gravity.TOP);roster.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);roster.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(550)});l.addView(roster);l.addView(text("Usa solo nombres o dorsales autorizados para mostrarse. Las alineaciones se guardan en este teléfono.",13));
  final int[] current={lineupSide};roster.setText(lineups[current[0]]);
  side.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> parent,View v,int n,long id){if(n!=current[0]){lineups[current[0]]=cleanRoster(roster.getText().toString());current[0]=n;roster.setText(lineups[n]);saveMatch();}}public void onNothingSelected(AdapterView<?> parent){}});
  ScrollView sc=new ScrollView(this);sc.addView(l);AlertDialog d=new AlertDialog.Builder(this).setTitle("Alineaciones del partido").setView(sc).setNegativeButton("Cerrar",null).setNeutralButton("Guardar",(dialog,w)->{lineups[current[0]]=cleanRoster(roster.getText().toString());lineupSide=current[0];saveMatch();}).setPositiveButton("Mostrar",(dialog,w)->{lineups[current[0]]=cleanRoster(roster.getText().toString());lineupSide=current[0];saveMatch();showMatchGraphic(2);}).create();d.show();
 }
 private String cleanRoster(String raw){StringBuilder out=new StringBuilder();int count=0;for(String line:raw.split("\n")){String n=line.trim();if(n.isEmpty())continue;if(count++>=11)break;if(out.length()>0)out.append('\n');out.append(n.substring(0,Math.min(42,n.length())));}return out.toString();}
 private void drawMatchGraphic(Canvas c,Paint p){
  round(c,p,180,48,1100,672,20,0xf5101825);rect(c,p,180,48,1100,58,0xffd6af55);
  if(matchGraphic==1){
   word(c,p,"ESTADÍSTICAS  ·  "+time(),640,92,36,860,0xffe6c56f,true);word(c,p,home,365,150,40,310,Color.WHITE,true);word(c,p,away,915,150,40,310,Color.WHITE,true);
   for(int i=0;i<STAT_NAMES.length;i++){int y=216+i*72;round(c,p,208,y-29,1072,y+29,10,i%2==0?0xff243145:0xff1b2636);word(c,p,String.valueOf(stats[0][i]),365,y,38,240,Color.WHITE,true);word(c,p,STAT_NAMES[i].toUpperCase(Locale.ROOT),640,y,27,305,0xffb7c8da,true);word(c,p,String.valueOf(stats[1][i]),915,y,38,240,Color.WHITE,true);}
  }else if(matchGraphic>=3){drawPresentation(c,p);}
  else{
   word(c,p,"ALINEACIÓN  ·  "+(lineupSide==0?home:away),640,92,36,860,0xffe6c56f,true);logo(c,p,logos[lineupSide+1],205,120,415,330);
   String[] lines=lineups[lineupSide].isEmpty()?new String[]{"Sin jugadores registrados"}:lineups[lineupSide].split("\n");
   for(int i=0;i<Math.min(11,lines.length);i++)word(c,p,lines[i],735,146+i*44,31,650,Color.WHITE,true);
  }
 }
 private android.content.SharedPreferences studio(){return getSharedPreferences("studio",MODE_PRIVATE);}
 private void loadStudio(){
  android.content.SharedPreferences p=studio();replayDesign=clamp(p.getInt("replayDesign",0),0,2);replaySpeed=clamp(p.getInt("replaySpeed",1),0,2);replayTitle=p.getString("replayTitle","REPETICIÓN");replaySponsor=p.getBoolean("replaySponsor",false);replayStart=clamp(p.getInt("replayStart",0),0,36000);replayLength=clamp(p.getInt("replayLength",15),5,30);replayTransition=clamp(p.getInt("replayTransition",1),0,2);goalAnimation=clamp(p.getInt("goalAnimation",2),0,2);studioAccent=clamp(p.getInt("studioAccent",0),0,2);plateSeconds=clamp(p.getInt("plateSeconds",10),5,15);animatePlates=p.getBoolean("animatePlates",true);watermark=p.getBoolean("watermark",true);watermarkCorner=clamp(p.getInt("watermarkCorner",1),0,3);watermarkOpacity=clamp(p.getInt("watermarkOpacity",65),20,100);watermarkSize=clamp(p.getInt("watermarkSize",12),8,20);watermarkText=p.getString("watermarkText","CUERVOS TV");if(watermarkText==null||watermarkText.isEmpty())watermarkText="CUERVOS TV";if(watermarkText.length()>24)watermarkText=watermarkText.substring(0,24);scoreOutline=p.getBoolean("scoreOutline",false);scoreOpacity=clamp(p.getInt("scoreOpacity",100),40,100);scoreMargin=clamp(p.getInt("scoreMargin056",1),1,8);outlineColor=clamp(p.getInt("outlineColor",0),0,3);quickReplay=p.getBoolean("quickReplay",true);quickReplaySeconds=clamp(p.getInt("quickReplaySeconds",10),5,30);if(quickReplaySeconds!=5&&quickReplaySeconds!=10&&quickReplaySeconds!=15&&quickReplaySeconds!=30)quickReplaySeconds=10;ecoMode=p.getBoolean("ecoMode",false);adaptiveRate=p.getBoolean("adaptiveRate",true);
  for(int i=0;i<3;i++)rotatingSponsors[i]=p.getString("rotating"+i,"");rotateSeconds=clamp(p.getInt("rotateSeconds",15),10,60);rotateAds=false;matchTitle=p.getString("matchTitle","PARTIDO DE FÚTBOL");
 }
 private void saveStudio(){if(rehearsal)return;android.content.SharedPreferences.Editor e=studio().edit().putInt("replayDesign",replayDesign).putInt("replaySpeed",replaySpeed).putString("replayTitle",replayTitle).putBoolean("replaySponsor",replaySponsor).putInt("replayStart",replayStart).putInt("replayLength",replayLength).putInt("replayTransition",replayTransition).putInt("goalAnimation",goalAnimation).putInt("studioAccent",studioAccent).putInt("plateSeconds",plateSeconds).putBoolean("animatePlates",animatePlates).putBoolean("watermark",watermark).putInt("watermarkCorner",watermarkCorner).putInt("watermarkOpacity",watermarkOpacity).putInt("watermarkSize",watermarkSize).putString("watermarkText",watermarkText).putBoolean("scoreOutline",scoreOutline).putInt("scoreOpacity",scoreOpacity).putInt("scoreMargin056",scoreMargin).putInt("outlineColor",outlineColor).putBoolean("quickReplay",quickReplay).putInt("quickReplaySeconds",quickReplaySeconds).putBoolean("ecoMode",ecoMode).putBoolean("adaptiveRate",adaptiveRate).putInt("rotateSeconds",rotateSeconds).putString("matchTitle",matchTitle);for(int i=0;i<3;i++)e.putString("rotating"+i,rotatingSponsors[i]);e.apply();}
 private java.io.File recordingDir(){java.io.File d=new java.io.File(getFilesDir(),"recordings");d.mkdirs();return d;}
 private String recordTime(){long t=recordStarted==0?0:Math.max(0,(SystemClock.elapsedRealtime()-recordStarted)/1000);return String.format(Locale.US,"%02d:%02d",t/60,t%60);}
 private void updateRecordingLabel(){
  if(recordButton==null||camera==null)return;
  boolean recording=camera.isRecording();recordButton.setText(recording?"● Detener REC · "+recordTime():"Grabar MP4");
  if(recording&&recordingFile!=null&&recordingDir().getUsableSpace()<150L*1024*1024)finishRecording(true);
 }
 private void recordDialog(){
  if(camera.isRecording()){finishRecording(true);return;}
  if(rehearsal){say("En ensayo no se graba; usa un clip autorizado de la biblioteca");return;}
  if(thermalStatus>=4){say("Temperatura elevada; deja enfriar el dispositivo");return;}
  if(connecting||replayActive||!active||!surface||!permitted()){say("Cámara ocupada o no disponible");return;}
  new AlertDialog.Builder(this).setTitle("Grabación local").setMessage("Guarda el vídeo y los gráficos en MP4 dentro de la aplicación. Graba únicamente eventos autorizados. El micrófono mantiene su estado. Puedes exportar o borrar las grabaciones después.").setNegativeButton("Cancelar",null).setNeutralButton("Biblioteca",(d,w)->recordingsDialog(false)).setPositiveButton("Grabar",(d,w)->beginRecording()).show();
 }
 private void beginRecording(){
  enforcePlanLimits();
  if(rehearsal||!active||!surface||!permitted()||camera==null||camera.isRecording()||replayActive||connecting||instantBusy)return;
  checkDevice();if(thermalStatus>=4){say("Temperatura elevada; deja enfriar el dispositivo");return;}
  if(recordingDir().getUsableSpace()<RECORD_MIN_BYTES){say("Espacio insuficiente para grabar");return;}
  java.io.File f=new java.io.File(recordingDir(),"Cuervos_"+System.currentTimeMillis()+".mp4");
  try{
   boolean streaming=camera.isStreaming();
   if(!streaming){int[] widths={854,1280,1920},heights={480,720,1080},bits={1200000,2500000,4000000};overlay=null;if(camera.isOnPreview())camera.stopPreview();if(!camera.prepareVideo(widths[quality],heights[quality],30,bits[quality],0)||!camera.prepareAudio())throw new java.io.IOException("Video unavailable");}
   recordingFile=f;applyMute();camera.startRecord(f.getAbsolutePath());if(!streaming)attachOverlay();applyMute();recordStarted=SystemClock.elapsedRealtime();updateRecordingLabel();say("Grabación iniciada");setDrawerOpen(false);
  }catch(Exception e){try{if(camera.isRecording())camera.stopRecord();}catch(Exception ignored){}recordingFile=null;recordStarted=0;if(f.length()==0)f.delete();startPreview();noteDiagnostic("RECORD_START_FAILED");say("No se pudo iniciar la grabación");}
 }
 private void finishRecording(boolean notify){
  if(camera==null||recordingFile==null&&!camera.isRecording())return;
  java.io.File f=recordingFile;recordingFile=null;recordStarted=0;boolean ok=true;
  try{if(camera.isRecording())camera.stopRecord();}catch(Exception e){ok=false;}
  if(f!=null&&f.length()==0)f.delete();
  if(notify){if(!camera.isOnPreview()&&active&&surface)startPreview();say(ok&&f!=null&&f.length()>0?"MP4 guardado en biblioteca":"No se pudo confirmar el MP4");}
  updateRecordingLabel();updateLiveBadge();
 }
 private java.io.File[] clips(){java.io.File[] f=recordingDir().listFiles(x->x.isFile()&&x.getName().endsWith(".mp4")&&x.length()>0&&(recordingFile==null||!x.equals(recordingFile)));if(f==null)return new java.io.File[0];java.util.Arrays.sort(f,(a,b)->Long.compare(b.lastModified(),a.lastModified()));return f;}
 private void recordingsDialog(boolean replay){libraryPage(replay,0);}
 private void highlightsDialog(){
  if(!requirePlan(PlanCatalog.Feature.HIGHLIGHT_SUMMARY))return;
  if(replayActive||instantBusy){say("Finaliza la repetición actual");return;}
  java.io.File[] all=clips();java.util.ArrayList<java.io.File> list=new java.util.ArrayList<>();for(java.io.File f:all)if(f.getName().startsWith("jugada_"))list.add(f);
  java.util.Collections.reverse(list);if(list.isEmpty()){new AlertDialog.Builder(this).setTitle("Jugadas destacadas").setMessage("Activa la memoria de jugadas y el guardado durante un directo autorizado. Las repeticiones guardadas aparecen aquí y en la biblioteca MP4.").setPositiveButton("Cerrar",null).show();return;}
  String[] names=new String[list.size()];boolean[] checked=new boolean[list.size()];for(int i=0;i<list.size();i++){names[i]="Jugada "+(i+1)+" · "+new java.text.SimpleDateFormat("dd/MM HH:mm:ss",Locale.US).format(new java.util.Date(list.get(i).lastModified()));}
  new AlertDialog.Builder(this).setTitle("Selecciona jugadas para el resumen").setMultiChoiceItems(names,checked,(d,n,v)->checked[n]=v).setNegativeButton("Cerrar",null).setNeutralButton("Administrar",(d,w)->recordingsDialog(false)).setPositiveButton("Reproducir",(d,w)->{if(replayActive||instantBusy||camera==null||camera.isRecording()||connecting||!active||!surface)return;summaryQueue.clear();for(int i=0;i<checked.length;i++)if(checked[i])summaryQueue.add(list.get(i));if(summaryQueue.isEmpty()){say("Selecciona al menos una jugada");return;}summaryRunning=true;setDrawerOpen(false);playNextHighlight();}).show();
 }
 private void playNextHighlight(){if(!summaryRunning)return;if(!active||!surface||connecting||camera==null||camera.isRecording()||thermalStatus>=3){summaryRunning=false;summaryQueue.clear();say("Resumen interrumpido");return;}java.io.File f=summaryQueue.poll();while(f!=null&&(!f.isFile()||f.length()==0))f=summaryQueue.poll();if(f==null){summaryRunning=false;say("Resumen finalizado");return;}beginReplay(f,0,70);if(!replayActive){summaryRunning=false;summaryQueue.clear();say("Resumen interrumpido");}}

 private void libraryPage(boolean replay,int page){
  java.io.File[] f=clips();if(f.length==0){new AlertDialog.Builder(this).setTitle("Biblioteca MP4").setMessage("Todavía no hay grabaciones finalizadas. Graba una jugada autorizada y detén la grabación para guardarla.").setPositiveButton("Cerrar",null).show();return;}
  final int start=Math.max(0,Math.min(page,(f.length-1)/8))*8;final int generation=++libraryGeneration;thumbnailWorker.getQueue().clear();
  LinearLayout l=dialogBox();l.addView(text("Grabaciones "+(start+1)+"–"+Math.min(start+8,f.length)+" de "+f.length,13));ScrollView sc=new ScrollView(this);sc.addView(l);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(replay?"Seleccionar clip":"Biblioteca de grabaciones").setView(sc).setNegativeButton("Cerrar",null).create();
  dialog.setOnDismissListener(d->{if(libraryGeneration==generation){libraryGeneration++;thumbnailWorker.getQueue().clear();}});
  for(int n=start;n<Math.min(start+8,f.length);n++){
   final java.io.File file=f[n];LinearLayout item=row();ImageView thumb=new ImageView(this);thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);thumb.setBackgroundColor(0xff263142);item.addView(thumb,new LinearLayout.LayoutParams(dp(96),dp(56)));String name=new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss",Locale.US).format(new java.util.Date(file.lastModified()))+" · "+String.format(Locale.US,"%.1f MB",file.length()/1048576.0);Button select=button(name,()->{dialog.dismiss();if(replay)confirmReplay(file);else recordingActions(file,name);});select.setTextSize(12);item.addView(select,new LinearLayout.LayoutParams(0,dp(58),1));stack(l,item);
   if(!busyStudio()&&!replayActive)thumbnailWorker.execute(()->{if(generation!=libraryGeneration||Thread.currentThread().isInterrupted())return;android.media.MediaMetadataRetriever mmr=new android.media.MediaMetadataRetriever();Bitmap bitmap=null;String duration="";try{mmr.setDataSource(file.getAbsolutePath());String ms=mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);if(ms!=null){long sec=Long.parseLong(ms)/1000;duration=String.format(Locale.US,"\n%02d:%02d",sec/60,sec%60);}if(Build.VERSION.SDK_INT>=27)bitmap=mmr.getScaledFrameAtTime(0,android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,240,135);}catch(Exception ignored){}finally{try{mmr.release();}catch(Exception ignored){}}final Bitmap image=bitmap;final String info=duration;runOnUiThread(()->{if(generation!=libraryGeneration||isFinishing()){if(image!=null)image.recycle();return;}if(image!=null)thumb.setImageBitmap(image);select.setText(name+info);});});
  }
  LinearLayout nav=row();if(start>0)add(nav,button("Anterior",()->{dialog.dismiss();libraryPage(replay,start/8-1);}));if(start+8<f.length)add(nav,button("Siguiente",()->{dialog.dismiss();libraryPage(replay,start/8+1);}));l.addView(nav);l.addView(text("Miniaturas locales cuando el dispositivo es compatible. Se omite su carga durante una sesión activa para ahorrar recursos.",12));dialog.show();
 }
 private void recordingActions(java.io.File file,String name){
  new AlertDialog.Builder(this).setTitle(name).setItems(new String[]{"Reproducir con gráfica","Exportar MP4","Borrar grabación"},(dd,k)->{
   if(!file.isFile()){say("Grabación no disponible");return;}if(k==0)confirmReplay(file);
   else if(k==1){if(rehearsal||busyStudio()){say("Exporta después de finalizar la sesión");return;}exportFile=file;Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.setType("video/mp4");intent.addCategory(Intent.CATEGORY_OPENABLE);intent.putExtra(Intent.EXTRA_TITLE,file.getName());try{startActivityForResult(intent,190);}catch(Exception e){exportFile=null;say("No se pudo abrir el selector");}}
   else{if(rehearsal||busyStudio()){say("Borra grabaciones fuera de una sesión");return;}new AlertDialog.Builder(this).setMessage("¿Borrar este archivo local?").setNegativeButton("Cancelar",null).setPositiveButton("Borrar",(q,w)->{if(!file.delete())say("No se pudo borrar el archivo");else say("Grabación eliminada");}).show();}
  }).setNegativeButton("Cerrar",null).show();
 }
 private void exportRecording(Uri uri,java.io.File file){
  new Thread(()->{boolean ok=false;try(java.io.InputStream in=new java.io.FileInputStream(file);java.io.OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new java.io.IOException();byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);ok=true;}catch(Exception ignored){}final boolean saved=ok;runOnUiThread(()->Toast.makeText(this,saved?"MP4 exportado":"No se pudo exportar",Toast.LENGTH_LONG).show());}).start();
 }
 private void disableInstant(){saveHighlights=false;instantEnabled=false;instantBusy=false;instantJob++;instantRecorder.setCapture(false);if(instantButton!=null)instantButton.setText("Repetición instantánea");}
 private boolean instantCanCapture(){return !freePlanTest&&instantEnabled&&active&&surface&&sessionRequested&&camera!=null&&camera.isStreaming()&&!connecting&&!camera.isRecording()&&!instantBusy&&!replayActive&&thermalStatus<3;}
 private void updateInstantBuffer(){
  boolean capture=instantCanCapture();if(instantRecorder.setCapture(capture)&&capture)try{camera.requestKeyFrame();}catch(Exception ignored){}
  if(instantButton!=null){String value=instantBusy?"Preparando repetición…":replayActive?"Volver al directo":instantEnabled?(thermalStatus>=3?"Memoria en pausa térmica":"Repetición · "+instantRecorder.availableSeconds()+" s"):"Repetición instantánea";if(!value.contentEquals(instantButton.getText()))instantButton.setText(value);}
 }
 private void instantDialog(){
  if(!replayActive&&!requirePlan(PlanCatalog.Feature.INSTANT_REPLAY))return;
  if(rehearsal&&!replayActive){recordingsDialog(true);return;}
  if(replayActive){finishReplay("De vuelta al directo");return;}
  if(instantBusy){say("Preparando el fragmento");return;}
  if(thermalStatus>=3){say("Repeticiones en pausa por temperatura");return;}
  if(!sessionRequested||connecting||!camera.isStreaming()||camera.isRecording()){new AlertDialog.Builder(this).setTitle("Repetición instantánea").setMessage("Disponible durante un directo conectado, sin una grabación MP4 simultánea. Puedes seguir usando el estudio de clips guardados sin transmitir.").setPositiveButton("Cerrar",null).show();return;}
  if(!instantEnabled){CheckBox keep=new CheckBox(this);keep.setText("Guardar las repeticiones en Jugadas destacadas");keep.setChecked(true);new AlertDialog.Builder(this).setTitle("Activar memoria de jugadas").setMessage("Hasta 35 segundos de vídeo sin audio en memoria (24 MB). Guarda clips únicamente de eventos autorizados. Si eliges guardar, permanecerán en el dispositivo hasta borrarlos.").setView(keep).setNegativeButton("Cancelar",null).setPositiveButton("Activar",(d,w)->{saveHighlights=keep.isChecked();instantEnabled=true;updateInstantBuffer();say("Memoria de jugadas activada");}).show();return;}
  final int available=instantRecorder.availableSeconds();
  String[] options={"Últimos 5 segundos","Últimos 10 segundos","Últimos 15 segundos","Últimos 30 segundos","Desactivar y borrar memoria"};
  new AlertDialog.Builder(this).setTitle("Repetición instantánea · "+available+" s disponibles").setItems(options,(d,n)->{if(n==4){disableInstant();say("Memoria de jugadas borrada");return;}int seconds=new int[]{5,10,15,30}[n];if(instantRecorder.availableSeconds()<seconds-1){say("Aún no hay suficientes segundos guardados");return;}createInstantReplay(seconds);}).setNegativeButton("Cerrar",null).show();
 }
 private void createInstantReplay(int seconds){
  if(!requirePlan(PlanCatalog.Feature.INSTANT_REPLAY))return;
  if(!instantCanCapture())return;
  InstantReplayRecorder.Clip clip=instantRecorder.take(seconds);if(clip==null){say("Aún no hay un fragmento disponible");return;}
  instantBusy=true;final boolean retain=saveHighlights;final int job=++instantJob;updateInstantBuffer();setDrawerOpen(false);say("Preparando repetición instantánea");
  new Thread(()->{
   java.io.File file=null;boolean ok=false;
   try{if(getCacheDir().getUsableSpace()<40L*1024*1024)throw new java.io.IOException();file=java.io.File.createTempFile("instant_replay_",".mp4",getCacheDir());clip.write(file);ok=true;}catch(Exception ignored){}
   final java.io.File result=file;final boolean saved=ok;
   runOnUiThread(()->{
    if(job!=instantJob||!instantEnabled||!active||!surface||!sessionRequested||connecting||!camera.isStreaming()||camera.isRecording()||thermalStatus>=3){if(result!=null)result.delete();if(job==instantJob){instantBusy=false;updateInstantBuffer();}return;}
    instantBusy=false;if(!saved||result==null){if(result!=null)result.delete();updateInstantBuffer();noteDiagnostic("REPLAY_MUX_FAILED");say("No se pudo preparar la repetición");return;}
    java.io.File playback=result;if(retain&&!rehearsal){java.io.File kept=new java.io.File(recordingDir(),"jugada_"+System.currentTimeMillis()+"_"+job+".mp4");if(recordingDir().getUsableSpace()>HIGHLIGHT_RESERVE_BYTES&&result.renameTo(kept)){playback=kept;say("Jugada guardada");}else say("Sin espacio suficiente para guardar; reproducción temporal");}if(playback.equals(result))instantFile=result;int duration=Math.max(1,(int)Math.ceil(clip.durationUs/1_000_000.0/new double[]{0.5,1.0,1.5}[replaySpeed]));beginReplay(playback,0,Math.min(70,duration));if(!replayActive){if(instantFile!=null){instantFile.delete();instantFile=null;}updateInstantBuffer();}
   });
  },"CuervosReplayMuxer").start();
 }
 private void replayDialog(){
  if(!replayActive&&!requirePlan(PlanCatalog.Feature.SAVED_REPLAY))return;
  if(replayActive){finishReplay("De vuelta a la cámara");return;}if(instantBusy){say("Preparando repetición");return;}
  LinearLayout l=dialogBox();EditText title=field(replayTitle,"Rótulo de repetición");title.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});
  Spinner design=choices(new String[]{"Cuervos Red","Gold TV","Arena Blue"},replayDesign);Spinner speed=choices(new String[]{"0.5× · lenta","1× · normal","1.5× · rápida"},replaySpeed);
  CheckBox sponsorBox=new CheckBox(this);sponsorBox.setText("Mostrar nombre del patrocinador");sponsorBox.setChecked(replaySponsor);
  l.addView(title);l.addView(design);l.addView(speed);Spinner transition=choices(new String[]{"Corte directo","Fundido suave · 350 ms","Cortinilla CUERVOS TV"},replayTransition);l.addView(transition);EditText start=field(String.valueOf(replayStart),"Iniciar en segundo");start.setInputType(InputType.TYPE_CLASS_NUMBER);l.addView(text("Iniciar en segundo del MP4",13));l.addView(start);Spinner duration=choices(new String[]{"5 segundos","10 segundos","15 segundos","30 segundos"},replayLength==5?0:replayLength==10?1:replayLength==30?3:2);l.addView(duration);l.addView(sponsorBox);l.addView(text("Reproduce un MP4 finalizado sobre la cámara. El clip no aporta audio; durante el directo se conserva el estado del micrófono. La duración elegida es el tiempo en pantalla.",13));
  ScrollView sc=new ScrollView(this);sc.addView(l);AlertDialog d=new AlertDialog.Builder(this).setTitle("Estudio de repeticiones").setView(sc).setNegativeButton("Cerrar",null).setPositiveButton("Elegir clip",null).create();d.setOnShowListener(x->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{int n=Integer.parseInt(start.getText().toString().trim());if(n<0||n>36000)throw new NumberFormatException();replayStart=n;}catch(NumberFormatException e){start.setError("Introduce un segundo entre 0 y 36000");return;}String t=title.getText().toString().trim();replayTitle=t.isEmpty()?"REPETICIÓN":t;replayDesign=design.getSelectedItemPosition();replaySpeed=speed.getSelectedItemPosition();replayLength=new int[]{5,10,15,30}[duration.getSelectedItemPosition()];replayTransition=transition.getSelectedItemPosition();replaySponsor=sponsorBox.isChecked();saveStudio();d.dismiss();recordingsDialog(true);}));d.show();
 }
 private void confirmReplay(java.io.File file){
  if(!requirePlan(PlanCatalog.Feature.SAVED_REPLAY))return;
  if(replayActive||instantBusy||connecting||camera.isRecording()||!active||!surface||!camera.isOnPreview()||thermalStatus>=3){say("Finaliza la grabación o conexión antes de repetir");return;}
  new AlertDialog.Builder(this).setTitle(camera.isStreaming()?"Enviar repetición al directo":"Ver repetición en vista previa").setMessage("Confirma que el clip está autorizado. La imagen de cámara se sustituirá temporalmente por el vídeo rotulado. Audio del clip desactivado; el micrófono conserva su estado.").setNegativeButton("Cancelar",null).setPositiveButton("Reproducir",(d,w)->beginReplay(file)).show();
 }
 private Bitmap replayGraphic(){
  Bitmap b=Bitmap.createBitmap(1280,720,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);int accent=new int[]{0xffbf1d34,0xffb58a3a,0xff1762a1}[replayDesign];
  round(c,p,20,20,510,104,12,0xf5101825);rect(c,p,20,20,510,28,accent);logo(c,p,brandBitmap,25,29,112,100);word(c,p,"REPETICIÓN",305,49,35,380,Color.WHITE,true);word(c,p,replayTitle.equalsIgnoreCase("REPETICIÓN")?new String[]{"0.5×","1×","1.5×"}[replaySpeed]:replayTitle+" · "+new String[]{"0.5×","1×","1.5×"}[replaySpeed],305,80,24,380,0xffdce4ed,true);
  if(replaySponsor&&(!sponsor.isEmpty()||rotateAds&&!rotatingCurrent.isEmpty())){round(c,p,690,638,1260,700,10,0xf5101825);word(c,p,"Presentado por "+(rotateAds&&!rotatingCurrent.isEmpty()?rotatingCurrent:sponsor),975,669,25,540,Color.WHITE,true);}return b;
 }
 private void beginReplay(java.io.File file){beginReplay(file,replayStart,replayLength);}
 private void beginReplay(java.io.File file,int from,int length){
  if(file==null||!requirePlan(PlanCatalog.Feature.SAVED_REPLAY))return;
  checkDevice();if(!file.isFile()||file.length()==0||replayActive||instantBusy||!active||!surface||!permitted()||camera==null||(!camera.isOnPreview()&&!camera.isStreaming())||camera.isRecording()||connecting||thermalStatus>=3){if(file.equals(instantFile)){file.delete();instantFile=null;}return;}
  activeReplayStart=from;activeReplayLength=length;instantRecorder.setCapture(false);clearGraphics();replayActive=true;replayReady=false;replayEnding=false;final int gen=++replayGeneration;
  try{
   replayVideo=new com.pedro.encoder.input.gl.render.filters.object.SurfaceFilterRender(texture->{
    if(!replayActive||gen!=replayGeneration)return;
    try{
     replaySurface=new android.view.Surface(texture);android.media.MediaPlayer player=new android.media.MediaPlayer();replayPlayer=player;player.setDataSource(file.getAbsolutePath());player.setSurface(replaySurface);player.setVolume(0f,0f);
     player.setOnPreparedListener(p->{if(!replayActive||gen!=replayGeneration)return;try{if(activeReplayStart*1000L>=p.getDuration()){finishReplay("El segundo inicial está fuera del clip");return;}if(activeReplayStart>0){p.setOnSeekCompleteListener(mp->{if(gen==replayGeneration&&replayActive)playReplay(mp,gen);});if(Build.VERSION.SDK_INT>=26)p.seekTo(activeReplayStart*1000L,android.media.MediaPlayer.SEEK_CLOSEST);else p.seekTo(activeReplayStart*1000);}else playReplay(p,gen);}catch(Exception e){finishReplay("No se pudo preparar el fragmento");}});
     player.setOnCompletionListener(p->{if(gen==replayGeneration)endReplayNaturally();});player.setOnErrorListener((p,w,e)->{if(gen==replayGeneration)finishReplay("No se pudo reproducir el clip");return true;});player.prepareAsync();
    }catch(Exception e){finishReplay("No se pudo preparar el clip");}
   });
   replayVideo.setAlpha(0f);replayVideo.setScale(100f,100f);replayVideo.setPosition(0f,0f);
   replayLabel=new ImageObjectFilterRender();replayLabel.setImage(replayGraphic());replayLabel.setAlpha(0f);replayLabel.setScale(100f,100f);replayLabel.setPosition(0f,0f);
   camera.getGlInterface().addFilter(1,replayVideo);camera.getGlInterface().addFilter(2,replayLabel);handler.postDelayed(replayTimeout,10000);setDrawerOpen(false);say("Preparando repetición");
  }catch(Exception e){finishReplay("Repetición no disponible");}
 }
 private void playReplay(android.media.MediaPlayer p,int gen){
  if(gen!=replayGeneration||!replayActive)return;
  try{p.setPlaybackParams(new android.media.PlaybackParams().setSpeed(new float[]{0.5f,1f,1.5f}[replaySpeed]).setPitch(1f));p.start();replayReady=true;
   if(replayTransition==2){replayLabel.setImage(brandSting("REPETICIÓN"));replayLabel.setAlpha(1f);replayVideo.setAlpha(1f);replayAnimator=android.animation.ValueAnimator.ofFloat(1f,0f);replayAnimator.setStartDelay(350);replayAnimator.setDuration(350);replayAnimator.addUpdateListener(anim->{if(gen==replayGeneration&&replayActive&&!replayEnding&&replayLabel!=null)replayLabel.setAlpha((Float)anim.getAnimatedValue());});replayAnimator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator anim){if(gen==replayGeneration&&replayActive&&!replayEnding&&replayLabel!=null){replayLabel.setImage(replayGraphic());replayLabel.setAlpha(1f);replayAnimator=null;}}});replayAnimator.start();}
   else{replayLabel.setAlpha(1f);if(replayTransition==0)replayVideo.setAlpha(1f);else{replayAnimator=android.animation.ValueAnimator.ofFloat(0f,1f);replayAnimator.setDuration(350);replayAnimator.addUpdateListener(anim->{if(gen==replayGeneration&&replayActive&&!replayEnding&&replayVideo!=null)replayVideo.setAlpha((Float)anim.getAnimatedValue());});replayAnimator.start();}}
   handler.removeCallbacks(replayTimeout);handler.postDelayed(replayTimeout,activeReplayLength*1000L);
  }catch(Exception e){finishReplay("Velocidad no compatible");}
 }
 private void endReplayNaturally(){
  if(!replayActive||replayEnding)return;replayEnding=true;if(replayTransition==0||!replayReady||replayVideo==null){completeReplay();return;}handler.removeCallbacks(replayTimeout);if(replayAnimator!=null){replayAnimator.cancel();replayAnimator=null;}final int gen=replayGeneration;
  if(replayTransition==2&&replayLabel!=null){replayLabel.setImage(brandSting("VOLVEMOS AL DIRECTO"));replayLabel.setAlpha(1f);replayVideo.setAlpha(0f);replayAnimator=android.animation.ValueAnimator.ofFloat(1f,0f);replayAnimator.setStartDelay(350);replayAnimator.setDuration(350);replayAnimator.addUpdateListener(anim->{if(gen==replayGeneration&&replayLabel!=null)replayLabel.setAlpha((Float)anim.getAnimatedValue());});}
  else{replayAnimator=android.animation.ValueAnimator.ofFloat(1f,0f);replayAnimator.setDuration(350);replayAnimator.addUpdateListener(anim->{if(gen==replayGeneration&&replayVideo!=null)replayVideo.setAlpha((Float)anim.getAnimatedValue());});}
  replayAnimator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator anim){if(gen==replayGeneration&&replayActive){replayAnimator=null;completeReplay();}}});replayAnimator.start();
 }
 private void completeReplay(){summaryAdvance=summaryRunning;finishReplay("De vuelta a la cámara");summaryAdvance=false;if(summaryRunning)playNextHighlight();}
 private void finishReplay(String message){
  if(!summaryAdvance){summaryRunning=false;summaryQueue.clear();}
  if(!replayActive&&replayPlayer==null){if(instantFile!=null){instantFile.delete();instantFile=null;}return;}
  replayActive=false;replayReady=false;replayEnding=false;replayGeneration++;handler.removeCallbacks(replayTimeout);if(replayAnimator!=null){replayAnimator.cancel();replayAnimator=null;}
  if(replayPlayer!=null){try{replayPlayer.release();}catch(Exception ignored){}replayPlayer=null;}
  if(replaySurface!=null){replaySurface.release();replaySurface=null;}
  if(camera!=null){try{if(replayLabel!=null)camera.getGlInterface().removeFilter(replayLabel);if(replayVideo!=null)camera.getGlInterface().removeFilter(replayVideo);}catch(Exception ignored){}}
  replayVideo=null;replayLabel=null;if(instantFile!=null){instantFile.delete();instantFile=null;}if(overlay!=null&&active&&surface)refresh();if(!message.isEmpty())say(message);updateLiveBadge();
 }
 private void rotationDialog(){
  if(!requirePlan(PlanCatalog.Feature.SPONSOR_ROTATION))return;
  LinearLayout l=dialogBox();EditText[] fields=new EditText[3];for(int i=0;i<3;i++){fields[i]=field(rotatingSponsors[i],"Patrocinador "+(i+1));fields[i].setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)});l.addView(fields[i]);}
  Spinner sec=choices(new String[]{"Cada 10 segundos","Cada 15 segundos","Cada 30 segundos","Cada 60 segundos"},rotateSeconds==10?0:rotateSeconds==30?2:rotateSeconds==60?3:1);CheckBox enabled=new CheckBox(this);enabled.setText("Activar rotación de nombres");enabled.setChecked(rotateAds);l.addView(sec);l.addView(enabled);l.addView(text("Alterna los nombres en la franja bajo el marcador. El logo general no se utiliza durante la rotación.",13));
  new AlertDialog.Builder(this).setTitle("Publicidad rotativa").setView(l).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{for(int i=0;i<3;i++)rotatingSponsors[i]=fields[i].getText().toString().trim();rotateSeconds=new int[]{10,15,30,60}[sec.getSelectedItemPosition()];rotateAds=enabled.isChecked()&&(!rotatingSponsors[0].isEmpty()||!rotatingSponsors[1].isEmpty()||!rotatingSponsors[2].isEmpty());nextSponsor=0;rotatingCurrent="";if(rotateAds)showSponsor=true;saveStudio();saveMatch();refresh();}).show();
 }
 private void rotateSponsor(long now){if(freePlanTest||!rotateAds||replayActive||advertUntil>now||matchGraphicUntil>now||eventUntil>now||now<nextSponsor)return;nextSponsor=now+rotateSeconds*1000L;for(int i=0;i<3;i++){int n=rotateIndex++%3;if(!rotatingSponsors[n].isEmpty()){rotatingCurrent=rotatingSponsors[n];refresh();return;}}}
 private int studioColor(){return new int[]{0xffd52239,0xffd6af55,0xff2878bf}[studioAccent];}
 private void animationDialog(){
  if(!requirePlan(PlanCatalog.Feature.PREMIUM_GRAPHICS))return;
  LinearLayout l=dialogBox();Spinner goals=choices(new String[]{"Clásico · sin pulso","Pulso del marcador","Gol premium · emblema y pulso"},goalAnimation);Spinner colors=choices(new String[]{"Cuervos Red","Gold TV","Arena Blue"},studioAccent);Spinner durations=choices(new String[]{"5 segundos","10 segundos","15 segundos"},plateSeconds==5?0:plateSeconds==15?2:1);CheckBox animate=new CheckBox(this);animate.setText("Animar entrada y salida de placas");animate.setChecked(animatePlates);CheckBox quick=new CheckBox(this);quick.setText("Mostrar botón de repetición rápida");quick.setChecked(quickReplay);Spinner quickSec=choices(new String[]{"5 segundos","10 segundos","15 segundos","30 segundos"},quickReplaySeconds==5?0:quickReplaySeconds==15?2:quickReplaySeconds==30?3:1);
  l.addView(text("Animación de gol",13));l.addView(goals);l.addView(text("Color de cortinilla y gol premium",13));l.addView(colors);l.addView(text("Duración de placas del partido",13));l.addView(durations);l.addView(animate);l.addView(quick);l.addView(quickSec);l.addView(text("Los efectos aparecen en la imagen de cámara, grabación o directo. No modifican el resultado del encuentro.",13));
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Animaciones TV").setView(l).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(x,w)->{goalAnimation=goals.getSelectedItemPosition();studioAccent=colors.getSelectedItemPosition();plateSeconds=new int[]{5,10,15}[durations.getSelectedItemPosition()];animatePlates=animate.isChecked();quickReplay=quick.isChecked();quickReplaySeconds=new int[]{5,10,15,30}[quickSec.getSelectedItemPosition()];saveStudio();updateQuickReplayButton();}).setNeutralButton("Ver cortinilla",(x,w)->{goalAnimation=goals.getSelectedItemPosition();studioAccent=colors.getSelectedItemPosition();plateSeconds=new int[]{5,10,15}[durations.getSelectedItemPosition()];animatePlates=animate.isChecked();quickReplay=quick.isChecked();quickReplaySeconds=new int[]{5,10,15,30}[quickSec.getSelectedItemPosition()];saveStudio();updateQuickReplayButton();showMatchGraphic(6);setDrawerOpen(false);}).create();d.show();
 }
 private void drawBrandPlate(Canvas c,Paint p,String label){
  int accent=studioColor();c.drawColor(0xff0a0d13);p.setShader(new LinearGradient(0,0,1280,720,new int[]{0xff0a0d13,0xff192130,0xff0a0d13},null,Shader.TileMode.CLAMP));c.drawRect(0,0,1280,720,p);p.setShader(null);
  p.setColor(accent);Path left=new Path();left.moveTo(0,0);left.lineTo(340,0);left.lineTo(92,720);left.lineTo(0,720);left.close();c.drawPath(left,p);Path right=new Path();right.moveTo(1280,0);right.lineTo(1188,0);right.lineTo(940,720);right.lineTo(1280,720);right.close();c.drawPath(right,p);
  rect(c,p,0,0,1280,10,accent);rect(c,p,0,710,1280,720,accent);logo(c,p,brandBitmap,385,30,895,560);word(c,p,label,640,610,54,900,Color.WHITE,true);word(c,p,"TRANSMISIÓN DEPORTIVA",640,662,25,900,0xffb7c8da,true);
 }
 private Bitmap brandSting(String label){Bitmap b=Bitmap.createBitmap(1280,720,Bitmap.Config.ARGB_8888);drawBrandPlate(new Canvas(b),new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG),label);return b;}
 private void drawBrandWipe(Canvas c,Paint p,float amount){
  if(amount<=0f)return;float cover=1280f*Math.max(0,Math.min(1,amount));c.save();c.clipRect(0,0,cover,720);drawBrandPlate(c,p,"CUERVOS TV");c.restore();
 }
 private void presentationDialog(){
  if(!requirePlan(PlanCatalog.Feature.PREMIUM_GRAPHICS))return;
  LinearLayout l=dialogBox();EditText name=field(matchTitle,"Nombre del evento");name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)});l.addView(name);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Placas del partido").setView(l).setNegativeButton("Cerrar",null).create();String[] labels={"Presentación","Medio tiempo","Final del partido","Cortinilla CUERVOS TV"};
  for(int i=0;i<labels.length;i++){final int n=i;l.addView(button(labels[i],()->{matchTitle=name.getText().toString().trim();saveStudio();showMatchGraphic(3+n);setDrawerOpen(false);d.dismiss();}));}
  l.addView(button("Guardar resultado en historial",()->{archiveResult();d.dismiss();}));d.show();
 }
 private void drawPresentation(Canvas c,Paint p){
  if(matchGraphic==6){drawBrandPlate(c,p,"CUERVOS TV");return;}
  rect(c,p,180,48,1100,58,studioColor());logo(c,p,brandBitmap,495,70,785,280);word(c,p,matchGraphic==3?"PRESENTACIÓN":matchGraphic==4?"MEDIO TIEMPO":"FINAL DEL PARTIDO",640,310,43,850,0xffe6c56f,true);word(c,p,matchTitle,640,365,30,850,Color.WHITE,true);
  logo(c,p,logos[1],230,395,405,550);logo(c,p,logos[2],875,395,1050,550);word(c,p,home,320,584,37,260,Color.WHITE,true);word(c,p,away,960,584,37,260,Color.WHITE,true);word(c,p,matchGraphic==3?"VS":a+" – "+b,640,500,100,420,Color.WHITE,true);
 }
 private org.json.JSONArray readList(String key){try{return new org.json.JSONArray(studio().getString(key,"[]"));}catch(Exception e){return new org.json.JSONArray();}}
 private void archiveResult(){if(rehearsal){say("Los resultados de ensayo no se guardan");return;}try{org.json.JSONArray old=readList("history"),next=new org.json.JSONArray();org.json.JSONObject obj=new org.json.JSONObject();obj.put("date",System.currentTimeMillis());obj.put("title",matchTitle);obj.put("result",home+" "+a+" – "+b+" "+away+(period==6?" (PEN "+penaltyGoals(0)+" – "+penaltyGoals(1)+")":""));next.put(obj);for(int i=0;i<Math.min(99,old.length());i++)next.put(old.get(i));studio().edit().putString("history",next.toString()).apply();say("Resultado guardado");}catch(Exception e){say("No se pudo guardar el resultado");}}
 private void exportResults(){
  if(!requirePlan(PlanCatalog.Feature.CSV_EXPORT))return;
  if(rehearsal||busyStudio()){say("Exporta fuera de una sesión");return;}org.json.JSONArray list=readList("history");if(list.length()==0){say("Primero guarda un resultado en el historial");return;}
  StringBuilder csv=new StringBuilder("\ufeffFecha,Evento,Resultado\r\n");java.text.SimpleDateFormat df=new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US);
  for(int i=0;i<list.length();i++){org.json.JSONObject o=list.optJSONObject(i);if(o!=null)csv.append(LocalReport.csv(df.format(new java.util.Date(o.optLong("date"))))).append(',').append(LocalReport.csv(o.optString("title"))).append(',').append(LocalReport.csv(o.optString("result"))).append("\r\n");}
  new AlertDialog.Builder(this).setTitle("Exportar resultados").setMessage("El archivo CSV contiene los eventos y resultados guardados. Elige dónde guardarlo; no se envía automáticamente.").setNegativeButton("Cancelar",null).setPositiveButton("Exportar",(d,w)->exportLocalDocument("Cuervos_resultados.csv","text/csv",csv.toString())).show();
 }
 private void noteDiagnostic(String code){String key=code;if(key.equals(lastDiagnostic))return;lastDiagnostic=key;if(diagnosticEvents.size()>=60)diagnosticEvents.removeFirst();diagnosticEvents.addLast(new java.text.SimpleDateFormat("HH:mm:ss",Locale.US).format(new java.util.Date())+" "+key);}
 private String diagnosticReport(){
  StringBuilder b=new StringBuilder("CUERVOS TV 0.9.1 · Diagnóstico local\n");b.append("Android API: ").append(Build.VERSION.SDK_INT).append("\nCalidad: ").append(new String[]{"480p","720p","1080p"}[quality]).append("\nBatería: ").append(batteryPercent).append("%\nEstado térmico: ").append(thermalStatus).append("\nFPS (última medición): ").append(encoderFps).append("\nBitrate objetivo: ").append(encoderTarget).append("\nReconexiones: ").append(retryCount).append("\nEspacio libre MB: ").append(getFilesDir().getUsableSpace()/1048576L).append("\nAhorro gráfico: ").append(ecoMode).append("\nBitrate adaptativo: ").append(adaptiveRate).append("\nEventos de esta ejecución:\n");
  for(String event:diagnosticEvents)b.append(event).append('\n');return b.toString();
 }
 private void diagnosticsDialog(){
  checkDevice();String report=diagnosticReport();LinearLayout l=dialogBox();l.addView(text(report,12));l.addView(text("Sin clave, URL, nombres de equipos, grabaciones, identificadores ni registro completo del sistema. No se envía nada automáticamente.",13));ScrollView sc=new ScrollView(this);sc.addView(l);new AlertDialog.Builder(this).setTitle("Reporte técnico local").setView(sc).setNegativeButton("Cerrar",null).setNeutralButton("Limpiar eventos",(d,w)->{diagnosticEvents.clear();lastDiagnostic="";say("Eventos borrados");}).setPositiveButton("Guardar TXT",(d,w)->{if(rehearsal||busyStudio()){say("Guarda fuera de una sesión");return;}exportLocalDocument("Cuervos_diagnostico.txt","text/plain",report);}).show();
 }
 private void exportLocalDocument(String name,String type,String value){
  if(rehearsal||busyStudio())return;pendingDocument=value;Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType(type);intent.putExtra(Intent.EXTRA_TITLE,name);try{startActivityForResult(intent,191);}catch(Exception e){pendingDocument=null;say("No se pudo abrir el selector");}
 }
 private void writeLocalDocument(Uri uri,String value){new Thread(()->{boolean ok=false;try(java.io.OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new java.io.IOException();out.write(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));out.flush();ok=true;}catch(Exception ignored){}final boolean saved=ok;runOnUiThread(()->Toast.makeText(this,saved?"Archivo guardado":"No se pudo guardar el archivo",Toast.LENGTH_LONG).show());},"CuervosExport").start();}
 private void historyDialog(){if(rehearsal){say("Historial no disponible durante ensayo");return;}org.json.JSONArray list=readList("history");String[] entries=new String[list.length()];for(int i=0;i<entries.length;i++){org.json.JSONObject o=list.optJSONObject(i);entries[i]=o==null?"":new java.text.SimpleDateFormat("dd/MM/yyyy",Locale.US).format(new java.util.Date(o.optLong("date")))+" · "+o.optString("result");}new AlertDialog.Builder(this).setTitle("Historial de partidos").setItems(entries,(d,n)->{org.json.JSONObject o=list.optJSONObject(n);if(o!=null)new AlertDialog.Builder(this).setTitle(o.optString("title")).setMessage(entries[n]).setPositiveButton("Cerrar",null).show();}).setMessage(entries.length==0?"No hay resultados guardados":null).setNegativeButton("Cerrar",null).setNeutralButton("Borrar historial",(d,w)->new AlertDialog.Builder(this).setMessage("¿Borrar todos los resultados guardados?").setNegativeButton("Cancelar",null).setPositiveButton("Borrar",(x,y)->studio().edit().remove("history").apply()).show()).show();}
 private void profilesDialog(){if(rehearsal){say("Finaliza el ensayo para cambiar perfiles guardados");return;}
  LinearLayout l=dialogBox();Spinner side=choices(new String[]{"Equipo local","Equipo visitante"},0);l.addView(side);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Perfiles de equipos").setView(l).setNegativeButton("Cerrar",null).create();
  l.addView(button("Guardar equipo actual",()->{saveProfile(side.getSelectedItemPosition());d.dismiss();}));
  l.addView(button("Cargar perfil guardado",()->{int t=side.getSelectedItemPosition();d.dismiss();chooseProfile(t);}));
  l.addView(text("Guarda nombre, color, escudo y alineación. Los perfiles se conservan localmente.",13));d.show();
 }
 private void saveProfile(int t){
  try{org.json.JSONArray old=readList("profiles"),next=new org.json.JSONArray();org.json.JSONObject obj=new org.json.JSONObject();String name=t==0?home:away;obj.put("name",name);obj.put("color",t==0?homeColor:awayColor);obj.put("lineup",lineups[t]);if(logos[t+1]!=null){java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();logos[t+1].compress(Bitmap.CompressFormat.PNG,100,bytes);obj.put("logo",android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP));}next.put(obj);for(int i=0;i<old.length()&&next.length()<20;i++){org.json.JSONObject other=old.optJSONObject(i);if(other!=null&&!name.equals(other.optString("name")))next.put(other);}studio().edit().putString("profiles",next.toString()).apply();say("Perfil guardado: "+name);}catch(Exception e){say("No se pudo guardar el perfil");}
 }
 private void chooseProfile(int t){
  org.json.JSONArray list=readList("profiles");String[] names=new String[list.length()];for(int i=0;i<names.length;i++)names[i]=list.optJSONObject(i).optString("name");if(names.length==0){say("No hay perfiles guardados");return;}
  new AlertDialog.Builder(this).setTitle("Cargar equipo").setItems(names,(d,n)->{try{org.json.JSONObject o=list.getJSONObject(n);Bitmap bitmap=null;if(o.has("logo")){byte[] bytes=android.util.Base64.decode(o.getString("logo"),android.util.Base64.DEFAULT);bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length);if(bitmap==null)throw new java.io.IOException();}if(bitmap!=null){java.io.File temp=new java.io.File(getFilesDir(),LOGO_FILES[t+1]+".tmp");try(java.io.FileOutputStream out=new java.io.FileOutputStream(temp)){if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new java.io.IOException();}if(!temp.renameTo(new java.io.File(getFilesDir(),LOGO_FILES[t+1])))throw new java.io.IOException();}else deleteFile(LOGO_FILES[t+1]);logos[t+1]=bitmap;if(t==0){home=team(o.optString("name"),"LOCAL");homeColor=clamp(o.optInt("color"),0,COLORS.length-1);}else{away=team(o.optString("name"),"VISITA");awayColor=clamp(o.optInt("color"),0,COLORS.length-1);}lineups[t]=cleanRoster(o.optString("lineup"));saveMatch();refresh();say("Perfil cargado");}catch(Exception e){say("No se pudo cargar el perfil");}}).setNegativeButton("Cancelar",null).show();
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
 private void drawAdvancedScore(Canvas c,Paint p,Bitmap img,RectF box){
  p.setColor(Color.WHITE);p.setAlpha(scoreOpacity*255/100);c.drawBitmap(img,null,box,p);p.setAlpha(255);if(scoreOutline){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(new int[]{0xffd52239,0xffd6af55,0xff2878bf,Color.WHITE}[outlineColor]);c.drawRoundRect(box,8,8,p);p.setStyle(Paint.Style.FILL);}
 }
 private SeekBar slider(LinearLayout l,String label,int min,int max,int value){TextView t=text(label+" "+value,14);l.addView(t);SeekBar bar=new SeekBar(this);bar.setMax(max-min);bar.setProgress(clamp(value,min,max)-min);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int v,boolean user){t.setText(label+" "+(min+v));}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});l.addView(bar);return bar;}
 private void advancedScoreDialog(){
  if(!requirePlan(PlanCatalog.Feature.ADVANCED_STYLE))return;
  LinearLayout l=dialogBox();CheckBox border=new CheckBox(this);border.setText("Contorno del marcador");border.setChecked(scoreOutline);Spinner colors=choices(new String[]{"Rojo Cuervos","Dorado","Azul","Blanco"},outlineColor);l.addView(border);l.addView(colors);SeekBar alpha=slider(l,"Opacidad %",40,100,scoreOpacity),margin=slider(l,"Margen %",1,8,scoreMargin);l.addView(text("Se aplica a los 12 diseños. El contorno y la opacidad se integran al vídeo; no cambian los resultados.",13));ScrollView sc=new ScrollView(this);sc.addView(l);new AlertDialog.Builder(this).setTitle("Personalización avanzada").setView(sc).setNegativeButton("Cancelar",null).setPositiveButton("Aplicar",(d,w)->{scoreOutline=border.isChecked();outlineColor=colors.getSelectedItemPosition();scoreOpacity=40+alpha.getProgress();scoreMargin=1+margin.getProgress();saveStudio();refresh();}).show();
 }
 private void watermarkDialog(){
  if(busyStudio()){say("Configura la marca antes de iniciar una sesión");return;}
  if(mandatoryWatermark()){new AlertDialog.Builder(this).setTitle("Marca oficial · FREE (prueba)").setMessage("El emblema permanece visible en cámara, publicidad, cortinillas y repeticiones. Para probar la personalización PRO, selecciona el modo de marca PRO en Planes. No hay cobros.").setPositiveButton("Cerrar",null).show();return;}
  LinearLayout l=dialogBox();CheckBox enable=new CheckBox(this);enable.setText("Mostrar emblema oficial");enable.setChecked(watermark);l.addView(enable);Spinner corner=choices(new String[]{"Arriba izquierda","Arriba derecha","Abajo izquierda","Abajo derecha"},watermarkCorner);l.addView(corner);SeekBar alpha=slider(l,"Opacidad %",20,100,watermarkOpacity),size=slider(l,"Ancho %",8,20,watermarkSize);l.addView(text("Modo PRO de prueba. El emblema se integra al vídeo en una capa independiente.",13));ScrollView sc=new ScrollView(this);sc.addView(l);new AlertDialog.Builder(this).setTitle("Marca de agua · PRO (prueba)").setView(sc).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{if(busyStudio()||mandatoryWatermark())return;watermark=enable.isChecked();watermarkCorner=corner.getSelectedItemPosition();watermarkOpacity=20+alpha.getProgress();watermarkSize=8+size.getProgress();saveStudio();applyWatermarkFilter();refresh();}).show();
 }
 private void sponsorsCenter(){
  String[] options={"Franja y placa principal","Rotación de tres patrocinadores","Importar logo principal","Ocultar publicidad","Mostrar patrocinador activo"};new AlertDialog.Builder(this).setTitle("Centro de patrocinadores").setItems(options,(d,n)->{if(n==0)sponsorDialog();else if(n==1)rotationDialog();else if(n==2)logosDialog();else if(n==3){showSponsor=false;rotateAds=false;rotatingCurrent="";advertUntil=0;saveMatch();refresh();}else{if(sponsor.isEmpty()&&logos[3]==null){say("Configura un patrocinador principal");return;}showSponsor=true;rotateAds=false;saveMatch();refresh();say("Franja del patrocinador principal activa");}}).setNegativeButton("Cerrar",null).show();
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
  Spinner duration=choices(new String[]{"5 segundos","10 segundos","15 segundos"},1);Spinner design=choices(new String[]{"Gold · negro y dorado","Cuervos · rojo y negro","Arena · turquesa"},adTheme);
  l.addView(name);l.addView(show);l.addView(design);l.addView(duration);l.addView(text("Importa el logo desde Escudos y logotipo. La placa completa tapa temporalmente la cámara, pero no corta la conexión ni silencia el micrófono.",13));
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Publicidad del partido").setView(l).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(dialog,w)->{sponsor=name.getText().toString().trim();showSponsor=show.isChecked();adTheme=design.getSelectedItemPosition();refresh();saveMatch();}).create();
  l.addView(actionButton("Mostrar placa a pantalla completa",()->{
   String value=name.getText().toString().trim();if(value.isEmpty()&&logos[3]==null){name.setError("Agrega nombre o logo");return;}
   new AlertDialog.Builder(this).setTitle("Mostrar publicidad").setMessage("La placa ocultará la imagen de cámara durante el tiempo elegido. El audio mantiene su estado actual.").setNegativeButton("Cancelar",null).setPositiveButton("Mostrar",(dialog,w)->{sponsor=value;showSponsor=show.isChecked();adTheme=design.getSelectedItemPosition();saveMatch();clearGraphics();advertUntil=SystemClock.elapsedRealtime()+(duration.getSelectedItemPosition()+1)*5000L;refresh();d.dismiss();}).show();
  },0xff855b21));
  l.addView(button("Volver a la cámara ahora",()->{clearGraphics();refresh();d.dismiss();}));d.show();
 }
 private void teamsDialog(){
  LinearLayout l=dialogBox();EditText h=field(home,"Equipo local"),v=field(away,"Equipo visitante");
  String[] labeled=DESIGNS.clone();for(int n=0;n<labeled.length;n++)if(PlanCatalog.designTier(n)==PlanCatalog.Tier.PRO)labeled[n]+=" · PRO";Spinner theme=choices(labeled,style);ImageView sample=new ImageView(this);sample.setScaleType(ImageView.ScaleType.FIT_CENTER);sample.setAdjustViewBounds(true);
  l.addView(h);l.addView(v);l.addView(theme);l.addView(sample,new LinearLayout.LayoutParams(-1,dp(135)));
  theme.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
   @Override public void onItemSelected(android.widget.AdapterView<?> parent,View view,int position,long id){sample.setImageBitmap(renderScore(position,team(h.getText().toString(),"LOCAL"),team(v.getText().toString(),"VISITA")));}
   @Override public void onNothingSelected(android.widget.AdapterView<?> parent){}
  });
  ScrollView scroll=new ScrollView(this);scroll.addView(l);
  new AlertDialog.Builder(this).setTitle("Equipos y diseño del marcador").setView(scroll).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{if(!requirePlan(PlanCatalog.designTier(theme.getSelectedItemPosition())))return;home=team(h.getText().toString(),"LOCAL");away=team(v.getText().toString(),"VISITA");style=theme.getSelectedItemPosition();refresh();saveMatch();}).show();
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
 private void facebookConnectDialog(){
  if(rehearsal||busyStudio()){say("Configura el destino fuera de una sesión");return;}
  LinearLayout l=dialogBox();TextView heading=text("Facebook Connect",22);l.addView(heading);
  l.addView(text("Destino de transmisión · beta",14));
  l.addView(text("La conexión automática requiere el registro y autorización oficial de Meta. Esta versión no inicia sesión, no solicita contraseñas ni recupera páginas reales.",14));
  Button login=actionButton("Iniciar sesión con Facebook · pendiente",()->{},0xff1877f2);login.setEnabled(false);l.addView(login);
  l.addView(text("Página autorizada: sin conexión",16));
  l.addView(text("Cuando esté disponible la integración oficial, el operador autorizado podrá seleccionar una página elegible, configurar el directo y confirmar el destino. No se muestran páginas ficticias.",13));
  l.addView(text(endpoint.isEmpty()?"RTMPS manual: sin configurar":"RTMPS manual: clave configurada en memoria",14));
  ScrollView sc=new ScrollView(this);sc.addView(l);
  new AlertDialog.Builder(this).setTitle("Destino de Facebook").setView(sc).setNegativeButton("Cerrar",null).setPositiveButton("Configuración RTMPS",(d,w)->serverDialog()).show();
 }
 private void serverDialog(){
  if(rehearsal){say("Finaliza el ensayo para configurar Facebook");return;}
  if(camera.isStreaming()||connecting||camera.isRecording()){say("Detén la transmisión y grabación para cambiar calidad");return;}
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
    if(q.getSelectedItemPosition()==2&&!requirePlan(PlanCatalog.Feature.FULL_HD))return;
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
 private String streamTime(){long ms=connectedTotal+(connectedSince>0?SystemClock.elapsedRealtime()-connectedSince:0);long sec=ms/1000;return String.format(Locale.US,"%02d:%02d:%02d",sec/3600,(sec/60)%60,sec%60);}
 private void pauseStreamTime(){if(connectedSince>0){connectedTotal+=SystemClock.elapsedRealtime()-connectedSince;connectedSince=0;}}
 private void updateNetworkInfo(){if(networkInfo!=null){networkInfo.setText(sessionRequested?networkState+"  ·  "+streamTime():connectedTotal>0?"Última sesión  ·  "+streamTime():"Sin transmisión");networkInfo.setTextColor(!sessionRequested?0xffb7c8da:networkHealthy?0xff76e3b1:0xffffcf80);}updateLiveBadge();}
 private int baseBitrate(){return new int[]{1200000,2500000,4000000}[quality];}
 private boolean economy(){return ecoMode||thermalStatus>=3;}
 private void checkDevice(){
  int previous=thermalStatus;
  try{
   android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);if(Build.VERSION.SDK_INT>=29&&pm!=null)thermalStatus=pm.getCurrentThermalStatus();
   android.content.Intent battery=registerReceiver(null,new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(battery!=null){int level=battery.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL,-1),scale=battery.getIntExtra(android.os.BatteryManager.EXTRA_SCALE,-1);batteryPercent=level>=0&&scale>0?level*100/scale:-1;}
  }catch(Exception ignored){}
  if(thermalStatus>=3&&previous<3){noteDiagnostic("THERMAL_HIGH");instantRecorder.setCapture(false);instantJob++;instantBusy=false;finishReplay("");say("Temperatura alta: animaciones reducidas y memoria de jugadas en pausa");}
  if(thermalStatus>=5&&previous<5&&(sessionRequested||camera!=null&&camera.isRecording())){noteDiagnostic("THERMAL_STOP");stop("Sesión detenida por temperatura crítica");new AlertDialog.Builder(this).setTitle("Temperatura crítica").setMessage("Se detuvo la transmisión o grabación para proteger el dispositivo. Deja que se enfríe antes de reiniciar.").setPositiveButton("Cerrar",null).show();}
  if(previous!=thermalStatus&&overlay!=null&&!replayActive)refresh();
 }
 private void performanceDialog(){
  if(rehearsal){say("Finaliza el ensayo para modificar rendimiento");return;}
  checkDevice();LinearLayout l=dialogBox();CheckBox eco=new CheckBox(this);eco.setText("Modo ahorro gráfico");eco.setChecked(ecoMode);CheckBox adaptive=new CheckBox(this);adaptive.setText("Bitrate adaptativo por congestión");adaptive.setChecked(adaptiveRate);l.addView(eco);l.addView(adaptive);
  String temp=Build.VERSION.SDK_INT<29?"No disponible":thermalStatus>=5?"Crítica":thermalStatus>=3?"Alta":thermalStatus==2?"Moderada":"Normal o leve";
  String fps=camera!=null&&(camera.isStreaming()||camera.isRecording())?encoderFps+" fps":"Sin codificación";
  l.addView(text("Batería: "+(batteryPercent<0?"No disponible":batteryPercent+"%")+"\nEstado térmico: "+temp+"\nCodificación: "+fps+"\nBitrate objetivo: "+(encoderTarget>0?String.format(Locale.US,"%.2f Mbps",encoderTarget/1000000.0):"Sin directo")+"\nMemoria de jugadas: "+instantRecorder.availableSeconds()+" s\nEspacio libre: "+String.format(Locale.US,"%.1f GB",getFilesDir().getUsableSpace()/1073741824.0),14));
  l.addView(text("El diagnóstico se calcula localmente. No mide la sincronía audiovisual ni confirma que Facebook haya publicado el vídeo. El ahorro reduce resolución de gráficos temporales, no la resolución de la cámara.",13));ScrollView sc=new ScrollView(this);sc.addView(l);
  new AlertDialog.Builder(this).setTitle("Rendimiento y diagnóstico").setView(sc).setNegativeButton("Cerrar",null).setPositiveButton("Guardar",(d,w)->{ecoMode=eco.isChecked();boolean changed=adaptiveRate!=adaptive.isChecked();adaptiveRate=adaptive.isChecked();if(changed){bitratePolicy.reset(baseBitrate());if(camera.isStreaming()&&!camera.isRecording())try{camera.setVideoBitrateOnFly(baseBitrate());encoderTarget=baseBitrate();}catch(Exception ignored){}}saveStudio();refresh();}).show();
 }
 private boolean busyStudio(){return connecting||sessionRequested||replayActive||instantBusy||camera!=null&&(camera.isStreaming()||camera.isRecording());}
 private boolean requirePlan(PlanCatalog.Feature feature){return requirePlan(feature.tier);}
 private boolean requirePlan(PlanCatalog.Tier tier){if(planAccess.allows(tier))return true;if(busyStudio()||rehearsal)say("Función PRO · no se cambia de plan durante una sesión");else plansDialog();return false;}
 private void validationDialog(){
  if(rehearsal||busyStudio()){say("Realiza la revisión fuera de una sesión");return;}
  LinearLayout l=dialogBox();TextView count=text("",18);l.addView(count);l.addView(text("Marca únicamente pruebas que hayas realizado correctamente en este teléfono. No son comprobaciones automáticas ni certifican la publicación.",13));
  CheckBox[] checks=new CheckBox[QA_ITEMS.length];android.content.SharedPreferences p=getSharedPreferences("validation_090",MODE_PRIVATE);
  Runnable update=()->{int n=0;for(CheckBox box:checks)if(box!=null&&box.isChecked())n++;count.setText(n+" / "+QA_ITEMS.length+" pruebas físicas confirmadas");};
  for(int i=0;i<QA_ITEMS.length;i++){final int index=i;CheckBox cb=new CheckBox(this);checks[i]=cb;cb.setText(QA_ITEMS[i]);cb.setChecked(p.getBoolean("test"+i,false));cb.setOnCheckedChangeListener((v,c)->{p.edit().putBoolean("test"+index,c).apply();update.run();});l.addView(cb);}
  update.run();ScrollView sc=new ScrollView(this);sc.addView(l);new AlertDialog.Builder(this).setTitle("Validación de candidata beta 0.9.0").setView(sc).setNegativeButton("Cerrar",null).setNeutralButton("Exportar TXT",(d,w)->{StringBuilder out=new StringBuilder("CUERVOS TV 0.9.0 — validación manual\n");for(int i=0;i<checks.length;i++)out.append(checks[i].isChecked()?"CONFIRMADA: ":"PENDIENTE: ").append(QA_ITEMS[i]).append('\n');out.append("Autodeclaración del probador; no implica aprobación de Google Play.\n");exportLocalDocument("Cuervos_validacion_090.txt","text/plain",out.toString());}).setPositiveButton("Listo",null).show();
 }
 private void plansDialog(){
  if(rehearsal||busyStudio()){say("Consulta los planes fuera de una sesión");return;}
  LinearLayout l=dialogBox();TextView heading=text("CUERVOS TV · FREE & PRO",20);l.addView(heading);
  l.addView(text("BETA · Sin compras, cobros ni renovaciones. Selecciona un modo de prueba; no equivale a una suscripción.",13));TextView mode=text(freePlanTest?"Modo activo: FREE de prueba":"Modo activo: PRO de prueba",16);l.addView(mode);l.addView(button("Probar FREE",()->{selectTestPlan(true);mode.setText(freePlanTest?"Modo activo: FREE de prueba":"Modo activo: PRO de prueba");}));l.addView(button("Probar PRO",()->{selectTestPlan(false);mode.setText(freePlanTest?"Modo activo: FREE de prueba":"Modo activo: PRO de prueba");}));l.addView(button("Marca obligatoria / configurable (solo PRO beta)",()->{if(busyStudio()||rehearsal||freePlanTest)return;freeWatermarkTest=!freeWatermarkTest;getSharedPreferences("settings",MODE_PRIVATE).edit().putBoolean("freeWatermarkTest",freeWatermarkTest).apply();applyWatermarkFilter();say(freeWatermarkTest?"Marca obligatoria de prueba":"Marca configurable de prueba");}));l.addView(button("Restaurar compras · no disponible en beta",()->say("No hay compras reales que restaurar")));
  LinearLayout free=new LinearLayout(this);free.setOrientation(1);free.setPadding(dp(12),dp(12),dp(12),dp(12));free.setBackgroundColor(0xff263142);free.addView(text("FREE · $0 MXN",19));free.addView(text("Transmisión 480p / 720p\n3 diseños de marcador\nReloj, goles y escudos\nGrabación MP4 y biblioteca\nSeguridad, diagnóstico y reconexión",14));stack(l,free);
  LinearLayout pro=new LinearLayout(this);pro.setOrientation(1);pro.setPadding(dp(12),dp(12),dp(12),dp(12));pro.setBackgroundColor(0xff472333);TextView price=text("PRO · $"+PlanCatalog.MONTHLY_MXN+" MXN / mes",20);price.setTextColor(0xffffcf80);pro.addView(price);pro.addView(text("Precio previsto, no disponible para contratación",13));pro.addView(text("Incluye FREE, más 1080p, los 12 marcadores, repetición instantánea, gráficos premium, personalización, estadísticas, patrocinadores rotativos, favoritos adicionales y CSV.",14));stack(l,pro);
  l.addView(text("La suscripción comercial requerirá validación de compras del servidor. La beta no contiene facturación ni guarda datos de pago. No se bloqueará una sesión en curso.",12));
  ScrollView sc=new ScrollView(this);sc.addView(l);new AlertDialog.Builder(this).setTitle("Planes de CUERVOS TV").setView(sc).setPositiveButton("Cerrar",null).show();
 }
 private void welcomeDialog(){
  if(busyStudio()){say("Abre el tutorial fuera de una sesión");return;}
  LinearLayout l=dialogBox();ImageView emblem=new ImageView(this);emblem.setImageBitmap(brandBitmap);emblem.setScaleType(ImageView.ScaleType.FIT_CENTER);l.addView(emblem,new LinearLayout.LayoutParams(-1,dp(86)));TextView heading=text("CUERVOS TV · ESTUDIO DEPORTIVO",20);heading.setGravity(Gravity.CENTER);l.addView(heading);l.addView(text("Practica el control del marcador, las animaciones, la publicidad y los clips sin iniciar un directo.",14));
  ScrollView sc=new ScrollView(this);sc.addView(l);AlertDialog d=new AlertDialog.Builder(this).setTitle("Bienvenida").setView(sc).setNegativeButton("Cerrar",(x,w)->studio().edit().putBoolean("welcomeDone",true).apply()).setPositiveButton("Tutorial",(x,w)->{studio().edit().putBoolean("welcomeDone",true).apply();tutorialStep(0);}).setNeutralButton("Ensayar",(x,w)->{studio().edit().putBoolean("welcomeDone",true).apply();rehearsalDialog();}).create();d.show();
 }
 private void tutorialStep(int step){
  String[] titles={"Controles de cámara","Marcador y reloj","Gráficos y publicidad","Repeticiones","Antes de transmitir"};
  String[] body={"Desliza desde el borde derecho o pulsa la flecha. Toca la imagen para enfocar; usa dos dedos para acercar o alejar.","Selecciona equipos y uno de los 12 diseños. Ajusta el periodo, inicia el reloj y usa Gol local o Gol visita. Puedes corregir el resultado.","Usa Animaciones TV, Presentación del partido y Publicidad. Quitar gráfico devuelve la vista normal.","En el estudio puedes elegir un clip guardado. Durante un directo autorizado, la memoria de jugadas se activa por separado. El ensayo reproduce clips existentes y no graba ni publica.","Comprueba cámara, micrófono, conexión, temperatura y autorización del evento. La clave de transmisión permanece en memoria. Las pruebas de recepción de vídeo y audio se hacen en el dispositivo receptor."};
  AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle((step+1)+"/5 · "+titles[step]).setMessage(body[step]).setNegativeButton("Cerrar",null).setPositiveButton(step==4?"Terminar":"Siguiente",(d,w)->{if(step<4)tutorialStep(step+1);else say("Tutorial completado");});if(step>0)b.setNeutralButton("Anterior",(d,w)->tutorialStep(step-1));b.show();
 }
 private void rehearsalDialog(){
  if(rehearsal){new AlertDialog.Builder(this).setTitle("Finalizar ensayo").setMessage("Se restaurarán los resultados, reloj y ajustes anteriores. No se guardan resultados de ensayo.").setNegativeButton("Continuar ensayo",null).setPositiveButton("Finalizar",(d,w)->endRehearsal()).show();return;}
  if(busyStudio()){say("Finaliza la sesión antes de ensayar");return;}if(!active||!surface||!permitted()){say("Activa la cámara antes de ensayar");return;}
  new AlertDialog.Builder(this).setTitle("Modo de ensayo").setMessage("Practica en la vista previa sin emitir ni grabar. Tus ajustes de partido se restaurarán al terminar. Puedes usar clips autorizados que ya estén en la biblioteca.").setNegativeButton("Cancelar",null).setPositiveButton("Entrar",(d,w)->beginRehearsal()).show();
 }
 private void beginRehearsal(){
  if(rehearsal||busyStudio()||!active||!surface||!permitted()||camera==null||!camera.isOnPreview())return;
  saveMatch();saveStudio();rehearsalMuted=muted;rehearsalClock=ticking;rehearsalRotation=rotateAds;rehearsal=true;disableInstant();clearGraphics();a=b=0;elapsed=0;ticking=false;period=0;resetMatchStats();home="LOCAL";away="VISITA";live.setText("Ensayo · sin emisión");rehearsalButton.setText("Finalizar ensayo");setDrawerOpen(false);refresh();say("ENSAYO · Sin emisión ni grabación");
 }
 private void endRehearsal(){
  if(!rehearsal)return;finishReplay("");rehearsal=false;clearGraphics();restoreMatch();loadStudio();muted=rehearsalMuted;applyMute();if(rehearsalClock){startedAt=SystemClock.elapsedRealtime();ticking=true;}rotateAds=rehearsalRotation;enforcePlanLimits();rotatingCurrent="";nextSponsor=0;live.setText("Transmitir");rehearsalButton.setText("Modo de ensayo");refresh();say("Ensayo finalizado · partido restaurado");
 }
 private void updateQuickReplayButton(){
  if(quickReplayButton==null)return;boolean show=!drawerOpen&&active&&cleanView&&(replayActive||quickReplay&&!freePlanTest);
  quickReplayButton.setVisibility(show?View.VISIBLE:View.GONE);String label=replayActive?"■":"↺ "+quickReplaySeconds;if(!label.contentEquals(quickReplayButton.getText()))quickReplayButton.setText(label);
 }
 private void quickReplayAction(){
  if(replayActive){finishReplay(rehearsal?"De vuelta al ensayo":"De vuelta a la cámara");return;}
  if(!requirePlan(PlanCatalog.Feature.INSTANT_REPLAY))return;
  if(rehearsal||!sessionRequested){highlightsDialog();return;}
  if(!instantEnabled){instantDialog();return;}
  if(!instantCanCapture()){say("Memoria de jugadas no disponible");return;}
  if(instantRecorder.availableSeconds()<quickReplaySeconds-1){say("Memoria: "+instantRecorder.availableSeconds()+" s disponibles");return;}createInstantReplay(quickReplaySeconds);
 }
 private void preflight(boolean startAfter){
  if(rehearsal||busyStudio()){say("Finaliza el ensayo o sesión antes de revisar");return;}checkDevice();LinearLayout l=dialogBox();
  boolean cameraReady=permitted()&&surface&&camera!=null&&camera.isOnPreview(),keyReady=!endpoint.isEmpty(),temperatureOK=thermalStatus<4;
  l.addView(text((cameraReady?"✓":"!")+" Cámara y permisos\n"+(keyReady?"✓":"!")+" Clave configurada (no se muestra)\n"+(temperatureOK?"✓":"!")+" Estado térmico\nBatería: "+(batteryPercent<0?"No disponible":batteryPercent+"%")+"\nCalidad: "+new String[]{"480p","720p","1080p"}[quality]+"\nMicrófono: "+(muted?"silenciado":"activado"),14));
  CheckBox auth=new CheckBox(this);auth.setText("Tengo autorización del evento y cumplo las reglas de la plataforma");CheckBox privacy=new CheckBox(this);privacy.setText("Revisé el encuadre y la privacidad de participantes");CheckBox net=new CheckBox(this);net.setText("Revisé la conexión y el audio");l.addView(auth);l.addView(privacy);l.addView(net);l.addView(text("El estado de conexión y audio debe comprobarse en el receptor; esta lista no verifica Facebook.",13));ScrollView sc=new ScrollView(this);sc.addView(l);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Antes del directo").setView(sc).setNegativeButton("Cerrar",null).setPositiveButton(startAfter?"Transmitir":"Listo",null).create();
  d.setOnShowListener(x->{Button go=d.getButton(AlertDialog.BUTTON_POSITIVE);Runnable validate=()->go.setEnabled(!startAfter||cameraReady&&keyReady&&temperatureOK&&auth.isChecked()&&privacy.isChecked()&&net.isChecked());auth.setOnCheckedChangeListener((v,c)->validate.run());privacy.setOnCheckedChangeListener((v,c)->validate.run());net.setOnCheckedChangeListener((v,c)->validate.run());validate.run();go.setOnClickListener(v->{d.dismiss();if(startAfter)start();else say("Lista previa revisada");});});d.show();
 }
 private org.json.JSONObject favoriteSnapshot(){
  org.json.JSONObject o=new org.json.JSONObject();try{o.put("style",style);o.put("position",position);o.put("scale",scalePercent);o.put("homeColor",homeColor);o.put("awayColor",awayColor);o.put("score",visibleScore);o.put("period",showPeriod);o.put("sponsor",showSponsor);o.put("goal",autoGoal);o.put("quality",quality);o.put("replayDesign",replayDesign);o.put("speed",replaySpeed);o.put("transition",replayTransition);o.put("length",replayLength);o.put("replayTitle",replayTitle);o.put("replaySponsor",replaySponsor);o.put("goalAnimation",goalAnimation);o.put("accent",studioAccent);o.put("plateSeconds",plateSeconds);o.put("animatePlates",animatePlates);o.put("eco",ecoMode);o.put("adaptive",adaptiveRate);o.put("watermark",watermark);o.put("watermarkCorner",watermarkCorner);o.put("watermarkOpacity",watermarkOpacity);o.put("watermarkSize",watermarkSize);o.put("watermarkText",watermarkText);o.put("scoreOutline",scoreOutline);o.put("scoreOpacity",scoreOpacity);o.put("scoreMargin",scoreMargin);o.put("outlineColor",outlineColor);o.put("quickReplay",quickReplay);o.put("quickSeconds",quickReplaySeconds);}catch(org.json.JSONException ignored){}return o;
 }
 private void applyFavorite(org.json.JSONObject o){
  style=clamp(o.optInt("style",0),0,DESIGNS.length-1);position=clamp(o.optInt("position",0),0,5);scalePercent=clamp(o.optInt("scale",100),50,150);homeColor=clamp(o.optInt("homeColor",0),0,COLORS.length-1);awayColor=clamp(o.optInt("awayColor",4),0,COLORS.length-1);visibleScore=o.optBoolean("score",true);showPeriod=o.optBoolean("period",true);showSponsor=o.optBoolean("sponsor",false);autoGoal=o.optBoolean("goal",true);quality=clamp(o.optInt("quality",1),0,2);replayDesign=clamp(o.optInt("replayDesign",0),0,2);replaySpeed=clamp(o.optInt("speed",1),0,2);replayTransition=clamp(o.optInt("transition",1),0,2);replayLength=clamp(o.optInt("length",15),5,30);replayTitle=o.optString("replayTitle","REPETICIÓN");if(replayTitle.length()>24)replayTitle=replayTitle.substring(0,24);replaySponsor=o.optBoolean("replaySponsor",false);goalAnimation=clamp(o.optInt("goalAnimation",2),0,2);studioAccent=clamp(o.optInt("accent",0),0,2);plateSeconds=clamp(o.optInt("plateSeconds",10),5,15);animatePlates=o.optBoolean("animatePlates",true);ecoMode=o.optBoolean("eco",false);adaptiveRate=o.optBoolean("adaptive",true);watermark=o.optBoolean("watermark",true);watermarkCorner=clamp(o.optInt("watermarkCorner",1),0,3);watermarkOpacity=clamp(o.optInt("watermarkOpacity",65),20,100);watermarkSize=clamp(o.optInt("watermarkSize",12),8,20);watermarkText=o.optString("watermarkText","CUERVOS TV");if(watermarkText.length()>24)watermarkText=watermarkText.substring(0,24);scoreOutline=o.optBoolean("scoreOutline",false);scoreOpacity=clamp(o.optInt("scoreOpacity",100),40,100);scoreMargin=clamp(o.optInt("scoreMargin",1),1,8);outlineColor=clamp(o.optInt("outlineColor",0),0,3);quickReplay=o.optBoolean("quickReplay",true);quickReplaySeconds=clamp(o.optInt("quickSeconds",10),5,30);
  enforcePlanLimits();getSharedPreferences("settings",MODE_PRIVATE).edit().putInt("quality",quality).apply();saveMatch();saveStudio();refresh();updateLiveBadge();
 }
 private void favoritesDialog(){
  if(!requirePlan(PlanCatalog.Feature.EXTRA_PRESETS))return;
  if(rehearsal||busyStudio()){say("Configura favoritos fuera del ensayo o sesión");return;}
  String[] names=new String[3];for(int i=0;i<3;i++)names[i]=studio().getString("favoriteName"+i,"Espacio "+(i+1)+" · vacío");
  new AlertDialog.Builder(this).setTitle("Configuraciones favoritas").setItems(names,(d,n)->{new AlertDialog.Builder(this).setTitle(names[n]).setItems(new String[]{"Guardar configuración actual","Aplicar configuración","Eliminar favorito"},(x,k)->{
   if(rehearsal||busyStudio())return;
   if(k==0){EditText name=field("Mi configuración "+(n+1),"Nombre");name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});new AlertDialog.Builder(this).setTitle("Guardar favorito").setView(name).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(y,w)->{String v=name.getText().toString().trim();if(v.isEmpty())v="Favorito "+(n+1);studio().edit().putString("favoriteName"+n,v).putString("favorite"+n,favoriteSnapshot().toString()).apply();say("Favorito guardado");}).show();}
   else if(k==1){try{String raw=studio().getString("favorite"+n,"");if(raw.isEmpty()){say("Espacio vacío");return;}applyFavorite(new org.json.JSONObject(raw));say("Favorito aplicado");}catch(Exception e){say("No se pudo cargar el favorito");}}
   else new AlertDialog.Builder(this).setMessage("¿Eliminar este favorito?").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(y,w)->{studio().edit().remove("favorite"+n).remove("favoriteName"+n).apply();say("Favorito eliminado");}).show();
  }).setNegativeButton("Cerrar",null).show();}).setNegativeButton("Cerrar",null).show();
 }
 private void resetSettingsDialog(){
  if(rehearsal||busyStudio()){say("Finaliza el ensayo o sesión antes de restablecer");return;}
  new AlertDialog.Builder(this).setTitle("Restablecer ajustes visuales y técnicos").setMessage("Se restauran marcador, animaciones, calidad, ahorro y repeticiones. Se conservan resultados, equipos, logos, alineaciones, favoritos, historial y grabaciones. No se cambia la clave de transmisión.").setNegativeButton("Cancelar",null).setPositiveButton("Restablecer",(d,w)->{if(rehearsal||busyStudio())return;applyFavorite(new org.json.JSONObject());say("Ajustes restablecidos");}).show();
 }
 private void connectionDialog(){
  if(rehearsal){say("Ensayo sin conexión");return;}
  LinearLayout l=dialogBox();CheckBox retry=new CheckBox(this);retry.setText("Reconexión automática (hasta 3 intentos)");retry.setChecked(autoReconnect);retry.setOnCheckedChangeListener((v,c)->{autoReconnect=c;getSharedPreferences("settings",MODE_PRIVATE).edit().putBoolean("autoReconnect",c).apply();if(!c&&retrying)stop("Reconexión cancelada");});l.addView(retry);
  l.addView(text(networkState+"\nTiempo conectado: "+streamTime()+"\n"+(lastBitrateText.isEmpty()?"Sin medición de caudal":lastBitrateText),14));l.addView(text("La medición corresponde al envío RTMPS; no garantiza que Facebook haya publicado el directo. La reconexión solo funciona con la app activa y nunca inicia una transmisión nueva sin tu autorización.",13));
  new AlertDialog.Builder(this).setTitle("Estado de transmisión").setView(l).setPositiveButton("Cerrar",null).show();
 }
 private void connectionTimedOut(){if(sessionRequested&&connecting){stop("Tiempo de conexión agotado");if(active&&surface)startPreview();}}
 private void armConnectionWatch(long delay){handler.removeCallbacks(connectionWatch);handler.postDelayed(connectionWatch,delay);}
 private void confirmStart(){if(rehearsal){say("Finaliza el modo de ensayo antes de transmitir");return;}if(!permitted()){askPermissions();return;}if(!surface||!camera.isOnPreview()){say("Activa la vista previa primero");return;}if(endpoint.isEmpty()){facebookConnectDialog();return;}preflight(true);}
 private void start(){
  enforcePlanLimits();
  if(rehearsal){say("Finaliza el modo de ensayo antes de transmitir");return;}
  if(!active||!surface||!permitted()||endpoint.isEmpty()||camera==null||!camera.isOnPreview()||connecting||camera.isStreaming()||sessionRequested){say("Cámara o sesión no disponible; revisa la lista previa");return;}
  checkDevice();
  if(thermalStatus>=4){say("Temperatura elevada; deja enfriar el dispositivo");return;}
  if(camera.isRecording()||replayActive){say("Finaliza la grabación local o repetición antes de iniciar el directo");return;}
  bitratePolicy.reset(baseBitrate());encoderTarget=baseBitrate();encoderFps=0;sessionRequested=true;connecting=true;retrying=false;retryInFlight=false;retryCount=0;connectedSince=connectedTotal=0;lastBitrateUpdate=0;lastBitrateText="";networkHealthy=false;networkState="Conectando";clearGraphics();live.setText("Cancelar conexión");updateNetworkInfo();
  try{int[] widths={854,1280,1920},heights={480,720,1080},bits={1200000,2500000,4000000};overlay=null;if(camera.isOnPreview())camera.stopPreview();
   if(!camera.prepareVideo(widths[quality],heights[quality],30,bits[quality],0)||!camera.prepareAudio()){noteDiagnostic("ENCODER_PREPARE_FAILED");stop("Calidad no compatible; prueba 480p");startPreview();return;}
   camera.getStreamClient().setLogs(false);camera.getStreamClient().setReTries(autoReconnect?3:0);camera.getStreamClient().setBitrateExponentialFactor(0.35f);
   applyMute();armConnectionWatch(30000);camera.startStream(endpoint);attachOverlay();applyMute();say("Conectando…");
  }catch(Exception e){noteDiagnostic("STREAM_START_FAILED");stop("No se pudo iniciar");startPreview();}
 }
 private void applyMute(){if(camera!=null){if(muted)camera.disableAudio();else camera.enableAudio();}if(mic!=null)mic.setText(muted?"Micrófono OFF":"Micrófono ON");updateDock();}
 private void stop(String message){
  if(stopping)return;stopping=true;handler.removeCallbacks(connectionWatch);sessionRequested=false;
  disableInstant();finishReplay("");finishRecording(false);retrying=false;retryInFlight=false;connecting=false;pauseStreamTime();networkHealthy=false;networkState=message;
  try{if(camera!=null&&camera.isStreaming())camera.stopStream();}catch(Exception ignored){}finally{stopping=false;encoderTarget=0;encoderFps=0;bitratePolicy.resetStreaks();}
  if(live!=null){live.setText(rehearsal?"Ensayo · sin emisión":"Transmitir");buttonColor(live,0xffb51e38);}if(status!=null)say(message);updateNetworkInfo();
 }
 @Override public void onConnectionStarted(String url){runOnUiThread(()->{if(!sessionRequested)return;retryInFlight=false;say(retrying?"Reconectando "+retryCount+"/3":"Conectando…");});}
 @Override public void onConnectionSuccess(){runOnUiThread(()->{if(sessionRequested&&active&&surface&&camera.isStreaming()){handler.removeCallbacks(connectionWatch);connecting=false;retrying=false;retryInFlight=false;if(connectedSince==0)connectedSince=SystemClock.elapsedRealtime();bitratePolicy.resetStreaks();networkHealthy=true;networkState="RTMPS conectado";noteDiagnostic("RTMPS_CONNECTED");live.setText("Detener");buttonColor(live,0xffa51d32);say("Servidor conectado • verifica Facebook");updateNetworkInfo();}else if(camera.isStreaming())stop("Transmisión cancelada");});}
 @Override public void onConnectionFailed(String reason){runOnUiThread(()->{
  if(!sessionRequested||stopping||retryInFlight)return;pauseStreamTime();networkHealthy=false;noteDiagnostic("RTMPS_CONNECTION_FAILED");bitratePolicy.resetStreaks();instantRecorder.setCapture(false);finishReplay("");
  String normalized=reason==null?"":reason.toLowerCase(Locale.ROOT);
  boolean invalid=normalized.contains("auth")||normalized.contains("reject")||normalized.contains("denied")||normalized.contains("malformed");
  if(autoReconnect&&active&&surface&&!invalid&&thermalStatus<5&&retryCount<3&&!retryInFlight){int attempt=retryCount+1;long delay=2000L*attempt;try{if(camera.getStreamClient().reTry(delay,reason==null?"Connection failed":reason,null)){retryCount=attempt;retrying=true;retryInFlight=true;connecting=true;networkState="Reconectando "+retryCount+"/3";live.setText("Cancelar reconexión");armConnectionWatch(delay+30000);say(networkState);updateNetworkInfo();return;}}catch(Exception ignored){}}
  stop(invalid?"Servidor rechazó la conexión":"Conexión perdida; vuelve a iniciar si lo deseas");if(active&&surface&&!camera.isOnPreview())startPreview();
 });}
 @Override public void onNewBitrate(long bitrate){runOnUiThread(()->{long now=SystemClock.elapsedRealtime();if(sessionRequested&&active&&!connecting&&camera.isStreaming()&&now-lastBitrateUpdate>=1000){lastBitrateUpdate=now;double mbps=Math.max(0,bitrate)/1000000.0;double expected=(encoderTarget>0?encoderTarget:baseBitrate())/1000000.0;boolean congested=false;try{congested=camera.getStreamClient().hasCongestion(50f);}catch(Exception ignored){}if(adaptiveRate&&!camera.isRecording()){int target=bitratePolicy.observe(congested,bitrate);if(target!=encoderTarget)try{camera.setVideoBitrateOnFly(target);encoderTarget=target;}catch(Exception ignored){bitratePolicy.reset(baseBitrate());}}networkHealthy=!congested&&mbps>=expected*.5;networkState=congested?"Cola de envío alta":networkHealthy?"Caudal adecuado":"Caudal bajo";lastBitrateText=String.format(Locale.US,"%s • %.2f Mbps",networkState,mbps);say(lastBitrateText);updateNetworkInfo();}});}
 @Override public void onDisconnect(){runOnUiThread(()->{if(!sessionRequested&&!camera.isStreaming()){connecting=false;live.setText("Transmitir");updateNetworkInfo();}else if(sessionRequested&&!retrying&&!camera.isStreaming()){stop("Desconectado");if(active&&surface)startPreview();}});}
 @Override public void onAuthError(){runOnUiThread(()->{if(sessionRequested){stop("Autorización rechazada");if(active&&surface&&!camera.isOnPreview())startPreview();}});}
 @Override public void onAuthSuccess(){}

}
