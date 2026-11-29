package ru.znanie.next;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.webkit.JavascriptInterface;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Locale;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.widget.Toast;

public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech textToSpeech;
    private boolean ttsReady = false;
    private ValueCallback<Uri[]> fileCallback;
    private PermissionRequest pendingWebPermission;
    private static final int FILE_CHOOSER = 41;
    private static final int MEDIA_PERMISSION = 42;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        // Keep local app assets readable, but prevent file-origin pages from
        // reaching arbitrary local files or cross-origin network resources.
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }
        textToSpeech = new TextToSpeech(this, status -> {
            ttsReady = status == TextToSpeech.SUCCESS;
            if (ttsReady) textToSpeech.setLanguage(new Locale("ru", "RU"));
        });
        web.addJavascriptInterface(new TtsBridge(), "AndroidTTS");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleNavigation(request.getUrl().toString());
            }

            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleNavigation(url);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                    FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try { startActivityForResult(params.createIntent(), FILE_CHOOSER); }
                catch (Exception e) {
                    callback.onReceiveValue(null);
                    fileCallback = null;
                    Toast.makeText(MainActivity.this, "Не удалось открыть выбор файла", Toast.LENGTH_SHORT).show();
                    return true;
                }
                return true;
            }

            @Override public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    // Only the bundled app may request media permissions, and only
                    // camera/microphone capabilities used by its local preview.
                    Uri origin = request.getOrigin();
                    if (origin == null || !"file".equalsIgnoreCase(origin.getScheme())) {
                        request.deny();
                        return;
                    }
                    boolean needsCamera = false, needsMic = false;
                    for (String resource : request.getResources()) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) needsCamera = true;
                        else if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) needsMic = true;
                        else {
                            request.deny();
                            return;
                        }
                    }
                    if (!needsCamera && !needsMic) {
                        request.deny();
                        return;
                    }
                    boolean cameraGranted = !needsCamera || Build.VERSION.SDK_INT < 23 ||
                            checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
                    boolean micGranted = !needsMic || Build.VERSION.SDK_INT < 23 ||
                            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
                    if (cameraGranted && micGranted) request.grant(request.getResources());
                    else {
                        pendingWebPermission = request;
                        if (Build.VERSION.SDK_INT >= 23) {
                            java.util.ArrayList<String> permissions = new java.util.ArrayList<>();
                            if (needsCamera && !cameraGranted) permissions.add(Manifest.permission.CAMERA);
                            if (needsMic && !micGranted) permissions.add(Manifest.permission.RECORD_AUDIO);
                            requestPermissions(permissions.toArray(new String[0]), MEDIA_PERMISSION);
                        } else request.deny();
                    }
                });
            }

            @Override public void onPermissionRequestCanceled(PermissionRequest request) {
                if (pendingWebPermission == request) pendingWebPermission = null;
            }
        });
        web.loadUrl("file:///android_asset/index.html");
    }


    private boolean handleNavigation(String url) {
        if (url == null) return true;
        // Keep navigation inside the packaged application. External web links
        // are opened by the system browser, never inside the WebView that owns
        // the JavaScript bridge.
        if (url.startsWith("file:///android_asset/") || "about:blank".equals(url) || url.startsWith("blob:")) {
            return false;
        }
        Uri uri = Uri.parse(url);
        String scheme = uri.getScheme();
        if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            } catch (Exception e) {
                Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show();
            }
        }
        return true;
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == MEDIA_PERMISSION && pendingWebPermission != null) {
            boolean granted = results.length > 0;
            for (int result : results) if (result != PackageManager.PERMISSION_GRANTED) granted = false;
            if (granted) pendingWebPermission.grant(pendingWebPermission.getResources());
            else pendingWebPermission.deny();
            pendingWebPermission = null;
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    android.content.ClipData clip = data.getClipData();
                    result = new Uri[clip.getItemCount()];
                    for (int i = 0; i < clip.getItemCount(); i++) result[i] = clip.getItemAt(i).getUri();
                } else if (data.getData() != null) {
                    result = new Uri[]{data.getData()};
                }
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }


    private class TtsBridge {
        @JavascriptInterface public void speak(String text, String languageTag, float rate) {
            runOnUiThread(() -> {
                if (!ttsReady || textToSpeech == null) return;
                Locale locale = Locale.forLanguageTag(languageTag == null ? "ru-RU" : languageTag);
                int result = textToSpeech.setLanguage(locale);
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    textToSpeech.setLanguage(new Locale("ru", "RU"));
                }
                textToSpeech.setSpeechRate(Math.max(0.65f, Math.min(1.25f, rate)));
                textToSpeech.speak(text == null ? "" : text, TextToSpeech.QUEUE_FLUSH, null, "znanie-voice");
            });
        }
        @JavascriptInterface public void stop() {
            runOnUiThread(() -> { if (textToSpeech != null) textToSpeech.stop(); });
        }
        @JavascriptInterface public String getVoices() {
            JSONArray result = new JSONArray();
            if (ttsReady && textToSpeech != null && textToSpeech.getVoices() != null) {
                for (Voice voice : textToSpeech.getVoices()) {
                    try {
                        JSONObject item = new JSONObject();
                        item.put("name", voice.getName());
                        item.put("lang", voice.getLocale().toLanguageTag());
                        result.put(item);
                    } catch (Exception ignored) { }
                }
            }
            return result.toString();
        }
        @JavascriptInterface public void setVoice(String name) {
            runOnUiThread(() -> {
                if (!ttsReady || textToSpeech == null || name == null || name.isEmpty()) return;
                if (textToSpeech.getVoices() != null) {
                    for (Voice voice : textToSpeech.getVoices()) {
                        if (name.equals(voice.getName())) { textToSpeech.setVoice(voice); break; }
                    }
                }
            });
        }
    }

    @Override protected void onPause() {
        if (web != null) {
            web.evaluateJavascript("if(typeof stopVideoPreview==='function')stopVideoPreview();if(typeof stopStudyTimer==='function')stopStudyTimer();", null);
            web.onPause();
        }
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null) {
            web.onResume();
            web.evaluateJavascript("if(typeof resumeStudyTimer==='function')resumeStudyTimer();", null);
        }
    }

    @Override protected void onDestroy() {
        if (fileCallback != null) {
            fileCallback.onReceiveValue(null);
            fileCallback = null;
        }
        if (pendingWebPermission != null) {
            pendingWebPermission.deny();
            pendingWebPermission = null;
        }
        if (textToSpeech != null) { textToSpeech.stop(); textToSpeech.shutdown(); }
        if (web != null) {
            web.stopLoading();
            web.removeJavascriptInterface("AndroidTTS");
            web.destroy();
        }
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
