package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AccentPrimary
import com.example.ui.theme.CardStrokeSubtle
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextTertiary

enum class NavTab(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val testTag: String
) {
    HOME("home", "Home", Icons.Rounded.Home, "nav_tab_home"),
    DISCOVER("discover", "Search", Icons.Rounded.Search, "nav_tab_discover"),
    CHARACTERS("characters", "Heroes", Icons.Rounded.Shield, "nav_tab_characters"),
    TIMELINE("timeline", "Timeline", Icons.Rounded.Timeline, "nav_tab_timeline"),
    WATCHLIST("watchlist", "Vault", Icons.Rounded.Bookmark, "nav_tab_watchlist")
}

/**
 * Floating navigation pill.
 *
 * Replaces the old full-width docked bar. Detaching the chrome from the screen
 * edge lets content scroll underneath it and makes the app read as layered
 * rather than boxed. The active tab expands to reveal its label, so only one
 * label is ever competing for attention.
 */
@Composable
fun BottomNavBar(
    currentRoute: String,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(SurfaceElevated.copy(alpha = 0.97f))
                .border(1.dp, CardStrokeSubtle, CircleShape)
                .padding(horizontal = 6.dp, vertical = 7.dp)
                .testTag("bottom_navigation_bar"),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTab.entries.forEach { tab ->
                NavPill(
                    tab = tab,
                    selected = currentRoute == tab.route,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTabSelected(tab)
                    }
                )
            }
        }
    }
}

@Composable
private fun NavPill(
    tab: NavTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val horizontalPadding by animateDpAsState(
        targetValue = if (selected) 14.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pill_padding"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pill_icon_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) AccentPrimary.copy(alpha = 0.15f) else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding, vertical = 8.dp)
            .semantics {
                this.selected = selected
                contentDescription = tab.title
            }
            .testTag(tab.testTag)
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = if (selected) AccentPrimary else TextTertiary,
            modifier = Modifier
                .size(21.dp)
                .scale(iconScale)
        )
        if (selected) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = tab.title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = AccentPrimary
            )
        } else {
            // Reserve the label's height so icons never shift vertically on select.
            Spacer(Modifier.height(15.dp))
        }
    }
}
