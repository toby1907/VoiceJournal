package com.example.voicejournal.ui.main.mainScreen.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.voicejournal.R
import com.example.voicejournal.bible.ui.BibleTheme
import com.example.voicejournal.ui.theme.Variables

internal data class BottomNavPalette(
    val containerColor: Color,
    val contentColor: Color,
    val selectedIconColor: Color,
    val selectedTextColor: Color,
    val indicatorColor: Color,
    val unselectedIconColor: Color,
    val unselectedTextColor: Color,
    val topDividerColor: Color?
)

internal fun resolveBottomNavPalette(isBibleTab: Boolean): BottomNavPalette {
    return if (isBibleTab) {
        BottomNavPalette(
            containerColor = BibleTheme.BottomBarBackground,
            contentColor = BibleTheme.PrimaryUmber,
            selectedIconColor = Color.White,
            selectedTextColor = BibleTheme.PrimaryUmber,
            indicatorColor = BibleTheme.PrimaryUmber,
            unselectedIconColor = BibleTheme.TextSecondary,
            unselectedTextColor = BibleTheme.TextSecondary,
            topDividerColor = BibleTheme.WarmBorder
        )
    } else {
        BottomNavPalette(
            containerColor = Variables.SchemesPrimaryContainer,
            contentColor = Variables.SchemesOnPrimaryContainer,
            selectedIconColor = Variables.SchemesOnPrimary,
            selectedTextColor = Variables.SchemesPrimary,
            indicatorColor = Variables.SchemesPrimary,
            unselectedIconColor = Variables.SchemesOnPrimaryContainer,
            unselectedTextColor = Variables.SchemesOnSurfaceVariant,
            topDividerColor = null
        )
    }
}

@Composable
fun BottomNavPanel(
    navController2: NavHostController,
    showBibleTab: Boolean = false
) {
    val navBackStackEntry by navController2.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "home"
    val isBibleTab = showBibleTab && currentRoute == "bible"
    val palette = resolveBottomNavPalette(isBibleTab = isBibleTab)

    val bottomAppItems = buildList {
        add(BottomAppItem(name = "Notes", route = "home", painter = painterResource(id = R.drawable.notes_stack)))
        add(BottomAppItem(name = "Favorites", route = "favourite", painter = painterResource(id = R.drawable.favorite_icon)))
        add(BottomAppItem(name = "Calendar", route = "calendar", painter = painterResource(id = R.drawable.calendar_icon)))
        add(BottomAppItem(name = "Media", route = "media", painter = painterResource(id = R.drawable.media_file)))
        if (showBibleTab) {
            add(BottomAppItem(name = "Bible", route = "bible", imageVector = Icons.AutoMirrored.Filled.MenuBook))
        }
    }

    Column(
        modifier = Modifier.testTag(if (isBibleTab) "bottom_nav_bible_theme" else "bottom_nav_default_theme")
    ) {
        palette.topDividerColor?.let { dividerColor ->
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }
        NavigationBar(
            containerColor = palette.containerColor,
            contentColor = palette.contentColor,
            tonalElevation = 0.dp
        ) {
            bottomAppItems.forEach { item ->
                val isSelected = currentRoute == item.route
                NavigationBarItem(
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = palette.selectedIconColor,
                        selectedTextColor = palette.selectedTextColor,
                        indicatorColor = palette.indicatorColor,
                        unselectedIconColor = palette.unselectedIconColor,
                        unselectedTextColor = palette.unselectedTextColor
                    ),
                    icon = {
                        when {
                            item.painter != null -> Icon(painter = item.painter, contentDescription = item.name)
                            item.imageVector != null -> Icon(imageVector = item.imageVector, contentDescription = item.name)
                        }
                    },
                    label = {
                        Text(
                            text = item.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                letterSpacing = 0.2.sp,
                            )
                        )
                    },
                    selected = isSelected,
                    onClick = {
                        if (!isSelected) {
                            navController2.navigate(item.route) {
                                popUpTo(navController2.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    }
}

data class BottomAppItem(
    val name: String,
    val painter: Painter? = null,
    val route: String = "home",
    val imageVector: ImageVector? = null,
)