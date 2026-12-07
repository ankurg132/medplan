package com.example.medplan

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.medplan.alarm.DoseActions
import com.example.medplan.alarm.DoseAlarmScheduler
import com.example.medplan.data.MedPlanStore
import com.example.medplan.data.Medicine
import com.example.medplan.data.snapshot
import com.example.medplan.ui.AddMedicationSheet
import com.example.medplan.ui.BoardController
import com.example.medplan.ui.SettingsScreen
import com.example.medplan.ui.TodayScreen
import com.example.medplan.ui.theme.MedPlanTheme
import com.example.medplan.worker.ReconcileScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MedPlanTheme {
                MedPlanRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    companion object {
        const val EXTRA_DOSE_ID = "dose_id"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MedPlanRoot() {
    val context = LocalContext.current
    val view = LocalView.current
    val controller = remember { BoardController(context) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showSheet by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Medicine?>(null) }
    var focusId by remember { mutableLongStateOf(-1L) }
    var notificationsOn by remember { mutableStateOf(notificationsAllowed(context)) }
    var exactAlarmsOn by remember { mutableStateOf(DoseAlarmScheduler.canScheduleExact(context)) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsOn = notificationsAllowed(context)
    }
    val lifecycle = LocalLifecycleOwner.current

    DisposableEffect(controller) {
        controller.start()
        onDispose { controller.stop() }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val activity = context as? Activity
                focusId = activity?.intent?.getLongExtra(MainActivity.EXTRA_DOSE_ID, -1L) ?: -1L
                notificationsOn = notificationsAllowed(context)
                exactAlarmsOn = DoseAlarmScheduler.canScheduleExact(context)
                controller.reload()
                ReconcileScheduler.enqueue(context)
            }
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && !notificationsAllowed(context)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        while (true) {
            delay(30_000)
            controller.tick()
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (!showSettings) {
                FloatingActionButton(onClick = { showSheet = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add medicine")
                }
            }
        },
    ) { padding ->
        if (showSettings) {
            SettingsScreen(
                onBack = { showSettings = false },
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!notificationsOn) {
                PermissionBanner(
                    text = "Notifications are off, so a due dose can only show up inside the app.",
                    action = "Allow",
                    onClick = { openNotificationSettings(context) },
                )
            }
            if (!exactAlarmsOn) {
                PermissionBanner(
                    text = "Exact alarms are off. Reminders may arrive late until you allow them.",
                    action = "Allow",
                    onClick = { openExactAlarmSettings(context) },
                )
            }
            TodayScreen(
                controller = controller,
                focusId = focusId,
                onTaken = { dose ->
                    hapticConfirm(view)
                    val shot = dose.snapshot()
                    DoseActions.taken(context, dose.id)
                    scope.launch {
                        val result = snackbar.showSnackbar(
                            message = "${dose.name} marked taken",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            MedPlanStore(context).restore(shot)
                            ReconcileScheduler.enqueue(context)
                        }
                    }
                },
                onSnooze = { dose -> DoseActions.snooze(context, dose.id) },
                onSkip = { dose -> DoseActions.skip(context, dose.id) },
                onUnskip = { dose -> DoseActions.unskip(context, dose.id) },
                onDelete = { pendingDelete = it },
                onOpenSettings = { showSettings = true },
            )
        }
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            AddMedicationSheet(onSaved = { showSheet = false })
        }
    }

    pendingDelete?.let { medicine ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove ${medicine.name}?") },
            text = { Text("Today's remaining reminders for it will stop.") },
            confirmButton = {
                TextButton(onClick = {
                    DoseActions.removeMedicine(context, medicine.id)
                    pendingDelete = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Keep") }
            },
        )
    }
}

@Composable
private fun PermissionBanner(text: String, action: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text, modifier = Modifier.weight(1f).padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onClick) { Text(action) }
        }
    }
}

private fun notificationsAllowed(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT < 33) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}

private fun openNotificationSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private fun openExactAlarmSettings(context: android.content.Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).setData(Uri.parse("package:${context.packageName}"))
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:${context.packageName}"))
    }
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun hapticConfirm(view: android.view.View) {
    val feedback = if (Build.VERSION.SDK_INT >= 30) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.CONTEXT_CLICK
    }
    view.performHapticFeedback(feedback)
}
