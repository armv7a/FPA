package fun.fpa.ui;

import android.annotation.TargetApi;
import android.app.Dialog;
import android.content.Context;
import android.os.Build;
import android.view.View;
import android.window.BackEvent;
import android.window.OnBackAnimationCallback;
import android.window.OnBackInvokedDispatcher;

/** Interactive Back for full-screen dialog content. Ordinary Back remains native on older devices. */
public final class FullScreenDialog extends Dialog {
    private boolean cancelable = true;
    private Runnable uninstall;

    public FullScreenDialog(Context context, int theme) {
        super(context, theme);
    }

    @Override protected void onStart() {
        super.onStart();
        if (Build.VERSION.SDK_INT >= 34) uninstall = Api34.install(this);
    }

    @Override public void setCancelable(boolean value) {
        super.setCancelable(value);
        cancelable = value;
    }

    @Override protected void onStop() {
        if (uninstall != null) {
            uninstall.run();
            uninstall = null;
        }
        super.onStop();
    }

    @TargetApi(34)
    private static final class Api34 {
        static Runnable install(FullScreenDialog dialog) {
            View page = dialog.findViewById(android.R.id.content);
            OnBackInvokedDispatcher dispatcher = dialog.getOnBackInvokedDispatcher();
            OnBackAnimationCallback callback = new OnBackAnimationCallback() {
                @Override public void onBackStarted(BackEvent event) {
                    page.animate().cancel();
                    reset(page);
                }
                @Override public void onBackProgressed(BackEvent event) {
                    if (!dialog.cancelable || !android.animation.ValueAnimator.areAnimatorsEnabled()) return;
                    float progress = event.getProgress();
                    float direction = event.getSwipeEdge() == BackEvent.EDGE_LEFT ? 1f : -1f;
                    page.setTranslationX(direction * page.getWidth() * 0.05f * progress);
                    page.setScaleX(1f - 0.04f * progress);
                    page.setScaleY(1f - 0.04f * progress);
                }
                @Override public void onBackCancelled() {
                    page.animate().translationX(0f).scaleX(1f).scaleY(1f).setDuration(150).start();
                }
                @Override public void onBackInvoked() {
                    if (dialog.cancelable) dialog.cancel();
                    else reset(page);
                }
            };
            // Default priority lets the input method handle Back before the dialog.
            dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
            return () -> {
                dispatcher.unregisterOnBackInvokedCallback(callback);
                page.animate().cancel();
                reset(page);
            };
        }

        private static void reset(View page) {
            page.setTranslationX(0f);
            page.setScaleX(1f);
            page.setScaleY(1f);
        }
    }
}
