package com.pegados.core;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * PEGADOS CORE — independent technology oversight console.
 * This first build is an honest offline shell; no live service is claimed.
 */
public final class CoreActivity extends Activity {
    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, 9, 0, 9);
        return view;
    }

    private void section(LinearLayout root, String title, String description) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 8, 18, 8);
        card.setBackgroundColor(Color.rgb(25, 27, 43));
        card.addView(text(title, 15, Color.rgb(225, 218, 255)));
        card.addView(text(description, 12, Color.rgb(185, 184, 204)));
        card.addView(text("ESTADO: SIN CONEXIÓN / NO VERIFICADO", 11, Color.rgb(255, 202, 115)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.bottomMargin = 12;
        root.addView(card, p);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(8, 10, 18));
        getWindow().setNavigationBarColor(Color.rgb(8, 10, 18));
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 30, 24, 30);
        root.setBackgroundColor(Color.rgb(8, 10, 18));
        scroll.addView(root);

        root.addView(text("PEGADOS  /  TECHNOLOGY PLATFORM", 12, Color.rgb(165, 145, 255)));
        TextView heading = text("CORE", 34, Color.WHITE);
        heading.setGravity(Gravity.START);
        root.addView(heading);
        root.addView(text("CENTRO DE SUPERVISIÓN DE TODA LA TECNOLOGÍA", 13, Color.rgb(205, 198, 230)));
        root.addView(text("MODO INICIAL · SIN CONEXIÓN A SERVICIOS", 12, Color.rgb(255, 202, 115)));

        section(root, "01 · ARQUITECTURA Y SERVICIOS", "Componentes, dependencias, APIs internas y contratos.");
        section(root, "02 · INFRAESTRUCTURA", "Servidores, disponibilidad, red, almacenamiento y respaldos.");
        section(root, "03 · DATOS Y BASES DE DATOS", "Conexiones, migraciones, integridad y estado de persistencia.");
        section(root, "04 · SEGURIDAD E IDENTIDAD", "Autenticación, permisos, sesiones, auditoría y secretos.");
        section(root, "05 · REPRODUCTOR Y CLIENTES", "Motor de reproducción, web, Android, TV e integraciones.");
        section(root, "06 · VERSIONES Y DESPLIEGUES", "Builds, compatibilidad, releases, cambios y reversión.");
        section(root, "07 · OBSERVABILIDAD", "Métricas, registros, alertas, incidentes y trazabilidad.");

        root.addView(text("RESPONSABILIDAD", 16, Color.WHITE));
        root.addView(text("PEGADOS CORE supervisa la salud tecnológica global. PEGADOS CONTROL se limita a la operación de la app de entretenimiento. ENTRENAMIENTO ejecuta las pruebas técnicas y funcionales.", 13, Color.rgb(185, 184, 204)));
        root.addView(text("No se muestran indicadores inventados. La conexión a APIs, infraestructura y telemetría se habilitará después de configurar endpoints y credenciales de solo lectura con controles de seguridad.", 12, Color.rgb(145, 143, 164)));
        setContentView(scroll);
    }
}
