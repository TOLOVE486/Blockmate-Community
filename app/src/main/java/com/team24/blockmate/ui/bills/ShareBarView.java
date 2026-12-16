package com.team24.blockmate.ui.bills;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.team24.blockmate.R;
import com.team24.blockmate.ui.PersonColors;
import com.team24.blockmate.util.Money;

import java.util.ArrayList;
import java.util.List;

/**
 * One horizontal bar split into each person's share of a bill, with a legend underneath.
 * Segment widths come from the exact cents, so the bar always fills completely with no rounding gap.
 */
public class ShareBarView extends View {

    /** One person's part of the bill. */
    public static final class Share {
        final long personId;
        final String name;
        final long cents;

        public Share(long personId, String name, long cents) {
            this.personId = personId;
            this.name = name;
            this.cents = cents;
        }
    }

    private final List<Share> shares = new ArrayList<>();
    private long total;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path clip = new Path();
    private final float density;

    public ShareBarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        text.setTextSize(14 * getResources().getDisplayMetrics().scaledDensity);
        text.setColor(ContextCompat.getColor(context, R.color.ink));
    }

    public void setShares(List<Share> newShares) {
        shares.clear();
        total = 0;
        for (Share s : newShares) {
            if (s.cents > 0) {
                shares.add(s);
                total += s.cents;
            }
        }
        StringBuilder description = new StringBuilder();
        for (Share s : shares) description.append(legend(s)).append(". ");
        setContentDescription(description.toString());
        requestLayout();
        invalidate();
    }

    private float barHeight() {
        return 22 * density;
    }

    private float lineHeight() {
        return 26 * density;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        float height = shares.isEmpty() ? 0 : barHeight() + 10 * density + shares.size() * lineHeight();
        setMeasuredDimension(width, (int) Math.ceil(height));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (shares.isEmpty() || total <= 0) return;
        float width = getWidth();
        float radius = barHeight() / 2;

        // Clip to a pill shape once, then draw square segments inside it.
        clip.reset();
        rect.set(0, 0, width, barHeight());
        clip.addRoundRect(rect, radius, radius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        long before = 0;
        for (Share s : shares) {
            float left = width * before / total;
            before += s.cents;
            float right = width * before / total;
            fill.setColor(PersonColors.forPerson(s.personId));
            canvas.drawRect(left, 0, right, barHeight(), fill);
        }
        canvas.restore();

        float y = barHeight() + 10 * density;
        float dot = 6 * density;
        for (Share s : shares) {
            float centre = y + lineHeight() / 2;
            fill.setColor(PersonColors.forPerson(s.personId));
            canvas.drawCircle(dot, centre, dot, fill);
            canvas.drawText(legend(s), dot * 2 + 8 * density, centre - (text.descent() + text.ascent()) / 2, text);
            y += lineHeight();
        }
    }

    private String legend(Share s) {
        long percent = Math.round(100.0 * s.cents / total);
        return getContext().getString(R.string.bills_share_bar_line, s.name, Money.format(s.cents), percent);
    }
}
