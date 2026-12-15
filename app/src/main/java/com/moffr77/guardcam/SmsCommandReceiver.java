package com.moffr77.guardcam;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.telephony.SmsMessage;
import android.telephony.SmsManager;

/**
 * يستقبل رسائل SMS: لو جاية من رقم الأمان وفيها أمر، ينفّذه ويبعت تأكيد.
 * أوامر: «كاشف موقع» / «كاشف صورة» / «كاشف صوت».
 */
public class SmsCommandReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            if (intent == null || !"android.provider.Telephony.SMS_RECEIVED".equals(intent.getAction())) return;
            Prefs prefs = new Prefs(context);
            if (!prefs.enabled()) return;

            android.os.Bundle extras = intent.getExtras();
            if (extras == null) return;
            Object[] pdus = (Object[]) extras.get("pdus");
            if (pdus == null || pdus.length == 0) return;
            String format = extras.getString("format");

            StringBuilder all = new StringBuilder();
            String sender = null;
            for (Object pdu : pdus) {
                if (!(pdu instanceof byte[])) continue;
                SmsMessage m = format != null
                        ? SmsMessage.createFromPdu((byte[]) pdu, format)
                        : SmsMessage.createFromPdu((byte[]) pdu);
                if (m == null) continue;
                if (sender == null) sender = m.getOriginatingAddress();
                all.append(m.getMessageBody() == null ? "" : m.getMessageBody());
            }

            String cmd = RemoteSms.parse(all.toString(), prefs.smsNumber(), sender);
            if (cmd == null) return;

            Store.logBoot(context, "remote-sms:" + cmd);
            Intent svc = new Intent(context, GuardService.class);
            svc.setAction(RemoteSms.LOCATE.equals(cmd) ? GuardService.ACTION_LOCATE : GuardService.ACTION_CAPTURE);
            try {
                context.startForegroundService(svc);
            } catch (Throwable t) {
                context.startService(svc);
            }
            reply(context, sender, cmd);
        } catch (Throwable t) { }
    }

    private void reply(Context c, String sender, String cmd) {
        try {
            if (c.checkSelfPermission(android.Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return;
            if (sender == null || sender.length() < 6) return;
            String what = RemoteSms.LOCATE.equals(cmd) ? "الموقع في الطريق"
                    : RemoteSms.PHOTO.equals(cmd) ? "الصورة في الطريق" : "التسجيل الصوتي في الطريق";
            SmsManager.getDefault().sendTextMessage(sender, null, "كاشف اللصوص: تم — " + what, null, null);
        } catch (Throwable t) { }
    }
}
