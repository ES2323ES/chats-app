package com.example.chats;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * אייקונים וקטוריים נקיים ומודרניים המצוירים בקוד (ללא תלויות חיצוניות).
 */
final class VectorIcons {

    static final int SETTINGS = 1;
    static final int INFO = 2;
    static final int REFRESH = 3;
    static final int SITES = 4;
    static final int EDIT = 5;
    static final int DELETE = 6;
    static final int SHARE = 7;
    static final int COPY = 8;
    static final int EXTERNAL = 9;
    static final int TEXT_SIZE = 10;
    static final int MOON = 11;
    static final int LOCK = 12;
    static final int SCREEN_SHIELD = 13;
    static final int BELL = 14;
    static final int TRASH = 15;
    static final int CLOSE = 16;
    static final int UPDATE = 17;
    static final int CHANGELOG = 18;
    static final int GUIDE = 19;
    static final int LICENSE = 20;
    static final int BUG = 21;

    private VectorIcons() {
    }

    static Drawable create(final int type, final int color, final int sizePx) {
        return new IconDrawable(type, color, sizePx);
    }

    private static final class IconDrawable extends Drawable {
        private final int type;
        private final int sizePx;
        private final Paint strokePaint;
        private final Paint fillPaint;
        private final RectF oval = new RectF();
        private final Path path = new Path();

        IconDrawable(int type, int color, int sizePx) {
            this.type = type;
            this.sizePx = sizePx;

            strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            strokePaint.setColor(color);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);

            fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            fillPaint.setColor(color);
            fillPaint.setStyle(Paint.Style.FILL);
        }

        @Override
        public int getIntrinsicWidth() {
            return sizePx;
        }

        @Override
        public int getIntrinsicHeight() {
            return sizePx;
        }

        @Override
        public void setAlpha(int alpha) {
            strokePaint.setAlpha(alpha);
            fillPaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            strokePaint.setColorFilter(colorFilter);
            fillPaint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        @SuppressWarnings("deprecation")
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            float side = Math.min(w, h);
            if (side <= 0f) {
                return;
            }
            float s = side / 24f;
            float ox = b.left + (w - side) * 0.5f;
            float oy = b.top + (h - side) * 0.5f;

            canvas.save();
            canvas.translate(ox, oy);
            strokePaint.setStrokeWidth(1.9f * s);
            path.reset();

            switch (type) {
                case SETTINGS:
                    drawSettings(canvas, s);
                    break;
                case INFO:
                    drawInfo(canvas, s);
                    break;
                case REFRESH:
                    drawRefresh(canvas, s);
                    break;
                case SITES:
                    drawSites(canvas, s);
                    break;
                case EDIT:
                    drawEdit(canvas, s);
                    break;
                case DELETE:
                case CLOSE:
                    drawClose(canvas, s);
                    break;
                case SHARE:
                    drawShare(canvas, s);
                    break;
                case COPY:
                    drawCopy(canvas, s);
                    break;
                case EXTERNAL:
                    drawExternal(canvas, s);
                    break;
                case TEXT_SIZE:
                    drawTextSize(canvas, s);
                    break;
                case MOON:
                    drawMoon(canvas, s);
                    break;
                case LOCK:
                    drawLock(canvas, s);
                    break;
                case SCREEN_SHIELD:
                    drawScreenShield(canvas, s);
                    break;
                case BELL:
                    drawBell(canvas, s);
                    break;
                case TRASH:
                    drawTrash(canvas, s);
                    break;
                case UPDATE:
                    drawUpdate(canvas, s);
                    break;
                case CHANGELOG:
                    drawChangelog(canvas, s);
                    break;
                case GUIDE:
                    drawGuide(canvas, s);
                    break;
                case LICENSE:
                    drawLicense(canvas, s);
                    break;
                case BUG:
                    drawBug(canvas, s);
                    break;
                default:
                    break;
            }
            canvas.restore();
        }

