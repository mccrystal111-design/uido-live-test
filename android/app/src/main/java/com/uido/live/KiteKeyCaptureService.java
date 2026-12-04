package com.uido.live;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Optional system-wide key observer for diagnosing Bluetooth remotes.
 * Never consumes keys: returning false leaves normal Android routing intact.
 */
public class KiteKeyCaptureService extends AccessibilityService {
 private static final String TAG="KiteGlobalKeyCapture";
 private static final String LOG_FILE="kite-global-key-events.json";
 @Override protected void onServiceConnected(){super.onServiceConnected();android.accessibilityservice.AccessibilityServiceInfo info=getServiceInfo();if(info!=null){info.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;setServiceInfo(info);Log.i(TAG,"Global key capture connected; key filtering requested");}else{Log.e(TAG,"Global key capture connected but service info is null");}}
 @Override protected boolean onKeyEvent(KeyEvent event){
  try{
   InputDevice d=InputDevice.getDevice(event.getDeviceId());
   String name=d!=null?d.getName():"Unknown device";
   JSONObject x=new JSONObject();
   x.put("eventType","global_key");
   x.put("captureLayer","accessibility");
   x.put("deviceName",name);
   x.put("deviceId",event.getDeviceId());
   x.put("descriptor",d!=null?d.getDescriptor():JSONObject.NULL);
   x.put("deviceSources",d!=null?d.getSources():JSONObject.NULL);
   x.put("keyCode",event.getKeyCode());
   x.put("keyName",KeyEvent.keyCodeToString(event.getKeyCode()));
   x.put("scanCode",event.getScanCode());
   x.put("action",event.getAction()==KeyEvent.ACTION_DOWN?"down":"up");
   x.put("repeatCount",event.getRepeatCount());
   x.put("source",event.getSource());
   x.put("flags",event.getFlags());
   x.put("metaState",event.getMetaState());
   x.put("eventTime",event.getEventTime());
   append(x);
  }catch(Exception e){Log.e(TAG,"Could not record global key event",e);}
  return false;
 }
 private synchronized void append(JSONObject event)throws Exception{
  File f=new File(getFilesDir(),LOG_FILE);
  JSONArray all=new JSONArray();
  if(f.exists()){
   try{all=new JSONArray(new String(java.nio.file.Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8));}
   catch(Exception ignored){all=new JSONArray();}
  }
  all.put(event);
  try(FileOutputStream out=openFileOutput(LOG_FILE,Context.MODE_PRIVATE)){
   out.write(all.toString(2).getBytes(StandardCharsets.UTF_8));
  }
 }
 @Override public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent event){}
 @Override public void onInterrupt(){}
}
