package com.gm.vehiclemonitor;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(8, 15, 25);
    private static final int PANEL = Color.rgb(20, 31, 45);
    private static final int EDGE = Color.rgb(45, 64, 83);
    private static final int ACCENT = Color.rgb(89, 223, 190);
    private static final int WHITE = Color.rgb(239, 245, 250);
    private static final int MUTED = Color.rgb(143, 161, 179);
    private static final String HANDLER_NAME = "GMVehicleMonitor";
    private static final String LOG_TAG = "GMVehicleMonitor";

    private static final String CAR_SERVICE_ACTION = "com.tw.carinfoservice.CarService.Bind";
    private static final String CAR_SERVICE_PACKAGE = "com.tw.carinfoservice";
    private static final String CAR_SERVICE_DESCRIPTOR = "com.tw.carinfoservice.CarServiceAidl";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private IBinder carService;
    private boolean serviceBound;
    private Object twUtil;
    private Class<?> twClass;
    private boolean twConnected;
    private LinearLayout dashboardContent;
    private TextView dashboardTabButton;
    private TextView logTabButton;
    private TextView logText;
    private TextView startLogButton;
    private TextView stopLogButton;
    private boolean logCaptureActive;
    private final HashMap<Integer, String> lastLoggedFrameByCommand = new HashMap<>();
    private ScrollView dashboardScroll;
    private ScrollView logScroll;
    private boolean showingLog;
    private int logLineCount;
    private final StringBuilder inMemoryLog = new StringBuilder();

    private final Handler twHandler = new Handler(Looper.getMainLooper()) {
        @Override public void handleMessage(Message message) {
            if (message.what != 1281 || !(message.obj instanceof byte[])) return;
            byte[] data = (byte[]) message.obj;
            recordCanFrame(message.arg1, data);
            if (message.arg1 == 49) updateAmbientAndBattery(data);
            else if (message.arg1 == 50) updateRpmFrame(data);
            else if (message.arg1 == 74) updateFuelFrame(data);
        }
    };

    private TextView connection;
    private TextView rpmValue;
    private TextView batteryValue;
    private TextView coolantValue;
    private TextView fuelLevelValue;
    private TextView oilTempValue;
    private TextView gearboxOilTempValue;
    private TextView oilLifeValue;

    private int pollTicks;
    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (carService != null) pollVehicleData();
            if (twConnected) {
                request(50);
                if (++pollTicks % 2 == 0) request(49);
                if (pollTicks % 3 == 0) request(74);
            }
            if (carService != null || twConnected) ui.postDelayed(this, 400L);
        }
    };

    private final ServiceConnection carServiceConnection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            carService = binder;
            connection.setText("VEHICLE LINK ACTIVE");
            connection.setTextColor(ACCENT);
            callVoid(3);  // requestData()
            callVoid(47); // getData(): enable live speed/RPM stream
            ui.removeCallbacks(poll);
            ui.post(poll);
        }

        @Override public void onServiceDisconnected(ComponentName name) {
            carService = null;
            connection.setText("VEHICLE LINK INTERRUPTED");
            connection.setTextColor(Color.rgb(255, 172, 104));
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        setContentView(createDashboard());
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (logCaptureActive && event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            appendLog("[" + logTimestamp() + "] INPUT KEY | " + KeyEvent.keyCodeToString(event.getKeyCode())
                    + " | keyCode=" + event.getKeyCode() + " | scanCode=" + event.getScanCode()
                    + " | source=0x" + Integer.toHexString(event.getSource()));
        }
        return super.dispatchKeyEvent(event);
    }

    @Override protected void onResume() {
        super.onResume();
        connectCarService();
        connectTw();
    }

    @Override protected void onPause() {
        ui.removeCallbacks(poll);
        disconnectTw();
        if (serviceBound) {
            unbindService(carServiceConnection);
            serviceBound = false;
        }
        carService = null;
        super.onPause();
    }

    private View createDashboard() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(30), dp(20), dp(30), dp(18));
        page.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        page.addView(header, new LinearLayout.LayoutParams(-1, dp(50)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView eyebrow = label("CANBUS GM VEHICLE", 12, ACCENT, Typeface.BOLD);
        eyebrow.setLetterSpacing(0.16f);
        titles.addView(eyebrow);
        TextView title = label("Live vehicle data", 25, WHITE, Typeface.BOLD);
        titles.addView(title);
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));

        connection = label("CONNECTING TO VEHICLE", 12, MUTED, Typeface.BOLD);
        connection.setGravity(Gravity.CENTER);
        connection.setPadding(dp(14), dp(8), dp(14), dp(8));
        connection.setBackground(shape(PANEL, EDGE, 22));
        header.addView(connection, new LinearLayout.LayoutParams(-2, dp(36)));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(0, dp(8), 0, dp(8));
        dashboardTabButton = tabButton("DASHBOARD", false);
        logTabButton = tabButton("LABELED LOG", true);
        tabs.addView(dashboardTabButton, new LinearLayout.LayoutParams(0, dp(38), 1f));
        LinearLayout.LayoutParams logTabParams = new LinearLayout.LayoutParams(0, dp(38), 1f);
        logTabParams.leftMargin = dp(8);
        tabs.addView(logTabButton, logTabParams);
        page.addView(tabs, new LinearLayout.LayoutParams(-1, dp(54)));

        FrameLayout content = new FrameLayout(this);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        page.addView(content, contentParams);

        dashboardScroll = new ScrollView(this);
        dashboardScroll.setFillViewport(true);
        dashboardScroll.setVerticalScrollBarEnabled(true);
        dashboardContent = new LinearLayout(this);
        dashboardContent.setOrientation(LinearLayout.VERTICAL);
        dashboardScroll.addView(dashboardContent, new ScrollView.LayoutParams(-1, -2));
        content.addView(dashboardScroll, new FrameLayout.LayoutParams(-1, -1));

        logScroll = new ScrollView(this);
        logScroll.setFillViewport(true);
        logScroll.setVerticalScrollBarEnabled(true);
        LinearLayout logPage = new LinearLayout(this);
        logPage.setOrientation(LinearLayout.VERTICAL);
        logPage.setPadding(dp(8), dp(8), dp(8), dp(12));
        LinearLayout logHeader = new LinearLayout(this);
        logHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView logTitle = label("LIVE VEHICLE LOG", 16, WHITE, Typeface.BOLD);
        logHeader.addView(logTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout logControls = new LinearLayout(this);
        logControls.setOrientation(LinearLayout.HORIZONTAL);
        startLogButton = logControlButton("START");
        stopLogButton = logControlButton("STOP");
        TextView clearLog = logControlButton("CLEAR");
        logControls.addView(startLogButton, new LinearLayout.LayoutParams(0, dp(34), 1f));
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(0, dp(34), 1f);
        stopParams.leftMargin = dp(5);
        logControls.addView(stopLogButton, stopParams);
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(0, dp(34), 1f);
        clearParams.leftMargin = dp(5);
        logControls.addView(clearLog, clearParams);
        logHeader.addView(logControls, new LinearLayout.LayoutParams(dp(300), dp(36)));
        updateLogButtonStyles();
        logPage.addView(logHeader, new LinearLayout.LayoutParams(-1, dp(42)));
        TextView logHint = label("Log berlabel dari CANbox dan layanan kendaraan. Tersimpan sementara selama aplikasi terbuka.", 11, MUTED, Typeface.NORMAL);
        logHint.setPadding(0, 0, 0, dp(10));
        logPage.addView(logHint);
        logText = label("Menunggu data kendaraan...", 13, WHITE, Typeface.NORMAL);
        logText.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        logText.setPadding(dp(12), dp(12), dp(12), dp(12));
        logText.setGravity(Gravity.TOP | Gravity.LEFT);
        logText.setBackground(shape(PANEL, EDGE, 14));
        logPage.addView(logText, new LinearLayout.LayoutParams(-1, -2));
        logScroll.addView(logPage, new ScrollView.LayoutParams(-1, -2));
        content.addView(logScroll, new FrameLayout.LayoutParams(-1, -1));
        selectTab(false);

        LinearLayout rpmCard = card();
        rpmCard.setGravity(Gravity.CENTER);
        TextView rpmCaption = label("ENGINE SPEED", 13, MUTED, Typeface.BOLD);
        rpmCaption.setLetterSpacing(0.12f);
        rpmCard.addView(rpmCaption);
        rpmValue = label("--", 54, WHITE, Typeface.BOLD);
        rpmValue.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rpmParams = new LinearLayout.LayoutParams(-1, -2);
        rpmParams.topMargin = dp(2);
        rpmCard.addView(rpmValue, rpmParams);
        TextView rpmUnit = label("RPM", 13, ACCENT, Typeface.BOLD);
        rpmUnit.setGravity(Gravity.CENTER);
        rpmCard.addView(rpmUnit);
        LinearLayout.LayoutParams rpmCardParams = new LinearLayout.LayoutParams(-1, dp(150));
        rpmCardParams.topMargin = dp(16);
        dashboardContent.addView(rpmCard, rpmCardParams);

        LinearLayout metricsRow1 = new LinearLayout(this);
        metricsRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams metricsRow1Params = new LinearLayout.LayoutParams(-1, dp(82));
        metricsRow1Params.topMargin = dp(10);
        dashboardContent.addView(metricsRow1, metricsRow1Params);

        batteryValue = addMetric(metricsRow1, "BATTERY", "--.-", "V");
        coolantValue = addMetric(metricsRow1, "COOLANT TEMP", "--", "\u00B0C");
        fuelLevelValue = addMetric(metricsRow1, "FUEL LEVEL", "--", "L");

        LinearLayout metricsRow2 = new LinearLayout(this);
        metricsRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams metricsRow2Params = new LinearLayout.LayoutParams(-1, dp(82));
        metricsRow2Params.topMargin = dp(8);
        dashboardContent.addView(metricsRow2, metricsRow2Params);

        oilTempValue = addMetric(metricsRow2, "OIL TEMP", "--", "\u00B0C");
        gearboxOilTempValue = addMetric(metricsRow2, "TRANS OIL TEMP", "--", "\u00B0C");
        oilLifeValue = addMetric(metricsRow2, "OIL LIFE", "--", "%");

        TextView footer = label("LIVE DATA FROM THE HEAD UNIT VEHICLE INTERFACE", 10, MUTED, Typeface.NORMAL);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(-1, dp(24));
        footerParams.topMargin = dp(7);
        dashboardContent.addView(footer, footerParams);
        return page;
    }

    private TextView logControlButton(final String title) {
        TextView button = label(title, 11, MUTED, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setBackground(shape(BG, EDGE, 16));
        button.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if ("START".equals(title)) {
                    if (!logCaptureActive) {
                        logCaptureActive = true;
                        lastLoggedFrameByCommand.clear();
                        appendLog("[" + logTimestamp() + "] LOG CAPTURE STARTED");
                        updateLogButtonStyles();
                    }
                } else if ("STOP".equals(title)) {
                    if (logCaptureActive) {
                        appendLog("[" + logTimestamp() + "] LOG CAPTURE STOPPED");
                        logCaptureActive = false;
                        updateLogButtonStyles();
                    }
                } else {
                    inMemoryLog.setLength(0);
                    logLineCount = 0;
                    lastLoggedFrameByCommand.clear();
                    logText.setText("Log dibersihkan. Mulai pembacaan dengan START.");
                    if (logCaptureActive) appendLog("[" + logTimestamp() + "] LOG CLEARED");
                }
            }
        });
        return button;
    }

    private void updateLogButtonStyles() {
        if (startLogButton != null) {
            startLogButton.setTextColor(logCaptureActive ? ACCENT : MUTED);
            startLogButton.setBackground(shape(logCaptureActive ? PANEL : BG, logCaptureActive ? ACCENT : EDGE, 16));
        }
        if (stopLogButton != null) {
            stopLogButton.setTextColor(logCaptureActive ? MUTED : ACCENT);
            stopLogButton.setBackground(shape(logCaptureActive ? BG : PANEL, logCaptureActive ? EDGE : ACCENT, 16));
        }
    }

    private String logTimestamp() {
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
    }

    private TextView tabButton(String title, boolean selected) {
        TextView button = label(title, 12, selected ? ACCENT : MUTED, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setBackground(shape(selected ? PANEL : BG, selected ? ACCENT : EDGE, 18));
        button.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                selectTab("LABELED LOG".equals(title));
            }
        });
        return button;
    }

    private void selectTab(boolean showLog) {
        showingLog = showLog;
        if (dashboardScroll != null) dashboardScroll.setVisibility(showLog ? View.GONE : View.VISIBLE);
        if (logScroll != null) logScroll.setVisibility(showLog ? View.VISIBLE : View.GONE);
        if (dashboardTabButton != null) {
            dashboardTabButton.setTextColor(showLog ? MUTED : ACCENT);
            dashboardTabButton.setBackground(shape(showLog ? BG : PANEL, showLog ? EDGE : ACCENT, 18));
        }
        if (logTabButton != null) {
            logTabButton.setTextColor(showLog ? ACCENT : MUTED);
            logTabButton.setBackground(shape(showLog ? PANEL : BG, showLog ? ACCENT : EDGE, 18));
        }
        if (showLog && logText != null) {
            logText.setText(inMemoryLog.length() == 0 ? "Menunggu data kendaraan..." : inMemoryLog.toString());
            if (logScroll != null) logScroll.post(new Runnable() {
                @Override public void run() { logScroll.fullScroll(View.FOCUS_DOWN); }
            });
        }
    }

    private void recordCanFrame(int command, byte[] data) {
        if (!logCaptureActive) return;
        String description;
        if (command == 49) {
            if (data.length < 3) return;
            int ambient = data[2] & 0x7f;
            if ((data[2] & 0x80) != 0) ambient -= 128;
            double voltage = (data[1] & 0xff) / 10.0;
            description = String.format(Locale.US, "CAN 49 | Ambient %d C | Battery %.1f V", ambient, voltage);
        } else if (command == 50) {
            if (data.length < 5) return;
            int rpm = ((data[0] & 0xff) << 8) | (data[1] & 0xff);
            int fuelRaw = ((data[2] & 0xff) << 8) | (data[3] & 0xff);
            int brake = data[4] & 0xff;
            description = String.format(Locale.US, "CAN 50 | RPM %d | Fuel raw %d | Brake pedal %d%%", rpm, fuelRaw, brake);
        } else if (command == 74) {
            if (data.length == 0) return;
            int subtype = data[0] & 0xff;
            if (subtype == 4 && data.length >= 10) {
                int coolant = (data[1] & 0xff) - 40;
                int oilLife = data[2] & 0xff;
                int fuel = data[3] & 0xff;
                double voltage = (((data[4] & 0xff) << 8) | (data[5] & 0xff)) / 10.0;
                int pressure = ((data[6] & 0xff) << 8) | (data[7] & 0xff);
                int engineOil = (data[8] & 0xff) - 40;
                int transOil = (data[9] & 0xff) - 40;
                description = String.format(Locale.US,
                        "CAN 74/4 | Coolant %d C | Oil life %d%% | Fuel %d L | Battery %.1f V | Oil pressure %d kPa | Engine oil %d C | Trans oil %d C",
                        coolant, oilLife, fuel, voltage, pressure, engineOil, transOil);
            } else if (subtype == 2 && data.length >= 7) {
                int range = ((data[1] & 0xff) << 8) | (data[2] & 0xff);
                double average = (((data[3] & 0xff) << 8) | (data[4] & 0xff)) * 0.1;
                double instant = (((data[5] & 0xff) << 8) | (data[6] & 0xff)) * 0.1;
                description = String.format(Locale.US, "CAN 74/2 | Range %d km | Average %.1f | Instant %.1f", range, average, instant);
            } else {
                description = "CAN 74/" + subtype + " | subtype response";
            }
        } else if (command == 104) {
            if (data.length < 8) return;
            int speed = data[0] & 0xff;
            int range = ((data[1] & 0xff) << 8) | (data[2] & 0xff);
            int consumption = data[3] & 0xff;
            int hours = data[4] & 0xff;
            int minutes = data[5] & 0xff;
            int distance = ((data[6] & 0xff) << 8) | (data[7] & 0xff);
            description = String.format(Locale.US,
                    "CAN 104 | Avg speed %s | Range %s km | Consumption %s L/100km | Trip %s | Distance %s km",
                    speed == 255 ? "--" : String.valueOf(speed),
                    range == 0xffff ? "--" : String.valueOf(range),
                    consumption == 255 ? "--" : String.format(Locale.US, "%.1f", consumption * 0.1),
                    hours == 255 || minutes == 255 ? "--" : String.format(Locale.US, "%d:%02d", hours, minutes),
                    distance == 0xffff ? "--" : String.valueOf(distance));
        } else {
            description = "CAN " + command + " | Unclassified frame";
        }
        String raw = hexFrame(data);
        boolean highRateFrame = command == 49 || command == 50 || command == 104
                || (command == 74 && data.length > 0 && (data[0] & 0xff) == 4);
        if (!highRateFrame && raw.equals(lastLoggedFrameByCommand.get(command))) return;
        lastLoggedFrameByCommand.put(command, raw);
        appendLog("[" + logTimestamp() + "] " + description + " | RAW " + raw);
    }

    private String hexFrame(byte[] data) {
        StringBuilder hex = new StringBuilder(data.length * 3);
        for (byte value : data) hex.append(String.format(Locale.US, "%02X ", value & 0xff));
        return hex.toString().trim();
    }

    private void appendLog(String line) {
        if (logLineCount >= 500) {
            int firstLineEnd = inMemoryLog.indexOf("\n");
            if (firstLineEnd >= 0) {
                inMemoryLog.delete(0, firstLineEnd + 1);
                logLineCount--;
            }
        }
        inMemoryLog.append(line).append('\n');
        logLineCount++;
        if (showingLog && logText != null) {
            logText.setText(inMemoryLog.toString());
            if (logScroll != null) logScroll.post(new Runnable() {
                @Override public void run() { logScroll.fullScroll(View.FOCUS_DOWN); }
            });
        }
    }

    private TextView addMetric(LinearLayout row, String name, String initial, String unit) {
        LinearLayout box = card();
        box.setGravity(Gravity.CENTER);
        TextView caption = label(name, 11, MUTED, Typeface.BOLD);
        caption.setLetterSpacing(0.06f);
        caption.setGravity(Gravity.CENTER);
        box.addView(caption, new LinearLayout.LayoutParams(-1, -2));
        TextView value = label(initial, 23, WHITE, Typeface.BOLD);
        value.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(-1, -2);
        valueParams.topMargin = dp(8);
        box.addView(value, valueParams);
        if (!unit.isEmpty()) {
            TextView units = label(unit, 12, ACCENT, Typeface.BOLD);
            units.setGravity(Gravity.CENTER);
            box.addView(units);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1f);
        params.leftMargin = dp(5);
        params.rightMargin = dp(5);
        row.addView(box, params);
        return value;
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackground(shape(PANEL, EDGE, 20));
        return box;
    }

    private GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private TextView label(String value, float size, int color, int style) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", style));
        return view;
    }

    private void connectTw() {
        if (twConnected) return;
        try {
            twClass = Class.forName("android.tw.john.TWUtil");
            twUtil = twClass.getDeclaredConstructor().newInstance();
            Method open = twClass.getMethod("open", short[].class);
            short[] channels = new short[] {266, 267, 513, 523, 1281, 1285, 1291, 1292, 1288, (short) -24804};
            int result = ((Number) open.invoke(twUtil, (Object) channels)).intValue();
            if (result != 0) throw new IllegalStateException("TWUtil.open returned " + result);
            twClass.getMethod("start").invoke(twUtil);
            twClass.getMethod("addHandler", String.class, Handler.class).invoke(twUtil, HANDLER_NAME, twHandler);
            twConnected = true;
            ui.removeCallbacks(poll);
            ui.post(poll);
        } catch (Throwable error) {
            twConnected = false;
            android.util.Log.e(LOG_TAG, "Unable to connect to TWUtil", error);
        }
    }

    private void disconnectTw() {
        if (twUtil == null || twClass == null) return;
        try { twClass.getMethod("removeHandler", String.class).invoke(twUtil, HANDLER_NAME); } catch (Throwable ignored) { }
        try { twClass.getMethod("stop").invoke(twUtil); } catch (Throwable ignored) { }
        try { twClass.getMethod("close").invoke(twUtil); } catch (Throwable ignored) { }
        twUtil = null;
        twClass = null;
        twConnected = false;
    }

    private void request(int command) {
        if (!twConnected) return;
        try {
            twClass.getMethod("write", int.class, int.class, int.class, Object.class)
                    .invoke(twUtil, 1281, 144, 1, new byte[] {(byte) command});
        } catch (Throwable error) {
            android.util.Log.e(LOG_TAG, "Request failed for " + command, error);
        }
    }

    private void updateAmbientAndBattery(byte[] data) {
        if (data.length < 3) return;
        double battery = (data[1] & 0xff) / 10.0;
        if (battery >= 6.0 && battery <= 18.0) batteryValue.setText(String.format(Locale.US, "%.1f", battery));
    }

    private void updateRpmFrame(byte[] data) {
        if (data.length >= 2) {
            int rpm = ((data[0] & 0xff) << 8) | (data[1] & 0xff);
            if (rpm >= 0 && rpm <= 12000) rpmValue.setText(String.format(Locale.US, "%,d", rpm));
        }
    }

    private void updateFuelFrame(byte[] data) {
        if (data.length < 10 || (data[0] & 0xff) != 4) return;
        int coolantRaw = data[1] & 0xff;
        int coolant = coolantRaw - 40;
        if (coolantRaw > 0 && coolant >= -39 && coolant <= 130) coolantValue.setText(String.valueOf(coolant));
        int fuelLiters = data[3] & 0xff;
        if (fuelLiters <= 200) fuelLevelValue.setText(String.valueOf(fuelLiters));
        int batteryTenths = ((data[4] & 0xff) << 8) | (data[5] & 0xff);
        double battery = batteryTenths / 10.0;
        if (battery >= 6.0 && battery <= 18.0) batteryValue.setText(String.format(Locale.US, "%.1f", battery));
        int oilRaw = data[8] & 0xff;
        int oilTemp = oilRaw - 40;
        if (oilRaw > 0 && oilRaw != 255 && oilTemp >= -39 && oilTemp <= 180) oilTempValue.setText(String.valueOf(oilTemp));
        int transmissionRaw = data[9] & 0xff;
        int transmissionTemp = transmissionRaw - 40;
        if (transmissionRaw > 0 && transmissionRaw != 255 && transmissionTemp >= -39 && transmissionTemp <= 180) gearboxOilTempValue.setText(String.valueOf(transmissionTemp));
        int oilLife = data[2] & 0xff;
        if (oilLife <= 100) oilLifeValue.setText(String.valueOf(oilLife));
    }

    private void connectCarService() {
        if (serviceBound) return;
        Intent intent = new Intent(CAR_SERVICE_ACTION);
        intent.setPackage(CAR_SERVICE_PACKAGE);
        try {
            serviceBound = bindService(intent, carServiceConnection, Context.BIND_AUTO_CREATE);
            if (!serviceBound) showServiceUnavailable("Cannot bind to CarInfoService");
        } catch (Throwable error) {
            showServiceUnavailable(error.toString());
        }
    }

    private void showServiceUnavailable(String details) {
        connection.setText("VEHICLE SERVICE UNAVAILABLE");
        connection.setTextColor(Color.rgb(255, 172, 104));
        android.util.Log.e(LOG_TAG, details);
    }

    private void callVoid(int transaction) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(CAR_SERVICE_DESCRIPTOR);
            if (carService != null && carService.transact(transaction, data, reply, 0)) reply.readException();
        } catch (Throwable error) {
            android.util.Log.e(LOG_TAG, "CarInfoService call failed: " + transaction, error);
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    private int readInt(int transaction) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(CAR_SERVICE_DESCRIPTOR);
            if (carService == null || !carService.transact(transaction, data, reply, 0)) return -1;
            reply.readException();
            return reply.readInt();
        } catch (Throwable error) {
            return -1;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    private float readFloat(int transaction) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(CAR_SERVICE_DESCRIPTOR);
            if (carService == null || !carService.transact(transaction, data, reply, 0)) return -1.0f;
            reply.readException();
            return reply.readFloat();
        } catch (Throwable error) {
            return -1.0f;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    private int[] readIntArray(int transaction) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(CAR_SERVICE_DESCRIPTOR);
            if (carService == null || !carService.transact(transaction, data, reply, 0)) return null;
            reply.readException();
            return reply.createIntArray();
        } catch (Throwable error) {
            return null;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    private float[] readFloatArray(int transaction) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(CAR_SERVICE_DESCRIPTOR);
            if (carService == null || !carService.transact(transaction, data, reply, 0)) return null;
            reply.readException();
            return reply.createFloatArray();
        } catch (Throwable error) {
            return null;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    private void pollVehicleData() {
        int rpm = readInt(19);
        if (rpm >= 0) rpmValue.setText(String.format(Locale.US, "%,d", rpm));

        float battery = readFloat(29);
        if (battery < 6.0f || battery > 18.0f) battery = readFloat(4);
        if (battery >= 6.0f && battery <= 18.0f) {
            batteryValue.setText(String.format(Locale.US, "%.1f", battery));
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
