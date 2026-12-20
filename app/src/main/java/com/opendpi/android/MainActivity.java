package com.opendpi.android;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.VpnService;
import android.os.Bundle;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int VPN_REQUEST_CODE = 1001;
    public static final String ACTION_STOP = "com.opendpi.android.STOP";
    private static final String PREFS_NAME = "opendpi_prefs";
    private static final String KEY_LANG = "lang";

    private TextView btnToggle;
    private TextView btnLang;
    private TextView tvStatusBadge;
    private TextView tvStatusText;
    private TextView tvProxyLabel;
    private TextView tvEngineLabel;
    private TextView tvLogTitle;
    private TextView tvLog;

    private boolean isRunning = false;
    private String currentLang = "tr";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnToggle = findViewById(R.id.btnToggle);
        btnLang = findViewById(R.id.btnLang);
        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvStatusText = findViewById(R.id.tvStatusText);
        tvProxyLabel = findViewById(R.id.tvProxyLabel);
        tvEngineLabel = findViewById(R.id.tvEngineLabel);
        tvLogTitle = findViewById(R.id.tvLogTitle);
        tvLog = findViewById(R.id.tvLog);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        currentLang = prefs.getString(KEY_LANG, "tr");
        applyLanguage();

        btnLang.setOnClickListener(v -> {
            currentLang = currentLang.equals("tr") ? "en" : "tr";
            prefs.edit().putString(KEY_LANG, currentLang).apply();
            applyLanguage();
            appendLog(isTr()
                    ? "[LANG] Dil Türkçe olarak ayarlandı"
                    : "[LANG] Language switched to English");
        });

        btnToggle.setOnClickListener(v -> {
            if (!isRunning) {
                startVpnFlow();
            } else {
                stopVpnService();
            }
        });
    }

    private boolean isTr() {
        return "tr".equals(currentLang);
    }

    private void applyLanguage() {
        if (isTr()) {
            btnLang.setText("EN");
            tvProxyLabel.setText("YEREL PROXY");
            tvEngineLabel.setText("BYPASS MOTORU");
            tvLogTitle.setText("> SİSTEM GÜNLÜĞÜ");
        } else {
            btnLang.setText("TR");
            tvProxyLabel.setText("LOCAL PROXY");
            tvEngineLabel.setText("BYPASS ENGINE");
            tvLogTitle.setText("> SYSTEM LOG");
        }
        updateUiState(isRunning);
    }

    private void startVpnFlow() {
        Intent intent = VpnService.prepare(this);
        if (intent != null) {
            appendLog(isTr()
                    ? "[AUTH] VPN izni isteniyor..."
                    : "[AUTH] Requesting VPN permission...");
            startActivityForResult(intent, VPN_REQUEST_CODE);
        } else {
            onActivityResult(VPN_REQUEST_CODE, RESULT_OK, null);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_REQUEST_CODE && resultCode == RESULT_OK) {
            Intent serviceIntent = new Intent(this, DpiVpnService.class);
            startService(serviceIntent);
            updateUiState(true);
            appendLog(isTr()
                    ? "[OK] DpiVpnService başlatıldı (127.0.0.1:10808)"
                    : "[OK] DpiVpnService started on 127.0.0.1:10808");
            appendLog(isTr()
                    ? "[ENGINE] TLS Client Hello SNI parçalama aktif"
                    : "[ENGINE] TLS Client Hello SNI fragmentation active");
        } else if (requestCode == VPN_REQUEST_CODE) {
            appendLog(isTr()
                    ? "[WARN] VPN izni reddedildi"
                    : "[WARN] VPN permission denied by user");
        }
    }

    private void stopVpnService() {
        Intent stopIntent = new Intent(this, DpiVpnService.class);
        stopIntent.setAction(ACTION_STOP);
        startService(stopIntent);
        stopService(new Intent(this, DpiVpnService.class));
        updateUiState(false);
        appendLog(isTr()
                ? "[STOP] VPN arayüzü ve bildirim kapatıldı"
                : "[STOP] VPN interface and notification closed");
    }

    private void updateUiState(boolean active) {
        isRunning = active;
        if (active) {
            btnToggle.setText(isTr() ? "DURDUR" : "STOP");
            btnToggle.setBackgroundResource(R.drawable.bg_power_on);
            btnToggle.setTextColor(Color.parseColor("#09090B"));
            tvStatusBadge.setText(isTr() ? "● AKTİF" : "● ACTIVE");
            tvStatusBadge.setTextColor(Color.parseColor("#00E676"));
            tvStatusText.setText(isTr()
                    ? "DPI Bypass çalışıyor • Trafik parçalanıyor"
                    : "DPI Bypass running • Fragmenting traffic");
        } else {
            btnToggle.setText(isTr() ? "BAŞLAT" : "START");
            btnToggle.setBackgroundResource(R.drawable.bg_power_off);
            btnToggle.setTextColor(Color.parseColor("#FF6F00"));
            tvStatusBadge.setText(isTr() ? "● PASİF" : "● IDLE");
            tvStatusBadge.setTextColor(Color.parseColor("#A1A1AA"));
            tvStatusText.setText(isTr()
                    ? "Bağlantı hazır. Başlatmak için dokunun."
                    : "Ready to connect. Tap to start.");
        }
    }

    private void appendLog(String message) {
        String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        tvLog.append("\n[" + time + "] " + message);
    }
}
