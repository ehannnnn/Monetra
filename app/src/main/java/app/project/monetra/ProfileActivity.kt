package app.project.monetra

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import android.content.Intent
import android.view.View
import android.widget.EditText

class ProfileActivity : AppCompatActivity() {

    private lateinit var switchAiUnderstanding: FrameLayout
    private var isAiUnderstandingEnabled = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        switchAiUnderstanding = findViewById(R.id.switchAiUnderstanding)

        setupAiUnderstandingSwitch()
        setupManageCategory()
        setupChangeInitialBalance()
        setupChangePin()
        setupDeleteAllData()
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
                        "Validasi PIN berhasil",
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


    private fun setupChangeInitialBalance() {
        val btnChangeInitialBalance = findViewById<View>(
            R.id.btnChangeInitialBalance
        )

        btnChangeInitialBalance.setOnClickListener {
            showChangeInitialBalanceDialog()
        }
    }

    private fun showChangeInitialBalanceDialog() {
        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_change_initial_balance, null)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val etInitialBalance = dialogView.findViewById<EditText>(
            R.id.etInitialBalance
        )

        val btnCancel = dialogView.findViewById<TextView>(
            R.id.btnCancelBalance
        )

        val btnSave = dialogView.findViewById<TextView>(
            R.id.btnSaveBalance
        )

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnSave.setOnClickListener {
            val balanceText = etInitialBalance.text.toString().trim()
            val balance = balanceText.toLongOrNull()

            if (balanceText.isEmpty() || balance == null || balance <= 0) {
                etInitialBalance.error = "Masukkan nominal yang valid"
                return@setOnClickListener
            }

            Toast.makeText(
                this,
                "Saldo awal berhasil diperbarui",
                Toast.LENGTH_SHORT
            ).show()

            dialog.dismiss()
        }

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )
    }


    private fun setupAiUnderstandingSwitch() {
        updateAiUnderstandingSwitch()

        switchAiUnderstanding.setOnClickListener {
            if (isAiUnderstandingEnabled) {
                showDisableAiConfirmation()
            } else {
                isAiUnderstandingEnabled = true
                updateAiUnderstandingSwitch()

                Toast.makeText(
                    this,
                    "AI Understanding diaktifkan",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun setupManageCategory() {
        val btnManageCategory = findViewById<View>(
            R.id.btnManageCategory
        )

        btnManageCategory.setOnClickListener {
            val intent = Intent(this, CategoryActivity::class.java)
            startActivity(intent)
        }
    }

    private fun showDisableAiConfirmation() {
        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_ai_confirmation, null)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val btnCancel = dialogView.findViewById<TextView>(
            R.id.btnCancelAi
        )

        val btnConfirm = dialogView.findViewById<TextView>(
            R.id.btnConfirmDisableAi
        )

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirm.setOnClickListener {
            isAiUnderstandingEnabled = false
            updateAiUnderstandingSwitch()

            Toast.makeText(
                this,
                "AI Understanding dinonaktifkan",
                Toast.LENGTH_SHORT
            ).show()

            dialog.dismiss()
        }

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )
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
