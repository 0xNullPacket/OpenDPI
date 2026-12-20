package com.opendpi.android;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.VpnService;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int VPN_REQ = 1001;
    private boolean isRunning = false;
    private Button toggleBtn;
    private TextView statusTxt;
    private boolean isTr;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        isTr = Locale.getDefault().getLanguage().equals("tr");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(Color.parseColor("#121212"));
        layout.setPadding(60, 60, 60, 60);

        statusTxt = new TextView(this);
        statusTxt.setText(isTr ? "Bağlı değil" : "Disconnected");
        statusTxt.setTextColor(Color.parseColor("#BDBDBD"));
        statusTxt.setTextSize(18);
        statusTxt.setGravity(Gravity.CENTER);
        statusTxt.setPadding(0, 0, 0, 48);

        toggleBtn = new Button(this);
        toggleBtn.setText(isTr ? "Başlat" : "Start");
        toggleBtn.setBackgroundColor(Color.parseColor("#FF6F00"));
        toggleBtn.setTextColor(Color.WHITE);
        toggleBtn.setPadding(80, 40, 80, 40);

        toggleBtn.setOnClickListener(v -> {
            if (!isRunning) {
                Intent intent = VpnService.prepare(this);
                if (intent != null) {
                    startActivityForResult(intent, VPN_REQ);
                } else {
                    onActivityResult(VPN_REQ, RESULT_OK, null);
                }
            } else {
                stopService(new Intent(this, DpiVpnService.class));
                isRunning = false;
                updateUi();
            }
        });

        layout.addView(statusTxt);
        layout.addView(toggleBtn);
        setContentView(layout);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == VPN_REQ && resultCode == RESULT_OK) {
            startService(new Intent(this, DpiVpnService.class));
            isRunning = true;
            updateUi();
        }
    }

    private void updateUi() {
        if (isRunning) {
            statusTxt.setText(isTr ? "DPI Koruması Aktif" : "DPI Bypass Active");
            statusTxt.setTextColor(Color.parseColor("#4CAF50"));
            toggleBtn.setText(isTr ? "Durdur" : "Stop");
        } else {
            statusTxt.setText(isTr ? "Bağlı değil" : "Disconnected");
            statusTxt.setTextColor(Color.parseColor("#BDBDBD"));
            toggleBtn.setText(isTr ? "Başlat" : "Start");
        }
    }
}
