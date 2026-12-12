package app.project.monetra.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

class AccountRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = AccountDatabase.get(appContext).userDao()

    fun hasAccount(onResult: (Boolean) -> Unit) {
        executor.execute {
            val has = dao.count() > 0
            mainHandler.post { onResult(has) }
        }
    }

    fun getUser(onResult: (UserEntity?) -> Unit) {
        executor.execute {
            val user = dao.getUser()
            mainHandler.post { onResult(user) }
        }
    }

    fun register(name: String, pin: String, initialBalance: Long, onDone: () -> Unit) {
        executor.execute {
            if (dao.count() == 0) {
                val salt = PinHasher.newSalt()
                dao.insert(
                    UserEntity(
                        name = name,
                        pinHash = PinHasher.hash(pin, salt),
                        pinSalt = salt,
                        initialBalance = initialBalance
                    )
                )
            }
            mainHandler.post { onDone() }
        }
    }

    fun verifyPin(pin: String, onResult: (Boolean) -> Unit) {
        executor.execute {
            val user = dao.getUser()
            val ok = user != null && PinHasher.matches(pin, user.pinSalt, user.pinHash)
            mainHandler.post { onResult(ok) }
        }
    }

    fun changePin(currentPin: String, newPin: String, onResult: (Boolean) -> Unit) {
        executor.execute {
            val user = dao.getUser()
            val ok = user != null && PinHasher.matches(currentPin, user.pinSalt, user.pinHash)
            if (ok && user != null) {
                val salt = PinHasher.newSalt()
                dao.update(user.copy(pinHash = PinHasher.hash(newPin, salt), pinSalt = salt))
            }
            mainHandler.post { onResult(ok) }
        }
    }

    fun updateName(name: String, onDone: () -> Unit) {
        executor.execute {
            dao.getUser()?.let { dao.update(it.copy(name = name)) }
            mainHandler.post { onDone() }
        }
    }

    fun updateInitialBalance(amount: Long, onDone: () -> Unit) {
        executor.execute {
            dao.getUser()?.let { dao.update(it.copy(initialBalance = amount)) }
            mainHandler.post { onDone() }
        }
    }

    fun deleteAllData(onDone: () -> Unit) {
        executor.execute {
            dao.deleteAll()

            val database = MonetraDatabase.get(appContext)
            database.transactionDao().deleteAll()
            database.notificationDao().deleteAll()

            SessionManager(appContext).clear()

            mainHandler.post { onDone() }
        }
    }

    companion object {
        private val executor = Executors.newSingleThreadExecutor()
        private val mainHandler = Handler(Looper.getMainLooper())
    }
}