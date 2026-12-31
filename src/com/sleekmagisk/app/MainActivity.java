package com.sleekmagisk.app;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.Uri;import android.os.*;import android.view.*;import android.widget.*;import android.animation.*;
import java.io.*;import java.util.*;import java.util.concurrent.*;
public class MainActivity extends Activity{
 int BG=0xFF000000,CARD=0xFF120A24,TXT=0xFFF5F0FF,MUT=0xFFE8B7FF,ACC=0xFFA86BFF,PINK=0xFFFF6BCE;Typeface poppins;Typeface font(){if(poppins==null){try{poppins=Typeface.createFromAsset(getAssets(),"fonts/poppins_regular.ttf");}catch(Exception e){poppins=Typeface.DEFAULT;}}return poppins;}
 SharedPreferences p;LinearLayout root,content,nav;String tab="Home";TextView status;ScrollView scrollView;ExecutorService ex=Executors.newSingleThreadExecutor();
 // Shared root state across tabs/rebuilds (static survives activity recreation; fresh process = not checked)
 static Boolean rootGranted=null;static String rootLabel="Root: not checked yet";
 java.util.List<Button> gatedBtns=new java.util.ArrayList<>();java.util.List<String> gatedBase=new java.util.ArrayList<>();java.util.List<Boolean> gatedExtra=new java.util.ArrayList<>();int showGen=0;
 void setRootState(Boolean granted,String label){rootGranted=granted;rootLabel=label;if(status!=null){status.setText(label);status.setTextColor(Boolean.TRUE.equals(granted)?0xFF69F0AE:Boolean.FALSE.equals(granted)?0xFFFF8A80:0xFFFFC107);}for(int i=0;i<gatedBtns.size();i++)applyGate(gatedBtns.get(i),gatedBase.get(i),gatedExtra.get(i));}
 void applyGate(Button b,String base,boolean extra){boolean ok=extra&&Boolean.TRUE.equals(rootGranted);b.setEnabled(ok);b.setAlpha(ok?1f:0.45f);b.setText(ok?base:base+" 🔒");b.setTextColor(ok?Color.WHITE:MUT);}
 Button gate(Button b){return gate(b,true);}Button gate(Button b,boolean extra){gatedBtns.add(b);gatedBase.add(b.getText().toString());gatedExtra.add(extra);applyGate(b,b.getText().toString(),extra);return b;}
 // Pure logic (unit-tested): su failure must never parse as a module
 static boolean looksLikeSuFailure(String o){if(o==null)return true;String t=o.trim();return t.isEmpty()||t.startsWith("su failed")||t.contains("Cannot run program")||t.contains("error=2")||t.contains("Permission denied")||t.startsWith("Timed out");}
 static java.util.List<String> moduleBlocks(String o){java.util.List<String>out=new java.util.ArrayList<>();if(o==null||!o.contains("==="))return out;for(String block:o.split("===")){if(block.trim().isEmpty())continue;String[]lines=block.trim().split("\n");String id=lines[0].trim();if(!id.matches("[A-Za-z0-9._-]+"))continue;boolean hasProp=false;for(String l:lines)if(l.startsWith("name=")||l.startsWith("version=")||l.startsWith("state="))hasProp=true;if(hasProp)out.add(block);}return out;}
 static String compatWhy(boolean okApi,boolean okBrand,boolean okArch,boolean okRoot){if(okApi&&okBrand&&okArch&&okRoot)return "Compatible with this phone (local check)";StringBuilder b=new StringBuilder("Incompatible:");if(!okApi)b.append(" Android API too low.");if(!okBrand)b.append(" wrong brand/ROM.");if(!okArch)b.append(" wrong arch.");if(!okRoot)b.append(" root method mismatch.");return b.toString();}
 static boolean repoMatches(String query,String... fields){if(query==null||query.trim().isEmpty())return true;String q=query.trim().toLowerCase();for(String f:fields)if(f!=null&&f.toLowerCase().contains(q))return true;return false;}
 // Magisk mask palette (teal/yellow/orange/blue/pink) blended into Phantom Violet; original implementation
 int[] MAGISK={0xFF0FA3A3,0xFF42A5F5,0xFF8B5CF6,0xFFEC407A,0xFFFF7043,0xFFFFC107};
 int[] KSU={0xFF111111,0xFF3A3A3A,0xFFF5F5F5,0xFF9E9E9E};
 int[] APATCH={0xFF2E7D32,0xFF66BB6A,0xFFA5D6A7,0xFF1B5E20};
 int[] PHANTOM={0xFF8B5CF6,0xFF6D28D9,0xFFEC4899,0xFF312E81};
 int[] palette=MAGISK;String paletteSrc="Magisk mask palette";ValueAnimator fadeAnim;FadeView fadeView;
 int[] activePalette(){int m=Math.max(0,Math.min(3,p.getInt("palette",0)));return m==1?PHANTOM:m==2?KSU:m==3?APATCH:palette;}
 // Extract dominant saturated colors from installed Magisk icon; fallback to mask palette
 int[] extractIconColors(){try{android.graphics.drawable.Drawable d=getPackageManager().getApplicationIcon("com.topjohnwu.magisk");
  Bitmap bm=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);Canvas cv=new Canvas(bm);d.setBounds(0,0,64,64);d.draw(cv);
  java.util.Map<Integer,Integer>cnt=new java.util.HashMap<>();
  for(int y=0;y<64;y+=2)for(int x=0;x<64;x+=2){int c=bm.getPixel(x,y);if(Color.alpha(c)<200)continue;
   float[]hsv=new float[3];Color.colorToHSV(c,hsv);if(hsv[1]<0.35f||hsv[2]<0.25f)continue;
   int q=Color.rgb(Color.red(c)&0xE0,Color.green(c)&0xE0,Color.blue(c)&0xE0);cnt.put(q,cnt.getOrDefault(q,0)+1);}
  java.util.List<java.util.Map.Entry<Integer,Integer>>l=new java.util.ArrayList<>(cnt.entrySet());
  l.sort((a,b)->b.getValue()-a.getValue());java.util.List<Integer>out=new java.util.ArrayList<>();
  for(java.util.Map.Entry<Integer,Integer>e:l){boolean near=false;for(int o:out){if(Math.abs(Color.red(o)-Color.red(e.getKey()))+Math.abs(Color.green(o)-Color.green(e.getKey()))+Math.abs(Color.blue(o)-Color.blue(e.getKey()))<90)near=true;}
   if(!near)out.add(e.getKey());if(out.size()>=6)break;}
  if(out.size()>=3){paletteSrc="Extracted from installed Magisk icon";int[]r=new int[out.size()];for(int i=0;i<r.length;i++)r[i]=out.get(i);return r;}
 }catch(Exception ignored){}paletteSrc="Magisk mask palette (Magisk app not found)";return MAGISK;}
 class FadeView extends View{float phase=0;FadeView(Context c){super(c);}
  protected void onMeasure(int w,int h){int desiredH=dp(132);int mh=MeasureSpec.getMode(h)==MeasureSpec.EXACTLY?MeasureSpec.getSize(h):Math.min(desiredH,MeasureSpec.getMode(h)==MeasureSpec.AT_MOST?MeasureSpec.getSize(h):desiredH);setMeasuredDimension(MeasureSpec.getMode(w)==MeasureSpec.UNSPECIFIED?dp(360):MeasureSpec.getSize(w),mh);}
  protected void onDraw(Canvas cv){super.onDraw(cv);int[]pal=activePalette();int n=pal.length;
   Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);
   pt.setShader(new LinearGradient(0,0,getWidth(),getHeight(),new int[]{BG,CARD,BG},null,Shader.TileMode.CLAMP));
   cv.drawRect(0,0,getWidth(),getHeight(),pt);
   // thin animated mask-fade accent strip (top) + hairline (bottom)
   int[]cols=new int[n+1];for(int i=0;i<=n;i++)cols[i]=pal[(i+(int)(phase*n))%n];
   float shift=(phase*n)%1f;Paint strip=new Paint(Paint.ANTI_ALIAS_FLAG);
   strip.setShader(new LinearGradient(-getWidth()*shift,0,getWidth()*(1-shift),0,cols,null,Shader.TileMode.CLAMP));
   cv.drawRect(0,0,getWidth(),dp(3),strip);
   Paint glow=new Paint(Paint.ANTI_ALIAS_FLAG);glow.setShader(new RadialGradient(getWidth()*0.88f,0,dp(150),new int[]{(ACC&0x00FFFFFF)|0x38000000,0x00000000},null,Shader.TileMode.CLAMP));
   cv.drawRect(0,0,getWidth(),getHeight(),glow);
   if(p.getInt("theme",0)==0){Paint petal=new Paint(Paint.ANTI_ALIAS_FLAG);for(int i=0;i<14;i++){float px=(i*73+((phase*40+i*17)%60))%Math.max(1,getWidth());float py=(i*37)%Math.max(1,getHeight());petal.setColor(i%2==0?0x55FF6BCE:0x44E8B7FF);cv.save();cv.rotate(i*24,px,py);cv.drawOval(px,py,px+dp(9),py+dp(5),petal);cv.restore();}}
   Paint line=new Paint();line.setColor(0x338B5CF6);cv.drawRect(dp(18),getHeight()-dp(1),getWidth()-dp(18),getHeight(),line);}}
 void startFade(){stopFade();if(fadeView==null||!p.getBoolean("fancy_fade",true))return;
  fadeAnim=ValueAnimator.ofFloat(0f,1f);fadeAnim.setDuration(9000);fadeAnim.setRepeatCount(ValueAnimator.INFINITE);
  fadeAnim.setInterpolator(new android.view.animation.LinearInterpolator());
  fadeAnim.addUpdateListener(a->{fadeView.phase=(float)a.getAnimatedValue();fadeView.invalidate();});fadeAnim.start();}
 void stopFade(){if(fadeAnim!=null){fadeAnim.cancel();fadeAnim=null;}}
 public void onConfigurationChanged(android.content.res.Configuration nc){super.onConfigurationChanged(nc);String t=tab;build();show(t);}
 protected void onDestroy(){stopFade();ex.shutdownNow();super.onDestroy();}
 protected void onPause(){stopFade();super.onPause();}
 protected void onResume(){super.onResume();startFade();}
 static boolean autoChecked=false;
 GradientDrawable gradBg(int r){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,p.getInt("theme",0)==0?new int[]{0xFFFF6BCE,0xFFA86BFF}:new int[]{ACC,0xFF6D28D9});g.setCornerRadius(dp(r));g.setStroke(dp(1),0x55FFFFFF);return g;}
 String[][] THEMES={
  {"Sleek 🦊","#000000","#120A24","#FF6BCE","#E8B7FF"},
  {"Phantom Violet","#000000","#120A24","#8B5CF6","#B8A8D8"},
  {"Magisk Mask Fade","#000000","#0B1220","#0FA3A3","#A8C8D8"},
  {"AMOLED Pure","#000000","#0A0A0A","#F5F0FF","#9E9E9E"},
  {"Material You Monet","#0B0F14","#16202B","#7DD3FC","#A8BCD8"},
  {"Violet Glass","#050208","#1A1033","#A78BFA","#C4B5FD"},
  {"Sunset Mask","#0D0508","#241016","#FF7043","#D8A8B8"},
  {"Dracula","#282A36","#343746","#BD93F9","#B8BAD8"},
  {"Nord","#2E3440","#3B4252","#88C0D0","#A8BCD0"},
  {"Catppuccin Mocha","#1E1E2E","#313244","#CBA6F7","#B8B8D8"},
  {"Tokyo Night","#1A1B26","#24283B","#7AA2F7","#A8B8D8"}};
 protected void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("sleek",0);palette=extractIconColors();applyTheme();build();show("Home");}
 void applyTheme(){int i=Math.max(0,Math.min(THEMES.length-1,p.getInt("theme",0)));BG=Color.parseColor(THEMES[i][1]);CARD=Color.parseColor(THEMES[i][2]);ACC=Color.parseColor(THEMES[i][3]);MUT=Color.parseColor(THEMES[i][4]);if(i==4&&Build.VERSION.SDK_INT>=31){try{ACC=getColor(android.R.color.system_accent1_200);CARD=getColor(android.R.color.system_neutral1_900);MUT=getColor(android.R.color.system_accent2_200);}catch(Exception ignored){}}}
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));g.setStroke(dp(1),0x2E8B5CF6);return g;}
 TextView tv(String s,int sz,int col,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sz);t.setTextColor(col);t.setTypeface(font());t.setPadding(dp(2),dp(2),dp(2),dp(2));t.setLineSpacing(dp(2),1.05f);return t;}
 Button btn(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);b.setTypeface(font());b.setTextColor(primary?Color.WHITE:TXT);b.setBackground(primary?gradBg(14):bg(CARD,14));b.setPadding(dp(16),dp(12),dp(16),dp(12));b.setMinHeight(dp(52));LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.setMargins(0,dp(4),0,dp(4));b.setLayoutParams(l);return b;}
 LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setBackground(bg(CARD,18));c.setPadding(dp(18),dp(16),dp(18),dp(16));LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.setMargins(dp(16),dp(6),dp(16),dp(6));c.setLayoutParams(l);return c;}
 void build(){stopFade();root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);
  FrameLayout hero=new FrameLayout(this);hero.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));fadeView=new FadeView(this);
  hero.addView(fadeView,new FrameLayout.LayoutParams(-1,dp(132)));
  LinearLayout head=new LinearLayout(this);head.setOrientation(1);head.setMinimumHeight(dp(132));head.setPadding(dp(20),dp(18),dp(20),dp(12));
  LinearLayout titleRow=new LinearLayout(this);titleRow.setGravity(Gravity.CENTER_VERTICAL);TextView heart=tv(" ♥",14,PINK,true);titleRow.addView(tv(p.getInt("theme",0)==0?"🦊 ":"",22,TXT,false));titleRow.addView(tv("SleekGisk",26,TXT,true));titleRow.addView(heart);head.addView(titleRow);TextView sub=tv(p.getInt("theme",0)==0?"Sleek root manager  •  v0.5.0":"Companion  •  v0.5.0",14,MUT,false);sub.setTypeface(font());head.addView(sub);
  status=tv(rootLabel,13,Boolean.TRUE.equals(rootGranted)?0xFF69F0AE:Boolean.FALSE.equals(rootGranted)?0xFFFF8A80:0xFFFFC107,true);status.setBackground(bg(0x66000000,12));status.setShadowLayer(dp(2),0,dp(1),0xFF000000);LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-2,-2);slp.setMargins(0,dp(6),0,dp(2));status.setLayoutParams(slp);head.addView(status);
  // palette swatches
  LinearLayout sw=new LinearLayout(this);sw.setPadding(dp(2),dp(8),dp(2),dp(0));sw.setGravity(Gravity.CENTER_VERTICAL);
  for(int c:activePalette()){View dot=new View(this);GradientDrawable gd=new GradientDrawable();gd.setShape(GradientDrawable.OVAL);gd.setColor(c);gd.setStroke(dp(1),0x66FFFFFF);dot.setBackground(gd);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(10),dp(10));lp.setMargins(dp(2),0,dp(2),0);sw.addView(dot,lp);}
  int palMode=Math.max(0,Math.min(3,p.getInt("palette",0)));TextView ps=tv("  "+(palMode==0?paletteSrc:palMode==1?"Phantom Violet palette":palMode==2?"KernelSU mono palette":"APatch green palette"),11,MUT,false);sw.addView(ps);head.addView(sw);
  hero.addView(head,new FrameLayout.LayoutParams(-1,-2));root.addView(hero);startFade();
  scrollView=new ScrollView(this);ScrollView sv=scrollView;content=new LinearLayout(this);content.setOrientation(1);content.setPadding(0,dp(6),0,dp(24));sv.addView(content);root.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
  nav=new LinearLayout(this);nav.setBackgroundColor(BG);nav.setPadding(dp(6),dp(6),dp(6),dp(10));
  String[][] tabs={{"⌂","Home"},{"▤","Modules"},{"◎","Repos"},{"⚿","Superuser"},{"›_","Terminal"},{"⚙","Settings"},{"▦","Misc"}};
  boolean narrow=getResources().getDisplayMetrics().widthPixels<dp(380);
  for(String[] t:tabs){Button b=new Button(this);b.setText(narrow?t[0]:t[0]+"\n"+t[1]);b.setTag(t[1]);b.setAllCaps(false);b.setTypeface(font());b.setTextSize(narrow?16:11);b.setTextColor(MUT);b.setBackground(bg(BG,14));b.setPadding(dp(2),dp(6),dp(2),dp(6));b.setMinHeight(dp(54));b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));b.setOnClickListener(v->show(t[1]));nav.addView(b);}
  root.addView(nav);setContentView(root);}
 void show(String t){tab=t;showGen++;gatedBtns.clear();gatedBase.clear();gatedExtra.clear();content.removeAllViews();for(int i=0;i<nav.getChildCount();i++){Button b=(Button)nav.getChildAt(i);boolean sel=t.equals(b.getTag());b.setBackground(sel?bg(0xFF241547,14):bg(BG,14));b.setTextColor(sel?TXT:MUT);}
  if(t.equals("Home"))home();else if(t.equals("Misc"))device();else if(t.equals("Modules"))modules();else if(t.equals("Repos"))repos();else if(t.equals("Superuser"))superuser();else if(t.equals("Terminal"))terminal();else settings();}
 void home(){LinearLayout c=card();c.addView(tv("Magisk",20,TXT,true));TextView info=tv("Checking…",14,MUT,false);c.addView(info);
  Button check=btn("Check root / Magisk",true);check.setOnClickListener(v->run("id; magisk -v 2>/dev/null; magisk -V 2>/dev/null; getprop ro.build.version.release; uname -r",o->{info.setText(o.trim().isEmpty()?"No su / Magisk response. Grant root to SleekGisk in Magisk, then retry.":o);setRootState(o.contains("uid=0"),o.contains("uid=0")?"Root: granted ✓":"Root: not granted / not detected");}));c.addView(check);content.addView(c);info.setText("Tap Check root when ready — SleekGisk never spawns su on launch.");
  LinearLayout r=card();r.addView(tv("Reboot",18,TXT,true));String[][] opts={{"Reboot","reboot"},{"Recovery","reboot recovery"},{"Bootloader","reboot bootloader"},{"Safe mode note",""}};
  LinearLayout grid=null;for(int i=0;i<opts.length;i++){String[] o=opts[i];if(i%2==0){grid=new LinearLayout(this);r.addView(grid);}Button b=btn(o[0],false);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(0,-2,1);bl.setMargins(i%2==0?0:dp(4),dp(4),i%2==0?dp(4):0,dp(4));b.setLayoutParams(bl);if(!o[1].isEmpty())gate(b);b.setOnClickListener(v->{if(o[1].isEmpty())toast("Safe mode: use Magisk app / hardware keys. Not faked here.");else confirm(o[0]+" now?","Root command: "+o[1],()->run(o[1],x->toast(x)));});grid.addView(b);}r.addView(tv(Boolean.TRUE.equals(rootGranted)?"Root granted — reboot actions enabled.":"Greyed: needs root. Grant SleekGisk in Magisk, then Check root.",12,MUT,false));content.addView(r);
  LinearLayout inf=card();inf.addView(tv("Install / patch",18,TXT,true));inf.addView(tv("Boot patching, OTA install, Zygisk and DenyList configuration stay in official Magisk — this companion does not patch images or configure hiding/bypass. Module ZIP install is in Modules.",14,MUT,false));content.addView(inf);
  LinearLayout lg=card();lg.addView(tv("Logs",18,TXT,true));TextView lv=tv("Tap load",13,MUT,false);Button lb=gate(btn("Load Magisk log tail",false));lb.setOnClickListener(v->run("tail -n 60 /data/adb/magisk.log 2>/dev/null || tail -n 60 /cache/magisk.log 2>/dev/null || echo No readable log",o->lv.setText(o)));lg.addView(lb);lg.addView(lv);content.addView(lg);
  LinearLayout a=card();a.addView(tv("About / credit",18,TXT,true));a.addView(tv("Original companion redesign inspired by Magisk (topjohnwu, GPL-3.0). No Magisk code/assets copied. This app does not hide root, bypass integrity, or replace Magisk — keep official Magisk installed for patching/policy. Online module repo was removed from Magisk app in v24+; modules are installed from ZIP/files now.",14,MUT,false));content.addView(a);content.addView(migrationCard());}
 void modules(){LinearLayout top=card();top.addView(tv("Modules",20,TXT,true));top.addView(tv("/data/adb/modules — changes apply after reboot.",13,MUT,false));
  Button inst=gate(btn("Install module ZIP",true));inst.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/zip","application/octet-stream"});i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,42);});top.addView(inst);
  Button ref=btn("Refresh",false);ref.setOnClickListener(v->show("Modules"));top.addView(ref);content.addView(top);
  TextView load=tv("Loading modules (needs root grant)…",14,MUT,false);content.addView(load);
  final int gen=showGen;run("for d in /data/adb/modules/*/; do [ -d \"$d\" ] || continue; echo \"===$(basename $d)\"; cat \"$d/module.prop\" 2>/dev/null; [ -f \"$d/disable\" ] && echo state=disabled || echo state=enabled; [ -f \"$d/remove\" ] && echo pending=remove; [ -f \"$d/action.sh\" ] && echo action=yes; [ -d \"$d/webroot\" ] && echo webui=yes; done; echo __SLEEK_MODULES_OK__",o->{if(gen!=showGen)return;content.removeView(load);boolean suOk=o.contains("__SLEEK_MODULES_OK__");String clean=o.replace("__SLEEK_MODULES_OK__","");java.util.List<String>blocks=moduleBlocks(clean);
   if(!suOk||looksLikeSuFailure(clean)&&blocks.isEmpty()){setRootState(false,"Root: not granted / not detected");LinearLayout e=card();e.addView(tv("No modules to show",17,TXT,true));e.addView(tv("Root not granted / su not available, so /data/adb/modules cannot be read. Grant SleekGisk in Magisk, then Refresh. Greyed actions need root.",14,MUT,false));if(!clean.trim().isEmpty())e.addView(tv(clean.trim(),12,MUT,false));content.addView(e);return;}
   setRootState(true,"Root: granted ✓");if(blocks.isEmpty()){LinearLayout e=card();e.addView(tv("No modules installed",17,TXT,true));e.addView(tv("Root works, /data/adb/modules is empty. Install a module ZIP above.",14,MUT,false));content.addView(e);return;}
   for(String block:blocks){String[] lines=block.trim().split("\n");String id=lines[0].trim();Map<String,String>m=new HashMap<>();for(String l:lines){int e=l.indexOf('=');if(e>0)m.put(l.substring(0,e).trim(),l.substring(e+1).trim());}
    LinearLayout c=card();c.addView(tv(m.getOrDefault("name",id),18,TXT,true));c.addView(tv(id+"  •  "+m.getOrDefault("version","")+"  •  "+m.getOrDefault("author",""),13,MUT,false));
    c.addView(tv(m.getOrDefault("description",""),14,MUT,false));boolean dis="disabled".equals(m.get("state"));c.addView(tv(dis?"Disabled":"Enabled",13,dis?PINK:ACC,true));
    LinearLayout row=new LinearLayout(this);boolean idOk=id.matches("[A-Za-z0-9._-]+");
    Button tog=gate(btn(dis?"Enable":"Disable",true),idOk);tog.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));tog.setOnClickListener(v->confirm((dis?"Enable ":"Disable ")+id+"?","Takes effect after reboot.",()->run(dis?"rm -f '/data/adb/modules/"+id+"/disable'":"touch '/data/adb/modules/"+id+"/disable'",x->show("Modules"))));row.addView(tog);
    Button rem=gate(btn("Remove",false),idOk);rem.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));rem.setOnClickListener(v->confirm("Remove "+id+"?","Marks module for removal on reboot (Magisk remove flag). No undo here after reboot.",()->run("touch '/data/adb/modules/"+id+"/remove'",x->show("Modules"))));row.addView(rem);if("yes".equals(m.get("action"))){Button act=gate(btn("▶ Action",false),idOk);act.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));act.setOnClickListener(v->confirm("Run action.sh for "+id+"?","Runs module action script as root, output shown.",()->run("sh '/data/adb/modules/"+id+"/action.sh'",x->toast(x.length()>400?x.substring(0,400):x))));row.addView(act);}
    if("yes".equals(m.get("webui")))c.addView(tv("WebUI available in KernelSU/APatch/MMRL managers (webroot/)",12,MUT,false));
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
  Button pre=gate(btn("1 · Run checks",true));pre.setOnClickListener(v->run(PREFLIGHT,o->out.setText(migVerdict(o))));c.addView(pre);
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
  c.addView(tv("✓ Real here: modules install/enable/disable/remove/action, WebUI detect, root shell terminal, su popup+log, read-only policies, denylist status/count (migration), logs, reboot grid, device/root-method detect + compat grey, bundled repo catalog Chinese→English, 11 themes/Monet, migration preflight/backup/verify.\n✓ In SleekGisk fork (unflashed): daemon, boot/init_boot patch, upstream superuser/modules.\n✗ Not yet real: SuList (Delta), App Profile (KernelSU), KPM (APatch), OTA boot streaming, timed-grant UI, live repo fetch (companion no-INTERNET by design), full TTY/ANSI terminal (companion = 1-command shell), policy editing (official/fork owns it).\nBy design, never: root-hiding, DenyList/HMA configuring, integrity/keybox bypass.",13,MUT,false));return c;}
 void device(){LinearLayout c=card();c.addView(tv("Misc — device & root combos",20,TXT,true));
  String model=Build.MODEL,dev=Build.DEVICE,brand=Build.BRAND,rel=Build.VERSION.RELEASE;int api=Build.VERSION.SDK_INT;
  String kernel=System.getProperty("os.version","?");String arch=Build.SUPPORTED_ABIS.length>0?Build.SUPPORTED_ABIS[0]:"?";
  boolean gki=kernel.matches(".*android(12|13|14|15|16)-(5\\.10|5\\.15|6\\.1|6\\.6|6\\.12).*")||kernel.matches(".*(5\\.10|5\\.15|6\\.1|6\\.6|6\\.12)[^ ]*-android.*");
  c.addView(tv(brand+" "+model+" ("+dev+")\nAndroid "+rel+" API "+api+"  •  "+arch+"\nKernel "+kernel+"\nGKI: "+(gki?"detected from kernel string":"not detected (unknown is not impossible)")+"  •  init_boot: "+(api>=33?"likely (A13+)":"boot only likely"),14,MUT,false));
  TextView det=tv("Detecting root method…",14,TXT,false);c.addView(det);content.addView(c);content.addView(migrationCard());content.addView(parityCard());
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
  c.addView(tv("Bundled catalog — offline. Live repo browsing needs INTERNET permission (fork build includes it; companion stays no-INTERNET by default, so no fake live fetch). Chinese descriptions translated to English below, cached/bundled.",13,MUT,false));
  for(String[] r:REPOS)c.addView(tv("• "+r[0]+" — "+r[1],13,MUT,false));
  EditText q=new EditText(this);q.setHint("Search modules…");q.setTextColor(TXT);q.setHintTextColor(MUT);c.addView(q);
  Button go=btn("Search / filter",true);c.addView(go);content.addView(c);
  LinearLayout list=new LinearLayout(this);list.setOrientation(1);content.addView(list);
  Runnable render=()->{list.removeAllViews();String query=q.getText().toString().trim().toLowerCase();int shown=0;
   for(String[] mod:CATALOG){if(!repoMatches(query,mod[0],mod[1],mod[2],mod[3]))continue;shown++;
    int minApi=Integer.parseInt(mod[4].replaceAll("[^0-9]",""));boolean okApi=Build.VERSION.SDK_INT>=minApi;
    boolean okBrand=mod[6].isEmpty()||Build.BRAND.equalsIgnoreCase(mod[6])||Build.MANUFACTURER.equalsIgnoreCase(mod[6]);
    boolean okArch=mod[5].isEmpty()||Arrays.toString(Build.SUPPORTED_ABIS).contains(mod[5]);String curRoot=pkg("com.topjohnwu.magisk")?"Magisk":pkg("me.weishu.kernelsu")?"KSU":pkg("me.bmax.apatch")?"APatch":"";boolean okRoot=curRoot.isEmpty()||mod[3].contains(curRoot);boolean ok=okApi&&okBrand&&okArch&&okRoot;LinearLayout x=card();x.setAlpha(ok?1f:0.45f);
    x.addView(tv(mod[0],17,ok?TXT:MUT,true));x.addView(tv(mod[1]+" → "+mod[2],13,MUT,false));
    x.addView(tv(mod[3]+" • "+mod[4]+" • "+mod[5]+(mod[6].isEmpty()?"":" • "+mod[6]+" only")+"\n"+compatWhy(okApi,okBrand,okArch,okRoot)+(Boolean.TRUE.equals(rootGranted)?"":"\nInstall greyed: needs root."),13,ok?ACC:PINK,false));
    Button ins=gate(btn(ok?"Install (pick ZIP)":"Install anyway (warn)",ok));ins.setOnClickListener(v->confirm(ok?"Install "+mod[0]+"?":"⚠ Incompatible — install anyway?","Compatibility: API "+Build.VERSION.SDK_INT+", "+Build.BRAND+" "+Build.MODEL+", "+(Build.SUPPORTED_ABIS.length>0?Build.SUPPORTED_ABIS[0]:"")+". Pick the module ZIP next; installs via magisk --install-module, reboot after.",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/zip","application/octet-stream"});i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,42);}));x.addView(ins);list.addView(x);}if(shown==0)list.addView(tv("No modules match that search.",15,MUT,false));};
  go.setOnClickListener(v->render.run());q.addTextChangedListener(new android.text.TextWatcher(){public void afterTextChanged(android.text.Editable s){render.run();}public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}});q.setOnEditorActionListener((v,a,e)->{render.run();return true;});render.run();}
 void superuser(){LinearLayout c=card();c.addView(tv("Superuser",20,TXT,true));c.addView(tv("Policy is owned by official Magisk — grant/revoke apps there (newer Magisk: pre-authorize in its Superuser tab). This companion shows the log honestly, it does not fake policy editing.",14,MUT,false));
  Button test=btn("Test su request popup",true);test.setOnClickListener(v->{if(!p.getBoolean("su_popup",true)){toast("Su popup disabled in Settings");return;}Intent i=new Intent(this,SuRequestActivity.class);i.putExtra("package",getPackageName());i.putExtra("uid",android.os.Process.myUid());startActivity(i);});c.addView(test);
  c.addView(tv("Saved policy / prompt log:",15,TXT,true));c.addView(tv(p.getString("su_log","(none yet)"),12,MUT,false));
  TextView log=tv("Loading log…",13,MUT,false);c.addView(log);content.addView(c);
  TextView pol=tv("Loading policies…",13,MUT,false);c.addView(tv("Magisk policies (read-only)",15,TXT,true));c.addView(pol);
  run("magisk --sqlite 'SELECT uid,package_name,policy,until FROM policies;' 2>/dev/null || echo 'No readable policies (root not granted or none set)'",o->pol.setText(o.trim().isEmpty()?"(no policies yet)":o));
  run("ls -lt /data/adb/magisk.log /cache/magisk.log 2>/dev/null; tail -n 80 /data/adb/magisk.log 2>/dev/null || tail -n 80 /cache/magisk.log 2>/dev/null || echo 'No readable Magisk log (root not granted or log elsewhere).'",o->log.setText(o));}
 void terminal(){LinearLayout c=card();c.addView(tv("Terminal",20,TXT,true));
  c.addView(tv("Root shell (one command at a time, output below). Full TTY/ANSI terminal lives in fork v31 base; this is the companion shell.",13,MUT,false));
  EditText cmd=new EditText(this);cmd.setHint("id; magisk -v");cmd.setTextColor(TXT);cmd.setHintTextColor(MUT);cmd.setTypeface(Typeface.MONOSPACE);c.addView(cmd);
  TextView out=tv("$ ready",12,TXT,false);out.setTypeface(Typeface.MONOSPACE);out.setTextIsSelectable(true);
  Button runB=btn("Run as root",true);runB.setOnClickListener(v->{String q=cmd.getText().toString().trim();if(q.isEmpty())return;
   Runnable go=()->{out.setText("$ "+q+"\nrunning…");run(q,o->out.setText("$ "+q+"\n"+o));};
   if(q.matches("(?s).*(\\brm\\b|\\bdd\\b|mkfs|reboot|format).*"))confirm("Run destructive command?",q,go::run);else go.run();});c.addView(runB);
  String[][] quick={{"id + Magisk","id; magisk -v; magisk -V"},{"Modules list","ls /data/adb/modules"},{"Kernel","uname -a; getprop ro.build.fingerprint"},{"Log tail","tail -n 40 /data/adb/magisk.log 2>/dev/null || echo no log"},{"Disk","df -h /data"}};
  for(String[] q:quick){Button b=btn(q[0],false);b.setOnClickListener(v->{cmd.setText(q[1]);runB.performClick();});c.addView(b);}
  c.addView(out);content.addView(c);}
 void rebuildPreservingScroll(String t){int y=scrollView!=null?scrollView.getScrollY():0;build();show(t);if(scrollView!=null)scrollView.post(()->scrollView.scrollTo(0,y));}
 void settings(){LinearLayout c=card();c.addView(tv("Settings",20,TXT,true));c.addView(tv("Appearance — theme",16,TXT,true));
  for(int i=0;i<THEMES.length;i++){final int idx=i;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(2),0,dp(2));
   for(int k=1;k<=3;k++){View dot=new View(this);GradientDrawable gd=new GradientDrawable();gd.setShape(GradientDrawable.OVAL);gd.setColor(Color.parseColor(THEMES[i][k]));gd.setStroke(dp(1),0x55FFFFFF);dot.setBackground(gd);LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(dp(16),dp(16));dl.setMargins(dp(2),0,dp(2),0);row.addView(dot,dl);}
   Button b=btn((p.getInt("theme",0)==i?"● ":"○ ")+THEMES[i][0],p.getInt("theme",0)==i);b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));b.setOnClickListener(v->{p.edit().putInt("theme",idx).apply();applyTheme();rebuildPreservingScroll("Settings");});row.addView(b);c.addView(row);}content.addView(c);c=card();c.addView(tv("Behavior",16,TXT,true));
  c.addView(tv("Confirm before root actions",16,TXT,true));Switch sw=new Switch(this);sw.setText("Always confirm");sw.setTextColor(TXT);sw.setChecked(p.getBoolean("confirm",true));sw.setOnCheckedChangeListener((v,chk)->p.edit().putBoolean("confirm",chk).apply());c.addView(sw);
  c.addView(tv("Superuser popup",16,TXT,true));Switch sp=new Switch(this);sp.setText("Enable Sleek su prompt UI");sp.setTextColor(TXT);sp.setChecked(p.getBoolean("su_popup",true));sp.setOnCheckedChangeListener((v,chk)->p.edit().putBoolean("su_popup",chk).apply());c.addView(sp);c.addView(tv("Companion cannot intercept other apps' su calls alone — Magisk daemon owns that. Prompt/policy/log work; test it in Superuser tab.",13,MUT,false));
  content.addView(c);c=card();c.addView(tv("Fade & palette",16,TXT,true));
  c.addView(tv("Fancy color fade",16,TXT,true));
  Switch ff=new Switch(this);ff.setText("Animated Magisk-mask gradient header/buttons");ff.setTextColor(TXT);ff.setChecked(p.getBoolean("fancy_fade",true));
  ff.setOnCheckedChangeListener((v,chk)->{p.edit().putBoolean("fancy_fade",chk).apply();rebuildPreservingScroll("Settings");});c.addView(ff);
  String[] pals={"Magisk icon / mask","Phantom Violet","KernelSU mono","APatch green"};
  for(int i=0;i<pals.length;i++){final int idx=i;Button b=btn((p.getInt("palette",0)==i?"● ":"○ ")+pals[i],p.getInt("palette",0)==i);
   b.setOnClickListener(v->{p.edit().putInt("palette",idx).apply();rebuildPreservingScroll("Settings");});c.addView(b);}
  c.addView(tv("Palette source: "+paletteSrc+". KernelSU/APatch presets are color inspiration only, original UI.",13,MUT,false));
  c.addView(tv("No hide-root / DenyList / integrity options here by design. Use official Magisk for core settings (Zygisk, update channel, superuser auth).",13,MUT,false));content.addView(c);}
 protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req!=42||res!=RESULT_OK||data==null)return;Uri u=data.getData();if(u==null){toast("No file picked");return;}
  confirm("Install module?","Runs: magisk --install-module <picked zip>. Reboot after.",()->ex.execute(()->{try{File f=new File(getCacheDir(),"module.zip");try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(f)){if(in==null)throw new IOException("Cannot open picked file");byte[]buf=new byte[8192];int n;while((n=in.read(buf))>0)out.write(buf,0,n);}if(f.length()==0)throw new IOException("Picked file is empty");
   String o=execRoot("magisk --install-module '"+f.getAbsolutePath()+"'",120);f.delete();runOnUiThread(()->{toast(o.length()>300?o.substring(0,300):o);show("Modules");});}catch(Exception e){runOnUiThread(()->toast("Install failed: "+e.getMessage()));}}));}
 interface Act{void go();}
 void confirm(String title,String msg,Act a){if(!p.getBoolean("confirm",true)){a.go();return;}new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("Do it",(d,w)->a.go()).setNegativeButton("Cancel",null).show();}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 interface Cb{void done(String o);}
 void run(String cmd,Cb cb){if(ex.isShutdown())return;ex.execute(()->{String o=execRoot(cmd);runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())cb.done(o);});});}
 String execRoot(String cmd){return execRoot(cmd,30);}
 String execRoot(String cmd,int secs){try{java.lang.Process pr=new ProcessBuilder("su","-c",cmd).redirectErrorStream(true).start();StringBuilder sb=new StringBuilder();Thread rd=new Thread(()->{try(BufferedReader r=new BufferedReader(new InputStreamReader(pr.getInputStream()))){String l;while((l=r.readLine())!=null)sb.append(l).append("\n");}catch(Exception ignored){}});rd.start();if(!pr.waitFor(secs,TimeUnit.SECONDS)){pr.destroyForcibly();return "Timed out after "+secs+"s (su prompt unanswered?).\n"+sb;}rd.join(2000);return sb.toString();}catch(Exception e){return "su failed: "+e.getMessage()+"\n";}}
}
