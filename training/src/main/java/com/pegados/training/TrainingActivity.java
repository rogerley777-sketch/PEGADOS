package com.pegados.training;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** PEGADOS ENTRENAMIENTO — evidence-gated test catalog; no production calls. */
public final class TrainingActivity extends Activity {
    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, 8, 0, 8);
        return view;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(10, 12, 20));
        getWindow().setNavigationBarColor(Color.rgb(10, 12, 20));
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(28, 30, 28, 30);
        page.setBackgroundColor(Color.rgb(10, 12, 20));
        scroll.addView(page);

        TextView brand = text("PEGADOS  /  QUALITY LAB", 12, Color.rgb(165, 145, 255));
        brand.setLetterSpacing(0.12f);
        page.addView(brand);
        TextView title = text("ENTRENAMIENTO", 29, Color.WHITE);
        title.setGravity(Gravity.START);
        page.addView(title);
        page.addView(text("VERIFICACIÓN DE TODA LA TECNOLOGÍA", 14, Color.rgb(205, 198, 230)));
        page.addView(text("CATÁLOGO V1 · ENTORNO AISLADO · SIN CONEXIÓN A PRODUCCIÓN", 11, Color.rgb(255, 205, 120)));

        int count = TestCatalog.all().size();
        page.addView(text("PLAN DE PRUEBAS  /  " + count + " CONTROLES REGISTRADOS", 16, Color.WHITE));
        for (TestCatalog.Check check : TestCatalog.all()) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(16, 8, 16, 8);
            card.setBackgroundColor(Color.rgb(24, 25, 39));
            card.addView(text(check.id + "  ·  " + check.domain, 11, Color.rgb(165, 145, 255)));
            card.addView(text(check.title, 15, Color.WHITE));
            card.addView(text("Objetivo: " + check.target, 12, Color.rgb(178, 176, 196)));
            card.addView(text("ESTADO: NO EJECUTADO", 11, Color.rgb(255, 205, 120)));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = 12;
            page.addView(card, params);
        }

        page.addView(text("REGLA DE EVIDENCIA", 16, Color.WHITE));
        page.addView(text("Un control no puede marcarse APROBADO ni APROBADO CON OBSERVACIONES sin una referencia de evidencia verificable. El catálogo y sus pruebas unitarias no equivalen a una auditoría completa de producción.", 13, Color.rgb(190, 185, 205)));
        page.addView(text("Próxima integración: ejecutores por entorno, almacenamiento de resultados, historial y reportes. Las pruebas destructivas solo se permitirán en entornos aislados.", 12, Color.rgb(145, 143, 164)));
        setContentView(scroll);
    }
}
