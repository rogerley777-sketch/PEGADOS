package com.pegados.training;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * PEGADOS ENTRENAMIENTO — isolated test-workbench shell.
 * No production endpoints are called and no checks are reported as passed.
 */
public final class TrainingActivity extends Activity {
    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, 12, 0, 12);
        return view;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(10, 12, 20));
        getWindow().setNavigationBarColor(Color.rgb(10, 12, 20));
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(28, 34, 28, 34);
        page.setBackgroundColor(Color.rgb(10, 12, 20));
        scroll.addView(page);

        TextView brand = text("PEGADOS  /  QUALITY LAB", 12, Color.rgb(165, 145, 255));
        brand.setLetterSpacing(0.12f);
        page.addView(brand);
        TextView title = text("ENTRENAMIENTO", 30, Color.WHITE);
        title.setGravity(Gravity.START);
        page.addView(title);
        page.addView(text("VERIFICACIÓN DE TODA LA TECNOLOGÍA", 14, Color.rgb(205, 198, 230)));
        page.addView(text("ESTADO: LABORATORIO INICIAL · SIN CONEXIÓN A PRODUCCIÓN", 12, Color.rgb(255, 205, 120)));

        addSection(page, "01 · SYSTEM CORE", "Arquitectura · APIs · servicios · identidad · datos");
        addSection(page, "02 · INFRAESTRUCTURA", "Disponibilidad · capacidad · redes · respaldos · recuperación");
        addSection(page, "03 · SEGURIDAD", "Autenticación · permisos · auditoría · exposición de secretos");
        addSection(page, "04 · PEGADOS APP", "Inicio de sesión · catálogo · búsqueda · listas · reproducción");
        addSection(page, "05 · DISPOSITIVOS", "Android · web · TV · compatibilidad y rendimiento");
        addSection(page, "06 · VERSIONES", "Integración · regresión · migraciones · reversión");

        page.addView(text("RESULTADOS", 17, Color.WHITE));
        page.addView(text("NO EJECUTADO — Esta versión solo presenta el alcance de pruebas. No consulta servicios ni inventa resultados.", 14, Color.rgb(190, 185, 205)));
        page.addView(text("Las pruebas reales se habilitarán cuando existan entornos aislados, conectores autenticados y evidencia verificable. Las pruebas destructivas nunca se ejecutan contra producción.", 12, Color.rgb(145, 143, 164)));
        setContentView(scroll);
    }

    private void addSection(LinearLayout page, String heading, String detail) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 8, 18, 8);
        card.setBackgroundColor(Color.rgb(24, 25, 39));
        TextView h = text(heading, 16, Color.rgb(224, 215, 255));
        TextView d = text(detail, 13, Color.rgb(178, 176, 196));
        card.addView(h);
        card.addView(d);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = 14;
        page.addView(card, params);
    }
}
