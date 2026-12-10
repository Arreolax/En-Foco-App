package com.example.recuerdameahora.ui

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.recuerdameahora.FocusLockActivity
import com.example.recuerdameahora.data.SettingsDataStore
import com.example.recuerdameahora.data.Task
import com.example.recuerdameahora.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val sharedDateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
private val sharedDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
private val sharedTimeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val context = LocalContext.current

    val tasks by viewModel.tasks.collectAsState()
    val isAlarmEnabled by viewModel.isAlarmEnabled.collectAsState()
    val alarmMode by viewModel.alarmMode.collectAsState()
    val fixedHour by viewModel.fixedHour.collectAsState()
    val fixedMinute by viewModel.fixedMinute.collectAsState()
    val intervalMinutes by viewModel.intervalMinutes.collectAsState()
    val unlockWord by viewModel.unlockWord.collectAsState()
    val useRandomWord by viewModel.useRandomWord.collectAsState()
    val alarmSoundUri by viewModel.alarmSoundUri.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<Task?>(null) }

    var hasNotificationPermission by remember { mutableStateOf(checkNotificationPermission(context)) }
    var hasExactAlarmPermission by remember { mutableStateOf(checkExactAlarmPermission(context)) }
    var hasFullScreenIntentPermission by remember { mutableStateOf(checkFullScreenIntentPermission(context)) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    DisposableEffect(Unit) {
        hasNotificationPermission = checkNotificationPermission(context)
        hasExactAlarmPermission = checkExactAlarmPermission(context)
        hasFullScreenIntentPermission = checkFullScreenIntentPermission(context)
        onDispose { }
    }

    val pendingCount = remember(tasks) { tasks.count { !it.isCompleted } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("En Foco: Organiza y concéntrate!", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddTaskDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar Tarea")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PermissionsBanner(
                hasNotificationPermission = hasNotificationPermission,
                hasExactAlarmPermission = hasExactAlarmPermission,
                hasFullScreenIntentPermission = hasFullScreenIntentPermission,
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onRequestExactAlarmPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    }
                },
                onRequestFullScreenIntentPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    }
                }
            )

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Tareas ($pendingCount)") },
                    icon = { Icon(Icons.Default.List, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Concentración") },
                    icon = { Icon(Icons.Default.CenterFocusStrong, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Alarma") },
                    icon = { Icon(Icons.Default.Alarm, contentDescription = null) }
                )
            }

            when (selectedTab) {
                0 -> TaskListSection(
                    tasks = tasks,
                    onToggleCompleted = { viewModel.toggleTaskCompleted(it) },
                    onEditTask = { taskToEdit = it },
                    onDeleteTask = { viewModel.deleteTask(it) }
                )
                1 -> FocusSection(
                    onStartFocus = { minutes ->
                        val intent = Intent(context, FocusLockActivity::class.java).apply {
                            putExtra(FocusLockActivity.EXTRA_FOCUS_MINUTES, minutes)
                        }
                        context.startActivity(intent)
                    }
                )
                2 -> AlarmSettingsSection(
                    isAlarmEnabled = isAlarmEnabled,
                    alarmMode = alarmMode,
                    fixedHour = fixedHour,
                    fixedMinute = fixedMinute,
                    intervalMinutes = intervalMinutes,
                    unlockWord = unlockWord,
                    useRandomWord = useRandomWord,
                    alarmSoundUri = alarmSoundUri,
                    onToggleAlarm = { viewModel.setAlarmEnabled(it) },
                    onModeChange = { viewModel.setAlarmMode(it) },
                    onFixedTimeChange = { h, m -> viewModel.setFixedTime(h, m) },
                    onIntervalChange = { viewModel.setIntervalMinutes(it) },
                    onUnlockWordChange = { viewModel.setUnlockWord(it) },
                    onUseRandomWordChange = { viewModel.setUseRandomWord(it) },
                    onAlarmSoundUriChange = { viewModel.setAlarmSoundUri(it) },
                    onTestAlarm = { viewModel.triggerTestAlarm(context) }
                )
            }
        }
    }

    if (showAddTaskDialog) {
        TaskDialog(
            title = "Nueva Tarea",
            initialTitle = "",
            initialDescription = "",
            initialDueDate = null,
            initialIsDailyRepeat = false,
            onDismiss = { showAddTaskDialog = false },
            onConfirm = { title, description, dueDate, isDailyRepeat ->
                viewModel.addTask(title, description, dueDate, isDailyRepeat)
                showAddTaskDialog = false
            }
        )
    }

    taskToEdit?.let { task ->
        TaskDialog(
            title = "Editar Tarea",
            initialTitle = task.title,
            initialDescription = task.description,
            initialDueDate = task.dueDate,
            initialIsDailyRepeat = task.isDailyRepeat,
            onDismiss = { taskToEdit = null },
            onConfirm = { title, description, dueDate, isDailyRepeat ->
                viewModel.updateTask(
                    task.copy(
                        title = title,
                        description = description,
                        dueDate = dueDate,
                        isDailyRepeat = isDailyRepeat
                    )
                )
                taskToEdit = null
            }
        )
    }
}

