package com.opendpi.android;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0D0D0F"));
        root.setPadding(64, 64, 64, 64);

        TextView titleTxt = new TextView(this);
        titleTxt.setText("OpenDPI");
        titleTxt.setTextColor(Color.WHITE);
        titleTxt.setTextSize(36);
        titleTxt.setTypeface(null, Typeface.BOLD);
        titleTxt.setGravity(Gravity.CENTER);

        TextView brandTxt = new TextView(this);
        brandTxt.setText("by Th3K1ngs Project");
        brandTxt.setTextColor(Color.parseColor("#FF6F00"));
        brandTxt.setTextSize(15);
        brandTxt.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        brandTxt.setGravity(Gravity.CENTER);
        brandTxt.setPadding(0, 8, 0, 72);

        statusTxt = new TextView(this);
        statusTxt.setText(isTr ? "● Bağlı değil" : "● Disconnected");
        statusTxt.setTextColor(Color.parseColor("#9E9E9E"));
        statusTxt.setTextSize(18);
        statusTxt.setTypeface(null, Typeface.BOLD);
        statusTxt.setGravity(Gravity.CENTER);
        statusTxt.setPadding(0, 0, 0, 48);

        toggleBtn = new Button(this);
        toggleBtn.setText(isTr ? "BAŞLAT" : "START");
        toggleBtn.setTextColor(Color.WHITE);
        toggleBtn.setTextSize(16);
        toggleBtn.setTypeface(null, Typeface.BOLD);
        toggleBtn.setPadding(112, 42, 112, 42);
        toggleBtn.setBackground(createButtonBg("#FF6F00"));

        toggleBtn.setOnClickListener(v -> {
            if (!isRunning) {
                Intent intent = VpnService.prepare(this);
                if (intent != null) {
                    startActivityForResult(intent, VPN_REQ);
                } else {
                    onActivityResult(VPN_REQ, RESULT_OK, null);
                }
            } else {
                Intent stopIntent = new Intent(this, DpiVpnService.class);
                stopIntent.setAction(DpiVpnService.ACTION_STOP);
                startService(stopIntent);
                isRunning = false;
                updateUi();
            }
        });

        TextView footerTxt = new TextView(this);
        footerTxt.setText("Open Source • Rootless • Local Proxy\nTh3K1ngs Project");
        footerTxt.setTextColor(Color.parseColor("#555555"));
        footerTxt.setTextSize(12);
        footerTxt.setGravity(Gravity.CENTER);
        footerTxt.setPadding(0, 96, 0, 0);

        root.addView(titleTxt);
        root.addView(brandTxt);
        root.addView(statusTxt);
        root.addView(toggleBtn);
        root.addView(footerTxt);
        setContentView(root);
    }

    private GradientDrawable createButtonBg(String hexColor) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(hexColor));
        gd.setCornerRadius(28f);
        return gd;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == VPN_REQ && resultCode == RESULT_OK) {
            Intent startIntent = new Intent(this, DpiVpnService.class);
            startIntent.setAction(DpiVpnService.ACTION_START);
            startService(startIntent);
            isRunning = true;
            updateUi();
        }
    }

    private void updateUi() {
        if (isRunning) {
            statusTxt.setText(isTr ? "● DPI Koruması Aktif" : "● DPI Bypass Active");
            statusTxt.setTextColor(Color.parseColor("#4CAF50"));
            toggleBtn.setText(isTr ? "DURDUR" : "STOP");
            toggleBtn.setBackground(createButtonBg("#D32F2F"));
        } else {
            statusTxt.setText(isTr ? "● Bağlı değil" : "● Disconnected");
            statusTxt.setTextColor(Color.parseColor("#9E9E9E"));
            toggleBtn.setText(isTr ? "BAŞLAT" : "START");
            toggleBtn.setBackground(createButtonBg("#FF6F00"));
        }
    }
}
