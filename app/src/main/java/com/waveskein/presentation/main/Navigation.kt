package com.waveskein.presentation.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.presentation.theme.WaveSkeinTheme

private val ItemShape = RoundedCornerShape(14.dp)

enum class Tab(
    val route: String,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val selectedIcon: Int,
) {
    FAVORITES("favorites", R.string.nav_favorites, R.drawable.ic_favorite, R.drawable.ic_favorite_filled),
    RADIO("radio", R.string.nav_radio, R.drawable.ic_radio, R.drawable.ic_radio_filled),
    SETTINGS("settings", R.string.nav_settings, R.drawable.ic_settings, R.drawable.ic_settings_filled),
}

@Composable
internal fun BottomNav(currentRoute: String?, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().background(WaveSkeinTheme.colors.chromeBackground)) {
        HorizontalDivider()
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                ).padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 10.dp)
                .selectableGroup(),
        ) {
            Tab.entries.forEach { tab ->
                NavItem(tab, isSelected = tab.route == currentRoute, onClick = { onSelect(tab) }, Modifier.weight(1f))
            }
        }
    }
}

/** Replaces the bottom menu on a wide screen and on a low one. */
@Composable
internal fun SideNav(currentRoute: String?, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxHeight().background(WaveSkeinTheme.colors.chromeBackground)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            modifier = Modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical),
                )
                .fillMaxHeight()
                .width(96.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 6.dp)
                .selectableGroup(),
        ) {
            Tab.entries.forEach { tab ->
                NavItem(tab, tab.route == currentRoute, onClick = { onSelect(tab) }, Modifier.fillMaxWidth())
            }
        }
        VerticalDivider()
    }
}

@Composable
private fun NavItem(tab: Tab, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = WaveSkeinTheme.colors
    val color = if (isSelected) colors.navActive else colors.chromeText
    val highlight = if (isSelected) {
        Modifier
            .background(Brush.linearGradient(colors.navActiveBackground))
            .border(1.dp, colors.navActiveInset, ItemShape)
    } else {
        Modifier
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(ItemShape)
            .then(highlight)
            .selectable(isSelected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp),
    ) {
        Icon(
            painter = painterResource(if (isSelected) tab.selectedIcon else tab.icon),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(tab.label),
            color = color,
            // A long word is made smaller instead of being cut when the system text is large.
            autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 11.sp, stepSize = 0.5.sp),
            lineHeight = 14.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
