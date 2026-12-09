package com.pegados.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.view.View;
import android.view.Window;

import java.io.InputStream;

public class MainActivity extends Activity {
    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff08080d);
        getWindow().setNavigationBarColor(0xff08080d);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xff05060c);

        ImageView artwork = new ImageView(this);
        artwork.setBackgroundColor(0xff05060c);
        artwork.setScaleType(ImageView.ScaleType.FIT_CENTER);
        artwork.setAdjustViewBounds(false);

        try (InputStream input = getAssets().open("assets/pegados-entry.webp")) {
            Bitmap bitmap = BitmapFactory.decodeStream(input);
            if (bitmap != null) artwork.setImageBitmap(bitmap);
        } catch (Exception ignored) {
            // Keep a stable dark screen if the packaged artwork cannot be decoded.
        }

        root.addView(artwork, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ));
        setContentView(root);
    }
}