package com.evan17g.screenlimiter.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evan17g.screenlimiter.data.InstalledAppInfo
import com.evan17g.screenlimiter.model.AppLimitConfig
import com.evan17g.screenlimiter.service.ScreenLimiterAccessibilityService
import com.evan17g.screenlimiter.ui.theme.ScreenLimiterTheme
import kotlin.math.roundToInt

@Composable
fun ScreenLimiterMainScreen(
    viewModel: MainViewModel = viewModel()
) {
    val limitedApps by viewModel.limitedApps.collectAsState()
    val isServiceEnabled by viewModel.isServiceEnabled.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val isLoadingInstalledApps by viewModel.isLoadingInstalledApps.collectAsState()

    ScreenLimiterMainContent(
        limitedApps = limitedApps,
        isServiceEnabled = isServiceEnabled,
        installedApps = installedApps,
        isLoadingInstalledApps = isLoadingInstalledApps,
        onToggleService = { viewModel.toggleServiceEnabled() },
        onToggleAppLimit = { viewModel.toggleAppLimitEnabled(it) },
        onUpdateAppConfig = { viewModel.updateAppConfig(it) },
        onAddAppLimit = { viewModel.addAppLimit(it) },
        onRemoveAppLimit = { viewModel.removeAppLimit(it) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenLimiterMainContent(
    limitedApps: List<AppLimitConfig>,
    isServiceEnabled: Boolean,
    installedApps: List<InstalledAppInfo>,
    isLoadingInstalledApps: Boolean,
    onToggleService: () -> Unit,
    onToggleAppLimit: (String) -> Unit,
    onUpdateAppConfig: (AppLimitConfig) -> Unit,
    onAddAppLimit: (AppLimitConfig) -> Unit,
    onRemoveAppLimit: (String) -> Unit
) {
    val context = LocalContext.current
    var isAccessibilityEnabled by remember { mutableStateOf(isAccessibilityServiceEnabled(context)) }

    // Observe lifecycle ON_RESUME to re-check accessibility permission when user returns from Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = isAccessibilityServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var editingAppConfig by remember { mutableStateOf<AppLimitConfig?>(null) }
    var isAddingApp by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Screen Limiter",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { isAddingApp = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Limited App"
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                if (!isAccessibilityEnabled) {
                    AccessibilityPermissionCard(
                        onEnableClick = {
                            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            context.startActivity(intent)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                ServiceStatusCard(
                    isServiceEnabled = isServiceEnabled,
                    activeAppCount = limitedApps.count { it.isEnabled },
                    onToggleService = onToggleService
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monitored Applications (${limitedApps.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (limitedApps.isEmpty()) {
                item {
                    EmptyAppsCard(onAddClick = { isAddingApp = true })
                }
            } else {
                items(
                    items = limitedApps,
                    key = { it.packageName }
                ) { appConfig ->
                    AppLimitCard(
                        config = appConfig,
                        onToggleEnabled = { onToggleAppLimit(appConfig.packageName) },
                        onEditClick = { editingAppConfig = appConfig },
                        onDeleteClick = { onRemoveAppLimit(appConfig.packageName) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    editingAppConfig?.let { config ->
        ConfigureAppDialog(
            config = config,
            onDismiss = { editingAppConfig = null },
            onSave = { updated ->
                onUpdateAppConfig(updated)
                editingAppConfig = null
            }
        )
    }

    if (isAddingApp) {
        AddAppDialog(
            installedApps = installedApps,
            isLoading = isLoadingInstalledApps,
            existingPackages = limitedApps.map { it.packageName }.toSet(),
            onDismiss = { isAddingApp = false },
            onAppSelected = { newConfig ->
                onAddAppLimit(newConfig)
                isAddingApp = false
            }
        )
    }
}

@Composable
fun AccessibilityPermissionCard(onEnableClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Accessibility Permission Required",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ScreenLimiter needs Accessibility Service permission to detect when monitored apps open and display launch delays.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onEnableClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Enable in Settings")
            }
        }
    }
}

private fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val accessibilityManager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
    val enabledServices = accessibilityManager.getEnabledAccessibilityServiceList(
        AccessibilityServiceInfo.FEEDBACK_GENERIC or AccessibilityServiceInfo.FEEDBACK_ALL_MASK
    )
    val expectedComponentName = ComponentName(context, ScreenLimiterAccessibilityService::class.java)
    return enabledServices.any {
        ComponentName.unflattenFromString(it.id) == expectedComponentName
    }
}

@Composable
fun ServiceStatusCard(
    isServiceEnabled: Boolean,
    activeAppCount: Int,
    onToggleService: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isServiceEnabled) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isServiceEnabled) "Limiter Active" else "Limiter Paused",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isServiceEnabled) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isServiceEnabled) {
                        "$activeAppCount app${if (activeAppCount != 1) "s" else ""} currently monitored"
                    } else {
                        "Tap switch to enable app delay & grayscale monitoring"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isServiceEnabled) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    }
                )
            }
            Switch(
                checked = isServiceEnabled,
                onCheckedChange = { onToggleService() }
            )
        }
    }
}