        private void drawSettings(Canvas c, float s) {
            c.drawCircle(12f * s, 12f * s, 3.2f * s, strokePaint);
            c.drawCircle(12f * s, 12f * s, 7.2f * s, strokePaint);
            for (int i = 0; i < 8; i++) {
                double ang = Math.toRadians(i * 45.0);
                float x1 = 12f + (float) Math.cos(ang) * 7.4f;
                float y1 = 12f + (float) Math.sin(ang) * 7.4f;
                float x2 = 12f + (float) Math.cos(ang) * 9.8f;
                float y2 = 12f + (float) Math.sin(ang) * 9.8f;
                c.drawLine(x1 * s, y1 * s, x2 * s, y2 * s, strokePaint);
            }
        }

        private void drawInfo(Canvas c, float s) {
            c.drawCircle(12f * s, 12f * s, 9f * s, strokePaint);
            c.drawCircle(12f * s, 8.2f * s, 1.1f * s, fillPaint);
            c.drawLine(12f * s, 11.4f * s, 12f * s, 16.5f * s, strokePaint);
        }

        private void drawRefresh(Canvas c, float s) {
            oval.set(4.5f * s, 4.5f * s, 19.5f * s, 19.5f * s);
            path.addArc(oval, -50f, 295f);
            c.drawPath(path, strokePaint);

            Path arrow = new Path();
            arrow.moveTo(15.2f * s, 3.6f * s);
            arrow.lineTo(18.6f * s, 6.2f * s);
            arrow.lineTo(14.8f * s, 8.8f * s);
            c.drawPath(arrow, strokePaint);
        }

        private void drawSites(Canvas c, float s) {
            oval.set(3.5f * s, 3.5f * s, 10.5f * s, 10.5f * s);
            c.drawRoundRect(oval, 2f * s, 2f * s, strokePaint);
            oval.set(13.5f * s, 3.5f * s, 20.5f * s, 10.5f * s);
            c.drawRoundRect(oval, 2f * s, 2f * s, strokePaint);
            oval.set(3.5f * s, 13.5f * s, 10.5f * s, 20.5f * s);
            c.drawRoundRect(oval, 2f * s, 2f * s, strokePaint);
            oval.set(13.5f * s, 13.5f * s, 20.5f * s, 20.5f * s);
            c.drawRoundRect(oval, 2f * s, 2f * s, strokePaint);
        }

        private void drawEdit(Canvas c, float s) {
            path.moveTo(4f * s, 20f * s);
            path.lineTo(5.2f * s, 15.2f * s);
            path.lineTo(16.6f * s, 3.8f * s);
            path.lineTo(20.2f * s, 7.4f * s);
            path.lineTo(8.8f * s, 18.8f * s);
            path.close();
            c.drawPath(path, strokePaint);
            c.drawLine(14.2f * s, 6.2f * s, 17.8f * s, 9.8f * s, strokePaint);
        }

        private void drawClose(Canvas c, float s) {
            c.drawLine(6.2f * s, 6.2f * s, 17.8f * s, 17.8f * s, strokePaint);
            c.drawLine(17.8f * s, 6.2f * s, 6.2f * s, 17.8f * s, strokePaint);
        }

        private void drawShare(Canvas c, float s) {
            c.drawCircle(17.5f * s, 5.5f * s, 2.3f * s, strokePaint);
            c.drawCircle(6.5f * s, 12f * s, 2.3f * s, strokePaint);
            c.drawCircle(17.5f * s, 18.5f * s, 2.3f * s, strokePaint);
            c.drawLine(8.6f * s, 10.8f * s, 15.4f * s, 6.7f * s, strokePaint);
            c.drawLine(8.6f * s, 13.2f * s, 15.4f * s, 17.3f * s, strokePaint);
        }

        private void drawCopy(Canvas c, float s) {
            oval.set(8.5f * s, 8.5f * s, 19.5f * s, 20f * s);
            c.drawRoundRect(oval, 2.2f * s, 2.2f * s, strokePaint);
            path.moveTo(6f * s, 15.5f * s);
            path.lineTo(5.5f * s, 15.5f * s);
            path.quadTo(4.5f * s, 15.5f * s, 4.5f * s, 14.2f * s);
            path.lineTo(4.5f * s, 5.5f * s);
            path.quadTo(4.5f * s, 4.2f * s, 5.8f * s, 4.2f * s);
            path.lineTo(14.2f * s, 4.2f * s);
            path.quadTo(15.5f * s, 4.2f * s, 15.5f * s, 5.5f * s);
            path.lineTo(15.5f * s, 6f * s);
            c.drawPath(path, strokePaint);
        }

