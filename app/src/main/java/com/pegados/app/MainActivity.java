package com.pegados.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final String TAG = "PEGADOS";

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff08080d);
        getWindow().setNavigationBarColor(0xff08080d);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xff05060c);

        try {
            String[] parts = {
                "entry/part1.txt", "entry/part2.txt", "entry/part3.txt",
                "entry/part4.txt", "entry/part5.txt", "entry/part6.txt",
                "entry/part7.txt"
            };
            StringBuilder encoded = new StringBuilder(27000);
            for (String part : parts) {
                try (InputStream input = getAssets().open(part);
                     ByteArrayOutputStream chunk = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[2048];
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        chunk.write(buffer, 0, count);
                    }
                    encoded.append(chunk.toString("US-ASCII").trim());
                }
            }

            byte[] imageBytes = Base64.decode(encoded.toString(), Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
            if (bitmap == null) {
                throw new IllegalStateException("No se pudo decodificar la imagen de entrada");
            }

            ImageView artwork = new ImageView(this);
            artwork.setBackgroundColor(0xff05060c);
            artwork.setScaleType(ImageView.ScaleType.FIT_CENTER);
            artwork.setAdjustViewBounds(false);
            artwork.setImageBitmap(bitmap);
            root.addView(artwork, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ));
        } catch (Exception error) {
            Log.e(TAG, "No se pudo cargar la imagen oficial", error);
            TextView message = new TextView(this);
            message.setText("PEGADOS\nNo se pudo cargar la pantalla de entrada.");
            message.setTextColor(0xffffffff);
            message.setTextSize(16);
            message.setGravity(Gravity.CENTER);
            root.addView(message, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ));
        }

        setContentView(root);
    }
}