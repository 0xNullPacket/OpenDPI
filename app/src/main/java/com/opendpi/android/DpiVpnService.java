package com.opendpi.android;

import android.content.Intent;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import java.io.IOException;

public class DpiVpnService extends VpnService {

    private ParcelFileDescriptor vpnInterface;
    private Thread tunnelThread;
    private volatile boolean running = false;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!running) {
            running = true;
            tunnelThread = new Thread(this::runVpn, "OpenDPI-Tunnel");
            tunnelThread.start();
        }
        return START_STICKY;
    }

    private void runVpn() {
        try {
            Builder builder = new Builder();
            builder.setSession("OpenDPI")
                   .setMtu(1500)
                   .addAddress("10.0.0.2", 32)
                   .addRoute("0.0.0.0", 0)
                   .addDnsServer("1.1.1.1");

            vpnInterface = builder.establish();
            if (vpnInterface == null) return;

            while (running && !Thread.interrupted()) {
                Thread.sleep(200);
            }
        } catch (Exception ignored) {
        } finally {
            stopVpn();
        }
    }

    private void stopVpn() {
        running = false;
        if (vpnInterface != null) {
            try {
                vpnInterface.close();
            } catch (IOException ignored) {
            }
            vpnInterface = null;
        }
    }

    @Override
    public void onDestroy() {
        stopVpn();
        if (tunnelThread != null) {
            tunnelThread.interrupt();
        }
        super.onDestroy();
    }
}
