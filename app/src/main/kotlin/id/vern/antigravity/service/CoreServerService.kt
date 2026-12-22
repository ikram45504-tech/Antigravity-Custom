package id.vern.antigravity.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import id.vern.antigravity.R
import id.vern.antigravity.gateway.SystemGatewayServer
import id.vern.antigravity.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

class CoreServerService : Service() {

    companion object {
        private const val TAG = "CoreServerService"
        const val ACTION_START = "id.ikram.antigravity.action.START"
        const val ACTION_STOP = "id.ikram.antigravity.action.STOP"
        const val ACTION_RESTART = "id.ikram.antigravity.action.RESTART"
        const val ACTION_VOICE_ACTIVE = "id.ikram.antigravity.action.VOICE_ACTIVE"
        const val ACTION_VOICE_INACTIVE = "id.ikram.antigravity.action.VOICE_INACTIVE"

        fun startService(context: Context) {
            val intent = Intent(context, CoreServerService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun setVoiceSessionActive(context: Context, active: Boolean) {
            runCatching {
                val intent = Intent(context, CoreServerService::class.java).apply {
                    action = if (active) ACTION_VOICE_ACTIVE else ACTION_VOICE_INACTIVE
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, CoreServerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val wakeLockHolder = WakeLockHolder()
    private var gatewayServer: SystemGatewayServer? = null
    private val restartPolicy = DaemonRestartPolicy()
    @Volatile
    private var isUserStopping = false
    @Volatile
    private var exhaustedWarningShown = false
    private var watchdogJob: Job? = null

    inner class LocalBinder : Binder() {
        fun getService(): CoreServerService = this@CoreServerService
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "Creating CoreServerService...")
        ForegroundNotification.start(this, getString(R.string.notification_engine_active))
        wakeLockHolder.acquire(this, 15_000L)

        gatewayServer = SystemGatewayServer(this, 45161, wakeLockHolder)
        gatewayServer?.start()

        startBackgroundDaemon()
        AppLogger.d("Engine", "CoreServerService running on ports 45158 & 45161")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                Log.i(TAG, "Stop action requested")
                isUserStopping = true
                watchdogJob?.cancel()
                watchdogJob = null
                dismissNotification()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RESTART -> {
                Log.i(TAG, "Restart action requested")
                isUserStopping = false
                exhaustedWarningShown = false
                restartPolicy.reset()
                serviceScope.launch {
                    stopBackgroundDaemonInternal()
                    startBackgroundDaemonInternal()
                }
                startDaemonWatchdog()
                ForegroundNotification.update(this, getString(R.string.notification_engine_running))
            }
            ACTION_VOICE_ACTIVE -> {
                val hasMic = androidx.core.content.ContextCompat.checkSelfPermission(
                    this,
                    android.Manifest.permission.RECORD_AUDIO
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                runCatching {
                    ForegroundNotification.start(
                        this,
                        "Gemini Live Voice active",
                        includeMicrophone = hasMic
                    )
                }
            }
            ACTION_VOICE_INACTIVE -> {
                runCatching {
                    ForegroundNotification.start(
                        this,
                        getString(R.string.notification_engine_running),
                        includeMicrophone = false
                    )
                }
            }
            else -> {
                ForegroundNotification.update(this, getString(R.string.notification_engine_running))
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        Log.i(TAG, "Destroying CoreServerService...")
        isUserStopping = true
        watchdogJob?.cancel()
        watchdogJob = null
        dismissNotification()
        serviceScope.cancel()
        Thread {
            stopBackgroundDaemonInternal()
            DevServerManager.stopAll()
        }.apply {
            isDaemon = true
            start()
        }
        gatewayServer?.stop()
        wakeLockHolder.release()
        AppLogger.d("Engine", "CoreServerService stopped")
        super.onDestroy()
    }

    private fun dismissNotification() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel(ForegroundNotification.NOTIFICATION_ID)
        } catch (e: Exception) {
            Log.w(TAG, "Error dismissing notification: ${e.message}")
        }
    }

    private fun configureDaemonEnv(pb: ProcessBuilder, homeDir: File) {
        val env = pb.environment()
        env["PATH"] = "${filesDir.absolutePath}/usr/bin:${filesDir.absolutePath}/engine/bin:/system/bin"
        env["HOME"] = homeDir.absolutePath
        env["PREFIX"] = "${filesDir.absolutePath}/usr"
        env["LD_LIBRARY_PATH"] = "${filesDir.absolutePath}/usr/lib:/system/lib64"
        env["AGY_APPLICATION_ID"] = packageName
        env["APPLICATION_ID"] = packageName
        gatewayServer?.getToken()?.takeIf { it.isNotBlank() }?.let { token ->
            env["AGY_GATEWAY_TOKEN"] = token
        }
    }

    private fun startBackgroundDaemon() {
        serviceScope.launch {
            delay(1500)
            if (!isUserStopping) {
                startBackgroundDaemonInternal()
                startDaemonWatchdog()
            }
        }
    }

    private fun daemonPidFile(): File =
        File(filesDir, "home/.gemini/antigravity-app/daemon/daemon.pid")

    private fun isDaemonAlive(): Boolean {
        val pidFile = daemonPidFile()
        if (!pidFile.isFile) return false
        val pid = runCatching { DaemonWatchdog.parsePid(pidFile.readText(Charsets.UTF_8)) }.getOrNull()
            ?: return false
        val cmdlineFile = File("/proc/$pid/cmdline")
        if (!cmdlineFile.canRead()) return false
        val cmdline = runCatching { cmdlineFile.readText(Charsets.UTF_8) }.getOrNull() ?: return false
        return DaemonWatchdog.isCmdlineMatchingDaemon(cmdline)
    }

    private fun startDaemonWatchdog() {
        if (watchdogJob?.isActive == true) return
        watchdogJob = serviceScope.launch {
            while (isActive && !isUserStopping) {
                delay(DaemonWatchdog.CHECK_INTERVAL_MS)
                if (isUserStopping) break
                val daemonBin = File(filesDir, "usr/bin/agy-daemon")
                if (!daemonBin.canExecute()) continue

                if (isDaemonAlive()) {
                    if (restartPolicy.currentAttempts() > 0 || exhaustedWarningShown) {
                        exhaustedWarningShown = false
                        restartPolicy.onHealthy()
                        ForegroundNotification.update(
                            this@CoreServerService,
                            getString(R.string.notification_engine_running)
                        )
                    } else {
                        restartPolicy.onHealthy()
                    }
                    continue
                }

                when (val decision = restartPolicy.onDead(System.currentTimeMillis())) {
                    is RestartDecision.WaitBackoff -> {
                        AppLogger.d(
                            "DaemonWatchdog",
                            "agy-daemon not running; waiting ${decision.remainingMs}ms backoff before retry"
                        )
                    }
                    is RestartDecision.RestartNow -> {
                        AppLogger.d(
                            "DaemonWatchdog",
                            "agy-daemon stopped; restart attempt ${decision.attempt}/${DaemonWatchdog.MAX_RESTART_ATTEMPTS} (next backoff ${decision.nextBackoffMs}ms)"
                        )
                        startBackgroundDaemonInternal()
                    }
                    is RestartDecision.Exhausted -> {
                        if (!exhaustedWarningShown) {
                            exhaustedWarningShown = true
                            val warning = "Background daemon stopped after ${decision.attempts} retries — tap Restart"
                            AppLogger.e("DaemonWatchdog", warning)
                            ForegroundNotification.update(this@CoreServerService, warning)
                        }
                    }
                }
            }
        }
    }

    private fun startBackgroundDaemonInternal() {
        try {
            val daemonBin = File(filesDir, "usr/bin/agy-daemon")
            if (daemonBin.canExecute()) {
                Log.i(TAG, "Starting autonomous background daemon...")
                val homeDir = File(filesDir, "home").apply { mkdirs() }
                val pb = ProcessBuilder(daemonBin.absolutePath, "start")
                pb.directory(homeDir)
                configureDaemonEnv(pb, homeDir)
                pb.start()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to launch agy-daemon: ${e.message}")
        }
    }

    private fun stopBackgroundDaemonInternal() {
        try {
            val daemonBin = File(filesDir, "usr/bin/agy-daemon")
            if (daemonBin.canExecute()) {
                Log.i(TAG, "Stopping background daemon...")
                val homeDir = File(filesDir, "home").apply { mkdirs() }
                val pb = ProcessBuilder(daemonBin.absolutePath, "stop")
                pb.directory(homeDir)
                configureDaemonEnv(pb, homeDir)
                val p = pb.start()
                if (!p.waitFor(1500, TimeUnit.MILLISECONDS)) {
                    p.destroyForcibly()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping daemon: ${e.message}")
        }
    }
}

