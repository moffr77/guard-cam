package com.moffr77.guardcam;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.FrameLayout;

/**
 * مفتاح تشغيل/إيقاف بيت رسمًا كامل بالـdrawable (مسار + مقبض)،
 * عشان شكله يبقى واحد في المعاينة وعلى الجهاز من غير أي سكين من النظام.
 * المقاسات: مسار ٥٢×٣٢dp، مقبض ٢٤dp بمسافة ٤dp جوه المسار.
 */
public class Toggle extends FrameLayout {

    private boolean checked;
    private View thumb;
    private CompoundButton.OnCheckedChangeListener listener;

    public Toggle(Context c) { this(c, null); }

    public Toggle(Context c, AttributeSet attrs) {
        super(c, attrs);
        setBackgroundResource(R.drawable.sw_track);
        setClickable(true);
        setFocusable(true);

        int size = dp(24);
        thumb = new View(c);
        thumb.setBackgroundResource(R.drawable.sw_ball_off);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size);
        lp.gravity = Gravity.CENTER_VERTICAL | Gravity.START;
        lp.setMarginStart(dp(4));
        lp.setMarginEnd(dp(4));
        thumb.setLayoutParams(lp);
        addView(thumb);

        setOnClickListener(new OnClickListener() {
            public void onClick(View v) { setChecked(!checked); }
        });
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        // المقاس ثابت مهما كان اللي في الـXML: مسار ٥٢×٣٢dp (والمقبض بيتقاس جوّاه)
        int w = MeasureSpec.makeMeasureSpec(dp(52), MeasureSpec.EXACTLY);
        int h = MeasureSpec.makeMeasureSpec(dp(32), MeasureSpec.EXACTLY);
        super.onMeasure(w, h);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    public boolean isChecked() { return checked; }

    public void setChecked(boolean value) {
        if (checked == value) {
            placeThumb();
            return;
        }
        checked = value;
        thumb.setBackgroundResource(value ? R.drawable.sw_ball_on : R.drawable.sw_ball_off);
        placeThumb();
        if (listener != null) listener.onCheckedChanged(null, value);
    }

    public void setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener l) {
        listener = l;
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        // المقبض بيتحط بإحداثيات صريحة: ٤dp من الطرف، شغال على اليمين ومقفول على الشمال
        int w = getWidth();
        int tw = thumb.getMeasuredWidth();
        int th = thumb.getMeasuredHeight();
        if (tw <= 0) tw = dp(24);
        if (th <= 0) th = dp(24);
        int inset = dp(4);
        // RTL: «شغال» على الشمال و«مقفول» على اليمين (زي Switch بتاع أندرويد في العربي)
        int left = checked ? inset : (w - tw - inset);
        int top = (getHeight() - th) / 2;
        thumb.layout(left, top, left + tw, top + th);
    }

    /** بعد أي تغيير بنعيد ترتيب المقبض على طول. */
    private void placeThumb() {
        if (thumb == null) return;
        requestLayout();
    }
}
