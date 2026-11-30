package ru.znanie.next;

import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;

import org.godotengine.godot.GodotActivity;

/**
 * Primary launcher for Znayka. The Godot scene is the app's home screen;
 * native Android pages are opened only when a world destination is selected.
 */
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
