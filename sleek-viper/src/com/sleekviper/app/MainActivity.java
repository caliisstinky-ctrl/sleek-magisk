package com.sleekviper.app;
import android.app.*;import android.content.*;import android.content.pm.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.*;import android.os.*;import android.view.*;import android.widget.*;
import java.io.*;import java.util.*;
/** SleekViper - original Kitsune companion for ViPER module matching + EQ/effects presets.
    Does not bundle upstream ViPER code. DSP runs in the installed ViPER app/module;
    this app keeps presets organized and tells you exactly which module matches. */
public class MainActivity extends Activity{
 SharedPreferences p; LinearLayout root; String tab="Home"; Typeface pop;
 static final int BG=0xFF000000,CARD=0xFF050508,LAV=0xFFA78BFA,PINK=0xFFFF4FD8,MUT=0xFF9A93B8,LINE=0xFF2A2440,GRN=0xFF2EE66B,AMB=0xFFFFC400,RED=0xFFFF3B5C;
 static final String[] BANDS={"31","62","125","250","500","1k","2k","4k","8k","16k"};
 static final String[][] PRESETS={{"Flat","0,0,0,0,0,0,0,0,0,0"},{"Bass Boost","6,5,4,2,0,0,0,0,1,2"},{"V-Shape","5,4,2,0,-1,-1,0,2,4,5"},{"Vocal","-2,-1,0,2,4,4,3,2,1,0"},{"Night","3,2,1,0,0,0,-1,-2,-3,-4"},{"Podcast","-4,-3,-1,1,3,4,4,3,1,-1"},{"Treble","0,0,0,0,0,1,2,4,5,6"},{"Warm","4,3,2,1,0,0,0,-1,-2,-2"}};
 static final String[][] FX={{"ViPER Bass","Low-end weight, Natural / Pure / Subwoofer feel"},{"ViPER Clarity","Detail and air without harshness"},{"Field Surround","Wider stage, colorful music"},{"Stereo Imager","3-band width control"},{"Reverberation","Room size and decay"},{"Compressor","Even out loud/quiet parts"},{"Limiter","Ceiling so peaks never clip"},{"Tube Simulator","Warm harmonic glow"}};
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("sleekviper",0);
  try{pop=Typeface.createFromAsset(getAssets(),"fonts/poppins_regular.ttf");}catch(Exception e){pop=Typeface.DEFAULT;}
  ScrollView sv=new ScrollView(this);sv.setBackgroundColor(BG);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(14),dp(18),dp(28));sv.addView(root);setContentView(sv);render();}
 TextView tv(String s,int sp,int c){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);t.setTypeface(pop);return t;}
 void add(View v){root.addView(v);}
 void gap(int h){View v=new View(this);v.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(h)));add(v);}
 void hair(){View v=new View(this);v.setBackgroundColor(LINE);v.setLayoutParams(new LinearLayout.LayoutParams(-1,1));add(v);}
 LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(16),dp(14),dp(16),dp(14));
  GradientDrawable g=new GradientDrawable();g.setColor(CARD);g.setCornerRadius(dp(14));g.setStroke(1,LINE);c.setBackground(g);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(10);c.setLayoutParams(lp);add(c);return c;}
 Button btn(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setTextColor(primary?0xFF0B0618:Color.WHITE);b.setTypeface(pop);b.setAllCaps(false);
  GradientDrawable g=new GradientDrawable();g.setColor(primary?LAV:0xFF120A24);g.setCornerRadius(dp(20));if(!primary)g.setStroke(1,LINE);b.setBackground(g);return b;}
 Switch sw(String key,boolean def){Switch s=new Switch(this);s.setChecked(p.getBoolean(key,def));
  s.setOnCheckedChangeListener((v,c)->p.edit().putBoolean(key,c).apply());return s;}
 void row(LinearLayout c,String title,String sub,View right){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(8),0,dp(8));
  LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.addView(tv(title,15,Color.WHITE));if(sub!=null)col.addView(tv(sub,12,MUT));
  r.addView(col,new LinearLayout.LayoutParams(0,-2,1));if(right!=null)r.addView(right);c.addView(r);}
 SeekBar seek(int val,int max,java.util.function.IntConsumer cb){SeekBar s=new SeekBar(this);s.setMax(max);s.setProgress(val);
  s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar sb,int pr,boolean u){if(u)cb.accept(pr);}
   public void onStartTrackingTouch(SeekBar sb){}public void onStopTrackingTouch(SeekBar sb){}});return s;}
 String pkgVer(String pkg){try{PackageInfo i=getPackageManager().getPackageInfo(pkg,0);return i.versionName;}catch(Exception e){return null;}}
 void render(){root.removeAllViews();
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  top.addView(tv("狐  SleekViper",20,Color.WHITE),new LinearLayout.LayoutParams(0,-2,1));top.addView(tv("K I T S U N E",11,LAV));add(top);gap(4);hair();
  LinearLayout tabs=new LinearLayout(this);tabs.setPadding(0,dp(10),0,dp(2));
  for(String t:new String[]{"Home","EQ","Effects","Module","Settings"}){Button b=btn(t,t.equals(tab));b.setTextSize(13);
   b.setOnClickListener(v->{tab=t;render();});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(42),1);lp.rightMargin=dp(6);tabs.addView(b,lp);}
  add(tabs);
  if(tab.equals("Home"))home();else if(tab.equals("EQ"))eq();else if(tab.equals("Effects"))fx();else if(tab.equals("Module"))module();else settings();}
 void home(){gap(10);add(tv("狐",64,LAV));add(tv("K I T S U N E   S O U N D",13,MUT));gap(8);
  LinearLayout c=card();row(c,"Master","Presets + effects profile",sw("master",true));hair();
  row(c,"Active preset",p.getString("preset","Flat"),null);hair();
  String v=pkgVer("com.vipercn.viper4android_v2");if(v==null)v=pkgVer("com.pittvandewitt.viperfx");
  row(c,"ViPER app",v!=null?("Installed "+v):"Not found — see Module tab",null);hair();
  row(c,"Module match","RE-AIDL app ↔ RE-AIDL module · RE app ↔ RE module",null);
  Button b=btn("Check module match",true);b.setOnClickListener(x->{tab="Module";render();});gap(12);add(b);
  Button e=btn("Open EQ",false);e.setOnClickListener(x->{tab="EQ";render();});gap(8);add(e);
  add(tv("\nClean layout: Home = status, EQ = bands + presets, Effects = one card each, Module = matching + install handoff, Settings = only real options.",12,MUT));}
 int band(int i){return p.getInt("band"+i,0);}
 void eq(){add(tv("\n10-band EQ  (-12 to +12 dB)",17,Color.WHITE));
  LinearLayout c=card();
  for(int i=0;i<10;i++){final int idx=i;TextView lab=tv(BANDS[i]+" Hz   "+(band(i)>0?"+":"")+band(i)+" dB",13,Color.WHITE);c.addView(lab);
   c.addView(seek(band(i)+12,24,v->{p.edit().putInt("band"+idx,v-12).putString("preset","Custom").apply();lab.setText(BANDS[idx]+" Hz   "+(v-12>0?"+":"")+(v-12)+" dB");}));}
  add(tv("\nPresets",16,Color.WHITE));
  for(String[] pr:PRESETS){Button b=btn(pr[0],pr[0].equals(p.getString("preset","Flat")));b.setOnClickListener(x->{String[] vs=pr[1].split(",");
    SharedPreferences.Editor ed=p.edit();for(int i=0;i<10;i++)ed.putInt("band"+i,Integer.parseInt(vs[i]));ed.putString("preset",pr[0]).apply();render();});
   gap(8);add(b);}
  Button share=btn("Share / copy preset",false);share.setOnClickListener(x->{StringBuilder s=new StringBuilder("SleekViper preset: "+p.getString("preset","Flat")+"\n");
   for(int i=0;i<10;i++)s.append(BANDS[i]).append("Hz ").append(band(i)).append("dB  ");
   ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("preset",s.toString()));
   Toast.makeText(this,"Preset copied",0).show();});gap(12);add(share);}
 void fx(){add(tv("\nEffects — one card, one job",17,Color.WHITE));
  for(String[] f:FX){String key="fx_"+f[0];LinearLayout c=card();row(c,f[0],f[1],sw(key,false));
   TextView lab=tv("Amount "+p.getInt(key+"_amt",50)+"%",12,MUT);c.addView(lab);
   c.addView(seek(p.getInt(key+"_amt",50),100,v->{p.edit().putInt(key+"_amt",v).apply();lab.setText("Amount "+v+"%");}));}
  add(tv("\nToggles/amounts save instantly. Apply the same values in ViPER — SleekViper keeps the clean profile so settings never get lost in a cluster menu.",12,MUT));}
 void module(){add(tv("\nModule matching",17,Color.WHITE));
  LinearLayout c=card();
  row(c,"ViPER4Android 2.1.2 app","Use RE-AIDL module v2.1.1+ (or RE module, same family)",null);hair();
  row(c,"Legacy ViPERFX app","Use legacy ViPERFX module only — do not mix families",null);hair();
  row(c,"Install path","Magisk / SleekGisk → Modules → Install from storage → pick module zip → reboot",null);
  String[][] apps={{"com.vipercn.viper4android_v2","ViPER4Android (RE)"},{"com.pittvandewitt.viperfx","ViPERFX legacy"},{"com.sleekmagisk.app","SleekGisk"},{"com.topjohnwu.magisk","Magisk"}};
  LinearLayout d=card();add(tv("",1,BG));
  for(String[] a:apps){String v=pkgVer(a[0]);row(d,a[1],v!=null?("Installed "+v):"Not installed",null);hair();}
  Button root=btn("Check modules with root",true);root.setOnClickListener(x->checkRoot());gap(12);add(root);
  Button g=btn("Open SleekGisk / Magisk",false);g.setOnClickListener(x->{Intent i=getPackageManager().getLaunchIntentForPackage("com.sleekmagisk.app");
   if(i==null)i=getPackageManager().getLaunchIntentForPackage("com.topjohnwu.magisk");
   if(i!=null)startActivity(i);else Toast.makeText(this,"Magisk/SleekGisk not found",0).show();});gap(8);add(g);
  Button pick=btn("Pick module zip",false);pick.setOnClickListener(x->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/zip");i.addCategory(Intent.CATEGORY_OPENABLE);
   try{startActivityForResult(i,7);}catch(Exception e){Toast.makeText(this,"No file picker",0).show();}});gap(8);add(pick);
  add(tv("\n"+p.getString("rootcheck","Root check not run yet. It only lists /data/adb/modules names — nothing is changed."),12,MUT));}
 void checkRoot(){new Thread(()->{String out;try{java.lang.Process pr=Runtime.getRuntime().exec(new String[]{"su","-c","ls /data/adb/modules"});
   BufferedReader r=new BufferedReader(new InputStreamReader(pr.getInputStream()));StringBuilder s=new StringBuilder();String l;
   while((l=r.readLine())!=null)s.append(l).append("  ");pr.waitFor();out=s.length()>0?("Modules: "+s):"No modules listed / root denied.";
  }catch(Exception e){out="Root check failed: "+e.getMessage();}
  p.edit().putString("rootcheck",out).apply();runOnUiThread(this::render);}).start();
  Toast.makeText(this,"Checking… grant su if asked",0).show();}
 protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);
  if(req==7&&res==RESULT_OK&&data!=null){p.edit().putString("rootcheck","Picked: "+data.getData()+"\nNow install it in Magisk/SleekGisk → Modules → Install from storage, then reboot.").apply();render();}}
 void settings(){add(tv("\nSettings",17,Color.WHITE));LinearLayout c=card();
  row(c,"Master profile","Home master switch",sw("master",true));hair();
  row(c,"Remember preset","EQ preset persists",sw("remember",true));hair();
  row(c,"Simple themes","Lavender (default) · Pink foxfire",sw("pink",false));
  Button reset=btn("Reset EQ + effects",false);reset.setOnClickListener(x->{SharedPreferences.Editor e=p.edit();
   for(int i=0;i<10;i++)e.putInt("band"+i,0);e.putString("preset","Flat");e.apply();Toast.makeText(this,"Reset to Flat",0).show();render();});gap(12);add(reset);
  add(tv("\nSleekViper v0.1.0 by Cali. Original companion UI — upstream ViPER DSP/app remains its authors' work (GPL-3.0). No INTERNET permission.",12,MUT));}
}
