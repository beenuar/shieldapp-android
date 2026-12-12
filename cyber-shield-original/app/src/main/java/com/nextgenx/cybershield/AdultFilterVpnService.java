package com.nextgenx.cybershield;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Optional user-consented DNS filtering tunnel.
 * Only DNS packets directed to CleanBrowsing Family Filter resolvers are routed
 * through this TUN interface; ordinary web traffic is not proxied by this service.
 */
public class AdultFilterVpnService extends VpnService {
    public static final String ACTION_START = "com.nextgenx.cybershield.ADULT_FILTER_START";
    public static final String ACTION_STOP = "com.nextgenx.cybershield.ADULT_FILTER_STOP";
    private static final String CHANNEL = "adult_filter_vpn";
    private static final String PRIMARY = "185.228.168.168";
    private static final String SECONDARY = "185.228.169.168";
    private ParcelFileDescriptor tunnel;
    private volatile boolean running;
    private Thread worker;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopTunnel();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            createChannel();
            startForeground(9301, notification());
            if (!running) startTunnel();
        } catch (Exception e) {
            stopSelf();
        }
        return START_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Adult content filtering", NotificationManager.IMPORTANCE_LOW));
        }
    }

    private Notification notification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 9302, open,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return b.setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("CYBER-SHIELD content filter is active")
            .setContentText("DNS filtering is enabled. Some apps may use encrypted DNS to bypass it.")
            .setContentIntent(pi).setOngoing(true).build();
    }

    private void startTunnel() throws Exception {
        Builder builder = new Builder()
            .setSession("CYBER-SHIELD Family Content Filter")
            .addAddress("10.77.0.1", 32)
            .addDnsServer(PRIMARY)
            .addDnsServer(SECONDARY)
            .addRoute(PRIMARY, 32)
            .addRoute(SECONDARY, 32);
        tunnel = builder.establish();
        if (tunnel == null) throw new IllegalStateException("Android did not establish the VPN");
        running = true;
        worker = new Thread(this::relayDns, "CyberShieldDnsRelay");
        worker.start();
    }

    private void relayDns() {
        byte[] packet = new byte[32767];
        try (FileInputStream input = new FileInputStream(tunnel.getFileDescriptor());
             FileOutputStream output = new FileOutputStream(tunnel.getFileDescriptor())) {
            while (running) {
                int length = input.read(packet);
                if (length < 28) continue;
                int version = (packet[0] >> 4) & 0x0f;
                int ihl = (packet[0] & 0x0f) * 4;
                if (version != 4 || ihl < 20 || length < ihl + 8 || (packet[9] & 0xff) != 17) continue;
                int total = ((packet[2] & 0xff) << 8) | (packet[3] & 0xff);
                if (total > length || total < ihl + 8) continue;
                int udp = ihl;
                int destPort = ((packet[udp+2] & 0xff) << 8) | (packet[udp+3] & 0xff);
                if (destPort != 53) continue;
                byte[] dest = new byte[]{packet[16],packet[17],packet[18],packet[19]};
                String destIp = (dest[0]&255)+"."+(dest[1]&255)+"."+(dest[2]&255)+"."+(dest[3]&255);
                if (!PRIMARY.equals(destIp) && !SECONDARY.equals(destIp)) continue;
                int udpLen = ((packet[udp+4]&255)<<8) | (packet[udp+5]&255);
                if (udpLen < 8 || udp+udpLen > total) continue;
                int dnsLen = udpLen - 8;
                byte[] dns = new byte[dnsLen];
                System.arraycopy(packet, udp+8, dns, 0, dnsLen);
                byte[] answer = queryResolver(destIp, dns);
                if (answer == null) continue;
                byte[] response = makeUdpResponse(packet, ihl, udp, answer);
                output.write(response);
            }
        } catch (Exception ignored) {
            // A network transition can close the TUN descriptor; Android may restart the service.
        } finally {
            running = false;
        }
    }

    private byte[] queryResolver(String ip, byte[] dns) {
        try (DatagramSocket socket = new DatagramSocket()) {
            if (!protect(socket)) return null;
            socket.setSoTimeout(3500);
            InetAddress server = InetAddress.getByName(ip);
            socket.send(new DatagramPacket(dns, dns.length, server, 53));
            byte[] buffer = new byte[4096];
            DatagramPacket reply = new DatagramPacket(buffer, buffer.length);
            socket.receive(reply);
            byte[] answer = new byte[reply.getLength()];
            System.arraycopy(reply.getData(), reply.getOffset(), answer, 0, answer.length);
            return answer;
        } catch (SocketTimeoutException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] makeUdpResponse(byte[] request, int ihl, int udp, byte[] dns) {
        int udpLength = 8 + dns.length;
        int total = ihl + udpLength;
        byte[] out = new byte[total];
        System.arraycopy(request, 0, out, 0, ihl);
        // Swap IPv4 source and destination.
        for (int i=0;i<4;i++) {
            out[12+i] = request[16+i];
            out[16+i] = request[12+i];
        }
        out[2] = (byte)(total >> 8); out[3] = (byte)total;
        out[6] = 0; out[7] = 0;
        out[10] = 0; out[11] = 0;
        int ipChecksum = checksum(out, 0, ihl);
        out[10] = (byte)(ipChecksum >> 8); out[11] = (byte)ipChecksum;
        // Swap UDP ports; zero UDP checksum is valid for IPv4.
        out[udp] = request[udp+2]; out[udp+1] = request[udp+3];
        out[udp+2] = request[udp]; out[udp+3] = request[udp+1];
        out[udp+4] = (byte)(udpLength >> 8); out[udp+5] = (byte)udpLength;
        out[udp+6] = 0; out[udp+7] = 0;
        System.arraycopy(dns, 0, out, udp+8, dns.length);
        return out;
    }

    private int checksum(byte[] data, int offset, int length) {
        long sum = 0;
        for (int i=offset; i<offset+length; i+=2) {
            int word = (data[i]&255)<<8;
            if (i+1<offset+length) word |= data[i+1]&255;
            sum += word;
        }
        while ((sum >> 16) != 0) sum = (sum & 0xffff) + (sum >> 16);
        return (int)(~sum) & 0xffff;
    }

    private void stopTunnel() {
        running = false;
        try { if (tunnel != null) tunnel.close(); } catch (Exception ignored) {}
        tunnel = null;
    }

    @Override public void onRevoke() {
        stopTunnel();
        stopForeground(true);
        stopSelf();
    }

    @Override public void onDestroy() {
        stopTunnel();
        super.onDestroy();
    }
}
