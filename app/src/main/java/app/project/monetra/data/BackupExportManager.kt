package app.project.monetra.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupExportManager(context: Context) {

    private val repository = BackupRepository(context)
    private val jsonManager = BackupJsonManager()

    suspend fun createBackupJson(): Result<String> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val backupData = repository.createBackupData()
                jsonManager.toJson(backupData)
            }
        }
    }
}
