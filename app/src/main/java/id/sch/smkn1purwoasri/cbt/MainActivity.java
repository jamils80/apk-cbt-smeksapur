package id.sch.smkn1purwoasri.cbt;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String URL_ONLINE = "https://jamils80.github.io/cbt-smeksapur/";
    private static final String URL_OFFLINE_DOMAIN = "http://cbt.smeksapur.local/cbt/";
    private static final String DEFAULT_IP_OFFLINE = "192.172.3.200";
    private static final long AUTO_HIDE_DELAY_MS = 3000L; // 3 detik diam -> otomatis sembunyi

    private WebView webView;
    private Button btnSwitch;
    private SharedPreferences prefs;
    private long backPressedTime = 0;

    private final Handler handlerAutoHide = new Handler(Looper.getMainLooper());
    private final Runnable runnableHideButton = new Runnable() {
        @Override
        public void run() {
            if (btnSwitch != null && btnSwitch.getVisibility() == View.VISIBLE) {
                btnSwitch.animate()
                        .alpha(0f)
                        .translationY(btnSwitch.getHeight() + 40f)
                        .setDuration(300)
                        .withEndAction(() -> {
                            if (btnSwitch != null) {
                                btnSwitch.setVisibility(View.GONE);
                            }
                        })
                        .start();
            }
        }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("CBT_MODE_PREFS", MODE_PRIVATE);

        FrameLayout rootLayout = new FrameLayout(this);
        webView = new WebView(this);
        rootLayout.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        // Tombol Melayang Ganti Mode di Pojok Kiri Bawah
        btnSwitch = new Button(this);
        btnSwitch.setText("⇄ Mode");
        btnSwitch.setTextSize(11f);
        btnSwitch.setTextColor(Color.WHITE);
        btnSwitch.setBackgroundColor(Color.parseColor("#CC1E3A8A"));
        btnSwitch.setPadding(24, 8, 24, 8);
        FrameLayout.LayoutParams btnParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        btnParams.gravity = Gravity.BOTTOM | Gravity.START;
        btnParams.setMargins(24, 0, 0, 24);
        rootLayout.addView(btnSwitch, btnParams);

        setContentView(rootLayout);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        webView.clearCache(true);

        // Jembatan JS untuk mendeteksi klik khusus pada area background di luar kotak ujian
        webView.addJavascriptInterface(new BackgroundTouchBridge(), "AndroidModeBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                pasangPendeteksiKlikBackground(view);
            }
        });

        btnSwitch.setOnClickListener(v -> {
            resetTimerTombolMode();
            tampilkanDialogPilihMode();
        });

        // Tampilkan sebentar saat aplikasi baru dibuka, lalu sembunyi otomatis
        resetTimerTombolMode();
        tampilkanDialogPilihMode();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack();
                } else if (System.currentTimeMillis() - backPressedTime < 2000) {
                    finish();
                } else {
                    backPressedTime = System.currentTimeMillis();
                    Toast.makeText(MainActivity.this, "Tekan kembali sekali lagi untuk keluar", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void pasangPendeteksiKlikBackground(WebView view) {
        String js = "javascript:(function() {" +
                "if (window._cbtBgListenerInstalled) return;" +
                "window._cbtBgListenerInstalled = true;" +
                "document.addEventListener('pointerdown', function(e) {" +
                "  var el = e.target;" +
                "  if (!el) return;" +
                "  if (el.closest('.card, .swal2-container, .modal-bantuan-backdrop, button, input, select, textarea, a, label')) return;" +
                "  var tag = (el.tagName || '').toUpperCase();" +
                "  var isBg = (tag === 'BODY' || tag === 'HTML' || " +
                "              el.classList.contains('bg-animated') || " +
                "              el.classList.contains('bg-overlay') || " +
                "              el.classList.contains('container') || " +
                "              el.id === 'bg-overlay' || " +
                "              el.id === 'canvas-partikel');" +
                "  if (isBg && window.AndroidModeBridge) {" +
                "    window.AndroidModeBridge.onBackgroundClick();" +
                "  }" +
                "}, true);" +
                "})();";
        view.evaluateJavascript(js, null);
    }

    private class BackgroundTouchBridge {
        @JavascriptInterface
        public void onBackgroundClick() {
            runOnUiThread(() -> resetTimerTombolMode());
        }
    }

    private void resetTimerTombolMode() {
        if (btnSwitch == null) return;

        handlerAutoHide.removeCallbacks(runnableHideButton);
        btnSwitch.animate().cancel();

        if (btnSwitch.getVisibility() != View.VISIBLE) {
            btnSwitch.setVisibility(View.VISIBLE);
            btnSwitch.setAlpha(0f);
            btnSwitch.setTranslationY(40f);
            btnSwitch.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(220)
                    .start();
        } else {
            btnSwitch.setAlpha(1f);
            btnSwitch.setTranslationY(0f);
        }

        handlerAutoHide.postDelayed(runnableHideButton, AUTO_HIDE_DELAY_MS);
    }

    private void tampilkanDialogPilihMode() {
        String savedIp = prefs.getString("custom_ip_offline", DEFAULT_IP_OFFLINE);
        String[] pilihan = {
            "🌐 Mode Online (Internet / GitHub)",
            "📡 Mode Offline LAN (cbt.smeksapur.local)",
            "🔌 Mode Offline IP (" + savedIp + ")",
            "⚙️ Ubah IP Address Server Offline"
        };

        new AlertDialog.Builder(this)
            .setTitle("Pilih Server Ujian CBT Siswa")
            .setCancelable(false)
            .setItems(pilihan, (dialog, which) -> {
                resetTimerTombolMode();
                if (which == 0) {
                    muatServer(URL_ONLINE);
                } else if (which == 1) {
                    muatServer(URL_OFFLINE_DOMAIN);
                } else if (which == 2) {
                    muatServer(formatUrlSiswa(savedIp));
                } else if (which == 3) {
                    tampilkanDialogInputIP(savedIp);
                }
            })
            .show();
    }

    private void tampilkanDialogInputIP(String currentIp) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 24, 50, 12);

        final EditText inputIp = new EditText(this);
        inputIp.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        inputIp.setHint("Contoh: 192.172.3.200 atau 192.168.1.10/cbt");
        inputIp.setText(currentIp);
        inputIp.setSelection(currentIp.length());
        layout.addView(inputIp);

        new AlertDialog.Builder(this)
            .setTitle("Pengaturan IP Server Offline")
            .setMessage("Masukkan IP Address atau alamat folder server lokal:")
            .setView(layout)
            .setCancelable(false)
            .setPositiveButton("Simpan & Hubungkan", (d, w) -> {
                String ipBaru = inputIp.getText().toString().trim();
                if (ipBaru.isEmpty()) ipBaru = DEFAULT_IP_OFFLINE;
                prefs.edit().putString("custom_ip_offline", ipBaru).apply();
                Toast.makeText(this, "IP Server disimpan: " + ipBaru, Toast.LENGTH_SHORT).show();
                resetTimerTombolMode();
                muatServer(formatUrlSiswa(ipBaru));
            })
            .setNegativeButton("Batal", (d, w) -> tampilkanDialogPilihMode())
            .show();
    }

    private String formatUrlSiswa(String rawIp) {
        String clean = rawIp.replaceFirst("^https?://", "").replaceAll("/+$", "");
        return "http://" + clean + "/";
    }

    private void muatServer(String url) {
        webView.clearCache(true);
        webView.loadUrl(url);
    }

    @Override
    protected void onDestroy() {
        handlerAutoHide.removeCallbacks(runnableHideButton);
        super.onDestroy();
    }
}
