package com.droidinspector.app;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
public class MainActivity extends Activity {
 @Override public void onCreate(Bundle b) {
 super.onCreate(b);
 WebView w=new WebView(this);
 w.getSettings().setJavaScriptEnabled(true);
 w.getSettings().setDomStorageEnabled(true);
 w.setWebViewClient(new WebViewClient());
 setContentView(w);
 w.loadUrl("file:///android_asset/index.html");
 }
}
