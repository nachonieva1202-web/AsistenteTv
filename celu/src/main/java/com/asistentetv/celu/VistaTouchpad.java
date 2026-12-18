package com.asistentetv.celu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/**
 * Superficie tactil al estilo MacBook: una sola placa blanca, limpia y sin texto.
 * Un dedo: mover. Toque: clic. Mantener: arrastrar.
 * Dos dedos: desplazar. Toque con dos dedos: clic derecho.
 * Tres dedos a los lados: flechas. Toque con tres dedos: OK.
 */
class VistaTouchpad extends View {

    interface Gestures {
        void onMove(float dxDp, float dyDp);
        void onScroll(float dxDp, float dyDp);
        void onClick();
        void onRightClick();
        void onDrag(boolean active);
        void onSwipeStep(int direction);
        void onThreeTap();
    }

    private final Gestures gestures;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private final float slop;

    private float startX, startY, lastX, lastY;
    private long downTime;
    private int maxFingers;
    private boolean moved, dragging;
    private float swipe;

    private static final float SWIPE_STEP_DP = 45;

    private final Runnable longPress = () -> {
        if (!moved && maxFingers == 1) {
            dragging = true;
            setDragging(true);
        }
    };

    VistaTouchpad(Context context, Gestures gestures) {
        super(context);
        this.gestures = gestures;
        density = getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        setLayerType(LAYER_TYPE_SOFTWARE, null); // necesario para la sombra suave
    }

    private void setDragging(boolean active) {
        gestures.onDrag(active);
        setPressed(active);
        invalidate();
    }

    private final RectF caja = new RectF();

    /** Superficie blanca tipo vidrio, sin textos: solo una placa limpia con un borde finito. */
    @Override protected void onDraw(Canvas canvas) {
        float m = 14 * density;
        float r = 26 * density;
        caja.set(m, m, getWidth() - m, getHeight() - m);

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(0xFFFFFFFF);
        paint.setShadowLayer(12 * density, 0, 4 * density, 0x40A92E63);
        canvas.drawRoundRect(caja, r, r, paint);
        paint.clearShadowLayer();

        int arriba = dragging ? 0xFFF4DCE5 : 0xFFFFFFFF;
        int abajo = dragging ? 0xFFEBC9D6 : 0xFFF3F1F4;
        paint.setShader(new LinearGradient(0, caja.top, 0, caja.bottom, arriba, abajo, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(caja, r, r, paint);
        paint.setShader(null);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f * density);
        paint.setColor(0x33000000);
        canvas.drawRoundRect(caja, r, r, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = averageX(e), y = averageY(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startX = lastX = x;
                startY = lastY = y;
                downTime = e.getEventTime();
                maxFingers = 1;
                moved = false;
                swipe = 0;
                postDelayed(longPress, ViewConfiguration.getLongPressTimeout());
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                maxFingers = Math.max(maxFingers, e.getPointerCount());
                removeCallbacks(longPress);
                startX = lastX = x;
                startY = lastY = y;
                break;
            case MotionEvent.ACTION_POINTER_UP:
                // El promedio cambia al levantar un dedo: se recalcula sin ese dedo
                lastX = averageWithout(e, true);
                lastY = averageWithout(e, false);
                startX += lastX - x;
                startY += lastY - y;
                break;
            case MotionEvent.ACTION_MOVE: {
                if (!moved && Math.hypot(x - startX, y - startY) > slop) {
                    moved = true;
                    removeCallbacks(longPress);
                }
                float dx = (x - lastX) / density, dy = (y - lastY) / density;
                lastX = x;
                lastY = y;
                if (!moved) break;
                if (maxFingers >= 3) {
                    if (e.getPointerCount() >= 3) swipeBy(dx);
                } else if (e.getPointerCount() == 2) {
                    gestures.onScroll(dx, dy);
                } else if (maxFingers == 1) {
                    gestures.onMove(dx, dy);
                }
                break;
            }
            case MotionEvent.ACTION_UP:
                removeCallbacks(longPress);
                if (dragging) {
                    dragging = false;
                    setDragging(false);
                } else if (!moved && e.getEventTime() - downTime < 300) {
                    if (maxFingers >= 3) gestures.onThreeTap();
                    else if (maxFingers == 2) gestures.onRightClick();
                    else gestures.onClick();
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPress);
                if (dragging) {
                    dragging = false;
                    setDragging(false);
                }
                break;
            default:
                break;
        }
        return true;
    }

    /** Cada tramo recorrido con tres dedos equivale a una flecha. */
    private void swipeBy(float dxDp) {
        swipe += dxDp;
        while (Math.abs(swipe) >= SWIPE_STEP_DP) {
            int direction = swipe > 0 ? 1 : -1;
            swipe -= direction * SWIPE_STEP_DP;
            gestures.onSwipeStep(direction);
        }
    }

    private static float averageX(MotionEvent e) {
        float sum = 0;
        for (int i = 0; i < e.getPointerCount(); i++) sum += e.getX(i);
        return sum / e.getPointerCount();
    }

    private static float averageY(MotionEvent e) {
        float sum = 0;
        for (int i = 0; i < e.getPointerCount(); i++) sum += e.getY(i);
        return sum / e.getPointerCount();
    }

    private static float averageWithout(MotionEvent e, boolean horizontal) {
        float sum = 0;
        for (int i = 0; i < e.getPointerCount(); i++) {
            if (i != e.getActionIndex()) sum += horizontal ? e.getX(i) : e.getY(i);
        }
        return sum / (e.getPointerCount() - 1);
    }
}
