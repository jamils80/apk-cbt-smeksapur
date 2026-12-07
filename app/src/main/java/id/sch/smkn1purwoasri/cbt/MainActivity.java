package id.sch.smkn1purwoasri.cbt;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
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
    private static final long AUTO_MINIMIZE_DELAY_MS = 3000L; // 3 detik diam -> merapat ke pinggir kiri

    private WebView webView;
    private Button btnSwitch;
    private SharedPreferences prefs;
    private long backPressedTime = 0;
    private boolean isModeExpanded = true;

    private final Handler handlerMinimize = new Handler(Looper.getMainLooper());
    private final Runnable runnableMinimizeButton = this::minimizeTombolMode;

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

        // Tombol Melayang Ganti Mode (Model Tab Docking Merapat ke Pinggir Kiri Bawah)
        btnSwitch = new Button(this);
        btnSwitch.setText("⇄ Mode");
        btnSwitch.setTextSize(11f);
        btnSwitch.setAllCaps(false);
        btnSwitch.setTextColor(Color.WHITE);
        btnSwitch.setMinimumWidth(0);
        btnSwitch.setMinWidth(0);
        btnSwitch.setMinimumHeight(0);
        btnSwitch.setMinHeight(0);
        btnSwitch.setPadding(24, 14, 28, 14);
        btnSwitch.setElevation(8f);

        GradientDrawable bgTab = new GradientDrawable();
        bgTab.setColor(Color.parseColor("#D91E3A8A"));
        // Sudut kiri rata menempel tepi layar (0), sudut kanan melengkung (28)
        bgTab.setCornerRadii(new float[]{0f, 0f, 28f, 28f, 28f, 28f, 0f, 0f});
        bgTab.setStroke(2, Color.parseColor("#66FFFFFF"));
        btnSwitch.setBackground(bgTab);

        FrameLayout.LayoutParams btnParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        btnParams.gravity = Gravity.BOTTOM | Gravity.START;
        btnParams.setMargins(0, 0, 0, 36); // Margin kiri = 0 agar menempel persis di tepi layar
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

        webView.setWebViewClient(new WebViewClient());

        // Klik 1 (saat posisi minimize di pinggir): tampilkan penuh tombol "⇄ Mode"
        // Klik 2 (saat sudah tampil penuh): buka dialog pilihan server/mode
        btnSwitch.setOnClickListener(v -> {
            if (!isModeExpanded) {
                expandTombolMode();
            } else {
                expandTombolMode();
                tampilkanDialogPilihMode();
            }
        });

        expandTombolMode();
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

    private void expandTombolMode() {
        if (btnSwitch == null) return;
        handlerMinimize.removeCallbacks(runnableMinimizeButton);
        btnSwitch.animate().cancel();

        isModeExpanded = true;
        btnSwitch.setText("⇄ Mode");
        btnSwitch.setPadding(24, 14, 28, 14);
        btnSwitch.animate()
                .translationX(0f)
                .alpha(1f)
                .setDuration(200)
                .start();

        handlerMinimize.postDelayed(runnableMinimizeButton, AUTO_MINIMIZE_DELAY_MS);
    }

    private void minimizeTombolMode() {
        if (btnSwitch == null) return;
        handlerMinimize.removeCallbacks(runnableMinimizeButton);
        btnSwitch.animate().cancel();

        isModeExpanded = false;
        btnSwitch.setText("⇄");
        btnSwitch.setPadding(14, 14, 18, 14);
        btnSwitch.animate()
                .translationX(0f)
                .alpha(0.75f)
                .setDuration(250)
                .start();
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
                expandTombolMode();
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
                expandTombolMode();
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
        handlerMinimize.removeCallbacks(runnableMinimizeButton);
        super.onDestroy();
    }
}