@Composable
fun AppLimitCard(
    config: AppLimitConfig,
    onToggleEnabled: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    AppIcon(
                        packageName = config.packageName,
                        appName = config.appName,
                        modifier = Modifier.size(44.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = config.appName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = config.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = config.isEnabled,
                    onCheckedChange = { onToggleEnabled() }
                )
            }

            AnimatedVisibility(visible = config.isEnabled) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ConfigBadge(
                            icon = Icons.Default.HourglassBottom,
                            label = "Delay: ${config.startDelaySeconds}s",
                            modifier = Modifier.weight(1f)
                        )
                        ConfigBadge(
                            icon = Icons.Default.Palette,
                            label = "Grayscale: ${config.grayscaleDurationMinutes}m / ${config.grayscaleIntervalMinutes}m",
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove App",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Configure Limits",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun ConfigBadge(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyAppsCard(onAddClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Apps,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No Applications Monitored",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Add apps you wish to limit start delays and grayscale intervals for.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onAddClick) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add First App")
            }
        }
    }
}

@Composable
fun ConfigureAppDialog(
    config: AppLimitConfig,
    onDismiss: () -> Unit,
    onSave: (AppLimitConfig) -> Unit
) {
    var delaySec by remember { mutableFloatStateOf(config.startDelaySeconds.toFloat()) }
    var intervalMin by remember { mutableFloatStateOf(config.grayscaleIntervalMinutes.toFloat()) }
    var durationMin by remember { mutableFloatStateOf(config.grayscaleDurationMinutes.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Configure ${config.appName}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. App Launch Delay Settings
                Text(
                    text = "App Launch Delay",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${delaySec.roundToInt()} seconds delay before opening app",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = delaySec,
                    onValueChange = { delaySec = it },
                    valueRange = 0f..60f,
                    steps = 59
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Grayscale Frequency Settings
                Text(
                    text = "Grayscale Trigger Frequency",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Every ${intervalMin.roundToInt()} minutes",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = intervalMin,
                    onValueChange = { intervalMin = it },
                    valueRange = 1f..30f,
                    steps = 28
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 3. Grayscale Duration Settings
                Text(
                    text = "Grayscale Duration",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Stays grayscale for ${durationMin.roundToInt()} minute(s)",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = durationMin,
                    onValueChange = { durationMin = it },
                    valueRange = 1f..10f,
                    steps = 8
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        config.copy(
                            startDelaySeconds = delaySec.roundToInt(),
                            grayscaleIntervalMinutes = intervalMin.roundToInt(),
                            grayscaleDurationMinutes = durationMin.roundToInt()
                        )
                    )
                }
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddAppDialog(
    installedApps: List<InstalledAppInfo>,
    isLoading: Boolean,
    existingPackages: Set<String>,
    onDismiss: () -> Unit,
    onAppSelected: (AppLimitConfig) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val availableApps = remember(installedApps, existingPackages, searchQuery) {
        installedApps
            .filterNot { existingPackages.contains(it.packageName) }
            .filter { app ->
                searchQuery.isEmpty() ||
                        app.appName.contains(searchQuery, ignoreCase = true) ||
                        app.packageName.contains(searchQuery, ignoreCase = true)
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select App to Limit",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search installed apps...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search"
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (availableApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No apps matching \"$searchQuery\""
                            else "All installed apps are already monitored.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = availableApps,
                            key = { it.packageName }
                        ) { app ->
                            OutlinedButton(
                                onClick = {
                                    onAppSelected(
                                        AppLimitConfig(
                                            packageName = app.packageName,
                                            appName = app.appName,
                                            isEnabled = true,
                                            startDelaySeconds = 15,
                                            grayscaleIntervalMinutes = 5,
                                            grayscaleDurationMinutes = 2
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.Start,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppIcon(
                                        packageName = app.packageName,
                                        appName = app.appName,
                                        iconDrawable = app.icon,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.appName,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.packageName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.outline,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun ScreenLimiterMainScreenPreview() {
    ScreenLimiterTheme {
        ScreenLimiterMainContent(
            limitedApps = listOf(
                AppLimitConfig("com.instagram.android", "Instagram", true, 15, 5, 2),
                AppLimitConfig("com.zhiliaoapp.musically", "TikTok", true, 20, 5, 3)
            ),
            isServiceEnabled = true,
            installedApps = emptyList(),
            isLoadingInstalledApps = false,
            onToggleService = {},
            onToggleAppLimit = {},
            onUpdateAppConfig = {},
            onAddAppLimit = {},
            onRemoveAppLimit = {}
        )
    }
}
