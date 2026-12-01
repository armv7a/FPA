package fun.fpa.ui;

import android.graphics.Insets;
import android.view.View;
import android.view.WindowInsets;

/** Keep full-screen dialog controls inside the usable window, preserving XML padding. */
public final class DialogInsets {
    private DialogInsets() {}

    public static void apply(View root) {
        int left = root.getPaddingLeft(), top = root.getPaddingTop();
        int right = root.getPaddingRight(), bottom = root.getPaddingBottom();
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom);
            return insets;
        });
    }
}
