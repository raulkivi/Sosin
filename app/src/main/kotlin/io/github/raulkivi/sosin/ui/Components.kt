package io.github.raulkivi.sosin.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.raulkivi.sosin.core.LocationText
import io.github.raulkivi.sosin.core.GeoPosition
import io.github.raulkivi.sosin.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Icon
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import android.widget.Toast
import android.content.Context
import android.content.ActivityNotFoundException
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Content is not stretched over the whole width of a tablet, an unfolded phone or a phone on its side. */
val MAX_CONTENT_WIDTH = 640.dp

/** Corner radius of cards. */
val CARD_CORNER = 18.dp

/** Corner radius of buttons and tiles. */
val CONTROL_CORNER = 16.dp

/** Colour behind the cards. */
@Composable
fun screenBackground(): Color = MaterialTheme.colorScheme.background

/** Colour of a card: a panel slightly lighter than the background, told apart by its outline as well. */
@Composable
fun cardColor(): Color = MaterialTheme.colorScheme.surfaceContainer

/** The thin outline of cards and unselected tiles. */
@Composable
fun cardBorder(): BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

/**
 * The layout every screen shares: what is looked at scrolls in the upper part, and the main [actions]
 * stay at the bottom edge, where a thumb reaches them on a tall phone.
 */
@Composable
fun ActionScreen(
    modifier: Modifier = Modifier,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
            if (actions != null) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = actions,
                )
            }
        }
    }
}

/** A rounded card that groups related content under an optional [title]; [action] sits at the end of the title row. */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(CARD_CORNER), color = cardColor(), border = cardBorder()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    action?.invoke()
                }
            }
            content()
        }
    }
}

/** The one main action of a screen, in amber; [icon] follows the text. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    val haptics = LocalHaptics.current
    Button(
        onClick = {
            haptics.tick()
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(CONTROL_CORNER),
        // The same amber in light and dark mode: the main action looks the same everywhere.
        colors = ButtonDefaults.buttonColors(containerColor = SignalColors.Amber, contentColor = SignalColors.OnAmber),
        modifier = modifier.heightIn(min = ACTION_HEIGHT),
    ) {
        ActionLabel(text, trailing = icon)
    }
}

/** Ends what is going on (sending, listening). In the text colour, so that it cannot be taken for the amber action that started it. */
@Composable
fun StopButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHaptics.current
    Button(
        onClick = {
            haptics.tick()
            onClick()
        },
        shape = RoundedCornerShape(CONTROL_CORNER),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.heightIn(min = ACTION_HEIGHT),
    ) {
        ActionLabel(text, leading = SosinIcons.Stop)
    }
}

/** A lesser action next to the main one. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(onClick = onClick, enabled = enabled, shape = RoundedCornerShape(CONTROL_CORNER), modifier = modifier.heightIn(min = ACTION_HEIGHT)) {
        ActionLabel(text)
    }
}

@Composable
private fun ActionLabel(text: String, leading: ImageVector? = null, trailing: ImageVector? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (leading != null) Icon(leading, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(text, maxLines = 1, style = MaterialTheme.typography.titleMedium)
        if (trailing != null) Icon(trailing, contentDescription = null, modifier = Modifier.size(20.dp))
    }
}

private val ACTION_HEIGHT = 56.dp

/**
 * A large choice with an icon: lit in amber when chosen, with a tick so that the choice does not depend on
 * colour alone. [role] says whether several can be chosen (checkbox) or one of a group (radio button).
 */
@Composable
fun ChoiceTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    role: Role,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    stacked: Boolean = true,
) {
    val shape = RoundedCornerShape(14.dp)
    val content = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else cardColor(),
        contentColor = content,
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else cardBorder(),
        modifier = modifier
            .heightIn(min = if (stacked) 64.dp else 52.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .selectable(selected = selected, enabled = enabled, role = role, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (stacked) {
                Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                    Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (selected) {
                Icon(SosinIcons.Check, contentDescription = null, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(14.dp))
            }
        }
    }
}

/** Opens this app's page in the system settings, where a refused permission can be allowed. */
fun appSettingsIntent(packageName: String) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))

/** Shows [position] in the phone's map app; says so when there is none. */
fun openInMap(context: Context, position: GeoPosition) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LocationText.geoUri(position))))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.no_map_app, Toast.LENGTH_LONG).show()
    }
}

/** A button that opens [position] in a map. */
@Composable
fun OpenInMapChip(position: GeoPosition, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    AssistChip(
        onClick = { openInMap(context, position) },
        label = { Text(stringResource(R.string.open_map)) },
        leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
        modifier = modifier,
    )
}
