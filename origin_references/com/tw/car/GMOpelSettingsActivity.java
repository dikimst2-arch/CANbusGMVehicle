package com.tw.car;

/* Origin decompiled source reference from Head Unit CANbus system (com.tw.car) */
public class GMOpelSettingsActivity extends android.app.Activity implements android.view.View.OnTouchListener {

    public c.d.a.x f574b = null;
    public boolean f575c = false;
    public android.os.Handler d = new android.os.Handler(new com.tw.car.GMOpelSettingsActivity.a());

    public class a implements android.os.Handler.Callback {
        public a() {
        }

        @Override
        public boolean handleMessage(android.os.Message message) {
            if (message.what == 0) {
                com.tw.car.GMOpelSettingsActivity gMOpelSettingsActivity = com.tw.car.GMOpelSettingsActivity.this;
                gMOpelSettingsActivity.f575c = false;
                gMOpelSettingsActivity.f574b.j(198, message.arg1);
                android.os.Message message2 = new android.os.Message();
                message2.what = 0;
                message2.arg1 = message.arg1;
                com.tw.car.GMOpelSettingsActivity.this.d.sendMessageDelayed(message2, 200L);
            }
            return false;
        }
    }

    @Override
    public void onCreate(android.os.Bundle bundle) {
        super.onCreate(bundle);
        this.f574b = c.d.a.x.d();
    }

    @Override
    public void onDestroy() {
        this.f574b.close();
        this.f574b = null;
        super.onDestroy();
    }

    @Override
    public boolean onTouch(android.view.View view, android.view.MotionEvent motionEvent) {
        try {
            int action = motionEvent.getAction();
            if (action == 0) {
                this.f574b.j(198, java.lang.Integer.parseInt((java.lang.String) view.getTag()));
                if (!this.f575c) {
                    this.f575c = true;
                    android.os.Message message = new android.os.Message();
                    message.what = 0;
                    message.arg1 = java.lang.Integer.parseInt((java.lang.String) view.getTag());
                    this.d.sendMessageDelayed(message, 200L);
                }
            } else if (action == 1 || action == 3) {
                this.f575c = false;
                this.d.removeMessages(0);
                this.f574b.j(198, 0);
            }
        } catch (java.lang.Exception unused) {
        }
        return false;
    }
}
