package com.pegados.core;

import android.app.Activity;
import android.app.KeyguardManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.SharedPreferences;
import android.util.Base64;
import android.widget.EditText;
import android.widget.Button;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URL;
import java.net.URI;
import java.net.HttpURLConnection;
import javax.net.ssl.HttpsURLConnection;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * PEGADOS CORE — original technology command surface.
 * Live telemetry is deliberately not simulated: every disconnected domain is explicit.
 */
public final class CoreActivity extends Activity {
    private static final String KEY_ALIAS = "pegados.core.owner.config.v1";
    private static final int OWNER_AUTH_REQUEST = 701;
    private static boolean ownerDeviceAuthenticated = false;
    private static final String PREFS = "pegados_core_private";
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor();
    private final TextView[] domainStateLabels = new TextView[7];
    private final TextView[] domainDetailLabels = new TextView[7];
    private final TextView[] domainSourceLabels = new TextView[7];
    private TextView platformHeadline;
    private TextView liveServerMetric;
    private TextView alertMetric;
    private TextView eventHistoryView;
    private TextView telemetryStatusLabel;
    private TextView infrastructureHeadline;
    private TextView connectionModeLabel;
    private TextView processMetricsLabel;
    private static final int BG = Color.rgb(7, 9, 18);
    private static final int PANEL = Color.rgb(18, 22, 38);
    private static final int PANEL_ALT = Color.rgb(23, 28, 47);
    private static final int WHITE = Color.rgb(245, 247, 255);
    private static final int MUTED = Color.rgb(151, 162, 188);
    private static final int VIOLET = Color.rgb(159, 126, 255);
    private static final int CYAN = Color.rgb(76, 224, 224);
    private static final int AMBER = Color.rgb(255, 190, 103);


    private void styleActionButton(Button button, int accent, boolean primary) {
        button.setAllCaps(false);
        button.setTextSize(13);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        button.setTextColor(primary ? Color.rgb(8, 12, 24) : WHITE);
        button.setGravity(Gravity.CENTER);
        button.setPadding(18, 14, 18, 14);
        button.setMinHeight(54);
        button.setBackground(shape(primary ? accent : Color.rgb(27, 32, 51), primary ? 0 : accent, 18));
        button.setBackgroundTintList((ColorStateList) null);
        button.setElevation(2f);
        button.setLetterSpacing(0.015f);
    }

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

    private TextView chip(LinearLayout parent, String value, int color) {
        TextView v = label(value, 10, color, true);
        v.setPadding(11, 7, 11, 7);
        v.setBackground(shape(Color.rgb(28, 32, 53), color, 28));
        parent.addView(v);
        return v;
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
        int domainIndex = Integer.parseInt(code) - 1;
        TextView state = label("PENDIENTE", 10, AMBER, true);
        state.setPadding(11, 7, 11, 7);
        state.setBackground(shape(Color.rgb(28, 32, 53), AMBER, 28));
        top.addView(state);
        domainStateLabels[domainIndex] = state;
        card.addView(top);
        space(card, 7);
        TextView detailView = label(detail, 12, MUTED, false);
        domainDetailLabels[domainIndex] = detailView;
        card.addView(detailView);
        space(card, 10);
        TextView sourceView = label(tag, 10, AMBER, true);
        domainSourceLabels[domainIndex] = sourceView;
        card.addView(sourceView);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = 10;
        root.addView(card, p);
    }

    private TextView metric(LinearLayout row, String value, String caption, int accent) {
        LinearLayout cell = column();
        cell.setPadding(13, 12, 8, 12);
        cell.setBackground(shape(PANEL_ALT, 0, 18));
        TextView valueView = label(value, 22, accent, true);
        cell.addView(valueView);
        cell.addView(label(caption, 10, MUTED, true));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(0, 0, 8, 0);
        row.addView(cell, p);
        return valueView;
    }

