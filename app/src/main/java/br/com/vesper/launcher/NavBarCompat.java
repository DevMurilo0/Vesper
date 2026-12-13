package br.com.vesper.launcher;
import android.content.*;
import android.content.pm.PackageManager;
import android.provider.Settings;

/** Optional, explicitly authorized HyperOS settings change; never runs automatically on boot. */
final class NavBarCompat {
    static boolean allowed(Context c){return c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")==PackageManager.PERMISSION_GRANTED;}
    static boolean isHidden(Context c){return Settings.Global.getInt(c.getContentResolver(),"force_fsg_nav_bar",0)==1;}
    static boolean hide(Context c){
        if(!allowed(c)||!GestureService.running||!GestureService.ready)return false;
        SharedPreferences p=c.getSharedPreferences("vesper",0);
        try{
            if(!p.getBoolean("navBackup",false)){
                String a=Settings.Global.getString(c.getContentResolver(),"force_fsg_nav_bar"),b=Settings.Secure.getString(c.getContentResolver(),"navigation_mode");
                if(!p.edit().putString("navOldGlobal",a).putString("navOldSecure",b).putBoolean("navBackup",true).commit())return false;
            }
            boolean ok=Settings.Secure.putInt(c.getContentResolver(),"navigation_mode",2)&&Settings.Global.putInt(c.getContentResolver(),"force_fsg_nav_bar",1);
            if(!ok)restore(c);else p.edit().putLong("gestureNavChanged",System.currentTimeMillis()).apply();return ok;
        }catch(RuntimeException e){restore(c);return false;}
    }
    static boolean restore(Context c){
        SharedPreferences p=c.getSharedPreferences("vesper",0);if(!p.getBoolean("navBackup",false))return true;
        if(!allowed(c))return false;
        try{
            boolean a=Settings.Global.putString(c.getContentResolver(),"force_fsg_nav_bar",p.getString("navOldGlobal",null));
            boolean b=Settings.Secure.putString(c.getContentResolver(),"navigation_mode",p.getString("navOldSecure",null));
            if(a&&b)p.edit().remove("navBackup").remove("navOldGlobal").remove("navOldSecure").putLong("gestureNavChanged",System.currentTimeMillis()).apply();return a&&b;
        }catch(RuntimeException e){return false;}
    }
}
