package io.github.solutions418.okaunflips;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** A coin: gold "H" for heads, silver "T" for tails, dashed outline when blank. */
public class CoinView extends View {
    /** Tests turn animation off. It is also off when the system's animator scale is 0. */
    static boolean animationsEnabled = true;

    private Boolean face; // null = blank
    private float progress = 1f;
    private int halfTurns;
    private ValueAnimator anim;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint letter = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blank = new Paint(Paint.ANTI_ALIAS_FLAG);

    public CoinView(Context c) {
        this(c, null);
    }

    public CoinView(Context c, AttributeSet attrs) {
        super(c, attrs);
        rim.setStyle(Paint.Style.STROKE);
        ring.setStyle(Paint.Style.STROKE);
        letter.setTextAlign(Paint.Align.CENTER);
        letter.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        letter.setColor(c.getColor(R.color.on_accent));
        blank.setStyle(Paint.Style.STROKE);
        blank.setColor(c.getColor(R.color.text_secondary));
        setFace(null);
    }

    static boolean animating() {
        return animationsEnabled && ValueAnimator.areAnimatorsEnabled();
    }

    public Boolean face() {
        return face;
    }

    public void setFace(Boolean heads) {
        if (anim != null) anim.cancel();
        anim = null;
        progress = 1f;
        face = heads;
        setContentDescription(heads == null ? "No coin yet" : heads ? "Heads" : "Tails");
        invalidate();
    }

    /** Faded: the coin the player didn't keep. */
    public void setDim(boolean dim) {
        setAlpha(dim ? 0.3f : 1f);
    }

    /** Spins and lands on the given face, then runs done (at once if animation is off). */
    public void flipTo(boolean heads, long durationMs, Runnable done) {
        setFace(heads);
        if (!animating() || durationMs <= 0) {
            if (done != null) done.run();
            return;
        }
        halfTurns = 6;
        progress = 0f;
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(durationMs);
        anim.setInterpolator(new DecelerateInterpolator(1.2f));
        anim.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                progress = 1f;
                invalidate();
                if (!cancelled && done != null) done.run();
            }
        });
        anim.start();
    }

    public boolean isSpinning() {
        return anim != null && anim.isRunning();
    }

    /** Jumps to the end of the spin. */
    public void skip() {
        if (anim != null && anim.isRunning()) anim.end();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float r = Math.min(w, h) / 2f * 0.86f;
        blank.setStrokeWidth(r * 0.06f);
        blank.setPathEffect(new DashPathEffect(new float[]{r * 0.18f, r * 0.14f}, 0));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float r = Math.min(w, h) / 2f * 0.86f;
        float cx = w / 2f, cy = h / 2f;
        if (face == null) {
            canvas.drawCircle(cx, cy, r * 0.94f, blank);
            return;
        }
        boolean shown = face;
        float scaleX = 1f, dy = 0f;
        if (progress < 1f) {
            double turns = progress * halfTurns;
            scaleX = (float) Math.abs(Math.cos(turns * Math.PI));
            int segment = (int) Math.floor(turns + 0.5);
            if ((halfTurns - segment) % 2 != 0) shown = !shown;
            dy = (float) (-Math.sin(Math.PI * progress) * r * 0.35);
        }
        canvas.save();
        canvas.translate(cx, cy + dy);
        canvas.scale(Math.max(scaleX, 0.04f), 1f);
        int body = getContext().getColor(shown ? R.color.heads : R.color.tails);
        int edge = getContext().getColor(shown ? R.color.heads_rim : R.color.tails_rim);
        fill.setColor(body);
        canvas.drawCircle(0, 0, r, fill);
        rim.setColor(edge);
        rim.setStrokeWidth(r * 0.12f);
        canvas.drawCircle(0, 0, r - r * 0.06f, rim);
        ring.setColor(edge);
        ring.setStrokeWidth(r * 0.025f);
        canvas.drawCircle(0, 0, r * 0.74f, ring);
        letter.setTextSize(r * 0.95f);
        float base = -(letter.descent() + letter.ascent()) / 2f;
        canvas.drawText(shown ? "H" : "T", 0, base, letter);
        canvas.restore();
    }
}
