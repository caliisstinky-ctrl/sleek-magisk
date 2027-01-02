package com.sleekmagisk.app;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.Uri;import android.os.*;import android.view.*;import android.widget.*;import android.animation.*;
import java.io.*;import java.util.*;import java.util.concurrent.*;
public class MainActivity extends Activity{
 int BG=0xFF000000,CARD=0xFF120A24,CARD1=0xFF1A0B26,CARD2=0xFF0D0618,TXT=0xFFFFFFFF,MUT=0xFFC4B5FD,ACC=0xFF7C3AED,PINK=0xFFFF4FD8;
 static final int TEAL=0xFF00E5CC,EMBER=0xFFFF7A18,SUCCESS=0xFF2EE66B,WARNING=0xFFFFC400,DANGER=0xFFFF3B5C; // state colors, always paired with icon+label
 TextView homeInfo;TextView homeStatus;Typeface poppins;Typeface font(){if(poppins==null){try{poppins=Typeface.createFromAsset(getAssets(),"fonts/poppins_regular.ttf");}catch(Exception e){poppins=Typeface.DEFAULT;}}return poppins;}
 SharedPreferences p;LinearLayout root,content,nav;BgView bgView;java.util.List<View> animViews=new java.util.ArrayList<>();java.util.List<View> navBtns=new java.util.ArrayList<>();java.util.List<String> navDests=new java.util.ArrayList<>();java.util.Map<String,TextView> sumViews=new java.util.HashMap<>();static java.util.Map<String,String> summaryCache=null;static long summaryAt=0;Switch zygiskSwitch;boolean zygiskUpdating=false;LinearLayout suIconsRow;View storageBarFill;String tab="Home";TextView status;ScrollView scrollView;ExecutorService ex=Executors.newSingleThreadExecutor();
 // Shared root state across tabs/rebuilds (static survives activity recreation; fresh process = not checked)
 static Boolean rootGranted=null;static String rootLabel="Root: not checked yet";
 java.util.List<Button> gatedBtns=new java.util.ArrayList<>();java.util.List<String> gatedBase=new java.util.ArrayList<>();java.util.List<Boolean> gatedExtra=new java.util.ArrayList<>();java.util.List<Integer> gatedStyle=new java.util.ArrayList<>();int showGen=0;
 void setRootState(Boolean granted,String label){rootGranted=granted;rootLabel=label;if(status!=null){int sc=Boolean.TRUE.equals(granted)?SUCCESS:Boolean.FALSE.equals(granted)?DANGER:WARNING;status.setText((Boolean.TRUE.equals(granted)?"● ":Boolean.FALSE.equals(granted)?"✗ ":"▲ ")+label);status.setTextColor(sc);GradientDrawable sd=new GradientDrawable();sd.setColor(blend(BG,sc,0.18f));sd.setCornerRadius(dp(12));sd.setStroke(dp(1),alpha(sc,0xAA));status.setBackground(sd);status.setContentDescription(label);}refreshStatusTexts();for(int i=0;i<gatedBtns.size();i++)applyGate(gatedBtns.get(i),gatedBase.get(i),gatedExtra.get(i),gatedStyle.get(i));}
 // style: 0 secondary glass, 1 primary pink-violet gradient, 2 danger/disabled-action outline.
 // Disabled state must READ disabled: flat grey glass, no gradient, muted text, lock — custom
 // backgrounds ignore Android's disabled tint, so we swap the whole background here.
 void applyGate(Button b,String base,boolean extra,int style){boolean ok=extra&&Boolean.TRUE.equals(rootGranted);b.setEnabled(ok);b.setClickable(ok);
  if(!ok){b.setAlpha(0.55f);b.setText(base+" 🔒");b.setTextColor(0xFF8E84A8);
   GradientDrawable d=new GradientDrawable();d.setColor(0xFF17131F);d.setCornerRadius(dp(20));d.setStroke(dp(1),0x338E84A8);b.setBackground(d);return;}
  b.setAlpha(1f);b.setText(base);
  if(style==3){GradientDrawable d=new GradientDrawable();d.setColor(0xFFB9F73C);d.setCornerRadius(dp(999));b.setBackground(d);b.setTextColor(0xFF0A1400);}
  else if(style==4){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFFFF7AC6,0xFF8B5CF6,0xFF6D5DF6});d.setCornerRadius(dp(999));b.setBackground(d);b.setTextColor(Color.WHITE);}
  else if(style==5){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFFEC4899,0xFF8B5CF6});d.setCornerRadius(dp(20));b.setBackground(d);b.setTextColor(Color.WHITE);}
  else if(style==1){b.setBackground(gradBg(20));b.setTextColor(Color.WHITE);}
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
   {"setprop persist.sys.safemode","tampers with safe mode"},{"rm -rf /sdcard","deletes shared storage"},
   {"> /dev/block","writes a block device directly"},{">/dev/block","writes a block device directly"},
   {"blockdev --","changes a block device"},{"wipefs","wipes filesystem signatures"},
   {"chmod -r 777","world-writable tree (recursive)"},{"chown -r ","recursive ownership change"},
   {"setprop persist.","sets a persistent system property"},{"pm uninstall","uninstalls apps as root"},
   {"magisk --sqlite","rewrites Magisk's own database"},{"magisk --denylist","rewrites the DenyList"},
   {"rm -rf /data/adb","deletes Magisk's data (all modules + grants)"},
   {"touch /data/adb/modules/","toggles other modules' flags"}};
  for(String[] pat:pats)if(t.contains(pat[0])&&!out.contains(pat[1]))out.add(pat[1]);
  if(t.matches("(?s).*\\b(curl|wget)\\b[^\\n]*\\|\\s*(sh|bash|ash).*")&&!out.contains("pipes downloaded code into a shell"))out.add("pipes downloaded code into a shell");
  // rm -rf through a variable that walks up/out of the module folder
  if(t.matches("(?s).*rm\\s+-[a-z]*r[a-z]*\\s+[^\\n]*(\\.\\./|\\$\\{?[a-z_]*\\}?/\\.\\.).*")&&!out.contains("recursive delete that walks out of its folder"))out.add("recursive delete that walks out of its folder");
  return out;}
 static java.util.List<String> sepolicyDanger(String txt){
  java.util.List<String>out=new ArrayList<>();if(txt==null)return out;
  for(String l:txt.toLowerCase().split("\n")){String t=l.trim();
   if(t.startsWith("permissive"))out.add("sepolicy.rule makes a domain permissive");
   else if(t.matches("allow\\s+\\*.*"))out.add("sepolicy.rule allows everything (allow *)");
   else if(t.matches("allow\\s+\\S+\\s+\\*.*"))out.add("sepolicy.rule allows a domain against everything");}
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
  for(String n:names){if(n.startsWith("system/bin/")||n.startsWith("system/xbin/")){r.add("overlays a system binary ("+n+") — runs instead of the stock tool");break;}}
  for(String n:names){if(n.startsWith("vendor/")){r.add("overlays vendor files — wrong-vendor files can break hardware/boot");break;}}
  int sh=0;for(String n:names)if(n.endsWith(".sh"))sh++;
  if(sh>4)r.add(sh+" shell scripts in the ZIP — all scanned, more code = more surface");
  return r;}
 // Staged success requires ALL of: installer exit 0, staged dir present, staged
 // module.prop id matches, quarantine disable flag written. Anything less = rollback.
 static boolean installLooksDone(String o){return o!=null&&o.contains("__EXIT__0")&&o.contains("__SLEEK_STAGED__")&&o.contains("__SLEEK_QUARANTINED__")&&!o.contains("! Installation failed")&&!o.contains("abort");}

 // ===== v0.10/v0.11 pure logic (unit-tested) =====
 // Mutation lock state: 0 clear, 1 change staged this boot (reboot to apply),
 // 2 change applied by this boot (confirm clean boot), 3 boot id unreadable
 // while a change is recorded (fail closed — never stack on an unknown boot).
 static int mutationState(String boot,String lastMut,String pend,String pendBoot,String safeBoot){
  boolean recorded=(pend!=null&&!pend.isEmpty())||(lastMut!=null&&!lastMut.isEmpty());
  if(boot==null||boot.isEmpty())return recorded?3:0;
  if(pend!=null&&!pend.isEmpty()&&pendBoot!=null&&!pendBoot.isEmpty()&&!pendBoot.equals(boot))return 2;
  if(boot.equals(lastMut)||boot.equals(safeBoot))return 1;
  if(pend!=null&&!pend.isEmpty()&&boot.equals(pendBoot))return 1;
  return 0;}
 // Other-manager staged changes found by shell probe: lines "staged:<id>" /
 // "remove:<id>". Anything that is not the excluded id blocks a new mutation.
 static java.util.List<String> stagedConflicts(String probe,String excludeId){
  java.util.List<String>out=new ArrayList<>();if(probe==null)return out;
  for(String l:probe.split("\n")){String t=l.trim();
   if(t.startsWith("staged:")||t.startsWith("remove:")){String id=t.substring(t.indexOf(':')+1).trim();
    if(validModuleId(id)&&!id.equals(excludeId)&&!out.contains(t))out.add(t);}}
  return out;}
 static int num(Map<String,String>m,String k){if(m==null)return -1;try{return Integer.parseInt(m.getOrDefault(k,"").trim());}catch(Exception e){return -1;}}
 static long numL(Map<String,String>m,String k){if(m==null)return -1;try{return Long.parseLong(m.getOrDefault(k,"").trim());}catch(Exception e){return -1;}}
 static class Conflict{String id;int sev;String title;String reason;String action;String actionLabel;
  Conflict(String i,int sv,String t,String r,String a,String al){id=i;sev=sv;title=t;reason=r;action=a;actionLabel=al;}
  String sig(){return id+"|"+title+"|"+reason;}}
 // Conflicts from REAL data only. Unknown values produce no claim (except the
 // explicit root-unknown row the caller renders separately). sev 2=danger
 // 1=warning 0=info/suggestion. Every action key maps to a real existing flow.
 static java.util.List<Conflict> detectConflicts(Map<String,String>sum,String pend,int mutState,
   String watchdog,String lastCrash,String suspectId){
  java.util.List<Conflict>out=new ArrayList<>();
  boolean known=sum!=null&&"0".equals(sum.get("uid"));
  boolean rootDenied=sum!=null&&sum.containsKey("uid")&&!"0".equals(sum.get("uid"))&&!sum.getOrDefault("uid","").isEmpty();
  if(mutState==2)out.add(new Conflict("confirm_boot",2,"Confirm clean boot",
   "\""+pend+"\" was applied by this reboot. If the phone is fine, confirm it — that becomes the trusted state and unlocks the next single change. If something broke, disable the suspect instead of stacking another change.",
   "confirm_boot","✓ Confirm clean boot"));
  else if(mutState==1)out.add(new Conflict("staged_this_boot",1,"One change staged — reboot to apply",
   (pend==null||pend.isEmpty()?"A safe-direction change (disable/cancel)":pend)+" is the only module change for this boot. Reboot, confirm clean boot, then make the next change. Stacking is how bootloops get no culprit.",
   "modules","Open Modules"));
  else if(mutState==3)out.add(new Conflict("boot_unknown",2,"Boot state unreadable — changes locked",
   "SleekGisk cannot read this boot's id while a change is recorded, so it fails closed: no new install/enable/remove until a reboot it can identify. Disable/Rescue still work.",
   "modules","Open Modules / Rescue"));
  if(watchdog!=null&&!watchdog.isEmpty()&&mutState!=2)
   out.add(new Conflict("boot_watchdog",1,"Boot watchdog flagged a change",watchdog,"logs","View Logs"));
  if(rootDenied)out.add(new Conflict("root_denied",2,"Root not granted",
   "SleekGisk has no root, so module state cannot be read or changed. Grant SleekGisk in Magisk, then reopen.",
   "root","Check root again"));
  if(known){
   int staged=num(sum,"mod_staged"),disabled=num(sum,"mod_disabled"),remove=num(sum,"mod_remove");
   int zyMods=num(sum,"zygisk_mods"),pct=num(sum,"data_pct");long freeKb=numL(sum,"data_free_kb");
   String dup=sum.getOrDefault("dup_ids","").replaceAll(",+$",""),bad=sum.getOrDefault("bad_ids","").replaceAll(",+$","");
   if(staged>1)out.add(new Conflict("staged_stacked",2,staged+" module changes staged at once",
    "More than one install/update is waiting for next reboot ("+staged+"). That is stacking — if boot breaks there is no single culprit. Cancel all but one in Modules before rebooting.",
    "modules","Open Modules — cancel extras"));
   else if(staged==1&&mutState==0)out.add(new Conflict("staged_other",1,"A module change is staged",
    "One install/update is waiting for next reboot but SleekGisk did not stage it this boot (another manager, or an older session). Reboot and confirm clean boot before making another change, or cancel it in Modules.",
    "modules","Open Modules"));
   if(remove>0&&mutState==0)out.add(new Conflict("pending_remove",1,remove+" module(s) remove on reboot",
    "A remove flag is set. Undo remove in Modules works until you reboot — after reboot the module and its uninstall.sh run for real.",
    "modules","Open Modules — undo"));
   if(!dup.isEmpty())out.add(new Conflict("dup_ids",2,"Duplicate module id: "+dup,
    "Two module folders claim the same module.prop id. Magisk can load the wrong one or neither. Disable both, reboot, then keep only the one you trust.",
    "modules","Open Modules"));
   if(!bad.isEmpty())out.add(new Conflict("bad_ids",1,"Module id mismatch: "+bad,
    "A module folder name does not match its module.prop id (or the id is not Magisk-strict). Updates/removes can target the wrong folder. SleekGisk blocks actions on unusual ids.",
    "modules","Open Modules"));
   if("0".equals(sum.get("zygisk"))&&zyMods>0)out.add(new Conflict("zygisk_off",1,"Zygisk is OFF but "+zyMods+" enabled module(s) need it",
    "Enabled modules ship zygisk/ native code. With Zygisk off they silently do nothing (or half-work). Turn Zygisk on as the single change for a boot, or disable those modules.",
    "zygisk_on","Turn Zygisk on"));
   String dl=sum.getOrDefault("denylist","").toLowerCase();int dlN=num(sum,"denylist_n");
   if(dlN>0&&dl.contains("not enforced"))out.add(new Conflict("denylist_off",0,"DenyList has "+dlN+" entries but is not enforced",
    "Listed apps are not being hidden from root detection right now. SleekGisk shows DenyList read-only by design — enforcement is a Magisk setting.",
    "superuser","View Superuser"));
   if("Permissive".equals(sum.get("selinux")))out.add(new Conflict("selinux_permissive",1,"SELinux is Permissive",
    "Something set SELinux permissive. That weakens Android's sandbox for every app, not just root. Usually a module or a manual setenforce 0 — check recent modules.",
    "modules","Open Modules"));
   if(pct>=90||(freeKb>=0&&freeKb<512*1024))out.add(new Conflict("storage_low",2,"Storage almost full",
    "/data is "+(pct>=0?pct+"% used":"nearly full")+(freeKb>=0?" ("+sizeLabel(freeKb)+" free)":"")+". Module installs, snapshots and backups can fail or half-write. Free space before changing modules.",
    "modules","Open Modules"));
   else if(pct>=85)out.add(new Conflict("storage_warn",1,"Storage getting full",
    "/data is "+pct+"% used. Free some space before the next module change so snapshots/backups cannot half-write.",
    "modules","Open Modules"));
   if(sum.getOrDefault("magisk_v","").isEmpty())out.add(new Conflict("magisk_missing",1,"Root works but Magisk version unreadable",
    "su answered as uid 0 but `magisk -v` returned nothing. The daemon may be a fork/hidden, or Magisk is damaged. Check Device & root combos before changing modules.",
    "device","Open Device checks"));
   if(disabled>0)out.add(new Conflict("disabled_mods",0,disabled+" module(s) disabled / quarantined",
    "Disabled modules do not load — that is the safe state, and where quarantine installs land. Enable one at a time (one change per boot) when you are ready to test it.",
    "modules","Open Modules"));
  }
  if(lastCrash!=null&&!lastCrash.isEmpty())
   out.add(new Conflict("last_crash",0,"SleekGisk crash recorded",lastCrash+" — full trace is in Logs. Nothing was changed by the crash itself.",
    "logs","View Logs"));
  if(mutState==2&&suspectId!=null&&validModuleId(suspectId))
   out.add(new Conflict("disable_suspect",1,"Something broken? Disable the suspect",
    "The last change touched "+suspectId+". Disabling it (snapshot first) is the safe direction and is never locked. Then reboot and confirm.",
    "disable_suspect","Disable "+suspectId));
  return out;}
 static java.util.List<Conflict> visibleConflicts(java.util.List<Conflict>all,java.util.Set<String>dismissed){
  java.util.List<Conflict>out=new ArrayList<>();
  for(Conflict c:all)if(dismissed==null||!dismissed.contains(c.sig()))out.add(c);
  return out;}
 // Migration checks: each row {status,label,plain} status pass/warn/fail.
 // Fail = wizard cannot proceed. Warn = proceed only with eyes open.
 static java.util.List<String[]> migChecks(Map<String,String>m,boolean magiskAppPresent,boolean sleekAllowed,int mutState){
  java.util.List<String[]>out=new ArrayList<>();
  boolean root=m!=null&&"0".equals(m.get("uid"));
  out.add(new String[]{root?"pass":"fail","Root works",root?"su answered as uid 0.":"Grant SleekGisk root in Magisk first — migration cannot read anything without it."});
  String mv=m==null?"":m.getOrDefault("magisk_v","");
  out.add(new String[]{!mv.isEmpty()?"pass":"fail","Magisk daemon",!mv.isEmpty()?"Magisk "+mv+" is running. The daemon + boot patch stay exactly as they are — only the manager app changes.":"Magisk version unreadable. Reboot once and re-check; do not uninstall anything."});
  out.add(new String[]{sleekAllowed?"pass":"fail","SleekGisk already allowed forever",
   sleekAllowed?"SleekGisk has a permanent allow policy, so root prompts keep working after the Magisk app is gone."
   :"Allow SleekGisk forever in Magisk first. The Magisk app handles su prompts — removing it before SleekGisk is allowed can lock new root requests out."});
  int mods=num(m==null?new HashMap<>():m,"mod_total"),staged=num(m==null?new HashMap<>():m,"mod_staged");
  out.add(new String[]{mods>=0?"pass":"fail","Modules readable",mods>=0?mods+" module(s) in /data/adb/modules will stay in place and come under SleekGisk management.":"Module folder unreadable — stop here."});
  out.add(new String[]{staged==0&&mutState==0?"pass":"fail","No pending module change",
   staged==0&&mutState==0?"Nothing staged, nothing awaiting confirm-boot. Clean slate."
   :"A module change is staged or awaiting confirm-boot. Reboot, confirm clean boot, then migrate — never migrate mid-change."});
  String zy=m==null?"":m.getOrDefault("zygisk","");
  out.add(new String[]{("0".equals(zy)||"1".equals(zy))?"pass":"warn","Zygisk state",
   "1".equals(zy)?"Zygisk ON — recorded in backup, unchanged by migration.":"0".equals(zy)?"Zygisk OFF — recorded in backup, unchanged by migration.":"Zygisk state unreadable — backup will note unknown; verify after."});
  long freeKb=numL(m==null?new HashMap<>():m,"data_free_kb");
  out.add(new String[]{freeKb<0?"warn":freeKb>=512*1024?"pass":"fail","Storage for backup",
   freeKb<0?"Free space unknown — backup step verifies its own writes.":sizeLabel(freeKb)+" free on /data."+(freeKb>=512*1024?"":" Free at least 512 MB first so the backup cannot half-write.")});
  String img=m==null?"":m.getOrDefault("boot_img","");
  out.add(new String[]{!img.isEmpty()?"pass":"warn","Rollback boot image",
   !img.isEmpty()?"Found in Download: "+img+" — name/size/hash go in the backup."
   :"No boot/init_boot .img in Download. App-only migration does not touch boot, but a rollback image (stock + patched, copy off-phone) is your way back if anything ever breaks boot. Recommended before uninstalling."});
  int batt=num(m==null?new HashMap<>():m,"battery");
  out.add(new String[]{batt<0?"warn":batt>=30?"pass":"warn","Battery",
   batt<0?"Battery unknown — plug in for the reboot step.":batt+"%"+(batt>=30?".":" — charge to 30%+ or plug in before the reboot step.")});
  out.add(new String[]{magiskAppPresent?"pass":"warn","Magisk app",
   magiskAppPresent?"Official Magisk app found — it is uninstalled LAST, only after the test step passes, and only the app (never root/images)."
   :"No official Magisk app package found (already removed, or hidden/renamed). Uninstall step will be skipped; nothing blind is removed."});
  return out;}
 static boolean migCanProceed(java.util.List<String[]>checks){
  for(String[] c:checks)if("fail".equals(c[0]))return false;return true;}
 // Per-item migration test: baseline (at backup) vs now. Row {pass/fail,label,plain}
 static java.util.List<String[]> migTest(Map<String,String>base,Map<String,String>now,java.util.List<String>baseIds,java.util.List<String>nowIds){
  java.util.List<String[]>out=new ArrayList<>();
  out.add(new String[]{"0".equals(now.get("uid"))?"pass":"fail","Root still works","0".equals(now.get("uid"))?"su answered as uid 0 under SleekGisk management.":"Root stopped answering — rollback: reinstall the Magisk app, restore backup."});
  String bv=base.getOrDefault("magisk_v",""),nv=now.getOrDefault("magisk_v","");
  out.add(new String[]{!nv.isEmpty()&&nv.equals(bv)?"pass":"fail","Magisk daemon unchanged","Was "+(bv.isEmpty()?"?":bv)+", now "+(nv.isEmpty()?"unreadable":nv)+"."});
  for(String id:baseIds)out.add(new String[]{nowIds.contains(id)?"pass":"fail","Module "+id,nowIds.contains(id)?"Present in /data/adb/modules.":"MISSING — rollback before uninstalling anything."});
  String[][] counts={{"mod_enabled","Enabled modules"},{"mod_disabled","Disabled modules"},{"su_allowed","Superuser grants"},{"denylist_n","DenyList entries"},{"settings_n","Magisk settings"}};
  for(String[] c:counts){int b=num(base,c[0]),n=num(now,c[0]);
   if(b<0&&n<0)out.add(new String[]{"pass",c[1],"Unreadable before and after — nothing claimed."});
   else out.add(new String[]{n>=b?"pass":"fail",c[1],"Was "+b+", now "+n+"."+(n>=b?"":" Dropped — rollback before uninstalling.")});}
  String bz=base.getOrDefault("zygisk",""),nz=now.getOrDefault("zygisk","");
  out.add(new String[]{bz.equals(nz)?"pass":"fail","Zygisk unchanged","Was "+bz+", now "+nz+"."});
  return out;}
 static boolean migTestPassed(java.util.List<String[]>rows){
  for(String[] r:rows)if("fail".equals(r[0]))return false;return !rows.isEmpty();}
 // Countdown: returns next second to show, 0 = fire reboot, -1 = cancelled/stopped.
 static int countdownNext(int cur,boolean cancelled){if(cancelled||cur<0)return -1;return cur-1;}

 // Snapshot of every module flag, taken BEFORE any change; restore puts flags back exactly.
 static final String SNAPSHOT="mkdir -p /sdcard/Download/sleekgisk-backup/snapshots /data/adb/sleekgisk; ts=$(date +%Y%m%d-%H%M%S); : > /data/adb/sleekgisk/module-states.txt; : > /data/adb/sleekgisk/module-hashes.txt; for d in /data/adb/modules/*/; do [ -d \"$d\" ] || continue; id=$(basename \"$d\"); case \"$id\" in *[!A-Za-z0-9._-]*|.*) continue;; esac; st=enabled; [ -f \"$d/disable\" ] && st=disabled; [ -f \"$d/remove\" ] && st=remove; echo \"$id $st\" >> /data/adb/sleekgisk/module-states.txt; for f in module.prop post-fs-data.sh service.sh customize.sh uninstall.sh action.sh system.prop sepolicy.rule; do [ -f \"$d/$f\" ] && sha256sum \"$d/$f\" >> /data/adb/sleekgisk/module-hashes.txt; done; done; ls /data/adb/post-fs-data.d /data/adb/service.d > /data/adb/sleekgisk/general-scripts.txt 2>/dev/null; cp /data/adb/sleekgisk/module-states.txt \"/sdcard/Download/sleekgisk-backup/snapshots/$ts.txt\" 2>/dev/null; cp /data/adb/sleekgisk/module-states.txt /sdcard/Download/sleekgisk-backup/module-states.txt 2>/dev/null; ls -t /sdcard/Download/sleekgisk-backup/snapshots/*.txt 2>/dev/null | tail -n +11 | while read f; do rm -f \"$f\"; done; echo __SLEEK_SNAPSHOT__; cat /data/adb/sleekgisk/module-states.txt";
 // Restore = back to snapshot AND quarantine anything not in it (the new culprit),
 // AND cancel every staged install/update. Unknown modules get disabled, never deleted.
 static final String RESTORE_SNAPSHOT="cp /data/adb/sleekgisk/module-states.txt /data/adb/sleekgisk/module-states.trusted.txt 2>/dev/null; : > /data/adb/sleekgisk/module-states.pre-restore.txt; for d in /data/adb/modules/*/; do [ -d \"$d\" ] || continue; id=$(basename \"$d\"); st=enabled; [ -f \"$d/disable\" ] && st=disabled; [ -f \"$d/remove\" ] && st=remove; echo \"$id $st\" >> /data/adb/sleekgisk/module-states.pre-restore.txt; done; [ -f /data/adb/sleekgisk/module-states.txt ] || { echo __SLEEK_NO_SNAPSHOT__; exit 0; }; while read id st; do case \"$id\" in *[!A-Za-z0-9._-]*|.*) continue;; esac; [ -d \"/data/adb/modules/$id\" ] || continue; case \"$st\" in disabled) touch \"/data/adb/modules/$id/disable\"; rm -f \"/data/adb/modules/$id/remove\";; remove) touch \"/data/adb/modules/$id/remove\";; *) rm -f \"/data/adb/modules/$id/disable\" \"/data/adb/modules/$id/remove\";; esac; done < /data/adb/sleekgisk/module-states.txt; for d in /data/adb/modules/*/; do [ -d \"$d\" ] || continue; id=$(basename \"$d\"); grep -q \"^$id \" /data/adb/sleekgisk/module-states.txt || { touch \"$d/disable\"; rm -f \"$d/remove\"; echo quarantined=$id; }; done; for d in /data/adb/modules_update/*/; do [ -d \"$d\" ] || continue; id=$(basename \"$d\"); case \"$id\" in *[!A-Za-z0-9._-]*|.*) continue;; esac; rm -rf \"/data/adb/modules_update/$id\"; echo cancelled_staged=$id; done; echo __SLEEK_RESTORED__";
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
 float bgSpeed(){return Math.max(0.25f,Math.min(2f,p.getInt("bg_speed",100)/100f));}
 float bgIntensity(){return Math.max(0f,Math.min(1f,p.getInt("bg_intensity",70)/100f));}
 int bgStyle(){int v=p.getInt("bg_style",0);if(v!=0)return Math.max(1,Math.min(5,v)); // 1 scanline 2 ring 3 aurora 4 grid 5 off
  return defaultBgStyle(preset());}
 void startFade(){stopFade();boolean legacy=fadeView!=null&&p.getBoolean("fancy_fade",true);
  boolean bg=bgView!=null&&p.getBoolean("bg_anim_on",true)&&bgStyle()!=5;
  if(!legacy&&!bg)return;if(p.getBoolean("reduce_motion",false))return;
  try{if(android.provider.Settings.Global.getFloat(getContentResolver(),android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f)return;}catch(Exception ignored){}
  fadeAnim=ValueAnimator.ofFloat(0f,1f);fadeAnim.setDuration((long)(12000/bgSpeed()));fadeAnim.setRepeatCount(ValueAnimator.INFINITE);
  fadeAnim.setInterpolator(new android.view.animation.LinearInterpolator());
  fadeAnim.addUpdateListener(a->{float ph=(float)a.getAnimatedValue();
   if(fadeView!=null){fadeView.phase=ph;fadeView.invalidate();}
   if(bgView!=null){bgView.phase=ph;bgView.invalidate();}
   for(View v:animViews){if(v instanceof RingView)((RingView)v).phase=ph;v.invalidate();}});fadeAnim.start();}
 void stopFade(){if(fadeAnim!=null){fadeAnim.cancel();fadeAnim=null;}}
 public void onBackPressed(){if(!tab.equals("Home"))show("Home");else super.onBackPressed();}
 public void onConfigurationChanged(android.content.res.Configuration nc){super.onConfigurationChanged(nc);String t=tab;build();show(t);}
 protected void onDestroy(){stopFade();ex.shutdownNow();super.onDestroy();}
 protected void onPause(){stopFade();cancelCountdown("app backgrounded");super.onPause();}
 protected void onResume(){super.onResume();startFade();}
 static boolean autoChecked=false;
 GradientDrawable gradBg(int r){GradientDrawable g=new GradientDrawable();if(preset()==3){g.setColor(ACC);}else if(preset()==0){g.setColor(0xFFB9F73C);}else{g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);g.setColors(new int[]{PINK,ACC});}g.setCornerRadius(dp(999));return g;}
 // Dev made presets: full layouts, not recolors. Cali pick Jan 2 2027: 0 Ops Timeline
 // (DEFAULT, exact concept), 1 Reactor, 2 Bento Vault; legacy kept so nobody's
 // explicit pick is reset: 3 Modern Minimal, 4 Kyubi Shrine, 5 Mischief Fox.
 static final int P_OPS=0,P_REACTOR=1,P_BENTO=2,P_MINIMAL=3,P_KYUBI=4,P_MISCHIEF=5;
 int preset(){return p==null?0:Math.max(0,Math.min(5,p.getInt("dev_preset",0)));}
 boolean isConcept(){return preset()<=2;}
 static int migratedPreset(int old){return Math.max(0,Math.min(2,old))+3;} // v0.8 0/1/2 -> v0.9 3/4/5
 static int defaultBgStyle(int preset){return preset==0?1:preset==1?2:3;} // scanline/ring/aurora
 String[] PRESETS={"Ops Timeline","Reactor","Bento Vault","Modern Minimal Kitsune","Kyubi Shrine","Mischief Fox"};
 String[] PRESET_SUB={"Boot story \u00b7 rail nav \u00b7 lime mono","Reactor ring \u00b7 quick actions \u00b7 dock","Bento grid \u00b7 glanceable tiles \u00b7 no dock","Minimal \u00b7 AMOLED \u00b7 Zen","Mythic \u00b7 Reverent \u00b7 Guardian","Playful \u00b7 Bouncy \u00b7 Mischievous"};
 int[][] presetSwatches(){return new int[][]{{0xFFB9F73C,0xFF22D3EE},{0xFFFF4FD8,0xFF7C3AED},{0xFF8B5CF6,0xFF22D3EE},{0xFFA78BFA,0xFF7C6CF0},{0xFFFF4FD8,0xFF7C3AED},{0xFFFF5C8A,0xFF00E5CC}};}
 // name, bg, card, accent, accent2, muted
 String[][] THEMES={
  {"Concept colors (preset default)","#000000","#050508","#A78BFA","#7C6CF0","#9A93B8"},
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
 protected void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("sleek",0);installCrashLogger();bootWatchdog();appendLog("APP","launch tab="+p.getString("start_tab","Home"));if(!p.getBoolean("concept3_minimal",false))p.edit().putBoolean("concept3_minimal",true).putInt("theme",0).putInt("banner",5).putInt("display_mode",0).apply();
  // v0.9 one-time preset remap: explicit old picks keep their layout
  // (0 Minimal->3, 1 Kyubi->4, 2 Mischief->5). No explicit pick = new
  // default Ops Timeline. Nothing else is touched.
  if(!p.getBoolean("preset_v09",false)){SharedPreferences.Editor e=p.edit().putBoolean("preset_v09",true);
   if(p.contains("dev_preset"))e.putInt("dev_preset",migratedPreset(p.getInt("dev_preset",0)));
   e.apply();}applyTheme();build();show(p.getString("start_tab","Home"));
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
  // Theme 0 = exact concept colors for the chosen preset (Cali pick).
  // Simple themes (1+) only recolor over the preset layout.
  if(i==0&&mode!=2){switch(preset()){
   case P_OPS:BG=0xFF050607;CARD=0xFF0C1013;ACC=0xFFB9F73C;ACC2=0xFF22D3EE;PINK=ACC;MUT=0xFF9AA7AD;TXT=0xFFFFFFFF;break;
   case P_REACTOR:BG=0xFF070512;CARD=0xFF14102A;ACC=0xFF8B5CF6;ACC2=0xFFFF4FD8;PINK=0xFFFF4FD8;MUT=0xFFB9B3D9;TXT=0xFFFFFFFF;break;
   case P_BENTO:BG=0xFF05070D;CARD=0xFF0D1220;ACC=0xFF8B5CF6;ACC2=0xFF22D3EE;PINK=0xFFFF4FD8;MUT=0xFFA7B0C4;TXT=0xFFFFFFFF;break;
   case P_KYUBI:case P_MISCHIEF:BG=0xFF000000;CARD=0xFF120A24;ACC=0xFF8B5CF6;ACC2=0xFFEC4899;PINK=0xFFFF4FD8;MUT=0xFFB8A8D8;TXT=0xFFFFFFFF;break;
   default:BG=0xFF000000;CARD=0xFF050508;ACC=0xFFA78BFA;ACC2=0xFF7C6CF0;PINK=ACC;MUT=0xFF9A93B8;TXT=0xFFFFFFFF;}}
  // Kitsune glass card gradient (Hub tokens): violet glass top -> near-black bottom
  CARD1=blend(CARD,PINK,0.07f);CARD2=blend(CARD,0xFF000000,0.45f);
  int[] f=activeFade();p.edit().putInt("ui_bg",BG).putInt("ui_card",CARD).putInt("ui_card1",CARD1).putInt("ui_card2",CARD2).putInt("ui_acc",ACC).putInt("ui_mut",MUT).putInt("ui_fade0",f[0]).putInt("ui_fade1",f[1]).apply();}
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));g.setStroke(dp(1),alpha(MUT,0x33));return g;}
 GradientDrawable cardBg(int r){GradientDrawable g=new GradientDrawable();
  if(preset()==P_OPS){g.setColor(CARD);g.setCornerRadius(dp(14));g.setStroke(dp(1),0xFF22303A);}
  else if(preset()==P_MINIMAL){g.setColor(CARD);g.setCornerRadius(dp(Math.min(r,14)));g.setStroke(dp(1),alpha(MUT,0x26));}
  else if(isConcept()){g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);g.setColors(new int[]{CARD1,CARD2});g.setCornerRadius(dp(20));g.setStroke(dp(1),alpha(ACC,0x55));}
  else{g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);g.setColors(new int[]{CARD1,CARD2});g.setCornerRadius(dp(24));g.setStroke(dp(1),alpha(PINK,0x44));}return g;}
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
 void build(){stopFade();animViews.clear();navBtns.clear();navDests.clear();bgView=null;fadeView=null;
  if(isConcept()){buildConcept();return;}
  root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);
  // Concept3 top bar: line fox, SleekGisk / MINIMAL, search, overflow — flat black, no hero banner
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(dp(18),dp(14),dp(18),dp(10));
  top.addView(assetImg(preset()==P_KYUBI?"kyubi-logo.png":preset()==P_MISCHIEF?"mischief-logo.png":"kitsune-logo.png"),new LinearLayout.LayoutParams(dp(40),dp(40)));
  LinearLayout ttl=new LinearLayout(this);ttl.setOrientation(1);ttl.setPadding(dp(10),0,0,0);
  ttl.addView(tv("SleekGisk",18,TXT,false));TextView mn=tv(preset()==P_KYUBI?"K Y U B I   S H R I N E":preset()==P_MISCHIEF?"\u2726 Mischief Mode":"M I N I M A L",9,preset()==P_MISCHIEF?PINK:MUT,false);ttl.addView(mn);top.addView(ttl,new LinearLayout.LayoutParams(0,-2,1));
  status=tv("",11,MUT,false);status.setVisibility(View.GONE);top.addView(status);
  Button search=new Button(this);search.setText("⌕");search.setTextSize(20);search.setTextColor(TXT);search.setBackground(bg(0x00000000,999));search.setContentDescription("Search SleekGisk");search.setOnClickListener(v->show("Search"));top.addView(search,new LinearLayout.LayoutParams(dp(44),dp(44)));
  Button more=new Button(this);more.setText("···");more.setTextSize(18);more.setTextColor(TXT);more.setBackground(bg(0x00000000,999));more.setContentDescription("Menu");more.setOnClickListener(v->overflowMenu());top.addView(more,new LinearLayout.LayoutParams(dp(44),dp(44)));
  root.addView(top);
  fadeView=new FadeView(this);fadeView.setContentDescription("Animated banner: "+new String[]{"Aurora","Sakura","Starfield","Waves","Grid","Minimal"}[Math.max(0,Math.min(5,p.getInt("banner",0)))]);
  root.addView(fadeView,new LinearLayout.LayoutParams(-1,p.getInt("banner",0)==5?dp(14):dp(76)));
  root.addView(hairline());
  scrollView=new ScrollView(this);content=new LinearLayout(this);content.setOrientation(1);content.setPadding(0,dp(4),0,dp(20));scrollView.addView(content);root.addView(scrollView,new LinearLayout.LayoutParams(-1,0,1));
  nav=null;setContentView(root);startFade();} // no bottom tabs: home rows + top bar navigate
 void show(String t){if(migCountdown>=0&&!t.equals("Backup"))cancelCountdown("navigated away from wizard");tab=t;showGen++;gatedBtns.clear();gatedBase.clear();gatedExtra.clear();gatedStyle.clear();sumViews.clear();homeStatus=null;homeInfo=null;zygiskSwitch=null;suIconsRow=null;storageBarFill=null;content.removeAllViews();refreshNav();
  boolean primary=t.equals("Home")||t.equals("Modules")||t.equals("Superuser")||t.equals("Terminal")||t.equals("Settings");
  if(!t.equals("Home")&&!(isConcept()&&primary)){LinearLayout back=new LinearLayout(this);back.setPadding(dp(16),dp(6),dp(16),0);Button bb=btn("\u2039  Home",false);bb.setLayoutParams(new LinearLayout.LayoutParams(dp(120),-2));bb.setOnClickListener(v->show("Home"));back.addView(bb);content.addView(back);}
  if(preset()==P_BENTO&&(t.equals("Modules")||t.equals("Settings")))content.addView(bentoSegmented(t));
  if(t.equals("Home"))home();else if(t.equals("Search"))searchScreen();else if(t.equals("Presets"))presetsScreen();else if(t.equals("Backup"))backupScreen();else if(t.equals("About"))aboutScreen();else if(t.equals("Device")||t.equals("Misc"))device();else if(t.equals("Modules"))modules();else if(t.equals("Repos"))repos();else if(t.equals("Superuser"))superuser();else if(t.equals("AddSu"))addSuScreen();else if(t.equals("Terminal"))terminal();else if(t.equals("Logs"))logsScreen();else settings();}

 String bootId(){try{String b=new String(java.nio.file.Files.readAllBytes(new File("/proc/sys/kernel/random/boot_id").toPath()),"UTF-8").trim();if(!b.isEmpty())return b;}catch(Exception e){}
  // Fallback boot identity (wall-clock minute this boot started) so the
  // one-per-boot lock still works if boot_id is unreadable on a weird ROM.
  return "wall"+((System.currentTimeMillis()-SystemClock.elapsedRealtime())/60000);}
 // ONE module mutation per boot, across install/enable/remove/update. Disable,
 // cancel-staged and undo-remove are the safe direction and are never locked.
 // After the reboot that applies a change, the next mutation stays locked until
 // the user confirms that boot was clean (that confirmation = new trusted state).
 int mutState(){return mutationState(bootId(),p.getString("last_mutation_boot",""),p.getString("pending_change",""),p.getString("pending_change_boot",""),p.getString("safe_change_boot",""));}
 boolean mutationBlocked(){return mutState()!=0;}
 String mutationBlockWhy(){String pend=p.getString("pending_change","");int st=mutState();
  if(st==2)return "\uD83D\uDED1 Confirm clean boot first: \""+pend+"\" was applied by this reboot. If the phone is fine, tap Confirm clean boot in Modules. No new module change until then \u2014 one culprit at a time.";
  if(st==3)return "\uD83D\uDED1 Boot state unreadable while a change is recorded \u2014 SleekGisk fails closed. Reboot once; Disable / Rescue still work.";
  if(bootId().equals(p.getString("safe_change_boot",""))&&pend.isEmpty())return "\uD83D\uDED1 A safe-direction change (disable/cancel) already happened this boot. Reboot and confirm clean boot before enabling/installing/removing \u2014 changes never stack, even safe + risky.";
  return "\uD83D\uDED1 One module change per boot. Reboot, confirm clean boot, then make the next change. Stacking changes is how a phone bootloops with no known culprit. (Disable / Cancel staged / Undo remove are always allowed.)";}
 void recordMutation(String desc){recordMutation(desc,null);}
 void recordMutation(String desc,String moduleId){appendLog("BRICK-WATCH","pending change staged: "+desc+" (one-per-boot lock on)");
  SharedPreferences.Editor e=p.edit().putString("last_mutation_boot",bootId()).putString("pending_change",desc).putString("pending_change_boot",bootId());
  if(moduleId!=null&&validModuleId(moduleId))e.putString("last_change_module",moduleId);e.apply();}
 void recordSafeChange(String desc){appendLog("BRICK-WATCH","safe-direction change: "+desc);
  p.edit().putString("safe_change_boot",bootId()).apply();}
 void clearMutation(){summaryCache=null;appendLog("BOOT","clean boot confirmed / mutation lock cleared");p.edit().remove("boot_watchdog").remove("last_mutation_boot").remove("last_install_boot").remove("pending_change").remove("pending_change_boot").remove("safe_change_boot").remove("last_change_module").apply();}
 void guardCheckThen(String excludeId,Runnable proceed){
  if(mutationBlocked()){new AlertDialog.Builder(this).setTitle("\uD83D\uDED1 Brick guard").setMessage(mutationBlockWhy()).setPositiveButton("OK",null).show();return;}
  run("for d in /data/adb/modules_update/*/; do [ -d \"$d\" ] && echo staged:$(basename \"$d\"); done; for d in /data/adb/modules/*/; do [ -f \"$d/remove\" ] && echo remove:$(basename \"$d\"); done; echo __SLEEK_PROBE_OK__",
   o->{if(!o.contains("__SLEEK_PROBE_OK__")){new AlertDialog.Builder(this).setTitle("\uD83D\uDED1 Brick guard").setMessage("Could not verify staged module changes (root probe failed). Failing closed \u2014 nothing was changed. Grant root and retry.").setPositiveButton("OK",null).show();return;}
    java.util.List<String>bad=stagedConflicts(o,excludeId);
    if(!bad.isEmpty()){new AlertDialog.Builder(this).setTitle("\uD83D\uDED1 Brick guard").setMessage("Another module change is already waiting for reboot: "+String.join(", ",bad)+"\n\nReboot and confirm clean boot first, or cancel/undo it in Modules. Changes never stack. Nothing was changed.").setPositiveButton("OK",null).show();return;}
    proceed.run();});}
 void doConfirmCleanBoot(String pend,Runnable after){
  run(SNAPSHOT,x->{if(!x.contains("__SLEEK_SNAPSHOT__")){toast("Snapshot failed \u2014 lock kept. Check root/storage, then confirm again.");return;}
   clearMutation();logEvent("Confirmed clean boot: "+pend);toast("Trusted state saved \u2713");if(after!=null)after.run();});}
 void disableSuspect(String id,Runnable after){
  confirmForce("Disable "+id+"?","Snapshot first, then disable flag. Safe direction, never locked. Reboot after; re-enable later as the single change for a boot.",
   ()->run(SNAPSHOT+"; touch '/data/adb/modules/"+id+"/disable'; [ -f '/data/adb/modules/"+id+"/disable' ] && echo __FLAG_ON__",
    x->{boolean ok=x.contains("__FLAG_ON__");if(ok){recordSafeChange("Disabled suspect "+id);p.edit().putString("disabled_boot_"+id,bootId()).apply();}
     logEvent("Disabled suspect "+id);toast(ok?id+" disabled \u2014 reboot":"Disable flag did not stick");if(after!=null)after.run();}));}
 void logEvent(String e){summaryCache=null;appendLog("EVENT",e);if(p.getInt("log_level",1)==0)return;String old=p.getString("timeline","");String ts=new java.text.SimpleDateFormat("MMM d HH:mm",java.util.Locale.US).format(new java.util.Date());String nw=ts+"  "+e+(old.isEmpty()?"":"\n"+old);String[] ls=nw.split("\n");if(ls.length>8)nw=String.join("\n",java.util.Arrays.copyOf(ls,8));p.edit().putString("timeline",nw).apply();}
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
  String[][] idx={{"Dev made presets","Ops Timeline · Reactor · Bento Vault + legacy","Presets","preset theme ops timeline reactor bento vault kitsune kyubi mischief minimal customize background animation"},
   {"Simple themes","Recolor only","Presets","theme color recolor monet phantom ember sakura"},
   {"Modules","Install / enable / disable","Modules","module install zip disable enable remove"},
   {"Superuser","Allowed / denied apps, roast","Superuser","root su grant deny policy roast"},
   {"Terminal","Root shell","Terminal","shell command root terminal"},
   {"Module repos","Catalog + compatibility","Repos","repo catalog download module"},
   {"Backup & Restore","Migration from Magisk, export settings","Backup","backup restore migration export import"},
   {"Migrate Magisk → SleekGisk","One-click wizard: checks, backup, move, test, uninstall, countdown reboot","Backup","migrate migration magisk wizard uninstall countdown reboot move"},
   {"Conflicts & suggestions","Home conflicts window, brick guard, recovery","Home","conflict suggestion brick guard rescue recovery bootloop"},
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
   int[][] pc=presetSwatches();
   ap.addView(previewRow(PRESETS[i]+" — "+PRESET_SUB[i],preset()==i,pc[i],()->{p.edit().putInt("dev_preset",idx).apply();applyTheme();build();show("Presets");}));}
  LinearLayout st=settingCard("Simple themes","Recolor only — layout stays on your dev made preset.");
  for(int i=0;i<THEMES.length;i++){final int idx=i;
   int[] cols=i==MONET_THEME&&monetCols!=null?monetCols:new int[]{Color.parseColor(THEMES[i][3]),Color.parseColor(THEMES[i][4])};
   st.addView(previewRow(THEMES[i][0],p.getInt("theme",0)==i,cols,()->{p.edit().putInt("theme",idx).apply();applyTheme();build();show("Presets");}));}
  bgAnimCard("Presets");
  Button all=btn("All settings",false);all.setOnClickListener(v->show("Settings"));content.addView(all);}
 void backupScreen(){content.addView(migrationCard());
  LinearLayout bk=settingCard("Settings backup","Export/import SleekGisk settings as JSON.");
  Button exp=btn("Export settings JSON",true);exp.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,"sleekgisk-config.json");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,43);});bk.addView(exp);
  Button imp=btn("Import settings JSON",false);imp.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,44);});bk.addView(imp);}
 void aboutScreen(){LinearLayout c=card();c.addView(tv("About SleekGisk",22,TXT,true));
  c.addView(tv("v"+versionName()+"  •  "+PRESETS[preset()]+"\nMagisk companion + migration handoff. By Cali.",14,MUT,false));
  Button dev=btn("Device & root combos",false);dev.setOnClickListener(v->show("Device"));c.addView(dev);content.addView(c);content.addView(parityCard());}
 void home(){if(preset()==P_OPS){homeOps();return;}if(preset()==P_REACTOR){homeReactor();return;}if(preset()==P_BENTO){homeBento();return;}if(preset()==P_KYUBI){homeKyubi();return;}if(preset()==P_MISCHIEF){homeMischief();return;}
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
  content.addView(conflictsCard());
  LinearLayout setHead=new LinearLayout(this);setHead.setPadding(dp(20),dp(8),dp(20),dp(2));setHead.addView(tv("Settings",16,TXT,false),new LinearLayout.LayoutParams(0,-2,1));
  TextView all=tv("All",12,ACC,false);all.setClickable(true);all.setOnClickListener(v->show("Settings"));setHead.addView(all);content.addView(setHead);
  content.addView(listRow("⛨","Root Access","Manage permissions",null,"auto_su",true));
  content.addView(listRow("▤","Modules","Install / enable / disable","Modules",null,true));
  content.addView(listRow("◎","Superuser","Apps allowed","Superuser",null,true));
  content.addView(listRow("◐","Foxfire Theme","Dev made presets + Simple themes","Presets",null,true));
  content.addView(listRow("◉","Logs & crash reports","Crashes · errors · boot watchdog","Logs",null,true));
  content.addView(listRow("☁","Backup & Restore","Migration + settings","Backup",null,true));
  content.addView(listRow("ⓘ","About SleekGisk","v"+versionName()+" · "+PRESETS[preset()],"About",null,true));
  applySummary();loadSummary();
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
  content.addView(conflictsCard());
  LinearLayout mh=new LinearLayout(this);mh.setPadding(dp(20),dp(16),dp(20),dp(2));mh.addView(tv("Modules",17,TXT,true),new LinearLayout.LayoutParams(0,-2,1));
  TextView see=tv("See all",12,PINK,false);see.setClickable(true);see.setOnClickListener(v->show("Modules"));mh.addView(see);content.addView(mh);
  content.addView(listRow("▤","Modules","Install / enable / disable","Modules",null,true));
  content.addView(listRow("⛨","Root Access","Manage permissions",null,"auto_su",true));
  content.addView(listRow("◐","Dev made presets","Kyubi Shrine · tap to change","Presets",null,true));
  content.addView(listRow("☁","Backup & Restore","Migration + settings","Backup",null,true));
  content.addView(listRow("ⓘ","About SleekGisk","v"+versionName()+" · Kyubi Shrine","About",null,true));
  applySummary();loadSummary();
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
  content.addView(conflictsCard());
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
  applySummary();loadSummary();
 }
 void modules(){LinearLayout top=card();top.addView(tv("Modules",20,TXT,true));top.addView(tv("/data/adb/modules — changes apply after reboot.",13,MUT,false));top.addView(stepper(new String[]{"Pick ZIP","Verify","Install","Reboot"},0));top.addView(tv("Risk meter: Low = plain module · Medium = action.sh or WebUI · High = both, or pending removal.",12,MUT,false));top.addView(tv("🛡 Brick guard (always on): ZIP + scripts scanned · snapshot before every change · ONE mutation per boot · installs land DISABLED (quarantine) · remove only after a proven disabled boot · undo/cancel always allowed.",12,SUCCESS,false));
  String pend=p.getString("pending_change","");
  if(!pend.isEmpty()&&!bootId().equals(p.getString("pending_change_boot",""))){LinearLayout pc=card();pc.addView(tv("Did this boot come up clean?",17,TXT,true));pc.addView(tv("Last change applied by this reboot: "+pend+"\nIf everything works, confirm — that becomes the trusted state and unlocks the next single change. If something is broken, Disable that module / Restore snapshot below instead.",13,MUT,false));Button cf=gateP(btn("✓ Confirm clean boot",true));cf.setOnClickListener(v->doConfirmCleanBoot(pend,()->show("Modules")));pc.addView(cf);
  String suspect=p.getString("last_change_module","");if(validModuleId(suspect)){Button ds=gateD(btn("Something's broken \u2014 disable "+suspect,false),true);ds.setOnClickListener(v->disableSuspect(suspect,()->show("Modules")));pc.addView(ds);}
  pc.addView(tv("Bootloop recovery: Magisk auto-enters safe mode after 2 failed boots (all modules + Zygisk off), or hold Volume Down before the boot animation. SleekGisk cannot run if Android never boots \u2014 that part is Magisk's, and no manager can make arbitrary root code safe. Isolation + recovery is the guarantee, never magic.",12,MUT,false));content.addView(pc);}
  else if(mutationBlocked())top.addView(tv(mutationBlockWhy(),13,WARNING,false));
  Button inst=gateP(btn("Install module ZIP",true));inst.setOnClickListener(v->pickModuleZip());top.addView(inst);
  Button ref=btn("Refresh",false);ref.setOnClickListener(v->show("Modules"));top.addView(ref);content.addView(top);
  LinearLayout rescue=card();rescue.addView(tv("🛟 Rescue — if a module breaks boot",17,TXT,true));
  rescue.addView(tv("Magisk safe mode: hold Volume Down a few seconds before the boot animation, release when it appears. All modules + Zygisk turn OFF, phone boots clean. Magisk also auto-enters safe mode after 2 failed boots. Then disable the last module here and reboot. Never factory reset for a module — a module cannot brick hardware, and safe mode / disable flag always recovers it if Magisk itself starts.",13,MUT,false));
  Button disAll=gateD(btn("Disable ALL modules",false),true);disAll.setOnClickListener(v->confirmForce("Disable ALL modules?","Snapshot first, then every module gets a disable flag. Reboot after. Restore snapshot undoes this.",()->run(SNAPSHOT+"; n=0; for d in /data/adb/modules/*/; do [ -d \"$d\" ] && touch \"$d/disable\" && n=$((n+1)); done; echo __SLEEK_DISABLED_ALL__$n",x->{recordSafeChange("Disabled ALL modules (rescue)");logEvent("Disabled ALL modules (rescue)");toast(x.contains("__SLEEK_DISABLED_ALL__")?"All modules disabled — reboot":"Failed: "+x);show("Modules");})));rescue.addView(disAll);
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
     Runnable goToggle=()->confirmForce((dis?"Enable ":"Disable ")+id+"?",dis?"Snapshot first. This is THE one module change for this boot: enable, reboot, confirm clean boot before any other install/enable/remove.":"Snapshot first. Disabling is the safe direction and is never locked, but it still counts as this boot's change for anything risky after it. Takes effect after reboot.",()->run(SNAPSHOT+"; "+(dis?"rm -f '/data/adb/modules/"+id+"/disable'":"touch '/data/adb/modules/"+id+"/disable'")+"; ls '/data/adb/modules/"+id+"/disable' 2>/dev/null && echo __FLAG_ON__ || echo __FLAG_OFF__",x->{boolean ok=dis?x.contains("__FLAG_OFF__"):x.contains("__FLAG_ON__");if(ok&&dis)recordMutation("Enabled "+id,id);if(ok&&!dis){recordSafeChange("Disabled "+id);p.edit().putString("disabled_boot_"+id,bootId()).apply();}logEvent((dis?"Enabled ":"Disabled ")+id+" (after reboot)");toast(ok?"Done \u2014 reboot to apply":"Flag did not stick: "+x);show("Modules");}));
     if(dis)guardCheckThen(null,goToggle);else goToggle.run();});row.addView(tog);}
    if(pendRemove){Button undo=gate(btn("Undo remove",true),idOk,1);undo.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));undo.setOnClickListener(v->run("rm -f '/data/adb/modules/"+id+"/remove'; [ -f '/data/adb/modules/"+id+"/remove' ] || echo __UNDONE__",x->{boolean ok=x.contains("__UNDONE__");if(ok){if(p.getString("pending_change","").contains(id))clearMutation();recordSafeChange("Undid removal of "+id);}logEvent("Undid removal of "+id);toast(ok?"Removal undone ✓":"Undo did not stick");show("Modules");}));row.addView(undo);}
    else if(!staged){Button rem=gateD(btn("Remove",false),idOk);rem.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));rem.setOnClickListener(v->{
     if(!dis){new AlertDialog.Builder(this).setTitle("Disable first, prove a clean boot").setMessage(id+" is still enabled. SleekGisk never removes a live module: Disable it, reboot, confirm the phone is fine without it, THEN Remove. That way removal can never be the change that breaks boot.").setPositiveButton("OK",null).show();return;}
     if(bootId().equals(p.getString("disabled_boot_"+id,""))){new AlertDialog.Builder(this).setTitle("Reboot first").setMessage("You disabled "+id+" this boot, so it is still loaded right now. Reboot and confirm clean boot, then Remove.").setPositiveButton("OK",null).show();return;}
     guardCheckThen(null,()->run("cat '/data/adb/modules/"+id+"/uninstall.sh' 2>/dev/null; echo __SLEEK_UNINSTALL_EOF__",script->{java.util.List<String>danger=scriptDanger(script);
      if(!danger.isEmpty()){new AlertDialog.Builder(this).setTitle("🛑 Brick guard stopped this").setMessage("uninstall.sh for "+id+" would: "+String.join(", ",danger)+".\n\nRemove is blocked. Keep it disabled instead — disabled is fully off and safe.").setPositiveButton("OK",null).show();return;}
      confirmForce("Remove "+id+"?","Already disabled and proven off for a full boot. Snapshot first, then Magisk remove flag; uninstall.sh (scanned clean) runs next boot. Undoable here until you reboot.",()->run(SNAPSHOT+"; touch '/data/adb/modules/"+id+"/remove'; [ -f '/data/adb/modules/"+id+"/remove' ] && echo __MARKED__",x->{boolean ok=x.contains("__MARKED__");if(ok)recordMutation("Removed "+id,id);logEvent("Marked "+id+" for removal on reboot");toast(ok?"Marked — Undo remove works until reboot":"Remove flag did not stick");show("Modules");}));}));});row.addView(rem);}
    if(pendUpdate){Button cancelUp=gateD(btn(staged?"Cancel install":"Cancel update",false),idOk);cancelUp.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));cancelUp.setOnClickListener(v->confirm("Cancel staged "+(staged?"install":"update")+" of "+id+"?","Deletes /data/adb/modules_update/"+id+" before reboot. Installed version untouched.",()->run("rm -rf '/data/adb/modules_update/"+id+"'; [ -d '/data/adb/modules_update/"+id+"' ] || echo __CANCELLED__",x->{boolean ok=x.contains("__CANCELLED__");if(ok){if(p.getString("pending_change","").contains(id))clearMutation();recordSafeChange("Cancelled staged "+id);}logEvent("Cancelled staged update "+id);toast(ok?"Staged change cancelled ✓":"Cancel failed — still staged");show("Modules");})));row.addView(cancelUp);}if("yes".equals(m.get("action"))||block.contains("action=yes")){Button act=gate(btn("▶ Action",false),idOk);act.setOnClickListener(v->run("cat '/data/adb/modules/"+id+"/action.sh' 2>/dev/null; echo __SLEEK_ACTION_EOF__",script->{java.util.List<String>danger=scriptDanger(script);if(!danger.isEmpty()){new AlertDialog.Builder(this).setTitle("🛑 Brick guard stopped this").setMessage("action.sh for "+id+" would: "+String.join(", ",danger)+". Not running it.").setPositiveButton("OK",null).show();return;}confirmForce("Run action.sh for "+id+"?","Scanned clean. Runs module action script as root, output shown.",()->run("sh '/data/adb/modules/"+id+"/action.sh'",x->toast(x.length()>400?x.substring(0,400):x)));}));row.addView(act);}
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
 // ===== One-click Magisk migration wizard (v0.11) =====
 // Honest scope: the Magisk daemon + boot/init_boot patch STAY. Modules stay
 // in /data/adb/modules where the daemon reads them. What moves is
 // MANAGEMENT to SleekGisk. Uninstall step removes only the Magisk APP,
 // only after checks+backup+move+test pass. Reboot only via a user-started
 // visible countdown with Cancel. Abort/rollback at every step.
 TextView migCountTv;android.os.Handler migHandler=new android.os.Handler(android.os.Looper.getMainLooper());
 int migCountdown=-1;Runnable migTick;
 void cancelCountdown(String why){if(migCountdown>=0){appendLog("EVENT","migration reboot countdown cancelled: "+why);}
  migCountdown=-1;if(migTick!=null)migHandler.removeCallbacks(migTick);migTick=null;
  if(migCountTv!=null)migCountTv.setText("Countdown cancelled — no reboot. Start it again when ready.");}
 String migQueryCmd(){return "echo uid=$(id -u); echo magisk_v=$(magisk -v 2>/dev/null); "
  +"echo zygisk=$(magisk --sqlite \"SELECT value FROM settings WHERE key='zygisk';\" 2>/dev/null); "
  +"t=0;e=0;d=0; for m in /data/adb/modules/*/; do [ -d \"$m\" ] || continue; t=$((t+1)); if [ -f \"$m/disable\" ]; then d=$((d+1)); else e=$((e+1)); fi; done; "
  +"echo mod_total=$t; echo mod_enabled=$e; echo mod_disabled=$d; "
  +"s=0; for m in /data/adb/modules_update/*/; do [ -d \"$m\" ] && s=$((s+1)); done; echo mod_staged=$s; "
  +"echo su_allowed=$(magisk --sqlite \"SELECT count(*) FROM policies WHERE policy=1;\" 2>/dev/null); "
  +"echo settings_n=$(magisk --sqlite 'SELECT count(*) FROM settings;' 2>/dev/null); "
  +"echo denylist_n=$(magisk --denylist ls 2>/dev/null | wc -l); "
  +"echo sleek_allowed=$(magisk --sqlite \"SELECT policy FROM policies WHERE package_name='com.sleekmagisk.app';\" 2>/dev/null); "
  +"echo data_free_kb=$(df -P /data 2>/dev/null | tail -1 | awk '{print $4}'); "
  +"echo battery=$(dumpsys battery 2>/dev/null | sed -n 's/.*level: //p' | head -1); "
  +"echo boot_img=$(ls /sdcard/Download/*boot*.img /sdcard/Download/*init_boot*.img 2>/dev/null | head -1 | xargs -r basename); "
  +"echo module_ids=$(ls /data/adb/modules 2>/dev/null | tr '\\n' ',')";}
 static final String MIG_BACKUP="ts=$(date +%Y%m%d-%H%M%S); dir=/sdcard/Download/sleekgisk-backup/migration-$ts; mkdir -p \"$dir/module-props\" \"$dir/module-configs\" || { echo __SLEEK_MIG_BACKUP_FAIL__; exit 0; }; "
  +"cp /data/adb/magisk.db \"$dir/magisk.db\" 2>/dev/null; "
  +"magisk --sqlite 'SELECT * FROM policies;' > \"$dir/policies.txt\" 2>/dev/null; "
  +"magisk --sqlite 'SELECT * FROM settings;' > \"$dir/settings.txt\" 2>/dev/null; "
  +"magisk --denylist ls > \"$dir/denylist.txt\" 2>/dev/null; magisk --denylist status > \"$dir/denylist-status.txt\" 2>/dev/null; "
  +": > \"$dir/modules.txt\"; for d in /data/adb/modules/*/; do [ -d \"$d\" ] || continue; id=$(basename \"$d\"); st=enabled; [ -f \"$d/disable\" ] && st=disabled; [ -f \"$d/remove\" ] && st=remove; echo \"$id $st\" >> \"$dir/modules.txt\"; cp \"$d/module.prop\" \"$dir/module-props/$id.prop\" 2>/dev/null; mkdir -p \"$dir/module-configs/$id\"; for cf in \"$d\"*.json \"$d\"*.conf \"$d\"*.txt \"$d\"*.prop; do [ -f \"$cf\" ] && cp \"$cf\" \"$dir/module-configs/$id/\" 2>/dev/null; done; done; "
  +"ls /data/adb/post-fs-data.d /data/adb/service.d > \"$dir/general-scripts.txt\" 2>/dev/null; "
  +"{ echo slot=$(getprop ro.boot.slot_suffix); echo fingerprint=$(getprop ro.build.fingerprint); echo kernel=$(uname -r); echo magisk=$(magisk -v 2>/dev/null):$(magisk -V 2>/dev/null); echo zygisk=$(magisk --sqlite \"SELECT value FROM settings WHERE key='zygisk';\" 2>/dev/null); ls -l /sdcard/Download/*boot*.img /sdcard/Download/*init_boot*.img 2>/dev/null; sha256sum /sdcard/Download/*boot*.img /sdcard/Download/*init_boot*.img 2>/dev/null; } > \"$dir/boot-info.txt\"; "
  +"echo __SLEEK_MIG_BACKUP__$dir; echo backup_files=$(find \"$dir\" -type f 2>/dev/null | wc -l); echo backup_modules=$(wc -l < \"$dir/modules.txt\")";
 static final String MIG_MOVE="mkdir -p /data/adb/sleekgisk; { echo managed-by=SleekGisk; date; } > /data/adb/sleekgisk/managed-by.txt; "
  +"n=0; bad=0; for d in /data/adb/modules/*/; do [ -d \"$d\" ] || continue; if [ -f \"$d/module.prop\" ]; then n=$((n+1)); else bad=$((bad+1)); fi; done; "
  +"cp /data/adb/sleekgisk/module-states.txt /data/adb/sleekgisk/module-states.migration.txt 2>/dev/null; "
  +"echo __SLEEK_MIG_MOVED__$n; echo mig_bad=$bad";
 void migSetStatus(String txt){p.edit().putString("mig_status",txt).apply();}
 void migFail(String where,String txt){appendLog("EVENT","migration stopped at "+where);
  migSetStatus("✗ STOPPED at "+where+" — nothing further was changed.\n"+txt+"\nRollback: backup is in Download/sleekgisk-backup (if made). App-only problem = reinstall the official Magisk app. Modules/grants/images were never touched by the wizard.");
  show("Backup");}
 void migRunChecks(Runnable next){cancelCountdown("wizard restarted");run(migQueryCmd(),o->{Map<String,String>m=parseSummary(o);
  java.util.List<String[]>checks=migChecks(m,pkg("com.topjohnwu.magisk"),"1".equals(m.get("sleek_allowed")),mutState());
  StringBuilder b=new StringBuilder();for(String[] c:checks)b.append("pass".equals(c[0])?"✓ ":"warn".equals(c[0])?"⚠ ":"✗ ").append(c[1]).append(" — ").append(c[2]).append("\n");
  if(!migCanProceed(checks)){p.edit().putBoolean("mig_checks_pass",false).apply();migFail("checks",b.toString());return;}
  SharedPreferences.Editor e=p.edit().putBoolean("mig_checks_pass",true).putInt("mig_step",Math.max(1,p.getInt("mig_step",0)));
  for(String k:new String[]{"magisk_v","zygisk","mod_enabled","mod_disabled","su_allowed","denylist_n","settings_n"})e.putString("mig_base_"+k,m.getOrDefault(k,""));
  e.putString("mig_base_ids",m.getOrDefault("module_ids","")).apply();
  migSetStatus("Checks done — no ✗. ⚠ items are eyes-open warnings, not blockers.\n"+b);
  logEvent("Migration checks passed");if(next!=null)next.run();else show("Backup");});}
 void migBackup(Runnable next){if(!p.getBoolean("mig_checks_pass",false)){migFail("backup","Run checks first and fix every ✗.");return;}
  run(MIG_BACKUP,o->{String dir="";for(String l:o.split("\n"))if(l.startsWith("__SLEEK_MIG_BACKUP__"))dir=l.substring(20).trim();
   int files=num(parseSummary(o),"backup_files");
   if(dir.isEmpty()||o.contains("__SLEEK_MIG_BACKUP_FAIL__")||files<5){migFail("backup","Backup did not verify (files="+files+"). Free space / check root, then retry. Nothing was moved.\n"+o);return;}
   p.edit().putString("mig_backup_dir",dir).putInt("mig_step",Math.max(2,p.getInt("mig_step",0))).apply();
   migSetStatus("✓ Full backup saved + verified: "+dir+"\n"+files+" files: modules list+flags, module.prop + configs, Magisk settings, superuser grants, DenyList, magisk.db, boot image info (slot/fingerprint/hashes). Copy it off the phone if you can.");
   logEvent("Migration backup saved");if(next!=null)next.run();else show("Backup");});}
 void migMove(Runnable next){if(p.getString("mig_backup_dir","").isEmpty()){migFail("move","No verified backup yet — backup first.");return;}
  run(SNAPSHOT+"; "+MIG_MOVE,o->{boolean ok=o.contains("__SLEEK_SNAPSHOT__")&&o.contains("__SLEEK_MIG_MOVED__")&&o.contains("mig_bad=0");
   if(!ok){migFail("move","Move did not verify. Modules are untouched in /data/adb/modules; rollback = restore snapshot in Modules > Rescue.\n"+o);return;}
   p.edit().putInt("mig_step",Math.max(3,p.getInt("mig_step",0))).apply();
   migSetStatus("✓ Management moved to SleekGisk. Module files stayed in /data/adb/modules (where the Magisk daemon reads them — moving files out would break them); SleekGisk now manages flags/installs/rescue, snapshot saved, managed-by marker written.");
   logEvent("Migration move done");if(next!=null)next.run();else show("Backup");});}
 void migTest(Runnable next){run(migQueryCmd(),o->{Map<String,String>now=parseSummary(o);
  Map<String,String>base=new HashMap<>();
  for(String k:new String[]{"magisk_v","zygisk","mod_enabled","mod_disabled","su_allowed","denylist_n","settings_n"})base.put(k,p.getString("mig_base_"+k,""));
  java.util.List<String>baseIds=new ArrayList<>(),nowIds=new ArrayList<>();
  for(String x:p.getString("mig_base_ids","").split(","))if(!x.trim().isEmpty())baseIds.add(x.trim());
  for(String x:now.getOrDefault("module_ids","").split(","))if(!x.trim().isEmpty())nowIds.add(x.trim());
  java.util.List<String[]>rows=migTest(base,now,baseIds,nowIds);
  StringBuilder b=new StringBuilder();for(String[] r:rows)b.append("pass".equals(r[0])?"✓ ":"✗ ").append(r[1]).append(" — ").append(r[2]).append("\n");
  boolean pass=migTestPassed(rows);
  p.edit().putBoolean("mig_test_pass",pass).putInt("mig_step",pass?Math.max(4,p.getInt("mig_step",0)):p.getInt("mig_step",0)).apply();
  if(!pass){migFail("test",b.toString());return;}
  migSetStatus("✓ Test passed — every item verified under SleekGisk management:\n"+b+"Uninstall step is now unlocked. It removes ONLY the Magisk app.");
  logEvent("Migration test passed");if(next!=null)next.run();else show("Backup");});}
 void migAbort(boolean rollback){
  Runnable go=()->{cancelCountdown("migration abort");
   if(rollback)run(RESTORE_SNAPSHOT,o->{toast(o.contains("__SLEEK_RESTORED__")?"Snapshot restored — reboot":"No snapshot to restore");});
   SharedPreferences.Editor e=p.edit();for(String k:new ArrayList<>(p.getAll().keySet()))if(k.startsWith("mig_"))e.remove(k);
   e.apply();migSetStatus(rollback?"Rolled back: module flags restored from snapshot, wizard reset. Backup kept in Download/sleekgisk-backup. If you already uninstalled the Magisk app and want it back, reinstall its APK — root/modules/images were never removed."
    :"Aborted: wizard reset. Nothing was uninstalled; backup (if made) is kept in Download/sleekgisk-backup.");
   appendLog("EVENT","migration "+(rollback?"rolled back":"aborted"));show("Backup");};
  confirmForce(rollback?"Roll back migration?":"Abort migration?",
   rollback?"Restores module flags from the last snapshot and resets the wizard. Backup files are kept.":"Resets the wizard. Nothing is uninstalled or deleted.",()->go.run());}
 LinearLayout migrationCard(){LinearLayout c=card();c.addView(tv("Migrate Magisk → SleekGisk (one-click wizard)",19,TXT,true));
  int step=Math.max(0,Math.min(5,p.getInt("mig_step",0)));
  c.addView(stepper(new String[]{"Checks","Backup","Move","Test","Uninstall","Reboot"},step));
  c.addView(tv("What actually moves: MANAGEMENT. The Magisk daemon + boot/init_boot patch stay, modules stay in /data/adb/modules where the daemon reads them, grants/DenyList/Zygisk stay in Magisk's database. SleekGisk takes over managing them. The old Magisk APP is uninstalled last, only after the test passes — never root, never images, never \"Restore Images\".\nHonest limit: no migration is 100% guaranteed. Every step verifies, any ✗ stops the wizard, and the backup + snapshot are your way back.",13,MUT,false));
  String status=p.getString("mig_status","");if(!status.isEmpty()){TextView st=tv(status,13,TXT,false);st.setTextIsSelectable(true);c.addView(st);}
  Button one=gateP(btn("▶ One-click: checks → backup → move → test",true));
  one.setOnClickListener(v->confirmForce("Run one-click migration?","Runs checks, full backup, management move, then per-item test. Stops dead at any ✗. It does NOT uninstall the Magisk app and does NOT reboot — those stay your separate taps.",
   ()->migRunChecks(()->migBackup(()->migMove(()->migTest(null))))));c.addView(one);
  c.addView(tv("Or step by step:",14,TXT,true));
  Button b1=gate(btn("1 · Run checks (root / Magisk / Zygisk / modules / storage / boot image)",false));
  b1.setOnClickListener(v->migRunChecks(null));c.addView(b1);
  Button b2=gate(btn("2 · Full backup (modules+configs, settings, grants, DenyList, boot info)",false),p.getBoolean("mig_checks_pass",false));
  b2.setOnClickListener(v->migBackup(null));c.addView(b2);
  Button b3=gate(btn("3 · Move management to SleekGisk (snapshot first)",false),!p.getString("mig_backup_dir","").isEmpty());
  b3.setOnClickListener(v->confirmForce("Move management?","Snapshot first, then SleekGisk becomes the manager. Module files do not move.",()->migMove(null)));c.addView(b3);
  Button b4=gate(btn("4 · Test everything carried over (per-item pass/fail)",false),step>=3);
  b4.setOnClickListener(v->migTest(null));c.addView(b4);
  boolean testPass=p.getBoolean("mig_test_pass",false);boolean magiskApp=pkg("com.topjohnwu.magisk");
  c.addView(tv("5 · Uninstall old Magisk app — "+(testPass?"unlocked ✓":"locked until test passes 🔒"),15,TXT,true));
  c.addView(tv(magiskApp?"App-only: Android's own uninstall screen for the Magisk app. Root, modules, grants and boot images are NOT removed. Never use Magisk's internal Uninstall / Restore Images."
   :"No official Magisk app package found — nothing to uninstall (already gone, or hidden/renamed; SleekGisk removes nothing blind).",13,MUT,false));
  Button b5=gateD(btn(magiskApp?"5 · Uninstall Magisk app (app only)":"5 · Magisk app already absent — skip",false),testPass);
  b5.setOnClickListener(v->{if(!magiskApp){p.edit().putBoolean("mig_uninstalled",true).putInt("mig_step",5).apply();
     migSetStatus("✓ Uninstall step skipped: no Magisk app package present. Reboot countdown is ready when you are.");show("Backup");return;}
    confirmForce("Uninstall Magisk APP only?","Test passed. This opens Android's uninstall screen for the Magisk app only. Root/modules/images stay. SleekGisk is already allowed forever, so su keeps working.",
     ()->{try{startActivity(new Intent(Intent.ACTION_DELETE,Uri.parse("package:com.topjohnwu.magisk")));}
      catch(Exception e){toast("Could not open uninstall screen: "+e.getMessage());}});});c.addView(b5);
  Button b5v=btn("Check Magisk app is gone",false);
  b5v.setOnClickListener(v->{boolean gone=!pkg("com.topjohnwu.magisk");
   if(gone&&testPass)p.edit().putBoolean("mig_uninstalled",true).putInt("mig_step",5).apply();
   migSetStatus(gone?(testPass?"✓ Magisk app is gone. Root/modules/grants untouched. Reboot countdown is ready when you are."
     :"Magisk app is absent, but the test step has not passed — countdown stays locked until checks/backup/move/test pass.")
    :"Magisk app is still installed. Finish the system uninstall screen, then check again. Nothing else changed.");
   show("Backup");});c.addView(b5v);
  c.addView(tv("6 · Countdown reboot — only when YOU start it",15,TXT,true));
  migCountTv=tv(migCountdown>=0?"Rebooting in "+migCountdown+"…":"No countdown running. Reboot proves everything survives a fresh boot; skipping is fine too.",14,WARNING,true);
  c.addView(migCountTv);
  Button b6=gate(btn("6 · Start 10s reboot countdown",true),p.getBoolean("mig_uninstalled",false),1);
  b6.setOnClickListener(v->confirmForce("Start reboot countdown?","Visible 10-second countdown with a Cancel button. Leaving this screen or backgrounding the app cancels it. Nothing reboots until the countdown you started finishes.",
   ()->{migCountdown=10;appendLog("EVENT","migration reboot countdown started by user");
    migTick=new Runnable(){public void run(){if(migCountdown<0)return;
     if(migCountTv!=null)migCountTv.setText("Rebooting in "+migCountdown+"… tap Cancel to stop");
     int nxt=countdownNext(migCountdown,false);
     if(nxt<0){migCountdown=-1;appendLog("EVENT","migration countdown finished — rebooting");
      MainActivity.this.run("reboot",o->{});return;}
     migCountdown=nxt;migHandler.postDelayed(this,1000);}};
    migHandler.post(migTick);}));c.addView(b6);
  Button cancel=btn("Cancel countdown",false);cancel.setOnClickListener(v->cancelCountdown("user tapped Cancel"));c.addView(cancel);
  Button skip=gate(btn("Skip reboot — finish migration",false),testPass);
  skip.setOnClickListener(v->{cancelCountdown("finished without reboot");
   migSetStatus("✓ Migration finished without reboot. Confirm clean boot after your next reboot if SleekGisk asks. Backup: "+p.getString("mig_backup_dir","Download/sleekgisk-backup"));
   logEvent("Migration finished (no reboot)");show("Backup");});c.addView(skip);
  LinearLayout ab=new LinearLayout(this);
  Button abort=btn("Abort wizard",false);abort.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  abort.setOnClickListener(v->migAbort(false));ab.addView(abort);
  Button roll=gateD(btn("Rollback (restore snapshot)",false),true);
  LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,-2,1);rp.setMargins(dp(8),0,0,0);roll.setLayoutParams(rp);
  roll.setOnClickListener(v->migAbort(true));ab.addView(roll);c.addView(ab);
  return c;}

 LinearLayout parityCard(){LinearLayout c=card();c.addView(tv("Parity — Magisk + forks, honest",18,TXT,true));
  c.addView(tv("✓ Real here: modules install/enable/disable/remove/action, WebUI detect, root shell terminal, su popup+log, add/edit/remove policies, denylist status/count (migration), logs, reboot grid, device/root-method detect + compat grey, bundled repo catalog Chinese→English, 6 dev made presets (Ops Timeline default, Reactor, Bento Vault + legacy) + simple themes, Monet, fades, banners, animated backgrounds with speed/intensity/off, one-click migration wizard (checks/backup/move/test/app-only uninstall/countdown reboot), home conflicts & suggestions on every preset.\n✓ In SleekGisk fork (unflashed): daemon, boot/init_boot patch, upstream superuser/modules.\n✗ Not yet real: SuList (Delta), App Profile (KernelSU), KPM (APatch), OTA boot streaming, timed-grant UI, live repo fetch (companion no-INTERNET by design), full TTY/ANSI terminal (companion = 1-command shell), timed grants in companion (forever only here).\nBy design, never: root-hiding, DenyList/HMA configuring, integrity/keybox bypass.",13,MUT,false));return c;}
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
  run("magisk --sqlite 'SELECT uid,package_name,policy,until FROM policies;' 2>/dev/null; echo __SLEEK_DENYLIST__; magisk --denylist status 2>/dev/null; magisk --denylist ls 2>/dev/null | wc -l; echo __SLEEK_LOGSCHEMA__; magisk --sqlite \"SELECT sql FROM sqlite_master WHERE type='table' AND name='logs';\" 2>/dev/null; echo __SLEEK_LOGROWS__; magisk --sqlite 'SELECT * FROM logs ORDER BY time DESC LIMIT 30;' 2>/dev/null; echo __SLEEK_DONE__",
   o->{if(gen!=showGen)return;
    String polPart=o,logPart="";int si=o.indexOf("__SLEEK_LOGSCHEMA__");if(si>=0){polPart=o.substring(0,si);logPart=o.substring(si);}
    suPolicies=parsePolicies(polPart);
    int allowed=0,denied=0;for(String[] r:suPolicies){if("1".equals(r[2]))allowed++;else denied++;}
    chips.removeAllViews();
     chips.addView(chip("✓ "+allowed+" allowed",SUCCESS));
     String dl="";int di=o.indexOf("__SLEEK_DENYLIST__");if(di>=0){String[] dlLines=o.substring(di+18).trim().split("\n");if(dlLines.length>=2)dl=dlLines[0].trim()+" · "+dlLines[1].trim()+" listed";}
     if(!dl.isEmpty()){TextView sp2=tv("  ",12,MUT,false);chips.addView(sp2);chips.addView(chip("DenyList "+dl,MUT));}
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
  if(preset()!=P_MINIMAL){LinearLayout c=card();c.addView(tv(title,17,TXT,true));if(desc!=null&&!desc.isEmpty())c.addView(tv(desc,12,MUT,false));content.addView(c);return c;}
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
  LinearLayout all=settingCard("All screens","Every SleekGisk screen, whichever preset you use.");
  String[][] screens={{"Search","Jump to a screen"},{"Dev made presets","Ops Timeline · Reactor · Bento Vault + legacy"},{"Modules","Install / enable / disable"},{"Superuser","Apps allowed / denied"},{"Terminal","Root shell"},{"Module repos","Catalog + compatibility"},{"Logs & crash reports","Crashes · errors · boot watchdog"},{"Backup & Restore","Migration wizard + settings"},{"Device & root combos","Magisk / KernelSU / APatch compat"},{"About SleekGisk","Version + parity, honest"}};
  String[] dests={"Search","Presets","Modules","Superuser","Terminal","Repos","Logs","Backup","Device","About"};
  for(int i=0;i<screens.length;i++){final String d=dests[i];
   LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(10),0,dp(10));
   LinearLayout tx=new LinearLayout(this);tx.setOrientation(1);
   tx.addView(tv(screens[i][0],15,TXT,false));tx.addView(tv(screens[i][1],12,MUT,false));
   r.addView(tx,new LinearLayout.LayoutParams(0,-2,1));r.addView(tv("›",20,MUT,false));
   r.setClickable(true);r.setOnClickListener(v->show(d));all.addView(r);all.addView(hairline());}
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
   int[][] pc=presetSwatches();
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
  ap.addView(tv("Background animation (concept presets)",15,TXT,true));
  ap.addView(tv("Style, speed, intensity and off — applies live behind the whole screen. Banner above is for the legacy presets.",12,MUT,false));
  LinearLayout bgc=bgAnimControls("Settings");ap.addView(bgc);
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
  Button reset=btn("Reset settings to defaults",false);reset.setOnClickListener(v->confirm("Reset settings?","Theme/behavior return to Sleek defaults. Modules, Magisk policies and timeline are untouched.",()->{SharedPreferences.Editor e=p.edit();for(String k:new String[]{"dev_preset","theme","fade","banner","density","font_scale","large_text","display_mode","start_tab","module_sort","su_timeout","su_default","log_level","update_channel","bg_style","bg_speed","bg_intensity","bg_anim_on"})e.remove(k);e.apply();applyTheme();rebuildPreservingScroll("Settings");}));bk.addView(reset);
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
     boolean want=e.getName().equals("module.prop")||e.getName().endsWith(".sh")||e.getName().equals("system.prop")||e.getName().equals("sepolicy.rule");
     if(want&&!e.isDirectory()){try(InputStream pin=z.getInputStream(e)){ByteArrayOutputStream bos=new ByteArrayOutputStream();byte[]b2=new byte[4096];int n2;while((n2=pin.read(b2))>0&&bos.size()<262144)bos.write(b2,0,Math.min(n2,262144-bos.size()));String txt=bos.toString("UTF-8");if(e.getName().equals("module.prop"))propTxt=txt;else scriptTxt.put(e.getName(),txt);}}}}
   if(totalUncompressed>1024L*1024*1024){f.delete();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("🛡 Brick guard stopped this").setMessage("STOP: ZIP expands to over 1 GB — zip bomb / not a normal module.\n\nNothing was installed.").setPositiveButton("OK",null).show());return;}
   String verdict=moduleZipVerdict(names,propTxt);
   if(!verdict.startsWith("OK:")){f.delete();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("🛡 Brick guard stopped this").setMessage(verdict+"\n\nNothing was installed.").setPositiveButton("OK",null).show());return;}
   String mid=verdict.substring(3);Map<String,String>mp=parseProp(propTxt);
   java.util.List<String>danger=new ArrayList<>();
   for(Map.Entry<String,String> e:scriptTxt.entrySet()){java.util.List<String>d=e.getKey().equals("system.prop")?propDanger(e.getValue()):e.getKey().equals("sepolicy.rule")?sepolicyDanger(e.getValue()):scriptDanger(e.getValue());for(String x:d)danger.add(e.getKey()+": "+x);}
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
     String staged=execRoot("for d in /data/adb/modules_update/*/; do [ -d \"$d\" ] && echo staged:$(basename \"$d\"); done; for d in /data/adb/modules/*/; do [ -f \"$d/remove\" ] && echo remove:$(basename \"$d\"); done; echo __SLEEK_PROBE_OK__",30);
     java.util.List<String>bad=stagedConflicts(staged,mid);
     if(!staged.contains("__SLEEK_PROBE_OK__")||!bad.isEmpty()){f.delete();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("\uD83D\uDED1 Brick guard").setMessage((bad.isEmpty()?"Could not verify staged changes (root probe failed) \u2014 failing closed.":"Another module change is already waiting for reboot: "+String.join(", ",bad))+"\n\nReboot and confirm clean boot first. Nothing was installed.").setPositiveButton("OK",null).show());return;}
     if(mutationBlocked()){f.delete();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("\uD83D\uDED1 Brick guard").setMessage(mutationBlockWhy()+"\n\nNothing was installed.").setPositiveButton("OK",null).show());return;}
     String snap=execRoot(SNAPSHOT,30);
     if(!snap.contains("__SLEEK_SNAPSHOT__")){f.delete();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("\uD83D\uDED1 Brick guard").setMessage("Snapshot before install failed \u2014 refusing to install without a way back. Check root/storage. Nothing was installed.").setPositiveButton("OK",null).show());return;}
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
     if(ok){recordMutation("Quarantine-installed "+mid+" (disabled, not loaded)",mid);p.edit().putString("disabled_boot_"+mid,bootId()).apply();}
     runOnUiThread(()->{logEvent("Module install "+mid+(ok?" staged DISABLED (quarantine)":" FAILED, rolled back"));new AlertDialog.Builder(this).setTitle(ok?"✓ Staged DISABLED — reboot":"✗ Install failed — rolled back").setMessage((ok?"Reboot now. The module lands disabled and does NOT load. Confirm clean boot in Modules, then Enable it as the next single change. Cancel staged install is in Modules until you reboot.\n\n":"Nothing is staged; any partial copy was deleted. Full log:\n\n")+ (o.length()>3500?o.substring(o.length()-3500):o)).setPositiveButton("OK",(dd,ww)->show("Modules")).show();});
    }));
    b.show();});
   }catch(Exception e){runOnUiThread(()->toast("Install failed: "+e.getMessage()));}});}
 // ===== v0.9 concept presets: Ops Timeline (default) / Reactor / Bento Vault =====
 // Exact concept layout/colors/navigation; text adapted to real Magisk jobs.
 // Every number below comes from the summary root query or local prefs/log.
 TextView mono(String s,int sz,int col,boolean bold){TextView t=tv(s,sz,col,bold);t.setTypeface(Typeface.MONOSPACE);return t;}
 TextView sumTv(String key,String s,int sz,int col,boolean bold){TextView t=tv(s,sz,col,bold);sumViews.put(key,t);return t;}
 GradientDrawable roundBg(int color,int radius,int stroke){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));if(stroke!=0)g.setStroke(dp(1),stroke);return g;}
 GradientDrawable gradRound(int[] cols,int radius,int stroke){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,cols);g.setCornerRadius(dp(radius));if(stroke!=0)g.setStroke(dp(1),stroke);return g;}
 class IconView extends View{String kind;int col;IconView(String k,int c){super(MainActivity.this);kind=k;col=c;setContentDescription(k);}
  protected void onDraw(Canvas cv){float W=getWidth(),H=getHeight();if(W<=0)return;float u=Math.min(W,H)/24f;cv.translate((W-24*u)/2,(H-24*u)/2);cv.scale(u,u);
   Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);pt.setStyle(Paint.Style.STROKE);pt.setStrokeWidth(1.8f);pt.setStrokeCap(Paint.Cap.ROUND);pt.setStrokeJoin(Paint.Join.ROUND);pt.setColor(col);
   Paint fl=new Paint(Paint.ANTI_ALIAS_FLAG);fl.setColor(col);
   switch(kind){
    case "grid":for(int i=0;i<4;i++){float x=4+(i%2)*9,y=4+(i/2)*9;cv.drawRoundRect(x,y,x+7,y+7,2,2,pt);}break;
    case "layers":for(int i=0;i<3;i++){float y=5+i*6;Path q=new Path();q.moveTo(12,y);q.lineTo(21,y+4);q.lineTo(12,y+8);q.lineTo(3,y+4);q.close();cv.drawPath(q,pt);}break;
    case "shield":{Path q=new Path();q.moveTo(12,3);q.lineTo(19,5.5f);q.lineTo(19,11);q.quadTo(19,17,12,21);q.quadTo(5,17,5,11);q.lineTo(5,5.5f);q.close();cv.drawPath(q,pt);
     Path c=new Path();c.moveTo(9,11.5f);c.lineTo(11.2f,13.7f);c.lineTo(15,9.5f);cv.drawPath(c,pt);break;}
    case "terminal":cv.drawRoundRect(3,5,21,19,3,3,pt);{Path q=new Path();q.moveTo(7,9.5f);q.lineTo(10.5f,12);q.lineTo(7,14.5f);cv.drawPath(q,pt);cv.drawLine(12.5f,15.5f,17,15.5f,pt);}break;
    case "gear":cv.drawCircle(12,12,3.2f,pt);for(int i=0;i<8;i++){double a=i*Math.PI/4;cv.drawLine(12+(float)Math.cos(a)*5.5f,12+(float)Math.sin(a)*5.5f,12+(float)Math.cos(a)*8.5f,12+(float)Math.sin(a)*8.5f,pt);}break;
    case "home":{Path q=new Path();q.moveTo(4,11);q.lineTo(12,4);q.lineTo(20,11);cv.drawPath(q,pt);cv.drawRoundRect(6.5f,10,17.5f,20,1.5f,1.5f,pt);}break;
    case "bell":{Path q=new Path();q.moveTo(6,16);q.quadTo(6,7,12,5);q.quadTo(18,7,18,16);q.lineTo(20,19);q.lineTo(4,19);q.close();cv.drawPath(q,pt);cv.drawCircle(12,21,1.4f,fl);}break;
    case "search":cv.drawCircle(10.5f,10.5f,6,pt);cv.drawLine(15,15,20.5f,20.5f,pt);break;
    case "cube":{Path q=new Path();q.moveTo(12,3);q.lineTo(20,7.5f);q.lineTo(20,16.5f);q.lineTo(12,21);q.lineTo(4,16.5f);q.lineTo(4,7.5f);q.close();cv.drawPath(q,pt);
     cv.drawLine(4,7.5f,12,12,pt);cv.drawLine(20,7.5f,12,12,pt);cv.drawLine(12,12,12,21,pt);break;}
    case "doc":cv.drawRoundRect(6,3,18,21,2,2,pt);cv.drawLine(9,9,15,9,pt);cv.drawLine(9,13,15,13,pt);cv.drawLine(9,17,13,17,pt);break;
    case "chip":cv.drawRoundRect(7,7,17,17,2,2,pt);cv.drawRoundRect(10,10,14,14,1,1,pt);
     for(int i=0;i<3;i++){float o=9+i*3;cv.drawLine(o,3,o,7,pt);cv.drawLine(o,17,o,21,pt);cv.drawLine(3,o,7,o,pt);cv.drawLine(17,o,21,o,pt);}break;
    case "bolt":{Path q=new Path();q.moveTo(13,2);q.lineTo(5,13);q.lineTo(11,13);q.lineTo(9,22);q.lineTo(19,10);q.lineTo(13,10);q.close();cv.drawPath(q,fl);break;}
    case "plus":cv.drawCircle(12,12,9,pt);cv.drawLine(12,8,12,16,pt);cv.drawLine(8,12,16,12,pt);break;
    case "upload":{Path q=new Path();q.moveTo(12,15);q.lineTo(12,4);q.moveTo(7,8.5f);q.lineTo(12,3.5f);q.lineTo(17,8.5f);cv.drawPath(q,pt);
     Path t=new Path();t.moveTo(4,15);t.lineTo(4,20);t.lineTo(20,20);t.lineTo(20,15);cv.drawPath(t,pt);break;}
    case "check":cv.drawCircle(12,12,9,pt);{Path q=new Path();q.moveTo(8,12.5f);q.lineTo(11,15.5f);q.lineTo(16,9);cv.drawPath(q,pt);}break;
    default:cv.drawCircle(12,12,8,pt);}}}
 class SLogoView extends View{int c1,c2;SLogoView(int a,int b){super(MainActivity.this);c1=a;c2=b;setContentDescription("SleekGisk");}
  protected void onDraw(Canvas cv){float W=getWidth(),H=getHeight();if(W<=0)return;
   Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);pt.setStyle(Paint.Style.STROKE);pt.setStrokeWidth(W*0.11f);pt.setStrokeCap(Paint.Cap.ROUND);
   pt.setShader(new LinearGradient(0,0,W,H,new int[]{c1,c2},null,Shader.TileMode.CLAMP));
   Path q=new Path();q.moveTo(W*0.78f,H*0.22f);q.quadTo(W*0.62f,H*0.06f,W*0.42f,H*0.12f);q.quadTo(W*0.18f,H*0.20f,W*0.24f,H*0.38f);
   q.quadTo(W*0.30f,H*0.52f,W*0.58f,H*0.54f);q.quadTo(W*0.84f,H*0.56f,W*0.78f,H*0.76f);q.quadTo(W*0.72f,H*0.94f,W*0.42f,H*0.92f);q.quadTo(W*0.24f,H*0.90f,W*0.18f,H*0.78f);
   cv.drawPath(q,pt);}}
 class BgView extends View{float phase=0;BgView(Context c){super(c);}
  protected void onDraw(Canvas cv){int W=getWidth(),H=getHeight();if(W<=0||H<=0)return;cv.drawColor(BG);
   int style=bgStyle();float inten=bgIntensity();if(style==5||inten<=0)return;
   if(style==1){Paint ln=new Paint();ln.setColor(alpha(0xFFB9F73C,(int)(16*inten)));ln.setStrokeWidth(1);
    for(int y=0;y<H;y+=dp(4))cv.drawLine(0,y,W,y,ln);
    float by=((phase*1.15f)%1.15f-0.08f)*H;Paint band=new Paint();
    band.setShader(new LinearGradient(0,by-dp(70),0,by+dp(70),new int[]{0,alpha(0xFFB9F73C,(int)(38*inten)),0},null,Shader.TileMode.CLAMP));
    cv.drawRect(0,0,W,H,band);}
   else if(style==2){Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);pt.setStyle(Paint.Style.STROKE);
    float cx=W*0.5f,cy=H*0.42f;
    for(int i=0;i<7;i++){float r=dp(90+i*34);pt.setStrokeWidth(i%2==0?1.6f:1f);
     pt.setColor(alpha(i%2==0?0xFFFF4FD8:0xFF8B5CF6,(int)((34-i*3)*inten)));
     cv.save();cv.rotate(phase*360*(i%2==0?1:-1)+i*24,cx,cy);
     cv.drawArc(cx-r,cy-r,cx+r,cy+r,i*40,250,false,pt);cv.restore();}
    Paint dot=new Paint(Paint.ANTI_ALIAS_FLAG);
    for(int i=0;i<36;i++){float px=(i*97)%W,py=(i*61)%H;float tw=0.4f+0.6f*(float)Math.abs(Math.sin((phase+i*0.17)*6.283));
     dot.setColor(alpha(i%3==0?0xFFFF4FD8:0xFFB9A8FF,(int)(90*inten*tw)));cv.drawCircle(px,py,i%5==0?dp(2):dp(1),dot);}}
   else if(style==3){int[] cols={0xFF8B5CF6,0xFF22D3EE,0xFFFF4FD8};
    for(int i=0;i<3;i++){float cx=W*(0.15f+0.35f*i)+(float)Math.sin((phase+i*0.33)*6.283)*dp(30);
     float cy=H*(0.82f-0.1f*i)+(float)Math.cos((phase+i*0.27)*6.283)*dp(20);
     Paint orb=new Paint(Paint.ANTI_ALIAS_FLAG);
     orb.setShader(new RadialGradient(cx,cy,dp(190),new int[]{alpha(cols[i],(int)(64*inten)),0},null,Shader.TileMode.CLAMP));
     cv.drawRect(0,0,W,H,orb);}}
   else if(style==4){Paint ln=new Paint();ln.setColor(alpha(ACC,(int)(30*inten)));ln.setStrokeWidth(1);
    for(int x=0;x<W;x+=dp(26))cv.drawLine(x,0,x,H,ln);for(int y=0;y<H;y+=dp(26))cv.drawLine(0,y,W,y,ln);
    float sx=((phase*1.2f)%1.2f-0.1f)*W;Paint scan=new Paint();
    scan.setShader(new LinearGradient(sx-dp(50),0,sx+dp(50),0,new int[]{0,alpha(ACC,(int)(52*inten)),0},null,Shader.TileMode.CLAMP));
    cv.drawRect(0,0,W,H,scan);}}}
 class RingView extends View{float phase=0;RingView(Context c){super(c);setContentDescription("Reactor ring");}
  protected void onDraw(Canvas cv){float W=getWidth(),H=getHeight();if(W<=0)return;float cx=W/2,cy=H/2,R=Math.min(W,H)*0.46f;
   float inten=Math.max(0.05f,bgIntensity());
   Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);pt.setStyle(Paint.Style.STROKE);pt.setStrokeCap(Paint.Cap.ROUND);
   for(int i=0;i<16;i++){float r=R*(0.62f+0.026f*i);pt.setStrokeWidth(i%4==0?2.4f:1.2f);
    int col=i%3==0?0xFFFF4FD8:i%3==1?0xFF8B5CF6:0xFF6D5DF6;
    pt.setColor(alpha(col,(int)((150-i*6)*inten)));
    cv.save();cv.rotate(phase*360*(i%2==0?1:-0.6f)+i*17,cx,cy);
    cv.drawArc(cx-r,cy-r,cx+r,cy+r,i*23,300-(i%5)*36,false,pt);cv.restore();}
   for(int k=0;k<2;k++){cv.save();cv.translate(cx,cy);cv.rotate(-18+k*36);cv.scale(1f,0.42f);
    pt.setStrokeWidth(1.4f);pt.setColor(alpha(k==0?0xFFFF4FD8:0xFF22D3EE,(int)(110*inten)));
    float rr=R*(1.02f+k*0.1f);cv.drawCircle(0,0,rr,pt);
    Paint dot=new Paint(Paint.ANTI_ALIAS_FLAG);dot.setColor(alpha(0xFFFF7AC6,(int)(220*inten)));
    double a=(phase+k*0.5)*6.283;cv.drawCircle((float)Math.cos(a)*rr,(float)Math.sin(a)*rr,dp(3),dot);cv.restore();}
   Paint dot=new Paint(Paint.ANTI_ALIAS_FLAG);
   for(int i=0;i<44;i++){double a=i*2.399+phase*6.283;float r=R*(0.7f+((i*37)%40)/100f);
    dot.setColor(alpha(i%3==0?0xFFFF4FD8:0xFFB9A8FF,(int)(140*inten)));
    cv.drawCircle(cx+(float)Math.cos(a)*r,cy+(float)Math.sin(a)*r*0.94f,i%6==0?dp(2):dp(1),dot);}}}
 class SparkView extends View{int col;int seed;boolean dots;SparkView(int c,int s,boolean d){super(MainActivity.this);col=c;seed=s;dots=d;}
  protected void onDraw(Canvas cv){float W=getWidth(),H=getHeight();if(W<=0)return;
   Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);pt.setStyle(Paint.Style.STROKE);pt.setStrokeWidth(dp(2));pt.setStrokeCap(Paint.Cap.ROUND);pt.setColor(alpha(col,0xCC));
   Path q=new Path();int n=14;
   for(int i=0;i<n;i++){float x=W*i/(n-1);float y=H*(0.55f+0.34f*(float)Math.sin(i*1.35+seed)+0.12f*(float)Math.sin(i*3.1+seed*2));
    if(i==0)q.moveTo(x,y);else q.lineTo(x,y);
    if(dots){Paint d=new Paint(Paint.ANTI_ALIAS_FLAG);d.setColor(col);cv.drawCircle(x,y,dp(2),d);}}
   cv.drawPath(q,pt);}}
 View avatarView(int size){FrameLayout f=new FrameLayout(this);
  ImageView im=assetImg("kitsune-logo.png");im.setPadding(dp(4),dp(4),dp(4),dp(4));
  GradientDrawable ring=new GradientDrawable();ring.setShape(GradientDrawable.OVAL);
  ring.setColors(new int[]{0xFFFF4FD8,0xFF7C3AED});ring.setGradientType(GradientDrawable.LINEAR_GRADIENT);
  f.setBackground(ring);f.addView(im,new FrameLayout.LayoutParams(-1,-1));
  f.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));
  f.setContentDescription("About SleekGisk");f.setClickable(true);f.setOnClickListener(v->show("About"));return f;}
 View bellView(){FrameLayout f=new FrameLayout(this);f.setLayoutParams(new LinearLayout.LayoutParams(dp(40),dp(40)));
  IconView ic=new IconView("bell",TXT);f.addView(ic,new FrameLayout.LayoutParams(dp(26),dp(26),Gravity.CENTER));
  if(!p.getString("boot_watchdog","").isEmpty()||!p.getString("pending_change","").isEmpty()){
   View dot=new View(this);GradientDrawable d=new GradientDrawable();d.setShape(GradientDrawable.OVAL);d.setColor(preset()==P_OPS?0xFFB9F73C:0xFFFF4FD8);
   dot.setBackground(d);f.addView(dot,new FrameLayout.LayoutParams(dp(9),dp(9),Gravity.TOP|Gravity.END));}
  f.setContentDescription("Logs and alerts");f.setClickable(true);f.setOnClickListener(v->show("Logs"));return f;}
 FrameLayout navItem(String kind,String dest,String desc,int size){FrameLayout f=new FrameLayout(this);
  IconView ic=new IconView(kind,MUT);ic.setContentDescription(desc);
  f.addView(ic,new FrameLayout.LayoutParams(dp(size),dp(size),Gravity.CENTER));
  f.setContentDescription(desc);f.setClickable(true);f.setOnClickListener(v->show(dest));
  navBtns.add(f);navDests.add(dest);return f;}
 void refreshNav(){for(int i=0;i<navBtns.size();i++){View f=navBtns.get(i);String dest=navDests.get(i);
   boolean sel=dest.equals(tab);IconView ic=null;
   if(f instanceof FrameLayout&&((FrameLayout)f).getChildCount()>0&&((FrameLayout)f).getChildAt(0) instanceof IconView)ic=(IconView)((FrameLayout)f).getChildAt(0);
   if(preset()==P_OPS){f.setBackground(sel?roundBg(0xFFB9F73C,14,0):null);if(ic!=null){ic.col=sel?0xFF0A1400:0xFFD7DEE3;ic.invalidate();}}
   else if(preset()==P_REACTOR){f.setBackground(sel?gradRound(new int[]{0xFFFF4FD8,0xFF7C3AED},18,0):null);if(ic!=null){ic.col=sel?Color.WHITE:MUT;ic.invalidate();}}}}
 void buildConcept(){FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(BG);
  bgView=new BgView(this);frame.addView(bgView,new FrameLayout.LayoutParams(-1,-1));
  root=new LinearLayout(this);
  scrollView=new ScrollView(this);content=new LinearLayout(this);content.setOrientation(1);
  content.setPadding(0,dp(4),0,dp(24));scrollView.addView(content);
  if(preset()==P_OPS){root.setOrientation(0);
   LinearLayout rail=new LinearLayout(this);rail.setOrientation(1);rail.setGravity(Gravity.CENTER_HORIZONTAL);
   rail.setPadding(dp(8),dp(16),dp(8),dp(14));rail.setBackgroundColor(0x66000000);
   SLogoView logo=new SLogoView(0xFFB9F73C,0xFF7ED957);rail.addView(logo,new LinearLayout.LayoutParams(dp(38),dp(38)));
   String[][] items={{"grid","Home","Overview"},{"layers","Modules","Modules"},{"shield","Superuser","Superuser"},{"terminal","Terminal","Terminal"},{"gear","Settings","Settings"}};
   for(String[] it:items){FrameLayout n=navItem(it[0],it[1],it[2],26);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(50),dp(50));lp.setMargins(0,dp(10),0,0);rail.addView(n,lp);}
   View spacer=new View(this);rail.addView(spacer,new LinearLayout.LayoutParams(-1,0,1));
   FrameLayout cust=navItem("gear","Presets","Customize",24);rail.addView(cust,new LinearLayout.LayoutParams(dp(50),dp(50)));
   View av=avatarView(42);LinearLayout.LayoutParams alp=new LinearLayout.LayoutParams(dp(42),dp(42));alp.setMargins(0,dp(10),0,0);rail.addView(av,alp);
   root.addView(rail,new LinearLayout.LayoutParams(dp(66),-1));
   View div=new View(this);div.setBackgroundColor(0xFF1C262C);root.addView(div,new LinearLayout.LayoutParams(dp(1),-1));
   root.addView(scrollView,new LinearLayout.LayoutParams(0,-1,1));
  }else{root.setOrientation(1);
   LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(dp(20),dp(16),dp(20),dp(6));
   top.addView(new SLogoView(0xFFFF4FD8,0xFF7C3AED),new LinearLayout.LayoutParams(dp(36),dp(36)));
   TextView ttl=tv("SleekGisk",19,TXT,true);ttl.setPadding(dp(10),0,0,0);top.addView(ttl,new LinearLayout.LayoutParams(0,-2,1));
   if(preset()==P_REACTOR)top.addView(bellView());
   else{FrameLayout sf=new FrameLayout(this);sf.setLayoutParams(new LinearLayout.LayoutParams(dp(40),dp(40)));
    sf.addView(new IconView("search",TXT),new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.CENTER));
    sf.setContentDescription("Search SleekGisk");sf.setClickable(true);sf.setOnClickListener(v->show("Search"));top.addView(sf);}
   top.addView(avatarView(40));root.addView(top);
   root.addView(scrollView,new LinearLayout.LayoutParams(-1,0,1));
   if(preset()==P_REACTOR){LinearLayout dock=new LinearLayout(this);dock.setGravity(Gravity.CENTER_VERTICAL);
    dock.setPadding(dp(8),dp(6),dp(8),dp(6));dock.setBackground(roundBg(0xE614102A,26,alpha(ACC,0x55)));
    String[][] items={{"home","Home","Home"},{"grid","Modules","Modules"},{"shield","Superuser","Superuser"},{"terminal","Terminal","Terminal"},{"gear","Settings","Settings"}};
    for(String[] it:items){FrameLayout n=navItem(it[0],it[1],it[2],26);dock.addView(n,new LinearLayout.LayoutParams(0,dp(54),1));}
    LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(-1,-2);dl.setMargins(dp(16),dp(4),dp(16),dp(14));root.addView(dock,dl);}}
  frame.addView(root,new FrameLayout.LayoutParams(-1,-1));
  nav=null;setContentView(frame);refreshNav();startFade();}
 LinearLayout bentoSegmented(String selected){LinearLayout seg=new LinearLayout(this);
  seg.setPadding(dp(4),dp(4),dp(4),dp(4));seg.setBackground(roundBg(0xFF12182A,999,alpha(MUT,0x33)));
  for(String name:new String[]{"Home","Modules","Settings"}){boolean on=name.equals(selected);
   TextView t=tv(name,14,on?0xFF0B0E18:TXT,on);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(9),0,dp(9));
   if(on)t.setBackground(roundBg(0xFFFFFFFF,999,0));
   t.setClickable(true);t.setOnClickListener(v->show(name));
   seg.addView(t,new LinearLayout.LayoutParams(0,-2,1));}
  LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);wrap.setPadding(dp(18),dp(8),dp(18),dp(4));wrap.addView(seg);return wrap;}
 void pickModuleZip(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");
  i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/zip","application/octet-stream"});
  i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,42);}
 // --- Real summary data: one root query, parsed key=value ---
 static java.util.Map<String,String> parseSummary(String o){java.util.Map<String,String>m=new HashMap<>();
  if(o==null)return m;for(String line:o.split("\n")){int e=line.indexOf('=');
   if(e>0)m.put(line.substring(0,e).trim(),line.substring(e+1).trim());}return m;}
 static String fmtUptime(long ms){long min=ms/60000;long d=min/1440,h=(min%1440)/60,m=min%60;
  return d>0?d+"d "+h+"h":h>0?h+"h "+m+"m":m+"m";}
 String bootClock(){long boot=System.currentTimeMillis()-SystemClock.elapsedRealtime();
  return new java.text.SimpleDateFormat("HH:mm:ss",java.util.Locale.US).format(new java.util.Date(boot));}
 String nowClock(){return new java.text.SimpleDateFormat("HH:mm:ss",java.util.Locale.US).format(new java.util.Date());}
 int logLinesToday(){try{String today=new java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.US).format(new java.util.Date());
   String t=new String(java.nio.file.Files.readAllBytes(logFile().toPath()),"UTF-8");int n=0;
   for(String l:t.split("\n"))if(l.startsWith(today))n++;return n;}catch(Exception e){return 0;}}
 static String sizeLabel(long kb){if(kb<1024)return kb+" KB";if(kb<1024*1024)return Math.round(kb/1024f)+" MB";
  return String.format(java.util.Locale.US,"%.1f GB",kb/1048576f);}
 void loadSummary(){if(summaryCache!=null&&System.currentTimeMillis()-summaryAt<30000){applySummary();return;}
  if(!p.getBoolean("auto_su",true)&&!Boolean.TRUE.equals(rootGranted)){applySummary();return;}
  final int gen=showGen;
  run("echo uid=$(id -u); echo magisk_v=$(magisk -v 2>/dev/null); echo magisk_V=$(magisk -V 2>/dev/null); "
   +"echo zygisk=$(magisk --sqlite \"SELECT value FROM settings WHERE key='zygisk';\" 2>/dev/null); "
   +"t=0;e=0;d=0;r=0;z=0;bad=; for m in /data/adb/modules/*/; do [ -d \"$m\" ] || continue; t=$((t+1)); if [ -f \"$m/disable\" ]; then d=$((d+1)); else e=$((e+1)); [ -d \"$m/zygisk\" ] && z=$((z+1)); fi; [ -f \"$m/remove\" ] && r=$((r+1)); pid=$(sed -n 's/^id=//p' \"$m/module.prop\" 2>/dev/null | head -1); [ \"$pid\" = \"$(basename \"$m\")\" ] || bad=\"$bad$(basename \"$m\"),\"; done; "
   +"echo mod_total=$t; echo mod_enabled=$e; echo mod_disabled=$d; echo mod_remove=$r; echo zygisk_mods=$z; echo bad_ids=$bad; "
   +"echo dup_ids=$(for m in /data/adb/modules/*/; do [ -f \"$m/module.prop\" ] && sed -n 's/^id=//p' \"$m/module.prop\" | head -1; done | sort | uniq -d | tr '\\n' ','); "
   +"s=0; for m in /data/adb/modules_update/*/; do [ -d \"$m\" ] && s=$((s+1)); done; echo mod_staged=$s; "
   +"echo su_allowed=$(magisk --sqlite \"SELECT count(*) FROM policies WHERE policy=1;\" 2>/dev/null); "
   +"echo su_pkgs=$(magisk --sqlite \"SELECT package_name FROM policies WHERE policy=1 LIMIT 3;\" 2>/dev/null | tr '\\n' ','); "
   +"echo denylist=$(magisk --denylist status 2>/dev/null); echo denylist_n=$(magisk --denylist ls 2>/dev/null | wc -l); "
   +"echo selinux=$(getenforce 2>/dev/null); echo kernel=$(uname -r); "
   +"echo mod_kb=$(du -sk /data/adb/modules 2>/dev/null | cut -f1); "
   +"echo data_pct=$(df -P /data 2>/dev/null | tail -1 | awk '{print $5}' | tr -d %); "
   +"echo data_free_kb=$(df -P /data 2>/dev/null | tail -1 | awk '{print $4}'); "
   +"echo settings_n=$(magisk --sqlite 'SELECT count(*) FROM settings;' 2>/dev/null); "
   +"echo sleek_allowed=$(magisk --sqlite \"SELECT policy FROM policies WHERE package_name='com.sleekmagisk.app';\" 2>/dev/null); "
   +"echo battery=$(dumpsys battery 2>/dev/null | sed -n 's/.*level: //p' | head -1); "
   +"echo boot_img=$(ls /sdcard/Download/*boot*.img /sdcard/Download/*init_boot*.img 2>/dev/null | head -1 | xargs -r basename); "
   +"echo slot=$(getprop ro.boot.slot_suffix); echo fingerprint=$(getprop ro.build.fingerprint)",
   o->{java.util.Map<String,String>m=parseSummary(o);
    if("0".equals(m.get("uid"))){summaryCache=m;summaryAt=System.currentTimeMillis();setRootState(true,"Root: granted ✓");}
    else if(m.containsKey("uid"))setRootState(false,"Root: not granted / not detected");
    if(gen==showGen)applySummary();});}
 String sum(String k){return summaryCache==null?"":summaryCache.getOrDefault(k,"");}
 boolean sumKnown(){return summaryCache!=null&&"0".equals(sum("uid"));}
 void setSum(String key,String text){TextView t=sumViews.get(key);if(t!=null)t.setText(text);}
 void applySummary(){boolean known=sumKnown();
  String mv=sum("magisk_v"),mV=sum("magisk_V");
  setSum("detMagisk",known&&!mv.isEmpty()?mv+(mV.isEmpty()?"":" ("+mV+")"):"—");
  setSum("reactorMagisk",known&&!mv.isEmpty()?"Magisk "+mv+" • Zygisk":"Magisk — • grant root in Magisk");
  String zy=sum("zygisk");
  setSum("detZygisk","1".equals(zy)?"● Enabled":"0".equals(zy)?"○ Disabled":"—");
  TextView dz=sumViews.get("detZygisk");if(dz!=null)dz.setTextColor("1".equals(zy)?0xFFB9F73C:MUT);
  setSum("rZygisk","1".equals(zy)?"On  ●":"0".equals(zy)?"Off":"—");
  setSum("bZygiskLabel","1".equals(zy)?"Enabled":"0".equals(zy)?"Disabled":"Unknown — grant root");
  if(zygiskSwitch!=null){zygiskUpdating=true;zygiskSwitch.setChecked("1".equals(zy));
   zygiskSwitch.setEnabled("1".equals(zy)||"0".equals(zy));zygiskSwitch.setAlpha(zygiskSwitch.isEnabled()?1f:0.45f);zygiskUpdating=false;}
  String tot=sum("mod_total"),en=sum("mod_enabled"),dis=sum("mod_disabled"),stg=sum("mod_staged");
  setSum("detModules",known?en+" active":"—");
  setSum("rModulesChip",known?tot+" Modules":"— Modules");
  setSum("rowModSub",known?en+" active • "+dis+" disabled"+("0".equals(stg)?"":" • "+stg+" staged"):"Grant root to count modules");
  setSum("rowModCount",known?tot:"—");
  setSum("bModCount",known?en:"—");
  setSum("bModSub",!known?"Grant root to count  ›":!"0".equals(stg)?stg+" staged for reboot  ›"
   :!"0".equals(dis)?dis+" disabled  ›":"All enabled  ›");
  String su=sum("su_allowed");
  setSum("rowSuSub",known&&!su.isEmpty()?su+" apps granted":"Grant root to count grants");
  setSum("bSuCount",known&&!su.isEmpty()?su:"—");
  if(suIconsRow!=null){suIconsRow.removeAllViews();
   String pkgs=sum("su_pkgs");int shown=0;
   if(known&&!pkgs.isEmpty())for(String pkg:pkgs.split(",")){if(pkg.trim().isEmpty()||shown>=3)continue;shown++;
    ImageView iv=new ImageView(this);try{iv.setImageDrawable(getPackageManager().getApplicationIcon(pkg.trim()));}
    catch(Exception e){iv.setImageResource(android.R.drawable.sym_def_app_icon);}
    GradientDrawable ring=new GradientDrawable();ring.setShape(GradientDrawable.OVAL);ring.setStroke(dp(2),0xFF22D3EE);iv.setBackground(ring);iv.setPadding(dp(3),dp(3),dp(3),dp(3));
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(34),dp(34));if(shown>1)lp.setMargins(-dp(8),0,0,0);suIconsRow.addView(iv,lp);}
   if(shown==0)suIconsRow.addView(tv(known?"No grants yet":"—",12,MUT,false));}
  int lines=logLinesToday();
  setSum("rowLogSub",lines+" lines • today");
  setSum("bLogSub",lines+" lines • today");
  String up=fmtUptime(SystemClock.elapsedRealtime());
  setSum("opsUptime","Uptime "+up);
  String pend=p.getString("pending_change","");boolean confirmNeeded=!pend.isEmpty()&&!bootId().equals(p.getString("pending_change_boot",""));
  setSum("bBootTitle",confirmNeeded?"Confirm boot":"Boot OK");
  setSum("bBootSub",confirmNeeded?"Tap to confirm in Modules":"Up "+up);
  setSum("detKernel",known&&!sum("kernel").isEmpty()?sum("kernel"):System.getProperty("os.version","—"));
  setSum("detSelinux",known&&!sum("selinux").isEmpty()?sum("selinux"):"—");
  TextView dse=sumViews.get("detSelinux");if(dse!=null)dse.setTextColor("Permissive".equals(sum("selinux"))?WARNING:0xFF22D3EE);
  long kb=0;try{kb=Long.parseLong(sum("mod_kb"));}catch(Exception ignored){}
  setSum("bStorage",known?sizeLabel(kb)+" / modules":"— / modules");
  int pct=-1;try{pct=Integer.parseInt(sum("data_pct"));}catch(Exception ignored){}
  setSum("bStoragePct",pct>=0?pct+"% used":"—");
  if(storageBarFill!=null&&pct>=0){final int fp=Math.max(0,Math.min(100,pct));
   storageBarFill.post(()->{View parent=(View)storageBarFill.getParent();
    if(parent!=null&&parent.getWidth()>0){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(parent.getWidth()*fp/100,-1);storageBarFill.setLayoutParams(lp);}});}
  // Ops timeline: real boot / module / crash state, never invented errors
  if(confirmNeeded){setSum("t1Title","Change applied — confirm boot");setSum("t1Sub",pend);}
  else if(mutationBlocked()){setSum("t1Title","Change staged");setSum("t1Sub",(pend.isEmpty()?"One change this boot":pend)+" • reboot to apply");}
  else{setSum("t1Title","Boot clean");setSum("t1Sub","No pending changes • brick guard on");}
  setSum("t1Time",bootClock());
  setSum("t2Title",known?"Modules loaded":"Modules unknown");
  setSum("t2Sub",known?tot+" modules • "+dis+" disabled":"Grant root to read /data/adb/modules");
  setSum("t2Time",nowClock());
  String lc=p.getString("last_crash","");
  setSum("t3Title",lc.isEmpty()?"No crashes":"Crash recorded");
  setSum("t3Sub",lc.isEmpty()?"None recorded by SleekGisk":"See Logs for the report");
  setSum("t3Time",nowClock());
  refreshConflictsCard();}
 void refreshStatusTexts(){boolean ok=Boolean.TRUE.equals(rootGranted),no=Boolean.FALSE.equals(rootGranted);
  boolean attention=!lastConflicts.isEmpty()
   ||!p.getString("boot_watchdog","").isEmpty()
   ||(!p.getString("pending_change","").isEmpty()&&!bootId().equals(p.getString("pending_change_boot","")));
  TextView clear=sumViews.get("opsClear");
  if(clear!=null){clear.setText(ok?(attention?"▲  ACTION NEEDED":"●  ALL CLEAR"):no?"✗  ROOT NOT GRANTED":"▲  CHECKING ROOT");
   clear.setTextColor(ok?(attention?WARNING:0xFFB9F73C):no?DANGER:WARNING);}
  if(preset()==P_REACTOR&&homeStatus!=null){
   homeStatus.setText(ok?"Root is ready.":no?"Root needs a grant.":"Checking root…");
   setSum("rSub",ok?(attention?lastConflicts.size()+" conflict(s) to look at  ●":"All systems optimal  ●")
    :no?"Grant SleekGisk in Magisk, then reopen  ●":"One moment…  ●");
   setSum("rRootOk",ok?"ROOT OK":no?"ROOT OFF":"ROOT …");}
  else if(preset()==P_BENTO&&homeStatus!=null){
   homeStatus.setText(ok?"● ROOT OK":no?"✗ ROOT OFF":"▲ CHECKING");
   homeStatus.setTextColor(ok?0xFF2EE66B:no?DANGER:WARNING);
   homeStatus.setBackground(roundBg(blend(BG,ok?SUCCESS:no?DANGER:WARNING,0.22f),999,alpha(ok?SUCCESS:no?DANGER:WARNING,0x88)));}
  else if(homeStatus!=null&&!isConcept()){
   homeStatus.setText(ok?"Root granted":no?"Root not granted":"Checking root…");homeStatus.setTextColor(TXT);}}
 LinearLayout conceptCol(int pad){LinearLayout c=new LinearLayout(this);c.setOrientation(1);
  c.setPadding(dp(pad),dp(10),dp(pad),dp(10));content.addView(c);return c;}

 // ===== Home conflicts & suggestions (all presets, same data/actions) =====
 java.util.List<Conflict> lastConflicts=new ArrayList<>();
 java.util.Set<String> dismissedConflicts(){String d=p.getString("dismissed_conflicts","");
  java.util.Set<String>out=new HashSet<>();if(!d.isEmpty())for(String x:d.split("\u0001"))out.add(x);return out;}
 java.util.List<Conflict> currentConflicts(){
  Map<String,String>sum=summaryCache==null?new HashMap<>():summaryCache;
  if(summaryCache==null&&Boolean.FALSE.equals(rootGranted)){sum=new HashMap<>();sum.put("uid","denied");}
  java.util.List<Conflict>all=detectConflicts(sum,p.getString("pending_change",""),mutState(),
   p.getString("boot_watchdog",""),p.getString("last_crash",""),p.getString("last_change_module",""));
  return visibleConflicts(all,dismissedConflicts());}
 void refreshConflictsCard(){lastConflicts=currentConflicts();
  int n=lastConflicts.size();int worst=0;for(Conflict c:lastConflicts)worst=Math.max(worst,c.sev);
  boolean known=sumKnown();
  setSum("confTitle",n>0?"Conflicts & suggestions":known?"All clear":"Conflicts & suggestions");
  setSum("confSub",n>0?n+" thing"+(n==1?"":"s")+" to look at — tap for plain reasons + one-tap fixes"
   :known?"No conflicts found in real module/root state — tap for brick-guard + recovery"
   :Boolean.FALSE.equals(rootGranted)?"Root not granted — conflicts cannot be checked":"Checking root / module state…");
  TextView badge=sumViews.get("confBadge");
  if(badge!=null){badge.setText(n>0?String.valueOf(n):known?"✓":"?");
   int col=n>0?(worst>=2?DANGER:WARNING):known?SUCCESS:MUT;
   badge.setTextColor(col);badge.setBackground(roundBg(blend(BG,col,0.22f),999,alpha(col,0x88)));
   badge.setContentDescription(n>0?n+" conflicts":known?"All clear":"Conflicts unknown");}
  refreshStatusTexts();}
 LinearLayout conflictsCard(){LinearLayout c;
  if(preset()==P_OPS){c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(16),dp(12),dp(16),dp(12));
   c.setBackground(roundBg(CARD,14,0xFF22303A));}
  else if(preset()==P_REACTOR){c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(16),dp(12),dp(16),dp(12));
   c.setBackground(roundBg(0xE614102A,20,alpha(ACC,0x55)));}
  else if(preset()==P_BENTO){c=bentoTile(new int[]{0xFF2E2107,0xFF171106},0xFFFFC400);}
  else{c=card();}
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
  int iconCol=preset()==P_OPS?0xFFB9F73C:preset()==P_BENTO?0xFFFFC400:PINK;
  row.addView(new IconView("shield",iconCol),new LinearLayout.LayoutParams(dp(30),dp(30)));
  LinearLayout tx=new LinearLayout(this);tx.setOrientation(1);tx.setPadding(dp(12),0,0,0);
  TextView title=sumTv("confTitle","Conflicts & suggestions",16,TXT,true);
  if(preset()==P_OPS)title.setTypeface(Typeface.MONOSPACE);
  tx.addView(title);tx.addView(sumTv("confSub","Checking…",13,MUT,false));
  row.addView(tx,new LinearLayout.LayoutParams(0,-2,1));
  TextView badge=sumTv("confBadge","?",14,MUT,true);badge.setGravity(Gravity.CENTER);
  badge.setPadding(dp(10),dp(4),dp(10),dp(4));row.addView(badge);
  row.addView(tv("  ›",18,MUT,false));c.addView(row);
  c.setClickable(true);c.setContentDescription("Conflicts and suggestions");
  c.setOnClickListener(v->showConflictsWindow());
  if(isConcept()){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
   lp.setMargins(0,dp(12),0,preset()==P_BENTO?dp(4):0);c.setLayoutParams(lp);}
  return c;}
 void showConflictsWindow(){refreshConflictsCard();
  LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(20),dp(8),dp(20),dp(8));
  body.setBackgroundColor(BG);
  if(lastConflicts.isEmpty()){
   body.addView(tv(sumKnown()?"✓ All clear":"? Not checked yet",18,sumKnown()?SUCCESS:WARNING,true));
   body.addView(tv(sumKnown()?"No conflicts in real module/root state: nothing staged or stacked, no confirm-boot pending, Zygisk matches its modules, storage OK."
     :"Grant SleekGisk root in Magisk so conflicts can be checked for real. Unknown is never shown as all-clear.",14,MUT,false));
  }else for(Conflict cf:lastConflicts){
   LinearLayout item=new LinearLayout(this);item.setOrientation(1);item.setPadding(dp(14),dp(12),dp(14),dp(12));
   item.setBackground(cardBg(16));
   int col=cf.sev>=2?DANGER:cf.sev==1?WARNING:TEAL;
   item.addView(tv((cf.sev>=2?"✗ ":cf.sev==1?"▲ ":"● ")+cf.title,15,col,true));
   item.addView(tv(cf.reason,13,MUT,false));
   LinearLayout btns=new LinearLayout(this);
   Button act=btn(cf.actionLabel,true);act.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
   Button dis=btn("Dismiss",false);LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(0,-2,1);dl.setMargins(dp(8),0,0,0);dis.setLayoutParams(dl);
   btns.addView(act);btns.addView(dis);item.addView(btns);
   LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(-1,-2);il.setMargins(0,dp(6),0,dp(6));
   body.addView(item,il);
   act.setTag(cf);dis.setTag(cf);
  }
  body.addView(tv("🛡 No-brick modules, honest: no manager can make arbitrary root code safe. SleekGisk isolates every change (scan → snapshot → quarantine → one mutation per boot → confirm clean boot) so a bad module has one suspect and a way back. Bootloop: Magisk safe mode (Volume Down before boot animation; auto after 2 failed boots) disables all modules + Zygisk, then disable the last module here. Never factory reset for a module.",12,MUT,false));
  ScrollView sv=new ScrollView(this);sv.addView(body);sv.setBackgroundColor(BG);
  AlertDialog dlg=new AlertDialog.Builder(this)
   .setTitle("Conflicts & suggestions"+(lastConflicts.isEmpty()?"":" ("+lastConflicts.size()+")"))
   .setView(sv).setPositiveButton("Close",null).show();
  // wire buttons after dialog exists so actions can dismiss it
  for(int i=0;i<body.getChildCount();i++){View ch=body.getChildAt(i);
   if(!(ch instanceof LinearLayout))continue;LinearLayout item=(LinearLayout)ch;
   for(int j=0;j<item.getChildCount();j++){View v=item.getChildAt(j);
    if(v instanceof LinearLayout){LinearLayout btns=(LinearLayout)v;
     for(int k=0;k<btns.getChildCount();k++){View b=btns.getChildAt(k);
      if(b instanceof Button&&b.getTag() instanceof Conflict){Conflict cf=(Conflict)b.getTag();
       if(k==0)b.setOnClickListener(x->{dlg.dismiss();conflictAction(cf);});
       else b.setOnClickListener(x->{java.util.Set<String>d=dismissedConflicts();d.add(cf.sig());
        p.edit().putString("dismissed_conflicts",String.join("\u0001",d)).apply();
        appendLog("EVENT","dismissed conflict "+cf.id);dlg.dismiss();refreshConflictsCard();
        toast("Dismissed — it returns if the state changes. Locks/guards are unaffected.");});}}}}}}
 void conflictAction(Conflict cf){
  switch(cf.action){
   case "confirm_boot":doConfirmCleanBoot(p.getString("pending_change",""),()->show("Home"));break;
   case "disable_suspect":disableSuspect(p.getString("last_change_module",""),()->show("Home"));break;
   case "zygisk_on":setZygiskFlow(true,()->show("Home"));break;
   case "root":requestSu();loadSummary();toast("Checking root…");break;
   case "logs":show("Logs");break;
   case "superuser":show("Superuser");break;
   case "device":show("Device");break;
   default:show("Modules");}}
 // Zygisk change = THE one boot mutation: guard probe, snapshot, write, verify.
 void setZygiskFlow(boolean on,Runnable after){
  guardCheckThen(null,()->confirmForce((on?"Enable":"Disable")+" Zygisk?",
   "Snapshot first. This is THE one change for this boot: write Magisk's zygisk setting, verify it, reboot, confirm clean boot before any module change. "
   +(on?"Modules with Zygisk code will load next boot.":"Zygisk modules will not load next boot."),
   ()->run(SNAPSHOT+"; magisk --sqlite \"INSERT OR REPLACE INTO settings(key,value) VALUES('zygisk',"+(on?1:0)+");\" 2>/dev/null; echo zygisk=$(magisk --sqlite \"SELECT value FROM settings WHERE key='zygisk';\" 2>/dev/null)",
    o->{java.util.Map<String,String>m=parseSummary(o);boolean ok=(on?"1":"0").equals(m.get("zygisk"))&&o.contains("__SLEEK_SNAPSHOT__");
     if(ok){recordMutation("Zygisk "+(on?"enabled":"disabled")+" (applies after reboot)");
      if(summaryCache!=null)summaryCache.put("zygisk",m.get("zygisk"));}
     logEvent("Zygisk "+(on?"enabled":"disabled")+" (applies after reboot)");
     toast(ok?"Zygisk "+(on?"on":"off")+" — reboot to apply":"Zygisk write did not verify");
     applySummary();if(after!=null)after.run();})));}
 void homeOps(){LinearLayout c=conceptCol(18);
  LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
  TextView over=mono("SLEEKGISK / OVERVIEW",11,0xFFB9F73C,true);over.setLetterSpacing(0.14f);
  head.addView(over,new LinearLayout.LayoutParams(0,-2,1));head.addView(bellView());c.addView(head);
  c.addView(tv("System Ops",30,TXT,true));
  c.addView(tv("Root • Zygisk • Boot status",14,MUT,false));
  LinearLayout clear=new LinearLayout(this);clear.setGravity(Gravity.CENTER_VERTICAL);
  clear.setPadding(dp(14),dp(11),dp(14),dp(11));clear.setBackground(roundBg(CARD,12,0xFF22303A));
  homeStatus=sumTv("opsClear","▲  CHECKING ROOT",13,0xFFB9F73C,true);homeStatus.setTypeface(Typeface.MONOSPACE);
  clear.addView(homeStatus,new LinearLayout.LayoutParams(0,-2,1));
  clear.addView(sumTv("opsUptime","Uptime "+fmtUptime(SystemClock.elapsedRealtime()),13,MUT,false));
  LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,-2);clp.setMargins(0,dp(16),0,dp(8));c.addView(clear,clp);
  c.addView(conflictsCard());
  c.addView(opsTimelineRow("t1",true));
  c.addView(opsTimelineRow("t2",false));
  c.addView(opsTimelineRow("t3",false));
  LinearLayout det=new LinearLayout(this);det.setOrientation(1);det.setPadding(dp(16),dp(12),dp(16),dp(6));
  det.setBackground(roundBg(CARD,14,0xFF22303A));
  TextView dl=mono("DETAILS",11,MUT,true);dl.setLetterSpacing(0.16f);det.addView(dl);
  det.addView(opsDetailRow("Magisk","detMagisk",null));
  det.addView(opsDetailRow("Zygisk","detZygisk",null));
  det.addView(opsDetailRow("Kernel","detKernel",null));
  det.addView(opsDetailRow("SELinux","detSelinux",null));
  det.addView(opsDetailRow("Modules","detModules","Modules"));
  LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(-1,-2);dlp.setMargins(0,dp(14),0,dp(16));c.addView(det,dlp);
  Button flash=gate(btn("⇪  Flash ZIP",true),true,3);flash.setTextSize(17);flash.setMinHeight(dp(58));
  flash.setOnClickListener(v->pickModuleZip());c.addView(flash);
  TextView foot=mono("Module ZIP • scanned • staged disabled",11,MUT,false);foot.setGravity(Gravity.CENTER);
  foot.setPadding(0,dp(8),0,0);c.addView(foot);
  applySummary();loadSummary();}
 LinearLayout opsTimelineRow(String key,boolean first){LinearLayout row=new LinearLayout(this);
  row.setPadding(0,dp(10),0,0);
  LinearLayout rail=new LinearLayout(this);rail.setOrientation(1);rail.setGravity(Gravity.CENTER_HORIZONTAL);
  TextView dot=tv(first?"✓":"●",first?13:11,first?0xFF0A1400:0xFF22D3EE,true);dot.setGravity(Gravity.CENTER);
  GradientDrawable dg=new GradientDrawable();dg.setShape(GradientDrawable.OVAL);
  if(first){dg.setColor(0xFFB9F73C);}else{dg.setColor(0xFF0C2A33);dg.setStroke(dp(2),0xFF22D3EE);}
  dot.setBackground(dg);rail.addView(dot,new LinearLayout.LayoutParams(dp(28),dp(28)));
  View line=new View(this);GradientDrawable lg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
   new int[]{0xFFB9F73C,0xFF22D3EE});line.setBackground(lg);
  LinearLayout.LayoutParams llp=new LinearLayout.LayoutParams(dp(2),0,1);llp.setMargins(0,dp(4),0,0);rail.addView(line,llp);
  row.addView(rail,new LinearLayout.LayoutParams(dp(34),-1));
  LinearLayout tx=new LinearLayout(this);tx.setOrientation(1);tx.setPadding(dp(10),0,0,dp(16));
  LinearLayout titleRow=new LinearLayout(this);titleRow.setGravity(Gravity.CENTER_VERTICAL);
  titleRow.addView(sumTv(key+"Title","—",17,TXT,true),new LinearLayout.LayoutParams(0,-2,1));
  TextView time=sumTv(key+"Time","--:--:--",13,0xFF22D3EE,false);time.setTypeface(Typeface.MONOSPACE);titleRow.addView(time);
  tx.addView(titleRow);tx.addView(sumTv(key+"Sub","—",13,MUT,false));
  row.addView(tx,new LinearLayout.LayoutParams(0,-2,1));return row;}
 LinearLayout opsDetailRow(String label,String key,String dest){LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);
  LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(11),0,dp(11));
  r.addView(tv(label,15,TXT,false),new LinearLayout.LayoutParams(0,-2,1));
  TextView val=sumTv(key,"—",14,label.equals("SELinux")?0xFF22D3EE:TXT,false);r.addView(val);
  if(dest!=null){r.addView(tv("  ›",16,MUT,false));r.setClickable(true);r.setOnClickListener(v->show(dest));}
  wrap.addView(r);View h=new View(this);h.setBackgroundColor(0xFF1C262C);wrap.addView(h,new LinearLayout.LayoutParams(-1,dp(1)));return wrap;}
 void homeReactor(){LinearLayout c=conceptCol(20);
  int hour=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
  c.addView(tv(hour<12?"Good morning,":hour<18?"Good afternoon,":"Good evening,",15,MUT,false));
  homeStatus=tv("Checking root…",30,TXT,true);c.addView(homeStatus);
  c.addView(sumTv("rSub","One moment…  ●",14,MUT,false));
  FrameLayout ringBox=new FrameLayout(this);
  RingView ring=new RingView(this);animViews.add(ring);ringBox.addView(ring,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout center=new LinearLayout(this);center.setOrientation(1);center.setGravity(Gravity.CENTER);
  center.addView(new IconView("shield",0xFFFF7AC6),new LinearLayout.LayoutParams(dp(38),dp(38)));
  center.addView(sumTv("rRootOk","ROOT …",30,TXT,true));
  center.addView(sumTv("reactorMagisk","Magisk — • Zygisk",14,MUT,false));
  ringBox.addView(center,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout zyChip=new LinearLayout(this);zyChip.setGravity(Gravity.CENTER_VERTICAL);
  zyChip.setPadding(dp(12),dp(8),dp(14),dp(8));zyChip.setBackground(roundBg(0xCC14102A,14,alpha(ACC,0x66)));
  zyChip.addView(new IconView("bolt",0xFF22D3EE),new LinearLayout.LayoutParams(dp(22),dp(22)));
  LinearLayout zyTx=new LinearLayout(this);zyTx.setOrientation(1);zyTx.setPadding(dp(8),0,0,0);
  zyTx.addView(tv("Zygisk",14,TXT,true));zyTx.addView(sumTv("rZygisk","—",13,MUT,false));zyChip.addView(zyTx);
  zyChip.setClickable(true);zyChip.setOnClickListener(v->toast("Zygisk is "+("1".equals(sum("zygisk"))?"on": "0".equals(sum("zygisk"))?"off":"unknown — grant root")+". Change it in Bento Vault or Magisk settings; applies after reboot."));
  ringBox.addView(zyChip,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START));
  LinearLayout modChip=new LinearLayout(this);modChip.setGravity(Gravity.CENTER_VERTICAL);
  modChip.setPadding(dp(12),dp(9),dp(14),dp(9));modChip.setBackground(roundBg(0xCC14102A,14,alpha(ACC,0x66)));
  modChip.addView(new IconView("layers",TXT),new LinearLayout.LayoutParams(dp(20),dp(20)));
  TextView mc=sumTv("rModulesChip","— Modules",14,TXT,true);mc.setPadding(dp(8),0,0,0);modChip.addView(mc);
  modChip.setClickable(true);modChip.setOnClickListener(v->show("Modules"));
  FrameLayout.LayoutParams mcp=new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER_VERTICAL|Gravity.END);
  mcp.setMargins(0,0,0,dp(70));ringBox.addView(modChip,mcp);
  c.addView(ringBox,new LinearLayout.LayoutParams(-1,dp(348)));
  LinearLayout sheet=new LinearLayout(this);sheet.setOrientation(1);sheet.setPadding(dp(16),dp(6),dp(16),dp(6));
  sheet.setBackground(roundBg(0xE614102A,20,alpha(ACC,0x55)));
  sheet.addView(reactorRow("grid",0xFFFF7AC6,"Modules","rowModSub","Modules",true));
  sheet.addView(reactorRow("shield",0xFFA78BFA,"Superuser","rowSuSub","Superuser",false));
  sheet.addView(reactorRow("doc",0xFF7DD3FC,"Logs","rowLogSub","Logs",false));
  c.addView(sheet);
  c.addView(conflictsCard());
  Button inst=gate(btn("⊕  Install Module",true),true,4);inst.setTextSize(16);inst.setMinHeight(dp(56));
  LinearLayout.LayoutParams ilp=new LinearLayout.LayoutParams(-1,-2);ilp.setMargins(0,dp(14),0,0);inst.setLayoutParams(ilp);
  inst.setOnClickListener(v->pickModuleZip());c.addView(inst);
  applySummary();loadSummary();startFade();}
 LinearLayout reactorRow(String kind,int col,String title,String subKey,String dest,boolean badge){
  LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);
  LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(12),0,dp(12));
  FrameLayout icBox=new FrameLayout(this);icBox.setBackground(roundBg(blend(BG,col,0.25f),12,alpha(col,0x55)));
  icBox.addView(new IconView(kind,col),new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));
  r.addView(icBox,new LinearLayout.LayoutParams(dp(44),dp(44)));
  LinearLayout tx=new LinearLayout(this);tx.setOrientation(1);tx.setPadding(dp(14),0,0,0);
  tx.addView(tv(title,16,TXT,true));tx.addView(sumTv(subKey,"—",13,MUT,false));
  r.addView(tx,new LinearLayout.LayoutParams(0,-2,1));
  r.addView(tv("›",20,MUT,false));
  if(badge){TextView b=sumTv("rowModCount","—",13,TXT,true);b.setGravity(Gravity.CENTER);
   b.setBackground(roundBg(0xFF241B45,10,0));LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(dp(34),dp(28));
   bl.setMargins(dp(8),0,0,0);r.addView(b,bl);}
  r.setClickable(true);r.setOnClickListener(v->show(dest));wrap.addView(r);
  View h=new View(this);h.setBackgroundColor(alpha(MUT,0x2E));wrap.addView(h,new LinearLayout.LayoutParams(-1,dp(1)));return wrap;}
 LinearLayout bentoTile(int[] cols,int border){LinearLayout t=new LinearLayout(this);t.setOrientation(1);
  t.setPadding(dp(16),dp(14),dp(16),dp(14));t.setBackground(gradRound(cols,20,border));return t;}
 void homeBento(){LinearLayout c=conceptCol(18);
  c.addView(tv("Summary",14,MUT,false));
  LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
  head.addView(tv("Your root, organized.",23,TXT,true),new LinearLayout.LayoutParams(0,-2,1));
  homeStatus=tv("▲ CHECKING",12,WARNING,true);homeStatus.setPadding(dp(12),dp(6),dp(12),dp(6));
  homeStatus.setBackground(roundBg(blend(BG,WARNING,0.22f),999,alpha(WARNING,0x88)));head.addView(homeStatus);c.addView(head);
  LinearLayout segWrap=bentoSegmented("Home");segWrap.setPadding(0,dp(10),0,dp(4));c.addView(segWrap);
  c.addView(conflictsCard());
  // Row 1: Modules (wide) + Superuser
  LinearLayout row1=new LinearLayout(this);
  LinearLayout mod=bentoTile(new int[]{0xFF2A1454,0xFF120A2E},0xFF8B5CF6);
  mod.addView(new IconView("cube",0xFFA78BFA),new LinearLayout.LayoutParams(dp(40),dp(40)));
  mod.addView(tv("Modules",20,TXT,true));
  LinearLayout modMid=new LinearLayout(this);modMid.setGravity(Gravity.BOTTOM);
  LinearLayout modTx=new LinearLayout(this);modTx.setOrientation(1);
  modTx.addView(sumTv("bModCount","—",30,TXT,true));modTx.addView(tv("active",13,MUT,false));
  modMid.addView(modTx);modMid.addView(new SparkView(0xFFA78BFA,3,false),new LinearLayout.LayoutParams(0,dp(36),1));
  mod.addView(modMid);mod.addView(sumTv("bModSub","—",13,TXT,false));
  mod.setClickable(true);mod.setOnClickListener(v->show("Modules"));
  row1.addView(mod,new LinearLayout.LayoutParams(0,dp(206),1.35f));
  LinearLayout su=bentoTile(new int[]{0xFF06333A,0xFF081826},0xFF22D3EE);
  su.addView(new IconView("shield",0xFF22D3EE),new LinearLayout.LayoutParams(dp(40),dp(40)));
  su.addView(tv("Superuser",17,TXT,true));su.addView(sumTv("bSuCount","—",28,TXT,true));
  su.addView(tv("apps granted",13,MUT,false));
  suIconsRow=new LinearLayout(this);suIconsRow.setPadding(0,dp(8),0,0);su.addView(suIconsRow);
  su.setClickable(true);su.setOnClickListener(v->show("Superuser"));
  LinearLayout.LayoutParams sup=new LinearLayout.LayoutParams(0,dp(206),1f);sup.setMargins(dp(12),0,0,0);row1.addView(su,sup);
  LinearLayout.LayoutParams r1p=new LinearLayout.LayoutParams(-1,-2);r1p.setMargins(0,dp(10),0,0);c.addView(row1,r1p);
  // Row 2: Logs + Install
  LinearLayout row2=new LinearLayout(this);
  LinearLayout logs=bentoTile(new int[]{0xFF2E2107,0xFF171106},0xFFFFC400);
  logs.addView(new IconView("doc",0xFFFFC400),new LinearLayout.LayoutParams(dp(36),dp(36)));
  logs.addView(tv("Logs",18,TXT,true));logs.addView(sumTv("bLogSub","— lines • today",13,MUT,false));
  logs.addView(new SparkView(0xFFFFC400,7,false),new LinearLayout.LayoutParams(-1,dp(34)));
  logs.setClickable(true);logs.setOnClickListener(v->show("Logs"));
  row2.addView(logs,new LinearLayout.LayoutParams(0,dp(168),1f));
  LinearLayout inst=bentoTile(new int[]{0xFFEC4899,0xFF7C3AED},0xFFFF7AC6);
  LinearLayout instTop=new LinearLayout(this);instTop.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
  instTop.addView(new IconView("plus",Color.WHITE),new LinearLayout.LayoutParams(dp(34),dp(34)));inst.addView(instTop);
  inst.addView(tv("Install",24,TXT,true));
  LinearLayout instSub=new LinearLayout(this);instSub.setGravity(Gravity.CENTER_VERTICAL);
  instSub.addView(tv("Add a module ZIP",13,Color.WHITE,false),new LinearLayout.LayoutParams(0,-2,1));
  instSub.addView(tv("→",18,Color.WHITE,true));inst.addView(instSub);
  inst.setClickable(true);inst.setOnClickListener(v->{if(Boolean.TRUE.equals(rootGranted))pickModuleZip();
   else toast("Grant SleekGisk root in Magisk first — installs need root.");});
  LinearLayout.LayoutParams inp=new LinearLayout.LayoutParams(0,dp(168),1.15f);inp.setMargins(dp(12),0,0,0);row2.addView(inst,inp);
  LinearLayout.LayoutParams r2p=new LinearLayout.LayoutParams(-1,-2);r2p.setMargins(0,dp(12),0,0);c.addView(row2,r2p);
  // Row 3: Boot + Zygisk toggle (real Magisk settings write, verified)
  LinearLayout row3=new LinearLayout(this);
  LinearLayout boot=bentoTile(new int[]{0xFF06351F,0xFF071A12},0xFF2EE66B);
  LinearLayout bootTop=new LinearLayout(this);bootTop.setGravity(Gravity.CENTER_VERTICAL);
  bootTop.addView(sumTv("bBootTitle","Boot OK",18,TXT,true),new LinearLayout.LayoutParams(0,-2,1));
  bootTop.addView(new IconView("check",0xFF2EE66B),new LinearLayout.LayoutParams(dp(30),dp(30)));boot.addView(bootTop);
  boot.addView(sumTv("bBootSub","Up —",13,MUT,false));
  boot.addView(new SparkView(0xFF2EE66B,11,true),new LinearLayout.LayoutParams(-1,dp(36)));
  boot.setClickable(true);boot.setOnClickListener(v->show(p.getString("pending_change","").isEmpty()?"Logs":"Modules"));
  row3.addView(boot,new LinearLayout.LayoutParams(0,dp(148),1.2f));
  LinearLayout zy=bentoTile(new int[]{0xFF10182E,0xFF0A0F1E},alpha(ACC,0x77));
  LinearLayout zyTop=new LinearLayout(this);zyTop.setGravity(Gravity.CENTER_VERTICAL);
  zyTop.addView(new IconView("chip",0xFF7DD3FC),new LinearLayout.LayoutParams(dp(32),dp(32)));
  TextView zyT=tv("Zygisk",18,TXT,true);zyT.setPadding(dp(10),0,0,0);zyTop.addView(zyT);zy.addView(zyTop);
  LinearLayout zyRow=new LinearLayout(this);zyRow.setGravity(Gravity.CENTER_VERTICAL);zyRow.setPadding(0,dp(16),0,0);
  zyRow.addView(sumTv("bZygiskLabel","Unknown",13,MUT,false),new LinearLayout.LayoutParams(0,-2,1));
  zygiskSwitch=new Switch(this);styleSwitch(zygiskSwitch);zygiskSwitch.setContentDescription("Zygisk enabled");
  zygiskSwitch.setOnCheckedChangeListener((v,chk)->{if(zygiskUpdating)return;
   zygiskUpdating=true;zygiskSwitch.setChecked(!chk);zygiskUpdating=false;
   setZygiskFlow(chk,null);});
  zyRow.addView(zygiskSwitch);zy.addView(zyRow);
  LinearLayout.LayoutParams zyp=new LinearLayout.LayoutParams(0,dp(148),1f);zyp.setMargins(dp(12),0,0,0);row3.addView(zy,zyp);
  LinearLayout.LayoutParams r3p=new LinearLayout.LayoutParams(-1,-2);r3p.setMargins(0,dp(12),0,0);c.addView(row3,r3p);
  // Storage aurora tile
  LinearLayout st=bentoTile(new int[]{0xFF1B1040,0xFF06333A},0xFF8B5CF6);
  LinearLayout stTop=new LinearLayout(this);stTop.setGravity(Gravity.CENTER_VERTICAL);
  stTop.addView(new IconView("bolt",0xFFA78BFA),new LinearLayout.LayoutParams(dp(30),dp(30)));
  TextView stT=tv("Storage",18,TXT,true);stT.setPadding(dp(10),0,0,0);stTop.addView(stT);st.addView(stTop);
  st.addView(sumTv("bStorage","— / modules",14,MUT,false));
  LinearLayout barRow=new LinearLayout(this);barRow.setGravity(Gravity.CENTER_VERTICAL);barRow.setPadding(0,dp(12),0,0);
  FrameLayout track=new FrameLayout(this);track.setBackground(roundBg(0xFF2A3350,999,0));
  storageBarFill=new View(this);storageBarFill.setBackground(gradRound(new int[]{0xFF22D3EE,0xFFFF4FD8},999,0));
  track.addView(storageBarFill,new FrameLayout.LayoutParams(0,-1));
  barRow.addView(track,new LinearLayout.LayoutParams(0,dp(7),1));
  TextView pct=sumTv("bStoragePct","—",13,MUT,false);pct.setPadding(dp(12),0,0,0);barRow.addView(pct);
  st.addView(barRow);
  LinearLayout.LayoutParams stp=new LinearLayout.LayoutParams(-1,-2);stp.setMargins(0,dp(12),0,0);c.addView(st,stp);
  applySummary();loadSummary();}
 // --- Background animation customize: style + speed + intensity + off, live ---
 LinearLayout bgAnimControls(String screen){LinearLayout c=new LinearLayout(this);c.setOrientation(1);
  String[] styles={"Preset default","Scanline","Reactor ring","Aurora","Grid","Off"};
  int[][] cols={{0xFFB9F73C,0xFFFF4FD8},{0xFFB9F73C,0xFF22D3EE},{0xFFFF4FD8,0xFF7C3AED},{0xFF8B5CF6,0xFF22D3EE},{0xFF22D3EE,0xFF3B82F6},{0xFF555555,0xFF222222}};
  for(int i=0;i<styles.length;i++){final int idx=i;
   c.addView(previewRow(styles[i],p.getInt("bg_style",0)==i,cols[i],
    ()->{p.edit().putInt("bg_style",idx).apply();if(bgView!=null)bgView.invalidate();startFade();rebuildPreservingScroll(screen);}));}
  c.addView(sliderRow("Animation speed",25,200,p.getInt("bg_speed",100),"%",
   v->{p.edit().putInt("bg_speed",v).apply();},()->startFade()));
  c.addView(sliderRow("Animation intensity",0,100,p.getInt("bg_intensity",70),"%",
   v->{p.edit().putInt("bg_intensity",v).apply();if(bgView!=null)bgView.invalidate();},null));
  LinearLayout tg=descToggle("Animate background","Off = still background. Reduce motion also stops it.","bg_anim_on",true);
  ((Switch)((LinearLayout)tg.getChildAt(0)).getChildAt(1)).setOnCheckedChangeListener((v,chk)->{
   p.edit().putBoolean("bg_anim_on",chk).apply();startFade();if(bgView!=null)bgView.invalidate();});
  c.addView(tg);return c;}
 LinearLayout sliderRow(String label,int min,int max,int val,String unit,java.util.function.IntConsumer onChange,Runnable onDone){
  LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);wrap.setPadding(0,dp(11),0,dp(11));
  LinearLayout head=new LinearLayout(this);head.addView(tv(label,15,TXT,false),new LinearLayout.LayoutParams(0,-2,1));
  TextView valTv=tv(val+unit,14,ACC,true);head.addView(valTv);wrap.addView(head);
  SeekBar sb=new SeekBar(this);sb.setMax(max-min);sb.setProgress(val-min);sb.setContentDescription(label);
  try{sb.setProgressTintList(android.content.res.ColorStateList.valueOf(ACC));
   sb.setThumbTintList(android.content.res.ColorStateList.valueOf(ACC));}catch(Exception ignored){}
  sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int prog,boolean fromUser){int v=min+prog;valTv.setText(v+unit);onChange.accept(v);}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){if(onDone!=null)onDone.run();}});
  wrap.addView(sb);wrap.addView(hairline());return wrap;}
 void bgAnimCard(String screen){LinearLayout c=settingCard("Background animation",
   "Behind the whole screen, smooth constant loop. Applies live — watch it change.");
  c.addView(bgAnimControls(screen));}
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
