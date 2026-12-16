package com.team24.blockmate.ui.building;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Draws the building on a Canvas. The geometry (projection, painter's sort, hit test) lives in the
 * pure-Java {@link IsoScene} / {@link IsoMath}; this class only scales it to fit and paints it.
 */
public class BuildingView extends View {

    /** Called with the unit number of the window the user tapped. */
    public interface OnUnitTapListener {
        void onUnitTapped(int unit);
    }

    private List<IsoScene.Face> faces = Collections.emptyList();
    private final List<Path> paths = new ArrayList<>();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint softGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float scale = 1;
    private float offsetX;
    private float offsetY;
    @Nullable
    private OnUnitTapListener listener;

    public BuildingView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        fill.setStyle(Paint.Style.FILL);
        glow.setStyle(Paint.Style.FILL);
        glow.setColor(IsoScene.WINDOW_MINE);
        glow.setMaskFilter(new BlurMaskFilter(10 * getResources().getDisplayMetrics().density,
                BlurMaskFilter.Blur.NORMAL));
        softGlow.setStyle(Paint.Style.FILL);
        softGlow.setColor(IsoScene.WINDOW_HOME);
        softGlow.setAlpha(150);
        softGlow.setMaskFilter(new BlurMaskFilter(6 * getResources().getDisplayMetrics().density,
                BlurMaskFilter.Blur.NORMAL));
        // BlurMaskFilter is only hardware accelerated from API 28; minSdk is 26.
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    /** @param litUnit the viewer's unit number, or 0 if they have none (the landlord) */
    public void setBuilding(int floors, int litUnit) {
        setBuilding(floors, litUnit, Collections.emptySet());
    }

    /** @param occupied other units with residents, drawn with a dimmer glow and tappable */
    public void setBuilding(int floors, int litUnit, Set<Integer> occupied) {
        faces = IsoScene.build(floors, litUnit, occupied);
        rebuildPaths();
        invalidate();
    }

    public void setOnUnitTapListener(@Nullable OnUnitTapListener listener) {
        this.listener = listener;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildPaths();
    }

    /** Fits the scene's bounding box into the view, centred, then turns each face into a Path. */
    private void rebuildPaths() {
        paths.clear();
        if (faces.isEmpty() || getWidth() == 0 || getHeight() == 0) {
            return;
        }
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (IsoScene.Face f : faces) {
            for (int i = 0; i < f.xs.length; i++) {
                minX = Math.min(minX, f.xs[i]);
                maxX = Math.max(maxX, f.xs[i]);
                minY = Math.min(minY, f.ys[i]);
                maxY = Math.max(maxY, f.ys[i]);
            }
        }
        float pad = 8 * getResources().getDisplayMetrics().density;
        scale = (float) Math.min((getWidth() - 2 * pad) / (maxX - minX), (getHeight() - 2 * pad) / (maxY - minY));
        offsetX = (float) ((getWidth() - (maxX - minX) * scale) / 2 - minX * scale);
        offsetY = (float) ((getHeight() - (maxY - minY) * scale) / 2 - minY * scale);

        for (IsoScene.Face f : faces) {
            Path path = new Path();
            path.moveTo(toScreenX(f.xs[0]), toScreenY(f.ys[0]));
            for (int i = 1; i < f.xs.length; i++) {
                path.lineTo(toScreenX(f.xs[i]), toScreenY(f.ys[i]));
            }
            path.close();
            paths.add(path);
        }
    }

    private float toScreenX(double x) {
        return (float) (x * scale + offsetX);
    }

    private float toScreenY(double y) {
        return (float) (y * scale + offsetY);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        // Faces are already sorted back to front, so drawing in order is the painter's algorithm.
        for (int i = 0; i < paths.size(); i++) {
            IsoScene.Face f = faces.get(i);
            if (f.color == IsoScene.WINDOW_MINE) {
                canvas.drawPath(paths.get(i), glow);
            } else if (f.color == IsoScene.WINDOW_HOME) {
                canvas.drawPath(paths.get(i), softGlow);
            }
            fill.setColor(f.color);
            canvas.drawPath(paths.get(i), fill);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            return true;
        }
        if (event.getAction() == MotionEvent.ACTION_UP) {
            // Invert the fit transform, then hit-test in scene coordinates.
            double x = (event.getX() - offsetX) / scale;
            double y = (event.getY() - offsetY) / scale;
            int unit = IsoScene.unitAt(faces, x, y);
            if (unit != 0 && listener != null) {
                performClick();
                listener.onUnitTapped(unit);
            }
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
