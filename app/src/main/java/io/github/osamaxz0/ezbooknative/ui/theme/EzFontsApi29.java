package io.github.osamaxz0.ezbooknative.ui.theme;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.fonts.Font;
import android.graphics.fonts.FontFamily;
import android.os.Build;

import androidx.annotation.RequiresApi;

import io.github.osamaxz0.ezbooknative.R;

/**
 * API 29+ implementation of the G-Sans Flex + IBM Plex Sans Arabic chain.
 * Kept in its own class so older devices never verify references to
 * {@code android.graphics.fonts}.
 */
@RequiresApi(Build.VERSION_CODES.Q)
final class EzFontsApi29 {

    private EzFontsApi29() {
    }

    static Typeface typeface(Context context, int weight, float rond) {
        try {
            Font base = new Font.Builder(context.getResources(), R.font.google_sans_flex)
                    .setWeight(weight)
                    .setFontVariationSettings("'wght' " + weight + ", 'ROND' " + rond)
                    .build();
            FontFamily baseFamily = new FontFamily.Builder(base).build();

            // IBM Plex Sans Arabic ships Regular + Bold only; map the nearest one.
            int arabicWeight = weight >= 600 ? 700 : 400;
            int arabicRes = arabicWeight == 700
                    ? R.font.ibm_plex_sans_arabic_bold
                    : R.font.ibm_plex_sans_arabic;
            Font arabic = new Font.Builder(context.getResources(), arabicRes)
                    .setWeight(arabicWeight)
                    .build();
            FontFamily arabicFamily = new FontFamily.Builder(arabic).build();

            return new Typeface.CustomFallbackBuilder(baseFamily)
                    .addCustomFallback(arabicFamily)
                    .build();
        } catch (Exception e) {
            // The fallback chain is best-effort: if either font cannot be read,
            // keep the app usable with the base resource font.
            Typeface base = context.getResources().getFont(R.font.google_sans_flex);
            return Typeface.create(base, weight, false);
        }
    }
}
