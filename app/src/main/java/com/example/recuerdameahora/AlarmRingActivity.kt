package com.example.recuerdameahora

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.recuerdameahora.alarm.AlarmService
import com.example.recuerdameahora.data.AppDatabase
import com.example.recuerdameahora.data.SettingsDataStore
import com.example.recuerdameahora.data.Task
import com.example.recuerdameahora.data.TaskRepository
import com.example.recuerdameahora.ui.theme.*
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmRingActivity : ComponentActivity() {

    private var extraUnlockWord: String? = null
    private var isAlarmStopped = false
    private val handler = Handler(Looper.getMainLooper())

    private val lockCheckRunnable = object : Runnable {
        override fun run() {
            if (!isAlarmStopped) {
                enforceLock()
                handler.postDelayed(this, 250)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extraUnlockWord = intent.getStringExtra(AlarmService.EXTRA_UNLOCK_WORD)

        setupLockscreenFlags()
        hideSystemBars()

        setContent {
            RecuerdameAhoraTheme {
                BackHandler(enabled = true) {
                    // Back button blocked
                }

                AlarmRingScreen(
                    extraUnlockWord = extraUnlockWord,
                    onStopAlarm = {
                        isAlarmStopped = true
                        handler.removeCallbacks(lockCheckRunnable)
                        try {
                            stopLockTask()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                        stopAlarmService(this)
                        finish()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!isAlarmStopped) {
            enforceLock()
            handler.removeCallbacks(lockCheckRunnable)
            handler.post(lockCheckRunnable)
        }
    }

    override fun onPause() {
        super.onPause()
        if (!isAlarmStopped) {
            relaunchSelf()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isAlarmStopped) {
            relaunchSelf()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!isAlarmStopped) {
            enforceLock()
            if (!hasFocus) {
                relaunchSelf()
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isAlarmStopped) {
            relaunchSelf()
        }
    }

    private fun enforceLock() {
        if (isAlarmStopped) return
        hideSystemBars()
        try {
            startLockTask()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun relaunchSelf() {
        if (isAlarmStopped) return
        try {
            val intent = Intent(this, AlarmRingActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                if (extraUnlockWord != null) {
                    putExtra(AlarmService.EXTRA_UNLOCK_WORD, extraUnlockWord)
                }
            }
            startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                    WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun stopAlarmService(context: Context) {
        val intent = Intent(context, AlarmService::class.java).apply {
            action = AlarmService.ACTION_STOP_ALARM
        }
        context.startService(intent)
    }
}

@Composable
fun AlarmRingScreen(
    extraUnlockWord: String?,
    onStopAlarm: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    var pendingTasks by remember { mutableStateOf<List<Task>>(emptyList()) }
    var requiredKeyword by remember { mutableStateOf(extraUnlockWord ?: "COMPROMISO") }
    var inputKeyword by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentTimeString by remember { mutableStateOf("") }
    var isMuted by remember { mutableStateOf(false) }

    val randomWordsList = remember {
        listOf(
            "MINECRAFT", "BANCO", "FARLANDS", "LOS MONOS",
            "AUTISTA", "FAFA", "MAFIA", "PRIME", "SHISH", "READY", "END UPDATE",
            "AURILLA", "BY02", "GAGA", "PEDILO", "PRANK", "LORE", "MUSICA", "MORAO",
            "CHAMBEAR", "TIC TAC", "HAY VA", "BOEEE", "BERO BOR QUE", "VOID", "NUCLEO",
            "CHAMBA", "IDK", "MASIVERO", "YUNQUE", "GATO", "FRANCISCO", "W", "L", "AQUISI",
            "TE FALLA?", "SKIBIDIWAPAPA", "WANACEVI",
        )
    }

    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        val database = AppDatabase.getDatabase(context)
        val settings = SettingsDataStore(context)
        val repository = TaskRepository(database.taskDao(), settings)

        pendingTasks = repository.getPendingTasksList()

        val now = System.currentTimeMillis()
        val hasOverdueTask = pendingTasks.any { it.dueDate != null && it.dueDate <= now }

        if (!extraUnlockWord.isNullOrBlank()) {
            requiredKeyword = extraUnlockWord
        } else if (hasOverdueTask) {
            requiredKeyword = "ENTREGADO"
        } else {
            val useRandom = repository.useRandomWord.first()
            if (useRandom) {
                requiredKeyword = randomWordsList.random()
            } else {
                val savedWord = repository.unlockWord.first()
                if (savedWord.isNotBlank()) {
                    requiredKeyword = savedWord.trim().uppercase(Locale.ROOT)
                }
            }
        }

        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        currentTimeString = sdf.format(Date())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AlarmScreenBackground)
            .imePadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Mute / Unmute Button Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        isMuted = !isMuted
                        val actionIntent = Intent(context, AlarmService::class.java).apply {
                            action = if (isMuted) AlarmService.ACTION_MUTE_AUDIO else AlarmService.ACTION_UNMUTE_AUDIO
                        }
                        context.startService(actionIntent)
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = AlarmScreenMuteBtnBackground
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = if (isMuted) "Reactivar sonido" else "Silenciar sonido",
                            tint = AlarmScreenTextWarning,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Header: Time & Warning
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Text(
                    text = currentTimeString.ifEmpty { "--:--" },
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if (requiredKeyword == "ENTREGADO") "¡HORA LÍMITE DE TAREA ALCANZADA!" else "¡ALARMA ESTRICTA!",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AlarmScreenTextWarning,
                    textAlign = TextAlign.Center
                )
            }

            // Middle: Pending Tasks List
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = AlarmScreenCardBackground)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Tareas Pendientes (${pendingTasks.size}):",
                        fontWeight = FontWeight.Bold,
                        color = AlarmScreenCardTextPrimary,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    if (pendingTasks.isEmpty()) {
                        Text(
                            text = "No hay tareas pendientes registradas.",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(pendingTasks) { task ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "• ${task.title}",
                                        fontWeight = FontWeight.Bold,
                                        color = AlarmScreenCardTextPrimary,
                                        fontSize = 15.sp
                                    )
                                    if (task.description.isNotBlank()) {
                                        Text(
                                            text = "  ${task.description}",
                                            color = AlarmScreenCardTextSecondary,
                                            fontSize = 13.sp
                                        )
                                    }
                                    if (task.dueDate != null) {
                                        Text(
                                            text = "  Hora/Fecha límite: ${dateFormat.format(Date(task.dueDate))}",
                                            color = AlarmScreenCardTextOverdue,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color.LightGray)
                            }
                        }
                    }
                }
            }

            // Bottom: Unlock Word Input & Action Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AlarmScreenKeywordContainer,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = "PALABRA CLAVE: $requiredKeyword",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = AlarmScreenTextWarning,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                OutlinedTextField(
                    value = inputKeyword,
                    onValueChange = {
                        inputKeyword = it
                        errorMessage = null
                    },
                    label = { Text("Escribe la palabra clave", color = Color.White) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AlarmScreenTextWarning,
                        unfocusedBorderColor = Color.White,
                        cursorColor = AlarmScreenTextWarning
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = AlarmScreenTextWarning,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (inputKeyword.trim().equals(requiredKeyword.trim(), ignoreCase = true)) {
                            onStopAlarm()
                        } else {
                            errorMessage = "¡Palabra incorrecta! Inténtalo de nuevo."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlarmScreenTextWarning),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "DETENER ALARMA",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}
