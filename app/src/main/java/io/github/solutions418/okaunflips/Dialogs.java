package io.github.solutions418.okaunflips;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

/** A dialog with two whole-number fields, validated as you type. */
final class Dialogs {
    private Dialogs() {
    }

    interface Validator {
        /** Error message, or null if fine. */
        String check(String a, String b);
    }

    interface Done {
        void apply(int a, int b);
    }

    static AlertDialog numbers(Activity a, String title, String message, String label1, int value1,
                               String label2, int value2, Validator validator, Done done) {
        View v = a.getLayoutInflater().inflate(R.layout.dialog_numbers, null);
        ((TextView) v.findViewById(R.id.message)).setText(message);
        Ui.show(v.findViewById(R.id.message), message != null);
        ((TextView) v.findViewById(R.id.label1)).setText(label1);
        ((TextView) v.findViewById(R.id.label2)).setText(label2);
        EditText e1 = v.findViewById(R.id.value1), e2 = v.findViewById(R.id.value2);
        TextView error = v.findViewById(R.id.error);
        e1.setText(String.valueOf(value1));
        e2.setText(String.valueOf(value2));
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(v)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();
        d.setOnShowListener(x -> {
            Button ok = d.getButton(AlertDialog.BUTTON_POSITIVE);
            Runnable validate = () -> {
                String err = validator.check(e1.getText().toString(), e2.getText().toString());
                error.setText(err == null ? "" : err);
                ok.setEnabled(err == null);
            };
            TextWatcher w = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int st, int c, int af) {
                }

                @Override
                public void onTextChanged(CharSequence s, int st, int b, int c) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    validate.run();
                }
            };
            e1.addTextChangedListener(w);
            e2.addTextChangedListener(w);
            validate.run();
            ok.setOnClickListener(b -> {
                String s1 = e1.getText().toString(), s2 = e2.getText().toString();
                if (validator.check(s1, s2) != null) return;
                done.apply(Correction.parse(s1), Correction.parse(s2));
                d.dismiss();
            });
            e1.requestFocus();
        });
        if (d.getWindow() != null) {
            d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        d.show();
        return d;
    }
}
