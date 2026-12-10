package com.zuno.launcher

import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF0B1220)
private val Panel = Color(0xB8203048)
private val Line = Color(0x40D8E9FF)
private val Ice = Color(0xFFDDEEFF)
private val Muted = Color(0xFFA7B8CE)
private val Accent = Color(0xFF91C8FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ZunoApp() }
    }
}

private data class LaunchableApp(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

@Composable
private fun ZunoApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zuno_preferences", 0) }
    var page by remember { mutableStateOf("home") }
    var search by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf(emptyList<LaunchableApp>()) }
    var favouritePackages by remember {
        mutableStateOf(prefs.getStringSet("home_favourites", emptySet())?.toSet() ?: emptySet())
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            context.packageManager.queryIntentActivities(query, 0)
                .mapNotNull { info: ResolveInfo ->
                    val activityInfo = info.activityInfo ?: return@mapNotNull null
                    LaunchableApp(
                        label = info.loadLabel(context.packageManager).toString(),
                        packageName = activityInfo.packageName,
                        icon = info.loadIcon(context.packageManager)
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
        }
    }

    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF101D32), Color(0xFF172B45), Color(0xFF090F1B))
                    )
                )
                .padding(WindowInsets.safeDrawing.asPaddingValues())
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ZUNO", color = Ice, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                        Text("LAUNCHER", color = Muted, fontSize = 10.sp, letterSpacing = 3.sp)
                    }
                    Text(
                        SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date()),
                        color = Muted,
                        fontSize = 12.sp
                    )
                }

                Spacer(Modifier.height(24.dp))

                when (page) {
                    "apps" -> AppDrawer(apps, search, onSearch = { search = it }, onLaunch = { packageName ->
                        context.packageManager.getLaunchIntentForPackage(packageName)?.let(context::startActivity)
                    })
                    "settings" -> SettingsPage(prefs)
                    else -> HomePage(
                        apps = apps,
                        favouritePackages = favouritePackages,
                        onSaveFavourites = { selected ->
                            favouritePackages = selected
                            prefs.edit().putStringSet("home_favourites", selected.toSet()).apply()
                        },
                        onOpenApps = { page = "apps" },
                        onOpenSettings = { page = "settings" },
                        onLaunch = { packageName ->
                            context.packageManager.getLaunchIntentForPackage(packageName)?.let(context::startActivity)
                        }
                    )
                }

                Spacer(Modifier.weight(1f))
                NavigationBar(selected = page, onSelect = { page = it; if (it != "apps") search = "" })
            }
        }
    }
}

@Composable
private fun HomePage(
    apps: List<LaunchableApp>,
    favouritePackages: Set<String>,
    onSaveFavourites: (Set<String>) -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunch: (String) -> Unit
) {
    val hour = SimpleDateFormat("HH", Locale.getDefault()).format(Date()).toIntOrNull() ?: 12
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }

    var showFavouritePicker by remember { mutableStateOf(false) }
    if (showFavouritePicker) {
        FavouritePickerDialog(
            apps = apps,
            selectedPackages = favouritePackages,
            onDismiss = { showFavouritePicker = false },
            onSave = { selected -> onSaveFavourites(selected); showFavouritePicker = false }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.padding(top = 20.dp, bottom = 8.dp)) {
            Text(greeting, color = Muted, fontSize = 15.sp)
            Text(
                SimpleDateFormat("h:mm", Locale.getDefault()).format(Date()),
                color = Ice,
                fontSize = 62.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-3).sp
            )
            Text(
                SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()),
                color = Muted,
                fontSize = 14.sp
            )
        }

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Cloud, contentDescription = null, tint = Accent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Your space, your style", color = Ice, fontWeight = FontWeight.SemiBold)
                    Text("Add widgets and make Zuno yours", color = Muted, fontSize = 12.sp)
                }
                Icon(Icons.Rounded.Tune, contentDescription = "Customize", tint = Accent, modifier = Modifier.size(22.dp).clickable(onClick = onOpenSettings))
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Favourites", color = Ice, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Edit", color = Accent, fontSize = 12.sp, modifier = Modifier.clickable { showFavouritePicker = true }.padding(end = 14.dp))
                Text("All apps  →", color = Accent, fontSize = 13.sp, modifier = Modifier.clickable(onClick = onOpenApps))
            }
        }

        val favourites = apps.filter { it.packageName in favouritePackages }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            favourites.forEach { app ->
                Column(
                    modifier = Modifier.weight(1f).clickable { onLaunch(app.packageName) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppIcon(app.icon, 48)
                    Spacer(Modifier.height(7.dp))
                    Text(app.label, color = Ice, fontSize = 10.sp, maxLines = 1)
                }
            }
            if (favourites.isEmpty()) {
                Text("Tap Edit to choose your favourite apps", color = Muted, fontSize = 12.sp)
            }
        }

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CalendarMonth, tint = Accent, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Make it yours", color = Ice, fontWeight = FontWeight.SemiBold)
                    Text("Explore appearance and glass settings", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
}


