package app.project.monetra

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import app.project.monetra.ai.GeminiClient
import app.project.monetra.ai.TransactionDraft
import app.project.monetra.ai.TransactionInterpreter
import app.project.monetra.data.CategoryCatalog
import app.project.monetra.data.SessionManager
import app.project.monetra.data.TransactionRepository

class ChatFragment : Fragment(R.layout.fragment_chat) {

    private lateinit var etTransaction: EditText
    private lateinit var btnSend: ImageButton
    private lateinit var btnMic: ImageButton
    private lateinit var cardAiProcessing: View
    private lateinit var cardVoiceError: View
    private lateinit var tvVoiceError: TextView
    private lateinit var tvAiProcessing: TextView

    private lateinit var repository: TransactionRepository
    private lateinit var interpreter: TransactionInterpreter

    private val voiceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val transcript = result.data
                ?.getStringExtra(VoiceActivity.EXTRA_TRANSCRIPT)
                .orEmpty()

            if (transcript.isNotBlank()) {
                etTransaction.setText(transcript)
                submitInput(fromVoice = true)
            }
        } else if (
            result.data?.getBooleanExtra(
                VoiceActivity.EXTRA_OPEN_MANUAL,
                false
            ) == true
        ) {
            showManualSheet()
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchVoice()
        } else {
            showVoiceError(
                "Izin mikrofon diperlukan untuk mencatat lewat suara."
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = TransactionRepository(requireContext())

        val session = SessionManager(requireContext())

        interpreter = TransactionInterpreter(
            GeminiClient(
                BuildConfig.GEMINI_API_KEY,
                BuildConfig.GEMINI_MODEL
            ),
            isAiEnabled = { session.isAiEnabled }
        )

        bindViews(view)
        bindActions(view)
    }

    private fun bindViews(view: View) {
        etTransaction = view.findViewById(R.id.etTransaction)
        btnSend = view.findViewById(R.id.btnSend)
        btnMic = view.findViewById(R.id.btnMic)
        cardAiProcessing = view.findViewById(R.id.cardAiProcessing)
        cardVoiceError = view.findViewById(R.id.cardVoiceError)
        tvVoiceError = view.findViewById(R.id.tvVoiceError)
        tvAiProcessing = view.findViewById(R.id.tvAiProcessing)

        view.findViewById<TextView>(R.id.tvAiMode).text =
            if (interpreter.isAiConfigured()) {
                "Gemini siap mengenali nominal & kategori otomatis."
            } else {
                "Mode dasar aktif. Tambahkan GEMINI_API_KEY untuk mengaktifkan AI."
            }
    }

    private fun bindActions(view: View) {
        view.findViewById<View>(R.id.example1).setOnClickListener {
            fillExample("nasi padang 20rb")
        }

        view.findViewById<View>(R.id.example2).setOnClickListener {
            fillExample("tadi beli bensin 30 ribu")
        }

        view.findViewById<View>(R.id.example3).setOnClickListener {
            fillExample("dapat uang saku 500 ribu")
        }

        btnSend.setOnClickListener {
            submitInput()
        }

        btnMic.setOnClickListener {
            checkMicrophonePermission()
        }

        view.findViewById<ImageButton>(R.id.btnManual).setOnClickListener {
            showManualSheet()
        }

        view.findViewById<TextView>(R.id.btnOpenSettings).setOnClickListener {
            openAppSettings()
        }

        etTransaction.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                submitInput()
                true
            } else {
                false
            }
        }

        view.findViewById<View>(R.id.btnNotification).setOnClickListener {
            Toast.makeText(
                requireContext(),
                "Belum ada notifikasi baru",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun fillExample(text: String) {
        etTransaction.setText(text)
        etTransaction.setSelection(text.length)
        etTransaction.requestFocus()
    }

    private fun submitInput(fromVoice: Boolean = false) {
        val text = etTransaction.text.toString().trim()

        if (text.isBlank()) {
            etTransaction.error = "Tulis transaksi dulu"
            etTransaction.requestFocus()
            return
        }

        hideKeyboard()
        setLoading(true)

        cardVoiceError.visibility = View.GONE

        tvAiProcessing.text =
            if (interpreter.isAiConfigured()) {
                "Gemini sedang mengekstrak nominal, kategori, dan tanggal."
            } else {
                "Parser dasar sedang membaca nominal, kategori, dan tanggal."
            }

        interpreter.interpret(text) { draft ->
            if (!isAdded) return@interpret

            setLoading(false)
            showConfirmation(draft, fromVoice)
        }
    }

    private fun showConfirmation(
        draft: TransactionDraft,
        fromVoice: Boolean = false
    ) {
        val inputLabel = when {
            draft.source == TransactionDraft.SOURCE_MANUAL -> "Manual"
            draft.source == TransactionDraft.SOURCE_AI && fromVoice -> "AI · suara"
            draft.source == TransactionDraft.SOURCE_AI -> "AI · teks"
            fromVoice -> "Mode dasar · suara"
            else -> "Mode dasar"
        }

        TransactionConfirmationSheet(
            requireContext(),
            draft,
            inputLabel
        ) { transaction ->
            repository.insert(transaction) {
                if (!isAdded) return@insert

                etTransaction.setText("")

                Toast.makeText(
                    requireContext(),
                    "Transaksi masuk ke catatan",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }.show()
    }

    private fun showManualSheet() {
        val draft = TransactionDraft(
            type = app.project.monetra.data.TransactionEntity.TYPE_EXPENSE,
            category = CategoryCatalog.expense.first(),
            description = "",
            dateMillis = System.currentTimeMillis(),
            source = TransactionDraft.SOURCE_MANUAL
        )

        showConfirmation(draft)
    }

    private fun setLoading(loading: Boolean) {
        cardAiProcessing.visibility =
            if (loading) View.VISIBLE else View.GONE

        btnSend.isEnabled = !loading
        btnMic.isEnabled = !loading
        etTransaction.isEnabled = !loading
    }

    private fun checkMicrophonePermission() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED -> launchVoice()

            else -> permissionLauncher.launch(
                Manifest.permission.RECORD_AUDIO
            )
        }
    }

    private fun launchVoice() {
        cardVoiceError.visibility = View.GONE

        voiceLauncher.launch(
            Intent(requireContext(), VoiceActivity::class.java)
        )
    }

    private fun showVoiceError(message: String) {
        tvVoiceError.text = message
        cardVoiceError.visibility = View.VISIBLE
    }

    private fun openAppSettings() {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${requireContext().packageName}")
            )
        )
    }

    private fun hideKeyboard() {
        val imm = requireContext()
            .getSystemService(InputMethodManager::class.java)

        imm.hideSoftInputFromWindow(etTransaction.windowToken, 0)
    }
}