@Composable
fun FocusSection(onStartFocus: (Int) -> Unit) {
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var customMinutesInput by remember { mutableStateOf("25") }

    val presetOptions = remember { listOf(15, 25, 45, 60) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Modo Concentración Estricto",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Bloquea el uso del teléfono durante el tiempo seleccionado para evitar distracciones. No emitirá ningún sonido.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Duración de la sesión",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                presetOptions.forEach { min ->
                    FilterChip(
                        selected = selectedMinutes == min,
                        onClick = {
                            selectedMinutes = min
                            customMinutesInput = min.toString()
                        },
                        label = { Text("$min min") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = customMinutesInput,
                onValueChange = { input ->
                    if (input.all { it.isDigit() } && input.length <= 3) {
                        customMinutesInput = input
                        val parsed = input.toIntOrNull()
                        if (parsed != null && parsed > 0) {
                            selectedMinutes = parsed
                        }
                    }
                },
                label = { Text("Minutos personalizados") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(0.6f)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$selectedMinutes min",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Tiempo de enfoque",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { onStartFocus(selectedMinutes) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.CenterFocusStrong, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Iniciar Modo Concentración",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
fun PermissionsBanner(
    hasNotificationPermission: Boolean,
    hasExactAlarmPermission: Boolean,
    hasFullScreenIntentPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onRequestFullScreenIntentPermission: () -> Unit
) {
    val showBanner = !hasNotificationPermission || !hasExactAlarmPermission || !hasFullScreenIntentPermission

    AnimatedVisibility(visible = showBanner) {
        Column(modifier = Modifier.padding(8.dp)) {
            if (!hasNotificationPermission) {
                PermissionCard(
                    title = "Permiso de Notificaciones Requerido",
                    description = "Necesario para mostrar alertas de alarmas.",
                    buttonText = "Conceder",
                    onClick = onRequestNotificationPermission
                )
            }
            if (!hasExactAlarmPermission) {
                PermissionCard(
                    title = "Permiso de Alarma Exacta Requerido",
                    description = "Necesario para hacer sonar la alarma a la hora configurada.",
                    buttonText = "Configurar",
                    onClick = onRequestExactAlarmPermission
                )
            }
            if (!hasFullScreenIntentPermission) {
                PermissionCard(
                    title = "Permiso de Intento en Pantalla Completa",
                    description = "Necesario para mostrar la pantalla de alarma sobre la pantalla de bloqueo.",
                    buttonText = "Permitir",
                    onClick = onRequestFullScreenIntentPermission
                )
            }
        }
    }
}

@Composable
fun PermissionCard(
    title: String,
    description: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(buttonText)
            }
        }
    }
}

@Composable
fun TaskListSection(
    tasks: List<Task>,
    onToggleCompleted: (Task) -> Unit,
    onEditTask: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit
) {
    if (tasks.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "¡No hay tareas registradas!\nPresiona + para crear una nueva.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        val pendingTasks = remember(tasks) { tasks.filter { !it.isCompleted } }
        val completedTasks = remember(tasks) { tasks.filter { it.isCompleted } }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            if (pendingTasks.isNotEmpty()) {
                item {
                    Text(
                        text = "Pendientes (${pendingTasks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                items(pendingTasks, key = { it.id }) { task ->
                    TaskItem(
                        task = task,
                        onToggleCompleted = { onToggleCompleted(task) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task) }
                    )
                }
            }

            if (completedTasks.isNotEmpty()) {
                item {
                    Text(
                        text = "Completadas (${completedTasks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )
                }
                items(completedTasks, key = { it.id }) { task ->
                    TaskItem(
                        task = task,
                        onToggleCompleted = { onToggleCompleted(task) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task) }
                    )
                }
            }
        }
    }
}

@Composable
fun TaskItem(
    task: Task,
    onToggleCompleted: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (task.isCompleted)
                MaterialTheme.colorScheme.surfaceVariant
            else
                MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleCompleted) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .border(
                            width = 2.dp,
                            color = if (task.isCompleted) TaskCompletedCheckFill else TaskCompletedCheckBorder,
                            shape = CircleShape
                        )
                        .background(
                            color = if (task.isCompleted) TaskCompletedCheckFill else TaskUncompletedCheckFill,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Completada",
                            tint = TaskCompletedCheckIcon,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = task.title,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (task.dueDate != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (task.isDailyRepeat)
                            "Diario a las ${sharedTimeFormat.format(Date(task.dueDate))}"
                        else
                            "Límite: ${sharedDateTimeFormat.format(Date(task.dueDate))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TaskOverdueText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Editar Tarea")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar Tarea")
            }
        }
    }
}

