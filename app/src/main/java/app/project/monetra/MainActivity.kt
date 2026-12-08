package app.project.monetra

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import app.project.monetra.data.AccountRepository
import app.project.monetra.data.SessionManager

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val session = SessionManager(this)
        AccountRepository(this).hasAccount { hasAccount ->
            val target = when {
                !hasAccount -> RegistrasiActivity::class.java
                session.isUnlocked -> DashboardActivity::class.java
                else -> LoginActivity::class.java
            }
            startActivity(Intent(this, target))
            finish()
        }
    }
}