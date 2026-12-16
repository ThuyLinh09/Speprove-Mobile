package com.example.speprove.presentation.common.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.speprove.presentation.ui.theme.SpeproveTheme

private val BarHeight = 54.dp
private val BarBottomMargin = 12.dp
internal val MainTabBottomPadding = BarHeight + BarBottomMargin + 24.dp

@Composable
fun BottomNavigationBar(
    navHostController: NavHostController
){
    val currentRoute = navHostController.currentBackStackEntryAsState().value?.destination?.route
    BottomNavigationBar(currentRoute = currentRoute) { destination ->
        navHostController.navigate(destination.route) {
            popUpTo(navHostController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
}

@Composable
internal fun BottomNavigationBar(currentRoute: String?, onSelect: (AppDestinations) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                bottom = BarBottomMargin
            ),
        contentAlignment = Alignment.BottomCenter
    ){
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    MaterialTheme.colorScheme.inverseSurface
                ),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppDestinations.entries.forEach { destinations ->
                val selected = currentRoute == destinations.route

                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        if (!selected) onSelect(destinations)
                    },

                    icon = {
                        var alphaShadow = 0f
                        alphaShadow = if(selected) 0.3f
                        else 0f
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(23.dp))
                                .background(
                                    if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .dropShadow(
                                    shape = RoundedCornerShape(40.dp),
                                    shadow = Shadow(
                                        radius = 5.dp,
                                        spread = 2.dp,
                                        color = MaterialTheme.colorScheme.primaryFixed.copy(alpha = alphaShadow),
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ){

                            Icon(
                                imageVector = destinations.icon,
                                contentDescription = destinations.label,

                                tint =
                                    if(selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(36.dp)
                            )
                        }
                    },

                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = Color.Transparent
                    )
                )
            }
        }
    }

}

@Composable
@Preview(showBackground = true, showSystemUi = true)
fun BottomNavigationBarReview(){
    SpeproveTheme() {

        val navController = rememberNavController()

        BottomNavigationBar(navController)
    }
}
