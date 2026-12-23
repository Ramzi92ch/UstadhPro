
package com.ustadhpro.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SchoolHeader {

    public static LinearLayout create(Context context, String schoolName) {

        float density = context.getResources()
                .getDisplayMetrics().density;

        int navy = 0xFF122546;
        int blue = 0xFF235BAA;
        int gold = 0xFFC3973D;

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER);
        header.setPadding(
                (int)(12 * density),
                (int)(11 * density),
                (int)(12 * density),
                (int)(11 * density)
        );

        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{navy, blue}
        );

        background.setCornerRadius(14 * density);
        background.setStroke((int)(1 * density), gold);
        header.setBackground(background);

        TextView icon = new TextView(context);
        icon.setText("🏫");
        icon.setTextSize(23);
        icon.setPadding(0, 0, (int)(9 * density), 0);

        TextView name = new TextView(context);
        name.setText(
                schoolName == null || schoolName.trim().isEmpty()
                        ? "المؤسسة"
                        : schoolName
        );
        name.setTextSize(17);
        name.setTextColor(Color.WHITE);
        name.setTypeface(null, Typeface.BOLD);
        name.setGravity(Gravity.CENTER);
        name.setTextDirection(TextView.TEXT_DIRECTION_RTL);

        header.addView(icon);
        header.addView(name);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, 0, 0, (int)(12 * density));
        header.setLayoutParams(params);

        return header;
    }
}
