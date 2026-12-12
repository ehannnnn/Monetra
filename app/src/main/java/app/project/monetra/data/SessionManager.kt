package app.project.monetra.data

import android.content.Context

class SessionManager(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val isUnlocked: Boolean get() = unlocked

    fun unlock() {
        unlocked = true
    }

    fun lock() {
        unlocked = false
    }

    var isAiEnabled: Boolean
        get() = prefs.getBoolean(KEY_AI_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AI_ENABLED, value).apply()
        }

    fun lockRemainingMs(): Long {
        val until = prefs.getLong(KEY_LOCK_UNTIL, 0L)
        return (until - System.currentTimeMillis()).coerceIn(0L, LOCK_DURATION_MS)
    }

    fun recordFailedAttempt(): Int {
        val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        return if (attempts >= MAX_ATTEMPTS) {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCK_UNTIL, System.currentTimeMillis() + LOCK_DURATION_MS)
                .apply()
            0
        } else {
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, attempts).apply()
            MAX_ATTEMPTS - attempts
        }
    }

    fun resetAttempts() {
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCK_UNTIL, 0L)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
        unlocked = false
    }

    companion object {
        const val MAX_ATTEMPTS = 5
        const val LOCK_DURATION_MS = 30_000L

        private const val PREFS_NAME = "monetra_session"
        private const val KEY_AI_ENABLED = "ai_enabled"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCK_UNTIL = "lock_until"

        @Volatile
        private var unlocked = false
    }
}