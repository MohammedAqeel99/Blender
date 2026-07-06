package com.mohammedaqeel.sarfit;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

/**
 * Loads the custom brand fonts (Europa Grotesk) and applies them everywhere:
 * - Bold face for headings / anything already styled bold
 * - Medium face for regular body text
 */
public class Fonts {

    private static Typeface bold;
    private static Typeface medium;

    public static Typeface bold(Context context) {
        if (bold == null) {
            bold = Typeface.createFromAsset(context.getApplicationContext().getAssets(), "fonts/EuropaGroteskSH-Bol.otf");
        }
        return bold;
    }

    public static Typeface medium(Context context) {
        if (medium == null) {
            medium = Typeface.createFromAsset(context.getApplicationContext().getAssets(), "fonts/EuropaGroteskSH-MedIta.otf");
        }
        return medium;
    }

    /** Walks the view tree and applies Bold/Medium to every text-bearing view. Safe to call repeatedly. */
    public static void apply(Context context, View root) {
        if (root == null) return;

        if (root instanceof TextView) {
            TextView tv = (TextView) root;
            boolean wantsBold = false;
            Typeface existing = tv.getTypeface();
            if (existing != null && existing.isBold()) wantsBold = true;
            if (root instanceof Button) wantsBold = true; // buttons read as CTAs -> bold

            if (wantsBold) {
                tv.setTypeface(bold(context), Typeface.BOLD);
            } else {
                tv.setTypeface(medium(context));
            }
        }

        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                apply(context, vg.getChildAt(i));
            }
        }
    }

    /** Force a view to the heading/bold face regardless of its current style. */
    public static void makeBold(Context context, TextView tv) {
        if (tv == null) return;
        tv.setTypeface(bold(context), Typeface.BOLD);
    }

    /** Force a view to the medium/body face. */
    public static void makeMedium(Context context, TextView tv) {
        if (tv == null) return;
        tv.setTypeface(medium(context));
    }
}
