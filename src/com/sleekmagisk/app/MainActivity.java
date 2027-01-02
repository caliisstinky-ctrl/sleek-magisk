package com.sleekmagisk.app;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.Uri;import android.os.*;import android.view.*;import android.widget.*;import android.animation.*;
import java.io.*;import java.util.*;import java.util.concurrent.*;
public class MainActivity extends Activity{
 int BG=0xFF000000,CARD=0xFF120A24,CARD1=0xFF1A0B26,CARD2=0xFF0D0618,TXT=0xFFFFFFFF,MUT=0xFFC4B5FD,ACC=0xFF7C3AED,PINK=0xFFFF4FD8;
 static final int TEAL=0xFF00E5CC,EMBER=0xFFFF7A18,SUCCESS=0xFF2EE66B,WARNING=0xFFFFC400,DANGER=0xFFFF3B5C; // state colors, always paired with icon+label
 TextView homeInfo;TextView homeStatus;Typeface poppins;Typeface font(){if(poppins==null){try{poppins=Typeface.createFromAsset(getAssets(),"fonts/poppins_regular.ttf");}catch(Exception e){poppins=Typeface.DEFAULT;}}return poppins;}
 SharedPreferences p;LinearLayout root,content,nav;String tab="Home";TextView status;ScrollView scrollView;ExecutorService ex=Executors.newSingleThreadExecutor();
 // Shared root state across tabs/rebuilds (static survives activity recreation; fresh process = not checked)
 static Boolean rootGranted=null;static String rootLabel="Root: not checked yet";
 java.util.List<Button> gatedBtns=new java.util.ArrayList<>();java.util.List<String> gatedBase=new java.util.ArrayList<>();java.util.List<Boolean> gatedExtra=new java.util.ArrayList<>();java.util.List<Integer> gatedStyle=new java.util.ArrayList<>();int showGen=0;
 void setRootState(Boolean granted,String label){rootGranted=granted;rootLabel=label;if(status!=null){int sc=Boolean.TRUE.equals(granted)?SUCCESS:Boolean.FALSE.equals(granted)?DANGER:WARNING;status.setText((Boolean.TRUE.equals(granted)?"● ":Boolean.FALSE.equals(granted)?"✗ ":"▲ ")+label);status.setTextColor(sc);GradientDrawable sd=new GradientDrawable();sd.setColor(blend(BG,sc,0.18f));sd.setCornerRadius(dp(12));sd.setStroke(dp(1),alpha(sc,0xAA));status.setBackground(sd);status.setContentDescription(label);}if(homeStatus!=null){homeStatus.setText(Boolean.TRUE.equals(granted)?"Root granted":Boolean.FALSE.equals(granted)?"Root not granted":"Checking root…");homeStatus.setTextColor(TXT);}for(int i=0;i<gatedBtns.size();i++)applyGate(gatedBtns.get(i),gatedBase.get(i),gatedExtra.get(i),gatedStyle.get(i));}
 // style: 0 secondary glass, 1 primary pink-violet gradient, 2 danger/disabled-action outline.
 // Disabled state must READ disabled: flat grey glass, no gradient, muted text, lock — custom
 // backgrounds ignore Android's disabled tint, so we swap the whole background here.
 void applyGate(Button b,String base,boolean extra,int style){boolean ok=extra&&Boolean.TRUE.equals(rootGranted);b.setEnabled(ok);b.setClickable(ok);
  if(!ok){b.setAlpha(0.55f);b.setText(base+" 🔒");b.setTextColor(0xFF8E84A8);
   GradientDrawable d=new GradientDrawable();d.setColor(0xFF17131F);d.setCornerRadius(dp(20));d.setStroke(dp(1),0x338E84A8);b.setBackground(d);return;}
  b.setAlpha(1f);b.setText(base);
  if(style==1){b.setBackground(gradBg(20));b.setTextColor(Color.WHITE);}
  else if(style==2){GradientDrawable d=new GradientDrawable();d.setColor(blend(BG,PINK,0.16f));d.setCornerRadius(dp(20));d.setStroke(dp(1),alpha(PINK,0x88));b.setBackground(d);b.setTextColor(PINK);}
  else{b.setBackground(cardBg(20));b.setTextColor(TXT);}}
 Button gate(Button b){return gate(b,true,0);}Button gate(Button b,boolean extra){return gate(b,extra,0);}
 Button gateP(Button b){return gate(b,true,1);}Button gateP(Button b,boolean extra){return gate(b,extra,1);}
 Button gateD(Button b,boolean extra){return gate(b,extra,2);}
 Button gate(Button b,boolean extra,int style){gatedBtns.add(b);gatedBase.add(b.getText().toString());gatedExtra.add(extra);gatedStyle.add(style);applyGate(b,b.getText().toString(),extra,style);return b;}
 // Pure logic (unit-tested): su failure must never parse as a module
 static boolean looksLikeSuFailure(String o){if(o==null)return true;String t=o.trim();return t.isEmpty()||t.startsWith("su failed")||t.contains("Cannot run program")||t.contains("error=2")||t.contains("Permission denied")||t.startsWith("Timed out");}
 static java.util.List<String> moduleBlocks(String o){java.util.List<String>out=new java.util.ArrayList<>();if(o==null||!o.contains("==="))return out;for(String block:o.split("===")){if(block.trim().isEmpty())continue;String[]lines=block.trim().split("\n");String id=lines[0].trim();if(!id.matches("[A-Za-z0-9._-]+"))continue;boolean hasProp=false;for(String l:lines)if(l.startsWith("name=")||l.startsWith("version=")||l.startsWith("state="))hasProp=true;if(hasProp)out.add(block);}return out;}

