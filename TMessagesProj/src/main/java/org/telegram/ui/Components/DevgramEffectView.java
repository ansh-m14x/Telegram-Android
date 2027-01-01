package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;

import org.telegram.messenger.AndroidUtilities;

import java.util.Locale;
import java.util.Random;

/** A short burst of floating emoji over a chat, seen only on this phone. Touches pass through it. */
public class DevgramEffectView extends View {

    private static final int COUNT = 18;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] x = new float[COUNT];
    private final float[] delay = new float[COUNT];
    private final float[] sway = new float[COUNT];
    private final float[] size = new float[COUNT];
    private final String emoji;
    private float progress;

    private DevgramEffectView(Context context, String emoji) {
        super(context);
        this.emoji = emoji;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(0xFF000000);
        final Random random = new Random();
        for (int i = 0; i < COUNT; i++) {
            x[i] = random.nextFloat();
            delay[i] = random.nextFloat() * 0.35f;
            sway[i] = random.nextFloat() * 6.28f;
            size[i] = AndroidUtilities.dp(18 + random.nextInt(18));
        }
    }

    /** Picks the effect from the message: hearts for love, party for good wishes, sparkles otherwise. */
    private static String pick(CharSequence text) {
        final String lower = text == null ? "" : text.toString().toLowerCase(Locale.ROOT);
        if (lower.contains("\u2764") || lower.contains("love")) {
            return "\u2764\uFE0F";
        }
        if (lower.contains("congrat") || lower.contains("happy") || lower.contains("\uD83C\uDF89")) {
            return "\uD83C\uDF89";
        }
        return "\u2728";
    }

    public static void play(ViewGroup parent, CharSequence text) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            if (parent.getChildAt(i) instanceof DevgramEffectView) {
                return; // one at a time
            }
        }
        final DevgramEffectView view = new DevgramEffectView(parent.getContext(), pick(text));
        parent.addView(view, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        final ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1800);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            view.progress = (float) a.getAnimatedValue();
            view.invalidate();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                parent.removeView(view);
            }
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        for (int i = 0; i < COUNT; i++) {
            final float t = (progress - delay[i]) / (1f - delay[i]);
            if (t <= 0) {
                continue;
            }
            paint.setTextSize(size[i]);
            paint.setAlpha((int) (255 * Math.min(1f, (1f - t) * 3f)));
            final float dx = (float) Math.sin(sway[i] + t * 5f) * AndroidUtilities.dp(16);
            canvas.drawText(emoji, x[i] * getWidth() + dx, getHeight() * (1f - t), paint);
        }
    }
}
