package com.uido.live;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.webkit.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
 private static final String TAG="KiteButtonMapper";
 private static final int CREATE_JSON_FILE=7001;
 private static final String LOG_FILE="kite-button-events.json";
 private WebView webView;
 private JSONArray events=new JSONArray();
 @Override public void onCreate(Bundle b){
  super.onCreate(b); getWindow().setStatusBarColor(Color.rgb(39,49,39)); getWindow().setNavigationBarColor(Color.rgb(39,49,39));
  events=readEvents(); webView=new WebView(this); WebSettings s=webView.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
  webView.addJavascriptInterface(new MapperBridge(),"Mapper");
  webView.setWebViewClient(new WebViewClient(){@Override public void onPageFinished(WebView v,String u){sendSnapshot();}});
  webView.setWebChromeClient(new WebChromeClient()); setContentView(webView); webView.loadUrl("file:///android_asset/index.html");
 }
 @Override public boolean dispatchKeyEvent(KeyEvent e){
  InputDevice d=InputDevice.getDevice(e.getDeviceId()); String name=d!=null?d.getName():"Unknown device";
  if(e.getDeviceId()!=-1) recordEvent(e,name,d);
  String n=name.toUpperCase(java.util.Locale.ROOT);
  if((n.contains("D18")||n.contains("BT1818"))&&(e.getKeyCode()==KeyEvent.KEYCODE_VOLUME_UP||e.getKeyCode()==KeyEvent.KEYCODE_VOLUME_DOWN)) return true;
  return super.dispatchKeyEvent(e);
 }
 private synchronized void recordEvent(KeyEvent e,String name,InputDevice d){
  try{
   JSONObject x=new JSONObject(); x.put("deviceName",name); x.put("deviceId",e.getDeviceId()); x.put("descriptor",d!=null?d.getDescriptor():JSONObject.NULL);
   x.put("keyCode",e.getKeyCode()); x.put("keyName",KeyEvent.keyCodeToString(e.getKeyCode())); x.put("scanCode",e.getScanCode());
   x.put("action",e.getAction()==KeyEvent.ACTION_DOWN?"down":"up"); x.put("repeatCount",e.getRepeatCount()); x.put("source",e.getSource());
   x.put("sourceName",sourceName(e.getSource())); x.put("flags",e.getFlags()); x.put("metaState",e.getMetaState()); x.put("eventTime",e.getEventTime());
   events.put(x); writeEvents(); Log.i(TAG,x.toString());
   if(webView!=null) webView.post(()->webView.evaluateJavascript("window.addMapperEvent("+x.toString()+");",null));
  }catch(JSONException ex){Log.e(TAG,"Record failed",ex);}
 }
 private String sourceName(int s){
  if((s&InputDevice.SOURCE_GAMEPAD)==InputDevice.SOURCE_GAMEPAD)return "gamepad";
  if((s&InputDevice.SOURCE_JOYSTICK)==InputDevice.SOURCE_JOYSTICK)return "joystick";
  if((s&InputDevice.SOURCE_KEYBOARD)==InputDevice.SOURCE_KEYBOARD)return "keyboard";
  if((s&InputDevice.SOURCE_DPAD)==InputDevice.SOURCE_DPAD)return "dpad";
  if((s&InputDevice.SOURCE_MOUSE)==InputDevice.SOURCE_MOUSE)return "mouse";
  return "other";
 }
 private JSONArray readEvents(){try{File f=new File(getFilesDir(),LOG_FILE);if(!f.exists())return new JSONArray();return new JSONArray(new String(java.nio.file.Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8));}catch(Exception e){return new JSONArray();}}
 private synchronized void writeEvents(){try(FileOutputStream o=openFileOutput(LOG_FILE,MODE_PRIVATE)){o.write(events.toString(2).getBytes(StandardCharsets.UTF_8));}catch(Exception e){Log.e(TAG,"Save failed",e);}}
 private void sendSnapshot(){if(webView!=null)webView.evaluateJavascript("window.loadMapperEvents("+events.toString()+");",null);}
 private class MapperBridge{
  @JavascriptInterface public String getEvents(){return events.toString();}
  @JavascriptInterface public void clearEvents(){runOnUiThread(()->{events=new JSONArray();writeEvents();sendSnapshot();});}
  @JavascriptInterface public void exportEvents(){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,"kite-button-events.json");startActivityForResult(i,CREATE_JSON_FILE);});}
 }
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==CREATE_JSON_FILE&&c==RESULT_OK&&d!=null&&d.getData()!=null){try(java.io.OutputStream o=getContentResolver().openOutputStream(d.getData())){if(o!=null)o.write(events.toString(2).getBytes(StandardCharsets.UTF_8));}catch(Exception e){Log.e(TAG,"Export failed",e);}}}
}