package com.pegados.systemcorecontrol;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Founder-facing, read-only live supervision client. No secrets or write actions. */
public final class SystemCoreActivity extends Activity {
    private static final int BG=Color.rgb(9,10,18), PANEL=Color.rgb(22,22,35);
    private static final int WHITE=Color.rgb(247,245,255), MUTED=Color.rgb(168,164,188);
    private static final int VIOLET=Color.rgb(190,160,255), GREEN=Color.rgb(105,220,160);
    private static final int AMBER=Color.rgb(255,198,112), RED=Color.rgb(255,120,130);
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private EditText endpoint;
    private TextView overall, details, updated;
    private LinearLayout domains;
    private Button refresh;

    private GradientDrawable panel() {
        GradientDrawable d=new GradientDrawable();
        d.setColor(PANEL); d.setCornerRadius(22); d.setStroke(1,Color.rgb(49,43,68)); return d;
    }
    private TextView text(String value,int size,int color,boolean bold) {
        TextView v=new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        v.setPadding(0,5,0,5); return v;
    }
    private LinearLayout column() { LinearLayout l=new LinearLayout(this); l.setOrientation(1); return l; }
    private void addCard(LinearLayout root,View child) {
        LinearLayout box=column(); box.setPadding(17,15,17,15); box.setBackground(panel());
        box.addView(child); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.bottomMargin=12; root.addView(box,p);
    }
    private String savedEndpoint() {
        return getPreferences(0).getString("endpoint","https://TU-SERVIDOR-PEGADOS");
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        ScrollView scroll=new ScrollView(this); scroll.setBackgroundColor(BG);
        LinearLayout root=column(); root.setPadding(20,24,20,30); scroll.addView(root);
        root.addView(text("PEGADOS  /  PRIVATE FOUNDER APP",10,VIOLET,true));
        root.addView(text("SYSTEM CORE",34,WHITE,true));
        root.addView(text("CENTRO PRIVADO DE SUPERVISIÓN",12,MUTED,true));
        root.addView(text("Lectura de estado · sin operaciones de escritura",12,MUTED,false));

        LinearLayout connection=column();
        connection.addView(text("CONEXIÓN DEL SERVIDOR",11,VIOLET,true));
        endpoint=new EditText(this); endpoint.setSingleLine(true); endpoint.setText(savedEndpoint());
        endpoint.setTextColor(WHITE); endpoint.setHintTextColor(MUTED);
        endpoint.setHint("https://servidor-privado.example");
        endpoint.setTextSize(13); endpoint.setPadding(12,8,12,8);
        endpoint.setBackground(panel()); connection.addView(endpoint);
        refresh=new Button(this); refresh.setText("CONSULTAR SUPERVISIÓN");
        connection.addView(refresh);
        addCard(root,connection);

        LinearLayout status=column();
        overall=text("SIN CONEXIÓN VERIFICADA",18,AMBER,true); status.addView(overall);
        details=text("Introduce la dirección HTTPS del servidor PEGADOS para consultar su estado real.",12,MUTED,false);
        status.addView(details);
        updated=text("Última consulta: ninguna",11,MUTED,false); status.addView(updated);
        addCard(root,status);

        root.addView(text("DOMINIOS DEL SYSTEM CORE",11,VIOLET,true));
        domains=column(); root.addView(domains);
        addDomain("Proceso del servidor","Sin datos");
        addDomain("Base de datos","Sin datos");
        addDomain("Integraciones externas","Sin datos");
        addDomain("Autorización del propietario","Sin datos");
        addDomain("Auditoría","Sin datos");
        addDomain("Copias y recuperación","Sin datos");
        addDomain("Firma de versiones","Sin datos");

        LinearLayout safety=column();
        safety.addView(text("LÍMITES DE ESTA VERSIÓN",12,AMBER,true));
        safety.addView(text("Esta app consulta únicamente GET /v1/system/supervision. No inicia sesión de fundador, no ejecuta cambios y no sustituye la autenticación privada. No publiques el endpoint en internet hasta protegerlo con autenticación y TLS.",12,MUTED,false));
        addCard(root,safety);
        root.addView(text("SYSTEM CORE CONTROL · SOLO LECTURA · BUILD 1.1.0",10,MUTED,true));
        refresh.setOnClickListener(v->query());
        setContentView(scroll);
    }

