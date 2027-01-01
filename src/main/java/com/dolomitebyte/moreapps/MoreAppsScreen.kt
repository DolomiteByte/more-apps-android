package com.dolomitebyte.moreapps

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.dolomitebyte.alpine.components.theme.alpineColors
import com.dolomitebyte.alpine.components.theme.alpineDarkTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val MoreAppsIconShape = RoundedCornerShape(12.dp)

/** Full-page destination for apps with a route stack. Uses the host's Material 3 theme. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreAppsScreen(
    hostPackageName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenApp: ((CatalogApp) -> Unit)? = null,
) {
    MoreAppsTheme {
    Scaffold(
        modifier = modifier.testTag("more_apps_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.more_apps_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.more_apps_back),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
                MoreAppsHairline()
            }
        },
    ) { padding ->
        MoreAppsContent(
            hostPackageName = hostPackageName,
            modifier = Modifier.padding(padding),
            onOpenApp = onOpenApp,
        )
    }
    }
}

/** Content-only variant for a host which already owns the toolbar and back navigation. */
@Composable
fun MoreAppsContent(
    hostPackageName: String,
    modifier: Modifier = Modifier,
    onOpenApp: ((CatalogApp) -> Unit)? = null,
) {
    MoreAppsTheme {
    val context = LocalContext.current
    var snapshot by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(AppCatalog.snapshot(context)) }
    var iconEpoch by androidx.compose.runtime.remember { mutableIntStateOf(0) }
    // Delegation needs the runtime getValue/setValue operators.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        snapshot = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { AppCatalog.refresh(context) }
        iconEpoch += 1
    }
    val apps = AppCatalog.visibleApps(snapshot, hostPackageName)
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("more_apps_list"),
    ) {
        item {
            Text(
                text = stringResource(R.string.more_apps_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            )
        }
        if (apps.isNotEmpty()) {
            item { MoreAppsHairline() }
            itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
                MoreAppRow(
                    app = app,
                    iconEpoch = iconEpoch,
                    onClick = {
                        if (onOpenApp != null) onOpenApp(app)
                        else openCatalogApp(context, app.packageName, app.playUrl)
                    },
                )
                if (index != apps.lastIndex) MoreAppsHairline()
            }
            item { MoreAppsHairline() }
        }
    }
    }
}

@Composable
private fun MoreAppsTheme(content: @Composable () -> Unit) {
    val darkTheme = alpineDarkTheme()
    val colors = alpineColors(darkTheme)
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent.primary,
            onPrimary = colors.accent.onPrimary,
            background = colors.canvas,
            onBackground = colors.textPrimary,
            surface = colors.canvas,
            onSurface = colors.textPrimary,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.borderStrong,
            outlineVariant = colors.hairline,
        )
    } else {
        lightColorScheme(
            primary = colors.accent.primary,
            onPrimary = colors.accent.onPrimary,
            background = colors.canvas,
            onBackground = colors.textPrimary,
            surface = colors.canvas,
            onSurface = colors.textPrimary,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.borderStrong,
            outlineVariant = colors.hairline,
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            var context = view.context
            while (context is android.content.ContextWrapper && context !is android.app.Activity) {
                context = context.baseContext
            }
            (context as? android.app.Activity)?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

/**
 * Settings row for hosts that open More Apps from Settings.
 * Matches Alpine v2-alpha Settings rows: 20 dp inset, hairline friendly, trailing chevron.
 */
@Composable
fun MoreAppsSettingsRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("more_apps_settings_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.more_apps_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.more_apps_settings_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Compact side drawer footer action for hosts that place More Apps under the drawer.
 */
@Composable
fun MoreAppsFooterAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("more_apps_footer_action"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.more_apps_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.more_apps_settings_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun MoreAppsHairline() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun MoreAppRow(app: CatalogApp, iconEpoch: Int, onClick: () -> Unit) {
    val context = LocalContext.current
    val icon = androidx.compose.runtime.remember(app.iconSha256, iconEpoch) { AppCatalog.iconBitmap(context, app) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("more_apps_${app.id}")
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Image(
                bitmap = icon.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MoreAppsIconShape)
                    .clip(MoreAppsIconShape),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = app.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = app.summary(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (app.publishedOnPlay) {
                Text(
                    text = stringResource(R.string.more_apps_open_store),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun MoreAppsPreviewTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) MoreAppsPreviewDarkColors else MoreAppsPreviewLightColors,
        content = content,
    )
}

private val MoreAppsPreviewLightColors = lightColorScheme(
    primary = Color(0xFF0054FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6EFFF),
    onPrimaryContainer = Color(0xFF0039B3),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF0B0C0E),
    surface = Color(0xFFF6F7F8),
    onSurface = Color(0xFF0B0C0E),
    surfaceVariant = Color(0xFFEEF0F2),
    onSurfaceVariant = Color(0xFF565C66),
    outline = Color(0xFFD2D6DB),
    outlineVariant = Color(0xFFE6E8EB),
)

private val MoreAppsPreviewDarkColors = darkColorScheme(
    primary = Color(0xFF0054FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF102344),
    onPrimaryContainer = Color(0xFF93C5FD),
    background = Color(0xFF0B0C0E),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF121417),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF202328),
    onSurfaceVariant = Color(0xFFA0A6AF),
    outline = Color(0xFF33373D),
    outlineVariant = Color(0xFF24272C),
)

@Preview(name = "More apps light", showBackground = true, widthDp = 390, heightDp = 760)
@Preview(
    name = "More apps dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 760,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun MoreAppsScreenPreview() {
    val darkTheme = isSystemInDarkTheme()
    MoreAppsPreviewTheme(darkTheme = darkTheme) {
        MoreAppsScreen(hostPackageName = DolomiteApp.THERABUDDY.packageName, onBack = {})
    }
}

@Preview(name = "More apps content light", showBackground = true, widthDp = 390, heightDp = 760)
@Preview(
    name = "More apps content dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 760,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun MoreAppsContentPreview() {
    val darkTheme = isSystemInDarkTheme()
    MoreAppsPreviewTheme(darkTheme = darkTheme) {
        MoreAppsContent(hostPackageName = DolomiteApp.FILECO.packageName, onOpenApp = {})
    }
}

@Preview(name = "More apps settings row light", showBackground = true, widthDp = 390)
@Preview(
    name = "More apps settings row dark",
    showBackground = true,
    widthDp = 390,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun MoreAppsSettingsRowPreview() {
    val darkTheme = isSystemInDarkTheme()
    MoreAppsPreviewTheme(darkTheme = darkTheme) {
        Column(Modifier.background(MaterialTheme.colorScheme.background)) {
            MoreAppsHairline()
            MoreAppsSettingsRow(onClick = {})
            MoreAppsHairline()
            MoreAppsFooterAction(onClick = {})
        }
    }
}
