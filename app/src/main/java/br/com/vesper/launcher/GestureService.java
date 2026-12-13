package br.com.vesper.launcher;

import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import java.util.ArrayList;

/** Touch-only overlays. No access to accessibility node contents or network. */
public class GestureService extends AccessibilityService implements SharedPreferences.OnSharedPreferenceChangeListener {
    static volatile boolean running;
    static volatile boolean ready;
    private final ArrayList<View> strips = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private SharedPreferences prefs;
    private KeyguardManagerCompat lock;
    private final BroadcastReceiver screens = new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){refresh();}};
    private boolean receiverRegistered;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override protected void onServiceConnected(){
        super.onServiceConnected(); running=true; wm=getSystemService(WindowManager.class);
        lock=new KeyguardManagerCompat(this); prefs=getSharedPreferences("vesper",MODE_PRIVATE);
        prefs.registerOnSharedPreferenceChangeListener(this);
        IntentFilter f=new IntentFilter(); f.addAction(Intent.ACTION_SCREEN_OFF); f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_USER_PRESENT);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(screens,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screens,f);
        receiverRegistered=true; refresh();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e){}
    @Override public void onInterrupt(){NavBarCompat.restore(this);if(prefs!=null)prefs.edit().putBoolean("gestures",false).apply();clear();}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);refresh();}
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String k){if(k==null||k.startsWith("gesture")||k.equals("edgeWidth")||k.equals("bottomHeight"))refresh();}
    private void clear(){ready=false;if(wm!=null)for(View v:strips)try{wm.removeViewImmediate(v);}catch(RuntimeException ignored){}strips.clear();}
    private void refresh(){
        clear();if(prefs==null||wm==null||!prefs.getBoolean("gestures",false)||lock.locked())return;
        int width=dp(prefs.getInt("edgeWidth",14));
        android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(metrics);int height=metrics.heightPixels;
        // Middle portion of both edges, leaving top system shade and bottom corners free.
        int sideHeight=Math.max(dp(80),Math.round(height*.60f));
        if(prefs.getBoolean("gestureLeft",true))add(0,width,sideHeight,Gravity.LEFT|Gravity.CENTER_VERTICAL,0);
        if(prefs.getBoolean("gestureRight",true))add(1,width,sideHeight,Gravity.RIGHT|Gravity.CENTER_VERTICAL,0);
        if(prefs.getBoolean("gestureBottom",true)){
            int offset=0;
            // When three buttons are still visible, put the gesture strip above them.
            if(!NavBarCompat.isHidden(this)){
                int res=getResources().getIdentifier("navigation_bar_height","dimen","android");
                offset=res==0?dp(48):getResources().getDimensionPixelSize(res);
            }
            add(2,Math.round(metrics.widthPixels*.72f),dp(prefs.getInt("bottomHeight",24)),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL,offset);
        }
        ready=strips.size()==((prefs.getBoolean("gestureLeft",true)?1:0)+(prefs.getBoolean("gestureRight",true)?1:0)+(prefs.getBoolean("gestureBottom",true)?1:0))&&strips.size()>=2;
    }
    private void add(int edge,int width,int height,int gravity,int offset){
        EdgeView v=new EdgeView(edge);
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(width,height,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        p.gravity=gravity;p.y=offset;p.setTitle("Vesper navigation");
        if(Build.VERSION.SDK_INT>=30)p.setFitInsetsTypes(0);
        try{wm.addView(v,p);strips.add(v);}catch(RuntimeException ignored){}
    }
    private final class EdgeView extends View {
        final int edge; float x,y; boolean fired,tracking,holdPending; final Runnable hold=()->{if(tracking&&!fired)fire(GLOBAL_ACTION_RECENTS);};
        EdgeView(int e){super(GestureService.this);edge=e;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);setHapticFeedbackEnabled(true);normal();}
        void normal(){setBackgroundColor(edge==2&&prefs.getBoolean("gestureIndicator",false)?0x22777777:Color.TRANSPARENT);}
        void fire(int action){
            if(fired)return; fired=true;handler.removeCallbacks(hold);
            boolean ok=performGlobalAction(action);if(ok&&prefs.getBoolean("gestureHaptic",true))performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            float dx=e.getRawX()-x,dy=e.getRawY()-y;
            int threshold=dp(prefs.getInt("gestureDistance",52));
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:x=e.getRawX();y=e.getRawY();fired=false;tracking=true;holdPending=false;return true;
                case MotionEvent.ACTION_MOVE:
                    if(!tracking||fired)return true;
                    if(edge==2){if(-dy>=threshold&&-dy>Math.abs(dx)*1.2f){if(!holdPending){holdPending=true;handler.postDelayed(hold,prefs.getInt("gestureHold",350));}}else{handler.removeCallbacks(hold);holdPending=false;}}
                    return true;
                case MotionEvent.ACTION_UP:
                    handler.removeCallbacks(hold);tracking=false;
                    if(!fired){if(edge==0&&dx>=threshold&&dx>Math.abs(dy)*1.2f)fire(GLOBAL_ACTION_BACK);else if(edge==1&&-dx>=threshold&&-dx>Math.abs(dy)*1.2f)fire(GLOBAL_ACTION_BACK);else if(edge==2&&-dy>=threshold&&-dy>Math.abs(dx)*1.2f)fire(GLOBAL_ACTION_HOME);}
                    normal();return true;
                case MotionEvent.ACTION_CANCEL:case MotionEvent.ACTION_POINTER_DOWN:tracking=false;handler.removeCallbacks(hold);normal();return true;
                default:return true;
            }
        }
        @Override protected void onDetachedFromWindow(){tracking=false;handler.removeCallbacks(hold);super.onDetachedFromWindow();}
    }
    @Override public boolean onUnbind(Intent i){running=false;clear();NavBarCompat.restore(this);return super.onUnbind(i);}
    @Override public void onDestroy(){running=false;clear();handler.removeCallbacksAndMessages(null);if(prefs!=null)prefs.unregisterOnSharedPreferenceChangeListener(this);if(receiverRegistered)try{unregisterReceiver(screens);}catch(Exception ignored){}NavBarCompat.restore(this);super.onDestroy();}
    private static final class KeyguardManagerCompat{
        final Context c;KeyguardManagerCompat(Context c){this.c=c;}
        boolean locked(){return c.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()||!c.getSystemService(PowerManager.class).isInteractive();}
    }
}
