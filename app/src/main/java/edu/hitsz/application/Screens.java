package edu.hitsz.application;

import android.app.Activity;
import android.graphics.Insets;
import android.view.View;
import android.view.WindowInsets;

final class Screens {
    private Screens() {}

    static void insets(Activity activity) {
        activity.getWindow().setDecorFitsSystemWindows(false);
        View root = activity.findViewById(android.R.id.content);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
                    | WindowInsets.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        root.requestApplyInsets();
    }
}
