package com.xlxyvergil.xlverswarframe.client;

/** GUI units only. The inventory title starts at x=97, the portrait ends at x=75. */
final class EntryPosition {
    static final int SIZE = 14;
    static final Point DEFAULT = new Point(0, 0);
    record Point(int x, int y) {}
    record Panel(int left, int top, int width, int height, int size, boolean fixed) {
        Panel(int left, int top, int width, int height, int size) {
            this(left, top, width, height, size, false);
        }
        Point display(Point offset) {
            // Creative portrait: right edge x=105, top y=6. Ignore survival preferences.
            if (fixed) return new Point(clamp(left + 105 - size, width), clamp(top + 6, height));
            return new Point(clamp(left + 78 + offset.x, width), clamp(top + 2 + offset.y, height));
        }
        Point relative(Point point) { return new Point(point.x - left - 78, point.y - top - 2); }
        private int clamp(int value, int limit) { return Math.max(0, Math.min(limit - size, value)); }
    }

    static int parse(String value) {
        try {
            int i = Integer.parseInt(value);
            return i >= -16384 && i <= 16384 ? i : 0;
        } catch (NumberFormatException e) { return 0; }
    }

    private Point saved = DEFAULT;
    private Point grip;
    private Point preview;
    void load(Point preference) { cancel(); saved = preference; }
    Point display(Panel panel) { return panel.display(dragging() ? preview : saved); }
    boolean dragging() { return grip != null; }
    void begin(Panel panel, int x, int y) {
        if (panel.fixed()) return;
        var origin = display(panel);
        grip = new Point(x - origin.x, y - origin.y);
        preview = panel.relative(origin);
    }
    void move(Panel panel, int x, int y) {
        if (dragging()) preview = panel.relative(new Point(x - grip.x, y - grip.y));
    }
    Point release(Panel panel, int x, int y) {
        if (!dragging()) return null;
        move(panel, x, y);
        load(panel.relative(display(panel)));
        return saved;
    }
    void cancel() { grip = preview = null; }
}
