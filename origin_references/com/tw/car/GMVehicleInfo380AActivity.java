package com.tw.car;

/* Origin decompiled source reference from Head Unit CANbus system (com.tw.car) */
public class GMVehicleInfo380AActivity extends android.app.Activity {

    public c.d.a.x f577b = null;
    public android.widget.TextView f578c = null;
    public android.widget.TextView d = null;
    public android.widget.TextView e = null;
    public android.widget.TextView f = null;
    public android.widget.TextView g = null;
    public android.os.Handler h = new com.tw.car.GMVehicleInfo380AActivity.a();

    public class a extends android.os.Handler {
        public a() {
        }

        @Override
        public void handleMessage(android.os.Message message) {
            android.widget.TextView textView;
            java.lang.String str;
            try {
                if (message.what != 1281) {
                    return;
                }
                byte[] bArr = (byte[]) message.obj;
                if (message.arg1 != 104) {
                    return;
                }
                if ((bArr[0] & 255) == 255) {
                    textView = com.tw.car.GMVehicleInfo380AActivity.this.f578c;
                    str = "----";
                } else {
                    textView = com.tw.car.GMVehicleInfo380AActivity.this.f578c;
                    str = (bArr[0] & 255) + "KM/H";
                }
                textView.setText(str);
                if (((bArr[1] & 255) * 256) + (bArr[2] & 255) == 65535) {
                    com.tw.car.GMVehicleInfo380AActivity.this.d.setText("--");
                } else {
                    com.tw.car.GMVehicleInfo380AActivity.this.d.setText(java.lang.String.valueOf(((bArr[1] & 255) * 256) + (bArr[2] & 255)) + "KM");
                }
                if ((bArr[3] & 255) == 255) {
                    com.tw.car.GMVehicleInfo380AActivity.this.e.setText("--");
                } else {
                    android.widget.TextView textView2 = com.tw.car.GMVehicleInfo380AActivity.this.e;
                    java.lang.StringBuilder sb = new java.lang.StringBuilder();
                    java.util.Locale locale = java.util.Locale.US;
                    java.lang.Object[] objArr = new java.lang.Object[1];
                    double d = bArr[3] & 255;
                    objArr[0] = java.lang.Double.valueOf(d * 0.1d);
                    sb.append(java.lang.String.valueOf(java.lang.String.format(locale, "%.1f", objArr)));
                    sb.append("L/100KM");
                    textView2.setText(sb.toString());
                }
                java.lang.String strValueOf = (bArr[4] & 255) == 255 ? "--" : java.lang.String.valueOf(bArr[4] & 255);
                java.lang.String strValueOf2 = (bArr[5] & 255) == 255 ? "--" : java.lang.String.valueOf(bArr[5] & 255);
                com.tw.car.GMVehicleInfo380AActivity.this.f.setText(strValueOf + "H:" + strValueOf2 + "M");
                if (((bArr[6] & 255) * 256) + (bArr[7] & 255) == 65535) {
                    com.tw.car.GMVehicleInfo380AActivity.this.g.setText("--");
                    return;
                }
                com.tw.car.GMVehicleInfo380AActivity.this.g.setText(java.lang.String.valueOf(((bArr[6] & 255) * 256) + (bArr[7] & 255)) + "KM");
            } catch (java.lang.Exception e) {
                android.util.Log.e("GMVehicleInfo380AActivity", android.util.Log.getStackTraceString(e));
            }
        }
    }

    @Override
    public void onCreate(android.os.Bundle bundle) {
        super.onCreate(bundle);
        this.f577b = c.d.a.x.d();
    }

    @Override
    public void onDestroy() {
        this.f577b.close();
        this.f577b = null;
        super.onDestroy();
    }

    @Override
    public void onResume() {
        super.onResume();
        this.f577b.addHandler("GMVehicleInfo380AActivity", this.h);
        this.f577b.j(144, 104);
    }
}
