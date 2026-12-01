package fun.fpa.ui;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import fun.fpa.R;

/** Window transitions for internal pages; Back itself stays with the framework. */
public abstract class PageActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN,
                    R.anim.fpa_page_enter, R.anim.fpa_page_cover);
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE,
                    R.anim.fpa_page_reveal, R.anim.fpa_page_exit);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void finish() {
        super.finish();
        if (Build.VERSION.SDK_INT < 34 && !isTaskRoot()) {
            overridePendingTransition(R.anim.fpa_page_reveal, R.anim.fpa_page_exit);
        }
    }
}
