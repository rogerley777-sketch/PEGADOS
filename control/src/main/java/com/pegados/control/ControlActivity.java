package com.pegados.control;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * PEGADOS CONTROL: independent, read-only supervision shell.
 * It reports unavailable telemetry honestly; it does not fabricate health.
 */
public final class ControlActivity extends Activity {
    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, 9, 0, 9);
        return view;
    }

    private void card(LinearLayout root, String title, String detail) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(18, 8, 18, 8);
        panel.setBackgroundColor(Color.rgb(25, 27, 42));
        panel.addView(text(title, 15, Color.rgb(225, 218, 255)));
        panel.addView(text(detail, 12, Color.rgb(185, 184, 204)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.bottomMargin = 12;
        root.addView(panel, p);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(9, 11, 19));
        getWindow().setNavigationBarColor(Color.rgb(9, 11, 19));
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 30, 24, 30);
        root.setBackgroundColor(Color.rgb(9, 11, 19));
        scroll.addView(root);

        root.addView(text("PEGADOS  /  OPERACIONES", 12, Color.rgb(165, 145, 255)));
        TextView heading = text("CONTROL", 32, Color.WHITE);
        heading.setGravity(Gravity.START);
        root.addView(heading);
        root.addView(text("SUPERVISIÓN DE PEGADOS ENTRETENIMIENTO", 13, Color.rgb(205, 198, 230)));
        root.addView(text("ESTADO GENERAL: SIN TELEMETRÍA CONECTADA", 12, Color.rgb(255, 202, 115)));

        card(root, "01 · DISPONIBILIDAD", "Sin conexión al servicio de monitorización. Estado no verificable.");
        card(root, "02 · ACCESO Y CUENTAS", "Inicio de sesión y registro: esperando integración de eventos.");
        card(root, "03 · CATÁLOGO Y BÚSQUEDA", "Catálogo, fichas y búsqueda: esperando telemetría.");
        card(root, "04 · REPRODUCCIÓN", "Carga, interrupciones y errores del reproductor: sin datos.");
        card(root, "05 · VERSIONES Y DISPOSITIVOS", "Versión publicada y compatibilidad: pendientes de conexión.");
        card(root, "06 · INCIDENTES", "No hay fuente conectada para recibir, asignar o cerrar incidentes.");

        root.addView(text("MODO DE OPERACIÓN", 16, Color.WHITE));
        root.addView(text("Esta entrega es una consola independiente de supervisión en modo de solo lectura. No modifica SYSTEM CORE, no cambia datos de usuarios y no afirma que PEGADOS esté operativo sin comprobaciones reales.", 13, Color.rgb(185, 184, 204)));
        root.addView(text("SIGUIENTE INTEGRACIÓN: API autenticada de telemetría, registro de incidentes e historial. Acceso privado y auditoría antes de habilitar acciones.", 12, Color.rgb(145, 143, 164)));
        setContentView(scroll);
    }
}
