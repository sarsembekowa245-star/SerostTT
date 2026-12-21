package ru.serost.panel;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Line icons drawn on a 24-unit grid. */
final class Glyph extends Drawable {
    enum Kind { SLIDERS, CLOCK, CHAT, PLAY, DROP, MOON, GLOBE, TAG, LOGIN, PROFILE, ADD, OPEN, DOWN, UP, RIGHT }
    private final Kind kind;
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);

    Glyph(Kind kind, int color, int size) {
        this.kind = kind;
        setBounds(0, 0, size, size);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(1.8f);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setColor(color);
    }

    private void line(Canvas c, float... points) {
        for (int i = 2; i < points.length; i += 2)
            c.drawLine(points[i-2], points[i-1], points[i], points[i+1], pen);
    }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        c.save();
        c.translate(b.left, b.top);
        c.scale(b.width()/24f, b.height()/24f);
        Path path = new Path();
        switch (kind) {
            case CLOCK:
                c.drawCircle(12,12,9,pen); line(c,12,6,12,12,16,14); break;
            case CHAT:
                line(c,4,4,20,4,20,17,11,17,5,21,5,17,4,17,4,4);
                line(c,8,9,16,9); line(c,8,13,13,13); break;
            case PLAY:
                c.drawCircle(12,12,9,pen); line(c,10,8,16,12,10,16,10,8); break;
            case SLIDERS:
                line(c,3,7,6,7); line(c,12,7,21,7);
                line(c,3,17,12,17); line(c,18,17,21,17);
                c.drawCircle(9,7,3,pen); c.drawCircle(15,17,3,pen); break;
            case DROP:
                path.moveTo(12,2); path.cubicTo(10,5,5,10,5,14);
                path.cubicTo(5,23.5f,19,23.5f,19,14);
                path.cubicTo(19,10,14,5,12,2); path.close();
                path.moveTo(9,14); path.quadTo(9,17,12,17); break;
            case MOON:
                path.moveTo(10,3); path.cubicTo(-2,6,4,26,17,20);
                path.quadTo(20,18,21,15); path.cubicTo(13,18,6,10,10,3); break;
            case GLOBE:
                c.drawCircle(12,12,9,pen);
                c.drawOval(new RectF(8,3,16,21),pen); line(c,3,12,21,12); break;
            case TAG:
                line(c,10,4,6,20); line(c,18,4,14,20);
                line(c,4,9,21,9); line(c,3,15,20,15); break;
            case LOGIN:
                line(c,14,4,20,4,20,20,14,20);
                line(c,3,12,15,12); line(c,10,7,15,12,10,17); break;
            case PROFILE: case ADD:
                float x = kind == Kind.ADD ? 9 : 12;
                c.drawCircle(x,7,4,pen);
                path.moveTo(x-7,20); path.cubicTo(x-7,12,x+7,12,x+7,20);
                if (kind == Kind.ADD) { line(c,16,10,22,10); line(c,19,7,19,13); }
                break;
            case OPEN: line(c,5,19,19,5); line(c,7,5,19,5,19,17); break;
            case DOWN: line(c,6,9,12,15,18,9); break;
            case UP: line(c,6,15,12,9,18,15); break;
            case RIGHT: line(c,9,6,15,12,9,18); break;
        }
        c.drawPath(path,pen);
        c.restore();
    }

    @Override public void setAlpha(int alpha) { pen.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { pen.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