    private void addDomain(String name,String state) {
        LinearLayout row=new LinearLayout(this); row.setOrientation(1); row.setPadding(0,9,0,9);
        row.addView(text(name,14,WHITE,true)); row.addView(text(state,11,AMBER,false));
        View line=new View(this); line.setBackgroundColor(Color.rgb(48,44,63));
        row.addView(line,new LinearLayout.LayoutParams(-1,1)); domains.addView(row);
    }
    private void query() {
        final String base=endpoint.getText().toString().trim().replaceAll("/+$","");
        if(!base.startsWith("https://") || base.contains("TU-SERVIDOR")) {
            overall.setText("FALTA CONFIGURAR HTTPS"); overall.setTextColor(AMBER);
            details.setText("Pega la URL HTTPS del servidor PEGADOS. No uses HTTP ni introduzcas contraseñas aquí.");
            return;
        }
        getPreferences(0).edit().putString("endpoint",base).apply();
        refresh.setEnabled(false); refresh.setText("CONSULTANDO...");
        overall.setText("CONSULTA EN CURSO"); overall.setTextColor(VIOLET);
        worker.execute(()->{
            HttpURLConnection connection=null;
            try {
                URL url=new URL(base+"/v1/system/supervision");
                connection=(HttpURLConnection)url.openConnection();
                connection.setRequestMethod("GET"); connection.setConnectTimeout(8000);
                connection.setReadTimeout(10000); connection.setUseCaches(false);
                connection.setRequestProperty("Accept","application/json");
                int code=connection.getResponseCode();
                InputStream in=code>=200&&code<300?connection.getInputStream():connection.getErrorStream();
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                if(in!=null){byte[] buf=new byte[2048];int n;while((n=in.read(buf))!=-1)bytes.write(buf,0,n);in.close();}
                if(code<200||code>=300) throw new IllegalStateException("HTTP "+code);
                JSONObject json=new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8));
                main.post(()->showResult(json));
            } catch(Exception e) {
                String message=e.getClass().getSimpleName()+": "+(e.getMessage()==null?"sin detalle":e.getMessage());
                main.post(()->showError(message));
            } finally {
                if(connection!=null)connection.disconnect();
                main.post(()->{refresh.setEnabled(true);refresh.setText("CONSULTAR SUPERVISIÓN");});
            }
        });
    }
    private void showResult(JSONObject json) {
        JSONObject process=json.optJSONObject("process");
        String processState=process==null?"unknown":process.optString("status","unknown");
        overall.setText("SERVIDOR RESPONDE · "+processState.toUpperCase());
        overall.setTextColor("operational".equals(processState)?GREEN:AMBER);
        details.setText("Plataforma: "+json.optString("platform","sin identificar")
            +"\nModo: "+json.optString("supervisionMode","no indicado")
            +"\nSolicitudes observadas: "+(process==null?"—":process.optLong("requestsObserved",-1))
            +"\nMemoria usada: "+(process==null?"—":process.optLong("heapUsedBytes",-1))+" bytes");
        updated.setText("Última consulta: "+json.optString("capturedAt","hora no informada"));
        domains.removeAllViews();
        JSONArray list=json.optJSONArray("domains");
        if(list==null){addDomain("Respuesta","Sin dominios disponibles");return;}
        for(int i=0;i<list.length();i++){
            JSONObject item=list.optJSONObject(i); if(item==null)continue;
            String id=item.optString("id","unknown");
            String state=item.optString("status","unknown");
            String evidence=item.optString("evidence","Sin evidencia");
            int color=("operational".equals(state)?GREEN:("not_configured".equals(state)||"not_connected".equals(state)||"not_implemented".equals(state)?AMBER:RED));
            addDomain(id.replace('_',' ').toUpperCase()+" · "+state.toUpperCase()+"\n"+evidence,color);
        }
    }
    private void addDomain(String value,String ignored) { addDomain(value,AMBER); }
    private void addDomain(String value,int color) {
        LinearLayout row=column(); row.setPadding(0,9,0,9);
        row.addView(text(value,12,color,true));
        View line=new View(this);line.setBackgroundColor(Color.rgb(48,44,63));
        row.addView(line,new LinearLayout.LayoutParams(-1,1));domains.addView(row);
    }
    private void showError(String message) {
        overall.setText("SIN CONEXIÓN"); overall.setTextColor(RED);
        details.setText("No se pudo verificar el servidor. "+message);
        updated.setText("Última consulta fallida");
    }
    @Override protected void onDestroy() { worker.shutdownNow(); super.onDestroy(); }
}
