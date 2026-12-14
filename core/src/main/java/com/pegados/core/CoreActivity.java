package com.pegados.core;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.Button;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * PEGADOS CORE — original technology command surface.
 * Live telemetry is deliberately not simulated: every disconnected domain is explicit.
 */
public final class CoreActivity extends Activity {
    private static final int BG = Color.rgb(7, 9, 18);
    private static final int PANEL = Color.rgb(18, 22, 38);
    private static final int PANEL_ALT = Color.rgb(23, 28, 47);
    private static final int WHITE = Color.rgb(245, 247, 255);
    private static final int MUTED = Color.rgb(151, 162, 188);
    private static final int VIOLET = Color.rgb(159, 126, 255);
    private static final int CYAN = Color.rgb(76, 224, 224);
    private static final int AMBER = Color.rgb(255, 190, 103);

    private TextView label(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        v.setIncludeFontPadding(true);
        return v;
    }

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        if (stroke != 0) d.setStroke(1, stroke);
        return d;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void space(LinearLayout parent, int height) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(1, height));
    }

    private void chip(LinearLayout parent, String value, int color) {
        TextView v = label(value, 10, color, true);
        v.setPadding(11, 7, 11, 7);
        v.setBackground(shape(Color.rgb(28, 32, 53), color, 28));
        parent.addView(v);
    }

    private void domain(LinearLayout root, String code, String name, String detail, String tag) {
        LinearLayout card = column();
        card.setPadding(16, 14, 16, 14);
        card.setBackground(shape(PANEL, Color.rgb(37, 44, 69), 22));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView index = label(code, 11, CYAN, true);
        top.addView(index, new LinearLayout.LayoutParams(48, -2));
        TextView title = label(name, 15, WHITE, true);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        chip(top, "OFFLINE", AMBER);
        card.addView(top);
        space(card, 7);
        card.addView(label(detail, 12, MUTED, false));
        space(card, 10);
        card.addView(label(tag, 10, AMBER, true));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = 10;
        root.addView(card, p);
    }

    private void metric(LinearLayout row, String value, String caption, int accent) {
        LinearLayout cell = column();
        cell.setPadding(13, 12, 8, 12);
        cell.setBackground(shape(PANEL_ALT, 0, 18));
        cell.addView(label(value, 22, accent, true));
        cell.addView(label(caption, 10, MUTED, true));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(0, 0, 8, 0);
        row.addView(cell, p);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        LinearLayout root = column();
        root.setPadding(20, 22, 20, 28);
        scroll.addView(root);

        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        TextView mark = label("P", 22, WHITE, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(shape(VIOLET, 0, 14));
        brand.addView(mark, new LinearLayout.LayoutParams(42, 42));
        LinearLayout brandText = column();
        brandText.setPadding(11, 0, 0, 0);
        brandText.addView(label("PEGADOS", 13, WHITE, true));
        brandText.addView(label("TECHNOLOGY COMMAND", 9, MUTED, true));
        brand.addView(brandText, new LinearLayout.LayoutParams(0, -2, 1));
        chip(brand, "CORE / 01", CYAN);
        root.addView(brand);

        space(root, 26);
        root.addView(label("PLATAFORMA TECNOLÓGICA", 10, VIOLET, true));
        space(root, 5);
        root.addView(label("CORE", 42, WHITE, true));
        root.addView(label("Centro de mando de la tecnología PEGADOS", 14, MUTED, false));
        space(root, 17);

        LinearLayout hero = column();
        hero.setPadding(17, 16, 17, 16);
        hero.setBackground(shape(Color.rgb(25, 25, 49), Color.rgb(82, 67, 133), 22));
        LinearLayout heroTop = new LinearLayout(this);
        heroTop.setGravity(Gravity.CENTER_VERTICAL);
        heroTop.addView(label("ESTADO DE LA PLATAFORMA", 10, WHITE, true),
            new LinearLayout.LayoutParams(0, -2, 1));
        chip(heroTop, "SIN TELEMETRÍA", AMBER);
        hero.addView(heroTop);
        space(hero, 13);
        hero.addView(label("Consola preparada · conexiones pendientes", 16, WHITE, true));
        space(hero, 5);
        hero.addView(label("No se inventan métricas. CORE mostrará salud real cuando los servicios de lectura estén conectados y autenticados.", 12, MUTED, false));
        root.addView(hero);

        space(root, 12);
        LinearLayout live = column();
        live.setPadding(15, 14, 15, 14);
        live.setBackground(shape(PANEL_ALT, Color.rgb(55, 62, 92), 18));
        live.addView(label("FUENTE DE SUPERVISIÓN HTTPS", 10, CYAN, true));
        EditText serverUrl = new EditText(this);
        serverUrl.setSingleLine(true);
        serverUrl.setTextSize(12);
        serverUrl.setTextColor(WHITE);
        serverUrl.setHintTextColor(MUTED);
        serverUrl.setHint("https://tu-servidor-pegados");
        serverUrl.setBackground(shape(PANEL, Color.rgb(55, 62, 92), 12));
        serverUrl.setPadding(12, 8, 12, 8);
        live.addView(serverUrl);
        EditText bearerToken = new EditText(this);
        bearerToken.setSingleLine(true);
        bearerToken.setTextSize(12);
        bearerToken.setTextColor(WHITE);
        bearerToken.setHintTextColor(MUTED);
        bearerToken.setHint("Token de supervisión (Bearer)");
        bearerToken.setInputType(129);
        bearerToken.setBackground(shape(PANEL, Color.rgb(55, 62, 92), 12));
        bearerToken.setPadding(12, 8, 12, 8);
        live.addView(bearerToken);
        TextView liveStatus = label("SIN CONEXIÓN VERIFICADA · Configura HTTPS y token de solo lectura.", 11, AMBER, true);
        live.addView(liveStatus);
        Button refresh = new Button(this);
        refresh.setText("CONSULTAR ESTADO REAL");
        live.addView(refresh);
        refresh.setOnClickListener(v -> {
            String base = serverUrl.getText().toString().trim().replaceAll("/+$", "");
            String token = bearerToken.getText().toString().trim();
            if (!base.startsWith("https://") || token.length() < 32) {
                liveStatus.setText("SE REQUIERE HTTPS Y TOKEN VÁLIDO (32+ CARACTERES)");
                liveStatus.setTextColor(AMBER);
                return;
            }
            refresh.setEnabled(false);
            liveStatus.setText("CONSULTANDO SERVIDOR...");
            new Thread(() -> {
                HttpURLConnection conn = null;
                try {
                    conn = (HttpURLConnection) new URL(base + "/v1/system/supervision").openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(10000);
                    conn.setRequestProperty("Accept", "application/json");
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                    int code = conn.getResponseCode();
                    if (code < 200 || code >= 300) throw new IllegalStateException("HTTP " + code);
                    InputStream in = conn.getInputStream();
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    byte[] buffer = new byte[2048];
                    int count;
                    while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                    in.close();
                    JSONObject data = new JSONObject(out.toString("UTF-8"));
                    JSONObject process = data.optJSONObject("process");
                    String result = "SERVIDOR RESPONDE · " + data.optString("platform", "PEGADOS")
                        + "\\nModo: " + data.optString("supervisionMode", "no indicado")
                        + "\\nProceso: " + (process == null ? "sin evidencia" : process.optString("status", "unknown"))
                        + "\\nDominios informados: " + (data.optJSONArray("domains") == null ? 0 : data.optJSONArray("domains").length());
                    runOnUiThread(() -> { liveStatus.setText(result); liveStatus.setTextColor(CYAN); });
                } catch (Exception ex) {
                    runOnUiThread(() -> { liveStatus.setText("NO VERIFICADO · " + ex.getClass().getSimpleName()); liveStatus.setTextColor(AMBER); });
                } finally {
                    if (conn != null) conn.disconnect();
                    runOnUiThread(() -> refresh.setEnabled(true));
                }
            }).start();
        });
        root.addView(live);

        space(root, 14);
        LinearLayout metrics = new LinearLayout(this);
        metric(metrics, "07", "DOMINIOS", CYAN);
        metric(metrics, "00", "FUENTES LIVE", AMBER);
        metric(metrics, "0", "ALERTAS RECIBIDAS", VIOLET);
        root.addView(metrics);

        space(root, 24);
        root.addView(label("MAPA TECNOLÓGICO", 10, VIOLET, true));
        space(root, 4);
        root.addView(label("Capas bajo supervisión", 21, WHITE, true));
        space(root, 12);

        domain(root, "01", "Arquitectura y servicios",
            "Módulos, dependencias, contratos, servicios y APIs internas.",
            "FUENTE PENDIENTE · NO VERIFICADO");
        domain(root, "02", "Infraestructura y red",
            "Servidores, disponibilidad, latencia, almacenamiento y respaldos.",
            "FUENTE PENDIENTE · NO VERIFICADO");
        domain(root, "03", "Datos y persistencia",
            "Bases de datos, integridad, migraciones y continuidad de datos.",
            "FUENTE PENDIENTE · NO VERIFICADO");
        domain(root, "04", "Seguridad e identidad",
            "Autenticación, permisos, sesiones, auditoría y protección de secretos.",
            "FUENTE PENDIENTE · NO VERIFICADO");
        domain(root, "05", "Motor y clientes",
            "Reproductor, aplicaciones Android, web, TV e integraciones.",
            "FUENTE PENDIENTE · NO VERIFICADO");
        domain(root, "06", "Versiones y despliegues",
            "Compilaciones, releases, compatibilidad, cambios y reversión.",
            "FUENTE PENDIENTE · NO VERIFICADO");
        domain(root, "07", "Observabilidad",
            "Métricas, registros, trazas, alertas e incidentes tecnológicos.",
            "FUENTE PENDIENTE · NO VERIFICADO");

        space(root, 8);
        LinearLayout footer = column();
        footer.setPadding(16, 15, 16, 15);
        footer.setBackground(shape(Color.rgb(14, 17, 29), 0, 18));
        footer.addView(label("ROLES DEL ECOSISTEMA", 10, CYAN, true));
        space(footer, 7);
        footer.addView(label("CORE  ·  supervisión tecnológica global", 12, WHITE, true));
        footer.addView(label("CONTROL  ·  operación de ENTRETENIMIENTO", 12, MUTED, false));
        footer.addView(label("ENTRENAMIENTO  ·  pruebas y validación", 12, MUTED, false));
        space(footer, 10);
        footer.addView(label("BUILD 0.2.0  /  MODO DE SOLO LECTURA", 9, VIOLET, true));
        root.addView(footer);

        setContentView(scroll);
    }
}
