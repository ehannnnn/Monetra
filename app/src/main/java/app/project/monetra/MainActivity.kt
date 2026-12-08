package app.project.monetra

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import app.project.monetra.data.AccountRepository
import app.project.monetra.data.SessionManager

class MainActivity : AppCompatActivity() {

    private lateinit var navController: NavController

    companion object {
        const val EXTRA_OPEN_CHAT = "extra_open_chat"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val session = SessionManager(this)

        AccountRepository(this).hasAccount { hasAccount ->
            if (isFinishing || isDestroyed) return@hasAccount

            when {
                !hasAccount -> {
                    startActivity(Intent(this, RegistrasiActivity::class.java))
                    finish()
                }

                !session.isUnlocked -> {
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }

                else -> {
                    setContentView(R.layout.activity_main)
                    setupNavigation()
                    handleNavigationIntent(intent)
                }
            }
        }
    }

    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.navHostFragment) as NavHostFragment

        navController = navHostFragment.navController

        val navBeranda = findViewById<LinearLayout>(R.id.navBeranda)
        val navChat = findViewById<LinearLayout>(R.id.navChat)
        val navStatistik = findViewById<LinearLayout>(R.id.navStatistik)
        val navProfil = findViewById<LinearLayout>(R.id.navProfil)

        navBeranda.setOnClickListener {
            if (navController.currentDestination?.id != R.id.dashboardFragment) {
                navController.navigate(R.id.dashboardFragment)
            }
        }

        navChat.setOnClickListener {
            if (navController.currentDestination?.id != R.id.chatFragment) {
                navController.navigate(R.id.chatFragment)
            }
        }

        navStatistik.setOnClickListener {
            if (navController.currentDestination?.id != R.id.statistikFragment) {
                navController.navigate(R.id.statistikFragment)
            }
        }

        navProfil.setOnClickListener {
            if (navController.currentDestination?.id != R.id.profileFragment) {
                navController.navigate(R.id.profileFragment)
            }
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            updateBottomNavigation(destination.id)
        }
    }

    private fun handleNavigationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_CHAT, false) == true) {
            if (navController.currentDestination?.id != R.id.chatFragment) {
                navController.navigate(R.id.chatFragment)
            }

            intent.removeExtra(EXTRA_OPEN_CHAT)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        if (::navController.isInitialized) {
            handleNavigationIntent(intent)
        }
    }


    private fun updateBottomNavigation(destinationId: Int) {
        val navItems = listOf(
            Pair(R.id.navBerandaContent, destinationId == R.id.dashboardFragment),
            Pair(R.id.navChatContent, destinationId == R.id.chatFragment),
            Pair(R.id.navStatistikContent, destinationId == R.id.statistikFragment),
            Pair(R.id.navProfilContent, destinationId == R.id.profileFragment)
        )

        val black = ContextCompat.getColor(this, R.color.monetra_black)
        val gray = ContextCompat.getColor(this, R.color.monetra_gray_text)

        navItems.forEach { (contentId, isActive) ->
            val content = findViewById<LinearLayout>(contentId)
            val icon = content.getChildAt(0) as ImageView
            val label = content.getChildAt(1) as TextView

            content.background = if (isActive) {
                ContextCompat.getDrawable(this, R.drawable.bg_nav_active)
            } else {
                null
            }

            val color = if (isActive) black else gray

            icon.setColorFilter(color)
            label.setTextColor(color)

            label.setTypeface(
                null,
                if (isActive) android.graphics.Typeface.BOLD
                else android.graphics.Typeface.NORMAL
            )

            content.animate().cancel()
            content.scaleX = 1f
            content.scaleY = 1f

            content.animate()
                .scaleX(if (isActive) 1.05f else 1f)
                .scaleY(if (isActive) 1.05f else 1f)
                .setDuration(180)
                .start()
        }
    }

}
