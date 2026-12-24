package com.tw.car;

/* Origin decompiled source reference from Head Unit CANbus system (com.tw.car) */
public class CarService extends android.app.Service {
    public static int A0 = 0;
    public static byte[] B0 = null;
    public static int C0 = 0;
    public static boolean D0 = false;
    public static java.lang.String z0;
    public android.widget.ImageView A;
    public android.widget.ImageView B;
    public android.widget.ImageView C;
    public android.widget.ImageView D;
    public android.widget.ImageView E;
    public android.widget.TextView F;
    public android.widget.TextView G;
    public android.widget.ImageView H;
    public android.widget.ImageView I;
    public android.widget.ImageView J;

    public c.d.a.x f481b = null;
    public int f482c = 0;
    public byte[] d = new byte[1024];
    public boolean e = false;
    public boolean f = false;
    public byte[] g = null;
    public android.os.Handler q = new com.tw.car.CarService.a();

    public class a extends android.os.Handler {
        public a() {
        }

        @Override
        public void handleMessage(android.os.Message message) {
            try {
                int i2 = message.what;
                if (i2 == 1281) {
                    byte[] bArr = (byte[]) message.obj;
                    int i5 = message.arg1;
                    if (i5 == 98) {
                        android.content.Intent intent = new android.content.Intent(com.tw.car.CarService.this, (java.lang.Class<?>) com.tw.car.GmSettingsActivity.class);
                        intent.setFlags(268435456);
                        com.tw.car.CarService.this.startActivity(intent);
                    }
                }
            } catch (java.lang.Exception ignored) {
            }
        }
    }

    @Override
    public android.os.IBinder onBind(android.content.Intent intent) {
        return null;
    }
}
