package com.sleekmagisk.app;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
public class SuRequestActivity extends Activity{
 int secs=10;boolean decided=false;Handler h=new Handler(Looper.getMainLooper());TextView timer;String pkg;int uid;
 Typeface poppins(){try{return Typeface.createFromAsset(getAssets(),"fonts/poppins_regular.ttf");}catch(Exception e){return Typeface.DEFAULT;}} int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 protected void onCreate(Bundle b){super.onCreate(b);pkg=getIntent().getStringExtra("package");if(pkg==null)pkg=getPackageName();uid=getIntent().getIntExtra("uid",-1);
  SharedPreferences p=getSharedPreferences("sleek",0);secs=Math.max(3,p.getInt("su_timeout",10));
  if(p.getInt("su_default",0)==1&&!"always".equals(p.getString("policy_"+pkg,""))){decided=true;String prev0=p.getString("su_log","");p.edit().putString("su_log",System.currentTimeMillis()+" "+pkg+" uid="+uid+" deny_default\n"+prev0).apply();Toast.makeText(this,"SleekGisk: auto-denied (default)",Toast.LENGTH_SHORT).show();finish();return;}
  // Already allowed forever? No prompt — roast them and wave them through.
  if("always".equals(p.getString("policy_"+pkg,""))){
   String label=pkg;try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception e){}
   int count=1;String prev=p.getString("su_log","");for(String l:prev.split("\n"))if(l.contains(" "+pkg+" "))count++;
   if(p.getBoolean("su_roast",true))Toast.makeText(this,"\uD83D\uDD25 "+MainActivity.roastLine(label,count,(int)(System.currentTimeMillis()/1000)),Toast.LENGTH_LONG).show();
   decided=true;String log=System.currentTimeMillis()+" "+pkg+" uid="+uid+" roast_grant\n"+prev;int cap=p.getInt("log_level",1)==2?24000:8000;if(log.length()>cap)log=log.substring(0,cap);
   p.edit().putString("su_log",log).apply();finish();return;}
  int pink=p.getInt("ui_fade0",0xFFFF6BCE),violet=p.getInt("ui_fade1",0xFFA86BFF),lav=p.getInt("ui_mut",0xFFE8B7FF);int cardC=p.getInt("ui_card1",0xFF1A0B26),cardC2=p.getInt("ui_card2",0xFF0D0618);
  FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(0x332A1450);ScrollView sv=new ScrollView(this);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER);root.setPadding(dp(18),dp(18),dp(18),dp(18));sv.setFillViewport(true);sv.addView(root);frame.addView(sv,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(22),dp(20),dp(22),dp(20));
  GradientDrawable cg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{cardC,cardC2});
  cg.setCornerRadius(dp(24));cg.setStroke(dp(1),(pink&0xFFFFFF)|0x66000000);card.setBackground(cg);card.setElevation(dp(18));
  int maxW=Math.min(getResources().getDisplayMetrics().widthPixels-dp(36),dp(420));
  LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(maxW,-2);cl.gravity=Gravity.CENTER;root.addView(card,cl);
  View strip=new View(this);GradientDrawable sg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{pink,violet,lav});sg.setCornerRadius(dp(3));strip.setBackground(sg);
  card.addView(strip,new LinearLayout.LayoutParams(-1,dp(4)));
  TextView fox=new TextView(this);fox.setText("🦊  Superuser request");fox.setTextSize(24);fox.setTextColor(0xFFF5F0FF);fox.setTypeface(poppins());fox.setPadding(0,dp(14),0,dp(2));card.addView(fox);
  TextView sub=new TextView(this);sub.setText("SleekGisk root manager");sub.setTextColor(lav);sub.setTextSize(15);sub.setTypeface(poppins());card.addView(sub);
  ImageView iv=new ImageView(this);try{iv.setImageDrawable(getPackageManager().getApplicationIcon(pkg));}catch(Exception e){}
  LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(72),dp(72));il.gravity=Gravity.CENTER_HORIZONTAL;il.setMargins(0,dp(18),0,dp(10));card.addView(iv,il);
  String label=pkg;try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception e){}
  TextView name=new TextView(this);name.setText(label);name.setTextSize(20);name.setTextColor(0xFFF5F0FF);name.setTypeface(poppins());name.setGravity(Gravity.CENTER);card.addView(name);
  TextView info=new TextView(this);info.setText(pkg+" · UID "+(uid<0?"unknown":uid)+"\nWants root access");info.setTextColor(lav);info.setTextSize(15);info.setGravity(Gravity.CENTER);info.setPadding(0,dp(4),0,dp(8));card.addView(info);
  timer=new TextView(this);timer.setTextColor(pink);timer.setTextSize(15);timer.setGravity(Gravity.CENTER);timer.setTypeface(poppins());card.addView(timer);
  String[][] acts={{"Grant once","once",},{"Grant always","always"},{"Deny once","deny_once"},{"Deny always","deny_always"}};
  for(String[] a:acts){Button btn=new Button(this);btn.setText(a[0]);btn.setAllCaps(false);btn.setTextSize(16);btn.setTextColor(Color.WHITE);btn.setTypeface(poppins());
   GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(16));
   if(a[1].startsWith("deny")){g.setColor(0xFF241016);g.setStroke(dp(1),(pink&0xFFFFFF)|0x55000000);}
   else{g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);g.setColors(new int[]{pink,violet});}
   btn.setBackground(g);btn.setMinHeight(dp(56));
   LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2);bl.setMargins(0,dp(5),0,dp(5));btn.setLayoutParams(bl);
   btn.setOnClickListener(v->decide(a[1]));card.addView(btn);}
  TextView note=new TextView(this);note.setText("Choice + log saved here.");note.setTypeface(poppins());note.setTextColor(0xFF9E8FC4);note.setTextSize(12);note.setGravity(Gravity.CENTER);note.setPadding(0,dp(10),0,0);card.addView(note);
  setContentView(frame);tick();}
 void tick(){timer.setText("Auto-denies in "+secs+"s");if(secs--<=0){decide("deny_timeout");return;}h.postDelayed(this::tick,1000);}
 void decide(String d){if(decided)return;decided=true;h.removeCallbacksAndMessages(null);SharedPreferences p=getSharedPreferences("sleek",0);
  String log=p.getString("su_log","");log=System.currentTimeMillis()+" "+pkg+" uid="+uid+" "+d+"\n"+log;int cap=p.getInt("log_level",1)==2?24000:8000;if(log.length()>cap)log=log.substring(0,cap);
  p.edit().putString("su_log",log).putString("policy_"+pkg,d).apply();
  Toast.makeText(this,"SleekGisk: "+d,Toast.LENGTH_SHORT).show();finish();}
 protected void onDestroy(){h.removeCallbacksAndMessages(null);super.onDestroy();}
}
