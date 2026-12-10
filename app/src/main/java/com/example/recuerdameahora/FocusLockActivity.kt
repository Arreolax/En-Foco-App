package com.example.recuerdameahora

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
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
import com.example.recuerdameahora.ui.theme.RecuerdameAhoraTheme
import kotlinx.coroutines.delay
import java.util.Locale

class FocusLockActivity : ComponentActivity() {

    private var durationMinutes: Int = 25
    private var isFocusEnded = false
    private val handler = Handler(Looper.getMainLooper())

    private val lockCheckRunnable = object : Runnable {
        override fun run() {
            if (!isFocusEnded) {
                enforceLock()
                handler.postDelayed(this, 300)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        durationMinutes = intent.getIntExtra(EXTRA_FOCUS_MINUTES, 25)

        setupLockscreenFlags()
        hideSystemBars()

        setContent {
            RecuerdameAhoraTheme {
                BackHandler(enabled = true) {
                    // Back button blocked
                }

                FocusLockScreen(
                    durationMinutes = durationMinutes,
                    onFocusCompleted = {
                        unlockAndFinish()
                    },
                    onEmergencyExit = {
                        unlockAndFinish()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!isFocusEnded) {
            enforceLock()
            handler.removeCallbacks(lockCheckRunnable)
            handler.post(lockCheckRunnable)
        }
    }

    override fun onPause() {
        super.onPause()
        if (!isFocusEnded) {
            relaunchSelf()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isFocusEnded) {
            relaunchSelf()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!isFocusEnded) {
            enforceLock()
            if (!hasFocus) {
                relaunchSelf()
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isFocusEnded) {
            relaunchSelf()
        }
    }

    private fun enforceLock() {
        if (isFocusEnded) return
        hideSystemBars()
        try {
            startLockTask()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun relaunchSelf() {
        if (isFocusEnded) return
        try {
            val intent = Intent(this, FocusLockActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                putExtra(EXTRA_FOCUS_MINUTES, durationMinutes)
            }
            startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun unlockAndFinish() {
        isFocusEnded = true
        handler.removeCallbacks(lockCheckRunnable)
        try {
            stopLockTask()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        finish()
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

    companion object {
        const val EXTRA_FOCUS_MINUTES = "extra_focus_minutes"
    }
}

@Composable
fun FocusLockScreen(
    durationMinutes: Int,
    onFocusCompleted: () -> Unit,
    onEmergencyExit: () -> Unit
) {
    var remainingSeconds by remember { mutableIntStateOf(durationMinutes * 60) }
    var showEmergencyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
        onFocusCompleted()
    }

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                onClick = { showEmergencyDialog = true },
                shape = CircleShape,
                color = Color.Red.copy(alpha = 0.25f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Emergencia",
                        tint = Color(0xFFFF6B6B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "MODO CONCENTRACIÓN",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF38BDF8),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(0xFF1E293B),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = timeFormatted,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Tu teléfono está bloqueado para ayudarte a mantener la concentración sin distracciones.",
                fontSize = 15.sp,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }

    if (showEmergencyDialog) {
        AlertDialog(
            onDismissRequest = { showEmergencyDialog = false },
            title = { Text("¿Salir del Modo Concentración?") },
            text = { Text("Se interrumpirá tu sesión de enfoque. ¿Deseas terminar de todos modos?") },
            confirmButton = {
                Button(
                    onClick = {
                        showEmergencyDialog = false
                        onEmergencyExit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Sí, Salir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
