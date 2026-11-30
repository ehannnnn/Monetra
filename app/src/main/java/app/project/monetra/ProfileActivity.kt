package app.project.monetra

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class ProfileActivity : AppCompatActivity() {

    private lateinit var switchAiUnderstanding: FrameLayout
    private var isAiUnderstandingEnabled = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        switchAiUnderstanding = findViewById(R.id.switchAiUnderstanding)

        setupAiUnderstandingSwitch()
        setupManageCategory()
        setupChangeInitialBalance()
        setupChangePin()
        setupDeleteAllData()
        setupBottomNav()
    }

    private fun setupBottomNav() {
        findViewById<View>(R.id.navBeranda)?.setOnClickListener {
            startActivity(Intent(this, DashboardActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
            finish()
        }
        findViewById<View>(R.id.navChat)?.setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
            finish()
        }
        findViewById<View>(R.id.navStatistik)?.setOnClickListener {
            startActivity(Intent(this, StatistikActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
            finish()
        }
        findViewById<View>(R.id.navProfil)?.setOnClickListener {
            // Already on Profile
        }
    }

    private fun setupChangePin() {
        val btnChangePin = findViewById<View>(R.id.btnChangePin)

        btnChangePin.setOnClickListener {
            showChangePinDialog()
        }
    }

    private fun showChangePinDialog() {
        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_change_pin, null)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val etCurrentPin = dialogView.findViewById<EditText>(
            R.id.etCurrentPin
        )

        val etNewPin = dialogView.findViewById<EditText>(
            R.id.etNewPin
        )

        val etConfirmNewPin = dialogView.findViewById<EditText>(
            R.id.etConfirmNewPin
        )

        val btnCancel = dialogView.findViewById<TextView>(
            R.id.btnCancelPin
        )

        val btnSave = dialogView.findViewById<TextView>(
            R.id.btnSavePin
        )

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnSave.setOnClickListener {
            val currentPin = etCurrentPin.text.toString()
            val newPin = etNewPin.text.toString()
            val confirmPin = etConfirmNewPin.text.toString()

            when {
                currentPin.length != 6 -> {
                    etCurrentPin.error = "PIN harus terdiri dari 6 digit"
                }

                newPin.length != 6 -> {
                    etNewPin.error = "PIN baru harus terdiri dari 6 digit"
                }

                confirmPin.length != 6 -> {
                    etConfirmNewPin.error = "Konfirmasi PIN harus 6 digit"
                }

                newPin != confirmPin -> {
                    etConfirmNewPin.error = "Konfirmasi PIN tidak cocok"
                }

                currentPin == newPin -> {
                    etNewPin.error = "PIN baru harus berbeda dari PIN lama"
                }

                else -> {
                    Toast.makeText(
                        this,
                        "PIN berhasil diubah",
                        Toast.LENGTH_SHORT
                    ).show()
                    dialog.dismiss()
                }
            }
        }

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )
    }

    private fun setupAiUnderstandingSwitch() {
        switchAiUnderstanding.setOnClickListener {
            isAiUnderstandingEnabled = !isAiUnderstandingEnabled
            updateAiUnderstandingSwitch()
        }
        updateAiUnderstandingSwitch()
    }

    private fun updateAiUnderstandingSwitch() {
        val thumb = switchAiUnderstanding.getChildAt(0)

        if (isAiUnderstandingEnabled) {
            switchAiUnderstanding.setBackgroundResource(
                R.drawable.bg_pill_green
            )
            thumb.translationX = 0f
        } else {
            switchAiUnderstanding.setBackgroundResource(
                R.drawable.bg_pill_outline
            )

            val movement = 23 * resources.displayMetrics.density
            thumb.translationX = -movement
        }
    }

    private fun setupManageCategory() {
        findViewById<View>(R.id.btnManageCategory)?.setOnClickListener {
            startActivity(Intent(this, CategoryActivity::class.java))
        }
    }

    private fun setupChangeInitialBalance() {
        findViewById<View>(R.id.btnChangeInitialBalance)?.setOnClickListener {
            showChangeInitialBalanceDialog()
        }
    }

    private fun showChangeInitialBalanceDialog() {
        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_change_initial_balance, null)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val etBalance = dialogView.findViewById<EditText>(R.id.etInitialBalance)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnCancelBalance)
        val btnSave = dialogView.findViewById<TextView>(R.id.btnSaveBalance)

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnSave.setOnClickListener {
            val amountStr = etBalance.text.toString().trim()
            if (amountStr.isEmpty()) {
                etBalance.error = "Masukkan saldo awal"
                return@setOnClickListener
            }
            Toast.makeText(this, "Saldo awal berhasil diperbarui", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
    }

    private fun setupDeleteAllData() {
        val btnDeleteAllData = findViewById<View>(
            R.id.btnDeleteAllData
        )

        btnDeleteAllData.setOnClickListener {
            showDeleteAllDataDialog()
        }
    }

    private fun showDeleteAllDataDialog() {
        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_delete_all_data, null)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val btnCancel = dialogView.findViewById<TextView>(
            R.id.btnCancelDelete
        )

        val btnConfirm = dialogView.findViewById<TextView>(
            R.id.btnConfirmDelete
        )

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirm.setOnClickListener {
            Toast.makeText(
                this,
                "Fitur hapus data belum tersedia",
                Toast.LENGTH_SHORT
            ).show()

            dialog.dismiss()
        }

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )
    }
}
