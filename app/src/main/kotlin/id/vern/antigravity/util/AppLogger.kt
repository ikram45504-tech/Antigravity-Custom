package id.vern.antigravity.util

import android.content.Context
import android.system.Os
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLogger {
    private const val MAX_LOG_BYTES = 2L * 1024L * 1024L
    private const val LOG_FILE_NAME = "app.log"
    private const val ROTATED_LOG_FILE_NAME = "app.log.1"

    private val bearerRegex = Regex("""(?i)(Bearer\s+)[A-Za-z0-9._\-~+/]+=*""")
    private val tokenPrefixRegex = Regex(
        """\b(gh[pousr]_[A-Za-z0-9_]{10,}|github_pat_[A-Za-z0-9_]{15,}|ya29\.[A-Za-z0-9._\-]+|AIza[0-9A-Za-z_\-]{20,}|sk-(?:proj-|ant-)?[A-Za-z0-9_\-]{16,}|sbp_[A-Za-z0-9]{16,}|vcp_[A-Za-z0-9]{16,})"""
    )
    private val jwtRegex = Regex("""\beyJ[A-Za-z0-9_\-]{10,}\.eyJ[A-Za-z0-9_\-]{10,}\.[A-Za-z0-9_\-]{10,}\b""")
    private val queryOrKvSecretRegex = Regex(
        """(?i)((?:api[_-]?key|access[_-]?token|refresh[_-]?token|client[_-]?secret|password|authorization|cf[_-]?api[_-]?token)\s*[:=]\s*["']?)(?!Bearer\s|\[REDACTED)([^\s"'&,;}{]{6,})"""
    )
    private val pemPrivateKeyRegex = Regex(
        """-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----[\s\S]*?-----END [A-Z0-9 ]*PRIVATE KEY-----"""
    )

    private var logHandler: ((String, String, Boolean) -> Unit)? = null
    @Volatile
    private var appLogsDir: File? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val lock = Any()
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    fun init(context: Context) {
        appLogsDir = File(context.applicationContext.filesDir, "logs")
    }

    fun setHandler(handler: (String, String, Boolean) -> Unit) {
        logHandler = handler
    }

    fun d(tag: String, message: String) {
        log(tag, message, false)
    }

    fun e(tag: String, message: String) {
        log(tag, message, true)
    }

    internal fun redactSecrets(input: String): String {
        return input
            .replace(pemPrivateKeyRegex, "[REDACTED_PRIVATE_KEY]")
            .replace(bearerRegex, "$1[REDACTED]")
            .replace(tokenPrefixRegex, "[REDACTED]")
            .replace(jwtRegex, "[REDACTED_JWT]")
            .replace(queryOrKvSecretRegex, "$1[REDACTED]")
    }

    private fun applyOwnerOnlyPermissions(file: File) {
        file.setReadable(false, false)
        file.setReadable(true, true)
        file.setWritable(false, false)
        file.setWritable(true, true)
        try {
            Os.chmod(file.absolutePath, 384)
        } catch (_: Throwable) {}
    }

    fun log(tag: String, message: String, isError: Boolean = false) {
        val redactedMessage = redactSecrets(message)

        try {
            logHandler?.invoke(tag, redactedMessage, isError)
        } catch (e: Throwable) {}

        val logDir = appLogsDir ?: return
        scope.launch {
            try {
                synchronized(lock) {
                    if (!logDir.exists()) {
                        logDir.mkdirs()
                    }
                    val logFile = File(logDir, LOG_FILE_NAME)
                    val rotatedFile = File(logDir, ROTATED_LOG_FILE_NAME)
                    if (logFile.exists() && logFile.length() >= MAX_LOG_BYTES) {
                        if (rotatedFile.exists()) rotatedFile.delete()
                        logFile.renameTo(rotatedFile)
                    }
                    val timeStr = timeFormat.format(Date())
                    val line = "[$timeStr] [$tag] $redactedMessage\n"
                    val isNew = !logFile.exists()
                    logFile.appendText(line, Charsets.UTF_8)
                    if (isNew) {
                        applyOwnerOnlyPermissions(logFile)
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }
}

