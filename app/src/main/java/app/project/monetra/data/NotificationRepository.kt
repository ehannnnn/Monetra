package app.project.monetra.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

class NotificationRepository(context: Context) {

    private val dao = MonetraDatabase.get(context).notificationDao()

    fun insert(
        notification: NotificationEntity,
        onSaved: (Long) -> Unit = {}
    ) {
        executor.execute {
            val id = dao.insert(notification)
            mainHandler.post {
                onSaved(id)
            }
        }
    }

    fun loadAll(onLoaded: (List<NotificationEntity>) -> Unit) {
        executor.execute {
            val items = dao.getAll()
            mainHandler.post {
                onLoaded(items)
            }
        }
    }

    fun loadUnreadCount(onLoaded: (Int) -> Unit) {
        executor.execute {
            val count = dao.getUnreadCount()
            mainHandler.post {
                onLoaded(count)
            }
        }
    }

    fun markAsRead(id: Long, onUpdated: () -> Unit = {}) {
        executor.execute {
            dao.markAsRead(id)
            mainHandler.post {
                onUpdated()
            }
        }
    }

    fun markAllAsRead(onUpdated: () -> Unit = {}) {
        executor.execute {
            dao.markAllAsRead()
            mainHandler.post {
                onUpdated()
            }
        }
    }

    companion object {
        private val executor = Executors.newSingleThreadExecutor()
        private val mainHandler = Handler(Looper.getMainLooper())
    }
}
