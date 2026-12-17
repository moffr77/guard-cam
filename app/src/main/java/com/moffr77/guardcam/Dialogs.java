package com.moffr77.guardcam;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

/** صناديق حوار بهوية التطبيق بدل شكل أندرويد الافتراضي. */
public final class Dialogs {

    public interface OnOk { void run(String text); }

    private Dialogs() { }

    /** تأكيد: عنوان + شرح + زرارين. */
    public static AlertDialog confirm(Context c, String title, String message,
                                      String okText, boolean danger, final Runnable onOk) {
        OnOk cb = onOk == null ? null : new OnOk() {
            public void run(String ignored) { onOk.run(); }
        };
        return build(c, title, message, null, false, okText, danger, cb);
    }

    /** إدخال نص أو كلمة سر. */
    public static AlertDialog prompt(Context c, String title, String message, String hint,
                                     boolean password, String okText, final OnOk onOk) {
        return build(c, title, message, hint, password, okText, false, onOk);
    }

    private static AlertDialog build(Context c, String title, String message, String hint,
                                     boolean password, String okText, boolean danger, final OnOk onOk) {
        View v = LayoutInflater.from(c).inflate(R.layout.dialog_app, null);
        ((TextView) v.findViewById(R.id.dlgTitle)).setText(title);
        TextView msg = v.findViewById(R.id.dlgMessage);
        if (message == null || message.length() == 0) msg.setVisibility(View.GONE);
        else msg.setText(message);

        final EditText input = v.findViewById(R.id.dlgInput);
        if (hint != null) {
            input.setVisibility(View.VISIBLE);
            input.setHint(hint);
            if (password) {
                input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            }
        }

        Button ok = v.findViewById(R.id.dlgPositive);
        ok.setText(okText);
        if (danger) {
            ok.setBackgroundResource(R.drawable.btn_danger);
            ok.setTextColor(Color.parseColor("#FF6B6B"));
        }
        Button no = v.findViewById(R.id.dlgNegative);
        no.setText("إلغاء");

        final AlertDialog dialog = new AlertDialog.Builder(c)
                .setView(v)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        no.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { dialog.dismiss(); }
        });
        ok.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                String text = input.getVisibility() == View.VISIBLE
                        ? (input.getText() == null ? "" : input.getText().toString().trim()) : "";
                dialog.dismiss();
                if (onOk != null) onOk.run(text);
            }
        });
        dialog.show();
        return dialog;
    }
}