 // --- Brick prevention: verify a module ZIP exactly like Magisk expects, before anything runs ---
 static Map<String,String> parseProp(String txt){Map<String,String>m=new HashMap<>();if(txt==null)return m;for(String l:txt.split("\n")){int e=l.indexOf('=');if(e>0)m.put(l.substring(0,e).trim(),l.substring(e+1).trim());}return m;}
 // Magisk strict id: starts with a letter. This also kills "."/".." ids that could
 // turn a staged-cancel recursive delete into deleting /data/adb itself.
 static boolean validModuleId(String id){return id!=null&&id.length()>=2&&id.length()<=64&&id.matches("[a-zA-Z][a-zA-Z0-9._-]+")&&!id.contains("..")&&!id.endsWith(".");}
 static String moduleZipVerdict(java.util.List<String> names,String propTxt){
  if(names==null||names.isEmpty())return "STOP: empty ZIP.";
  if(names.size()>3000)return "STOP: ZIP has "+names.size()+" entries — zip-bomb / not a normal module.";
  java.util.Set<String> seen=new java.util.HashSet<>();
  for(String n:names){
   if(n==null||n.isEmpty())return "STOP: ZIP has an empty entry name.";
   if(n.startsWith("/")||n.startsWith("\\")||n.contains("\\")||n.matches("^[A-Za-z]:.*"))return "STOP: ZIP entry escapes the module folder: "+n;
   for(String seg:n.split("/"))if(seg.equals(".."))return "STOP: ZIP path traversal entry: "+n;
   if(!seen.add(n))return "STOP: duplicate ZIP entry: "+n;
   if(n.equals("disable")||n.equals("remove")||n.equals("update"))return "STOP: ZIP ships a Magisk state flag ("+n+") — state flags are SleekGisk's, not the module's.";
  }
  boolean hasProp=names.contains("module.prop");
  boolean isApk=names.contains("AndroidManifest.xml")&&names.contains("classes.dex");
  if(isApk&&!hasProp)return "STOP: that's an APK, not a Magisk module. Install APKs with Sleek Installer, not here.";
  if(!hasProp)return "STOP: no module.prop at ZIP root — not a Magisk module (or nested folder ZIP). Magisk would reject/fail this.";
  Map<String,String>m=parseProp(propTxt);String id=m.get("id");
  if(!validModuleId(id))return "STOP: module.prop id= is not Magisk-strict (letter first, then letters/digits/._-, 2-64 chars). Refusing to stage it.";
  if(m.get("name")==null||m.get("version")==null)return "STOP: module.prop missing name=/version= — incomplete module.";
  String vc=m.get("versionCode");if(vc==null||!vc.matches("[0-9]{1,10}"))return "STOP: module.prop missing numeric versionCode= — not a complete Magisk module.";
  return "OK:"+id;}
 // Scripts run as root. Scan before customize.sh ever runs; block destructive patterns outright.
 static java.util.List<String> scriptDanger(String txt){
  java.util.List<String>out=new ArrayList<>();if(txt==null)return out;String t=txt.toLowerCase();
  String[][] pats={
   {"rm -rf /","deletes from filesystem root"},{"rm -rf /*","deletes from filesystem root"},
   {"rm -rf /data","deletes /data"},{"rm -rf /system","deletes /system"},{"rm -rf /vendor","deletes /vendor"},
   {"rm -rf $modpath/../","deletes outside its own module folder"},{"rm -rf ${modpath}/../","deletes outside its own module folder"},
   {"rm -rf /data/adb/modules","deletes other modules"},{"magisk --remove-modules","removes ALL modules"},
   {"dd if=","raw disk write (dd)"},{"of=/dev/block","writes a block device"},{"mkfs","formats a filesystem"},
   {"fastboot","tries to flash via fastboot"},{"flash_image","flashes a partition image"},
   {"mount -o remount,rw /system","remounts /system writable"},{"mount -o remount,rw /","remounts root writable"},
   {"chmod -r 777 /","world-writable system tree"},{"chmod 777 /system","world-writable system file"},
   {"curl ","downloads code at install/boot"},{"wget ","downloads code at install/boot"},
   {":(){","fork bomb"},{"reboot bootloader","reboots to bootloader"},{"reboot recovery","reboots to recovery"},
   {"setprop persist.sys.safemode","tampers with safe mode"},{"rm -rf /sdcard","deletes shared storage"}};
  for(String[] pat:pats)if(t.contains(pat[0])&&!out.contains(pat[1]))out.add(pat[1]);
  if(t.matches("(?s).*\\b(curl|wget)\\b[^\\n]*\\|\\s*(sh|bash|ash).*")&&!out.contains("pipes downloaded code into a shell"))out.add("pipes downloaded code into a shell");
  return out;}
 static java.util.List<String> propDanger(String txt){
  java.util.List<String>out=new ArrayList<>();if(txt==null)return out;
  for(String l:txt.split("\n")){String k=l.split("=",2)[0].trim().toLowerCase();
   if(k.equals("ro.zygote")||k.startsWith("init.svc")||k.equals("ro.build.fingerprint")||k.startsWith("dalvik.vm.")||k.equals("persist.sys.safemode"))out.add("system.prop sets "+k);}
  return out;}
 static java.util.List<String> moduleZipRisks(java.util.List<String> names){
  java.util.List<String>r=new ArrayList<>();
  if(names.contains("post-fs-data.sh"))r.add("post-fs-data.sh runs BEFORE Android finishes booting — a hang here = bootloop");
  if(names.contains("service.sh"))r.add("service.sh runs at late_start every boot");
  if(names.contains("customize.sh"))r.add("customize.sh runs as root during install");
  if(names.contains("sepolicy.rule"))r.add("sepolicy.rule changes SELinux policy");
  if(names.contains("system.prop"))r.add("system.prop changes system properties");
  for(String n:names)if(n.startsWith("zygisk/")&&n.endsWith(".so")){r.add("Zygisk native code ("+n+") — needs Zygisk ON, never stack two Zygisk implementations");break;}
  int sys=0;for(String n:names)if(n.startsWith("system/"))sys++;
  if(sys>0)r.add(sys+" system overlay file(s) mounted over /system");
  for(String n:names){String ln=n.toLowerCase();
   if(ln.endsWith("/.replace"))r.add("REPLACES a whole system folder ("+n+") — a misplaced .replace hides stock files and bootloops");
   if(ln.contains("system/framework/")||ln.contains("system/bin/init")||ln.contains("libc.so")||ln.contains("system/lib64/lib")||ln.contains("vendor/lib")&&ln.endsWith(".so")){r.add("overlays critical system library/framework file: "+n);break;}}
  if(names.contains("uninstall.sh"))r.add("uninstall.sh runs when removed");
  return r;}
 // Staged success requires ALL of: installer exit 0, staged dir present, staged
 // module.prop id matches, quarantine disable flag written. Anything less = rollback.
 static boolean installLooksDone(String o){return o!=null&&o.contains("__EXIT__0")&&o.contains("__SLEEK_STAGED__")&&o.contains("__SLEEK_QUARANTINED__")&&!o.contains("! Installation failed")&&!o.contains("abort");}
 // Snapshot of every module flag, taken BEFORE any change; restore puts flags back exactly.
 static final String SNAPSHOT="mkdir -p /sdcard/Download/sleekgisk-backup/snapshots /data/adb/sleekgisk; ts=$(date +%Y%m%d-%H%M%S); : > /data/adb/sleekgisk/module-states.txt; : > /data/adb/sleekgisk/module-hashes.txt; for d in /data/adb/modules/*/; do [ -d \"$d\" ] || continue; id=$(basename \"$d\"); case \"$id\" in *[!A-Za-z0-9._-]*|.*) continue;; esac; st=enabled; [ -f \"$d/disable\" ] && st=disabled; [ -f \"$d/remove\" ] && st=remove; echo \"$id $st\" >> /data/adb/sleekgisk/module-states.txt; for f in module.prop post-fs-data.sh service.sh customize.sh uninstall.sh action.sh system.prop sepolicy.rule; do [ -f \"$d/$f\" ] && sha256sum \"$d/$f\" >> /data/adb/sleekgisk/module-hashes.txt; done; done; ls /data/adb/post-fs-data.d /data/adb/service.d > /data/adb/sleekgisk/general-scripts.txt 2>/dev/null; cp /data/adb/sleekgisk/module-states.txt \"/sdcard/Download/sleekgisk-backup/snapshots/$ts.txt\" 2>/dev/null; cp /data/adb/sleekgisk/module-states.txt /sdcard/Download/sleekgisk-backup/module-states.txt 2>/dev/null; ls -t /sdcard/Download/sleekgisk-backup/snapshots/*.txt 2>/dev/null | tail -n +11 | while read f; do rm -f \"$f\"; done; echo __SLEEK_SNAPSHOT__; cat /data/adb/sleekgisk/module-states.txt";
 // Restore = back to snapshot AND quarantine anything not in it (the new culprit),
 // AND cancel every staged install/update. Unknown modules get disabled, never deleted.
 static final String RESTORE_SNAPSHOT="[ -f /data/adb/sleekgisk/module-states.txt ] || { echo __SLEEK_NO_SNAPSHOT__; exit 0; }; while read id st; do case \"$id\" in *[!A-Za-z0-9._-]*|.*) continue;; esac; [ -d \"/data/adb/modules/$id\" ] || continue; case \"$st\" in disabled) touch \"/data/adb/modules/$id/disable\"; rm -f \"/data/adb/modules/$id/remove\";; remove) touch \"/data/adb/modules/$id/remove\";; *) rm -f \"/data/adb/modules/$id/disable\" \"/data/adb/modules/$id/remove\";; esac; done < /data/adb/sleekgisk/module-states.txt; for d in /data/adb/modules/*/; do [ -d \"$d\" ] || continue; id=$(basename \"$d\"); grep -q \"^$id \" /data/adb/sleekgisk/module-states.txt || { touch \"$d/disable\"; rm -f \"$d/remove\"; echo quarantined=$id; }; done; for d in /data/adb/modules_update/*/; do [ -d \"$d\" ] || continue; id=$(basename \"$d\"); case \"$id\" in *[!A-Za-z0-9._-]*|.*) continue;; esac; rm -rf \"/data/adb/modules_update/$id\"; echo cancelled_staged=$id; done; echo __SLEEK_RESTORED__";
 static String compatWhy(boolean okApi,boolean okBrand,boolean okArch,boolean okRoot){if(okApi&&okBrand&&okArch&&okRoot)return "Compatible with this phone (local check)";StringBuilder b=new StringBuilder("Incompatible:");if(!okApi)b.append(" Android API too low.");if(!okBrand)b.append(" wrong brand/ROM.");if(!okArch)b.append(" wrong arch.");if(!okRoot)b.append(" root method mismatch.");return b.toString();}
 // Roast lines for already-allowed apps calling su again (Cali request)
 static final String[] ROASTS={
  "{app} AGAIN?? bro you already got root, relax \uD83D\uDC80",
  "{app} asking for su like it pays rent here",
  "{app} really said 'root pls' for the {ord} time",
  "{app} got the keys already and still knocking",
  "certified root goblin: {app}",
  "{app} speedrunning the su prompt any%",
  "{app} touch grass challenge (impossible)",
  "{app} bro is fiending for uid 0",
  "{app} already allowed, still begging. embarrassing",
  "{app} root privileges: unlocked. dignity: pending"};
 static String ordinal(int n){if(n%100>=11&&n%100<=13)return n+"th";switch(n%10){case 1:return n+"st";case 2:return n+"nd";case 3:return n+"rd";default:return n+"th";}}
 static String roastLine(String app,int count,int seed){String t=ROASTS[Math.abs(seed)%ROASTS.length];return t.replace("{app}",app==null||app.isEmpty()?"this app":app).replace("{ord}",ordinal(Math.max(2,count)));}
 // Parse magisk policies rows: uid|package_name|policy|until  (policy 1=allow, 0=deny)
 static java.util.List<String[]> parsePolicies(String o){java.util.List<String[]>out=new java.util.ArrayList<>();if(o==null)return out;
  for(String line:o.split("\n")){String[]f=line.trim().split("\\|",-1);if(f.length<3)continue;if(!f[0].trim().matches("-?\\d+"))continue;
   out.add(new String[]{f[0].trim(),f[1].trim(),f[2].trim(),f.length>3?f[3].trim():"0"});}return out;}
 static String untilLabel(String u){try{long v=Long.parseLong(u.trim());if(v<=0||v>4102444800L)return "forever";
   return "until "+new java.text.SimpleDateFormat("MMM d, yyyy",java.util.Locale.US).format(new java.util.Date(v*1000L));}catch(Exception e){return "forever";}}
 static boolean repoMatches(String query,String... fields){if(query==null||query.trim().isEmpty())return true;String q=query.trim().toLowerCase();for(String f:fields)if(f!=null&&f.toLowerCase().contains(q))return true;return false;}
 // Color engine: theme + fade + Monet all feed every surface (buttons, nav, cards, banner, su popup)
 int ACC2=0xFFA86BFF;ValueAnimator fadeAnim;FadeView fadeView;int[] monetCols=null;int monetPrimary=0;
 static int blend(int a,int b,float t){t=Math.max(0,Math.min(1,t));int r=Math.round(((a>>16)&255)*(1-t)+((b>>16)&255)*t),g=Math.round(((a>>8)&255)*(1-t)+((b>>8)&255)*t),bl=Math.round((a&255)*(1-t)+(b&255)*t);return 0xFF000000|(r<<16)|(g<<8)|bl;}
 static int alpha(int c,int a){return (a<<24)|(c&0xFFFFFF);}
 static int[] fadeSet(int mode,int acc,int acc2,int[] monet){
  switch(mode){
   case 1:return new int[]{0xFFFF4FD8,0xFF7C3AED,0xFF00E5CC};
   case 2:return new int[]{0xFF8B5CF6,0xFFEC4899,0xFF312E81};
   case 3:return new int[]{WARNING,0xFFFF7043,0xFFEC407A};
   case 4:return new int[]{0xFF22D3EE,0xFF3B82F6,0xFF8B5CF6};
   case 5:return new int[]{0xFF34D399,0xFF22D3EE,0xFFA78BFA};
   case 6:return new int[]{0xFFF5F0FF,0xFF9E9E9E,0xFF3A3A3A};
   case 7:return monet!=null&&monet.length>=2?monet:new int[]{acc,acc2,blend(acc,acc2,0.5f)};
   default:return new int[]{acc,acc2,blend(acc,0xFFFFFFFF,0.35f)};}}
 int fadeMode(){return Math.max(0,Math.min(7,p.getInt("fade",0)));}
 int[] activeFade(){return fadeSet(fadeMode(),ACC,ACC2,monetCols);}
 int[] loadMonet(){ // wallpaper first, system dynamic fallback
  try{android.app.WallpaperManager wm=(android.app.WallpaperManager)getSystemService(WALLPAPER_SERVICE);
   android.app.WallpaperColors wc=wm==null?null:wm.getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM);
   if(wc!=null){int pr=wc.getPrimaryColor().toArgb();monetPrimary=pr;
    int sec=wc.getSecondaryColor()!=null?wc.getSecondaryColor().toArgb():blend(pr,0xFFFFFFFF,0.35f);
    int ter=wc.getTertiaryColor()!=null?wc.getTertiaryColor().toArgb():blend(pr,0xFF000000,0.25f);
    // lift very dark wallpaper colors so accents stay visible on black
    return new int[]{blend(pr,0xFFFFFFFF,0.25f),blend(sec,0xFFFFFFFF,0.2f),blend(ter,0xFFFFFFFF,0.3f)};}
  }catch(Exception ignored){}
  if(Build.VERSION.SDK_INT>=31){try{int a=getColor(android.R.color.system_accent1_200),b=getColor(android.R.color.system_accent2_200),c=getColor(android.R.color.system_accent3_200);monetPrimary=a;return new int[]{a,b,c};}catch(Exception ignored){}}
  return null;}
 class FadeView extends View{float phase=0;FadeView(Context c){super(c);}
  protected void onMeasure(int w,int h){int desiredH=dp(132);int mh=MeasureSpec.getMode(h)==MeasureSpec.EXACTLY?MeasureSpec.getSize(h):Math.min(desiredH,MeasureSpec.getMode(h)==MeasureSpec.AT_MOST?MeasureSpec.getSize(h):desiredH);setMeasuredDimension(MeasureSpec.getMode(w)==MeasureSpec.UNSPECIFIED?dp(360):MeasureSpec.getSize(w),mh);}
  protected void onDraw(Canvas cv){super.onDraw(cv);int[]pal=activeFade();int W=getWidth(),H=getHeight();if(W<=0||H<=0)return;
   Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);
   pt.setShader(new LinearGradient(0,0,W,H,new int[]{BG,blend(CARD,pal[0],0.18f),BG},null,Shader.TileMode.CLAMP));
   cv.drawRect(0,0,W,H,pt);
   int banner=Math.max(0,Math.min(5,p.getInt("banner",0)));
   // drifting aurora orbs (all banners except Minimal)
   if(banner!=5){for(int i=0;i<3;i++){int col=pal[i%pal.length];float cx=W*(0.18f+0.34f*i)+ (float)Math.sin((phase+i*0.33)*6.283)*dp(26);float cy=H*(i%2==0?0.05f:0.95f)+(float)Math.cos((phase+i*0.27)*6.283)*dp(14);
    Paint orb=new Paint(Paint.ANTI_ALIAS_FLAG);orb.setShader(new RadialGradient(cx,cy,dp(120),new int[]{alpha(col,0x55),0x00000000},null,Shader.TileMode.CLAMP));cv.drawRect(0,0,W,H,orb);}}
   if(banner==1){Paint petal=new Paint(Paint.ANTI_ALIAS_FLAG);for(int i=0;i<16;i++){float px=(i*67+phase*W*0.6f)%W;float py=(i*41+phase*H*1.4f)%H;petal.setColor(alpha(pal[i%pal.length],0x66));cv.save();cv.rotate(i*24+phase*180,px,py);cv.drawOval(px,py,px+dp(9),py+dp(5),petal);cv.restore();}}
   else if(banner==2){Paint star=new Paint(Paint.ANTI_ALIAS_FLAG);for(int i=0;i<42;i++){float px=(i*89)%W;float py=(i*53)%H;float tw=0.35f+0.65f*(float)Math.abs(Math.sin((phase+i*0.13)*6.283));star.setColor(alpha(i%3==0?pal[0]:0xFFF5F0FF,(int)(0xCC*tw)));cv.drawCircle(px,py,i%5==0?dp(2):dp(1),star);}}
   else if(banner==3){Paint wave=new Paint(Paint.ANTI_ALIAS_FLAG);wave.setStyle(Paint.Style.STROKE);wave.setStrokeWidth(dp(2));
    for(int k=0;k<3;k++){wave.setColor(alpha(pal[k%pal.length],0x88-k*0x22));Path path=new Path();for(int x=0;x<=W;x+=dp(8)){float y=H*0.72f+k*dp(10)+(float)Math.sin(x*0.02+phase*6.283+k)*dp(7);if(x==0)path.moveTo(x,y);else path.lineTo(x,y);}cv.drawPath(path,wave);}}
   else if(banner==4){Paint grid=new Paint();grid.setColor(alpha(pal[0],0x2A));grid.setStrokeWidth(1);
    for(int x=0;x<W;x+=dp(24))cv.drawLine(x,0,x,H,grid);for(int y=0;y<H;y+=dp(24))cv.drawLine(0,y,W,y,grid);
    Paint scan=new Paint(Paint.ANTI_ALIAS_FLAG);float sx=(phase*1.4f%1.2f-0.1f)*W;scan.setShader(new LinearGradient(sx-dp(40),0,sx+dp(40),0,new int[]{0x00000000,alpha(pal[0],0x44),0x00000000},null,Shader.TileMode.CLAMP));cv.drawRect(0,0,W,H,scan);}
   // animated fade strip, seamless loop
   int n=pal.length;int[]cols=new int[n*2+1];for(int i=0;i<cols.length;i++)cols[i]=pal[i%n];
   Paint strip=new Paint(Paint.ANTI_ALIAS_FLAG);float off=-(phase%1f)*W;
   strip.setShader(new LinearGradient(off,0,off+W*2,0,cols,null,Shader.TileMode.CLAMP));
   cv.drawRect(0,0,W,dp(3),strip);
   Paint line=new Paint();line.setColor(alpha(pal[0],0x55));cv.drawRect(dp(18),H-dp(1),W-dp(18),H,line);}}
 void startFade(){stopFade();if(fadeView==null||!p.getBoolean("fancy_fade",true)||p.getBoolean("reduce_motion",false))return;try{if(android.provider.Settings.Global.getFloat(getContentResolver(),android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f)return;}catch(Exception ignored){}
  fadeAnim=ValueAnimator.ofFloat(0f,1f);fadeAnim.setDuration(9000);fadeAnim.setRepeatCount(ValueAnimator.INFINITE);
  fadeAnim.setInterpolator(new android.view.animation.LinearInterpolator());
  fadeAnim.addUpdateListener(a->{fadeView.phase=(float)a.getAnimatedValue();fadeView.invalidate();});fadeAnim.start();}
 void stopFade(){if(fadeAnim!=null){fadeAnim.cancel();fadeAnim=null;}}
 public void onBackPressed(){if(!tab.equals("Home"))show("Home");else super.onBackPressed();}
 public void onConfigurationChanged(android.content.res.Configuration nc){super.onConfigurationChanged(nc);String t=tab;build();show(t);}
 protected void onDestroy(){stopFade();ex.shutdownNow();super.onDestroy();}
 protected void onPause(){stopFade();super.onPause();}
 protected void onResume(){super.onResume();startFade();}
 static boolean autoChecked=false;
 GradientDrawable gradBg(int r){GradientDrawable g=new GradientDrawable();if(preset()==0){g.setColor(ACC);}else{g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);g.setColors(new int[]{PINK,ACC});}g.setCornerRadius(dp(999));return g;}
 // Dev made presets: full layouts, not recolors. 0 Minimal, 1 Kyubi Shrine, 2 Mischief Fox
 int preset(){return p==null?0:Math.max(0,Math.min(2,p.getInt("dev_preset",0)));}
 String[] PRESETS={"Modern Minimal Kitsune","Kyubi Shrine","Mischief Fox"};
 String[] PRESET_SUB={"Minimal \u00b7 AMOLED \u00b7 Zen","Mythic \u00b7 Reverent \u00b7 Guardian","Playful \u00b7 Bouncy \u00b7 Mischievous"};
 // name, bg, card, accent, accent2, muted
 String[][] THEMES={
  {"Modern Minimal Kitsune","#000000","#050508","#A78BFA","#7C6CF0","#9A93B8"},
  {"Phantom Violet","#000000","#120A24","#8B5CF6","#EC4899","#B8A8D8"},
  {"Cyber Mask","#000000","#08131A","#22D3EE","#EC407A","#A8C8D8"},
  {"Mono AMOLED","#000000","#0A0A0A","#F5F0FF","#9E9E9E","#B8B8B8"},
  {"Monet","#000000","#101016","#A78BFA","#F0ABFC","#C4B5FD"},
  {"Ultraviolet","#050208","#1A1033","#A78BFA","#6D28D9","#C4B5FD"},
  {"Ember","#0D0508","#241016","#FF7043","#EC407A","#D8A8B8"},
  {"Sakura Night","#0A0510","#1E0F24","#FF8FAB","#B388FF","#E8C8D8"},
  {"Aurora","#020A0A","#0A1F1E","#34D399","#22D3EE","#A8D8CC"},
  {"Glacier","#020810","#0A1826","#7DD3FC","#818CF8","#A8BCD8"},
  {"Nebula","#05030F","#150E2E","#818CF8","#E879F9","#B8B8E8"}};
 static final int MONET_THEME=4;
 String versionName(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "";}}
 // --- Automatic logging: crashes, errors, boot/brick events. Local only, no INTERNET.
 // File: getExternalFilesDir/logs/sleekgisk.log (app-private, survives, shareable by user)
 // + root copy attempt to /data/adb/sleekgisk/events.log when root already granted.
 File logFile(){File d=new File(getExternalFilesDir(null),"logs");d.mkdirs();return new File(d,"sleekgisk.log");}
 synchronized void appendLog(String type,String msg){try{File lf=logFile();
  if(lf.length()>512*1024){File old=new File(lf.getParent(),"sleekgisk.log.1");old.delete();lf.renameTo(old);}
  String ts=new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",java.util.Locale.US).format(new java.util.Date());
  String line=ts+" ["+type+"] boot="+bootIdShort()+" v"+versionName()+" "+(msg==null?"":msg.replace("\n"," | "))+"\n";
  try(FileOutputStream o=new FileOutputStream(lf,true)){o.write(line.getBytes("UTF-8"));}
 }catch(Exception ignored){}}
 String bootIdShort(){String b=bootId();return b.length()>8?b.substring(0,8):b;}
 String readLogTail(int max){try{byte[] all=java.nio.file.Files.readAllBytes(logFile().toPath());String t=new String(all,"UTF-8");
  return t.length()>max?t.substring(t.length()-max):t;}catch(Exception e){return "No log yet.";}}
 void installCrashLogger(){final Thread.UncaughtExceptionHandler prev=Thread.getDefaultUncaughtExceptionHandler();
  Thread.setDefaultUncaughtExceptionHandler((th,ex)->{try{StringWriter sw=new StringWriter();ex.printStackTrace(new PrintWriter(sw));
   appendLog("CRASH",th.getName()+": "+sw.toString());
   getSharedPreferences("sleek",0).edit().putString("last_crash",new java.util.Date().toString()+" "+ex).apply();
  }catch(Exception ignored){}
   if(prev!=null)prev.uncaughtException(th,ex);});}
 void bootWatchdog(){String b=bootId();if(b.isEmpty())return;
  String last=p.getString("last_seen_boot","");
  if(!b.equals(last)){String pend=p.getString("pending_change","");
   appendLog("BOOT","new boot detected"+(pend.isEmpty()?"":" AFTER pending change: "+pend+" — awaiting Confirm clean boot (brick watchdog)"));
   if(!pend.isEmpty()&&!p.getString("pending_change_boot","").equals(b))
    p.edit().putString("boot_watchdog","Change applied by this boot: "+pend+". Confirm clean boot in Modules, or Rescue if broken.").apply();
   p.edit().putString("last_seen_boot",b).apply();}}
 void logsScreen(){LinearLayout c=card();c.addView(tv("Logs & crash reports",20,TXT,true));
  c.addView(tv("Automatic, local only: app crashes, errors, module changes, and boot/brick-watchdog events. Nothing leaves the phone. File: Android/data/com.sleekmagisk.app/files/logs/sleekgisk.log",13,MUT,false));
  String lc=p.getString("last_crash","");if(!lc.isEmpty())c.addView(tv("Last crash: "+lc,13,DANGER,false));
  String bw=p.getString("boot_watchdog","");if(!bw.isEmpty())c.addView(tv("🛡 "+bw,13,WARNING,false));
  TextView out=tv(readLogTail(12000),11,TXT,false);out.setTypeface(Typeface.MONOSPACE);out.setTextIsSelectable(true);c.addView(out);
  Button share=btn("Share log",true);share.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");
   i.putExtra(Intent.EXTRA_SUBJECT,"SleekGisk log v"+versionName());i.putExtra(Intent.EXTRA_TEXT,readLogTail(30000));
   startActivity(Intent.createChooser(i,"Share SleekGisk log"));});c.addView(share);
  Button mag=btn("Magisk log tail (root)",false);mag.setOnClickListener(v->run("tail -n 80 /data/adb/magisk.log 2>/dev/null || echo no magisk.log",o->{out.setText(o);appendLog("LOG","viewed magisk.log tail");}));c.addView(mag);
  Button clr=btn("Clear SleekGisk log",false);clr.setOnClickListener(v->confirm("Clear log?","Deletes sleekgisk.log only. Modules/policies untouched.",()->{try{logFile().delete();}catch(Exception ignored){}appendLog("LOG","log cleared by user");show("Logs");}));c.addView(clr);
  content.addView(c);}
 protected void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("sleek",0);installCrashLogger();bootWatchdog();appendLog("APP","launch tab="+p.getString("start_tab","Home"));if(!p.getBoolean("concept3_minimal",false))p.edit().putBoolean("concept3_minimal",true).putInt("theme",0).putInt("banner",5).putInt("display_mode",0).apply();applyTheme();build();show(p.getString("start_tab","Home"));
  // Cali: auto-grab su every open (toggle in Settings > Behavior, default on)
  if(p.getBoolean("auto_su",true))requestSu();}
 void requestSu(){setRootState(null,"Root: requesting su…");
  run("id; magisk -v 2>/dev/null; magisk -V 2>/dev/null; getprop ro.build.version.release; uname -r",o->{
   boolean ok=o.contains("uid=0");
   if(homeInfo!=null)homeInfo.setText(o.trim().isEmpty()?"No su / Magisk response. Grant root to SleekGisk in Magisk, then Check root.":o);
   setRootState(ok,ok?"Root: granted ✓":"Root: not granted / not detected");});}
 void applyTheme(){int i=Math.max(0,Math.min(THEMES.length-1,p.getInt("theme",0)));
  BG=Color.parseColor(THEMES[i][1]);CARD=Color.parseColor(THEMES[i][2]);ACC=Color.parseColor(THEMES[i][3]);ACC2=Color.parseColor(THEMES[i][4]);MUT=Color.parseColor(THEMES[i][5]);PINK=ACC;
  monetCols=loadMonet();
  if(i==MONET_THEME&&monetCols!=null){ACC=monetCols[0];ACC2=monetCols[1];PINK=ACC;
   BG=blend(0xFF000000,monetCols[0],0.07f);CARD=blend(0xFF0B0B12,monetCols[0],0.16f);MUT=blend(monetCols[2],0xFFFFFFFF,0.45f);}
  int mode=p.getInt("display_mode",0); // 0 AMOLED baseline, 1 Dark, 2 Light (optional)
  if(mode==1){BG=blend(BG,0xFF1A1426,0.55f);CARD=blend(CARD,0xFF241A38,0.45f);}
  if(mode==2){BG=0xFFF6F2FF;CARD=0xFFFFFFFF;TXT=0xFF1B102E;MUT=0xFF5B4A7A;}else{TXT=0xFFFFFFFF;}
  // Kitsune glass card gradient (Hub tokens): violet glass top -> near-black bottom
  CARD1=blend(CARD,PINK,0.07f);CARD2=blend(CARD,0xFF000000,0.45f);
  int[] f=activeFade();p.edit().putInt("ui_bg",BG).putInt("ui_card",CARD).putInt("ui_card1",CARD1).putInt("ui_card2",CARD2).putInt("ui_acc",ACC).putInt("ui_mut",MUT).putInt("ui_fade0",f[0]).putInt("ui_fade1",f[1]).apply();}
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));g.setStroke(dp(1),alpha(MUT,0x33));return g;}
 GradientDrawable cardBg(int r){GradientDrawable g=new GradientDrawable();if(preset()==0){g.setColor(CARD);g.setCornerRadius(dp(Math.min(r,14)));g.setStroke(dp(1),alpha(MUT,0x26));}else{g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);g.setColors(new int[]{CARD1,CARD2});g.setCornerRadius(dp(24));g.setStroke(dp(1),alpha(PINK,0x44));}return g;}
 void styleInput(EditText e){e.setBackground(cardBg(16));e.setPadding(dp(16),dp(12),dp(16),dp(12));e.setHintTextColor(alpha(MUT,0x99));
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.setMargins(0,dp(6),0,dp(6));e.setLayoutParams(l);}
 void styleSwitch(Switch s){try{int[][] st={{android.R.attr.state_checked},{-android.R.attr.state_checked}};
  s.setThumbTintList(new android.content.res.ColorStateList(st,new int[]{0xFFFFFFFF,0xFF8E84A8}));
  s.setTrackTintList(new android.content.res.ColorStateList(st,new int[]{ACC,0xFF2A2138}));}catch(Exception ignored){}}
 float fontScale(){if(p==null)return 1f;float f=p.getFloat("font_scale",p.getBoolean("large_text",false)?1.15f:1f);return Math.max(0.85f,Math.min(1.3f,f));} int densityPad(){int d=p==null?1:p.getInt("density",1);return d==0?12:d==2?24:18;} int widthDp(){return (int)(getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density);} boolean wide(){return widthDp()>=600;} String sizeClass(){int w=widthDp();return w<360?"compact":w<600?"medium":w<840?"expanded":"large/foldable";} TextView tv(String s,int sz,int col,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sz*fontScale());t.setTextColor(col);t.setTypeface(font());if(bold)t.getPaint().setFakeBoldText(true);t.setPadding(dp(2),dp(2),dp(2),dp(2));t.setLineSpacing(dp(2),1.05f);return t;}
 Button btn(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);b.setTypeface(font());b.setTextColor(primary?Color.WHITE:TXT);b.setBackground(primary?gradBg(20):cardBg(20));b.setPadding(dp(16),dp(densityPad()-6),dp(16),dp(densityPad()-6));b.setMinHeight(dp(densityPad()==12?44:densityPad()==24?60:52));LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.setMargins(0,dp(4),0,dp(4));b.setLayoutParams(l);return b;}
 LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setBackground(cardBg(24));c.setPadding(dp(20),dp(densityPad()),dp(20),dp(densityPad()));LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);int side=wide()?Math.max(dp(16),(getResources().getDisplayMetrics().widthPixels-dp(840))/2):dp(16);l.setMargins(side,dp(6),side,dp(6));c.setLayoutParams(l);return c;}

 // ===== Concept 3 Modern Minimal Kitsune: line fox, moon, torii, hairline rows =====
 class FoxView extends View{FoxView(Context c){super(c);}
  protected void onMeasure(int w,int h){setMeasuredDimension(MeasureSpec.getSize(w),MeasureSpec.getSize(h));}
  protected void onDraw(Canvas cv){super.onDraw(cv);float W=getWidth(),H=getHeight();if(W<=0)return;
   Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);pt.setStyle(Paint.Style.STROKE);pt.setStrokeWidth(Math.max(2f,W*0.006f));pt.setStrokeCap(Paint.Cap.ROUND);pt.setStrokeJoin(Paint.Join.ROUND);pt.setColor(0xFFD8D2F0);
   Path f=new Path(); // sitting fox profile, single-weight line (original)
   f.moveTo(W*0.62f,H*0.08f);f.lineTo(W*0.66f,H*0.24f);f.lineTo(W*0.78f,H*0.10f);f.lineTo(W*0.80f,H*0.30f); // ears
   f.quadTo(W*0.88f,H*0.38f,W*0.84f,H*0.46f);f.lineTo(W*0.74f,H*0.50f); // snout
   f.quadTo(W*0.70f,H*0.62f,W*0.72f,H*0.78f);f.lineTo(W*0.74f,H*0.92f); // chest/front leg
   f.moveTo(W*0.62f,H*0.08f);f.quadTo(W*0.52f,H*0.30f,W*0.50f,H*0.55f);f.quadTo(W*0.48f,H*0.78f,W*0.58f,H*0.92f); // back
   f.moveTo(W*0.50f,H*0.62f);f.quadTo(W*0.18f,H*0.55f,W*0.12f,H*0.78f);f.quadTo(W*0.10f,H*0.96f,W*0.38f,H*0.96f);f.quadTo(W*0.66f,H*0.96f,W*0.74f,H*0.92f); // big tail sweep
   f.moveTo(W*0.22f,H*0.70f);f.quadTo(W*0.34f,H*0.82f,W*0.52f,H*0.86f);
   cv.drawPath(f,pt);
   Paint eye=new Paint(Paint.ANTI_ALIAS_FLAG);eye.setColor(ACC);cv.drawCircle(W*0.72f,H*0.36f,Math.max(2f,W*0.008f),eye);
   Paint dot=new Paint(Paint.ANTI_ALIAS_FLAG);dot.setColor(ACC);cv.drawCircle(W*0.92f,H*0.72f,W*0.028f,dot);}}
 class MoonView extends View{double frac;MoonView(Context c,double fr){super(c);frac=fr;}
  protected void onMeasure(int w,int h){setMeasuredDimension(MeasureSpec.getSize(w),MeasureSpec.getSize(h));}
  protected void onDraw(Canvas cv){float W=getWidth(),H=getHeight(),r=Math.min(W,H)/2f-4,cx=W/2,cy=H/2;
   Paint ring=new Paint(Paint.ANTI_ALIAS_FLAG);ring.setStyle(Paint.Style.STROKE);ring.setStrokeWidth(2);ring.setColor(alpha(MUT,0x88));cv.drawCircle(cx,cy,r,ring);
   Paint lit=new Paint(Paint.ANTI_ALIAS_FLAG);lit.setColor(0xFFE6E0FF);
   // crescent: lit disc clipped by shadow disc offset by phase
   cv.save();Path clip=new Path();clip.addCircle(cx,cy,r-2,Path.Direction.CW);cv.clipPath(clip);
   cv.drawCircle(cx,cy,r-2,lit);Paint sh=new Paint(Paint.ANTI_ALIAS_FLAG);sh.setColor(BG);
   float off=(float)((frac<0.5?1-frac*2:frac*2-1)*2*r*0.85f);float sx=frac<0.5?cx-off:cx+off;cv.drawCircle(sx,cy,r-2,sh);cv.restore();}}
 static double moonFrac(){double syn=29.53058867;double days=(System.currentTimeMillis()/86400000.0)-19723.0;double age=((days%syn)+syn)%syn;return age/syn;}
 static String moonName(double f){String[]n={"New Moon","Waxing Crescent","First Quarter","Waxing Gibbous","Full Moon","Waning Gibbous","Last Quarter","Waning Crescent"};return n[(int)Math.floor(((f+0.0625)%1)*8)];}
 ImageView assetImg(String n){ImageView v=new ImageView(this);try{v.setImageBitmap(BitmapFactory.decodeStream(getAssets().open(n)));}catch(Exception e){}v.setScaleType(ImageView.ScaleType.FIT_CENTER);return v;}
 View hairline(){View v=new View(this);v.setBackgroundColor(alpha(MUT,0x2E));v.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(1)));return v;}
 LinearLayout toriiDivider(){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(20),dp(14),dp(20),dp(6));
  View a=new View(this);a.setBackgroundColor(alpha(MUT,0x44));r.addView(a,new LinearLayout.LayoutParams(0,dp(1),1));
  TextView t=tv("  ⛩  ",15,ACC,false);t.setContentDescription("torii divider");r.addView(t);
  View b=new View(this);b.setBackgroundColor(alpha(MUT,0x44));r.addView(b,new LinearLayout.LayoutParams(0,dp(1),1));return r;}
 LinearLayout listRow(String icon,String title,String sub,String tabDest,String toggleKey,boolean toggleDef){
  LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);wrap.setPadding(dp(20),0,dp(20),0);
  LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(13),0,dp(13));
  TextView ic=tv(icon,15,MUT,false);ic.setGravity(Gravity.CENTER);GradientDrawable cd=new GradientDrawable();cd.setShape(GradientDrawable.OVAL);cd.setStroke(dp(1),alpha(MUT,0x55));ic.setBackground(cd);r.addView(ic,new LinearLayout.LayoutParams(dp(38),dp(38)));
  LinearLayout tx=new LinearLayout(this);tx.setOrientation(1);tx.setPadding(dp(14),0,0,0);tx.addView(tv(title,15,TXT,false));tx.addView(tv(sub,12,MUT,false));r.addView(tx,new LinearLayout.LayoutParams(0,-2,1));
  if(toggleKey!=null){Switch sw=new Switch(this);styleSwitch(sw);sw.setContentDescription(title);sw.setChecked(p.getBoolean(toggleKey,toggleDef));sw.setOnCheckedChangeListener((v,chk)->p.edit().putBoolean(toggleKey,chk).apply());r.addView(sw);}
  else r.addView(tv("›",20,MUT,false));
  if(tabDest!=null){r.setClickable(true);r.setOnClickListener(v->show(tabDest));}
  wrap.addView(r);wrap.addView(hairline());return wrap;}
 void build(){stopFade();root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);
  // Concept3 top bar: line fox, SleekGisk / MINIMAL, search, overflow — flat black, no hero banner
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(dp(18),dp(14),dp(18),dp(10));
  top.addView(assetImg(preset()==1?"kyubi-logo.png":preset()==2?"mischief-logo.png":"kitsune-logo.png"),new LinearLayout.LayoutParams(dp(40),dp(40)));
  LinearLayout ttl=new LinearLayout(this);ttl.setOrientation(1);ttl.setPadding(dp(10),0,0,0);
  ttl.addView(tv("SleekGisk",18,TXT,false));TextView mn=tv(preset()==1?"K Y U B I   S H R I N E":preset()==2?"\u2726 Mischief Mode":"M I N I M A L",9,preset()==2?PINK:MUT,false);ttl.addView(mn);top.addView(ttl,new LinearLayout.LayoutParams(0,-2,1));
  status=tv("",11,MUT,false);status.setVisibility(View.GONE);top.addView(status);
  Button search=new Button(this);search.setText("⌕");search.setTextSize(20);search.setTextColor(TXT);search.setBackground(bg(0x00000000,999));search.setContentDescription("Search SleekGisk");search.setOnClickListener(v->show("Search"));top.addView(search,new LinearLayout.LayoutParams(dp(44),dp(44)));
  Button more=new Button(this);more.setText("···");more.setTextSize(18);more.setTextColor(TXT);more.setBackground(bg(0x00000000,999));more.setContentDescription("Menu");more.setOnClickListener(v->overflowMenu());top.addView(more,new LinearLayout.LayoutParams(dp(44),dp(44)));
  root.addView(top);
  fadeView=new FadeView(this);fadeView.setContentDescription("Animated banner: "+new String[]{"Aurora","Sakura","Starfield","Waves","Grid","Minimal"}[Math.max(0,Math.min(5,p.getInt("banner",0)))]);
  root.addView(fadeView,new LinearLayout.LayoutParams(-1,p.getInt("banner",0)==5?dp(14):dp(76)));
  root.addView(hairline());
  scrollView=new ScrollView(this);content=new LinearLayout(this);content.setOrientation(1);content.setPadding(0,dp(4),0,dp(20));scrollView.addView(content);root.addView(scrollView,new LinearLayout.LayoutParams(-1,0,1));
  nav=null;setContentView(root);startFade();} // no bottom tabs: home rows + top bar navigate
 void show(String t){tab=t;showGen++;gatedBtns.clear();gatedBase.clear();gatedExtra.clear();gatedStyle.clear();content.removeAllViews();
  if(!t.equals("Home")){LinearLayout back=new LinearLayout(this);back.setPadding(dp(16),dp(6),dp(16),0);Button bb=btn("\u2039  Home",false);bb.setLayoutParams(new LinearLayout.LayoutParams(dp(120),-2));bb.setOnClickListener(v->show("Home"));back.addView(bb);content.addView(back);}
  if(t.equals("Home"))home();else if(t.equals("Search"))searchScreen();else if(t.equals("Presets"))presetsScreen();else if(t.equals("Backup"))backupScreen();else if(t.equals("About"))aboutScreen();else if(t.equals("Device")||t.equals("Misc"))device();else if(t.equals("Modules"))modules();else if(t.equals("Repos"))repos();else if(t.equals("Superuser"))superuser();else if(t.equals("AddSu"))addSuScreen();else if(t.equals("Terminal"))terminal();else if(t.equals("Logs"))logsScreen();else settings();}

 String bootId(){try{return new String(java.nio.file.Files.readAllBytes(new File("/proc/sys/kernel/random/boot_id").toPath()),"UTF-8").trim();}catch(Exception e){return "";}}
 // ONE module mutation per boot, across install/enable/remove/update. Disable,
 // cancel-staged and undo-remove are the safe direction and are never locked.
 // After the reboot that applies a change, the next mutation stays locked until
 // the user confirms that boot was clean (that confirmation = new trusted state).
 boolean mutationBlocked(){String b=bootId();if(b.isEmpty())return false;
  if(b.equals(p.getString("last_mutation_boot",""))||b.equals(p.getString("last_install_boot","")))return true;
  String pend=p.getString("pending_change","");String pendBoot=p.getString("pending_change_boot","");
  return !pend.isEmpty()&&!pendBoot.isEmpty()&&!pendBoot.equals(b);}
 String mutationBlockWhy(){String pend=p.getString("pending_change","");
  if(!pend.isEmpty()&&!bootId().equals(p.getString("pending_change_boot","")))return "🛑 Confirm clean boot first: \""+pend+"\" was applied by this reboot. If the phone is fine, tap Confirm clean boot in Modules. No new module change until then — one culprit at a time.";
  return "🛑 One module change per boot. Reboot, confirm clean boot, then make the next change. Stacking changes is how a phone bootloops with no known culprit. (Disable / Cancel staged / Undo remove are always allowed.)";}
 void recordMutation(String desc){appendLog("BRICK-WATCH","pending change staged: "+desc+" (one-per-boot lock on)");p.edit().putString("last_mutation_boot",bootId()).putString("pending_change",desc).putString("pending_change_boot",bootId()).apply();}
 void clearMutation(){appendLog("BOOT","clean boot confirmed / mutation lock cleared");p.edit().remove("boot_watchdog").remove("last_mutation_boot").remove("last_install_boot").remove("pending_change").remove("pending_change_boot").apply();}
 void logEvent(String e){appendLog("EVENT",e);if(p.getInt("log_level",1)==0)return;String old=p.getString("timeline","");String ts=new java.text.SimpleDateFormat("MMM d HH:mm",java.util.Locale.US).format(new java.util.Date());String nw=ts+"  "+e+(old.isEmpty()?"":"\n"+old);String[] ls=nw.split("\n");if(ls.length>8)nw=String.join("\n",java.util.Arrays.copyOf(ls,8));p.edit().putString("timeline",nw).apply();}
 LinearLayout toggleRow(String label,String key,boolean def){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.addView(tv(label,14,TXT,false),new LinearLayout.LayoutParams(0,-2,1));Switch sw=new Switch(this);styleSwitch(sw);sw.setContentDescription(label);sw.setChecked(p.getBoolean(key,def));sw.setOnCheckedChangeListener((v,chk)->p.edit().putBoolean(key,chk).apply());r.addView(sw);return r;}
 // Risk heuristic, explained in UI: scripts/webroot = more surface, pending remove = highest attention
 LinearLayout riskMeter(boolean dis,boolean pend,boolean action,boolean webui){int score=pend?3:(action&&webui)?3:(action||webui)?2:1;String lab=score==3?"▲ Risk: High":score==2?"▲ Risk: Medium":"● Risk: Low";int col=score==3?DANGER:score==2?EMBER:TEAL;LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(6),0,dp(2));r.addView(tv(lab+"  ",12,col,true));for(int i=0;i<3;i++){View seg=new View(this);GradientDrawable gd=new GradientDrawable();gd.setColor(i<score?col:0xFF2A2138);gd.setCornerRadius(dp(4));seg.setBackground(gd);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(36),dp(8));lp.setMargins(dp(2),0,dp(2),0);r.addView(seg,lp);}r.setContentDescription(lab);return r;}
 LinearLayout stepper(String[] steps,int active){LinearLayout r=new LinearLayout(this);r.setPadding(0,dp(8),0,dp(4));for(int i=0;i<steps.length;i++){LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.setGravity(Gravity.CENTER_HORIZONTAL);TextView dot=tv(i<active?"✓":String.valueOf(i+1),13,i<=active?Color.WHITE:MUT,true);dot.setGravity(Gravity.CENTER);GradientDrawable gd=new GradientDrawable();gd.setShape(GradientDrawable.OVAL);if(i<=active){gd.setColors(new int[]{PINK,ACC});}else gd.setColor(0xFF2A2138);gd.setStroke(dp(1),0x66FFFFFF);dot.setBackground(gd);col.addView(dot,new LinearLayout.LayoutParams(dp(30),dp(30)));TextView lb=tv(steps[i],11,i==active?TXT:MUT,i==active);lb.setGravity(Gravity.CENTER);col.addView(lb);r.addView(col,new LinearLayout.LayoutParams(0,-2,1));if(i<steps.length-1){View line=new View(this);line.setBackgroundColor(i<active?TEAL:0xFF2A2138);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(2),1);lp.setMargins(0,dp(15),0,0);r.addView(line,lp);}}return r;}

 void overflowMenu(){String[] items={"Dev made presets","Simple themes","Modules","Superuser","Terminal","Module repos","Logs & crash reports","Backup & Restore","Device & root combos","About SleekGisk","All settings"};
  String[] dest={"Presets","Presets","Modules","Superuser","Terminal","Repos","Logs","Backup","Device","About","Settings"};
  new AlertDialog.Builder(this).setTitle("SleekGisk").setItems(items,(d,w)->show(dest[w])).show();}
 void searchScreen(){LinearLayout c=card();c.addView(tv("Search",22,TXT,true));c.addView(tv("Jump straight to the exact screen — no submenu hunting.",13,MUT,false));
  EditText q=new EditText(this);q.setHint("Search presets, modules, root, backup…");q.setTextColor(TXT);q.setTypeface(font());styleInput(q);c.addView(q);content.addView(c);
  LinearLayout list=new LinearLayout(this);list.setOrientation(1);content.addView(list);
  String[][] idx={{"Dev made presets","Kyubi Shrine · Mischief Fox · Modern Minimal","Presets","preset theme kitsune kyubi mischief minimal foxfire"},
   {"Simple themes","Recolor only","Presets","theme color recolor monet phantom ember sakura"},
   {"Modules","Install / enable / disable","Modules","module install zip disable enable remove"},
   {"Superuser","Allowed / denied apps, roast","Superuser","root su grant deny policy roast"},
   {"Terminal","Root shell","Terminal","shell command root terminal"},
   {"Module repos","Catalog + compatibility","Repos","repo catalog download module"},
   {"Backup & Restore","Migration from Magisk, export settings","Backup","backup restore migration export import"},
   {"Device & root combos","Magisk / KernelSU / APatch compat","Device","device kernel gki kernelsu apatch magisk"},
   {"About SleekGisk","Version + parity, honest","About","about version parity"},
   {"Logs & crash reports","Crashes, errors, boot watchdog","Logs","log crash error brick boot watchdog debug"},
   {"All settings","General · Security · Modules · Appearance","Settings","settings options security appearance"}};
  Runnable render=()->{list.removeAllViews();String query=q.getText().toString().trim().toLowerCase();int shown=0;
   for(String[] e:idx){if(!query.isEmpty()&&!(e[0]+" "+e[1]+" "+e[3]).toLowerCase().contains(query))continue;shown++;
    list.addView(listRow("›",e[0],e[1],e[2],null,true));}
   if(shown==0)list.addView(tv("  No match. Try: preset, module, root, backup.",14,MUT,false));};
  q.addTextChangedListener(new android.text.TextWatcher(){public void afterTextChanged(android.text.Editable e){render.run();}public void beforeTextChanged(CharSequence a,int b,int cc,int d){}public void onTextChanged(CharSequence a,int b,int cc,int d){}});
  render.run();q.requestFocus();}
 void presetsScreen(){LinearLayout ap=settingCard("Dev made presets","Full hand-made layouts — hero, cards, rows and mood all change.");
  for(int i=0;i<PRESETS.length;i++){final int idx=i;
   int[][] pc={{0xFFA78BFA,0xFF7C6CF0},{0xFFFF4FD8,0xFF7C3AED},{0xFFFF5C8A,0xFF00E5CC}};
   ap.addView(previewRow(PRESETS[i]+" — "+PRESET_SUB[i],preset()==i,pc[i],()->{p.edit().putInt("dev_preset",idx).apply();applyTheme();build();show("Presets");}));}
  LinearLayout st=settingCard("Simple themes","Recolor only — layout stays on your dev made preset.");
  for(int i=0;i<THEMES.length;i++){final int idx=i;
   int[] cols=i==MONET_THEME&&monetCols!=null?monetCols:new int[]{Color.parseColor(THEMES[i][3]),Color.parseColor(THEMES[i][4])};
   st.addView(previewRow(THEMES[i][0],p.getInt("theme",0)==i,cols,()->{p.edit().putInt("theme",idx).apply();applyTheme();build();show("Presets");}));}
  Button all=btn("All settings",false);all.setOnClickListener(v->show("Settings"));content.addView(all);}
 void backupScreen(){content.addView(migrationCard());
  LinearLayout bk=settingCard("Settings backup","Export/import SleekGisk settings as JSON.");
  Button exp=btn("Export settings JSON",true);exp.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,"sleekgisk-config.json");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,43);});bk.addView(exp);
  Button imp=btn("Import settings JSON",false);imp.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,44);});bk.addView(imp);}
 void aboutScreen(){LinearLayout c=card();c.addView(tv("About SleekGisk",22,TXT,true));
  c.addView(tv("v"+versionName()+"  •  "+PRESETS[preset()]+"\nMagisk companion + migration handoff. By Cali.",14,MUT,false));
  Button dev=btn("Device & root combos",false);dev.setOnClickListener(v->show("Device"));c.addView(dev);content.addView(c);content.addView(parityCard());}
 void home(){if(preset()==1){homeKyubi();return;}if(preset()==2){homeMischief();return;}
  // Concept3 hero: line fox + kanji, ROOT STATUS, moon phase, torii, hairline settings list
  ImageView hero=assetImg("kitsune-hero.png");hero.setContentDescription("Kitsune line fox");LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(-1,dp(265));hl.setMargins(dp(8),dp(2),dp(8),0);hero.setLayoutParams(hl);content.addView(hero);
  LinearLayout stRow=new LinearLayout(this);stRow.setPadding(dp(20),dp(16),dp(20),0);stRow.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout stTx=new LinearLayout(this);stTx.setOrientation(1);
  stTx.addView(tv("ROOT STATUS",10,MUT,false));
  homeStatus=tv(Boolean.TRUE.equals(rootGranted)?"Root granted":Boolean.FALSE.equals(rootGranted)?"Root not granted":"Checking root…",27,TXT,false);stTx.addView(homeStatus);
  homeInfo=tv("Magisk  •  "+Build.MODEL,12,MUT,false);stTx.addView(homeInfo);
  LinearLayout pillRow=new LinearLayout(this);pillRow.setPadding(0,dp(8),0,0);
  pillRow.addView(chip(Boolean.TRUE.equals(rootGranted)?"● Active":Boolean.FALSE.equals(rootGranted)?"✗ Inactive":"▲ Checking",Boolean.TRUE.equals(rootGranted)?ACC:DANGER));stTx.addView(pillRow);
  stRow.addView(stTx,new LinearLayout.LayoutParams(0,-2,1));
  double mf=moonFrac();LinearLayout moonCol=new LinearLayout(this);moonCol.setOrientation(1);moonCol.setGravity(Gravity.CENTER_HORIZONTAL);
  TextView mp=tv("MOON PHASE",8,MUT,false);mp.setGravity(Gravity.CENTER);moonCol.addView(mp);
  moonCol.addView(new MoonView(this,mf),new LinearLayout.LayoutParams(dp(64),dp(64)));
  TextView mn2=tv(moonName(mf),11,TXT,false);mn2.setGravity(Gravity.CENTER);moonCol.addView(mn2);
  TextView mi=tv("Illumination "+Math.round((1-Math.cos(2*Math.PI*mf))/2*100)+"%",10,MUT,false);mi.setGravity(Gravity.CENTER);moonCol.addView(mi);
  stRow.addView(moonCol);content.addView(stRow);
  content.addView(toriiDivider());
  LinearLayout setHead=new LinearLayout(this);setHead.setPadding(dp(20),dp(8),dp(20),dp(2));setHead.addView(tv("Settings",16,TXT,false),new LinearLayout.LayoutParams(0,-2,1));
  TextView all=tv("All",12,ACC,false);all.setClickable(true);all.setOnClickListener(v->show("Settings"));setHead.addView(all);content.addView(setHead);
  content.addView(listRow("⛨","Root Access","Manage permissions",null,"auto_su",true));
  content.addView(listRow("▤","Modules","Install / enable / disable","Modules",null,true));
  content.addView(listRow("◎","Superuser","Apps allowed","Superuser",null,true));
  content.addView(listRow("◐","Foxfire Theme","Dev made presets + Simple themes","Presets",null,true));
  content.addView(listRow("◉","Logs & crash reports","Crashes · errors · boot watchdog","Logs",null,true));
  content.addView(listRow("☁","Backup & Restore","Migration + settings","Backup",null,true));
  content.addView(listRow("ⓘ","About SleekGisk","v"+versionName()+" · Concept 03","About",null,true));
 }

 LinearLayout statCell(String label,String val,String dest){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(14),dp(10),dp(14),dp(10));c.setBackground(cardBg(18));c.addView(tv(label,11,MUT,false));c.addView(tv(val,17,TXT,true));if(dest!=null){c.setClickable(true);c.setOnClickListener(v->show(dest));}return c;}
 void homeKyubi(){
  ImageView hero=assetImg("kyubi-hero.png");hero.setScaleType(ImageView.ScaleType.CENTER_CROP);hero.setContentDescription("Nine-tail fox, torii gate, full moon");
  LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(-1,dp(430));content.addView(hero,hl);
  LinearLayout c=card();LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);
  r.addView(assetImg("kyubi-logo.png"),new LinearLayout.LayoutParams(dp(52),dp(52)));
  LinearLayout tx=new LinearLayout(this);tx.setOrientation(1);tx.setPadding(dp(12),0,0,0);
  homeStatus=tv(Boolean.TRUE.equals(rootGranted)?"Root granted":Boolean.FALSE.equals(rootGranted)?"Root not granted":"Checking root…",21,TXT,true);tx.addView(homeStatus);
  homeInfo=tv("Magisk  •  Verified  •  "+Build.MODEL,12,MUT,false);tx.addView(homeInfo);r.addView(tx,new LinearLayout.LayoutParams(0,-2,1));
  r.addView(chip(Boolean.TRUE.equals(rootGranted)?"● Active":"▲ Checking",Boolean.TRUE.equals(rootGranted)?SUCCESS:WARNING));c.addView(r);
  Button manage=btn("Manage Root  →",true);manage.setOnClickListener(v->show("Superuser"));c.addView(manage);content.addView(c);
  LinearLayout stats=new LinearLayout(this);stats.setPadding(dp(16),dp(2),dp(16),dp(2));
  LinearLayout a=statCell("▤ Modules","Open","Modules");stats.addView(a,new LinearLayout.LayoutParams(0,-2,1));
  LinearLayout b=statCell("◎ Superuser","Open","Superuser");LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(0,-2,1);bl.setMargins(dp(8),0,dp(8),0);stats.addView(b,bl);
  stats.addView(statCell("◷ Terminal","Shell","Terminal"),new LinearLayout.LayoutParams(0,-2,1));content.addView(stats);
  LinearLayout mh=new LinearLayout(this);mh.setPadding(dp(20),dp(16),dp(20),dp(2));mh.addView(tv("Modules",17,TXT,true),new LinearLayout.LayoutParams(0,-2,1));
  TextView see=tv("See all",12,PINK,false);see.setClickable(true);see.setOnClickListener(v->show("Modules"));mh.addView(see);content.addView(mh);
  content.addView(listRow("▤","Modules","Install / enable / disable","Modules",null,true));
  content.addView(listRow("⛨","Root Access","Manage permissions",null,"auto_su",true));
  content.addView(listRow("◐","Dev made presets","Kyubi Shrine · tap to change","Presets",null,true));
  content.addView(listRow("☁","Backup & Restore","Migration + settings","Backup",null,true));
  content.addView(listRow("ⓘ","About SleekGisk","v"+versionName()+" · Kyubi Shrine","About",null,true));
 }
 void homeMischief(){
  LinearLayout head=new LinearLayout(this);head.setOrientation(1);head.setPadding(dp(20),dp(18),dp(20),dp(4));
  head.addView(tv("Hey, trickster ✦",30,TXT,true));
  homeStatus=tv(Boolean.TRUE.equals(rootGranted)?"Root is feeling playful today":Boolean.FALSE.equals(rootGranted)?"Root not granted — grant SleekGisk in Magisk":"Checking root…",14,MUT,false);head.addView(homeStatus);
  homeInfo=tv(Build.MODEL+"  •  Mischief Fox",12,MUT,false);head.addView(homeInfo);content.addView(head);
  LinearLayout mood=card();LinearLayout mr=new LinearLayout(this);mr.addView(tv("Fox Mood",17,TXT,true),new LinearLayout.LayoutParams(0,-2,1));
  TextView sh=tv("Shuffle",13,TEAL,false);sh.setClickable(true);sh.setOnClickListener(v->{p.edit().putInt("fox_mood",(p.getInt("fox_mood",0)+1)%5).apply();show("Home");});mr.addView(sh);mood.addView(mr);
  mood.addView(tv("Tap to change vibe",12,MUT,false));
  String[] moods={"Sly","Sleepy","Excited","Angry","Love"};String[] files={"mood-sly.png","mood-sleepy.png","mood-excited.png","mood-angry.png","mood-love.png"};
  LinearLayout row=new LinearLayout(this);row.setPadding(0,dp(10),0,0);
  for(int i=0;i<5;i++){final int idx=i;LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.setGravity(Gravity.CENTER_HORIZONTAL);
   ImageView im=assetImg(files[i]);im.setContentDescription(moods[i]+" fox mood");
   if(p.getInt("fox_mood",0)==i){GradientDrawable ring=new GradientDrawable();ring.setShape(GradientDrawable.OVAL);ring.setStroke(dp(2),PINK);im.setBackground(ring);im.setPadding(dp(3),dp(3),dp(3),dp(3));}
   col.addView(im,new LinearLayout.LayoutParams(dp(56),dp(56)));
   TextView lb=tv(moods[i],11,p.getInt("fox_mood",0)==i?TXT:MUT,false);lb.setGravity(Gravity.CENTER);col.addView(lb);
   col.setClickable(true);col.setOnClickListener(v->{p.edit().putInt("fox_mood",idx).apply();show("Home");});
   row.addView(col,new LinearLayout.LayoutParams(0,-2,1));}
  mood.addView(row);content.addView(mood);
  LinearLayout th=new LinearLayout(this);th.setPadding(dp(20),dp(14),dp(20),dp(2));th.addView(tv("Foxfire Toggles",17,TXT,true),new LinearLayout.LayoutParams(0,-2,1));th.addView(chip("ON",TEAL));content.addView(th);
  content.addView(listRow("🔥","Pink Foxfire","Soft & warm · auto-su",null,"auto_su",true));
  content.addView(listRow("🔥","Teal Foxfire","Cool & chill · roast repeat su",null,"su_roast",true));
  LinearLayout sh2=new LinearLayout(this);sh2.setPadding(dp(20),dp(16),dp(20),dp(6));sh2.addView(tv("Seasonal Tails",17,TXT,true),new LinearLayout.LayoutParams(0,-2,1));
  TextView cu=tv("Customize",12,PINK,false);cu.setClickable(true);cu.setOnClickListener(v->show("Presets"));sh2.addView(cu);content.addView(sh2);
  String[] tails={"Spring","Summer","Winter"};String[] tfiles={"tail-spring.png","tail-summer.png","tail-winter.png"};
  LinearLayout trow=new LinearLayout(this);trow.setPadding(dp(16),0,dp(16),0);
  for(int i=0;i<3;i++){LinearLayout col=new LinearLayout(this);col.setOrientation(1);
   ImageView im=assetImg(tfiles[i]);im.setScaleType(ImageView.ScaleType.CENTER_CROP);im.setContentDescription(tails[i]+" tail");
   col.addView(im,new LinearLayout.LayoutParams(-1,dp(84)));col.addView(tv(tails[i],12,TXT,false));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(i>0)lp.setMargins(dp(8),0,0,0);trow.addView(col,lp);}
  content.addView(trow);
  LinearLayout uh=new LinearLayout(this);uh.setPadding(dp(20),dp(16),dp(20),dp(2));uh.addView(tv("Superuser",17,TXT,true),new LinearLayout.LayoutParams(0,-2,1));
  TextView va=tv("View all",12,PINK,false);va.setClickable(true);va.setOnClickListener(v->show("Superuser"));uh.addView(va);content.addView(uh);
  content.addView(listRow("◎","Superuser","Apps allowed / denied","Superuser",null,true));
  content.addView(listRow("▤","Modules","Install / enable / disable","Modules",null,true));
  LinearLayout roast=card();roast.addView(tv("🦊  Roast: Nice try. Already-allowed apps asking again get roasted.",13,TXT,false));
  Button pv=btn("Preview a roast",false);pv.setOnClickListener(v->toast(roastLine("System UI",2,(int)(System.currentTimeMillis()%97))));roast.addView(pv);content.addView(roast);
 }
 void modules(){LinearLayout top=card();top.addView(tv("Modules",20,TXT,true));top.addView(tv("/data/adb/modules — changes apply after reboot.",13,MUT,false));top.addView(stepper(new String[]{"Pick ZIP","Verify","Install","Reboot"},0));top.addView(tv("Risk meter: Low = plain module · Medium = action.sh or WebUI · High = both, or pending removal.",12,MUT,false));top.addView(tv("🛡 Brick guard (always on): ZIP + scripts scanned · snapshot before every change · ONE mutation per boot · installs land DISABLED (quarantine) · remove only after a proven disabled boot · undo/cancel always allowed.",12,SUCCESS,false));
  String pend=p.getString("pending_change","");
  if(!pend.isEmpty()&&!bootId().equals(p.getString("pending_change_boot",""))){LinearLayout pc=card();pc.addView(tv("Did this boot come up clean?",17,TXT,true));pc.addView(tv("Last change applied by this reboot: "+pend+"\nIf everything works, confirm — that becomes the trusted state and unlocks the next single change. If something is broken, Disable that module / Restore snapshot below instead.",13,MUT,false));Button cf=gateP(btn("✓ Confirm clean boot",true));cf.setOnClickListener(v->run(SNAPSHOT,x->{clearMutation();logEvent("Confirmed clean boot: "+pend);toast("Trusted state saved ✓");show("Modules");}));pc.addView(cf);content.addView(pc);}
  else if(mutationBlocked())top.addView(tv(mutationBlockWhy(),13,WARNING,false));
  Button inst=gateP(btn("Install module ZIP",true));inst.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/zip","application/octet-stream"});i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,42);});top.addView(inst);
  Button ref=btn("Refresh",false);ref.setOnClickListener(v->show("Modules"));top.addView(ref);content.addView(top);
  LinearLayout rescue=card();rescue.addView(tv("🛟 Rescue — if a module breaks boot",17,TXT,true));
  rescue.addView(tv("Magisk safe mode: hold Volume Down a few seconds before the boot animation, release when it appears. All modules + Zygisk turn OFF, phone boots clean. Magisk also auto-enters safe mode after 2 failed boots. Then disable the last module here and reboot. Never factory reset for a module — a module cannot brick hardware, and safe mode / disable flag always recovers it if Magisk itself starts.",13,MUT,false));
  Button disAll=gateD(btn("Disable ALL modules",false),true);disAll.setOnClickListener(v->confirmForce("Disable ALL modules?","Snapshot first, then every module gets a disable flag. Reboot after. Restore snapshot undoes this.",()->run(SNAPSHOT+"; for d in /data/adb/modules/*/; do touch \"$d/disable\"; done; echo __SLEEK_DISABLED_ALL__",x->{logEvent("Disabled ALL modules (rescue)");toast(x.contains("__SLEEK_DISABLED_ALL__")?"All modules disabled — reboot":"Failed: "+x);show("Modules");})));rescue.addView(disAll);
  Button restore=gate(btn("Restore last snapshot",false),true);restore.setOnClickListener(v->confirmForce("Restore module snapshot?","Puts enable/disable/remove flags back exactly as the last snapshot. Reboot after.",()->run(RESTORE_SNAPSHOT,x->{boolean ok=x.contains("__SLEEK_RESTORED__");if(ok)recordMutation("Restore snapshot (unknown modules quarantined, staged cancelled)");toast(ok?"Snapshot restored — reboot. Unknown modules quarantined disabled.":"No snapshot found");show("Modules");})));rescue.addView(restore);
  Button safeReboot=gate(btn("Reboot to Safe Mode",false),true);safeReboot.setOnClickListener(v->confirmForce("Reboot to Safe Mode?","All modules + Zygisk off next boot. Re-enable one at a time after.",()->run("setprop persist.sys.safemode 1; reboot",x->{})));rescue.addView(safeReboot);
  Button reboot=gate(btn("Reboot now (apply changes)",true),true,1);reboot.setOnClickListener(v->confirmForce("Reboot now?","Applies pending module installs/removes/flags.",()->run("reboot",x->{})));rescue.addView(reboot);
  content.addView(rescue);
  TextView load=tv("Loading modules (needs root grant)…",14,MUT,false);content.addView(load);
  final int gen=showGen;run("for d in /data/adb/modules/*/; do [ -d \"$d\" ] || continue; echo \"===$(basename $d)\"; cat \"$d/module.prop\" 2>/dev/null; echo; [ -f \"$d/disable\" ] && echo state=disabled || echo state=enabled; [ -f \"$d/remove\" ] && echo pending=remove; [ -f \"$d/action.sh\" ] && echo action=yes; [ -d \"$d/webroot\" ] && echo webui=yes; [ -d \"/data/adb/modules_update/$(basename $d)\" ] && echo pending=update; done; for d in /data/adb/modules_update/*/; do [ -d \"$d\" ] || continue; [ -d \"/data/adb/modules/$(basename $d)\" ] && continue; echo \"===$(basename $d)\"; cat \"$d/module.prop\" 2>/dev/null; echo; echo state=staged; echo pending=update; done; echo __SLEEK_MODULES_OK__",o->{if(gen!=showGen)return;content.removeView(load);boolean suOk=o.contains("__SLEEK_MODULES_OK__");String clean=o.replace("__SLEEK_MODULES_OK__","");java.util.List<String>blocks=moduleBlocks(clean);
   if(!suOk||looksLikeSuFailure(clean)&&blocks.isEmpty()){setRootState(false,"Root: not granted / not detected");LinearLayout e=card();e.addView(tv("No modules to show",17,TXT,true));e.addView(tv("Root not granted / su not available, so /data/adb/modules cannot be read. Grant SleekGisk in Magisk, then Refresh. Greyed actions need root.",14,MUT,false));if(!clean.trim().isEmpty())e.addView(tv(clean.trim(),12,MUT,false));content.addView(e);return;}
   setRootState(true,"Root: granted ✓");if(blocks.isEmpty()){LinearLayout e=card();e.addView(tv("No modules installed",17,TXT,true));e.addView(tv("Root works, /data/adb/modules is empty. Install a module ZIP above.",14,MUT,false));content.addView(e);return;}
   int sortMode=p.getInt("module_sort",0); if(sortMode!=0)java.util.Collections.sort(blocks,(a,b)->{boolean da=a.contains("state=disabled"),db=b.contains("state=disabled");if(sortMode==2&&da!=db)return da?-1:1;int ra=(a.contains("action=yes")?1:0)+(a.contains("webui=yes")?1:0),rb=(b.contains("action=yes")?1:0)+(b.contains("webui=yes")?1:0);if(sortMode==1&&ra!=rb)return rb-ra;return a.compareToIgnoreCase(b);});
   for(String block:blocks){String[] lines=block.trim().split("\n");String id=lines[0].trim();Map<String,String>m=new HashMap<>();for(String l:lines){int e=l.indexOf('=');if(e>0)m.put(l.substring(0,e).trim(),l.substring(e+1).trim());}
    boolean dis="disabled".equals(m.get("state"))||block.contains("state=disabled");
    boolean pendRemove="remove".equals(m.get("pending"))||block.contains("pending=remove");
    LinearLayout c=card();
    LinearLayout titleRow=new LinearLayout(this);titleRow.setGravity(Gravity.CENTER_VERTICAL);
    TextView nameTv=tv(m.getOrDefault("name",id),18,dis?MUT:TXT,true);titleRow.addView(nameTv,new LinearLayout.LayoutParams(0,-2,1));
    titleRow.addView(chip(dis?"✗ DISABLED":"✓ ENABLED",dis?PINK:SUCCESS));c.addView(titleRow);
    boolean pendUpdate="update".equals(m.get("pending"))||block.contains("pending=update");boolean staged="staged".equals(m.get("state"));
    if(pendRemove||pendUpdate){LinearLayout pr=new LinearLayout(this);pr.setPadding(0,dp(6),0,0);if(pendRemove)pr.addView(chip("REMOVE ON REBOOT — undo below",WARNING));if(pendUpdate)pr.addView(chip(staged?"INSTALLS ON REBOOT":"UPDATE ON REBOOT",WARNING));c.addView(pr);}
    c.addView(tv(id+"  •  "+m.getOrDefault("version","")+"  •  "+m.getOrDefault("author",""),13,MUT,false));
    TextView descTv=tv(m.getOrDefault("description",""),14,MUT,false);if(dis)descTv.setAlpha(0.55f);c.addView(descTv);if(p.getBoolean("show_risk",true))c.addView(riskMeter(dis,pendRemove,"yes".equals(m.get("action"))||block.contains("action=yes"),"yes".equals(m.get("webui"))||block.contains("webui=yes")));
    LinearLayout row=new LinearLayout(this);boolean idOk=validModuleId(id);
    if(!staged){Button tog=gate(btn(dis?"Enable":"Disable",dis),idOk,dis?1:2);tog.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));tog.setOnClickListener(v->{
     if(dis&&mutationBlocked()){new AlertDialog.Builder(this).setTitle("🛑 Brick guard").setMessage(mutationBlockWhy()).setPositiveButton("OK",null).show();return;}
     confirmForce((dis?"Enable ":"Disable ")+id+"?",dis?"Snapshot first. This is THE one module change for this boot: enable, reboot, confirm clean boot before any other install/enable/remove.":"Snapshot first. Disabling is the safe direction and is never locked. Takes effect after reboot.",()->run(SNAPSHOT+"; "+(dis?"rm -f '/data/adb/modules/"+id+"/disable'":"touch '/data/adb/modules/"+id+"/disable'")+"; ls '/data/adb/modules/"+id+"/disable' 2>/dev/null && echo __FLAG_ON__ || echo __FLAG_OFF__",x->{boolean ok=dis?x.contains("__FLAG_OFF__"):x.contains("__FLAG_ON__");if(ok&&dis)recordMutation("Enabled "+id);if(ok&&!dis)p.edit().putString("disabled_boot_"+id,bootId()).apply();logEvent((dis?"Enabled ":"Disabled ")+id+" (after reboot)");toast(ok?"Done — reboot to apply":"Flag did not stick: "+x);show("Modules");}));});row.addView(tog);}
    if(pendRemove){Button undo=gate(btn("Undo remove",true),idOk,1);undo.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));undo.setOnClickListener(v->run("rm -f '/data/adb/modules/"+id+"/remove'; echo __UNDONE__",x->{clearMutation();logEvent("Undid removal of "+id);toast("Removal undone ✓");show("Modules");}));row.addView(undo);}
    else if(!staged){Button rem=gateD(btn("Remove",false),idOk);rem.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));rem.setOnClickListener(v->{
     if(!dis){new AlertDialog.Builder(this).setTitle("Disable first, prove a clean boot").setMessage(id+" is still enabled. SleekGisk never removes a live module: Disable it, reboot, confirm the phone is fine without it, THEN Remove. That way removal can never be the change that breaks boot.").setPositiveButton("OK",null).show();return;}
     if(bootId().equals(p.getString("disabled_boot_"+id,""))){new AlertDialog.Builder(this).setTitle("Reboot first").setMessage("You disabled "+id+" this boot, so it is still loaded right now. Reboot and confirm clean boot, then Remove.").setPositiveButton("OK",null).show();return;}
     if(mutationBlocked()){new AlertDialog.Builder(this).setTitle("🛑 Brick guard").setMessage(mutationBlockWhy()).setPositiveButton("OK",null).show();return;}
     run("cat '/data/adb/modules/"+id+"/uninstall.sh' 2>/dev/null; echo __SLEEK_UNINSTALL_EOF__",script->{java.util.List<String>danger=scriptDanger(script);
      if(!danger.isEmpty()){new AlertDialog.Builder(this).setTitle("🛑 Brick guard stopped this").setMessage("uninstall.sh for "+id+" would: "+String.join(", ",danger)+".\n\nRemove is blocked. Keep it disabled instead — disabled is fully off and safe.").setPositiveButton("OK",null).show();return;}
      confirmForce("Remove "+id+"?","Already disabled and proven off for a full boot. Snapshot first, then Magisk remove flag; uninstall.sh (scanned clean) runs next boot. Undoable here until you reboot.",()->run(SNAPSHOT+"; touch '/data/adb/modules/"+id+"/remove'; [ -f '/data/adb/modules/"+id+"/remove' ] && echo __MARKED__",x->{boolean ok=x.contains("__MARKED__");if(ok)recordMutation("Removed "+id);logEvent("Marked "+id+" for removal on reboot");toast(ok?"Marked — Undo remove works until reboot":"Remove flag did not stick");show("Modules");}));});});row.addView(rem);}
    if(pendUpdate){Button cancelUp=gateD(btn(staged?"Cancel install":"Cancel update",false),idOk);cancelUp.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));cancelUp.setOnClickListener(v->confirm("Cancel staged "+(staged?"install":"update")+" of "+id+"?","Deletes /data/adb/modules_update/"+id+" before reboot. Installed version untouched.",()->run("rm -rf '/data/adb/modules_update/"+id+"'; [ -d '/data/adb/modules_update/"+id+"' ] || echo __CANCELLED__",x->{boolean ok=x.contains("__CANCELLED__");if(ok)clearMutation();logEvent("Cancelled staged update "+id);toast(ok?"Staged change cancelled ✓":"Cancel failed — still staged");show("Modules");})));row.addView(cancelUp);}if("yes".equals(m.get("action"))||block.contains("action=yes")){Button act=gate(btn("▶ Action",false),idOk);act.setOnClickListener(v->run("cat '/data/adb/modules/"+id+"/action.sh' 2>/dev/null; echo __SLEEK_ACTION_EOF__",script->{java.util.List<String>danger=scriptDanger(script);if(!danger.isEmpty()){new AlertDialog.Builder(this).setTitle("🛑 Brick guard stopped this").setMessage("action.sh for "+id+" would: "+String.join(", ",danger)+". Not running it.").setPositiveButton("OK",null).show();return;}confirmForce("Run action.sh for "+id+"?","Scanned clean. Runs module action script as root, output shown.",()->run("sh '/data/adb/modules/"+id+"/action.sh'",x->toast(x.length()>400?x.substring(0,400):x)));}));row.addView(act);}
    if("yes".equals(m.get("webui"))||block.contains("webui=yes"))c.addView(tv("WebUI available in KernelSU/APatch/MMRL managers (webroot/)",12,MUT,false));
    if(!idOk)c.addView(tv("Unusual module id - actions disabled for safety.",13,PINK,false));c.addView(row);content.addView(c);}});}

 // --- Device detection + root-method compatibility (honest, local checks) ---

 boolean pkg(String n){try{getPackageManager().getPackageInfo(n,0);return true;}catch(Exception e){return false;}}

 // --- Magisk -> SleekGisk migration: preflight, backup, verify (never flashes, never auto-reboots) ---
 static final String PREFLIGHT="echo uid=$(id -u); echo magisk=$(magisk -v 2>/dev/null):$(magisk -V 2>/dev/null); echo slot=$(getprop ro.boot.slot_suffix); echo device=$(getprop ro.product.device); echo fingerprint=$(getprop ro.build.fingerprint); dumpsys battery 2>/dev/null | grep -E 'level:|status:'; echo modules=$(ls /data/adb/modules 2>/dev/null | wc -l); ls /data/adb/modules 2>/dev/null; echo policies=$(magisk --sqlite 'SELECT count(*) FROM policies;' 2>/dev/null); echo settings=$(magisk --sqlite 'SELECT count(*) FROM settings;' 2>/dev/null); echo denylist_status=$(magisk --denylist status 2>/dev/null); echo denylist_count=$(magisk --denylist ls 2>/dev/null | wc -l); echo images:; ls /sdcard/Download/*boot*.img /sdcard/Download/*init_boot*.img /sdcard/*boot*.img 2>/dev/null; echo backup=$(ls /sdcard/Download/sleekgisk-backup 2>/dev/null | wc -l); df -h /data | tail -1";
 static final String BACKUP="mkdir -p /sdcard/Download/sleekgisk-backup/module-props && cp /data/adb/magisk.db /sdcard/Download/sleekgisk-backup/magisk.db 2>/dev/null; magisk --sqlite 'SELECT * FROM policies;' > /sdcard/Download/sleekgisk-backup/policies.txt 2>/dev/null; magisk --sqlite 'SELECT * FROM settings;' > /sdcard/Download/sleekgisk-backup/settings.txt 2>/dev/null; magisk --denylist ls > /sdcard/Download/sleekgisk-backup/denylist.txt 2>/dev/null; ls /data/adb/modules > /sdcard/Download/sleekgisk-backup/modules.txt 2>/dev/null; for d in /data/adb/modules/*/; do cp \"$d/module.prop\" \"/sdcard/Download/sleekgisk-backup/module-props/$(basename $d).prop\" 2>/dev/null; [ -f \"$d/disable\" ] && echo \"$(basename $d) disabled\" >> /sdcard/Download/sleekgisk-backup/modules.txt; done; getprop ro.build.fingerprint > /sdcard/Download/sleekgisk-backup/fingerprint.txt; magisk -v > /sdcard/Download/sleekgisk-backup/magisk-version.txt 2>/dev/null; echo BACKUP_DONE; ls -l /sdcard/Download/sleekgisk-backup";
 static final String VERIFY="echo modules_now=$(ls /data/adb/modules 2>/dev/null | wc -l); echo modules_backup=$(grep -vc disabled /sdcard/Download/sleekgisk-backup/modules.txt 2>/dev/null); echo policies_now=$(magisk --sqlite 'SELECT count(*) FROM policies;' 2>/dev/null); echo policies_backup=$(wc -l < /sdcard/Download/sleekgisk-backup/policies.txt 2>/dev/null); echo denylist_now=$(magisk --denylist ls 2>/dev/null | wc -l); echo denylist_backup=$(wc -l < /sdcard/Download/sleekgisk-backup/denylist.txt 2>/dev/null); echo settings_now=$(magisk --sqlite 'SELECT count(*) FROM settings;' 2>/dev/null); echo magisk_now=$(magisk -v 2>/dev/null); cat /sdcard/Download/sleekgisk-backup/magisk-version.txt 2>/dev/null";
 static String migVerdict(String o){StringBuilder b=new StringBuilder();boolean root=o.contains("uid=0");boolean daemon=o.contains("magisk=")&&!o.contains("magisk=:");
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("level: (\\d+)").matcher(o);int lvl=m.find()?Integer.parseInt(m.group(1)):-1;
  boolean img=o.contains(".img");boolean bak=!o.contains("backup=0");
  b.append(root?"✓ Root works\n":"✗ STOP — grant SleekGisk root in Magisk, then run this again\n");
  b.append(daemon?"✓ Magisk is running\n":"✗ STOP — Magisk is not responding. Reboot once, then run this again\n");
  b.append(lvl>=50?"✓ Battery "+lvl+"%\n":lvl>=0?"⚠ Battery "+lvl+"% — charge to 50% or more first\n":"⚠ Battery unknown — plug in first\n");
  b.append(img?"✓ Rollback image found in Download\n":"✗ STOP — no rollback image. Put your stock + patched boot/init_boot .img in Download (and a copy off the phone), then run this again\n");
  b.append(bak?"✓ Backup found\n":"• No backup yet — that's Step 2\n");
  boolean go=root&&daemon&&img&&lvl>=50;
  b.append(go?(bak?"\nAll checks pass. Go to Step 3.\n":"\nChecks pass. Go to Step 2.\n"):"\nFix every ✗ / ⚠ above before Step 3.\n");
  b.append("\nDetails:\n").append(o);return b.toString();}
 LinearLayout migrationCard(){LinearLayout c=card();c.addView(tv("Move from Magisk to SleekGisk",19,TXT,true));
  c.addView(tv("Your modules, settings and root grants stay on the phone — only the app changes. Do the 4 steps in order, in one sitting.\n\n⚠ Never tap \"Uninstall\" or \"Restore Images\" inside Magisk. Never reboot in the middle.\nNo move is 100% guaranteed — these steps check everything first and keep a way back.",13,MUT,false));
  TextView out=tv("Results show here.",13,TXT,false);
  c.addView(tv("Step 1 — Check everything is ready",15,TXT,true));
  Button pre=gateP(btn("1 · Run checks",true));pre.setOnClickListener(v->run(PREFLIGHT,o->out.setText(migVerdict(o))));c.addView(pre);
  c.addView(tv("Step 2 — Save a backup",15,TXT,true));
  c.addView(tv("Copies your module list, settings and root grants to Download/sleekgisk-backup. Nothing is changed or deleted.",13,MUT,false));
  Button bak=gate(btn("2 · Save backup",false));bak.setOnClickListener(v->confirm("Save backup?","Copies your module list, settings and root grants to Download/sleekgisk-backup. Nothing is changed or deleted.",()->run(BACKUP,o->out.setText(o.contains("BACKUP_DONE")?"✓ Backup saved. Go to Step 3.\n\n"+o:"⚠ Backup may be incomplete. Do not swap yet — check this output:\n"+o))));c.addView(bak);
  c.addView(tv("Step 3 — Swap the app",15,TXT,true));
  c.addView(tv("Only start when Step 1 is all ✓ and Step 2 is saved.\n1. Keep the official Magisk APK on the phone, just in case.\n2. Open Android Settings → Apps → Magisk → Uninstall. (Only the app — this does not remove root or modules.)\n3. Install the SleekGisk APK right away. Do not reboot first.\n4. Open SleekGisk and check root works.\n\n⚠ If anything looks wrong, stop and reinstall the official Magisk app. Your modules and grants are untouched.",13,MUT,false));
  c.addView(tv("Step 4 — Check nothing was lost",15,TXT,true));
  Button ver=gate(btn("4 · Check my stuff carried over",false));ver.setOnClickListener(v->run(VERIFY,o->out.setText("Numbers should match (root grants may be 1 higher — that's SleekGisk itself). If a number dropped, reinstall the official Magisk app and compare again.\n\n"+o)));c.addView(ver);
  c.addView(tv("Going back (rollback)\n• App problem only: reinstall the official Magisk app. Done — modules and grants never moved.\n• Phone won't boot: flash your rollback boot/init_boot image from Download.\n\nWhat does not carry over: the old Magisk app's own screen settings. Anything the checks can't read shows up as a number mismatch in Step 4 — nothing is hidden.",13,MUT,false));
  c.addView(out);
  return c;}

 LinearLayout parityCard(){LinearLayout c=card();c.addView(tv("Parity — Magisk + forks, honest",18,TXT,true));
  c.addView(tv("✓ Real here: modules install/enable/disable/remove/action, WebUI detect, root shell terminal, su popup+log, add/edit/remove policies, denylist status/count (migration), logs, reboot grid, device/root-method detect + compat grey, bundled repo catalog Chinese→English, 3 dev made presets + simple themes, Monet, fades, banners, migration preflight/backup/verify.\n✓ In SleekGisk fork (unflashed): daemon, boot/init_boot patch, upstream superuser/modules.\n✗ Not yet real: SuList (Delta), App Profile (KernelSU), KPM (APatch), OTA boot streaming, timed-grant UI, live repo fetch (companion no-INTERNET by design), full TTY/ANSI terminal (companion = 1-command shell), timed grants in companion (forever only here).\nBy design, never: root-hiding, DenyList/HMA configuring, integrity/keybox bypass.",13,MUT,false));return c;}
 void device(){LinearLayout c=card();c.addView(tv("Device & root combos",20,TXT,true));
  String model=Build.MODEL,dev=Build.DEVICE,brand=Build.BRAND,rel=Build.VERSION.RELEASE;int api=Build.VERSION.SDK_INT;
  String kernel=System.getProperty("os.version","?");String arch=Build.SUPPORTED_ABIS.length>0?Build.SUPPORTED_ABIS[0]:"?";
  boolean gki=kernel.matches(".*android(12|13|14|15|16)-(5\\.10|5\\.15|6\\.1|6\\.6|6\\.12).*")||kernel.matches(".*(5\\.10|5\\.15|6\\.1|6\\.6|6\\.12)[^ ]*-android.*");
  c.addView(tv(brand+" "+model+" ("+dev+")\nAndroid "+rel+" API "+api+"  •  "+arch+"\nKernel "+kernel+"\nGKI: "+(gki?"detected from kernel string":"not detected (unknown is not impossible)")+"  •  init_boot: "+(api>=33?"likely (A13+)":"boot only likely"),14,MUT,false));
  TextView det=tv("Detecting root method…",14,TXT,false);c.addView(det);content.addView(c);
  run("echo magisk=$(magisk -v 2>/dev/null); echo ksu=$(cat /data/adb/ksu/version 2>/dev/null); ls -d /data/adb/magisk /data/adb/ksu /data/adb/ap 2>/dev/null; id",o->{
   boolean mag=o.matches("(?s).*magisk=\\S+.*")||o.contains("/data/adb/magisk")||pkg("com.topjohnwu.magisk");
   boolean ksu=o.contains("/data/adb/ksu")||pkg("me.weishu.kernelsu");
   boolean apa=o.contains("/data/adb/ap")||pkg("me.bmax.apatch");
   det.setText("Current: "+(mag?"✓ Magisk":ksu?"✓ KernelSU":apa?"✓ APatch":"? none detected / root not granted")+"\n"+o);setRootState(o.contains("uid=0"),o.contains("uid=0")?"Root: granted ✓":"Root: not granted / not detected");});
  // method, requirement, compatible?, why
  Object[][] m={
   {"Magisk (official / Sleek fork)","boot/init_boot patch, A6+",api>=23,"Patches boot (init_boot A13+ Pixel). Works non-GKI+GKI."},
   {"Magisk Delta","boot patch fork",api>=23,"Fork, same boot method. Unofficial, check maintainer."},
   {"KernelSU","GKI kernel 5.10+ / LKM",gki&&api>=31,gki?"GKI kernel detected; LKM likely.":"Needs GKI 5.10+ or custom kernel; not detected here, verify before trying."},
   {"KernelSU-Next / SukiSU-Ultra","GKI, newer kernels",gki&&api>=31,gki?"Fork of KSU, GKI required.":"GKI required — greyed: kernel/API check failed."},
   {"APatch","kernel patch, A10+, arm64",api>=29&&arch.contains("arm64"),"Patches kernel image, SuperKey, no su popup. Needs arm64+A10+."},
   {"Magisk Alpha / canary","boot patch",api>=23,"Bleeding edge, bug risk."},
  };
  for(Object[] r:m){LinearLayout x=card();boolean ok=(Boolean)r[2];x.setAlpha(ok?1f:0.45f);
   x.addView(tv((ok?"● ":"○ ")+r[0],17,ok?TXT:MUT,true));x.addView(tv(r[1]+" — "+r[3],13,MUT,false));content.addView(x);}
  LinearLayout n=card();n.addView(tv("Grey = incompatible by local rules (kernel/GKI/API/arch). Detection is honest best-effort: hidden/renamed managers or no root grant can miss. Nothing OS / OEM ROMs: check module + method notes per device.",13,MUT,false));content.addView(n);}
 // --- Module repos + compatibility ---
 // Bundled catalog (offline honest); live fetch needs INTERNET in fork. Chinese desc translated bundled.
 String[][] REPOS={{"Magisk-Modules-Alt-Repo","github.com/Magisk-Modules-Alt-Repo"},{"MMRL","github.com/DerGoogler/MMRL"},{"KernelSU modules","kernelsu.org / GitHub topics"},{"APatch modules","github.com/bmax121/APatch"},{"Magisk Modules (official list)","topjohnwu.github.io/Magisk"}};
 String[][] CATALOG={
  {"Systemless Hosts","\u7cfb\u7edf hosts \u5e7f\u544a\u62e6\u622a","Systemless hosts ad-blocking","Magisk/KSU/APatch","API 26+","arm64",""},
  {"Zygisk Next","独立 Zygisk 实现","Standalone Zygisk implementation","Magisk/KSU/APatch","API 26+","arm64",""},
  {"Font Manager","\u5b57\u4f53\u7ba1\u7406\u5668","Font manager / custom fonts","Magisk/KSU/APatch","API 26+","arm64",""},
  {"LSPosed","Xposed 框架","Xposed framework (Zygisk)","Magisk/KSU","API 27+","arm64",""},
  {"Nothing OS Glyph Mod","Nothing 手机灯效","Glyph lights mod — Nothing devices only","Magisk","API 31+","arm64","Nothing"},
 };
 void repos(){LinearLayout c=card();c.addView(tv("Module repos",20,TXT,true));
  c.addView(tv("Bundled catalog, offline. Chinese → English.",13,MUT,false));
  for(String[] r:REPOS)c.addView(tv("• "+r[0]+" — "+r[1],13,MUT,false));
  EditText q=new EditText(this);q.setHint("Search modules…");q.setTextColor(TXT);q.setTypeface(font());styleInput(q);c.addView(q);
  Button go=btn("Search / filter",true);c.addView(go);content.addView(c);
  LinearLayout list=new LinearLayout(this);list.setOrientation(1);content.addView(list);
  Runnable render=()->{list.removeAllViews();String query=q.getText().toString().trim().toLowerCase();int shown=0;
   for(String[] mod:CATALOG){if(!repoMatches(query,mod[0],mod[1],mod[2],mod[3]))continue;shown++;
    int minApi=Integer.parseInt(mod[4].replaceAll("[^0-9]",""));boolean okApi=Build.VERSION.SDK_INT>=minApi;
    boolean okBrand=mod[6].isEmpty()||Build.BRAND.equalsIgnoreCase(mod[6])||Build.MANUFACTURER.equalsIgnoreCase(mod[6]);
    boolean okArch=mod[5].isEmpty()||Arrays.toString(Build.SUPPORTED_ABIS).contains(mod[5]);String curRoot=pkg("com.topjohnwu.magisk")?"Magisk":pkg("me.weishu.kernelsu")?"KSU":pkg("me.bmax.apatch")?"APatch":"";boolean okRoot=curRoot.isEmpty()||mod[3].contains(curRoot);boolean ok=okApi&&okBrand&&okArch&&okRoot;LinearLayout x=card();x.setAlpha(ok?1f:0.45f);
    x.addView(tv(mod[0],17,ok?TXT:MUT,true));x.addView(tv(mod[1]+" → "+mod[2],13,MUT,false));
    x.addView(tv(mod[3]+" • "+mod[4]+" • "+mod[5]+(mod[6].isEmpty()?"":" • "+mod[6]+" only")+"\n"+compatWhy(okApi,okBrand,okArch,okRoot)+(Boolean.TRUE.equals(rootGranted)?"":"\nInstall greyed: needs root."),13,ok?ACC:PINK,false));
    Button ins=gate(btn(ok?"Install (pick ZIP)":"Incompatible — blocked",false),ok,1);ins.setOnClickListener(v->confirmForce("Install "+mod[0]+"?","Compatibility: API "+Build.VERSION.SDK_INT+", "+Build.BRAND+" "+Build.MODEL+", "+(Build.SUPPORTED_ABIS.length>0?Build.SUPPORTED_ABIS[0]:"")+". Pick the module ZIP next; it is scanned, staged DISABLED (quarantine), reboot, then you enable it as the next single change.",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/zip","application/octet-stream"});i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,42);}));x.addView(ins);list.addView(x);}if(shown==0)list.addView(tv("No modules match that search.",15,MUT,false));};
  go.setOnClickListener(v->render.run());q.addTextChangedListener(new android.text.TextWatcher(){public void afterTextChanged(android.text.Editable s){render.run();}public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}});q.setOnEditorActionListener((v,a,e)->{render.run();return true;});render.run();}
 int suFilter=0;java.util.List<String[]> suPolicies=new java.util.ArrayList<>();
 String appLabel(String pkg,int uid){try{return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception e){}
  if(uid>=0){try{String[] ps=getPackageManager().getPackagesForUid(uid);if(ps!=null&&ps.length>0)return ps[0];}catch(Exception e){}}return pkg;}
 TextView chip(String text,int col){TextView t=tv(text,12,col,true);GradientDrawable cd=new GradientDrawable();cd.setColor(blend(BG,col,0.22f));cd.setCornerRadius(dp(12));cd.setStroke(dp(1),alpha(col,0x88));t.setBackground(cd);t.setPadding(dp(10),dp(4),dp(10),dp(4));return t;}
 void superuser(){final int gen=showGen;
  LinearLayout head=card();head.addView(tv("Superuser",20,TXT,true));
  head.addView(tv("Who has root, who got told no. Add an app below, or tap any row to allow, deny, or remove its policy. Writes go to Magisk and are verified by re-reading the policy.",13,MUT,false));
  final LinearLayout chips=new LinearLayout(this);chips.setPadding(0,dp(8),0,dp(2));
  chips.addView(chip("loading…",MUT));head.addView(chips);
  LinearLayout btnRow=new LinearLayout(this);
  Button ref=btn("↻ Refresh",true);ref.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));ref.setOnClickListener(v->show("Superuser"));btnRow.addView(ref);
  Button test=btn("Test su popup",false);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(0,-2,1);tl.setMargins(dp(8),0,0,0);test.setLayoutParams(tl);
  test.setOnClickListener(v->{if(!p.getBoolean("su_popup",true)){toast("Su popup disabled in Settings");return;}
   Intent i=new Intent(this,SuRequestActivity.class);i.putExtra("package",getPackageName());i.putExtra("uid",android.os.Process.myUid());startActivity(i);});btnRow.addView(test);
  head.addView(btnRow);
  Button add=gateP(btn("+  Add app to Superuser",true));add.setOnClickListener(v->show("AddSu"));head.addView(add);
  content.addView(head);
  // Roast card
  LinearLayout rc=card();rc.addView(tv("🔥 Roast repeat su calls",16,TXT,true));
  rc.addView(tv("Already-allowed app calls su again? It gets roasted. Fires in the Sleek prompt, and when a new granted call lands in Magisk's log while you're on this tab. Magisk's daemon owns real interception, so no roast can pop over other apps.",13,MUT,false));
  Switch rs=new Switch(this);styleSwitch(rs);rs.setText("Roast them");rs.setTextColor(TXT);rs.setTypeface(font());rs.setChecked(p.getBoolean("su_roast",true));
  rs.setOnCheckedChangeListener((v,chk)->p.edit().putBoolean("su_roast",chk).apply());rc.addView(rs);
  Button prev=btn("Preview a roast",false);prev.setOnClickListener(v->toast("🔥 "+roastLine("SleekGisk",2+(int)(Math.random()*20),(int)(Math.random()*ROASTS.length))));rc.addView(prev);
  content.addView(rc);
  // Policies
  LinearLayout pc=card();pc.addView(tv("Root policies",17,TXT,true));
  LinearLayout fRow=new LinearLayout(this);String[] filters={"All","Allowed","Denied"};Button[] fBtns=new Button[3];
  final LinearLayout polList=new LinearLayout(this);polList.setOrientation(1);
  for(int i=0;i<3;i++){final int fi=i;Button b=btn(filters[i],suFilter==i);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(0,-2,1);if(i>0)bl.setMargins(dp(6),0,0,0);b.setLayoutParams(bl);
   b.setOnClickListener(v->{suFilter=fi;for(int j=0;j<3;j++){fBtns[j].setBackground(j==fi?gradBg(20):cardBg(20));fBtns[j].setTextColor(j==fi?Color.WHITE:TXT);}renderPolicies(polList);});
   fBtns[i]=b;fRow.addView(b);}
  pc.addView(fRow);polList.addView(tv("Loading policies (needs root grant)…",14,MUT,false));pc.addView(polList);content.addView(pc);
  // Recent calls
  LinearLayout cc=card();cc.addView(tv("Recent su calls",17,TXT,true));
  final LinearLayout callList=new LinearLayout(this);callList.setOrientation(1);callList.addView(tv("Loading…",14,MUT,false));cc.addView(callList);
  Button clr=btn("Forget saved prompt choices + log",false);
  clr.setOnClickListener(v->confirm("Forget saved choices?","Clears SleekGisk's own prompt log + saved choices (test popup asks again). Magisk policies are untouched.",()->{
   SharedPreferences.Editor e=p.edit();for(String k:new java.util.ArrayList<>(p.getAll().keySet()))if(k.startsWith("policy_"))e.remove(k);
   e.remove("su_log").apply();toast("Forgotten. Clean slate.");show("Superuser");}));cc.addView(clr);
  content.addView(cc);
  // Raw magisk log, collapsed
  LinearLayout lc=card();lc.addView(tv("Magisk log tail",16,TXT,true));
  final TextView logTv=tv("",11,MUT,false);logTv.setTypeface(Typeface.MONOSPACE);logTv.setVisibility(View.GONE);
  Button logBtn=btn("Show log",false);logBtn.setOnClickListener(v->{boolean show=logTv.getVisibility()!=View.VISIBLE;logTv.setVisibility(show?View.VISIBLE:View.GONE);logBtn.setText(show?"Hide log":"Show log");
   if(show&&logTv.getText().length()==0){logTv.setText("Loading…");
    run("tail -n 80 /data/adb/magisk.log 2>/dev/null || tail -n 80 /cache/magisk.log 2>/dev/null || echo 'No readable Magisk log (root not granted or log elsewhere).'",o->{if(gen==showGen)logTv.setText(o);});}});
  lc.addView(logBtn);lc.addView(logTv);content.addView(lc);
  // Load policies + calls in one root run
  run("magisk --sqlite 'SELECT uid,package_name,policy,until FROM policies;' 2>/dev/null; echo __SLEEK_LOGSCHEMA__; magisk --sqlite \"SELECT sql FROM sqlite_master WHERE type='table' AND name='logs';\" 2>/dev/null; echo __SLEEK_LOGROWS__; magisk --sqlite 'SELECT * FROM logs ORDER BY time DESC LIMIT 30;' 2>/dev/null; echo __SLEEK_DONE__",
   o->{if(gen!=showGen)return;
    String polPart=o,logPart="";int si=o.indexOf("__SLEEK_LOGSCHEMA__");if(si>=0){polPart=o.substring(0,si);logPart=o.substring(si);}
    suPolicies=parsePolicies(polPart);
    int allowed=0,denied=0;for(String[] r:suPolicies){if("1".equals(r[2]))allowed++;else denied++;}
    chips.removeAllViews();
    chips.addView(chip("✓ "+allowed+" allowed",SUCCESS));
    TextView sp=tv("  ",12,MUT,false);chips.addView(sp);chips.addView(chip("✗ "+denied+" denied",PINK));
    if(suPolicies.isEmpty()){polList.removeAllViews();
     polList.addView(tv(looksLikeSuFailure(o)||!o.contains("__SLEEK_DONE__")?"No readable policies — grant SleekGisk root in Magisk, then Refresh.":"No policies yet. Tap + Add app above to pre-authorize one, or apps that ask for root will show up here after you decide.",14,MUT,false));}
    else renderPolicies(polList);
    renderCalls(callList,logPart,suPolicies);});}
 void renderPolicies(LinearLayout list){list.removeAllViews();int shown=0;
  for(String[] r:suPolicies){boolean allow="1".equals(r[2]);if(suFilter==1&&!allow)continue;if(suFilter==2&&allow)continue;shown++;
   int uid=-1;try{uid=Integer.parseInt(r[0]);}catch(Exception e){}
   String pkg=r[1];String label=appLabel(pkg,uid);
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(4),dp(10),dp(4),dp(10));
   ImageView iv=new ImageView(this);try{iv.setImageDrawable(getPackageManager().getApplicationIcon(pkg));}catch(Exception e){iv.setImageResource(android.R.drawable.sym_def_app_icon);}
   row.addView(iv,new LinearLayout.LayoutParams(dp(44),dp(44)));
   LinearLayout mid=new LinearLayout(this);mid.setOrientation(1);mid.setPadding(dp(12),0,dp(8),0);
   mid.addView(tv(label,16,TXT,true));mid.addView(tv(pkg+"  •  uid "+r[0],12,MUT,false));
   row.addView(mid,new LinearLayout.LayoutParams(0,-2,1));
   LinearLayout right=new LinearLayout(this);right.setOrientation(1);right.setGravity(Gravity.END);
   right.addView(chip(allow?"✓ Allowed":"✗ Denied",allow?SUCCESS:PINK));
   right.addView(tv(untilLabel(r[3]),11,MUT,false));row.addView(right);
   final String fpkg=pkg;final int fuid=uid;final boolean fallow=allow;
   row.setClickable(true);row.setOnClickListener(v->editPolicy(fuid,fpkg,fallow,true));
   list.addView(row);
   View div=new View(this);div.setBackgroundColor(alpha(ACC,0x33));list.addView(div,new LinearLayout.LayoutParams(-1,dp(1)));}
  if(shown==0)list.addView(tv("Nothing in this filter.",14,MUT,false));}

 // --- Superuser add/edit: writes Magisk policies table, verifies by re-read ---
 static boolean validPkg(String pkg){return pkg!=null&&pkg.matches("[A-Za-z0-9._]+")&&pkg.contains(".");}
 static String policyWriteCmd(int uid,String pkg,int policy){
  // Full Magisk schema first, 4-column fallback, then echo the stored row for verification.
  return "magisk --sqlite \"INSERT OR REPLACE INTO policies(uid,package_name,policy,until,logging,notification) VALUES("+uid+",'"+pkg+"',"+policy+",0,1,1);\" 2>/dev/null; "
   +"row=$(magisk --sqlite 'SELECT uid,package_name,policy,until FROM policies WHERE uid="+uid+";' 2>/dev/null); "
   +"case \"$row\" in *\"|"+policy+"|\"*) ;; *) magisk --sqlite \"INSERT OR REPLACE INTO policies(uid,package_name,policy,until) VALUES("+uid+",'"+pkg+"',"+policy+",0);\" 2>/dev/null;; esac; "
   +"echo __SLEEK_POLICY__; magisk --sqlite 'SELECT uid,package_name,policy,until FROM policies WHERE uid="+uid+";' 2>/dev/null; echo __SLEEK_DONE__";}
 static String policyDeleteCmd(int uid){
  return "magisk --sqlite 'DELETE FROM policies WHERE uid="+uid+";' 2>/dev/null; echo __SLEEK_POLICY__; "
   +"magisk --sqlite 'SELECT uid,package_name,policy,until FROM policies WHERE uid="+uid+";' 2>/dev/null; echo __SLEEK_DONE__";}
 void editPolicy(int uid,String pkg,boolean currentlyAllowed,boolean exists){
  if(uid<0||!validPkg(pkg)){toast("Can't edit this entry (no valid uid/package).");return;}
  String label=appLabel(pkg,uid);
  String[] items=exists?new String[]{"✓ Allow root (forever)","✗ Deny root (forever)","Remove policy (ask again next time)"}
                       :new String[]{"✓ Allow root (forever)","✗ Deny root (forever)"};
  new AlertDialog.Builder(this).setTitle(label)
   .setMessage(pkg+"  •  uid "+uid+(exists?"\nCurrently: "+(currentlyAllowed?"Allowed":"Denied"):"\nNo policy yet."))
   .setItems(items,(d,w)->{
    if(w==2){confirm("Remove policy for "+label+"?","Magisk will ask again next time it requests root.",()->writePolicy(uid,pkg,-1,label));}
    else if(w==0){confirm("Allow root for "+label+"?","It will get root forever without asking. Only allow apps you trust.",()->writePolicy(uid,pkg,1,label));}
    else writePolicy(uid,pkg,0,label);})
   .setNegativeButton("Cancel",null).show();}
 void writePolicy(int uid,String pkg,int policy,String label){
  toast(policy<0?"Removing policy…":policy==1?"Allowing "+label+"…":"Denying "+label+"…");
  run(policy<0?policyDeleteCmd(uid):policyWriteCmd(uid,pkg,policy),o->{
   String part=o;int i=o.indexOf("__SLEEK_POLICY__");if(i>=0)part=o.substring(i);
   java.util.List<String[]> rows=parsePolicies(part);
   boolean ok=policy<0?rows.isEmpty():(rows.size()==1&&rows.get(0)[1].equals(pkg)&&rows.get(0)[2].equals(String.valueOf(policy)));
   if(ok){logEvent((policy<0?"Removed su policy for ":policy==1?"Allowed root for ":"Denied root for ")+label);
    toast(policy<0?"Policy removed ✓":policy==1?label+" allowed ✓":label+" denied ✓");show("Superuser");}
   else toast("Write didn't verify — grant SleekGisk root in Magisk, then retry. "+(looksLikeSuFailure(o)?"(su failed)":""));});}
 void addSuScreen(){
  LinearLayout head=card();head.addView(tv("Add to Superuser",20,TXT,true));
  head.addView(tv("Pick an app, then Allow or Deny. Apps already in the list show their current policy — tap to change it.",13,MUT,false));
  EditText q=new EditText(this);q.setHint("Search apps…");q.setTextColor(TXT);q.setTypeface(font());styleInput(q);head.addView(q);content.addView(head);
  final LinearLayout list=new LinearLayout(this);list.setOrientation(1);content.addView(list);
  // Installed apps: user apps first, then system; hide SleekGisk itself
  java.util.List<android.content.pm.ApplicationInfo> apps=new java.util.ArrayList<>();
  try{for(android.content.pm.ApplicationInfo ai:getPackageManager().getInstalledApplications(0)){
   if(ai.packageName.equals(getPackageName()))continue;apps.add(ai);}}catch(Exception ignored){}
  java.util.Collections.sort(apps,(a,b)->{boolean sa=(a.flags&android.content.pm.ApplicationInfo.FLAG_SYSTEM)!=0,sb=(b.flags&android.content.pm.ApplicationInfo.FLAG_SYSTEM)!=0;
   if(sa!=sb)return sa?1:-1;return appLabel(a.packageName,a.uid).compareToIgnoreCase(appLabel(b.packageName,b.uid));});
  java.util.Map<Integer,String[]> byUid=new java.util.HashMap<>();
  for(String[] r:suPolicies){try{byUid.put(Integer.parseInt(r[0]),r);}catch(Exception ignored){}}
  Runnable render=()->{list.removeAllViews();String query=q.getText().toString().trim().toLowerCase();int shown=0;
   for(android.content.pm.ApplicationInfo ai:apps){String label=appLabel(ai.packageName,ai.uid);
    if(!query.isEmpty()&&!(label+" "+ai.packageName).toLowerCase().contains(query))continue;
    if(++shown>150){list.addView(tv("  …search to narrow the list",13,MUT,false));break;}
    LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(20),dp(10),dp(20),dp(10));
    ImageView iv=new ImageView(this);try{iv.setImageDrawable(getPackageManager().getApplicationIcon(ai.packageName));}catch(Exception e){iv.setImageResource(android.R.drawable.sym_def_app_icon);}
    row.addView(iv,new LinearLayout.LayoutParams(dp(42),dp(42)));
    LinearLayout mid=new LinearLayout(this);mid.setOrientation(1);mid.setPadding(dp(12),0,dp(8),0);
    mid.addView(tv(label,15,TXT,false));mid.addView(tv(ai.packageName+"  •  uid "+ai.uid,11,MUT,false));
    row.addView(mid,new LinearLayout.LayoutParams(0,-2,1));
    String[] cur=byUid.get(ai.uid);
    row.addView(cur!=null?chip("1".equals(cur[2])?"✓ Allowed":"✗ Denied","1".equals(cur[2])?SUCCESS:PINK):tv("+",20,ACC,false));
    final int fuid=ai.uid;final String fpkg=ai.packageName;final boolean fallow=cur!=null&&"1".equals(cur[2]);
    row.setClickable(true);row.setOnClickListener(v->editPolicy(fuid,fpkg,fallow,cur!=null));
    list.addView(row);
    LinearLayout hl=new LinearLayout(this);hl.setPadding(dp(20),0,dp(20),0);hl.addView(hairline());list.addView(hl);}
   if(shown==0)list.addView(tv("  No apps match.",14,MUT,false));};
  q.addTextChangedListener(new android.text.TextWatcher(){public void afterTextChanged(android.text.Editable e){render.run();}public void beforeTextChanged(CharSequence a,int b,int c,int d){}public void onTextChanged(CharSequence a,int b,int c,int d){}});
  render.run();}
 void renderCalls(LinearLayout list,String logPart,java.util.List<String[]> policies){list.removeAllViews();
  // Magisk logs table if present: map columns from schema, rows pipe-separated
  java.util.List<String[]> calls=new java.util.ArrayList<>();
  try{int ri=logPart.indexOf("__SLEEK_LOGROWS__");String schema=ri>=0?logPart.substring(0,ri):"";String rows=ri>=0?logPart.substring(ri+17):"";
   java.util.List<String> cols=new java.util.ArrayList<>();
   int a=schema.indexOf('('),b=schema.lastIndexOf(')');
   if(a>=0&&b>a)for(String part:schema.substring(a+1,b).split(",")){String c=part.trim().split("\\s+")[0].replaceAll("[\"\\[\\]`]","").toLowerCase();if(!c.isEmpty()&&!c.equals("primary")&&!c.equals("unique"))cols.add(c);}
   int iUid=Math.max(cols.indexOf("from_uid"),cols.indexOf("uid")),iCmd=cols.indexOf("command"),iTime=cols.indexOf("time"),iAct=cols.indexOf("action");
   if(iUid>=0)for(String line:rows.split("\n")){String[] f=line.trim().split("\\|",-1);if(f.length<=iUid||!f[iUid].trim().matches("-?\\d+"))continue;
    calls.add(new String[]{f[iUid].trim(),iCmd>=0&&f.length>iCmd?f[iCmd].trim():"",iTime>=0&&f.length>iTime?f[iTime].trim():"0",iAct>=0&&f.length>iAct?f[iAct].trim():""});}
  }catch(Exception ignored){}
  if(!calls.isEmpty()){
   // Roast: new granted calls since last check, for apps with an allow policy
   java.util.Set<String> allowUids=new java.util.HashSet<>();for(String[] r:policies)if("1".equals(r[2]))allowUids.add(r[0]);
   long watermark=p.getLong("su_roast_watermark",0),maxT=watermark;String roastApp=null;int roastCount=0;
   java.util.Map<String,Integer> seen=new java.util.HashMap<>();
   for(String[] c:calls){long t=0;try{t=Long.parseLong(c[2]);}catch(Exception e){}if(t>100000000000L)t/=1000;maxT=Math.max(maxT,t);
    seen.put(c[0],seen.getOrDefault(c[0],0)+1);
    if(watermark>0&&t>watermark&&allowUids.contains(c[0])&&!"0".equals(c[3])){roastApp=appLabel("",Integer.parseInt(c[0]));roastCount=seen.get(c[0])+1;}}
   p.edit().putLong("su_roast_watermark",maxT).apply();
   if(roastApp!=null&&p.getBoolean("su_roast",true))toast("🔥 "+roastLine(roastApp,roastCount,(int)(System.currentTimeMillis()/1000)));
   int n=0;for(String[] c:calls){if(n++>=15)break;int uid=Integer.parseInt(c[0]);
    long t=0;try{t=Long.parseLong(c[2]);}catch(Exception e){}if(t>100000000000L)t/=1000;
    String when=t>0?new java.text.SimpleDateFormat("MMM d, h:mm a",java.util.Locale.US).format(new java.util.Date(t*1000L)):"";
    boolean granted=!"0".equals(c[3]);
    LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(4),dp(8),dp(4),dp(8));
    LinearLayout mid=new LinearLayout(this);mid.setOrientation(1);
    mid.addView(tv(appLabel("",uid),15,TXT,true));
    mid.addView(tv((c[1].isEmpty()?"su":c[1])+(when.isEmpty()?"":"  •  "+when),12,MUT,false));
    row.addView(mid,new LinearLayout.LayoutParams(0,-2,1));
    row.addView(chip(granted?"✓ granted":"✗ denied",granted?SUCCESS:PINK));list.addView(row);}
   return;}
  // Fallback: Sleek prompt log
  String log=p.getString("su_log","");
  if(log.trim().isEmpty()){list.addView(tv("No su calls logged yet. Magisk log table wasn't readable (root grant?) and no Sleek prompts saved.",14,MUT,false));return;}
  int n=0;for(String line:log.split("\n")){if(line.trim().isEmpty()||n++>=15)continue;
   String[] f=line.trim().split("\\s+");long t=0;try{t=Long.parseLong(f[0]);}catch(Exception e){}
   String pkg=f.length>1?f[1]:"?";String dec=f.length>3?f[3]:"";
   String when=t>0?new java.text.SimpleDateFormat("MMM d, h:mm a",java.util.Locale.US).format(new java.util.Date(t)):"";
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(4),dp(8),dp(4),dp(8));
   LinearLayout mid=new LinearLayout(this);mid.setOrientation(1);
   mid.addView(tv(appLabel(pkg,-1),15,TXT,true));mid.addView(tv(pkg+(when.isEmpty()?"":"  •  "+when),12,MUT,false));
   row.addView(mid,new LinearLayout.LayoutParams(0,-2,1));
   boolean granted=dec.startsWith("once")||dec.equals("always")||dec.equals("roast_grant");
   row.addView(chip(granted?"✓ "+dec:"✗ "+dec,granted?SUCCESS:PINK));list.addView(row);}}
 void terminal(){LinearLayout c=card();c.addView(tv("Terminal",20,TXT,true));
  c.addView(tv("Root shell, one command at a time.",13,MUT,false));
  EditText cmd=new EditText(this);cmd.setHint("id; magisk -v");cmd.setTextColor(TXT);cmd.setTypeface(Typeface.MONOSPACE);styleInput(cmd);c.addView(cmd);
  TextView out=tv("$ ready",12,TXT,false);out.setTypeface(Typeface.MONOSPACE);out.setTextIsSelectable(true);
  Button runB=btn("Run as root",true);runB.setOnClickListener(v->{String q=cmd.getText().toString().trim();if(q.isEmpty())return;
   Runnable go=()->{out.setText("$ "+q+"\nrunning…");run(q,o->out.setText("$ "+q+"\n"+o));};
   if(q.matches("(?s).*(\\brm\\b|\\bdd\\b|mkfs|reboot|format).*"))confirm("Run destructive command?",q,go::run);else go.run();});c.addView(runB);
  String[][] quick={{"id + Magisk","id; magisk -v; magisk -V"},{"Modules list","ls /data/adb/modules"},{"Kernel","uname -a; getprop ro.build.fingerprint"},{"Log tail","tail -n 40 /data/adb/magisk.log 2>/dev/null || echo no log"},{"Disk","df -h /data"}};
  for(String[] q:quick){Button b=btn(q[0],false);b.setOnClickListener(v->{cmd.setText(q[1]);runB.performClick();});c.addView(b);}
  c.addView(out);content.addView(c);}
 void rebuildPreservingScroll(String t){int y=scrollView!=null?scrollView.getScrollY():0;build();show(t);if(scrollView!=null)scrollView.post(()->scrollView.scrollTo(0,y));}
 LinearLayout previewRow(String label,boolean sel,int[] cols,Runnable pick){
  // Same hairline row language as Home: swatch, label, check/chevron. No giant buttons.
  LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(11),0,dp(11));
  View pill=new View(this);GradientDrawable gd=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,cols);gd.setCornerRadius(dp(999));gd.setStroke(dp(1),alpha(MUT,0x44));pill.setBackground(gd);
  LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(dp(40),dp(16));pl.setMargins(0,0,dp(12),0);row.addView(pill,pl);
  row.addView(tv(label,14,sel?TXT:MUT,sel),new LinearLayout.LayoutParams(0,-2,1));
  row.addView(tv(sel?"✓":"›",16,sel?ACC:MUT,false));
  row.setClickable(true);row.setOnClickListener(v->pick.run());
  wrap.addView(row);wrap.addView(hairline());return wrap;}
 // --- Settings v0.5.7: grouped, deduped, every row wired ---
 LinearLayout settingCard(String title,String desc){
  // Match Home: flat section, small header, hairline — glass card only on glass presets.
  if(preset()!=0){LinearLayout c=card();c.addView(tv(title,17,TXT,true));if(desc!=null&&!desc.isEmpty())c.addView(tv(desc,12,MUT,false));content.addView(c);return c;}
  LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(20),dp(16),dp(20),dp(4));
  int side=wide()?Math.max(dp(20),(getResources().getDisplayMetrics().widthPixels-dp(840))/2):dp(20);
  c.setPadding(side,dp(16),side,dp(4));
  c.addView(tv(title.toUpperCase(),11,ACC,true));
  if(desc!=null&&!desc.isEmpty())c.addView(tv(desc,12,MUT,false));
  LinearLayout hl=new LinearLayout(this);hl.setPadding(0,dp(8),0,0);hl.addView(hairline());c.addView(hl);
  content.addView(c);return c;}
 LinearLayout descToggle(String label,String desc,String key,boolean def){
  LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);
  LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(11),0,dp(11));
  LinearLayout tx=new LinearLayout(this);tx.setOrientation(1);
  tx.addView(tv(label,15,TXT,false));
  if(desc!=null&&!desc.isEmpty())tx.addView(tv(desc,12,MUT,false));
  r.addView(tx,new LinearLayout.LayoutParams(0,-2,1));
  Switch sw=new Switch(this);styleSwitch(sw);sw.setContentDescription(label);sw.setChecked(p.getBoolean(key,def));
  sw.setOnCheckedChangeListener((v,chk)->p.edit().putBoolean(key,chk).apply());r.addView(sw);
  wrap.addView(r);wrap.addView(hairline());return wrap;}
 void choiceRow(LinearLayout c,String label,String[] options,int sel,java.util.function.IntConsumer pick){
  LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);wrap.setPadding(0,dp(11),0,0);
  wrap.addView(tv(label,15,TXT,false));
  LinearLayout row=new LinearLayout(this);row.setPadding(0,dp(8),0,dp(11));
  for(int i=0;i<options.length;i++){final int idx=i;boolean on=sel==i;
   Button b=new Button(this);b.setText(options[i]);b.setAllCaps(false);b.setTextSize(13);b.setTypeface(font());
   b.setTextColor(on?Color.WHITE:MUT);b.setMinHeight(dp(40));b.setPadding(dp(6),dp(6),dp(6),dp(6));
   if(on)b.setBackground(gradBg(999));
   else{GradientDrawable gd=new GradientDrawable();gd.setColor(0x00000000);gd.setCornerRadius(dp(999));gd.setStroke(dp(1),alpha(MUT,0x55));b.setBackground(gd);}
   LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(0,dp(40),1);if(i>0)bl.setMargins(dp(6),0,0,0);b.setLayoutParams(bl);
   b.setOnClickListener(v->pick.accept(idx));row.addView(b);}
  wrap.addView(row);wrap.addView(hairline());c.addView(wrap);}
 void settings(){
  LinearLayout intro=settingCard("Settings",PRESETS[preset()]+"  •  v"+versionName()+"  •  "+sizeClass()+" ("+widthDp()+"dp). Everything here is wired.");
  // General
  LinearLayout g=settingCard("General","Startup and everyday behavior.");
  String[] startTabs={"Home","Modules","Superuser","Settings"};
  int startSel=java.util.Arrays.asList(startTabs).indexOf(p.getString("start_tab","Home"));if(startSel<0)startSel=0;
  choiceRow(g,"Open SleekGisk on",startTabs,startSel,i->{p.edit().putString("start_tab",startTabs[i]).apply();rebuildPreservingScroll("Settings");});
  g.addView(descToggle("Auto-request su on open","Grab su each launch so root state is real, not stale.","auto_su",true));
  g.addView(descToggle("Confirm before root actions","Ask before reboot, module changes and destructive terminal commands.","confirm",true));
  // Security
  LinearLayout sec=settingCard("Security","Superuser prompt behavior. Add/edit real policies in Superuser; these control SleekGisk's own prompt + log.");
  sec.addView(descToggle("Sleek su prompt UI","Enable the Sleek prompt (test it in Superuser).","su_popup",true));
  sec.addView(descToggle("Roast repeat su calls","Already-allowed apps asking again get roasted instead of prompted.","su_roast",true));
  int[] timeouts={5,10,20,30};int tSel=java.util.Arrays.binarySearch(timeouts,p.getInt("su_timeout",10));if(tSel<0)tSel=1;
  choiceRow(sec,"Su prompt auto-deny after",new String[]{"5s","10s","20s","30s"},tSel,i->{p.edit().putInt("su_timeout",timeouts[i]).apply();rebuildPreservingScroll("Settings");});
  choiceRow(sec,"Unknown app default",new String[]{"Ask me","Auto-deny"},p.getInt("su_default",0),i->{p.edit().putInt("su_default",i).apply();rebuildPreservingScroll("Settings");});
  int localPolicies=0;for(String k:p.getAll().keySet())if(k.startsWith("policy_"))localPolicies++;
  sec.addView(tv("Saved Sleek prompt choices: "+localPolicies+" app(s). Per-app Magisk policies can be added/edited in Superuser.",12,MUT,false));
  Button clrPol=btn("Forget saved prompt choices",false);clrPol.setOnClickListener(v->confirm("Forget saved choices?","Clears Sleek prompt choices only. Magisk policies untouched.",()->{SharedPreferences.Editor e=p.edit();for(String k:new java.util.ArrayList<>(p.getAll().keySet()))if(k.startsWith("policy_"))e.remove(k);e.apply();rebuildPreservingScroll("Settings");}));sec.addView(clrPol);
  choiceRow(sec,"Logging level",new String[]{"Off","Basic","Verbose"},p.getInt("log_level",1),i->{p.edit().putInt("log_level",i).apply();rebuildPreservingScroll("Settings");});
  sec.addView(tv("Off = no timeline entries. Basic = changes timeline. Verbose = basic + su log kept longer in Superuser.",12,MUT,false));
  // Modules
  LinearLayout mod=settingCard("Modules","List order and install feedback.");
  choiceRow(mod,"Sort modules by",new String[]{"Name","Risk","Disabled"},p.getInt("module_sort",0),i->{p.edit().putInt("module_sort",i).apply();rebuildPreservingScroll("Settings");});
  mod.addView(descToggle("Show risk meter","Low plain · Medium action/WebUI · High both or pending removal.","show_risk",true));
  mod.addView(tv("🛡 Brick guard: ALWAYS ON — one module mutation per boot, quarantine installs, disable-proven remove, script scan. No off switch; that is the point.",13,SUCCESS,false));
  mod.addView(tv("Snapshot before every module change: ALWAYS ON (flags + script hashes, last 10 kept). Restore in Modules > Rescue quarantines anything not in the snapshot.",13,MUT,false));
  mod.addView(descToggle("Reboot reminder","Remind after enable/disable that changes apply on reboot.","reboot_reminder",true));
  // Appearance
  LinearLayout ap=settingCard("Appearance","Dev made presets are full layouts. Simple themes only recolor.");
  ap.addView(tv("Dev made presets",16,TXT,true));
  ap.addView(tv("Full hand-made layouts — hero, cards, rows and mood all change.",12,MUT,false));
  for(int i=0;i<PRESETS.length;i++){final int idx=i;
   int[][] pc={{0xFFA78BFA,0xFF7C6CF0},{0xFFFF4FD8,0xFF7C3AED},{0xFFFF5C8A,0xFF00E5CC}};
   ap.addView(previewRow(PRESETS[i]+" — "+PRESET_SUB[i],preset()==i,pc[i],()->{p.edit().putInt("dev_preset",idx).apply();applyTheme();build();show("Settings");}));}
  choiceRow(ap,"Display mode",new String[]{"AMOLED","Dark","Light"},p.getInt("display_mode",0),i->{p.edit().putInt("display_mode",i).apply();applyTheme();rebuildPreservingScroll("Settings");});
  ap.addView(tv("Simple themes",16,TXT,true));
  ap.addView(tv("Recolor only — layout stays on your dev made preset.",12,MUT,false));
  for(int i=0;i<THEMES.length;i++){final int idx=i;
   int[] cols=i==MONET_THEME&&monetCols!=null?monetCols:new int[]{Color.parseColor(THEMES[i][3]),Color.parseColor(THEMES[i][4])};
   ap.addView(previewRow(THEMES[i][0],p.getInt("theme",0)==i,cols,()->{p.edit().putInt("theme",idx).apply();applyTheme();rebuildPreservingScroll("Settings");}));}
  if(p.getInt("theme",0)==MONET_THEME)ap.addView(tv(monetCols!=null?"Wallpaper "+String.format("#%06X",monetPrimary&0xFFFFFF):"No wallpaper colors found — using Sleek accents.",12,MUT,false));
  ap.addView(tv("Color fade",15,TXT,true));
  ap.addView(descToggle("Animate fade + banner","Off = static. Reduce motion below also stops it.","fancy_fade",true));
  String[] fades={"Theme","Sleek","Phantom","Sunset","Ocean","Aurora","Mono","Monet"};
  for(int i=0;i<fades.length;i++){final int idx=i;
   ap.addView(previewRow(fades[i],fadeMode()==i,fadeSet(i,ACC,ACC2,monetCols),()->{p.edit().putInt("fade",idx).apply();rebuildPreservingScroll("Settings");}));}
  ap.addView(tv("Banner",15,TXT,true));
  String[] banners={"Aurora","Sakura","Starfield","Waves","Grid","Minimal"};
  for(int i=0;i<banners.length;i++){final int idx=i;
   ap.addView(previewRow(banners[i],p.getInt("banner",0)==i,activeFade(),()->{p.edit().putInt("banner",idx).apply();rebuildPreservingScroll("Settings");}));}
  choiceRow(ap,"Layout density",new String[]{"Compact","Comfort","Large"},p.getInt("density",1),i->{p.edit().putInt("density",i).apply();rebuildPreservingScroll("Settings");});
  float[] scales={0.9f,1f,1.15f,1.3f};int fsSel=1;for(int i=0;i<scales.length;i++)if(Math.abs(fontScale()-scales[i])<0.01f)fsSel=i;
  choiceRow(ap,"Font size",new String[]{"90%","100%","115%","130%"},fsSel,i->{p.edit().putFloat("font_scale",scales[i]).putBoolean("large_text",scales[i]>1f).apply();rebuildPreservingScroll("Settings");});
  // Accessibility
  LinearLayout acc=settingCard("Accessibility","State is never color alone — icon + label + color. White/lavender on AMOLED black meets WCAG AA.");
  LinearLayout rm=descToggle("Reduce motion","Stops banner animation (system animator-scale=0 also stops it).","reduce_motion",false);
  // rebuild on toggle so animation actually stops/starts
  ((Switch)((LinearLayout)rm.getChildAt(0)).getChildAt(1)).setOnCheckedChangeListener((v,chk)->{p.edit().putBoolean("reduce_motion",chk).apply();rebuildPreservingScroll("Settings");});
  acc.addView(rm);
  // Backup & updates
  LinearLayout bk=settingCard("Backup & updates","Export/import SleekGisk settings as JSON. No INTERNET in this app — Sleek Hub delivers updates.");
  choiceRow(bk,"Update channel",new String[]{"Stable","Beta","Dev"},p.getInt("update_channel",0),i->{p.edit().putInt("update_channel",i).apply();rebuildPreservingScroll("Settings");});
  bk.addView(tv("Channel is a preference for Hub/manual installs; SleekGisk itself never phones home.",12,MUT,false));
  Button exp=btn("Export settings JSON",true);exp.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,"sleekgisk-config.json");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,43);});bk.addView(exp);
  Button imp=btn("Import settings JSON",false);imp.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,44);});bk.addView(imp);
  Button reset=btn("Reset settings to defaults",false);reset.setOnClickListener(v->confirm("Reset settings?","Theme/behavior return to Sleek defaults. Modules, Magisk policies and timeline are untouched.",()->{SharedPreferences.Editor e=p.edit();for(String k:new String[]{"dev_preset","theme","fade","banner","density","font_scale","large_text","display_mode","start_tab","module_sort","su_timeout","su_default","log_level","update_channel"})e.remove(k);e.apply();applyTheme();rebuildPreservingScroll("Settings");}));bk.addView(reset);
 }
 String exportConfig(){try{org.json.JSONObject o=new org.json.JSONObject();for(Map.Entry<String,?> e:p.getAll().entrySet()){if(e.getKey().startsWith("ui_"))continue;o.put(e.getKey(),e.getValue());}return o.toString(2);}catch(Exception e){return "{}";}}
 void importConfig(String json){try{org.json.JSONObject o=new org.json.JSONObject(json);SharedPreferences.Editor e=p.edit();java.util.Iterator<String> it=o.keys();
  while(it.hasNext()){String k=it.next();Object v=o.get(k);if(v instanceof Boolean)e.putBoolean(k,(Boolean)v);else if(v instanceof Integer)e.putInt(k,(Integer)v);else if(v instanceof Long)e.putLong(k,(Long)v);else if(v instanceof Double)e.putFloat(k,((Double)v).floatValue());else e.putString(k,String.valueOf(v));}
  e.apply();applyTheme();toast("Settings imported");rebuildPreservingScroll("Settings");}catch(Exception e){toast("Import failed: "+e.getMessage());}}
 protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(res!=RESULT_OK||data==null||data.getData()==null)return;
  if(req==43){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write(exportConfig().getBytes("UTF-8"));toast("Settings exported");}catch(Exception e){toast("Export failed: "+e.getMessage());}return;}
  if(req==44){try(InputStream in=getContentResolver().openInputStream(data.getData())){ByteArrayOutputStream bos=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)bos.write(buf,0,n);importConfig(bos.toString("UTF-8"));}catch(Exception e){toast("Import failed: "+e.getMessage());}return;}
  if(req!=42)return;Uri u=data.getData();if(u==null){toast("No file picked");return;}
  ex.execute(()->{try{File f=new File(getCacheDir(),"module.zip");try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(f)){if(in==null)throw new IOException("Cannot open picked file");byte[]buf=new byte[8192];int n;while((n=in.read(buf))>0)out.write(buf,0,n);}if(f.length()==0)throw new IOException("Picked file is empty");
   if(f.length()>512L*1024*1024){f.delete();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("🛡 Brick guard stopped this").setMessage("STOP: ZIP is over 512 MB — not a normal module.\n\nNothing was installed.").setPositiveButton("OK",null).show());return;}
   // Verify + scan like Magisk, BEFORE any root script (customize.sh) runs
   java.util.List<String>names=new ArrayList<>();String propTxt="";long totalUncompressed=0;
   Map<String,String>scriptTxt=new HashMap<>();
   try(java.util.zip.ZipFile z=new java.util.zip.ZipFile(f)){java.util.Enumeration<? extends java.util.zip.ZipEntry> en=z.entries();while(en.hasMoreElements()){java.util.zip.ZipEntry e=en.nextElement();names.add(e.getName());
     long sz=e.getSize();if(sz>0)totalUncompressed+=sz;
     boolean want=e.getName().equals("module.prop")||e.getName().equals("customize.sh")||e.getName().equals("post-fs-data.sh")||e.getName().equals("service.sh")||e.getName().equals("uninstall.sh")||e.getName().equals("action.sh")||e.getName().equals("system.prop");
     if(want&&!e.isDirectory()){try(InputStream pin=z.getInputStream(e)){ByteArrayOutputStream bos=new ByteArrayOutputStream();byte[]b2=new byte[4096];int n2;while((n2=pin.read(b2))>0&&bos.size()<262144)bos.write(b2,0,Math.min(n2,262144-bos.size()));String txt=bos.toString("UTF-8");if(e.getName().equals("module.prop"))propTxt=txt;else scriptTxt.put(e.getName(),txt);}}}}
   if(totalUncompressed>1024L*1024*1024){f.delete();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("🛡 Brick guard stopped this").setMessage("STOP: ZIP expands to over 1 GB — zip bomb / not a normal module.\n\nNothing was installed.").setPositiveButton("OK",null).show());return;}
   String verdict=moduleZipVerdict(names,propTxt);
   if(!verdict.startsWith("OK:")){f.delete();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("🛡 Brick guard stopped this").setMessage(verdict+"\n\nNothing was installed.").setPositiveButton("OK",null).show());return;}
   String mid=verdict.substring(3);Map<String,String>mp=parseProp(propTxt);
   java.util.List<String>danger=new ArrayList<>();
   for(Map.Entry<String,String> e:scriptTxt.entrySet()){java.util.List<String>d=e.getKey().equals("system.prop")?propDanger(e.getValue()):scriptDanger(e.getValue());for(String x:d)danger.add(e.getKey()+": "+x);}
   if(!danger.isEmpty()){f.delete();StringBuilder dm=new StringBuilder("STOP: this module's own scripts would:\n");for(String x:danger)dm.append("• ").append(x).append("\n");dm.append("\nBlocked before customize.sh could run. Nothing was installed.");runOnUiThread(()->new AlertDialog.Builder(this).setTitle("🛡 Brick guard stopped this").setMessage(dm.toString()).setPositiveButton("OK",null).show());return;}
   java.util.List<String>risks=moduleZipRisks(names);
   boolean blocked=mutationBlocked();
   StringBuilder msg=new StringBuilder();
   msg.append(mp.getOrDefault("name",mid)).append("  ").append(mp.getOrDefault("version","")).append("\nid: ").append(mid).append("\nauthor: ").append(mp.getOrDefault("author","?")).append("\n");
   if(mp.containsKey("minMagisk"))msg.append("⚠ minMagisk=").append(mp.get("minMagisk")).append(" — very old module format, may fail on current Magisk.\n");
   if(risks.isEmpty())msg.append("\nNo boot scripts / Zygisk / sepolicy found. Lower risk.\n");
   else{msg.append("\n⚠ This module touches boot:\n");for(String r:risks)msg.append("• ").append(r).append("\n");}
   msg.append("\nQUARANTINE INSTALL: snapshot first, stage it DISABLED, reboot (it does NOT load), confirm clean boot, then Enable it as the next single change and reboot again. Two reboots, zero stacking — if it ever breaks boot, it is the only suspect and safe mode recovers you.");
   if(blocked)msg.append("\n\n").append(mutationBlockWhy());
   runOnUiThread(()->{AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(blocked?"🛑 Brick guard":"Verify module — quarantine install?").setMessage(msg.toString()).setNegativeButton("Cancel",(d,w)->f.delete());
    if(!blocked)b.setPositiveButton("Snapshot + Stage disabled", (d,w)->ex.execute(()->{
     // Someone else (Magisk app) may have staged a change this boot — never stack on it.
     String staged=execRoot("ls /data/adb/modules_update 2>/dev/null; echo __SLEEK_STAGED_LIST_END__",30);
     String stagedList=staged.replace("__SLEEK_STAGED_LIST_END__","").trim();
     if(!stagedList.isEmpty()&&!stagedList.equals(mid)){f.delete();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("🛑 Brick guard").setMessage("Another module change is already staged for next reboot: "+stagedList+"\n\nReboot and confirm clean boot first. Nothing was installed.").setPositiveButton("OK",null).show());return;}
     execRoot(SNAPSHOT,30);
     // Install, then quarantine + verify in the same root shell. Any miss = delete the
     // staged copy (auto-rollback) so a half-installed module can never load.
     String cmd="magisk --install-module '"+f.getAbsolutePath()+"'; ec=$?; echo __EXIT__$ec; "
      +"if [ $ec -eq 0 ] && [ -d '/data/adb/modules_update/"+mid+"' ] && grep -q '^id="+mid+"$' '/data/adb/modules_update/"+mid+"/module.prop' 2>/dev/null; then "
      +"touch '/data/adb/modules_update/"+mid+"/disable'; rm -f '/data/adb/modules_update/"+mid+"/remove'; "
      +"[ -d '/data/adb/modules/"+mid+"' ] && touch '/data/adb/modules/"+mid+"/disable'; "
      +"echo __SLEEK_STAGED__; [ -f '/data/adb/modules_update/"+mid+"/disable' ] && echo __SLEEK_QUARANTINED__; "
      +"else rm -rf '/data/adb/modules_update/"+mid+"'; echo __SLEEK_ROLLED_BACK__; fi";
     String o=execRoot(cmd,180);
     f.delete();boolean ok=installLooksDone(o);
     if(ok){recordMutation("Quarantine-installed "+mid+" (disabled, not loaded)");p.edit().putString("disabled_boot_"+mid,bootId()).apply();}
     runOnUiThread(()->{logEvent("Module install "+mid+(ok?" staged DISABLED (quarantine)":" FAILED, rolled back"));new AlertDialog.Builder(this).setTitle(ok?"✓ Staged DISABLED — reboot":"✗ Install failed — rolled back").setMessage((ok?"Reboot now. The module lands disabled and does NOT load. Confirm clean boot in Modules, then Enable it as the next single change. Cancel staged install is in Modules until you reboot.\n\n":"Nothing is staged; any partial copy was deleted. Full log:\n\n")+ (o.length()>3500?o.substring(o.length()-3500):o)).setPositiveButton("OK",(dd,ww)->show("Modules")).show();});
    }));
    b.show();});
   }catch(Exception e){runOnUiThread(()->toast("Install failed: "+e.getMessage()));}});}
 interface Act{void go();}
 void confirm(String title,String msg,Act a){if(!p.getBoolean("confirm",true)){a.go();return;}confirmForce(title,msg,a);}
 // Module mutations / reboot / rescue ALWAYS confirm, even if general confirms are off.
 void confirmForce(String title,String msg,Act a){new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("Do it",(d,w)->a.go()).setNegativeButton("Cancel",null).show();}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 interface Cb{void done(String o);}
 void run(String cmd,Cb cb){if(ex.isShutdown())return;ex.execute(()->{String o=execRoot(cmd);runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())cb.done(o);});});}
 String execRoot(String cmd){return execRoot(cmd,30);}
 String execRoot(String cmd,int secs){try{java.lang.Process pr=new ProcessBuilder("su","-c",cmd).redirectErrorStream(true).start();StringBuilder sb=new StringBuilder();Thread rd=new Thread(()->{try(BufferedReader r=new BufferedReader(new InputStreamReader(pr.getInputStream()))){String l;while((l=r.readLine())!=null)sb.append(l).append("\n");}catch(Exception ignored){}});rd.start();if(!pr.waitFor(secs,TimeUnit.SECONDS)){pr.destroyForcibly();return "Timed out after "+secs+"s (su prompt unanswered?).\n"+sb;}rd.join(2000);return sb.toString();}catch(Exception e){return "su failed: "+e.getMessage()+"\n";}}
}
