package app.project.monetra

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import app.project.monetra.data.AccountRepository
import app.project.monetra.data.SessionManager
import android.text.InputType

class RegistrasiActivity : AppCompatActivity() {

    private lateinit var repository: AccountRepository
    private lateinit var session: SessionManager

    private lateinit var etNama: EditText
    private lateinit var etPin: EditText
    private lateinit var etConfirmPin: EditText
    private lateinit var etSaldo: EditText
    private lateinit var btnStart: AppCompatButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_registrasi)
        window.statusBarColor = ContextCompat.getColor(this, R.color.monetra_bg)
        window.navigationBarColor = ContextCompat.getColor(this, android.R.color.white)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById<View>(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        repository = AccountRepository(this)
        session = SessionManager(this)

        etNama = findViewById(R.id.etNama)
        etPin = findViewById(R.id.etPin)
        etConfirmPin = findViewById(R.id.etConfirmPin)
        etSaldo = findViewById(R.id.etSaldo)
        btnStart = findViewById(R.id.btnStartAdventure)
        setupPinVisibility()

        btnStart.setOnClickListener { submit() }
        findViewById<View>(R.id.tvLoginLink).setOnClickListener { openLoginIfAccountExists() }
    }

    private fun setupPinVisibility() {
        fun setupToggle(editText: EditText) {
            var isVisible = false

            fun updateIcon() {
                editText.setCompoundDrawablesWithIntrinsicBounds(
                    0,
                    0,
                    if (isVisible) R.drawable.ic_eye_off else R.drawable.ic_eye,
                    0
                )
            }

            updateIcon()

            editText.setOnTouchListener { _, event ->
                if (event.action == android.view.MotionEvent.ACTION_UP) {
                    val drawableEnd = editText.compoundDrawables[2]

                    if (drawableEnd != null &&
                        event.x >= editText.width - editText.paddingRight - drawableEnd.bounds.width()
                    ) {
                        isVisible = !isVisible

                        val cursorPosition = editText.selectionStart

                        editText.inputType = if (isVisible) {
                            InputType.TYPE_CLASS_NUMBER
                        } else {
                            InputType.TYPE_CLASS_NUMBER or
                                    InputType.TYPE_NUMBER_VARIATION_PASSWORD
                        }

                        updateIcon()

                        if (cursorPosition >= 0) {
                            editText.setSelection(cursorPosition.coerceAtMost(editText.text.length))
                        }

                        return@setOnTouchListener true
                    }
                }
                false
            }
        }

        setupToggle(etPin)
        setupToggle(etConfirmPin)
    }
    private fun submit() {
        val name = etNama.text.toString().trim()
        val pin = etPin.text.toString()
        val confirmPin = etConfirmPin.text.toString()
        val balanceDigits = etSaldo.text.toString().filter { it.isDigit() }

        when {
            name.isEmpty() -> etNama.error = "Nama wajib diisi"
            pin.length != PIN_LENGTH -> etPin.error = "PIN harus $PIN_LENGTH digit"
            pin != confirmPin -> etConfirmPin.error = "Konfirmasi PIN tidak cocok"
            else -> {
                val balance = if (balanceDigits.isEmpty()) 0L else balanceDigits.toLongOrNull()
                if (balance == null) {
                    etSaldo.error = "Nominal terlalu besar"
                    return
                }

                // Cegah dobel ketuk membuat dua akun.
                btnStart.isEnabled = false
                repository.register(name, pin, balance) {
                    session.unlock()
                    startActivity(Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    })
                    finish()
                }
            }
        }
    }

    private fun openLoginIfAccountExists() {
        repository.hasAccount { exists ->
            if (exists) {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Belum ada akun di perangkat ini.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private companion object {
        const val PIN_LENGTH = 6
    }
}