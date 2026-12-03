package com.uido.live;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.webkit.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class MainActivity extends Activity {
 private static final String TAG="KiteButtonMapper";
 private static final int CREATE_JSON_FILE=7001;
 private static final String LOG_FILE="kite-button-events.json";
 private static final String GLOBAL_LOG_FILE="kite-global-key-events.json";
 private WebView webView;
 private JSONArray events=new JSONArray();
 @Override public void onCreate(Bundle b){
  super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(39,49,39));getWindow().setNavigationBarColor(Color.rgb(39,49,39));
  events=readEvents();webView=new WebView(this);WebSettings s=webView.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
  webView.addJavascriptInterface(new MapperBridge(),"Mapper");
  webView.setWebViewClient(new WebViewClient(){@Override public void onPageFinished(WebView v,String u){sendSnapshot();}});
  webView.setWebChromeClient(new WebChromeClient());setContentView(webView);webView.loadUrl("file:///android_asset/index.html");
 }
 private boolean isD18(String name){String n=name==null?"":name.toUpperCase(java.util.Locale.ROOT);return n.contains("D18")||n.contains("BT1818");}
 @Override public boolean dispatchKeyEvent(KeyEvent e){
  InputDevice d=InputDevice.getDevice(e.getDeviceId());String name=d!=null?d.getName():"Unknown device";
  if(e.getDeviceId()!=-1)recordKeyEvent(e,name,d);
  if(isD18(name)&&(e.getKeyCode()==KeyEvent.KEYCODE_VOLUME_UP||e.getKeyCode()==KeyEvent.KEYCODE_VOLUME_DOWN||e.getKeyCode()==KeyEvent.KEYCODE_ZOOM_IN||e.getKeyCode()==KeyEvent.KEYCODE_ZOOM_OUT))return true;
  return super.dispatchKeyEvent(e);
 }
 @Override public boolean dispatchGenericMotionEvent(MotionEvent e){
  InputDevice d=InputDevice.getDevice(e.getDeviceId());String name=d!=null?d.getName():"Unknown device";
  if(e.getDeviceId()!=-1)recordMotionEvent(e,name,d);
  if(isD18(name))return true;
  return super.dispatchGenericMotionEvent(e);
 }
 private synchronized void appendEvent(JSONObject x){
  try{events.put(x);writeEvents();LogEvent(x);if(webView!=null)webView.post(()->webView.evaluateJavascript("window.addMapperEvent("+x.toString()+");",null));}
  catch(Exception ex){android.util.Log.e(TAG,"Record failed",ex);}
 }
 private void LogEvent(JSONObject x){android.util.Log.i(TAG,x.toString());}
 private synchronized void recordKeyEvent(KeyEvent e,String name,InputDevice d){
  try{JSONObject x=new JSONObject();x.put("eventType","key");x.put("captureLayer","foreground");x.put("deviceName",name);x.put("deviceId",e.getDeviceId());x.put("descriptor",d!=null?d.getDescriptor():JSONObject.NULL);x.put("deviceSources",d!=null?d.getSources():JSONObject.NULL);x.put("keyCode",e.getKeyCode());x.put("keyName",KeyEvent.keyCodeToString(e.getKeyCode()));x.put("scanCode",e.getScanCode());x.put("action",e.getAction()==KeyEvent.ACTION_DOWN?"down":"up");x.put("repeatCount",e.getRepeatCount());x.put("source",e.getSource());x.put("sourceName",sourceName(e.getSource()));x.put("flags",e.getFlags());x.put("metaState",e.getMetaState());x.put("eventTime",e.getEventTime());appendEvent(x);}
  catch(JSONException ex){android.util.Log.e(TAG,"Key record failed",ex);}
 }
 private synchronized void recordMotionEvent(MotionEvent e,String name,InputDevice d){
  try{JSONObject x=new JSONObject();int a=e.getActionMasked();x.put("eventType","motion");x.put("captureLayer","foreground");x.put("deviceName",name);x.put("deviceId",e.getDeviceId());x.put("descriptor",d!=null?d.getDescriptor():JSONObject.NULL);x.put("deviceSources",d!=null?d.getSources():JSONObject.NULL);x.put("source",e.getSource());x.put("sourceName",sourceName(e.getSource()));x.put("action",motionAction(a));x.put("actionMasked",a);x.put("x",e.getX());x.put("y",e.getY());x.put("xPrecision",e.getXPrecision());x.put("yPrecision",e.getYPrecision());x.put("pointerCount",e.getPointerCount());x.put("buttonState",e.getButtonState());x.put("metaState",e.getMetaState());x.put("eventTime",e.getEventTime());x.put("axisVScroll",e.getAxisValue(MotionEvent.AXIS_VSCROLL));x.put("axisHScroll",e.getAxisValue(MotionEvent.AXIS_HSCROLL));x.put("axisX",e.getAxisValue(MotionEvent.AXIS_X));x.put("axisY",e.getAxisValue(MotionEvent.AXIS_Y));x.put("axisZ",e.getAxisValue(MotionEvent.AXIS_Z));x.put("axisRz",e.getAxisValue(MotionEvent.AXIS_RZ));x.put("axisHatX",e.getAxisValue(MotionEvent.AXIS_HAT_X));x.put("axisHatY",e.getAxisValue(MotionEvent.AXIS_HAT_Y));appendEvent(x);}
  catch(JSONException ex){android.util.Log.e(TAG,"Motion record failed",ex);}
 }
 private String motionAction(int a){switch(a){case MotionEvent.ACTION_HOVER_MOVE:return "hover_move";case MotionEvent.ACTION_SCROLL:return "scroll";case MotionEvent.ACTION_BUTTON_PRESS:return "button_press";case MotionEvent.ACTION_BUTTON_RELEASE:return "button_release";case MotionEvent.ACTION_MOVE:return "move";case MotionEvent.ACTION_DOWN:return "down";case MotionEvent.ACTION_UP:return "up";case MotionEvent.ACTION_HOVER_ENTER:return "hover_enter";case MotionEvent.ACTION_HOVER_EXIT:return "hover_exit";default:return "action_"+a;}}
 private String sourceName(int s){if((s&InputDevice.SOURCE_GAMEPAD)==InputDevice.SOURCE_GAMEPAD)return "gamepad";if((s&InputDevice.SOURCE_JOYSTICK)==InputDevice.SOURCE_JOYSTICK)return "joystick";if((s&InputDevice.SOURCE_KEYBOARD)==InputDevice.SOURCE_KEYBOARD)return "keyboard";if((s&InputDevice.SOURCE_DPAD)==InputDevice.SOURCE_DPAD)return "dpad";if((s&InputDevice.SOURCE_MOUSE)==InputDevice.SOURCE_MOUSE)return "mouse";if((s&InputDevice.SOURCE_TOUCHPAD)==InputDevice.SOURCE_TOUCHPAD)return "touchpad";return "other";}
 private JSONArray readFile(String name){try{File f=new File(getFilesDir(),name);if(!f.exists())return new JSONArray();return new JSONArray(new String(java.nio.file.Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8));}catch(Exception e){return new JSONArray();}}
 private JSONArray readEvents(){return readFile(LOG_FILE);}
 private JSONArray combinedEvents(){JSONArray all=new JSONArray();try{JSONArray foreground=readFile(LOG_FILE),global=readFile(GLOBAL_LOG_FILE);for(int i=0;i<foreground.length();i++)all.put(foreground.getJSONObject(i));for(int i=0;i<global.length();i++)all.put(global.getJSONObject(i));}catch(Exception ignored){}return all;}
 private synchronized void writeEvents(){try(FileOutputStream o=openFileOutput(LOG_FILE,MODE_PRIVATE)){o.write(events.toString(2).getBytes(StandardCharsets.UTF_8));}catch(Exception e){android.util.Log.e(TAG,"Save failed",e);}}
 private boolean isGlobalCaptureEnabled(){AccessibilityManager m=(AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);if(m==null)return false;List<AccessibilityServiceInfo> list=m.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK);String expected=getPackageName()+"/"+KiteKeyCaptureService.class.getName();for(AccessibilityServiceInfo info:list){if(info.getId()!=null&&info.getId().equalsIgnoreCase(expected))return true;}return false;}
 private void sendSnapshot(){if(webView!=null)webView.evaluateJavascript("window.loadMapperEvents("+combinedEvents().toString()+");window.setGlobalCaptureStatus("+isGlobalCaptureEnabled()+");",null);}
 private class MapperBridge{
  @JavascriptInterface public String getEvents(){return combinedEvents().toString();}
  @JavascriptInterface public boolean isGlobalCaptureEnabled(){return MainActivity.this.isGlobalCaptureEnabled();}
  @JavascriptInterface public void openAccessibilitySettings(){runOnUiThread(()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));}
  @JavascriptInterface public void clearEvents(){runOnUiThread(()->{events=new JSONArray();writeEvents();deleteFile(GLOBAL_LOG_FILE);sendSnapshot();});}
  @JavascriptInterface public void exportEvents(){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,"kite-all-input-events.json");startActivityForResult(i,CREATE_JSON_FILE);});}
 }
 @Override protected void onResume(){super.onResume();if(webView!=null)webView.postDelayed(()->{if(webView!=null)webView.evaluateJavascript("window.setGlobalCaptureStatus("+isGlobalCaptureEnabled()+");",null);},250);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==CREATE_JSON_FILE&&c==RESULT_OK&&d!=null&&d.getData()!=null){try(java.io.OutputStream o=getContentResolver().openOutputStream(d.getData())){if(o!=null)o.write(combinedEvents().toString(2).getBytes(StandardCharsets.UTF_8));}catch(Exception e){android.util.Log.e(TAG,"Export failed",e);}}}
}