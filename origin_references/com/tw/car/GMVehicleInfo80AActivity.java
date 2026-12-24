package com.tw.car;

/* Origin decompiled source reference from Head Unit CANbus system (com.tw.car) */
public class GMVehicleInfo80AActivity extends android.app.Activity {
    public static android.content.SharedPreferences d;
    public c.d.a.x f580b = null;
    public android.os.Handler f581c = new com.tw.car.GMVehicleInfo80AActivity.a();

    public class a extends android.os.Handler {
        public a() {
        }

        @Override
        public void handleMessage(android.os.Message message) {
            android.widget.TextView textView;
            java.lang.StringBuilder sb;
            android.widget.TextView textView2;
            java.lang.StringBuilder sb2;
            java.lang.String string;
            try {
                if (message.what != 1281) {
                    return;
                }
                byte[] bArr = (byte[]) message.obj;
                int i = message.arg1;
                if (i == 49) {
                    int iC = c.d.a.x.c(bArr[2], 0, 7);
                    if (c.d.a.x.a(bArr[2], 7)) {
                        iC -= 128;
                    }
                    textView = (android.widget.TextView) com.tw.car.GMVehicleInfo80AActivity.this.findViewById(com.tw.car.R.id.vw_ttemp);
                    sb = new java.lang.StringBuilder();
                    sb.append("Temp: ").append(iC).append("C");
                    textView.setText(sb.toString());

                    int i2 = bArr[1] & 255;
                    android.widget.TextView textView3 = (android.widget.TextView) com.tw.car.GMVehicleInfo80AActivity.this.findViewById(com.tw.car.R.id.vw_tbattery);
                    textView3.setText(String.format(java.util.Locale.US, "Battery: %.1fV", i2 / 10.0f));

                    int iL = c.d.a.x.l(new java.lang.String[]{java.lang.Integer.toHexString(bArr[4] & 255), java.lang.Integer.toHexString(bArr[5] & 255), java.lang.Integer.toHexString(bArr[6] & 255), java.lang.Integer.toHexString(bArr[7] & 255)});
                    textView2 = (android.widget.TextView) com.tw.car.GMVehicleInfo80AActivity.this.findViewById(com.tw.car.R.id.vw_tmile);
                    string = (iL & 255) + "KM";
                } else {
                    if (i != 50) {
                        return;
                    }
                    int i3 = ((bArr[0] & 255) * 256) + (bArr[1] & 255);
                    android.widget.TextView textView4 = (android.widget.TextView) com.tw.car.GMVehicleInfo80AActivity.this.findViewById(com.tw.car.R.id.vw_tespeed);
                    textView4.setText("RPM: " + i3);
                    int i4 = ((bArr[2] & 255) * 256) + (bArr[3] & 255);
                    ((android.widget.TextView) com.tw.car.GMVehicleInfo80AActivity.this.findViewById(com.tw.car.R.id.vw_troil)).setText("Fuel: " + i4 + "L");
                    byte b2 = bArr[4];
                    textView2 = (android.widget.TextView) com.tw.car.GMVehicleInfo80AActivity.this.findViewById(com.tw.car.R.id.vw_tbrake);
                    string = "Brake: " + ((int) b2) + "%";
                }
                textView2.setText(string);
            } catch (java.lang.Exception e) {
                android.util.Log.e("GMVehicleInfo80AActivity", android.util.Log.getStackTraceString(e));
            }
        }
    }

    @Override
    public void onCreate(android.os.Bundle bundle) {
        super.onCreate(bundle);
        this.f580b = c.d.a.x.d();
    }

    @Override
    public void onDestroy() {
        this.f580b.close();
        this.f580b = null;
        super.onDestroy();
    }

    @Override
    public void onPause() {
        this.f580b.removeHandler("GMVehicleInfo80AActivity");
        super.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();
        this.f580b.addHandler("GMVehicleInfo80AActivity", this.f581c);
    }
}
