package br.com.vesper.launcher;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class GestureSettingsActivity extends Activity {
    SharedPreferences prefs; LinearLayout panel; TextView status;
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("vesper",0);build();}
    @Override protected void onResume(){super.onResume();if(!GestureService.running)NavBarCompat.restore(this);update();}
    void update(){if(status!=null)status.setText((GestureService.running?"Acessibilidade conectada":"Acessibilidade ainda desativada")+"\n"+(NavBarCompat.allowed(this)?"Permissão ADB disponível":"Permissão ADB opcional não concedida"));}
    void label(String text,int size){TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setPadding(0,dp(8),0,dp(8));panel.addView(t);}
    void button(String text,Runnable r){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setOnClickListener(v->r.run());panel.addView(b);}
    void toggle(String title,String k,boolean def){Switch s=new Switch(this);s.setText(title);s.setChecked(prefs.getBoolean(k,def));s.setPadding(0,dp(8),0,dp(8));panel.addView(s);s.setOnCheckedChangeListener((v,on)->{if((k.equals("gestures")||k.equals("gestureBottom")||k.equals("gestureLeft")||k.equals("gestureRight"))&&!on){if(!NavBarCompat.restore(this)){s.setChecked(true);Toast.makeText(this,"Restaure a barra antes de desativar os gestos.",Toast.LENGTH_LONG).show();return;}}prefs.edit().putBoolean(k,on).apply();if(k.equals("gestures")&&on&&!GestureService.running)openAccessibility();});}
    void slider(String title,String key,int min,int max,int def){TextView t=new TextView(this);panel.addView(t);SeekBar b=new SeekBar(this);b.setMax(max-min);b.setProgress(prefs.getInt(key,def)-min);t.setText(title+": "+(min+b.getProgress()));panel.addView(b);b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){t.setText(title+": "+(p+min));}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){prefs.edit().putInt(key,s.getProgress()+min).apply();}});}
    void openAccessibility(){startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
    void build(){ScrollView scroll=new ScrollView(this);panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(22),dp(18),dp(22),dp(24));scroll.addView(panel);setContentView(scroll);label("Navegação por gestos",26);label("VESPER · experimental",13);status=new TextView(this);panel.addView(status);update();
        label("O serviço usa apenas os toques nas bordas. Não lê o conteúdo de outros aplicativos. Os botões originais continuam ativos por padrão.",15);
        button("Abrir configurações de acessibilidade",this::openAccessibility);
        toggle("Ativar gestos globais","gestures",false);toggle("Borda esquerda · voltar","gestureLeft",true);toggle("Borda direita · voltar","gestureRight",true);toggle("Borda inferior · início e recentes","gestureBottom",true);toggle("Vibração","gestureHaptic",true);toggle("Faixa inferior visível","gestureIndicator",false);
        slider("Largura das bordas (dp)","edgeWidth",8,28,14);slider("Altura da faixa inferior (dp)","bottomHeight",16,40,24);slider("Distância mínima do deslize (dp)","gestureDistance",30,100,52);slider("Tempo para recentes (ms)","gestureHold",200,700,350);
        label("HyperOS · ocultar os três botões",20);label("Teste voltar, início e recentes com os botões ainda visíveis. Depois, se desejar, use a opção experimental abaixo. O HyperOS pode ignorar a mudança ou reativar os botões.",15);
        button("Instruções ADB (opcional)",()->new AlertDialog.Builder(this).setTitle("Permissão opcional").setMessage("Com depuração USB ativa e o celular conectado ao computador, execute:\n\nadb shell pm grant br.com.vesper.launcher android.permission.WRITE_SECURE_SETTINGS\n\nIsso não é necessário para os gestos básicos. Desative a depuração depois de conceder a permissão.").setPositiveButton("OK",null).show());
        button("Ocultar botões (experimental)",()->{if(!GestureService.running||!GestureService.ready||!prefs.getBoolean("gestures",false)||!prefs.getBoolean("gestureBottom",true)||!(prefs.getBoolean("gestureLeft",true)||prefs.getBoolean("gestureRight",true))){Toast.makeText(this,"Ative e teste os gestos laterais e inferiores primeiro.",Toast.LENGTH_LONG).show();return;}new AlertDialog.Builder(this).setTitle("Já testou voltar, início e recentes?").setMessage("Se a navegação parar, use o comando de recuperação ADB ou abra as configurações pela barra de notificações. Não é garantido em todos os HyperOS.").setNegativeButton("Cancelar",null).setPositiveButton("Testei, ocultar",(d,w)->Toast.makeText(this,NavBarCompat.hide(this)?"Configuração solicitada ao HyperOS":"Não foi possível. Verifique a permissão ADB.",Toast.LENGTH_LONG).show()).show();});
        button("Restaurar barra de navegação",()->Toast.makeText(this,NavBarCompat.restore(this)?"Configuração restaurada":"Não foi possível restaurar; use as configurações do sistema ou ADB.",Toast.LENGTH_LONG).show());
        button("Abrir configurações do sistema",()->startActivity(new Intent(Settings.ACTION_SETTINGS)));button("Voltar ao Vesper",this::finish);
    }
}
