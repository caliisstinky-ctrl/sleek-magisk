package com.sleekmagisk.app;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
public class SuRequestActivity extends Activity{
 int secs=10;boolean decided=false;Handler h=new Handler(Looper.getMainLooper());TextView timer;String pkg;int uid;
 Typeface poppins(){try{return Typeface.createFromAsset(getAssets(),"fonts/poppins_regular.ttf");}catch(Exception e){return Typeface.DEFAULT;}} int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 protected void onCreate(Bundle b){super.onCreate(b);pkg=getIntent().getStringExtra("package");if(pkg==null)pkg=getPackageName();uid=getIntent().getIntExtra("uid",-1);
  SharedPreferences p=getSharedPreferences("sleek",0);boolean sleekTheme=p.getInt("theme",0)==0;
  int pink=0xFFFF6BCE,violet=0xFFA86BFF,lav=0xFFE8B7FF;
  FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(0x332A1450);ScrollView sv=new ScrollView(this);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER);root.setPadding(dp(18),dp(18),dp(18),dp(18));sv.setFillViewport(true);sv.addView(root);frame.addView(sv,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(22),dp(20),dp(22),dp(20));
  GradientDrawable cg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xFF1A0B26,0xFF0D0618});
  cg.setCornerRadius(dp(24));cg.setStroke(dp(1),sleekTheme?0x66FF6BCE:0x338B5CF6);card.setBackground(cg);card.setElevation(dp(18));
  int maxW=Math.min(getResources().getDisplayMetrics().widthPixels-dp(36),dp(420));
  LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(maxW,-2);cl.gravity=Gravity.CENTER;root.addView(card,cl);
  View strip=new View(this);GradientDrawable sg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,sleekTheme?new int[]{pink,violet,lav}:new int[]{0xFF0FA3A3,0xFF8B5CF6,0xFFEC407A});sg.setCornerRadius(dp(3));strip.setBackground(sg);
  card.addView(strip,new LinearLayout.LayoutParams(-1,dp(4)));
  TextView fox=new TextView(this);fox.setText(sleekTheme?"🦊  Superuser request":"Superuser request");fox.setTextSize(24);fox.setTextColor(0xFFF5F0FF);fox.setTypeface(poppins());fox.setPadding(0,dp(14),0,dp(2));card.addView(fox);
  TextView sub=new TextView(this);sub.setText("SleekGisk root manager");sub.setTextColor(lav);sub.setTextSize(15);if(sleekTheme)sub.setTypeface(poppins());card.addView(sub);
  ImageView iv=new ImageView(this);try{iv.setImageDrawable(getPackageManager().getApplicationIcon(pkg));}catch(Exception e){}
  LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(72),dp(72));il.gravity=Gravity.CENTER_HORIZONTAL;il.setMargins(0,dp(18),0,dp(10));card.addView(iv,il);
  String label=pkg;try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception e){}
  TextView name=new TextView(this);name.setText(label);name.setTextSize(20);name.setTextColor(0xFFF5F0FF);name.setTypeface(poppins());name.setGravity(Gravity.CENTER);card.addView(name);
  TextView info=new TextView(this);info.setText(pkg+" · UID "+(uid<0?"unknown":uid)+"\nWants root access");info.setTextColor(0xFFC4B5FD);info.setTextSize(15);info.setGravity(Gravity.CENTER);info.setPadding(0,dp(4),0,dp(8));card.addView(info);
  timer=new TextView(this);timer.setTextColor(pink);timer.setTextSize(15);timer.setGravity(Gravity.CENTER);timer.setTypeface(poppins());card.addView(timer);
  String[][] acts={{"Grant once","once",},{"Grant always","always"},{"Deny once","deny_once"},{"Deny always","deny_always"}};
  for(String[] a:acts){Button btn=new Button(this);btn.setText(a[0]);btn.setAllCaps(false);btn.setTextSize(16);btn.setTextColor(Color.WHITE);
   GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(16));
   if(a[1].startsWith("deny")){g.setColor(0xFF241016);g.setStroke(dp(1),0x55FF6BCE);}
   else{g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);g.setColors(sleekTheme?new int[]{pink,violet}:new int[]{0xFF8B5CF6,0xFF6D28D9});}
   btn.setBackground(g);btn.setMinHeight(dp(56));
   LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2);bl.setMargins(0,dp(5),0,dp(5));btn.setLayoutParams(bl);
   btn.setOnClickListener(v->decide(a[1]));card.addView(btn);}
  TextView note=new TextView(this);note.setText("Companion prompt — choice + log saved here.");note.setTextColor(0xFF9E8FC4);note.setTextSize(12);note.setGravity(Gravity.CENTER);note.setPadding(0,dp(10),0,0);card.addView(note);
  setContentView(frame);tick();}
 void tick(){timer.setText("Auto-denies in "+secs+"s");if(secs--<=0){decide("deny_timeout");return;}h.postDelayed(this::tick,1000);}
 void decide(String d){if(decided)return;decided=true;h.removeCallbacksAndMessages(null);SharedPreferences p=getSharedPreferences("sleek",0);
  String log=p.getString("su_log","");log=System.currentTimeMillis()+" "+pkg+" uid="+uid+" "+d+"\n"+log;if(log.length()>8000)log=log.substring(0,8000);
  p.edit().putString("su_log",log).putString("policy_"+pkg,d).apply();
  Toast.makeText(this,"SleekGisk: "+d,Toast.LENGTH_SHORT).show();finish();}
 protected void onDestroy(){h.removeCallbacksAndMessages(null);super.onDestroy();}
}