        private void drawExternal(Canvas c, float s) {
            path.moveTo(14f * s, 4.5f * s);
            path.lineTo(19.5f * s, 4.5f * s);
            path.lineTo(19.5f * s, 10f * s);
            c.drawPath(path, strokePaint);
            c.drawLine(11.5f * s, 12.5f * s, 19.2f * s, 4.8f * s, strokePaint);
            Path box = new Path();
            box.moveTo(11f * s, 5.5f * s);
            box.lineTo(6.5f * s, 5.5f * s);
            box.quadTo(4.5f * s, 5.5f * s, 4.5f * s, 7.5f * s);
            box.lineTo(4.5f * s, 17.5f * s);
            box.quadTo(4.5f * s, 19.5f * s, 6.5f * s, 19.5f * s);
            box.lineTo(16.5f * s, 19.5f * s);
            box.quadTo(18.5f * s, 19.5f * s, 18.5f * s, 17.5f * s);
            box.lineTo(18.5f * s, 13f * s);
            c.drawPath(box, strokePaint);
        }

        private void drawTextSize(Canvas c, float s) {
            c.drawLine(4f * s, 6.5f * s, 14f * s, 6.5f * s, strokePaint);
            c.drawLine(9f * s, 6.5f * s, 9f * s, 18.5f * s, strokePaint);
            c.drawLine(14f * s, 11.5f * s, 20f * s, 11.5f * s, strokePaint);
            c.drawLine(17f * s, 11.5f * s, 17f * s, 18.5f * s, strokePaint);
        }

        private void drawMoon(Canvas c, float s) {
            path.moveTo(19.2f * s, 14.8f * s);
            path.cubicTo(15.2f * s, 15.8f * s, 11.2f * s, 13.4f * s, 10.2f * s, 9.4f * s);
            path.cubicTo(9.7f * s, 7.4f * s, 10.2f * s, 5.4f * s, 11.3f * s, 3.9f * s);
            path.cubicTo(6.9f * s, 4.5f * s, 3.8f * s, 8.6f * s, 4.4f * s, 13.2f * s);
            path.cubicTo(5.1f * s, 17.9f * s, 9.5f * s, 21f * s, 14.2f * s, 20.1f * s);
            path.cubicTo(16.5f * s, 19.6f * s, 18.3f * s, 17.6f * s, 19.2f * s, 14.8f * s);
            path.close();
            c.drawPath(path, strokePaint);
        }

        private void drawLock(Canvas c, float s) {
            oval.set(5.5f * s, 10.5f * s, 18.5f * s, 20f * s);
            c.drawRoundRect(oval, 2.5f * s, 2.5f * s, strokePaint);
            oval.set(8.2f * s, 4.5f * s, 15.8f * s, 13f * s);
            path.addArc(oval, 180f, 180f);
            c.drawPath(path, strokePaint);
            c.drawCircle(12f * s, 15.2f * s, 1.1f * s, fillPaint);
        }

        private void drawScreenShield(Canvas c, float s) {
            path.moveTo(12f * s, 3.5f * s);
            path.lineTo(19f * s, 6.3f * s);
            path.lineTo(19f * s, 11.5f * s);
            path.cubicTo(19f * s, 16f * s, 15.8f * s, 19.2f * s, 12f * s, 20.5f * s);
            path.cubicTo(8.2f * s, 19.2f * s, 5f * s, 16f * s, 5f * s, 11.5f * s);
            path.lineTo(5f * s, 6.3f * s);
            path.close();
            c.drawPath(path, strokePaint);
            c.drawLine(9.5f * s, 12f * s, 11.4f * s, 13.9f * s, strokePaint);
            c.drawLine(11.4f * s, 13.9f * s, 15f * s, 9.8f * s, strokePaint);
        }