@Composable
private fun FavouritePickerDialog(
    apps: List<LaunchableApp>,
    selectedPackages: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    var selected by remember { mutableStateOf(selectedPackages.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose favourites") },
        text = {
            if (apps.isEmpty()) {
                Text("Your installed apps are still loading.")
            } else {
                LazyColumn {
                    lazyItems(apps, key = { it.packageName }) { app ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                selected = if (app.packageName in selected) selected - app.packageName
                                else selected + app.packageName
                            }.padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIcon(app.icon, 34)
                            Text(app.label, modifier = Modifier.weight(1f).padding(start = 12.dp), maxLines = 1)
                            Checkbox(
                                checked = app.packageName in selected,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + app.packageName else selected - app.packageName
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selected) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AppDrawer(
    apps: List<LaunchableApp>,
    search: String,
    onSearch: (String) -> Unit,
    onLaunch: (String) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Text("Applications", color = Ice, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("${apps.size} apps available", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, tint = Muted, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = search,
                    onValueChange = onSearch,
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Ice, fontSize = 15.sp),
                    decorationBox = { inner ->
                        Box {
                            if (search.isEmpty()) Text("Search applications", color = Muted, fontSize = 15.sp)
                            inner()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        val filtered = apps.filter { it.label.contains(search, ignoreCase = true) }
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                Column(
                    Modifier.clickable { onLaunch(app.packageName) }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppIcon(app.icon, 43)
                    Spacer(Modifier.height(6.dp))
                    Text(app.label, color = Ice, fontSize = 10.sp, maxLines = 2, lineHeight = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsPage(prefs: android.content.SharedPreferences) {
    var master by remember { mutableStateOf(prefs.getBoolean("glass_master", true)) }
    var premium by remember { mutableStateOf(prefs.getBoolean("glass_premium", true)) }
    var minimal by remember { mutableStateOf(prefs.getBoolean("glass_minimal", false)) }
    var adaptive by remember { mutableStateOf(prefs.getBoolean("glass_adaptive", true)) }
    var reflections by remember { mutableStateOf(prefs.getBoolean("reflections", true)) }
    var blur by remember { mutableStateOf(prefs.getBoolean("blur", true)) }
    var transparency by remember { mutableStateOf(prefs.getBoolean("transparency", true)) }
    var subtle by remember { mutableStateOf(prefs.getBoolean("subtle", true)) }
    var wallpaper by remember { mutableStateOf(prefs.getBoolean("wallpaper_adaptation", true)) }

    fun save(key: String, value: Boolean) { prefs.edit().putBoolean(key, value).apply() }

    Column(Modifier.fillMaxSize()) {
        Text("Personalization", color = Ice, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Shape your Zuno experience", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        GlassCard {
            SettingSwitch("Liquid Glass effects", "Master switch for all glass styling", master) {
                master = it; save("glass_master", it)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("GLASS STYLES", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        GlassCard {
            SettingSwitch("Premium", "Reflections, blur and transparency", premium) {
                premium = it; save("glass_premium", it)
            }
            if (premium) {
                SettingSwitch("Reflections", "Glass highlights and reflections", reflections) {
                    reflections = it; save("reflections", it)
                }
                SettingSwitch("Background blur", "Soft depth behind glass surfaces", blur) {
                    blur = it; save("blur", it)
                }
                SettingSwitch("Transparency", "Control translucent surfaces", transparency) {
                    transparency = it; save("transparency", it)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        GlassCard {
            SettingSwitch("Minimal", "Subtle transparency and blur", minimal) {
                minimal = it; save("glass_minimal", it)
            }
            if (minimal) {
                SettingSwitch("Subtle transparency", "Keep panels light and understated", subtle) {
                    subtle = it; save("subtle", it)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        GlassCard {
            SettingSwitch("Adaptive", "Automatically adapts to wallpaper", adaptive) {
                adaptive = it; save("glass_adaptive", it)
            }
            if (adaptive) {
                SettingSwitch("Wallpaper adaptation", "Use wallpaper colors for accents", wallpaper) {
                    wallpaper = it; save("wallpaper_adaptation", it)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (master) "Glass effects are enabled. You can combine all three styles." else "Glass effects are paused. Your settings are saved.",
            color = Muted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ice, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun GlassCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Box(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun AppIcon(drawable: Drawable, size: Int) {
    AndroidView(
        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setImageDrawable(drawable) } },
        update = { it.setImageDrawable(drawable) },
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape(13.dp))
    )
}

@Composable
private fun NavigationBar(selected: String, onSelect: (String) -> Unit) {
    GlassCard {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavigationItem("home", "Home", Icons.Rounded.Home, selected, onSelect)
            NavigationItem("apps", "Apps", Icons.Rounded.Apps, selected, onSelect)
            NavigationItem("settings", "Style", Icons.Rounded.Settings, selected, onSelect)
        }
    }
}

@Composable
private fun NavigationItem(
    route: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier.clickable { onSelect(route) }.padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = if (selected == route) Accent else Muted)
        Text(label, color = if (selected == route) Ice else Muted, fontSize = 10.sp)
    }
}
