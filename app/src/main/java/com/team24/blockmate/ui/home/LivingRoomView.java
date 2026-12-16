package com.team24.blockmate.ui.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.team24.blockmate.ui.PersonColors;
import com.team24.blockmate.ui.home.FlatSceneModel.Slot;
import com.team24.blockmate.ui.home.FlatSceneModel.Tone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Home living room, drawn with Canvas only. Two pages side by side (page 1 "Our flat",
 * page 2 "Building board"); the parent HorizontalScrollView snaps between them.
 *
 * <p>Painter's order: wall and floor, window, boards and door, standing people, sofa, seated people,
 * pointers, then speech bubbles on top. Geometry and every measured string are prepared in
 * {@link #onSizeChanged} / {@link #setScene}; {@link #onDraw} allocates nothing. O(n) per frame
 * for n people.
 */
public class LivingRoomView extends View {

    /** Taps on a person open Settle up; taps on a notice board open Notices. */
    public interface OnSceneTapListener {
        void onPersonTapped(long personId);

        void onBoardTapped();
    }

    /** One figure with its text already localised by the caller. */
    public static final class Figure {
        final long personId;
        final Slot slot;
        final Tone tone;
        final String label;
        final String line;
        @Nullable
        final String extra;
        final boolean isViewer;
        final boolean movedOut;

        public Figure(long personId, Slot slot, Tone tone, String label, String line,
                      @Nullable String extra, boolean isViewer, boolean movedOut) {
            this.personId = personId;
            this.slot = slot;
            this.tone = tone;
            this.label = label;
            this.line = line;
            this.extra = extra;
            this.isViewer = isViewer;
            this.movedOut = movedOut;
        }
    }

    /** What the boards show. {@code title} null means no upcoming notice. */
    public static final class Board {
        final String smallHeading;
        @Nullable
        final String title;
        final String day;
        final String bigHeading;
        final String when;
        final String where;
        final boolean pizza;
        final List<String> notes;

        public Board(String smallHeading, @Nullable String title, String day, String bigHeading,
                     String when, String where, boolean pizza, List<String> notes) {
            this.smallHeading = smallHeading;
            this.title = title;
            this.day = day;
            this.bigHeading = bigHeading;
            this.when = when;
            this.where = where;
            this.pizza = pizza;
            this.notes = notes;
        }
    }

    private static final int WALL = 0xFFE9DCC9;
    private static final int BRICK = 0xFFD8C6AE;
    private static final int FLOOR = 0xFFB98A5E;
    private static final int PLANK = 0xFFA77A50;
    private static final int RUG = 0xFFF3EBDD;
    private static final int SOFA = 0xFF5B6B82;
    private static final int CUSHION = 0xFF6E7F97;
    private static final int WOOD = 0xFF9C6B3F;
    private static final int WOOD_DARK = 0xFF7A5230;
    private static final int PAPER = 0xFFFFF8E7;
    private static final int GLASS = 0xFFCFE3EA;
    private static final int RED = 0xFFC3553A;
    private static final int GREEN = 0xFF2A8C7C;
    private static final int GREY = 0xFF8A8F98;
    private static final int INK = 0xFF1E2530;
    private static final int SKIN = 0xFFF2D2B6;
    private static final int HAIR = 0xFF4A3B2F;
    private static final int PANTS = 0xFF3A4252;

    private final float d;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint limb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowed = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint bold = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint small = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();
    private final GestureDetector gestures;

    // Static scene geometry, rebuilt in onSizeChanged.
    private float w;   // one page
    private float h;
    private final Path bricks = new Path();
    private final Path planks = new Path();
    private final Path windowBars = new Path();
    private final Path light = new Path();
    private final Path doorPanels = new Path();
    private final Path pizzaSlices = new Path();
    private final RectF windowFrame = new RectF();
    private final RectF windowGlass = new RectF();
    private final RectF smallBoard = new RectF();
    private final RectF smallPaper = new RectF();
    private final RectF door = new RectF();
    private final RectF rug = new RectF();
    private final RectF sofaBack = new RectF();
    private final RectF sofaSeat = new RectF();
    private final RectF sofaBase = new RectF();
    private final RectF armLeft = new RectF();
    private final RectF armRight = new RectF();
    private final RectF bigBoard = new RectF();
    private final RectF bigInner = new RectF();
    private final RectF mainPaper = new RectF();
    private final RectF[] notePapers = {new RectF(), new RectF()};
    private float pizzaX;
    private float pizzaY;
    private float pizzaR;
    private float floorTop;

    // Scene content.
    private List<Figure> figures = Collections.emptyList();
    @Nullable
    private Board board;
    private float[] figX = new float[0];
    private float[] figHeadY = new float[0];
    private float[] figHeadR = new float[0];
    private boolean[] figSeated = new boolean[0];
    private RectF[] bubbleRect = new RectF[0];
    private RectF[] labelRect = new RectF[0];
    private RectF[] hitRect = new RectF[0];
    private Path[] tails = new Path[0];
    private String[] bubbleLine = new String[0];
    private String[] bubbleExtra = new String[0];
    private String[] labelText = new String[0];
    private String smallTitle = "";
    private String smallDay = "";
    @Nullable
    private StaticLayout bigTitle;
    private String bigWhen = "";
    private String bigWhere = "";
    private final String[] noteText = {"", ""};

    @Nullable
    private OnSceneTapListener listener;

    public LivingRoomView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        d = getResources().getDisplayMetrics().density;
        float sp = getResources().getDisplayMetrics().scaledDensity;
        fill.setStyle(Paint.Style.FILL);
        stroke.setStyle(Paint.Style.STROKE);
        limb.setStyle(Paint.Style.STROKE);
        limb.setStrokeCap(Paint.Cap.ROUND);
        shadowed.setStyle(Paint.Style.FILL);
        shadowed.setColor(Color.WHITE);
        shadowed.setShadowLayer(3 * d, 0, 1.5f * d, 0x40000000);
        text.setColor(INK);
        text.setTextSize(12.5f * sp);
        bold.setColor(INK);
        bold.setTextSize(15 * sp);
        bold.setTypeface(Typeface.DEFAULT_BOLD);
        small.setColor(GREY);
        small.setTextSize(11 * sp);
        // Shadow layers need a software layer below API 28 (minSdk is 26).
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(@NonNull MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(@NonNull MotionEvent e) {
                return handleTap(e.getX(), e.getY());
            }
        });
    }

    public void setOnSceneTapListener(@Nullable OnSceneTapListener listener) {
        this.listener = listener;
    }

    public void setScene(List<Figure> newFigures, Board newBoard) {
        figures = new ArrayList<>(newFigures);
        board = newBoard;
        int n = figures.size();
        figX = new float[n];
        figHeadY = new float[n];
        figHeadR = new float[n];
        figSeated = new boolean[n];
        bubbleRect = new RectF[n];
        labelRect = new RectF[n];
        hitRect = new RectF[n];
        tails = new Path[n];
        bubbleLine = new String[n];
        bubbleExtra = new String[n];
        labelText = new String[n];
        for (int i = 0; i < n; i++) {
            bubbleRect[i] = new RectF();
            labelRect[i] = new RectF();
            hitRect[i] = new RectF();
            tails[i] = new Path();
        }
        layoutContent();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        // Two pages, each as wide as the screen; the scroll view shows one at a time.
        int page = getResources().getDisplayMetrics().widthPixels;
        setMeasuredDimension(page * 2, resolveSize((int) (450 * d), heightSpec));
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldW, int oldH) {
        super.onSizeChanged(width, height, oldW, oldH);
        w = width / 2f;
        h = height;
        layoutRoom();
        layoutContent();
    }

    private void layoutRoom() {
        floorTop = 0.70f * h;
        bricks.reset();
        float row = 22 * d;
        int r = 0;
        for (float y = row; y < floorTop; y += row, r++) {
            bricks.moveTo(0, y);
            bricks.lineTo(2 * w, y);
            float offset = (r % 2 == 0) ? 0 : 27 * d;
            for (float x = offset; x < 2 * w; x += 54 * d) {
                bricks.moveTo(x, y);
                bricks.lineTo(x, y - row);
            }
        }
        planks.reset();
        for (float y = floorTop + 18 * d; y < h; y += 18 * d) {
            planks.moveTo(0, y);
            planks.lineTo(2 * w, y);
        }

        windowFrame.set(0.05f * w, 0.06f * h, 0.27f * w, 0.36f * h);
        windowGlass.set(windowFrame.left + 5 * d, windowFrame.top + 5 * d,
                windowFrame.right - 5 * d, windowFrame.bottom - 5 * d);
        windowBars.reset();
        windowBars.moveTo(windowGlass.centerX(), windowGlass.top);
        windowBars.lineTo(windowGlass.centerX(), windowGlass.bottom);
        windowBars.moveTo(windowGlass.left, windowGlass.centerY());
        windowBars.lineTo(windowGlass.right, windowGlass.centerY());
        light.reset();
        light.moveTo(windowGlass.left, windowGlass.bottom);
        light.lineTo(windowGlass.right, windowGlass.bottom);
        light.lineTo(windowGlass.right + 0.20f * w, h);
        light.lineTo(windowGlass.left + 0.05f * w, h);
        light.close();

        smallBoard.set(0.58f * w, 0.04f * h, 0.95f * w, 0.155f * h);
        smallPaper.set(smallBoard.left + 5 * d, smallBoard.top + 5 * d,
                smallBoard.right - 5 * d, smallBoard.bottom - 5 * d);
        door.set(0.80f * w, 0.24f * h, 0.97f * w, floorTop);
        doorPanels.reset();
        doorPanels.addRect(door.left + 6 * d, door.top + 8 * d, door.right - 6 * d, door.centerY() - 4 * d,
                Path.Direction.CW);
        doorPanels.addRect(door.left + 6 * d, door.centerY() + 4 * d, door.right - 6 * d, door.bottom - 8 * d,
                Path.Direction.CW);

        rug.set(0.10f * w, 0.79f * h, 0.80f * w, 0.97f * h);
        sofaBack.set(0.18f * w, 0.50f * h, 0.70f * w, 0.66f * h);
        sofaSeat.set(0.19f * w, 0.62f * h, 0.69f * w, 0.71f * h);
        sofaBase.set(0.17f * w, 0.69f * h, 0.71f * w, 0.78f * h);
        armLeft.set(0.14f * w, 0.57f * h, 0.21f * w, 0.78f * h);
        armRight.set(0.67f * w, 0.57f * h, 0.74f * w, 0.78f * h);

        bigBoard.set(w + 0.06f * w, 0.05f * h, w + 0.94f * w, 0.67f * h);
        bigInner.set(bigBoard.left + 9 * d, bigBoard.top + 9 * d, bigBoard.right - 9 * d, bigBoard.bottom - 9 * d);
        mainPaper.set(w + 0.12f * w, 0.10f * h, w + 0.88f * w, 0.43f * h);
        notePapers[0].set(w + 0.12f * w, 0.47f * h, w + 0.48f * w, 0.62f * h);
        notePapers[1].set(w + 0.52f * w, 0.47f * h, w + 0.88f * w, 0.62f * h);
        pizzaR = Math.min(0.12f * w, 0.13f * h);
        pizzaX = mainPaper.left + 0.05f * w + pizzaR;
        pizzaY = mainPaper.centerY();
        pizzaSlices.reset();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * i / 3;
            pizzaSlices.moveTo(pizzaX, pizzaY);
            pizzaSlices.lineTo(pizzaX + (float) Math.cos(a) * pizzaR * 0.86f,
                    pizzaY + (float) Math.sin(a) * pizzaR * 0.86f);
        }
    }

    /** Places figures, measures and ellipsises every string, and assigns bubbles to rows. */
    private void layoutContent() {
        if (w <= 0) return;
        int n = figures.size();
        float maxBubble = 0.46f * w;
        float lowerBottom = 0.455f * h;
        float upperBottom = 0.30f * h;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Figure f = figures.get(i);
            float x;
            boolean seated = f.slot == Slot.SEAT_1 || f.slot == Slot.SEAT_2;
            switch (f.slot) {
                case SEAT_1: x = 0.32f * w; break;
                case SEAT_2: x = 0.56f * w; break;
                case STAND_1: x = 0.085f * w; break;
                case STAND_2: x = 0.765f * w; break;
                default: x = 0.885f * w; break;
            }
            figX[i] = x;
            figSeated[i] = seated;
            figHeadR[i] = (seated ? 13 : 14.5f) * d;
            float feet = f.slot == Slot.DOOR ? 0.80f * h : 0.83f * h;
            figHeadY[i] = seated ? 0.64f * h - 34 * d - figHeadR[i] : feet - 86 * d - figHeadR[i];

            labelText[i] = TextUtils.ellipsize(f.label, small, 0.30f * w, TextUtils.TruncateAt.END).toString();
            float lw = small.measureText(labelText[i]) + 14 * d;
            float ly = seated ? 0.84f * h : feet + 6 * d;
            labelRect[i].set(x - lw / 2, ly, x + lw / 2, ly + 18 * d);
            clampToPage(labelRect[i], 0);

            float textMax = maxBubble - 30 * d;
            bubbleLine[i] = TextUtils.ellipsize(f.line, text, textMax, TextUtils.TruncateAt.END).toString();
            bubbleExtra[i] = f.extra == null ? null
                    : TextUtils.ellipsize(f.extra, small, textMax, TextUtils.TruncateAt.END).toString();
            float bw = Math.max(text.measureText(bubbleLine[i]),
                    bubbleExtra[i] == null ? 0 : small.measureText(bubbleExtra[i])) + 30 * d;
            float bh = bubbleExtra[i] == null ? 28 * d : 42 * d;
            bubbleRect[i].set(x - bw / 2, 0, x + bw / 2, bh);
            clampToPage(bubbleRect[i], 0);
            order.add(i);
        }
        // Left to right, put each bubble in the lower row unless it would overlap one already there.
        Collections.sort(order, (a, b) -> Float.compare(figX[a], figX[b]));
        float lowerEdge = -1;
        float upperEdge = -1;
        for (int i : order) {
            RectF b = bubbleRect[i];
            float bh = b.height();
            boolean lowerFree = b.left > lowerEdge + 4 * d;
            boolean upperFree = b.left > upperEdge + 4 * d;
            boolean useLower = lowerFree || (!upperFree && lowerEdge - b.left <= upperEdge - b.left);
            if (useLower) {
                b.set(b.left, lowerBottom - bh, b.right, lowerBottom);
                lowerEdge = b.right;
            } else {
                b.set(b.left, upperBottom - bh, b.right, upperBottom);
                upperEdge = b.right;
            }
            float tipX = Math.max(b.left + 12 * d, Math.min(b.right - 12 * d, figX[i]));
            tails[i].reset();
            tails[i].moveTo(tipX - 6 * d, b.bottom - 1);
            tails[i].lineTo(tipX + 6 * d, b.bottom - 1);
            tails[i].lineTo(tipX, b.bottom + 7 * d);
            tails[i].close();
            float top = Math.min(b.top, figHeadY[i] - figHeadR[i]);
            hitRect[i].set(Math.min(b.left, figX[i] - 26 * d), top,
                    Math.max(b.right, figX[i] + 26 * d), labelRect[i].bottom);
        }

        if (board != null) {
            float boardText = smallPaper.width() - 16 * d;
            smallTitle = board.title == null ? board.smallHeading
                    : TextUtils.ellipsize(board.title, text, boardText, TextUtils.TruncateAt.END).toString();
            smallDay = board.title == null ? "" : board.smallHeading + " " + board.day;
            float bigTextW = mainPaper.right - 12 * d - (pizzaX + pizzaR + 14 * d);
            String title = board.title == null ? board.bigHeading : board.title;
            bigTitle = StaticLayout.Builder.obtain(title, 0, title.length(), bold, (int) Math.max(10, bigTextW))
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(3)
                    .setEllipsize(TextUtils.TruncateAt.END).build();
            bigWhen = TextUtils.ellipsize(board.when, text, bigTextW, TextUtils.TruncateAt.END).toString();
            bigWhere = TextUtils.ellipsize(board.where, small, bigTextW, TextUtils.TruncateAt.END).toString();
            for (int i = 0; i < 2; i++) {
                String note = i < board.notes.size() ? board.notes.get(i) : "";
                noteText[i] = TextUtils.ellipsize(note, small, notePapers[i].width() - 14 * d,
                        TextUtils.TruncateAt.END).toString();
            }
        }
    }

    private void clampToPage(RectF r, float pageLeft) {
        float min = pageLeft + 6 * d;
        float max = pageLeft + w - 6 * d;
        if (r.left < min) r.offset(min - r.left, 0);
        if (r.right > max) r.offset(max - r.right, 0);
    }

    @Override
    protected void onDraw(@NonNull Canvas c) {
        super.onDraw(c);
        if (w <= 0) return;
        drawRoom(c);
        drawBoards(c);
        // Standing and door figures first so the sofa sits in front of anyone behind it.
        for (int i = 0; i < figures.size(); i++) if (!figSeated[i]) drawFigure(c, i);
        drawSofa(c);
        for (int i = 0; i < figures.size(); i++) if (figSeated[i]) drawFigure(c, i);
        for (int i = 0; i < figures.size(); i++) drawBubble(c, i);
    }

    private void drawRoom(Canvas c) {
        fill.setColor(WALL);
        c.drawRect(0, 0, 2 * w, floorTop, fill);
        stroke.setColor(BRICK);
        stroke.setStrokeWidth(1.2f * d);
        c.drawPath(bricks, stroke);
        fill.setColor(FLOOR);
        c.drawRect(0, floorTop, 2 * w, h, fill);
        stroke.setColor(PLANK);
        c.drawPath(planks, stroke);
        fill.setColor(0x33FFF3C4);
        c.drawPath(light, fill);
        fill.setColor(Color.WHITE);
        c.drawRoundRect(windowFrame, 4 * d, 4 * d, fill);
        fill.setColor(GLASS);
        c.drawRect(windowGlass, fill);
        stroke.setColor(Color.WHITE);
        stroke.setStrokeWidth(4 * d);
        c.drawPath(windowBars, stroke);
        fill.setColor(RUG);
        c.drawOval(rug, fill);
        fill.setColor(0xFF8B5E3C);
        c.drawRoundRect(door, 3 * d, 3 * d, fill);
        stroke.setColor(0xFF6E4A2E);
        stroke.setStrokeWidth(2 * d);
        c.drawPath(doorPanels, stroke);
        fill.setColor(0xFFE1C16E);
        c.drawCircle(door.left + 11 * d, door.centerY(), 3.5f * d, fill);
    }

    private void drawBoards(Canvas c) {
        // Page 1: small board with the next event.
        fill.setColor(WOOD_DARK);
        c.drawRoundRect(smallBoard, 4 * d, 4 * d, fill);
        fill.setColor(PAPER);
        c.drawRect(smallPaper, fill);
        fill.setColor(RED);
        c.drawCircle(smallPaper.centerX(), smallPaper.top + 4 * d, 3 * d, fill);
        small.setColor(GREEN);
        c.drawText(smallDay, smallPaper.left + 8 * d, smallPaper.top + 17 * d, small);
        small.setColor(GREY);
        c.drawText(smallTitle, smallPaper.left + 8 * d, smallPaper.top + 34 * d, text);

        // Page 2: the large building board.
        fill.setColor(WOOD_DARK);
        c.drawRoundRect(bigBoard, 8 * d, 8 * d, fill);
        fill.setColor(WOOD);
        c.drawRoundRect(bigInner, 5 * d, 5 * d, fill);
        c.drawRoundRect(mainPaper, 4 * d, 4 * d, shadowed);
        fill.setColor(RED);
        c.drawCircle(mainPaper.centerX(), mainPaper.top + 6 * d, 4.5f * d, fill);
        if (board != null && board.pizza) {
            drawPizza(c);
        } else {
            drawCalendar(c);
        }
        float tx = pizzaX + pizzaR + 14 * d;
        float ty = mainPaper.top + 22 * d;
        small.setColor(GREEN);
        c.drawText(board == null ? "" : board.bigHeading, tx, ty, small);
        small.setColor(GREY);
        if (bigTitle != null) {
            c.save();
            c.translate(tx, ty + 6 * d);
            bigTitle.draw(c);
            c.restore();
            ty += 6 * d + bigTitle.getHeight() + 18 * d;
        }
        c.drawText(bigWhen, tx, ty, text);
        c.drawText(bigWhere, tx, ty + 17 * d, small);
        for (int i = 0; i < 2; i++) {
            if (noteText[i].isEmpty()) continue;
            c.drawRoundRect(notePapers[i], 3 * d, 3 * d, shadowed);
            fill.setColor(i == 0 ? GREEN : 0xFF4F6DB8);
            c.drawCircle(notePapers[i].centerX(), notePapers[i].top + 5 * d, 3.5f * d, fill);
            c.drawText(noteText[i], notePapers[i].left + 7 * d, notePapers[i].centerY() + 6 * d, small);
        }
    }

    private void drawPizza(Canvas c) {
        fill.setColor(0xFFE1A95F);
        c.drawCircle(pizzaX, pizzaY, pizzaR, fill);
        fill.setColor(RED);
        c.drawCircle(pizzaX, pizzaY, pizzaR * 0.86f, fill);
        fill.setColor(0xFFF6D47A);
        c.drawCircle(pizzaX, pizzaY, pizzaR * 0.78f, fill);
        stroke.setColor(0xFFE1A95F);
        stroke.setStrokeWidth(2 * d);
        c.drawPath(pizzaSlices, stroke);
        fill.setColor(0xFFB2402B);
        float p = pizzaR * 0.45f;
        c.drawCircle(pizzaX, pizzaY - p, pizzaR * 0.11f, fill);
        c.drawCircle(pizzaX + p * 0.95f, pizzaY - p * 0.3f, pizzaR * 0.11f, fill);
        c.drawCircle(pizzaX + p * 0.6f, pizzaY + p * 0.8f, pizzaR * 0.11f, fill);
        c.drawCircle(pizzaX - p * 0.6f, pizzaY + p * 0.8f, pizzaR * 0.11f, fill);
        c.drawCircle(pizzaX - p * 0.95f, pizzaY - p * 0.3f, pizzaR * 0.11f, fill);
    }

    private void drawCalendar(Canvas c) {
        tmp.set(pizzaX - pizzaR * 0.8f, pizzaY - pizzaR * 0.7f, pizzaX + pizzaR * 0.8f, pizzaY + pizzaR * 0.8f);
        fill.setColor(Color.WHITE);
        c.drawRoundRect(tmp, 6 * d, 6 * d, fill);
        stroke.setColor(GREY);
        stroke.setStrokeWidth(2 * d);
        c.drawRoundRect(tmp, 6 * d, 6 * d, stroke);
        fill.setColor(RED);
        c.drawRect(tmp.left, tmp.top, tmp.right, tmp.top + pizzaR * 0.4f, fill);
    }

    private void drawSofa(Canvas c) {
        fill.setColor(SOFA);
        c.drawRoundRect(sofaBack, 18 * d, 18 * d, fill);
        c.drawRoundRect(sofaBase, 8 * d, 8 * d, fill);
        fill.setColor(CUSHION);
        float mid = sofaSeat.centerX();
        tmp.set(sofaSeat.left, sofaSeat.top, mid - 2 * d, sofaSeat.bottom);
        c.drawRoundRect(tmp, 8 * d, 8 * d, fill);
        tmp.set(mid + 2 * d, sofaSeat.top, sofaSeat.right, sofaSeat.bottom);
        c.drawRoundRect(tmp, 8 * d, 8 * d, fill);
        fill.setColor(SOFA);
        c.drawRoundRect(armLeft, 10 * d, 10 * d, fill);
        c.drawRoundRect(armRight, 10 * d, 10 * d, fill);
        fill.setColor(WOOD_DARK);
        c.drawRect(sofaBase.left + 8 * d, sofaBase.bottom, sofaBase.left + 14 * d, sofaBase.bottom + 6 * d, fill);
        c.drawRect(sofaBase.right - 14 * d, sofaBase.bottom, sofaBase.right - 8 * d, sofaBase.bottom + 6 * d, fill);
    }

    private void drawFigure(Canvas c, int i) {
        Figure f = figures.get(i);
        float x = figX[i];
        float r = figHeadR[i];
        float hy = figHeadY[i];
        int shirt = PersonColors.forPerson(f.personId);
        if (f.movedOut) c.saveLayerAlpha(hitRect[i], 128);
        limb.setStrokeWidth(5.5f * d);
        if (figSeated[i]) {
            float hip = 0.64f * h;
            limb.setColor(PANTS);
            float floorY = sofaBase.bottom + 3 * d;
            c.drawLine(x - 8 * d, sofaSeat.bottom - 2 * d, x - 9 * d, floorY, limb);
            c.drawLine(x + 8 * d, sofaSeat.bottom - 2 * d, x + 9 * d, floorY, limb);
            fill.setColor(INK);
            tmp.set(x - 16 * d, floorY - 3 * d, x - 5 * d, floorY + 3 * d);
            c.drawOval(tmp, fill);
            tmp.set(x + 5 * d, floorY - 3 * d, x + 16 * d, floorY + 3 * d);
            c.drawOval(tmp, fill);
            tmp.set(x - 15 * d, sofaSeat.top - 2 * d, x + 15 * d, sofaSeat.bottom);
            fill.setColor(PANTS);
            c.drawRoundRect(tmp, 6 * d, 6 * d, fill);
            tmp.set(x - 15 * d, hip - 34 * d, x + 15 * d, hip + 2 * d);
            fill.setColor(shirt);
            c.drawRoundRect(tmp, 11 * d, 11 * d, fill);
            limb.setColor(shirt);
            c.drawLine(x - 16 * d, hip - 26 * d, x - 12 * d, hip - 4 * d, limb);
            c.drawLine(x + 16 * d, hip - 26 * d, x + 12 * d, hip - 4 * d, limb);
        } else {
            float feet = hy + r + 86 * d;
            limb.setColor(PANTS);
            c.drawLine(x - 7 * d, feet - 46 * d, x - 7 * d, feet, limb);
            c.drawLine(x + 7 * d, feet - 46 * d, x + 7 * d, feet, limb);
            fill.setColor(INK);
            tmp.set(x - 15 * d, feet - 3 * d, x - 4 * d, feet + 3 * d);
            c.drawOval(tmp, fill);
            tmp.set(x + 4 * d, feet - 3 * d, x + 15 * d, feet + 3 * d);
            c.drawOval(tmp, fill);
            tmp.set(x - 16 * d, feet - 86 * d, x + 16 * d, feet - 42 * d);
            fill.setColor(shirt);
            c.drawRoundRect(tmp, 11 * d, 11 * d, fill);
            limb.setColor(shirt);
            c.drawLine(x - 17 * d, feet - 78 * d, x - 22 * d, feet - 52 * d, limb);
            c.drawLine(x + 17 * d, feet - 78 * d, x + 22 * d, feet - 52 * d, limb);
        }
        fill.setColor(SKIN);
        c.drawCircle(x, hy, r, fill);
        tmp.set(x - r - 1 * d, hy - r - 2 * d, x + r + 1 * d, hy + r * 0.6f);
        fill.setColor(HAIR);
        c.drawArc(tmp, 180, 180, true, fill);
        fill.setColor(INK);
        c.drawCircle(x - r * 0.36f, hy + r * 0.15f, 1.6f * d, fill);
        c.drawCircle(x + r * 0.36f, hy + r * 0.15f, 1.6f * d, fill);

        RectF lr = labelRect[i];
        fill.setColor(Color.WHITE);
        c.drawRoundRect(lr, 9 * d, 9 * d, fill);
        if (f.isViewer) {
            stroke.setColor(GREEN);
            stroke.setStrokeWidth(2 * d);
            c.drawRoundRect(lr, 9 * d, 9 * d, stroke);
        }
        small.setColor(f.isViewer ? GREEN : INK);
        c.drawText(labelText[i], lr.left + 7 * d, lr.bottom - 5 * d, small);
        small.setColor(GREY);
        if (f.movedOut) c.restore();
    }

    private void drawBubble(Canvas c, int i) {
        Figure f = figures.get(i);
        RectF b = bubbleRect[i];
        stroke.setColor(0x668A8F98);
        stroke.setStrokeWidth(1.2f * d);
        float tipX = Math.max(b.left + 12 * d, Math.min(b.right - 12 * d, figX[i]));
        float headTop = figHeadY[i] - figHeadR[i] - 3 * d;
        if (headTop > b.bottom + 9 * d) {
            c.drawLine(tipX, b.bottom + 7 * d, figX[i], headTop, stroke);
        }
        c.drawRoundRect(b, 12 * d, 12 * d, shadowed);
        c.drawPath(tails[i], shadowed);
        fill.setColor(f.tone == Tone.RED ? RED : f.tone == Tone.GREEN ? GREEN : GREY);
        float lineY = bubbleExtra[i] == null ? b.centerY() : b.top + 15 * d;
        c.drawCircle(b.left + 13 * d, lineY, 4 * d, fill);
        c.drawText(bubbleLine[i], b.left + 23 * d, lineY + 4.5f * d, text);
        if (bubbleExtra[i] != null) {
            c.drawText(bubbleExtra[i], b.left + 23 * d, b.top + 33 * d, small);
        }
    }

    private boolean handleTap(float x, float y) {
        if (listener == null) return false;
        for (int i = figures.size() - 1; i >= 0; i--) {
            if (hitRect[i].contains(x, y)) {
                listener.onPersonTapped(figures.get(i).personId);
                return true;
            }
        }
        if (smallBoard.contains(x, y) || bigBoard.contains(x, y)) {
            listener.onBoardTapped();
            return true;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // Horizontal drags are intercepted by the parent scroll view; we only see taps.
        return gestures.onTouchEvent(event) || super.onTouchEvent(event);
    }

    /** Page index (0 or 1) for a horizontal scroll offset. */
    public int pageFor(int scrollX) {
        return w > 0 && scrollX > w / 2 ? 1 : 0;
    }

    public int pageOffset(int page) {
        return (int) (page * w);
    }
}
