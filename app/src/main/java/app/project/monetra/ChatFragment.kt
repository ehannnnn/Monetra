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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import app.project.monetra.ai.GeminiClient
import app.project.monetra.ai.TransactionDraft
import app.project.monetra.ai.TransactionInterpreter
import app.project.monetra.data.CategoryCatalog
import app.project.monetra.data.SessionManager
import app.project.monetra.data.TransactionRepository
import app.project.monetra.data.NotificationEntity
import app.project.monetra.data.NotificationRepository
import app.project.monetra.data.TransactionEntity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.constraintlayout.widget.ConstraintLayout
import app.project.monetra.ai.GroqClient

class ChatFragment : Fragment(R.layout.fragment_chat) {

    private lateinit var etTransaction: EditText
    private lateinit var btnSend: ImageButton
    private lateinit var btnMic: ImageButton
    private lateinit var cardAiProcessing: View
    private lateinit var cardVoiceError: View
    private lateinit var tvVoiceError: TextView
    private lateinit var tvAiProcessing: TextView

    private lateinit var repository: TransactionRepository

    private lateinit var notificationRepository: NotificationRepository
    private lateinit var interpreter: TransactionInterpreter

    private lateinit var notificationDot: View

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

        ViewCompat.setOnApplyWindowInsetsListener(view.findViewById(R.id.topBarChat)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val originalTop = (v.tag as? Int) ?: v.paddingTop
            v.tag = originalTop
            v.setPadding(v.paddingLeft, originalTop + systemBars.top, v.paddingRight, v.paddingBottom)
            insets
        }

        repository = TransactionRepository(requireContext())

        notificationRepository = NotificationRepository(requireContext())

        val session = SessionManager(requireContext())

        interpreter = TransactionInterpreter(
            clients = listOf(
                GeminiClient(BuildConfig.GEMINI_API_KEY, BuildConfig.GEMINI_MODEL),
                GroqClient(BuildConfig.GROQ_API_KEY, BuildConfig.GROQ_MODEL)
            ),
            isAiEnabled = { session.isAiEnabled }
        )

        bindViews(view)
        bindActions(view)

        val inputDock = view.findViewById<View>(R.id.inputDock)
        val decorView = requireActivity().window.decorView

        ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets ->

            val imeHeight = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            ).bottom

            val isKeyboardVisible = insets.isVisible(
                WindowInsetsCompat.Type.ime()
            )

            inputDock.translationY = 0f

            if (isKeyboardVisible) {
                val location = IntArray(2)
                inputDock.getLocationInWindow(location)

                val inputDockBottom = location[1] + inputDock.height
                val keyboardTop = decorView.height - imeHeight

                val offset = keyboardTop - inputDockBottom

                inputDock.translationY = offset.toFloat()
            }

            insets
        }

        ViewCompat.requestApplyInsets(decorView)
    }

    private fun bindViews(view: View) {
        etTransaction = view.findViewById(R.id.etTransaction)
        btnSend = view.findViewById(R.id.btnSend)
        btnMic = view.findViewById(R.id.btnMic)
        cardAiProcessing = view.findViewById(R.id.cardAiProcessing)
        cardVoiceError = view.findViewById(R.id.cardVoiceError)
        tvVoiceError = view.findViewById(R.id.tvVoiceError)
        tvAiProcessing = view.findViewById(R.id.tvAiProcessing)
        notificationDot = view.findViewById(R.id.notificationDot)

        view.findViewById<TextView>(R.id.tvAiMode).text =
            if (interpreter.isAiConfigured()) {
                "Asisten AI siap mengenali nominal & kategori otomatis."
            } else {
                "Mode dasar aktif. Periksa konfigurasi API Key untuk mengaktifkan AI."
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
            NotificationDialog.show(
                requireContext(),
                notificationRepository
            ) {
                updateNotificationDot()
            }
        }
    }

    private fun updateNotificationDot() {
        notificationRepository.loadUnreadCount { count ->
            if (!isAdded) return@loadUnreadCount

            notificationDot.visibility =
                if (count > 0) View.VISIBLE else View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        updateNotificationDot()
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
                "Asisten AI sedang mengekstrak nominal, kategori, dan tanggal."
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

                val title = if (transaction.type == TransactionEntity.TYPE_INCOME) {
                    "Pemasukan berhasil dicatat"
                } else {
                    "Pengeluaran berhasil dicatat"
                }

                val notification = NotificationEntity(
                    title = title,
                    message = "Transaksi ${transaction.category} berhasil disimpan.",
                    description = transaction.description,
                    category = transaction.category,
                    amount = transaction.amount,
                    type = transaction.type,
                    dateMillis = transaction.dateMillis
                )

                notificationRepository.insert(notification) {
                    if (!isAdded) return@insert

                    (activity as? MainActivity)?.showTransactionNotification(notification)
                    updateNotificationDot()
                }
            }
        }.show()
    }

    private fun showManualSheet() {
        val draft = TransactionDraft(
            type = app.project.monetra.data.TransactionEntity.TYPE_EXPENSE,
            category = CategoryCatalog.expense(requireContext()).first(),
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