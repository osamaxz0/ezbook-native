package io.github.osamaxz0.ezbooknative.ui.icons

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.github.osamaxz0.ezbooknative.R
import io.github.osamaxz0.ezbooknative.core.ICON_TYPE_USER_CUSTOM

/** Account and category IDs are separate namespaces with overlapping numbers. */
enum class ServerIconKind { Account, Category }

private val lineAwesomeSolid = FontFamily(Font(R.font.line_awesome_solid))
private val lineAwesomeBrands = FontFamily(Font(R.font.line_awesome_brands))

/**
 * Draws the icon the server assigned to an account or category.
 *
 * System icons are Line Awesome glyphs resolved from the bundled subset fonts,
 * so they render identically offline. User-uploaded icons are fetched from the
 * server's `/icons/{id}.png` endpoint through Coil. Unknown system IDs fall back
 * to the server's own default for that namespace (wallet / utensils).
 */
@Composable
fun ServerIcon(
    iconId: String?,
    iconType: Int,
    customUrl: String?,
    kind: ServerIconKind,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null,
) {
    var customFailed by remember(customUrl) { mutableStateOf(false) }
    if (iconType == ICON_TYPE_USER_CUSTOM && !customUrl.isNullOrBlank() && !customFailed) {
        AsyncImage(
            model = customUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(CircleShape),
            onError = { customFailed = true },
        )
        return
    }

    val map = if (kind == ServerIconKind.Account) ACCOUNT_ICONS else CATEGORY_ICONS
    val glyph = map[iconId] ?: map["1"] ?: return

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val fontScale = LocalDensity.current.fontScale
        val glyphSize = (maxWidth.value / fontScale).sp
        Text(
            text = glyph.glyph,
            color = tint,
            fontFamily = if (glyph.brands) lineAwesomeBrands else lineAwesomeSolid,
            fontSize = glyphSize,
            lineHeight = glyphSize,
            maxLines = 1,
            softWrap = false,
        )
    }
}