        private void drawBell(Canvas c, float s) {
            path.moveTo(6f * s, 16f * s);
            path.lineTo(6f * s, 10.5f * s);
            oval.set(6f * s, 4.5f * s, 18f * s, 16.5f * s);
            path.arcTo(oval, 180f, 180f);
            path.lineTo(18f * s, 16f * s);
            path.lineTo(19.5f * s, 17.5f * s);
            path.lineTo(4.5f * s, 17.5f * s);
            path.close();
            c.drawPath(path, strokePaint);
            c.drawLine(10.3f * s, 20f * s, 13.7f * s, 20f * s, strokePaint);
        }

        private void drawTrash(Canvas c, float s) {
            c.drawLine(4.5f * s, 6.5f * s, 19.5f * s, 6.5f * s, strokePaint);
            c.drawLine(9f * s, 4f * s, 15f * s, 4f * s, strokePaint);
            path.moveTo(6.5f * s, 6.5f * s);
            path.lineTo(7.5f * s, 19.5f * s);
            path.lineTo(16.5f * s, 19.5f * s);
            path.lineTo(17.5f * s, 6.5f * s);
            c.drawPath(path, strokePaint);
            c.drawLine(10.3f * s, 10.2f * s, 10.6f * s, 16.2f * s, strokePaint);
            c.drawLine(13.7f * s, 10.2f * s, 13.4f * s, 16.2f * s, strokePaint);
        }

        private void drawUpdate(Canvas c, float s) {
            c.drawLine(12f * s, 4f * s, 12f * s, 14.5f * s, strokePaint);
            path.moveTo(8f * s, 10.8f * s);
            path.lineTo(12f * s, 14.8f * s);
            path.lineTo(16f * s, 10.8f * s);
            c.drawPath(path, strokePaint);
            Path tray = new Path();
            tray.moveTo(5f * s, 15.5f * s);
            tray.lineTo(5f * s, 18.8f * s);
            tray.lineTo(19f * s, 18.8f * s);
            tray.lineTo(19f * s, 15.5f * s);
            c.drawPath(tray, strokePaint);
        }

        private void drawChangelog(Canvas c, float s) {
            oval.set(4.5f * s, 4f * s, 19.5f * s, 20f * s);
            c.drawRoundRect(oval, 2.5f * s, 2.5f * s, strokePaint);
            c.drawLine(8f * s, 9f * s, 16f * s, 9f * s, strokePaint);
            c.drawLine(8f * s, 12.5f * s, 16f * s, 12.5f * s, strokePaint);
            c.drawLine(8f * s, 16f * s, 13f * s, 16f * s, strokePaint);
        }

        private void drawGuide(Canvas c, float s) {
            path.moveTo(12f * s, 6f * s);
            path.quadTo(8f * s, 4.5f * s, 4f * s, 5.8f * s);
            path.lineTo(4f * s, 18.5f * s);
            path.quadTo(8f * s, 17.2f * s, 12f * s, 18.8f * s);
            path.quadTo(16f * s, 17.2f * s, 20f * s, 18.5f * s);
            path.lineTo(20f * s, 5.8f * s);
            path.quadTo(16f * s, 4.5f * s, 12f * s, 6f * s);
            c.drawPath(path, strokePaint);
            c.drawLine(12f * s, 6f * s, 12f * s, 18.8f * s, strokePaint);
        }

        private void drawLicense(Canvas c, float s) {
            oval.set(5f * s, 3.8f * s, 19f * s, 20.2f * s);
            c.drawRoundRect(oval, 2.4f * s, 2.4f * s, strokePaint);
            c.drawCircle(12f * s, 10.2f * s, 2.6f * s, strokePaint);
            c.drawLine(8.5f * s, 16.2f * s, 15.5f * s, 16.2f * s, strokePaint);
        }

        private void drawBug(Canvas c, float s) {
            path.moveTo(12f * s, 4f * s);
            path.lineTo(20f * s, 19f * s);
            path.lineTo(4f * s, 19f * s);
            path.close();
            c.drawPath(path, strokePaint);
            c.drawLine(12f * s, 9.5f * s, 12f * s, 13.8f * s, strokePaint);
            c.drawCircle(12f * s, 16.4f * s, 0.9f * s, fillPaint);
        }
    }
}
