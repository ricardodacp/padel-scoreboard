package pt.padel.marcador;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ActivityInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.AtomicFile;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.File;
import java.io.FileOutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class MainActivity extends Activity {

    private WebView web;
    private AtomicFile remoteKeys;
    private final HashMap<Integer, Integer> axisPrev = new HashMap<>();

    // Register only unguessable actions that have been paired with this installation.
    private String[] watchTokens = new String[5];
    private boolean watchReceiverRegistered;
    // Selfie remotes and Bluetooth keyboards send standard key events. Capture them when device setup enables key capture.
    private volatile boolean captureKeys = false;
    private static final String WATCH_CHANNEL = "relogio";
    private static final int WATCH_ID = 1;
    // Network receiver for Wi-Fi remotes, including Apple Watch through iPhone Shortcuts.
    // A remote can request the current score or send an action for a configured device.
    static final int NET_PORT = 8080;
    private ServerSocket netServer;
    private volatile String[] remoteTokens = new String[4];

    private final BroadcastReceiver watchButton = new BroadcastReceiver() {
        @Override
        public void onReceive(Context ctx, Intent i) {
            int button = i.getIntExtra("button_id", -1);
            int slot = RemotePairing.watchSlot(watchTokens, i.getAction(), button);
            if (slot < 0 || web == null) return;
            web.evaluateJavascript("window.padelWatch && padelWatch('" + slot + "','" + watchTokens[slot]
                    + "'," + button + ")", null);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // The page calls Android.keepOn() to keep the screen awake during a match.

        remoteKeys = new AtomicFile(new File(getNoBackupFilesDir(), "remote-pairing-keys.json"));
        web = new WebView(this);
        web.setBackgroundColor(0xFF0A2266);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBlockNetworkLoads(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);

    }

    private class Bridge {
        @JavascriptInterface
        public String loadRemoteKeys() {
            return readRemoteKeys();
        }

        @JavascriptInterface
        public boolean saveRemoteKeys(String keys) {
            return writeRemoteKeys(keys);
        }

        @JavascriptInterface
        public void watchRemotes(String raw) {
            runOnUiThread(() -> configureWatchRemotes(raw));
        }

        // Show the full-screen scoreboard in landscape and hide the system bars.
        @JavascriptInterface
        public void setBig(boolean on) {
            runOnUiThread(() -> applyBig(on));
        }

        // Keep the screen awake only on the match screen. Menus follow the normal screen timeout.
        @JavascriptInterface
        public void keepOn(boolean on) {
            runOnUiThread(() -> {
                if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }

        @JavascriptInterface
        public void captureKeys(boolean on) {
            captureKeys = on;
        }

        @JavascriptInterface
        public String version() {
            try {
                return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            } catch (Exception e) {
                return "";
            }
        }

        @JavascriptInterface
        public void vibrate(int ms) {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        }

        // Send a standard notification because Gadgetbridge ignores ongoing notifications.
        // The notification is silent on the phone. An empty message clears it.
        @JavascriptInterface
        public void watch(String title, String text) {
            showWatch(title, text);
        }

        @JavascriptInterface
        public void wifiRemotes(String keys) {
            configureWifiRemotes(keys);
        }

        // Return the phone's local IPv4 addresses as a comma-separated list.
        @JavascriptInterface
        public String netAddrs() {
            ArrayList<String> out = new ArrayList<>();
            try {
                for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                    if (!ni.isUp() || ni.isLoopback()) continue;
                    for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                        if (a instanceof Inet4Address && a.isSiteLocalAddress()) out.add(a.getHostAddress());
                    }
                }
            } catch (Exception ignored) {
            }
            return String.join(",", out);
        }

        @JavascriptInterface
        public void askNotify() {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1));
            }
        }
    }

    private synchronized String readRemoteKeys() {
        try {
            return new String(remoteKeys.readFully(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            return "{}";
        }
    }

    private synchronized boolean writeRemoteKeys(String keys) {
        if (keys == null || keys.length() > 1024) return false;
        FileOutputStream stream = null;
        try {
            stream = remoteKeys.startWrite();
            stream.write(keys.getBytes(StandardCharsets.UTF_8));
            remoteKeys.finishWrite(stream);
            return true;
        } catch (IOException ignored) {
            if (stream != null) remoteKeys.failWrite(stream);
            return false;
        }
    }

    private void configureWatchRemotes(String raw) {
        if (isDestroyed()) return;
        String[] parts = raw == null ? new String[0] : raw.split(",", -1);
        String[] tokens = parts.length == 5 ? parts : new String[5];
        if (Arrays.equals(watchTokens, tokens)) return;

        if (watchReceiverRegistered) {
            unregisterReceiver(watchButton);
            watchReceiverRegistered = false;
        }
        watchTokens = tokens;
        IntentFilter filter = new IntentFilter();
        for (String token : watchTokens) {
            String action = RemotePairing.watchAction(token);
            if (action != null) filter.addAction(action);
        }
        if (filter.countActions() == 0) return;
        // Gadgetbridge is a separate app. The random, per-device action authorizes delivery.
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(watchButton, filter, Context.RECEIVER_EXPORTED);
        else registerReceiver(watchButton, filter);
        watchReceiverRegistered = true;
    }

    private synchronized void configureWifiRemotes(String keys) {
        String[] tokens = keys == null ? new String[0] : keys.split(",", -1);
        remoteTokens = tokens.length == 4 ? tokens : new String[4];
        for (String token : remoteTokens) {
            if (WifiRemoteHttp.validToken(token)) {
                if (netServer == null) startNet();
                return;
            }
        }
        stopNet();
    }

    private void startNet() {
        try {
            ServerSocket listener = new ServerSocket(NET_PORT);
            netServer = listener;
            new Thread(() -> acceptRemotes(listener), "padel-wifi").start();
        } catch (Exception ignored) {
            netServer = null;
        }
    }

    private void acceptRemotes(ServerSocket listener) {
        ThreadPoolExecutor connections = new ThreadPoolExecutor(
                0, 8, 10, TimeUnit.SECONDS, new SynchronousQueue<>());
        try (ServerSocket server = listener) {
            while (!server.isClosed()) {
                Socket client = server.accept();
                try {
                    connections.execute(() -> serveNet(client));
                } catch (RejectedExecutionException busy) {
                    client.close();
                }
            }
        } catch (IOException ignored) {
        } finally {
            connections.shutdown();
            synchronized (this) {
                if (netServer == listener) netServer = null;
            }
        }
    }

    private synchronized void stopNet() {
        remoteTokens = new String[4];
        try {
            if (netServer != null) netServer.close();
        } catch (IOException ignored) {
        }
        netServer = null;
    }

    private void serveNet(Socket client) {
        try (Socket socket = client) {
            socket.setSoTimeout(2000);
            WifiRemoteHttp.serve(new BufferedInputStream(socket.getInputStream()), socket.getOutputStream(), remoteTokens,
                    (slot, token, action) -> askWeb(
                            "window.padelNet && padelNet('" + slot + "','" + token + "','" + action + "')"));
        } catch (IOException ignored) {
        }
    }

    // Run JavaScript in the scoreboard and wait up to three seconds for a text response.
    private String askWeb(String js) {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<String> res = new AtomicReference<>();
        runOnUiThread(() -> {
            if (web == null) {
                done.countDown();
                return;
            }
            web.evaluateJavascript(js, v -> {
                if (v != null && v.length() >= 2 && v.startsWith("\"")) {
                    try {
                        res.set(new org.json.JSONArray("[" + v + "]").getString(0));
                    } catch (Exception ignored) {
                    }
                }
                done.countDown();
            });
        });
        try {
            done.await(3, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        return res.get();
    }

    @SuppressWarnings("deprecation")
    private void showWatch(String title, String text) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (title == null || title.isEmpty()) {
            nm.cancel(WATCH_ID);
            return;
        }
        if (nm.getNotificationChannel(WATCH_CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(WATCH_CHANNEL, getString(R.string.watch_score),
                    NotificationManager.IMPORTANCE_DEFAULT);
            ch.setSound(null, null);
            ch.enableVibration(false);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        // Return to the open scoreboard when the notification is tapped, just like launching the app.
        Intent open = new Intent(this, MainActivity.class).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, WATCH_CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setWhen(System.currentTimeMillis())  // Gadgetbridge forwards the notification again only when its timestamp advances.
                .setPriority(Notification.PRIORITY_DEFAULT)
                .setContentIntent(pi)
                .build();
        try {
            nm.notify(WATCH_ID, n);
        } catch (SecurityException ignored) {
        }
    }

    @SuppressWarnings("deprecation")
    private void applyBig(boolean on) {
        setRequestedOrientation(on ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c == null) return;
            if (on) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            } else {
                c.show(WindowInsets.Type.systemBars());
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(on
                    ? View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    : 0);
        }
    }

    // Send each input as "type|device|button" so the scoreboard can distinguish up to four remotes
    // and assign each input to the correct team.
    private void sendSig(String kind, String dev, String code, String name) {
        if (web == null) return;
        String js = "window.padelKey&&padelKey(" + org.json.JSONObject.quote(kind + "|" + dev + "|" + code)
                + "," + org.json.JSONObject.quote(name == null ? "" : name) + ")";
        runOnUiThread(() -> web.evaluateJavascript(js, null));
    }

    // Use a stable controller ID across disconnects and reconnects.
    private static String devId(InputDevice d) {
        if (d == null) return "0";
        String k = d.getDescriptor();
        return Integer.toHexString((k != null ? k : d.getName()).hashCode());
    }

    // Identify external Bluetooth keyboards and buttons while skipping the phone's own buttons.
    private static boolean isExternal(InputDevice d) {
        if (d == null || d.isVirtual()) return false;
        if (Build.VERSION.SDK_INT >= 29) return d.isExternal();
        return d.getVendorId() != 0;
    }

    private static boolean isPadKey(int c) {
        return KeyEvent.isGamepadButton(c)
                || c == KeyEvent.KEYCODE_DPAD_UP || c == KeyEvent.KEYCODE_DPAD_DOWN
                || c == KeyEvent.KEYCODE_DPAD_LEFT || c == KeyEvent.KEYCODE_DPAD_RIGHT
                || c == KeyEvent.KEYCODE_DPAD_CENTER;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int c = e.getKeyCode();
        InputDevice d = e.getDevice();
        boolean other = captureKeys && isExternal(d) && c != KeyEvent.KEYCODE_BACK && c != KeyEvent.KEYCODE_HOME;
        if (!isPadKey(c) && !other) return super.dispatchKeyEvent(e);
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            sendSig("pad", devId(d), KeyEvent.keyCodeToString(c), d != null ? d.getName() : "");
        }
        return true;
    }

    private static int dir(float v) {
        return v > 0.5f ? 1 : v < -0.5f ? -1 : 0;
    }

    // The D-pad, triggers, and some buttons report axis events. Once an axis moves past
    // half its range, send a code such as AXIS_HAT_X- or AXIS_RTRIGGER+.
    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        int src = e.getSource();
        boolean pad = (src & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                || (src & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD;
        InputDevice d = e.getDevice();
        if (!pad || d == null || e.getAction() != MotionEvent.ACTION_MOVE) {
            return super.dispatchGenericMotionEvent(e);
        }
        for (InputDevice.MotionRange r : d.getMotionRanges()) {
            if ((r.getSource() & InputDevice.SOURCE_JOYSTICK) == 0) continue;
            int a = r.getAxis();
            int v = dir(e.getAxisValue(a));
            int key = d.getId() * 1024 + a;   // Track the axes separately for each controller.
            Integer prev = axisPrev.get(key);
            if (prev == null) prev = 0;
            if (v != prev) {
                if (v != 0) sendSig("pad", devId(d), MotionEvent.axisToString(a) + (v > 0 ? "+" : "-"), d.getName());
                axisPrev.put(key, v);
            }
        }
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Let the scoreboard handle Back before falling back to Android's default behaviour.
        web.evaluateJavascript("window.padelBack ? padelBack() : false", value -> {
            if (!"true".equals(value)) MainActivity.super.onBackPressed();
        });
    }

    @Override
    protected void onDestroy() {
        watchTokens = new String[5];
        if (watchReceiverRegistered) unregisterReceiver(watchButton);
        showWatch("", "");
        stopNet();
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