fun getRingtoneTitle(context: Context, uriString: String): String {
    if (uriString.isBlank()) return "Predeterminado del sistema"
    return try {
        val ringtone = RingtoneManager.getRingtone(context, Uri.parse(uriString))
        ringtone?.getTitle(context) ?: "Tono personalizado"
    } catch (e: Exception) {
        "Tono personalizado"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmSettingsSection(
    isAlarmEnabled: Boolean,
    alarmMode: String,
    fixedHour: Int,
    fixedMinute: Int,
    intervalMinutes: Int,
    unlockWord: String,
    useRandomWord: Boolean,
    alarmSoundUri: String,
    onToggleAlarm: (Boolean) -> Unit,
    onModeChange: (String) -> Unit,
    onFixedTimeChange: (Int, Int) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onUnlockWordChange: (String) -> Unit,
    onUseRandomWordChange: (Boolean) -> Unit,
    onAlarmSoundUriChange: (String) -> Unit,
    onTestAlarm: () -> Unit
) {
    val context = LocalContext.current
    var showTimePicker by remember { mutableStateOf(false) }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            onAlarmSoundUriChange(uri?.toString() ?: "")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Estado de la Alarma", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isAlarmEnabled) "Alarma Estricta Activa" else "Alarma Desactivada",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(
                        checked = isAlarmEnabled,
                        onCheckedChange = onToggleAlarm
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Modo de Frecuencia", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = alarmMode == SettingsDataStore.MODE_FIXED_TIME,
                    onClick = { onModeChange(SettingsDataStore.MODE_FIXED_TIME) },
                    label = { Text("Hora Fija Diaria") }
                )
                FilterChip(
                    selected = alarmMode == SettingsDataStore.MODE_INTERVAL,
                    onClick = { onModeChange(SettingsDataStore.MODE_INTERVAL) },
                    label = { Text("Intervalos") }
                )
            }

            if (alarmMode == SettingsDataStore.MODE_FIXED_TIME) {
                val formattedTime = String.format("%02d:%02d", fixedHour, fixedMinute)
                OutlinedCard(
                    onClick = { showTimePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Hora programada:")
                        Text(formattedTime, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                    }
                }
            } else {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text("Repetir cada $intervalMinutes minutos")
                    Slider(
                        value = intervalMinutes.toFloat(),
                        onValueChange = { onIntervalChange(it.toInt()) },
                        valueRange = 15f..240f,
                        steps = 14
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Sonido de la Alarma", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

            OutlinedCard(
                onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Selecciona tono de alarma")
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        val currentUri = if (alarmSoundUri.isNotBlank()) Uri.parse(alarmSoundUri) else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
                    }
                    ringtonePickerLauncher.launch(intent)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tono actual:", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = getRingtoneTitle(context, alarmSoundUri),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    Icon(Icons.Default.MusicNote, contentDescription = null)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Palabra Clave de Desbloqueo", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Usar Palabras Aleatorias")
                Switch(
                    checked = useRandomWord,
                    onCheckedChange = onUseRandomWordChange
                )
            }

            if (!useRandomWord) {
                OutlinedTextField(
                    value = unlockWord,
                    onValueChange = onUnlockWordChange,
                    label = { Text("Palabra Fija") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onTestAlarm,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Probar Alarma Ahora")
            }
        }
    }

    if (showTimePicker) {
        TimePickerDialog(
            initialHour = fixedHour,
            initialMinute = fixedMinute,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                onFixedTimeChange(hour, minute)
                showTimePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onConfirm(timePickerState.hour, timePickerState.minute)
            }) {
                Text("Aceptar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = timePickerState)
            }
        }
    )
}

@Composable
fun TaskDialog(
    title: String,
    initialTitle: String,
    initialDescription: String,
    initialDueDate: Long?,
    initialIsDailyRepeat: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long?, Boolean) -> Unit
) {
    val context = LocalContext.current
    var taskTitle by remember { mutableStateOf(initialTitle) }
    var taskDescription by remember { mutableStateOf(initialDescription) }
    var taskDueDate by remember { mutableStateOf<Long?>(initialDueDate) }
    var isDailyRepeat by remember { mutableStateOf(initialIsDailyRepeat) }

    val currentCal = Calendar.getInstance().apply {
        if (taskDueDate != null) {
            timeInMillis = taskDueDate!!
        }
    }

    fun showTimePicker() {
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val cal = Calendar.getInstance().apply {
                    if (taskDueDate != null) {
                        timeInMillis = taskDueDate!!
                    }
                    set(Calendar.HOUR_OF_DAY, hourOfDay)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (isDailyRepeat && cal.before(Calendar.getInstance())) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                taskDueDate = cal.timeInMillis
            },
            currentCal.get(Calendar.HOUR_OF_DAY),
            currentCal.get(Calendar.MINUTE),
            true
        ).show()
    }

    fun showDatePicker() {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val cal = Calendar.getInstance().apply {
                    if (taskDueDate != null) {
                        timeInMillis = taskDueDate!!
                    }
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                taskDueDate = cal.timeInMillis
                showTimePicker()
            },
            currentCal.get(Calendar.YEAR),
            currentCal.get(Calendar.MONTH),
            currentCal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text("Título de la tarea") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = taskDescription,
                    onValueChange = { taskDescription = it },
                    label = { Text("Descripción (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Repetir diariamente",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = if (isDailyRepeat) "Misma hora todos los días" else "Seleccionar fecha y hora específica",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isDailyRepeat,
                        onCheckedChange = {
                            isDailyRepeat = it
                            if (it && taskDueDate == null) {
                                val cal = Calendar.getInstance().apply {
                                    set(Calendar.HOUR_OF_DAY, 8)
                                    set(Calendar.MINUTE, 0)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                    if (before(Calendar.getInstance())) {
                                        add(Calendar.DAY_OF_YEAR, 1)
                                    }
                                }
                                taskDueDate = cal.timeInMillis
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (taskDueDate != null) {
                    val dateStr = sharedDateFormat.format(Date(taskDueDate!!))
                    val timeStr = sharedTimeFormat.format(Date(taskDueDate!!))

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                if (isDailyRepeat) {
                                    Text(
                                        text = "Diario a las $timeStr",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Próximo: $dateStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                } else {
                                    Text(
                                        text = " $dateStr   $timeStr",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            IconButton(onClick = { taskDueDate = null }) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Quitar límite",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (isDailyRepeat) {
                    Button(
                        onClick = { showTimePicker() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (taskDueDate == null) "Elegir Hora Diaria" else "Cambiar Hora Diaria")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (taskDueDate == null) "Fecha" else "Cambiar Fecha")
                        }

                        OutlinedButton(
                            onClick = { showTimePicker() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (taskDueDate == null) "Hora" else "Cambiar Hora")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(taskTitle, taskDescription, taskDueDate, isDailyRepeat) },
                enabled = taskTitle.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

fun checkNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true
}

fun checkExactAlarmPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.canScheduleExactAlarms()
    } else true
}

fun checkFullScreenIntentPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.canUseFullScreenIntent()
    } else true
}
