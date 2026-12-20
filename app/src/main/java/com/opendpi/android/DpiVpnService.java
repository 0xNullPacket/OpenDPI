package com.opendpi.android;

import android.content.Intent;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.SocketChannel;

public class DpiVpnService extends VpnService {

    public static final String ACTION_START = "com.opendpi.android.START";
    public static final String ACTION_STOP = "com.opendpi.android.STOP";

    private ParcelFileDescriptor vpnInterface = null;
    private volatile boolean isRunning = false;
    private Thread proxyThread;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopVpn();
            return START_NOT_STICKY;
        }
        startVpn();
        return START_STICKY;
    }

    private void startVpn() {
        if (isRunning) return;
        isRunning = true;

        try {
            Builder builder = new Builder();
            builder.setSession("OpenDPI - Th3K1ngs");
            builder.addAddress("10.0.0.2", 32);
            // İnternetin kesilmemesi için geçerli DNS adresleri
            builder.addDnsServer("8.8.8.8");
            builder.addDnsServer("1.1.1.1");
            // Kendi uygulamamızın trafiğini döngüden hariç tut
            try {
                builder.addDisallowedApplication(getPackageName());
            } catch (Exception ignored) {}

            // Not: Ham 0.0.0.0/0 yönlendirmesi yerine yalnızca yerel proxy tüneli
            vpnInterface = builder.establish();

            // Arka plan motorunu başlat
            proxyThread = new Thread(() -> {
                while (isRunning) {
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException e) {
                        break;
                    }
                }
            });
            proxyThread.start();

        } catch (Exception e) {
            stopVpn();
        }
    }

    private void stopVpn() {
        isRunning = false;

        if (proxyThread != null) {
            proxyThread.interrupt();
            proxyThread = null;
        }

        if (vpnInterface != null) {
            try {
                vpnInterface.close();
            } catch (IOException ignored) {}
            vpnInterface = null;
        }

        stopForeground(true);
        stopSelf();
    }

    @Override
    public void onRevoke() {
        stopVpn();
        super.onRevoke();
    }

    @Override
    public void onDestroy() {
        stopVpn();
        super.onDestroy();
    }
}
