package app.project.monetra

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import app.project.monetra.data.CategoryCatalog
import app.project.monetra.data.FormatUtils
import app.project.monetra.data.TransactionEntity
import app.project.monetra.data.TransactionRepository

class RiwayatActivity : AppCompatActivity() {

    private lateinit var repository: TransactionRepository
    private lateinit var layoutRiwayatContainer: LinearLayout
    private lateinit var tvRiwayatCount: TextView
    private lateinit var etSearchRiwayat: EditText
    private var allTransactions: List<TransactionEntity> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_riwayat)
        window.statusBarColor = ContextCompat.getColor(this, R.color.monetra_bg)
        window.navigationBarColor = ContextCompat.getColor(this, android.R.color.white)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        repository = TransactionRepository(this)
        layoutRiwayatContainer = findViewById(R.id.layoutRiwayatContainer)
        tvRiwayatCount = findViewById(R.id.tvRiwayatCount)
        etSearchRiwayat = findViewById(R.id.etSearchRiwayat)

        findViewById<View>(R.id.btnBackRiwayat).setOnClickListener { finish() }

        findViewById<View>(R.id.btnAddTransactionRiwayat).setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_OPEN_CHAT, true)
                    addFlags(
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                }
            )
        }

        etSearchRiwayat.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                filterAndRender(s.toString())
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    override fun onResume() {
        super.onResume()
        loadTransactions()
    }

    private fun loadTransactions() {
        repository.loadAll { transactions ->
            allTransactions = transactions
            filterAndRender(etSearchRiwayat.text.toString())
        }
    }

    private fun filterAndRender(query: String) {
        val filtered = if (query.isBlank()) {
            allTransactions
        } else {
            allTransactions.filter {
                it.description.contains(query, ignoreCase = true) ||
                        it.category.contains(query, ignoreCase = true)
            }
        }

        tvRiwayatCount.text = "${filtered.size} Transaksi"
        layoutRiwayatContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)

        if (filtered.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "Tidak ada riwayat transaksi."
                setTextColor(ContextCompat.getColor(context, R.color.monetra_gray_text))
                textSize = 13f
                setPadding(16, 16, 16, 16)
                gravity = android.view.Gravity.CENTER
            }
            layoutRiwayatContainer.addView(emptyTv)
            return
        }

        val grouped = filtered.groupBy { FormatUtils.relativeDate(it.dateMillis) }

        for ((dateStr, txs) in grouped) {
            val dateCard = inflater.inflate(R.layout.item_riwayat_date_group, layoutRiwayatContainer, false)
            val tvDateHeader = dateCard.findViewById<TextView>(R.id.tvRiwayatDateHeader)
            val tvDateTotal = dateCard.findViewById<TextView>(R.id.tvRiwayatDateTotal)
            val containerItems = dateCard.findViewById<LinearLayout>(R.id.layoutRiwayatGroupItems)

            tvDateHeader.text = dateStr
            val groupSum = txs.sumOf { if (it.type == TransactionEntity.TYPE_INCOME) it.amount else -it.amount }
            tvDateTotal.text = "Total: ${FormatUtils.signedRupiah(groupSum, groupSum >= 0)}"
            tvDateTotal.setTextColor(ContextCompat.getColor(this, if (groupSum >= 0) R.color.monetra_green else R.color.monetra_red))

            containerItems.removeAllViews()
            for (tx in txs) {
                val txView = inflater.inflate(R.layout.item_transaction, containerItems, false)
                val isIncome = tx.type == TransactionEntity.TYPE_INCOME
                val titleTv = txView.findViewById<TextView>(R.id.tvTransactionTitle)
                val metaTv = txView.findViewById<TextView>(R.id.tvTransactionMeta)
                val amountTv = txView.findViewById<TextView>(R.id.tvTransactionAmount)
                val iconView = txView.findViewById<ImageView>(R.id.ivCategoryIcon)
                val iconContainer = txView.findViewById<FrameLayout>(R.id.iconContainer)

                titleTv.text = tx.description
                metaTv.text = "${tx.category} • ${FormatUtils.relativeDate(tx.dateMillis)}"
                amountTv.text = FormatUtils.signedRupiah(tx.amount, isIncome)
                amountTv.setTextColor(ContextCompat.getColor(this, if (isIncome) R.color.monetra_green else R.color.monetra_red))
                iconContainer.backgroundTintList = null
                iconContainer.setBackgroundResource(if (isIncome) R.drawable.bg_icon_soft_green else R.drawable.bg_icon_soft_purple)
                iconView.setImageResource(CategoryCatalog.iconFor(this, tx.category))
                iconView.imageTintList = null

                txView.setOnClickListener {
                    showDeleteConfirmationDialog(tx)
                }

                containerItems.addView(txView)
            }

            layoutRiwayatContainer.addView(dateCard)
        }
    }

    private fun showDeleteConfirmationDialog(tx: TransactionEntity) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_delete_transaction, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<TextView>(R.id.tvDelTxTitle).text = tx.description
        val tvAmt = dialogView.findViewById<TextView>(R.id.tvDelTxAmount)
        val isIncome = tx.type == TransactionEntity.TYPE_INCOME
        tvAmt.text = FormatUtils.signedRupiah(tx.amount, isIncome)
        tvAmt.setTextColor(ContextCompat.getColor(this, if (isIncome) R.color.monetra_green else R.color.monetra_red))

        dialogView.findViewById<TextView>(R.id.btnCancelDeleteTx).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<TextView>(R.id.btnConfirmDeleteTx).setOnClickListener {
            repository.delete(tx) {
                loadTransactions()
                Toast.makeText(this, "Transaksi '${tx.description}' dihapus", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }

        dialog.show()
    }
}
