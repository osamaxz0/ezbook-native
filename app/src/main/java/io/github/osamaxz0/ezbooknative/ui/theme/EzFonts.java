package io.github.osamaxz0.ezbooknative.ui.theme;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;

import java.util.HashMap;
import java.util.Map;

import io.github.osamaxz0.ezbooknative.R;

/**
 * Builds the G-Sans Flex typeface with IBM Plex Sans Arabic as a glyph
 * fallback. Results are cached per weight + ROND axis so recomposition never
 * re-opens a font file.
 */
final class EzFonts {

    private static final Map<String, Typeface> CACHE = new HashMap<>();

    private EzFonts() {
    }

    static Typeface typeface(Context context, int weight, float rond) {
        String key = weight + ":" + Math.round(rond);
        synchronized (CACHE) {
            Typeface cached = CACHE.get(key);
            if (cached != null) return cached;

            Typeface built;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                built = EzFontsApi29.typeface(context, weight, rond);
            } else {
                // API 26-28 cannot attach a custom fallback to a Typeface.
                // Arabic still renders through the system fallback there.
                Typeface base = context.getResources().getFont(R.font.google_sans_flex);
                built = Typeface.create(base, weight, false);
            }
            CACHE.put(key, built);
            return built;
        }
    }
}
