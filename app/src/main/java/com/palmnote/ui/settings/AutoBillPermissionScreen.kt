package com.palmnote.ui.settings

import android.Manifest
import android.content.Intent
import android.content.ComponentName
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.palmnote.app.R
import com.palmnote.feature.autobill.PaymentConfirmAccessibilityService
import com.palmnote.feature.autobill.KeepAliveHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoBillPermissionScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refresh by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh++ }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val smsGranted = remember(refresh) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
    }
    val notificationGranted = remember(refresh) {
        val expected = ComponentName(context, com.palmnote.feature.autobill.PayNotificationListener::class.java)
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        enabled.split(':').any { raw -> ComponentName.unflattenFromString(raw)?.let { it == expected } == true }
    }
    val accessibilityGranted = remember(refresh) { PaymentConfirmAccessibilityService.isEnabled(context) }
    val batteryUnrestricted = remember(refresh) { KeepAliveHelper.isIgnoringBatteryOptimizations(context) }
    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }

    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.auto_bill_settings_title)) }, navigationIcon = {
            IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) }
        })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
            item { Text(stringResource(R.string.auto_bill_settings_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item {
                PermissionCard(stringResource(R.string.auto_bill_sms_title), stringResource(R.string.auto_bill_sms_desc), smsGranted,
                    stringResource(if (smsGranted) R.string.auto_bill_manage else R.string.auto_bill_authorize)) {
                    if (smsGranted) KeepAliveHelper.openAppDetails(context)
                    else if (Build.VERSION.SDK_INT >= 23) smsLauncher.launch(Manifest.permission.RECEIVE_SMS)
                }
            }
            item {
                PermissionCard(stringResource(R.string.auto_bill_notification_access_title), stringResource(R.string.auto_bill_notification_desc), notificationGranted,
                    stringResource(if (notificationGranted) R.string.auto_bill_manage else R.string.auto_bill_open_settings)) {
                    runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
            item {
                PermissionCard(stringResource(R.string.auto_bill_accessibility_title), stringResource(R.string.auto_bill_accessibility_desc), accessibilityGranted,
                    stringResource(if (accessibilityGranted) R.string.auto_bill_manage else R.string.auto_bill_open_settings)) {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            }
            item {
                PermissionCard(stringResource(R.string.auto_bill_background_title), stringResource(R.string.auto_bill_background_desc), batteryUnrestricted,
                    stringResource(if (batteryUnrestricted) R.string.auto_bill_manage else R.string.auto_bill_background_action)) {
                    if (batteryUnrestricted) KeepAliveHelper.openAppDetails(context) else KeepAliveHelper.requestIgnoreBatteryOptimizations(context)
                }
            }
            item { Text(stringResource(R.string.auto_bill_privacy_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun PermissionCard(title: String, description: String, granted: Boolean, action: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Icon(
                    if (granted) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (granted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        stringResource(if (granted) R.string.auto_bill_authorized else R.string.auto_bill_not_authorized),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (granted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onClick, modifier = Modifier.align(Alignment.End), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)) {
                Text(action)
            }
        }
    }
}
