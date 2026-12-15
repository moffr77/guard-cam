package com.moffr77.guardcam;

import android.content.Context;
import android.graphics.Matrix;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.ImageView;

/** ImageView with pinch zoom, double tap zoom and drag. */
public class ZoomImageView extends ImageView {
    private final Matrix matrix = new Matrix();
    private float scale = 1f;
    private float minScale = 1f, maxScale = 5f;
    private float lastX = 0f, lastY = 0f;
    private ScaleGestureDetector scaleDetector;
    private GestureDetector tapDetector;

    public ZoomImageView(Context context) { super(context); init(context); }
    public ZoomImageView(Context context, AttributeSet attrs) { super(context, attrs); init(context); }
    public ZoomImageView(Context context, AttributeSet attrs, int def) { super(context, attrs, def); init(context); }

    private void init(Context context) {
        setScaleType(ScaleType.MATRIX);
        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector d) {
                float factor = d.getScaleFactor();
                float next = scale * factor;
                if (next < minScale) next = minScale;
                if (next > maxScale) next = maxScale;
                float applied = next / scale;
                scale = next;
                matrix.postScale(applied, applied, d.getFocusX(), d.getFocusY());
                setImageMatrix(matrix);
                return true;
            }
        });
        tapDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (scale > minScale + 0.01f) {
                    scale = minScale;
                    matrix.reset();
                } else {
                    scale = 2.5f;
                    matrix.postScale(2.5f, 2.5f, e.getX(), e.getY());
                }
                setImageMatrix(matrix);
                return true;
            }
        });
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        tapDetector.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = event.getX();
                lastY = event.getY();
                break;
            case MotionEvent.ACTION_MOVE:
                if (!scaleDetector.isInProgress() && scale > minScale) {
                    float x = event.getX(), y = event.getY();
                    matrix.postTranslate(x - lastX, y - lastY);
                    setImageMatrix(matrix);
                    lastX = x;
                    lastY = y;
                }
                break;
            default:
                break;
        }
        return true;
    }

    public void resetZoom() {
        scale = minScale;
        matrix.reset();
        setImageMatrix(matrix);
    }
}