    private boolean isValidServerEndpoint(String endpoint) {
        if (endpoint == null || endpoint.length() > 2048 || !endpoint.equals(endpoint.trim())) return false;
        try {
            URI uri = new URI(endpoint);
            String scheme = uri.getScheme();
            int port = uri.getPort();
            return scheme != null
                && "https".equalsIgnoreCase(scheme)
                && uri.getHost() != null
                && !uri.getHost().isEmpty()
                && uri.getUserInfo() == null
                && uri.getQuery() == null
                && uri.getFragment() == null
                && (port == -1 || (port >= 1 && port <= 65535));
        } catch (Exception ignored) {
            return false;
        }
    }

    private SecretKey privateConfigKey() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (!store.containsAlias(KEY_ALIAS)) {
            KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
            generator.generateKey();
        }
        return (SecretKey) store.getKey(KEY_ALIAS, null);
    }

    private void savePrivateConfig(String endpoint, String token, String founderToken) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, privateConfigKey());
        byte[] encrypted = cipher.doFinal((endpoint + "\n" + token + "\n" + founderToken).getBytes(StandardCharsets.UTF_8));
        byte[] iv = cipher.getIV();
        byte[] packed = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, packed, 0, iv.length);
        System.arraycopy(encrypted, 0, packed, iv.length, encrypted.length);
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString("owner_config", Base64.encodeToString(packed, Base64.NO_WRAP)).apply();
    }

    private String[] loadPrivateConfig() throws Exception {
        String encoded = getSharedPreferences(PREFS, MODE_PRIVATE).getString("owner_config", null);
        if (encoded == null) return null;
        byte[] packed = Base64.decode(encoded, Base64.NO_WRAP);
        if (packed.length < 29) throw new IllegalStateException("Configuración privada incompleta");
        byte[] iv = new byte[12];
        byte[] encrypted = new byte[packed.length - 12];
        System.arraycopy(packed, 0, iv, 0, 12);
        System.arraycopy(packed, 12, encrypted, 0, encrypted.length);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, privateConfigKey(), new GCMParameterSpec(128, iv));
        String[] values = new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8).split("\n", 2);
        if (values.length == 2) return new String[]{values[0], values[1], ""};
        if (values.length != 3) throw new IllegalStateException("Configuración privada inválida");
        return values;
    }

    private void refreshEventHistory(String endpoint, String token, TextView target) {
        networkExecutor.execute(() -> {
            HttpsURLConnection connection = null;
            try {
                URL url = new URL(endpoint.replaceAll("/+$", "") + "/v1/core/events?limit=5");
                connection = (HttpsURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty("Authorization", "Bearer " + token);
                int code = connection.getResponseCode();
                if (code != 200) throw new IllegalStateException("HTTP " + code);
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                try (InputStream input = connection.getInputStream()) {
                    byte[] buffer = new byte[2048];
                    int read;
                    while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
                }
                JSONArray events = new JSONObject(output.toString("UTF-8")).getJSONArray("events");
                StringBuilder lines = new StringBuilder();
                for (int i = 0; i < events.length(); i++) {
                    JSONObject event = events.getJSONObject(i);
                    lines.append("DOMINIO ").append(event.optString("domain_id"))
                        .append(" · ").append(event.optString("state").toUpperCase(java.util.Locale.ROOT))
                        .append("\n").append(event.optString("detail")).append("\n");
                }
                final String result = events.length() == 0 ? "Sin alertas registradas todavía." : lines.toString();
                mainHandler.post(() -> target.setText(result));
            } catch (Exception error) {
                mainHandler.post(() -> target.setText("Historial de eventos pendiente de consulta."));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void sendPegasusMessage(String message, TextView transcript, Button sendButton) {
        networkExecutor.execute(() -> {
            HttpsURLConnection connection = null;
            try {
                String[] config = loadPrivateConfig();
                if (config == null || config.length < 3 || config[2].length() < 40 || config[1].equals(config[2])) {
                    throw new IllegalStateException("Configura el token exclusivo del fundador para PEGASUS IA.");
                }
                String endpoint = config[0].replaceAll("/+$", "");
                if (!isValidServerEndpoint(endpoint)) throw new IllegalStateException("Servidor HTTPS no válido.");
                JSONObject request = new JSONObject();
                request.put("message", message);
                byte[] body = request.toString().getBytes(StandardCharsets.UTF_8);
                if (body.length > 12000) throw new IllegalArgumentException("El mensaje supera el límite permitido.");
                URL url = new URL(endpoint + "/v1/pegasus/chat");
                connection = (HttpsURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(45000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Authorization", "Bearer " + config[2]);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Accept", "application/json");
                connection.setFixedLengthStreamingMode(body.length);
                try (java.io.OutputStream output = connection.getOutputStream()) {
                    output.write(body);
                }
                int code = connection.getResponseCode();
                InputStream input = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                if (input != null) {
                    byte[] buffer = new byte[2048];
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        if (output.size() + read > 65536) throw new IllegalStateException("Respuesta del servidor demasiado grande.");
                        output.write(buffer, 0, read);
                    }
                    input.close();
                }
                JSONObject payload = new JSONObject(output.toString("UTF-8"));
                if (code != 200) {
                    String error = payload.optString("error", "HTTP " + code);
                    throw new IllegalStateException("PEGASUS no disponible: " + error);
                }
                String answer = payload.optString("answer", "").trim();
                if (answer.isEmpty()) throw new IllegalStateException("PEGASUS devolvió una respuesta vacía.");
                JSONArray contributors = payload.optJSONArray("contributors");
                StringBuilder display = new StringBuilder("PEGASUS IA\\n").append(answer);
                if (contributors != null && contributors.length() > 0) {
                    display.append("\\n\\nAnálisis interno: ");
                    for (int i = 0; i < contributors.length(); i++) {
                        if (i > 0) display.append(", ");
                        display.append(contributors.optString(i));
                    }
                }
                final String result = display.toString();
                mainHandler.post(() -> {
                    transcript.setText(result);
                    sendButton.setEnabled(true);
                    sendButton.setText("ENVIAR A PEGASUS IA");
                    sendButton.setAlpha(1f);
                });
            } catch (Exception error) {
                final String messageText = error.getMessage() == null ? "No se pudo conectar con PEGASUS IA." : error.getMessage();
                mainHandler.post(() -> {
                    transcript.setText("PEGASUS IA · CONEXIÓN NO DISPONIBLE\\n" + messageText);
                    sendButton.setEnabled(true);
                    sendButton.setText("REINTENTAR");
                    sendButton.setAlpha(1f);
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void refreshOwnServer(final TextView status, final TextView domains) {
        networkExecutor.execute(() -> {
            HttpsURLConnection connection = null;
            try {
                String[] config = loadPrivateConfig();
                if (config == null) throw new IllegalStateException("Configura primero el servidor privado PEGADOS.");
                String endpoint = config[0].replaceAll("/+$", "");
                if (!isValidServerEndpoint(endpoint)) throw new IllegalStateException("La URL del servidor no es válida. Usa HTTPS y un dominio válido, sin usuario, contraseña, consulta ni fragmento.");
                long requestStarted = System.nanoTime();
                URL url = new URL(endpoint + "/v1/core/overview");
                connection = (HttpsURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty("Authorization", "Bearer " + config[1]);
                connection.setRequestProperty("Accept", "application/json");
                int code = connection.getResponseCode();
                InputStream input = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[2048];
                int read;
                while (input != null && (read = input.read(buffer)) != -1) output.write(buffer, 0, read);
                if (input != null) input.close();
                if (code != 200) throw new IllegalStateException("Servidor PEGADOS respondió HTTP " + code);
                long latencyMs = (System.nanoTime() - requestStarted) / 1_000_000L;
                JSONObject payload = new JSONObject(output.toString("UTF-8"));
                JSONObject metrics = payload.optJSONObject("metrics");
                long uptimeMs = metrics == null ? 0L : metrics.optLong("uptimeMs", 0L);
                long requestsObserved = metrics == null ? 0L : metrics.optLong("requestsObserved", 0L);
                long processRssBytes = metrics == null ? 0L : metrics.optLong("processRssBytes", 0L);
                long processPeakRssBytes = metrics == null ? 0L : metrics.optLong("processPeakRssBytes", 0L);
                JSONArray list = payload.getJSONArray("domains");
                int online = 0, degraded = 0, offline = 0, pending = 0;
                StringBuilder summary = new StringBuilder();
                for (int i = 0; i < list.length(); i++) {
                    JSONObject item = list.getJSONObject(i);
                    String state = item.optString("status", "pending");
                    if ("online".equals(state)) online++;
                    else if ("degraded".equals(state)) degraded++;
                    else if ("offline".equals(state)) offline++;
                    else pending++;
                    summary.append(item.optString("id")).append("  ")
                        .append(item.optString("name")).append("  ·  ")
                        .append(state.toUpperCase(java.util.Locale.ROOT)).append("\n");
                    final int index = Integer.parseInt(item.optString("id", "00")) - 1;
                    if (index >= 0 && index < 7) {
                        final String stateLabel = state.toUpperCase(java.util.Locale.ROOT);
                        final int stateColor = "online".equals(state) ? CYAN : ("pending".equals(state) ? MUTED : AMBER);
                        final String detailText = item.optString("detail", item.optString("description", ""));
                        final String sourceText = item.optString("source", "Fuente sin identificar") + " · " + detailText;
                        mainHandler.post(() -> {
                            if (domainStateLabels[index] != null) {
                                domainStateLabels[index].setText(stateLabel);
                                domainStateLabels[index].setTextColor(stateColor);
                                domainStateLabels[index].setBackground(shape(Color.rgb(28, 32, 53), stateColor, 28));
                            }
                            if (domainDetailLabels[index] != null) domainDetailLabels[index].setText(item.optString("description", ""));
                            if (domainSourceLabels[index] != null) domainSourceLabels[index].setText(sourceText);
                        });
                    }
                }
                final int activeCount = online;
                final int alertCount = degraded + offline;
                final int totalDomains = list.length();
                final String line = "SERVIDOR PEGADOS CONECTADO · " + activeCount + "/" + totalDomains
                    + " ACTIVOS · " + degraded + " DEGRADADOS · " + offline + " OFFLINE · " + pending + " PENDIENTES";
                final String detail = summary.toString();
                final String processMetrics = "LATENCIA " + latencyMs + " ms  ·  UPTIME " + (uptimeMs / 1000L) + " s\nPETICIONES " + requestsObserved + "  ·  RSS " + (processRssBytes / 1048576L) + "/" + (processPeakRssBytes / 1048576L) + " MB";
                refreshEventHistory(endpoint, config[1], eventHistoryView);
                mainHandler.post(() -> {
                    if (telemetryStatusLabel != null) {
                        telemetryStatusLabel.setText("TELEMETRÍA ACTIVA");
                        telemetryStatusLabel.setTextColor(CYAN);
                        telemetryStatusLabel.setBackground(shape(Color.rgb(28, 32, 53), CYAN, 28));
                    }
                    if (infrastructureHeadline != null) infrastructureHeadline.setText("PEGADOS SERVER · INFRAESTRUCTURA CONECTADA");
                    if (connectionModeLabel != null) connectionModeLabel.setText("CONEXIÓN HTTPS · AUTENTICADA");
                    if (processMetricsLabel != null) processMetricsLabel.setText(processMetrics);
                    status.setText(line);
                    status.setTextColor(activeCount == totalDomains ? CYAN : AMBER);
                    if (platformHeadline != null) platformHeadline.setText("PEGADOS SERVER conectado · " + activeCount + " de " + totalDomains + " dominios activos");
                    if (liveServerMetric != null) liveServerMetric.setText("01");
                    if (alertMetric != null) alertMetric.setText(String.valueOf(alertCount));
                    domains.setText(detail);
                });
            } catch (Exception error) {
                final String message = error.getMessage() == null ? "No se pudo consultar el servidor PEGADOS." : error.getMessage();
                mainHandler.post(() -> {
                    if (telemetryStatusLabel != null) {
                        telemetryStatusLabel.setText("SIN TELEMETRÍA");
                        telemetryStatusLabel.setTextColor(AMBER);
                        telemetryStatusLabel.setBackground(shape(Color.rgb(28, 32, 53), AMBER, 28));
                    }
                    if (infrastructureHeadline != null) infrastructureHeadline.setText("NÚCLEO PROPIO · CONEXIÓN NO VERIFICADA");
                    if (connectionModeLabel != null) connectionModeLabel.setText("MODO LOCAL · SIN CONEXIÓN VERIFICADA");
                    for (int i = 0; i < domainStateLabels.length; i++) {
                        final int index = i;
                        mainHandler.post(() -> {
                            if (domainStateLabels[index] != null) {
                                domainStateLabels[index].setText("PENDIENTE");
                                domainStateLabels[index].setTextColor(AMBER);
                                domainStateLabels[index].setBackground(shape(Color.rgb(28, 32, 53), AMBER, 28));
                            }
                            if (domainSourceLabels[index] != null) domainSourceLabels[index].setText("FUENTE SIN CONEXIÓN · NO VERIFICADO");
                        });
                    }
                    status.setText("SIN CONEXIÓN VERIFICADA · " + message);
                    status.setTextColor(AMBER);
                    if (platformHeadline != null) platformHeadline.setText("Consola local · servidor propio sin conexión verificada");
                    if (liveServerMetric != null) liveServerMetric.setText("00");
                    if (alertMetric != null) alertMetric.setText("--");
                    domains.setText("Los estados no se inventan. Se mostrarán cuando el servidor propio responda.");
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (!ownerDeviceAuthenticated) {
            KeyguardManager keyguard = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            if (keyguard == null || !keyguard.isDeviceSecure()) {
                TextView blocked = label("ACCESO BLOQUEADO\\nConfigura primero un PIN, patrón o contraseña segura en este dispositivo. PEGADOS CORE no abrirá la consola sin autenticación del dispositivo.", 16, WHITE, true);
                blocked.setPadding(28, 40, 28, 40);
                blocked.setBackgroundColor(BG);
                setContentView(blocked);
                return;
            }
            android.content.Intent credentialPrompt = keyguard.createConfirmDeviceCredentialIntent(
                "Acceso privado a PEGADOS CORE",
                "Confirma la identidad del propietario para abrir la consola."
            );
            if (credentialPrompt == null) {
                TextView blocked = label("ACCESO BLOQUEADO\\nNo se pudo iniciar la autenticación segura del dispositivo.", 16, WHITE, true);
                blocked.setPadding(28, 40, 28, 40);
                blocked.setBackgroundColor(BG);
                setContentView(blocked);
                return;
            }
            startActivityForResult(credentialPrompt, OWNER_AUTH_REQUEST);
            return;
        }
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Color.rgb(8, 11, 22), Color.rgb(13, 17, 33), BG}));
        scroll.setClipToPadding(false);
        LinearLayout root = column();
        root.setPadding(18, 20, 18, 30);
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
        telemetryStatusLabel = chip(heroTop, "SIN TELEMETRÍA", AMBER);
        hero.addView(heroTop);
        space(hero, 13);
        platformHeadline = label("Consola preparada · conexiones pendientes", 16, WHITE, true);
        hero.addView(platformHeadline);
        space(hero, 5);
        hero.addView(label("No se inventan métricas. CORE mostrará salud real cuando los servicios de lectura estén conectados y autenticados.", 12, MUTED, false));
        root.addView(hero);

        space(root, 12);
        LinearLayout live = column();
        live.setPadding(15, 14, 15, 14);
        live.setBackground(shape(PANEL_ALT, Color.rgb(55, 62, 92), 18));
        live.addView(label("PEGADOS SERVER · INFRAESTRUCTURA PROPIA", 10, CYAN, true));
        space(live, 7);
        infrastructureHeadline = label("NÚCLEO PROPIO · DESPLIEGUE PENDIENTE", 14, AMBER, true);
        live.addView(infrastructureHeadline);
        space(live, 5);
        live.addView(label("CORE ya no consulta GitHub ni depende de servicios externos para mostrar esta consola. El servidor central PEGADOS debe desplegarse y autenticarse antes de habilitar telemetría real.", 12, MUTED, false));
        space(live, 10);
        connectionModeLabel = label("MODO LOCAL · SIN CONEXIÓN VERIFICADA", 10, CYAN, true);
        live.addView(connectionModeLabel);
        space(live, 8);
        processMetricsLabel = label("LATENCIA --  ·  UPTIME --\nPETICIONES --  ·  MEMORIA --", 11, MUTED, true);
        processMetricsLabel.setBackground(shape(Color.rgb(14, 19, 34), Color.rgb(49, 58, 87), 14));
        processMetricsLabel.setPadding(12, 11, 12, 11);
        live.addView(processMetricsLabel);
        root.addView(live);

        space(root, 12);
        LinearLayout ownServer = column();
        ownServer.setPadding(15, 14, 15, 14);
        ownServer.setBackground(shape(PANEL, Color.rgb(48, 60, 88), 18));
        ownServer.addView(label("CONEXIÓN PRIVADA · PEGADOS SERVER", 10, CYAN, true));
        space(ownServer, 8);
        EditText endpointInput = new EditText(this);
        endpointInput.setSingleLine(true);
        endpointInput.setTextSize(13);
        endpointInput.setTextColor(WHITE);
        endpointInput.setHintTextColor(MUTED);
        endpointInput.setHint("https://core.tu-dominio-pegados");
        endpointInput.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        endpointInput.setPadding(12, 9, 12, 9);
        endpointInput.setBackground(shape(PANEL_ALT, Color.rgb(57, 67, 94), 12));
        ownServer.addView(endpointInput);
        space(ownServer, 7);
        EditText tokenInput = new EditText(this);
        tokenInput.setSingleLine(true);
        tokenInput.setTextSize(13);
        tokenInput.setTextColor(WHITE);
        tokenInput.setHintTextColor(MUTED);
        tokenInput.setHint("Token privado del propietario (no se muestra)");
        tokenInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        tokenInput.setPadding(12, 9, 12, 9);
        tokenInput.setBackground(shape(PANEL_ALT, Color.rgb(57, 67, 94), 12));
        ownServer.addView(tokenInput);
        space(ownServer, 7);
        EditText founderTokenInput = new EditText(this);
        founderTokenInput.setSingleLine(true);
        founderTokenInput.setTextSize(13);
        founderTokenInput.setTextColor(WHITE);
        founderTokenInput.setHintTextColor(MUTED);
        founderTokenInput.setHint("Token EXCLUSIVO de PEGASUS IA (distinto al token de lectura)");
        founderTokenInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        founderTokenInput.setPadding(12, 9, 12, 9);
        founderTokenInput.setBackground(shape(PANEL_ALT, Color.rgb(92, 74, 145), 12));
        ownServer.addView(founderTokenInput);
        space(ownServer, 8);
        TextView serverStatus = label("SERVIDOR PROPIO SIN CONFIGURAR", 11, AMBER, true);
        ownServer.addView(serverStatus);
        space(ownServer, 6);
        TextView domainStatus = label("Los siete dominios aparecerán aquí cuando PEGADOS SERVER esté desplegado y autenticado.", 11, MUTED, false);
        ownServer.addView(domainStatus);
        space(ownServer, 8);
        ownServer.addView(label("ÚLTIMOS EVENTOS REGISTRADOS", 10, CYAN, true));
        space(ownServer, 4);
        eventHistoryView = label("Historial de eventos pendiente de consulta.", 11, MUTED, false);
        ownServer.addView(eventHistoryView);
        space(ownServer, 9);
        Button saveServer = new Button(this);
        saveServer.setText("GUARDAR Y CONSULTAR SERVIDOR PROPIO");
        styleActionButton(saveServer, CYAN, true);
        saveServer.setOnClickListener(view -> {
            String endpoint = endpointInput.getText().toString().trim();
            String token = tokenInput.getText().toString().trim();
            String founderToken = founderTokenInput.getText().toString().trim();
            if (!isValidServerEndpoint(endpoint) || token.length() < 40 || founderToken.length() < 40 || token.equals(founderToken)) {
                Toast.makeText(this, "Ingresa HTTPS y dos tokens distintos de al menos 40 caracteres: lectura y fundador PEGASUS.", Toast.LENGTH_LONG).show();
                return;
            }
            try {
                savePrivateConfig(endpoint, token, founderToken);
                tokenInput.setText("");
                founderTokenInput.setText("");
                Toast.makeText(this, "Configuración guardada cifrada en este dispositivo.", Toast.LENGTH_SHORT).show();
                refreshOwnServer(serverStatus, domainStatus);
            } catch (Exception error) {
                serverStatus.setText("NO SE PUDO GUARDAR LA CONFIGURACIÓN SEGURA");
                serverStatus.setTextColor(AMBER);
            }
        });
        ownServer.addView(saveServer);
        Button refreshServer = new Button(this);
        refreshServer.setText("ACTUALIZAR ESTADO REAL");
        styleActionButton(refreshServer, VIOLET, false);
        refreshServer.setOnClickListener(view -> refreshOwnServer(serverStatus, domainStatus));
        ownServer.addView(refreshServer);
        root.addView(ownServer);
        try {
            String[] saved = loadPrivateConfig();
            if (saved != null) {
                endpointInput.setText(saved[0]);
                serverStatus.setText(saved.length > 2 && !saved[2].isEmpty()
                    ? "SERVIDOR Y CREDENCIAL PEGASUS CONFIGURADOS · PULSA ACTUALIZAR PARA VERIFICAR"
                    : "SERVIDOR CONFIGURADO · FALTA TOKEN EXCLUSIVO PEGASUS");
            }
        } catch (Exception ignored) {
            serverStatus.setText("CONFIGURACIÓN PRIVADA DAÑADA · VUELVE A CONFIGURAR");
        }

        space(root, 14);
        LinearLayout assistantAccess = column();
        assistantAccess.setPadding(16, 15, 16, 15);
        assistantAccess.setBackground(shape(Color.rgb(20, 25, 43), Color.rgb(92, 74, 145), 20));
        LinearLayout assistantHeader = new LinearLayout(this);
        assistantHeader.setGravity(Gravity.CENTER_VERTICAL);
        assistantHeader.addView(label("PEGASUS IA · INTELIGENCIA CENTRAL", 10, VIOLET, true),
            new LinearLayout.LayoutParams(0, -2, 1));
        chip(assistantHeader, "MOTOR NO CONECTADO", AMBER);
        assistantAccess.addView(assistantHeader);
        space(assistantAccess, 9);
        assistantAccess.addView(label("PEGASUS IA", 22, WHITE, true));
        space(assistantAccess, 4);
        assistantAccess.addView(label("Un solo cerebro. Un equipo interno de especialistas. Una respuesta para el fundador.", 13, CYAN, true));
        space(assistantAccess, 7);
        assistantAccess.addView(label("Estado actual: interfaz identificada; conexión a modelos y memoria conversacional todavía pendiente.", 12, MUTED, false));
        space(assistantAccess, 7);
        assistantAccess.addView(label("Supervisión técnica bajo autorización del propietario.", 15, WHITE, true));
        space(assistantAccess, 6);
        assistantAccess.addView(label("Permiso previsto: CORE de solo lectura. Sin acceso a contraseñas, tokens maestros, claves de firma, secretos, archivos privados ni consola del servidor.", 12, MUTED, false));
        space(assistantAccess, 8);
        assistantAccess.addView(label("CONTROL permanece separado. Cada operación sensible necesitará tu aprobación expresa y verificable.", 12, MUTED, false));
        space(assistantAccess, 10);
        TextView chatIntro = label("CHAT PRIVADO · PEGASUS IA", 11, CYAN, true);
        assistantAccess.addView(chatIntro);
        space(assistantAccess, 7);
        LinearLayout chatTranscript = column();
        chatTranscript.setPadding(12, 12, 12, 12);
        chatTranscript.setBackground(shape(Color.rgb(12, 17, 31), Color.rgb(47, 58, 83), 14));
        chatTranscript.addView(label("PEGASUS IA", 10, VIOLET, true));
        space(chatTranscript, 4);
        chatTranscript.addView(label("Soy el asistente central de PEGADOS. Mi interfaz está preparada, pero todavía no tengo una conexión privada autenticada al motor de modelos. Cuando esté habilitada podré analizar tus consultas y reunir los resultados del equipo interno en una sola respuesta.", 12, MUTED, false));
        assistantAccess.addView(chatTranscript);
        space(assistantAccess, 8);
        EditText chatInput = new EditText(this);
        chatInput.setSingleLine(false);
        chatInput.setMinLines(2);
        chatInput.setMaxLines(4);
        chatInput.setTextSize(13);
        chatInput.setTextColor(WHITE);
        chatInput.setHintTextColor(MUTED);
        chatInput.setHint("Escribe a PEGASUS IA...");
        chatInput.setEnabled(true);
        chatInput.setPadding(12, 10, 12, 10);
        chatInput.setBackground(shape(PANEL_ALT, Color.rgb(57, 67, 94), 12));
        assistantAccess.addView(chatInput);
        space(assistantAccess, 6);
        Button assistantConnect = new Button(this);
        assistantConnect.setText("ENVIAR A PEGASUS IA");
        styleActionButton(assistantConnect, CYAN, true);
        assistantConnect.setOnClickListener(view -> {
            String message = chatInput.getText().toString().trim();
            if (message.isEmpty()) {
                Toast.makeText(this, "Escribe tu consulta para PEGASUS IA.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (message.length() > 8000) {
                Toast.makeText(this, "La consulta supera el límite de 8.000 caracteres.", Toast.LENGTH_LONG).show();
                return;
            }
            chatInput.setText("");
            chatTranscript.removeAllViews();
            chatTranscript.addView(label("TÚ", 10, CYAN, true));
            space(chatTranscript, 4);
            chatTranscript.addView(label(message, 12, WHITE, false));
            space(chatTranscript, 8);
            chatTranscript.addView(label("PEGASUS IA · CONSULTANDO SERVIDOR PRIVADO...", 10, VIOLET, true));
            assistantConnect.setEnabled(false);
            assistantConnect.setText("CONSULTANDO...");
            sendPegasusMessage(message, (TextView) chatTranscript.getChildAt(chatTranscript.getChildCount() - 1), assistantConnect);
        });
        assistantAccess.addView(assistantConnect);
        space(assistantAccess, 5);
        assistantAccess.addView(label("El chat envía consultas solo por HTTPS y usa la credencial exclusiva del fundador, separada del token de lectura. Si el servidor o el motor no están configurados, mostrará el error real; no simula respuestas.", 10, AMBER, false));
        root.addView(assistantAccess);

        space(root, 14);
        LinearLayout metrics = new LinearLayout(this);
        metric(metrics, "07", "DOMINIOS", CYAN);
        liveServerMetric = metric(metrics, "00", "SERVIDORES LIVE", AMBER);
        alertMetric = metric(metrics, "--", "ALERTAS", VIOLET);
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
            "PEGADOS SERVER · FUENTE PROPIA PENDIENTE");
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
        footer.addView(label("CONTROL  ·  administración privada del fundador", 12, MUTED, false));
        footer.addView(label("ENTERTAINMENT  ·  experiencia pública", 12, MUTED, false));
        space(footer, 10);
        String installedVersion = "versión no disponible";
        try {
            installedVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) { }
        footer.addView(label("BUILD " + installedVersion + "  /  MODO LOCAL · SOLO LECTURA", 9, VIOLET, true));
        root.addView(footer);

        setContentView(scroll);
        try {
            if (loadPrivateConfig() != null) refreshOwnServer(serverStatus, domainStatus);
        } catch (Exception ignored) { /* La consola local permanece disponible. */ }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == OWNER_AUTH_REQUEST) {
            if (resultCode == RESULT_OK) {
                ownerDeviceAuthenticated = true;
                recreate();
            } else {
                finish();
            }
        }
    }
}
