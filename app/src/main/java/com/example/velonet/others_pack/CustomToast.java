package com.example.velonet.others_pack;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.example.velonet.R;

public class CustomToast {
    private static Toast current;

    private CustomToast() {}

    public static void show(Context context, String message) {
        Context app = context.getApplicationContext();

        if (current != null) {
            current.cancel();
        }

        View view = LayoutInflater.from(app).inflate(R.layout.toast_custom, null);
        ((TextView) view.findViewById(R.id.tvToast)).setText(message);

        Toast toast = new Toast(app);
        toast.setView(view);
        toast.setDuration(Toast.LENGTH_SHORT);

        int offset = (int) (100 * app.getResources().getDisplayMetrics().density);
        toast.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, offset);

        toast.show();
        current = toast;
    }
}
