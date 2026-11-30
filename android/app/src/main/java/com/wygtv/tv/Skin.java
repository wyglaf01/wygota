package com.wygtv.tv;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;
import android.graphics.drawable.GradientDrawable;

/**
 * The shapes behind buttons, rows, tiles and panels, in the current Theme. One place for corner sizes, edges and the
 * Glass effect, so every screen looks the same.
 */
final class Skin {
    private Skin() { }

    /** A button or list row: a soft top-to-bottom fill with a thin edge; focused rows get the theme colour and a bronze edge. */
    static GradientDrawable button(MainActivity a, boolean focused) {
        if (Theme.cobaltMetal()) return new MetalPlate(a, focused);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, Theme.surface(focused));
        g.setCornerRadius(a.dp(12));
        g.setStroke(a.dp(focused ? 2 : 1), Theme.edge(focused));
        return g;
    }

    /** A home tile (and a focused guide cell): glass or solid when idle, polished bronze when focused. */
    static GradientDrawable tile(MainActivity a, boolean focused) {
        if (Theme.cobaltMetal()) return new MetalPlate(a, focused);
        GradientDrawable g;
        if (focused) {
            int alpha = Theme.glass ? 0xec : 0xff;
            g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Theme.alpha(Theme.TILE_A, alpha), Theme.alpha(Theme.TILE_B, alpha)});
        } else {
            g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, Theme.surface(false));
        }
        g.setCornerRadius(a.dp(14));
        g.setStroke(a.dp(focused ? 3 : 1), focused ? Theme.TILE_STROKE : Theme.edge(false));
        return g;
    }

    static void lift(MainActivity a, View view, boolean focused) {
        if (Theme.cobaltMetal()) view.setElevation(a.dp(focused ? 7 : 4));
    }

    private static final class MetalPlate extends GradientDrawable {
        private final Paint paint = new Paint();
        private final int edgeWidth;
        private final boolean focused;

        MetalPlate(MainActivity a, boolean focused) {
            super(Orientation.TOP_BOTTOM, Theme.surface(focused));
            this.focused = focused;
            edgeWidth = a.dp(1);
            setStroke(a.dp(focused ? 2 : 1), Theme.edge(focused));
        }

        @Override public void draw(Canvas canvas) {
            super.draw(canvas);
            Rect bounds = getBounds();
            int inset = focused ? 2 * edgeWidth : edgeWidth;
            paint.setStrokeWidth(edgeWidth);
            int line = 0;
            for (int y = bounds.top + inset + edgeWidth; y < bounds.bottom - inset; y += 2 * edgeWidth) {
                paint.setColor(line++ % 3 == 0 ? 0x15D0E1FF : 0x0D020923);
                canvas.drawLine(bounds.left + inset, y, bounds.right - inset, y, paint);
            }
            paint.setColor(0xA6A8C8FF);
            canvas.drawLine(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.top + inset, paint);
            paint.setColor(0xC0051036);
            canvas.drawLine(bounds.left + inset, bounds.bottom - inset, bounds.right - inset, bounds.bottom - inset, paint);
        }
    }

    /** A large panel (pop-ups, info boxes, the player banner). */
    static GradientDrawable panel(float dp, int radiusDp) {
        int[] fill = Theme.glass
                ? new int[]{Theme.alpha(Theme.mix(Theme.PANEL, 0xffffffff, 0.10f), 0xc8), Theme.alpha(Theme.BG, 0xd8)}
                : new int[]{Theme.PANEL, Theme.mix(Theme.PANEL, Theme.BG, 0.7f)};
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, fill);
        g.setCornerRadius(Theme.cobaltMetal() ? 0 : radiusDp * dp);
        g.setStroke(Math.round(Theme.glass ? dp : 2 * dp), Theme.glass ? Theme.edge(false) : Theme.STROKE);
        return g;
    }
}
