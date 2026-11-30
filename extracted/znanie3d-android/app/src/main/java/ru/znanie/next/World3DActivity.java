package ru.znanie.next;

import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;

import org.godotengine.godot.GodotActivity;

/** Hosts the isolated Godot 3D world while preserving the native Android app shell. */
public final class World3DActivity extends GodotActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FrameLayout content = findViewById(android.R.id.content);
        TextView accessibleTitle = new TextView(this);
        accessibleTitle.setText("ЗНАЙКА  •  ЦЕНТРАЛЬНЫЙ ГОРОД");
        accessibleTitle.setContentDescription("ЗНАЙКА  •  ЦЕНТРАЛЬНЫЙ ГОРОД");
        accessibleTitle.setTextColor(Color.WHITE);
        accessibleTitle.setTextSize(15);
        accessibleTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        accessibleTitle.setPadding(dp(16), dp(12), dp(16), dp(12));
        GradientDrawable titleBackground = new GradientDrawable();
        titleBackground.setColor(0xdd18294a);
        titleBackground.setCornerRadius(dp(14));
        accessibleTitle.setBackground(titleBackground);
        FrameLayout.LayoutParams titleParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        titleParams.topMargin = dp(10);
        content.addView(accessibleTitle, titleParams);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                setEnabled(false);
                finish();
            }
        });
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
