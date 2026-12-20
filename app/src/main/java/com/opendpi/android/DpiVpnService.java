package com.opendpi.android;

import android.content.Intent;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DpiVpnService extends VpnService {

    private static final int PROXY_PORT = 10808;
    private ParcelFileDescriptor vpnInterface;
    private ServerSocket proxyServer;
    private ExecutorService executor;
    private volatile boolean running = false;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!running) {
            running = true;
            executor = Executors.newCachedThreadPool();
            executor.execute(this::startLocalProxy);
            executor.execute(this::setupVpnInterface);
        }
        return START_STICKY;
    }

    private void setupVpnInterface() {
        try {
            Builder builder = new Builder();
            builder.setSession("OpenDPI")
                   .setMtu(1500)
                   .addAddress("10.0.0.2", 32)
                   .addDnsServer("1.1.1.1")
                   .addDnsServer("8.8.8.8");

            // Kendi uygulamamızın trafiğini tünele sokma (sonsuz döngü ve internet kesilmesini önler)
            try {
                builder.addDisallowedApplication(getPackageName());
            } catch (Exception ignored) {
            }

            // İstersen sadece Discord ve Roblox'u tünele al (diğer her şey normal hızda çalışır)
            // builder.addAllowedApplication("com.discord");
            // builder.addAllowedApplication("com.roblox.client");

            vpnInterface = builder.establish();
        } catch (Exception e) {
            stopSelf();
        }
    }

    private void startLocalProxy() {
        try {
            proxyServer = new ServerSocket();
            proxyServer.setReuseAddress(true);
            proxyServer.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PROXY_PORT));

            while (running && !proxyServer.isClosed()) {
                Socket client = proxyServer.accept();
                executor.execute(() -> handleClient(client));
            }
        } catch (IOException ignored) {
        }
    }

    private void handleClient(Socket client) {
        try (Socket clientSocket = client) {
            InputStream in = clientSocket.getInputStream();
            OutputStream out = clientSocket.getOutputStream();

            byte[] buffer = new byte[8192];
            int len = in.read(buffer);
            if (len <= 0) return;

            String header = new String(buffer, 0, len);
            String host = null;
            int port = 443;

            // Basit HTTP CONNECT veya Host başlığı ayrıştırma
            if (header.startsWith("CONNECT ")) {
                String target = header.split(" ")[1];
                String[] parts = target.split(":");
                host = parts[0];
                port = parts.length > 1 ? Integer.parseInt(parts[1]) : 443;

                Socket remote = new Socket();
                protect(remote); // VPN tünelini bypass edip doğrudan internete çıkarır
                remote.connect(new InetSocketAddress(host, port), 5000);

                out.write("HTTP/1.1 200 Connection Established\r\n\r\n".getBytes());
                out.flush();

                relayWithDpiBypass(clientSocket, remote);
                return;
            }

            for (String line : header.split("\r\n")) {
                if (line.toLowerCase().startsWith("host:")) {
                    host = line.substring(5).trim();
                    if (host.contains(":")) {
                        String[] hp = host.split(":");
                        host = hp[0];
                        port = Integer.parseInt(hp[1]);
                    } else {
                        port = 80;
                    }
                    break;
                }
            }

            if (host == null) return;

            Socket remote = new Socket();
            protect(remote);
            remote.connect(new InetSocketAddress(host, port), 5000);

            OutputStream rOut = remote.getOutputStream();
            rOut.write(buffer, 0, len);
            rOut.flush();

            relayWithDpiBypass(clientSocket, remote);
        } catch (Exception ignored) {
        }
    }

    private void relayWithDpiBypass(Socket client, Socket remote) {
        executor.execute(() -> copyStream(client, remote, true));
        copyStream(remote, client, false);
    }

    private void copyStream(Socket src, Socket dst, boolean inspectTls) {
        try (InputStream in = src.getInputStream();
             OutputStream out = dst.getOutputStream()) {
            byte[] buf = new byte[16384];
            int n;
            boolean firstPacket = true;
            while ((n = in.read(buf)) != -1) {
                if (inspectTls && firstPacket && PacketSplitter.isTlsClientHello(buf, n)) {
                    // TLS Client Hello paketini SNI okunamayacak şekilde ilk 2 bayttan böl
                    PacketSplitter.sendFragmented(out, buf, n, 2);
                    firstPacket = false;
                } else {
                    out.write(buf, 0, n);
                    out.flush();
                    firstPacket = false;
                }
            }
        } catch (IOException ignored) {
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        try {
            if (vpnInterface != null) vpnInterface.close();
            if (proxyServer != null) proxyServer.close();
        } catch (IOException ignored) {
        }
        if (executor != null) executor.shutdownNow();
        super.onDestroy();
    }
}
