package app.editors.manager.ui.compose.compact

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.editors.manager.R
import app.editors.manager.ui.views.custom.CompactColors
import app.editors.manager.ui.dialogs.ActionBottomDialog.Buttons

private val family = FontFamily(Font(R.font.dokumenku_sans))
@Composable fun compactAccent(container: Boolean = false) = Color(CompactColors.accent(LocalContext.current, container))

/** Theme boundary for the refreshed shell; local editor screens keep their existing theme. */
@Composable
fun CompactMaterial(content: @Composable () -> Unit) {
    val accent = compactAccent()
    val container = compactAccent(true)
    val background = colorResource(R.color.compact_background)
    val surface = colorResource(R.color.compact_surface)
    val text = colorResource(R.color.compact_primary_text)
    val muted = colorResource(R.color.compact_secondary_text)
    val onAccent = if (accent.luminance() > .45f) Color.Black else Color.White
    val scheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = scheme.copy(
            primary = accent, onPrimary = onAccent,
            primaryContainer = container, onPrimaryContainer = accent,
            secondary = accent, onSecondary = onAccent,
            secondaryContainer = container, onSecondaryContainer = accent,
            background = background, onBackground = text,
            surface = surface, onSurface = text, onSurfaceVariant = muted,
            surfaceVariant = colorResource(R.color.compact_icon_surface),
            outline = muted, outlineVariant = colorResource(R.color.compact_divider)
        ),
        content = content
    )
}

@Composable
private fun Modifier.compactPress(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) .97f else 1f,
        animationSpec = spring(dampingRatio = .85f, stiffness = 450f),
        label = "compactPress"
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
}

@Composable
fun CompactText(value: String, size: Int = 14, bold: Boolean = false, muted: Boolean = false,
                color: Color = colorResource(if (muted) R.color.compact_secondary_text else R.color.compact_primary_text),
                modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    Text(value, modifier = modifier, fontFamily = family, fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = color, textAlign = align)
}

@Composable
fun CompactHeading(title: Int, description: Int) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 22.dp)) {
        CompactText(stringResource(title), size = 30, bold = true)
        Spacer(Modifier.height(10.dp))
        CompactText(stringResource(description), size = 14, muted = true)
    }
}

@Composable
fun CompactGroup(title: Int, content: @Composable ColumnScope.() -> Unit) {
    CompactText(stringResource(title), size = 14, bold = true, muted = true, modifier = Modifier.padding(start = 5.dp, bottom = 12.dp))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(colorResource(R.color.compact_surface)), content = content)
    Spacer(Modifier.height(22.dp))
}

@Composable
fun CompactDivider() = HorizontalDivider(color = colorResource(R.color.compact_divider), thickness = 1.dp)

@Composable
fun CompactRow(icon: Int, title: Int, subtitle: String? = null, onClick: (() -> Unit)? = null,
               trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .heightIn(min = 62.dp).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(13.dp)).background(colorResource(R.color.compact_icon_surface)), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = compactAccent(), modifier = Modifier.size(23.dp))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
            CompactText(stringResource(title), 15)
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                CompactText(subtitle, 12, muted = true)
            }
        }
        if (trailing != null) trailing()
        else if (onClick != null) Icon(painterResource(R.drawable.ic_compact_chevron), null, tint = colorResource(R.color.compact_secondary_text), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun CompactTile(title: Int, icon: Int, bg: Int, tint: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.height(112.dp).clip(RoundedCornerShape(24.dp)).background(colorResource(R.color.compact_surface))
        .compactPress(onClick).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(45.dp).clip(RoundedCornerShape(16.dp)).background(colorResource(bg)), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = colorResource(tint), modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(10.dp))
        CompactText(stringResource(title), 12, bold = true, align = TextAlign.Center)
    }
}

@Composable
fun CompactHome(open: (Buttons?) -> Unit) = CompactMaterial {
    Column(Modifier.fillMaxSize().background(colorResource(R.color.compact_background)).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp)) {
        CompactHeading(R.string.compact_home, R.string.compact_home_desc)
        CompactText(stringResource(R.string.compact_create_docs), 14, bold = true, muted = true, modifier = Modifier.padding(start = 5.dp, bottom = 12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            CompactTile(R.string.compact_word, R.drawable.ic_compact_document, R.color.compact_word_bg, R.color.compact_word, Modifier.weight(1f)) { open(Buttons.DOC) }
            CompactTile(R.string.compact_excel, R.drawable.ic_compact_sheet, R.color.compact_excel_bg, R.color.compact_excel, Modifier.weight(1f)) { open(Buttons.SHEET) }
            CompactTile(R.string.compact_slides, R.drawable.ic_compact_presentation, R.color.compact_slides_bg, R.color.compact_slides, Modifier.weight(1f)) { open(Buttons.PRESENTATION) }
        }
        Spacer(Modifier.height(22.dp))
        CompactGroup(R.string.compact_storage) {
            CompactRow(R.drawable.ic_compact_folder, R.string.compact_explore, stringResource(R.string.compact_local_files), onClick = { open(null) })
            CompactDivider()
            CompactRow(R.drawable.ic_compact_folder_plus, R.string.compact_new_folder, onClick = { open(Buttons.FOLDER) })
            CompactDivider()
            CompactRow(R.drawable.ic_compact_import, R.string.compact_import, onClick = { open(Buttons.IMPORT) })
        }
        CompactGroup(R.string.compact_camera) {
            CompactRow(R.drawable.ic_compact_scan, R.string.compact_scan, stringResource(R.string.compact_scan_desc), onClick = { open(Buttons.CREATE_FROM_PHOTO) })
        }
    }
}

@Composable
fun CompactRecentEmpty(onBrowse: () -> Unit) = CompactMaterial {
    Box(Modifier.fillMaxSize().background(colorResource(R.color.compact_background)).padding(16.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(96.dp).rotate(-5f).clip(RoundedCornerShape(31.dp)).background(compactAccent(true)), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_compact_clock), null, tint = compactAccent(), modifier = Modifier.size(48.dp).rotate(5f))
            }
            Spacer(Modifier.height(26.dp))
            CompactText(stringResource(R.string.compact_empty), 19, bold = true, align = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            CompactText(stringResource(R.string.compact_empty_desc), 14, muted = true, align = TextAlign.Center)
            Spacer(Modifier.height(22.dp))
            Box(Modifier.clip(RoundedCornerShape(32.dp)).background(compactAccent(true)).compactPress(onBrowse).padding(horizontal = 20.dp, vertical = 13.dp)) {
                CompactText(stringResource(R.string.compact_browse), 14, bold = true, color = compactAccent())
            }
        }
    }
}
