// Pure-logic tests (no device). Run after ./build.sh:
// javac -cp /path/to/android-sdk/platforms/android-34/android.jar:build/classes -d /tmp/sgtest tests/LogicTest.java
// java -cp "/tmp/sgtest:build/classes:/path/to/android-sdk/platforms/android-34/android.jar" com.sleekmagisk.app.LogicTest
package com.sleekmagisk.app;
import java.util.*;
public class LogicTest{
 static int pass=0,fail=0;
 static void eq(Object a,Object b,String n){if(Objects.equals(a,b))pass++;else{fail++;System.out.println("FAIL "+n+": "+a+" != "+b);}}
 static void ok(boolean c,String n){if(c)pass++;else{fail++;System.out.println("FAIL "+n);}}
 public static void main(String[] a){
  // preset migration: explicit old picks preserved, clamped
  eq(MainActivity.migratedPreset(0),3,"minimal->3");eq(MainActivity.migratedPreset(1),4,"kyubi->4");
  eq(MainActivity.migratedPreset(2),5,"mischief->5");eq(MainActivity.migratedPreset(9),5,"clamp hi");eq(MainActivity.migratedPreset(-3),3,"clamp lo");
  eq(MainActivity.defaultBgStyle(0),1,"ops scanline");eq(MainActivity.defaultBgStyle(1),2,"reactor ring");eq(MainActivity.defaultBgStyle(2),3,"bento aurora");
  // summary parser
  Map<String,String>m=MainActivity.parseSummary("uid=0\nmagisk_v=27.0\nmod_enabled=5\nzygisk=1\njunkline\nselinux=Enforcing\n");
  eq(m.get("uid"),"0","uid");eq(m.get("magisk_v"),"27.0","magisk_v");eq(m.get("mod_enabled"),"5","mod_enabled");
  ok(MainActivity.parseSummary(null).isEmpty(),"null summary");ok(MainActivity.parseSummary("su failed: x").isEmpty(),"su fail no keys");
  eq(MainActivity.fmtUptime(2L*1440*60000+14L*3600000),"2d 14h","uptime d");eq(MainActivity.fmtUptime(65*60000L),"1h 5m","uptime h");eq(MainActivity.fmtUptime(5*60000L),"5m","uptime m");
  eq(MainActivity.sizeLabel(512),"512 KB","size kb");eq(MainActivity.sizeLabel(142*1024),"142 MB","size mb");
  // brick-guard regressions
  ok(MainActivity.validModuleId("zygisk_lsposed"),"valid id");ok(!MainActivity.validModuleId(".."),"dotdot id");ok(!MainActivity.validModuleId("1bad"),"digit id");
  eq(MainActivity.moduleZipVerdict(Arrays.asList("module.prop"),"id=good_mod\nname=X\nversion=1\nversionCode=1"),"OK:good_mod","zip ok");
  ok(MainActivity.moduleZipVerdict(Arrays.asList("../evil","module.prop"),"id=good_mod\nname=X\nversion=1\nversionCode=1").startsWith("STOP"),"zip traversal");
  ok(!MainActivity.scriptDanger("rm -rf /data").isEmpty(),"script danger");
  ok(MainActivity.installLooksDone("__EXIT__0 __SLEEK_STAGED__ __SLEEK_QUARANTINED__"),"install done");
  ok(!MainActivity.installLooksDone("__EXIT__0 abort"),"install abort");
  eq(MainActivity.parsePolicies("1000|com.a|1|0\nbad\n1001|com.b|0|0").size(),2,"policies");

  // --- v0.10 mutation lock states ---
  eq(MainActivity.mutationState("b1","","","",""),0,"clear");
  eq(MainActivity.mutationState("b1","b1","Enabled x","b1",""),1,"staged this boot");
  eq(MainActivity.mutationState("b2","b1","Enabled x","b1",""),2,"confirm needed");
  eq(MainActivity.mutationState("b1","","","","b1"),1,"safe change locks risky");
  eq(MainActivity.mutationState("b2","","","","b1"),0,"safe change proven by reboot");
  eq(MainActivity.mutationState("","b1","Enabled x","b1",""),3,"unknown boot fail closed");
  eq(MainActivity.mutationState("","","","",""),0,"unknown boot nothing recorded");
  // staged probe parsing
  eq(MainActivity.stagedConflicts("staged:foo\nremove:bar\n__SLEEK_PROBE_OK__","foo").size(),1,"probe excludes self");
  eq(MainActivity.stagedConflicts("staged:../evil\nstaged:good_mod","").size(),1,"probe rejects bad id");
  ok(MainActivity.stagedConflicts(null,"").isEmpty(),"probe null");
  // script / sepolicy scans
  ok(!MainActivity.scriptDanger("magisk --sqlite 'DELETE FROM policies'").isEmpty(),"magisk db rewrite blocked");
  ok(!MainActivity.scriptDanger("rm -rf $MODPATH/../other").isEmpty(),"walk-out delete blocked");
  ok(MainActivity.scriptDanger("rm -rf $MODPATH/cache").isEmpty(),"own-folder cleanup allowed");
  ok(!MainActivity.sepolicyDanger("permissive su").isEmpty(),"permissive blocked");
  ok(!MainActivity.sepolicyDanger("allow * * * *").isEmpty(),"allow-all blocked");
  ok(MainActivity.sepolicyDanger("allow priv_app shell_data_file file read").isEmpty(),"narrow allow ok");
  ok(MainActivity.moduleZipRisks(Arrays.asList("system/bin/sh")).toString().contains("system binary"),"binary overlay risk");
  // --- conflicts: real data only ---
  Map<String,String>good=new HashMap<>();good.put("uid","0");good.put("magisk_v","27.0");
  good.put("mod_staged","0");good.put("mod_disabled","0");good.put("mod_remove","0");
  good.put("zygisk","1");good.put("zygisk_mods","1");good.put("data_pct","50");good.put("data_free_kb","9999999");
  good.put("denylist","Denylist is enforced");good.put("denylist_n","2");good.put("selinux","Enforcing");
  ok(MainActivity.detectConflicts(good,"",0,"","","").isEmpty(),"all clear no invented conflicts");
  ok(MainActivity.detectConflicts(new HashMap<>(),"",0,"","","").isEmpty(),"unknown = no claim");
  Map<String,String>bad=new HashMap<>(good);bad.put("mod_staged","2");bad.put("zygisk","0");
  bad.put("dup_ids","lsposed,");bad.put("bad_ids","weird,");bad.put("data_pct","95");
  bad.put("selinux","Permissive");bad.put("mod_disabled","3");
  java.util.List<MainActivity.Conflict>cs=MainActivity.detectConflicts(bad,"",0,"","","");
  eq(cs.size(),7,"conflict count");
  ok(cs.stream().anyMatch(c->c.id.equals("staged_stacked")&&c.sev==2),"stacked danger");
  ok(cs.stream().anyMatch(c->c.id.equals("zygisk_off")&&c.action.equals("zygisk_on")),"zygisk suggestion wired");
  ok(cs.stream().anyMatch(c->c.id.equals("dup_ids")),"dup ids");
  // confirm-boot + suspect
  java.util.List<MainActivity.Conflict>cf=MainActivity.detectConflicts(good,"Enabled foo",2,"","","foo");
  ok(cf.stream().anyMatch(c->c.id.equals("confirm_boot")),"confirm conflict");
  ok(cf.stream().anyMatch(c->c.id.equals("disable_suspect")),"suspect disable offered");
  // root denied / crash / denylist off
  Map<String,String>denied=new HashMap<>();denied.put("uid","denied");
  ok(MainActivity.detectConflicts(denied,"",0,"","2027 crash","").stream().anyMatch(c->c.id.equals("root_denied")),"root denied");
  Map<String,String>dl=new HashMap<>(good);dl.put("denylist","Denylist is not enforced");
  ok(MainActivity.detectConflicts(dl,"",0,"","","").stream().anyMatch(c->c.id.equals("denylist_off")),"denylist off info");
  // dismiss by signature, changed state reappears
  java.util.Set<String>dismissed=new HashSet<>();dismissed.add(cs.get(0).sig());
  eq(MainActivity.visibleConflicts(cs,dismissed).size(),cs.size()-1,"dismiss hides one");
  // --- migration checks ---
  Map<String,String>mig=new HashMap<>(good);mig.put("mod_total","4");mig.put("sleek_allowed","1");
  mig.put("battery","80");mig.put("boot_img","init_boot.img");
  ok(MainActivity.migCanProceed(MainActivity.migChecks(mig,true,true,0)),"mig checks pass");
  ok(!MainActivity.migCanProceed(MainActivity.migChecks(mig,true,false,0)),"sleek not allowed = fail");
  ok(!MainActivity.migCanProceed(MainActivity.migChecks(mig,true,true,1)),"pending change = fail");
  Map<String,String>migWarn=new HashMap<>(mig);migWarn.put("boot_img","");migWarn.put("battery","10");
  ok(MainActivity.migCanProceed(MainActivity.migChecks(migWarn,false,true,0)),"warns do not block");
  Map<String,String>migNoRoot=new HashMap<>(mig);migNoRoot.put("uid","1000");
  ok(!MainActivity.migCanProceed(MainActivity.migChecks(migNoRoot,true,true,0)),"no root = fail");
  // migration test per item
  Map<String,String>base=new HashMap<>();base.put("magisk_v","27.0");base.put("zygisk","1");
  base.put("mod_enabled","3");base.put("mod_disabled","1");base.put("su_allowed","2");
  base.put("denylist_n","1");base.put("settings_n","5");
  Map<String,String>now=new HashMap<>(base);now.put("uid","0");
  ok(MainActivity.migTestPassed(MainActivity.migTest(base,now,Arrays.asList("a","b"),Arrays.asList("a","b"))),"mig test pass");
  ok(!MainActivity.migTestPassed(MainActivity.migTest(base,now,Arrays.asList("a","b"),Arrays.asList("a"))),"missing module fails test");
  Map<String,String>nowDrop=new HashMap<>(now);nowDrop.put("su_allowed","1");
  ok(!MainActivity.migTestPassed(MainActivity.migTest(base,nowDrop,Arrays.asList("a"),Arrays.asList("a"))),"dropped grant fails test");
  // countdown
  eq(MainActivity.countdownNext(10,false),9,"countdown tick");
  eq(MainActivity.countdownNext(0,false),-1,"countdown fires at zero");
  eq(MainActivity.countdownNext(5,true),-1,"countdown cancel");
  System.out.println(pass+"/"+(pass+fail)+" tests passed");if(fail>0)System.exit(1);
 }
}
