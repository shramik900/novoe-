package ru.znanie.next;

import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;

import org.godotengine.godot.GodotActivity;

/** Hosts the isolated Godot 3D world while preserving the native Android app shell. */
public final class World3DActivity extends GodotActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                setEnabled(false);
                finish();
            }
        });
    }
}
