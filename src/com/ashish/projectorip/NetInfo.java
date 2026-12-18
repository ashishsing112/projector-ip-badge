package com.ashish.projectorip;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;

/** Finds this device's local IPv4 address, the one Phone Remote must connect to. */
final class NetInfo {
    static final int ADB_PORT = 5555;

    private NetInfo() {}

    /** Returns the address, or null when the projector is not on a network. */
    static String localIp(Context context) {
        ConnectivityManager cm = context.getSystemService(ConnectivityManager.class);
        if (cm != null) {
            Network active = cm.getActiveNetwork();
            LinkProperties props = active == null ? null : cm.getLinkProperties(active);
            if (props != null) {
                for (LinkAddress la : props.getLinkAddresses()) {
                    String ip = usable(la.getAddress());
                    if (ip != null) return ip;
                }
            }
        }
        // Fallback: walk the interfaces directly.
        try {
            for (NetworkInterface nif : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!nif.isUp() || nif.isLoopback()) continue;
                for (InetAddress addr : Collections.list(nif.getInetAddresses())) {
                    String ip = usable(addr);
                    if (ip != null) return ip;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String usable(InetAddress addr) {
        if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && !addr.isLinkLocalAddress()) {
            return addr.getHostAddress();
        }
        return null;
    }
}
