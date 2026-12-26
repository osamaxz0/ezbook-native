package io.github.osamaxz0.ezbooknative.share

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import io.github.osamaxz0.ezbooknative.core.PrefillHolder
import io.github.osamaxz0.ezbooknative.MainActivity

class ShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: ""
        // amount: 250, 250.00, EGP 250, 12,34? accept comma; take first sane number.
        val amount = Regex("""(?i)(?:egp|£|[$])?\s*([0-9][0-9,]*(?:\.[0-9]+)?)""")
            .find(text)?.groupValues?.get(1)?.replace(",", "")
        PrefillHolder.set(amount, text)
        val i = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(i)
        finish()
    }
}