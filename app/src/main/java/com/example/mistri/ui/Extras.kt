package com.example.mistri.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mistri.core.Fault
import com.example.mistri.core.Mechanic
import com.example.mistri.core.Mechanics
import com.example.mistri.core.Owner
import com.example.mistri.core.Shop
import com.example.mistri.core.faultKey
import com.example.mistri.i18n.Lang
import com.example.mistri.i18n.S
import com.example.mistri.i18n.t

// ---------------------------------------------------------------------------------------------
// Alert the owner (from Mistri v1)
// ---------------------------------------------------------------------------------------------

@Composable
fun OwnerScreen(lang: Lang, onBack: () -> Unit) {
    var text by remember { mutableStateOf(Owner.number ?: "") }
    var error by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val askSms = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending?.invoke(); pending = null
    }
    fun withSms(action: () -> Unit) {
        if (Owner.canSend()) action() else { pending = action; askSms.launch(Manifest.permission.SEND_SMS) }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
        PageTitle(t(lang, S.OWNER_TITLE))
        Text(t(lang, S.OWNER_BODY), color = Palette.Muted, fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            text, { text = it; error = false }, singleLine = true,
            placeholder = { Text(t(lang, S.OWNER_NUMBER), color = Palette.Muted) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            isError = error, shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Palette.Yellow, unfocusedBorderColor = Palette.Line, cursorColor = Palette.Ink,
                focusedContainerColor = Palette.Card, unfocusedContainerColor = Palette.Card,
            ),
            modifier = Modifier.fillMaxWidth().height(62.dp),
        )
        if (error) Text(t(lang, S.BAD_NUMBER), color = Palette.Red, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp, start = 12.dp))
        Spacer(Modifier.height(14.dp))
        PrimaryButton(t(lang, S.SAVE_NUMBER), {
            if (Owner.cleanNumber(text) == null) error = true
            else withSms { Owner.save(text) }
        })
        Owner.number?.let { n ->
            Spacer(Modifier.height(12.dp))
            Text(t(lang, S.OWNER_SAVED).format(n), color = Palette.Green, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp))
            Spacer(Modifier.height(12.dp))
            SecondaryButton(t(lang, S.SEND_TEST), { withSms { Owner.sendTest() } })
            Spacer(Modifier.height(12.dp))
            SecondaryButton(t(lang, S.TURN_OFF_SMS), { Owner.clear(); text = "" })
        }
        Owner.note?.let { note ->
            Spacer(Modifier.height(12.dp))
            val color = when (note) { S.SMS_SENT -> Palette.Green; S.SMS_SENDING -> Palette.Muted; else -> Palette.Red }
            Text(t(lang, note), color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp))
        }
        Spacer(Modifier.height(12.dp))
        SecondaryButton(t(lang, S.BACK), onBack)
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Mechanics near you (offline list)
// ---------------------------------------------------------------------------------------------

private fun shopLabel(s: Shop) = when (s) {
    Shop.MOTOR -> S.CAT_MOTOR
    Shop.ELECTRIC -> S.CAT_ELECTRIC
    Shop.WELD -> S.CAT_WELD
    Shop.MECHANIC -> S.CAT_MECH
}

private fun shopIcon(s: Shop): ImageVector = when (s) {
    Shop.MOTOR -> Icons.Rounded.Settings
    Shop.ELECTRIC -> Icons.Rounded.Bolt
    Shop.WELD -> Icons.Rounded.Hardware
    Shop.MECHANIC -> Icons.Rounded.Build
}

@Composable
fun MechanicsScreen(lang: Lang, fault: Fault?) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(Mechanics.hasLocationPermission(context)) }
    var attempt by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var noLocation by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Mechanic>?>(null) }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        allowed = r.values.any { it }; attempt++
    }

    LaunchedEffect(allowed, attempt, fault) {
        if (!allowed) return@LaunchedEffect
        loading = true; noLocation = false
        val here = Mechanics.locate(context)
        if (here == null) { noLocation = true; results = null } else results = Mechanics.near(context, here.latitude, here.longitude, fault)
        loading = false
    }

    fun open(uri: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri))) }
            .onFailure { Toast.makeText(context, "No app can open this.", Toast.LENGTH_SHORT).show() }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
        PageTitle(t(lang, S.MECH_TITLE))
        Text(
            t(lang, S.MECH_FOR).format(fault?.let { t(lang, faultKey(it)) } ?: t(lang, S.MECH_GENERAL)),
            color = if (fault != null) Palette.Red else Palette.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(50))
                .background(if (fault != null) Palette.Red.copy(alpha = 0.10f) else Palette.Yellow.copy(alpha = 0.22f))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
        Spacer(Modifier.height(16.dp))

        when {
            !allowed -> Card {
                Column {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.LocationOn, null, tint = Palette.Ink)
                        Spacer(Modifier.width(10.dp))
                        Text(t(lang, S.MECH_NEED_LOCATION), color = Palette.Ink, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(t(lang, S.ALLOW_LOCATION), {
                        askLocation.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                    })
                }
            }
            loading -> Row(Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Palette.Yellow, strokeWidth = 3.dp, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Text(t(lang, S.MECH_FINDING), color = Palette.Muted, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            noLocation -> Card {
                Column {
                    Text(t(lang, S.MECH_NO_LOCATION), color = Palette.Ink, fontSize = 16.sp, lineHeight = 22.sp)
                    Spacer(Modifier.height(12.dp))
                    SecondaryButton(t(lang, S.ALLOW_LOCATION), { attempt++ })
                }
            }
            results.isNullOrEmpty() -> Card { Text(t(lang, S.MECH_NONE), color = Palette.Ink, fontSize = 16.sp) }
            else -> results!!.forEach { m -> MechanicCard(m, lang, onCall = { open("tel:${m.phone}") }, onGo = {
                open("geo:${m.lat},${m.lon}?q=${m.lat},${m.lon}(${Uri.encode(m.name)})")
            }) }
        }

        Spacer(Modifier.height(8.dp))
        SecondaryButton(t(lang, S.MECH_OPEN_MAPS), {
            open("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(Mechanics.mapQuery(fault)))
        }, icon = Icons.Rounded.Map)
        Spacer(Modifier.height(10.dp))
        Text(t(lang, S.MECH_SOURCE), color = Palette.Muted, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(horizontal = 8.dp))
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MechanicCard(m: Mechanic, lang: Lang, onCall: () -> Unit, onGo: () -> Unit) {
    Card(Modifier.padding(bottom = 12.dp), padding = 16) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Palette.Yellow), contentAlignment = Alignment.Center) {
                    Icon(shopIcon(m.shop), null, tint = Palette.Ink)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.name, color = Palette.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        t(lang, shopLabel(m.shop)) + " · " + t(lang, S.MECH_KM).format(if (m.km < 10) "%.1f".format(m.km) else "%.0f".format(m.km)),
                        color = Palette.Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    )
                    if (m.place.isNotBlank()) Text(m.place, color = Palette.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (m.phone.isNotBlank()) Pill(t(lang, S.MECH_CALL), Icons.Rounded.Call, Palette.Green, Color.White, onCall)
                Pill(t(lang, S.MECH_DIRECTIONS), Icons.Rounded.Directions, Palette.Card, Palette.Ink, onGo)
            }
        }
    }
}

@Composable
private fun Pill(label: String, icon: ImageVector, bg: Color, fg: Color, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(bg)
            .border(1.5.dp, if (bg == Palette.Card) Palette.Line else bg, RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
        Text(label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}
