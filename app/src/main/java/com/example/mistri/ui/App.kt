package com.example.mistri.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mistri.core.Fault
import com.example.mistri.i18n.S
import com.example.mistri.i18n.Settings
import com.example.mistri.i18n.t

@Composable
fun MistriApp() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var owner by rememberSaveable { mutableStateOf(false) }
    var mechFault by rememberSaveable { mutableStateOf<Fault?>(null) }
    BackHandler(enabled = owner || tab != 0) { if (owner) owner = false else tab = 0 }
    val lang = Settings.lang
    val tint = animatedStatusColor()
    val bg = if (tab == 0 && !owner) {
        Brush.verticalGradient(0f to tint.copy(alpha = 0.30f), 0.6f to Palette.Bg, 1f to Palette.Bg)
    } else {
        Brush.verticalGradient(listOf(Palette.Bg, Palette.Bg))
    }
    Column(Modifier.fillMaxSize().background(Palette.Bg).background(bg)) {
        // header: logo, name and tagline on the left, language switcher on the right
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 22.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MistriMark(Modifier.size(50.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Mistri", color = Palette.Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp)
                Text(
                    t(lang, S.APP_TAGLINE), color = Palette.Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            LanguageButton()
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp)) {
            val toMechanics: (Fault?) -> Unit = { f -> mechFault = f; owner = false; tab = 1 }
            when {
                owner -> OwnerScreen(lang) { owner = false }
                tab == 0 -> WatchScreen(lang, onOwner = { owner = true }, onMechanic = toMechanics)
                tab == 1 -> MechanicsScreen(lang, mechFault ?: recentIssue()?.fault)
                tab == 2 -> HistoryScreen(lang, onMechanic = toMechanics)
                else -> HelpScreen(lang)
            }
        }
        HorizontalDivider(color = Palette.Line, thickness = 1.dp)
        NavigationBar(containerColor = Palette.Card, tonalElevation = 0.dp) {
            val items = listOf(
                Triple(S.NAV_HOME, Icons.Rounded.Sensors, 0),
                Triple(S.NAV_MECHANICS, Icons.Rounded.Build, 1),
                Triple(S.NAV_HISTORY, Icons.Rounded.History, 2),
                Triple(S.NAV_HELP, Icons.Rounded.HelpOutline, 3),
            )
            items.forEach { (label, icon, idx) ->
                NavigationBarItem(
                    selected = tab == idx && !owner, onClick = { owner = false; if (idx == 1 && tab != 1) mechFault = null; tab = idx },
                    icon = { Icon(icon, null) },
                    label = { Text(t(lang, label), fontSize = 12.sp, fontWeight = if (tab == idx) FontWeight.Bold else FontWeight.Medium, maxLines = 1) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Palette.Ink, selectedTextColor = Palette.Ink,
                        indicatorColor = Palette.Yellow,
                        unselectedIconColor = Palette.Muted, unselectedTextColor = Palette.Muted,
                    ),
                )
            }
        }
    }
}
