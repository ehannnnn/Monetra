package app.project.monetra

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import app.project.monetra.data.AccountRepository
import app.project.monetra.data.NotificationRepository
import app.project.monetra.data.SessionManager
import app.project.monetra.data.TransactionRepository
import app.project.monetra.data.UserEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.lifecycle.lifecycleScope
import app.project.monetra.data.BackupExportManager
import app.project.monetra.data.BackupData
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import app.project.monetra.data.BackupImportManager

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private lateinit var switchAiUnderstanding: FrameLayout
    private var isAiUnderstandingEnabled = true

    private lateinit var accountRepository: AccountRepository
    private lateinit var session: SessionManager
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var notificationDot: View

    private var currentUser: UserEntity? = null

    private var rootView: View? = null


    private var pendingBackupJson: String? = null

    private val exportBackupLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                saveBackupToUri(uri)
            } else {
                pendingBackupJson = null
            }
        }


    private fun saveBackupToUri(uri: Uri) {
        val json = pendingBackupJson ?: return
        pendingBackupJson = null

        val context = requireContext()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                withContext(kotlinx.coroutines.Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw Exception("File tidak dapat disimpan.")
                }

                if (!isAdded) return@launch

                Toast.makeText(
                    context,
                    "Backup berhasil disimpan.",
                    Toast.LENGTH_LONG
                ).show()

            } catch (e: Exception) {
                if (isAdded) {
                    Toast.makeText(
                        context,
                        "Gagal menyimpan backup: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private val importBackupLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let {
                handleSelectedBackup(it)
            }
        }

    private fun showImportModeDialog(backup: BackupData) {
        val (dialogView, dialog) = showCustomImportDialog(
            R.layout.dialog_import_mode
        )

        dialogView.findViewById<TextView>(R.id.tvImportDescription).text =
            "Ditemukan ${backup.transactions.size} transaksi dan " +
                    "${backup.customCategories.size} kategori custom.\n\n" +
                    "Pilih bagaimana data backup akan diterapkan."

        dialogView.findViewById<View>(R.id.btnMergeImport)
            .setOnClickListener {
                dialog.dismiss()
                showMergeConfirmation(backup)
            }

        dialogView.findViewById<View>(R.id.btnReplaceImport)
            .setOnClickListener {
                dialog.dismiss()
                showReplaceConfirmation(backup)
            }

        dialogView.findViewById<View>(R.id.btnCancelImport)
            .setOnClickListener {
                dialog.dismiss()
            }
    }

    private fun showMergeConfirmation(backup: BackupData) {
        val (dialogView, dialog) = showCustomImportDialog(
            R.layout.dialog_confirm_merge
        )

        dialogView.findViewById<TextView>(R.id.tvMergeDescription).text =
            "Ditemukan ${backup.transactions.size} transaksi dan " +
                    "${backup.customCategories.size} kategori custom.\n\n" +
                    "Data backup akan ditambahkan ke data yang sudah ada. " +
                    "Transaksi lama tidak akan dihapus."

        dialogView.findViewById<View>(R.id.btnCancelMerge)
            .setOnClickListener {
                dialog.dismiss()
            }

        dialogView.findViewById<View>(R.id.btnConfirmMerge)
            .setOnClickListener {
                dialog.dismiss()

                performImportBackup(
                    backup,
                    BackupImportManager.ImportMode.MERGE
                )
            }
    }

    private fun showImportResultDialog(
        title: String,
        message: String
    ) {
        val (dialogView, dialog) = showCustomImportDialog(
            R.layout.dialog_import_result
        )

        dialogView.findViewById<TextView>(R.id.tvImportResultTitle).text =
            title

        dialogView.findViewById<TextView>(R.id.tvImportResultMessage).text =
            message

        dialogView.findViewById<View>(R.id.btnCloseImportResult)
            .setOnClickListener {
                dialog.dismiss()
            }
    }

    private fun showReplaceConfirmation(backup: BackupData) {
        val (dialogView, dialog) = showCustomImportDialog(
            R.layout.dialog_confirm_replace
        )

        dialogView.findViewById<View>(R.id.btnCancelReplace)
            .setOnClickListener {
                dialog.dismiss()
            }

        dialogView.findViewById<View>(R.id.btnConfirmReplace)
            .setOnClickListener {
                dialog.dismiss()

                performImportBackup(
                    backup,
                    BackupImportManager.ImportMode.REPLACE
                )
            }
    }
    private fun performImportBackup(
        backup: BackupData,
        mode: BackupImportManager.ImportMode
    ) {
        val context = requireContext()

        val progressDialog = AlertDialog.Builder(context)
            .setMessage("Sedang mengimpor data...")
            .setCancelable(false)
            .create()

        progressDialog.show()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = BackupImportManager(context)
                    .importBackup(backup, mode)

                if (!isAdded) return@launch

                result.onSuccess { importResult ->
                    val message = if (
                        mode == BackupImportManager.ImportMode.REPLACE
                    ) {
                        "Data transaksi dan kategori berhasil diganti " +
                                "menggunakan file backup."
                    } else {
                        "Transaksi ditambahkan: ${importResult.transactionsAdded}\n" +
                                "Kategori ditambahkan: ${importResult.categoriesAdded}\n" +
                                "Kategori dilewati: ${importResult.categoriesSkipped}"
                    }

                    showImportResultDialog(
                        "Import Berhasil!",
                        message
                    )

                    // Perbarui jumlah transaksi di halaman Profil.
                    loadProfile()

                }.onFailure { error ->
                    showImportResultDialog(
                        "Import Gagal!",
                        error.message ?: "Terjadi kesalahan saat mengimpor data."
                    )
                }

            } catch (e: Exception) {
                if (isAdded) {
                    showImportResultDialog(
                        "Import Gagal!",
                        e.message ?: "Terjadi kesalahan saat mengimpor data."
                    )
                }
            } finally {
                progressDialog.dismiss()
            }
        }
    }

    private fun showCustomImportDialog(layoutId: Int): Pair<View, AlertDialog> {
        val dialogView = layoutInflater.inflate(layoutId, null)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )

        return Pair(dialogView, dialog)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ViewCompat.setOnApplyWindowInsetsListener(view.findViewById(R.id.topBar)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val originalTop = (v.tag as? Int) ?: v.paddingTop
            v.tag = originalTop
            v.setPadding(v.paddingLeft, originalTop + systemBars.top, v.paddingRight, v.paddingBottom)
            insets
        }

        rootView = view

        accountRepository = AccountRepository(requireContext())
        session = SessionManager(requireContext())
        notificationRepository = NotificationRepository(requireContext())

        notificationDot = view.findViewById(R.id.notificationDot)
        // Buka dialog notifikasi
        view.findViewById<View>(R.id.btnNotification).setOnClickListener {
            NotificationDialog.show(
                requireContext(),
                notificationRepository
            ) {
                updateNotificationDot()
            }
        }

        isAiUnderstandingEnabled = session.isAiEnabled

        switchAiUnderstanding =
            view.findViewById(R.id.switchAiUnderstanding)

        setupAiUnderstandingSwitch()
        setupEditName()
        setupManageCategory()
        setupChangeInitialBalance()
        setupChangePin()
        setupDeleteAllData()
        setupPrivacyPolicy()
        setupAboutMonetra()
        setupExportBackup()
        setupImportBackup()

        loadProfile()
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
        updateNotificationDot()
    }

    private fun setupImportBackup() {
        val importButton = rootView?.findViewById<View>(R.id.btnImportBackup)
            ?: return

        importButton.setOnClickListener {
            importBackupLauncher.launch(
                arrayOf("application/json", "text/json", "application/octet-stream")
            )
        }
    }
    private fun handleSelectedBackup(uri: Uri) {
        val context = requireContext()

        val progressDialog = AlertDialog.Builder(context)
            .setMessage("Sedang memeriksa file backup...")
            .setCancelable(false)
            .create()

        progressDialog.show()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = BackupImportManager(context).readBackup(uri)

                if (!isAdded) return@launch

                result.onSuccess { backup ->
                    showImportModeDialog(backup)
                }.onFailure { error ->
                    showImportResultDialog(
                        "File Tidak Valid!",
                        error.message ?: "File backup tidak dapat dibaca."
                    )
                }
            } catch (e: Exception) {
                if (isAdded) {
                    showImportResultDialog(
                        "Import Gagal!",
                        e.message ?: "Terjadi kesalahan saat membaca file."
                    )
                }
            } finally {
                progressDialog.dismiss()
            }
        }
    }
    private fun updateNotificationDot() {
        notificationRepository.loadUnreadCount { count ->
            if (!isAdded || rootView == null) return@loadUnreadCount

            notificationDot.visibility =
                if (count > 0) View.VISIBLE else View.GONE
        }
    }

    private fun loadProfile() {
        val currentView = rootView ?: return

        accountRepository.getUser { user ->
            if (!isAdded || rootView == null) return@getUser

            if (user == null) return@getUser

            currentUser = user

            val initial = user.name.firstOrNull()?.uppercase() ?: "?"
            val joinDate = SimpleDateFormat(
                "MMM yyyy",
                Locale("id", "ID")
            ).format(Date(user.createdAt))

            currentView.findViewById<TextView>(
                R.id.tvProfileName
            ).text = user.name

            currentView.findViewById<TextView>(
                R.id.tvProfileInitial
            ).text = initial

            currentView.findViewById<TextView>(
                R.id.tvJoinDate
            ).text = "Sejak $joinDate"
        }

        TransactionRepository(requireContext()).loadAll { transactions ->
            if (!isAdded || rootView == null) return@loadAll

            currentView.findViewById<TextView>(
                R.id.tvTransactionCount
            ).text = "${transactions.size} Transaksi"
        }
    }

    private fun setupEditName() {
        rootView?.findViewById<View>(R.id.btnEditProfile)
            ?.setOnClickListener {
                showEditNameDialog()
            }
    }

    private fun showEditNameDialog() {
        val user = currentUser ?: return
        val context = requireContext()

        val dialogView = LayoutInflater.from(context)
            .inflate(R.layout.dialog_change_name, null)

        val etName = dialogView.findViewById<EditText>(R.id.etName)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnCancel)
        val btnSave = dialogView.findViewById<TextView>(R.id.btnSave)

        etName.setText(user.name)
        etName.setSelection(etName.text.length)

        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .create()

        dialog.show()
        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnSave.setOnClickListener {
            val newName = etName.text.toString().trim()

            if (newName.isEmpty()) {
                Toast.makeText(
                    context,
                    "Nama tidak boleh kosong",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                accountRepository.updateName(newName) {
                    loadProfile()
                    dialog.dismiss()
                }
            }
        }
    }

    private fun setupChangePin() {
        rootView?.findViewById<View>(R.id.btnChangePin)
            ?.setOnClickListener {
                showChangePinDialog()
            }
    }

    private fun showChangePinDialog() {
        val context = requireContext()

        val dialogView = LayoutInflater.from(context)
            .inflate(R.layout.dialog_change_pin, null)

        val dialog = AlertDialog.Builder(context)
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
                    accountRepository.changePin(currentPin, newPin) { success ->
                        if (!isAdded) return@changePin

                        if (success) {
                            Toast.makeText(
                                context,
                                "PIN berhasil diubah",
                                Toast.LENGTH_SHORT
                            ).show()

                            dialog.dismiss()
                        } else {
                            etCurrentPin.error = "PIN lama salah"
                        }
                    }
                }
            }
        }

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )
    }

    private fun showAiConfirmationDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_ai_confirmation, null)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )

        dialogView.findViewById<TextView>(R.id.btnCancelAi)
            .setOnClickListener {
                dialog.dismiss()
            }

        dialogView.findViewById<TextView>(R.id.btnConfirmDisableAi)
            .setOnClickListener {
                isAiUnderstandingEnabled = false
                session.isAiEnabled = false
                updateAiUnderstandingSwitch()
                dialog.dismiss()
            }

        dialog.show()
    }

    private fun setupAiUnderstandingSwitch() {
        switchAiUnderstanding.setOnClickListener {
            if (isAiUnderstandingEnabled) {
                // Minta konfirmasi sebelum menonaktifkan AI
                showAiConfirmationDialog()
            } else {
                // Mengaktifkan AI langsung
                isAiUnderstandingEnabled = true
                session.isAiEnabled = true
                updateAiUnderstandingSwitch()
            }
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
        rootView?.findViewById<View>(R.id.btnManageCategory)
            ?.setOnClickListener {
                startActivity(
                    Intent(requireContext(), CategoryActivity::class.java)
                )
            }
    }

    private fun setupChangeInitialBalance() {
        rootView?.findViewById<View>(R.id.btnChangeInitialBalance)
            ?.setOnClickListener {
                showChangeInitialBalanceDialog()
            }
    }

    private fun showChangeInitialBalanceDialog() {
        val context = requireContext()

        val dialogView = LayoutInflater.from(context)
            .inflate(R.layout.dialog_change_initial_balance, null)

        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .create()

        val etBalance = dialogView.findViewById<EditText>(
            R.id.etInitialBalance
        )

        currentUser?.initialBalance
            ?.takeIf { it > 0 }
            ?.let {
                etBalance.setText(it.toString())
            }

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
            val amountStr = etBalance.text.toString().trim()

            if (amountStr.isEmpty()) {
                etBalance.error = "Masukkan saldo awal"
                return@setOnClickListener
            }

            val amount = amountStr.filter { it.isDigit() }.toLongOrNull()

            if (amount == null) {
                etBalance.error = "Nominal tidak valid"
                return@setOnClickListener
            }

            accountRepository.updateInitialBalance(amount) {
                if (!isAdded) return@updateInitialBalance

                Toast.makeText(
                    context,
                    "Saldo awal berhasil diperbarui",
                    Toast.LENGTH_SHORT
                ).show()

                currentUser = currentUser?.copy(initialBalance = amount)
                dialog.dismiss()
            }
        }

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )
    }

    private fun setupPrivacyPolicy() {
        rootView?.findViewById<View>(R.id.btnPrivacyPolicy)
            ?.setOnClickListener {
                showPrivacyPolicyDialog()
            }
    }

    private fun setupAboutMonetra() {
        rootView?.findViewById<View>(R.id.btnAboutMonetra)
            ?.setOnClickListener {
                showAboutMonetraDialog()
            }
    }

    private fun showPrivacyPolicyDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_privacy_policy, null)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialogView.findViewById<TextView>(R.id.btnClosePrivacy)
            .setOnClickListener {
                dialog.dismiss()
            }

        dialog.show()
        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )
    }

    private fun showAboutMonetraDialog() {
        val context = requireContext()

        val dialogView = LayoutInflater.from(context)
            .inflate(R.layout.dialog_about_monetra, null)

        val versionName = try {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName ?: BuildConfig.VERSION_NAME
        } catch (_: Exception) {
            BuildConfig.VERSION_NAME
        }

        dialogView.findViewById<TextView>(R.id.tvAboutVersion).text =
            "Versi $versionName"

        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .create()

        dialogView.findViewById<TextView>(R.id.btnCloseAbout)
            .setOnClickListener {
                dialog.dismiss()
            }

        dialog.show()
        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )
    }

    private fun setupExportBackup() {
        val exportButton = rootView?.findViewById<View>(R.id.btnExportBackup)
            ?: return

        exportButton.setOnClickListener {
            val context = requireContext()

            val progressDialog = AlertDialog.Builder(context)
                .setMessage("Sedang menyiapkan file backup...")
                .setCancelable(false)
                .create()

            exportButton.isEnabled = false
            progressDialog.show()

            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val result = BackupExportManager(context).createBackupJson()

                    if (!isAdded) return@launch

                    result.onSuccess { json ->
                        pendingBackupJson = json

                        val date = SimpleDateFormat(
                            "yyyyMMdd_HHmm",
                            Locale.getDefault()
                        ).format(Date())

                        exportBackupLauncher.launch(
                            "monetra_backup_$date.json"
                        )
                    }.onFailure { error ->
                        Toast.makeText(
                            context,
                            "Export gagal: ${error.message ?: "Terjadi kesalahan"}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } catch (e: Exception) {
                    if (isAdded) {
                        Toast.makeText(
                            context,
                            "Export gagal: ${e.message ?: "Terjadi kesalahan"}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } finally {
                    progressDialog.dismiss()
                    exportButton.isEnabled = true
                }
            }
        }
    }

    private fun setupDeleteAllData() {
        rootView?.findViewById<View>(R.id.btnDeleteAllData)
            ?.setOnClickListener {
                showDeleteAllDataDialog()
            }
    }

    private fun showDeleteAllDataDialog() {
        val context = requireContext()

        val dialogView = LayoutInflater.from(context)
            .inflate(R.layout.dialog_delete_all_data, null)

        val dialog = AlertDialog.Builder(context)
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
            dialog.dismiss()

            accountRepository.deleteAllData {
                if (!isAdded) return@deleteAllData

                startActivity(
                    Intent(context, RegistrasiActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                        )
                    }
                )

                requireActivity().finish()
            }
        }

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        rootView = null
    }
}
