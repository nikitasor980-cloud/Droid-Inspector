package com.droidinspector.app;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.hardware.*;
import android.net.*;
import android.view.*;
import android.webkit.*;
import android.graphics.Color;
import org.json.*;
import java.util.*;
import java.io.*;
public class MainActivity extends Activity implements SensorEventListener {
 WebView w; SensorManager sm; final Map<Integer,String> readings=new java.util.concurrent.ConcurrentHashMap<>();
 int[] types={1,10,9,4,2,5,11,15,8,6,13,19};
 String[] names={"Акселерометр","Линейное ускорение","Гравитация","Гироскоп","Магнитометр","Освещённость","Абсолютная ориентация","Относительная ориентация","Приближение","Барометр","Температура среды","Шагомер"};
 String[] units={"м/с²","м/с²","м/с²","рад/с","мкТл","лк","","","см","гПа","°C",""};
 @Override public void onCreate(Bundle b){
 super.onCreate(b); sm=(SensorManager)getSystemService(SENSOR_SERVICE);
 android.widget.FrameLayout root=new android.widget.FrameLayout(this);root.setBackgroundColor(Color.rgb(20,20,20));
 w=new WebView(this);root.addView(w,new android.widget.FrameLayout.LayoutParams(-1,-1)); w.setBackgroundColor(Color.rgb(20,20,20));
 getWindow().setStatusBarColor(Color.rgb(20,20,20));getWindow().setNavigationBarColor(Color.rgb(20,20,20));
 if(Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(false);root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});}
 w.getSettings().setJavaScriptEnabled(true);w.getSettings().setDomStorageEnabled(true);w.getSettings().setAllowFileAccess(false);w.getSettings().setAllowContentAccess(false);w.getSettings().setBlockNetworkLoads(true);
 w.addJavascriptInterface(new Bridge(),"DroidNative");
 w.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}});
 setContentView(root);root.requestApplyInsets();w.loadUrl("file:///android_asset/index.html");
 }
 @Override protected void onPause(){super.onPause();sm.unregisterListener(this);}
 @Override protected void onDestroy(){sm.unregisterListener(this);w.removeJavascriptInterface("DroidNative");w.destroy();super.onDestroy();}
 public void onAccuracyChanged(Sensor s,int a){}
 public void onSensorChanged(SensorEvent e){StringBuilder b=new StringBuilder();for(int i=0;i<e.values.length;i++){if(i>0)b.append(" / ");b.append(String.format(Locale.US,"%.2f",e.values[i]));}readings.put(e.sensor.getType(),b.toString());}
 String size(long n){return String.format(Locale.US,"%.2f ГиБ",n/1073741824.0);}
 String freq(){StringBuilder b=new StringBuilder();for(int i=0;i<Runtime.getRuntime().availableProcessors();i++){try(BufferedReader r=new BufferedReader(new FileReader("/sys/devices/system/cpu/cpu"+i+"/cpufreq/scaling_cur_freq"))){if(b.length()>0)b.append(" / ");b.append(Long.parseLong(r.readLine())/1000).append(" MHz");}catch(Exception ignored){}}return b.length()==0?"Ограничено Android":b.toString();}
 void readNetwork(JSONObject j) throws JSONException {
 try {
 ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
 Network active=cm.getActiveNetwork();
 NetworkCapabilities n=active==null?null:cm.getNetworkCapabilities(active);
 android.net.NetworkInfo info=cm.getActiveNetworkInfo();
 boolean connected=n!=null&&info!=null&&info.isConnected();
 boolean online=connected&&n.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)&&n.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
 j.put("connected",connected);j.put("online",online);
 j.put("network",!connected?"Нет сети":n.hasTransport(NetworkCapabilities.TRANSPORT_VPN)?"VPN":n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"Wi-Fi":n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)?"Mobile":n.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)?"Ethernet":"Other");
 j.put("down",connected?n.getLinkDownstreamBandwidthKbps()+" kbit/s":JSONObject.NULL);
 j.put("up",connected?n.getLinkUpstreamBandwidthKbps()+" kbit/s":JSONObject.NULL);
 }catch(Exception e){j.put("connected",JSONObject.NULL);j.put("online",JSONObject.NULL);j.put("network",JSONObject.NULL);j.put("down",JSONObject.NULL);j.put("up",JSONObject.NULL);}
 }
 public class Bridge{
 @JavascriptInterface public String snapshot(){JSONObject j=new JSONObject();try{
 j.put("model",Build.MODEL);j.put("manufacturer",Build.MANUFACTURER);j.put("os","Android "+Build.VERSION.RELEASE);j.put("sdk",Build.VERSION.SDK_INT);j.put("patch",Build.VERSION.SECURITY_PATCH);j.put("abi",android.text.TextUtils.join(", ",Build.SUPPORTED_ABIS));j.put("bits",android.os.Process.is64Bit()?64:32);j.put("cores",Runtime.getRuntime().availableProcessors());j.put("soc",Build.VERSION.SDK_INT>=31?Build.SOC_MODEL:Build.HARDWARE);j.put("vendor",Build.VERSION.SDK_INT>=31?Build.SOC_MANUFACTURER:Build.MANUFACTURER);j.put("freq",freq());
 ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);j.put("ram",size(m.totalMem));j.put("freeRam",size(m.availMem));j.put("usedRam",size(m.totalMem-m.availMem));j.put("ramPercent",Math.round(100.0*(m.totalMem-m.availMem)/m.totalMem));j.put("lowRam",m.lowMemory);j.put("device",Build.DEVICE);j.put("board",Build.BOARD);j.put("build",Build.DISPLAY);j.put("uptime",SystemClock.elapsedRealtime()/60000);
 Display d=getWindowManager().getDefaultDisplay();Display.Mode mode=d.getMode();j.put("display",mode.getPhysicalWidth()+" × "+mode.getPhysicalHeight());j.put("hz",Math.round(d.getRefreshRate())+" Hz");j.put("density",getResources().getDisplayMetrics().densityDpi+" dpi");StringBuilder modes=new StringBuilder();for(Display.Mode dm:d.getSupportedModes()){if(modes.length()>0)modes.append(" / ");modes.append(dm.getPhysicalWidth()).append("×").append(dm.getPhysicalHeight()).append(" @ ").append(Math.round(dm.getRefreshRate())).append(" Hz");}j.put("modes",modes.toString());
 StatFs fs=new StatFs(Environment.getDataDirectory().getPath());j.put("disk",size(fs.getTotalBytes()));j.put("freeDisk",size(fs.getAvailableBytes()));
 Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(b!=null){int level=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,100);if(level>=0&&scale>0)j.put("charge",level*100/scale);j.put("plugged",b.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0);int t=b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);if(t!=Integer.MIN_VALUE)j.put("temp",t/10.0+" °C");j.put("voltage",b.getIntExtra(BatteryManager.EXTRA_VOLTAGE,0)+" mV");j.put("technology",b.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY));j.put("health",b.getIntExtra(BatteryManager.EXTRA_HEALTH,1));j.put("batteryStatus",b.getIntExtra(BatteryManager.EXTRA_STATUS,1));}
 BatteryManager bm=(BatteryManager)getSystemService(BATTERY_SERVICE);int q=bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);if(q>0)j.put("remaining",q/1000+" mAh");int current=bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);if(current!=Integer.MIN_VALUE)j.put("current",current/1000+" mA");if(Build.VERSION.SDK_INT>=28){long time=bm.computeChargeTimeRemaining();if(time>=0)j.put("chargeTime",time/60000+" мин");}if(Build.VERSION.SDK_INT>=29)j.put("thermal",((PowerManager)getSystemService(POWER_SERVICE)).getCurrentThermalStatus());
 readNetwork(j);
 PackageManager pm=getPackageManager();j.put("nfc",pm.hasSystemFeature("android.hardware.nfc"));j.put("bluetooth",pm.hasSystemFeature("android.hardware.bluetooth"));j.put("camera",pm.hasSystemFeature("android.hardware.camera.any"));j.put("gps",pm.hasSystemFeature("android.hardware.location.gps"));j.put("mic",pm.hasSystemFeature("android.hardware.microphone"));
 }catch(Exception e){android.util.Log.w("DroidInspector","snapshot",e);}android.util.Log.i("DroidInspector","Native snapshot: sdk="+j.optInt("sdk")+" model="+j.optString("model")+" ram="+j.optString("ram")+" display="+j.optString("display"));return j.toString();}
 @JavascriptInterface public String live(){JSONObject j=new JSONObject();try{readNetwork(j);ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);j.put("freeRam",size(m.availMem));j.put("usedRam",size(m.totalMem-m.availMem));j.put("ramPercent",Math.round(100.0*(m.totalMem-m.availMem)/m.totalMem));Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(b!=null){int l=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),sc=b.getIntExtra(BatteryManager.EXTRA_SCALE,100);if(l>=0&&sc>0)j.put("charge",l*100/sc);j.put("plugged",b.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0);j.put("temp",b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0)/10.0+" °C");}}catch(Exception e){android.util.Log.w("DroidInspector","live",e);}return j.toString();}
 @JavascriptInterface public String sensors(){JSONObject j=new JSONObject();for(int i=0;i<types.length;i++){Sensor s=sm.getDefaultSensor(types[i]);try{j.put(names[i],s==null?"Нет датчика":readings.containsKey(types[i])?readings.get(types[i])+" "+units[i]:s.getName());}catch(Exception ignored){}}return j.toString();}
 @JavascriptInterface public void start(){runOnUiThread(()->{readings.clear();for(int t:types){Sensor s=sm.getDefaultSensor(t);if(s!=null)try{sm.registerListener(MainActivity.this,s,SensorManager.SENSOR_DELAY_NORMAL);}catch(Exception ignored){}}});}
 @JavascriptInterface public void stop(){runOnUiThread(()->sm.unregisterListener(MainActivity.this));}
 @JavascriptInterface public boolean vibrate(){Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE);if(v==null||!v.hasVibrator())return false;v.vibrate(180);return true;}
 @JavascriptInterface public void export(String report){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,report);startActivity(Intent.createChooser(i,"Droid Inspector"));});}
 }
}
