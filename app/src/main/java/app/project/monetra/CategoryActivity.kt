package app.project.monetra

import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.project.monetra.data.AccountRepository
import app.project.monetra.data.CategoryCatalog
import app.project.monetra.data.FormatUtils
import app.project.monetra.data.TransactionEntity
import app.project.monetra.data.TransactionRepository

data class CategoryModel(
    val name: String,
    var txCount: Int,
    val iconRes: Int,
    val accentColorRes: Int,
    val isCustom: Boolean = false,
    val isIncome: Boolean = false
)

data class CategoryTransaction(
    val id: Long,
    val title: String,
    val meta: String,
    val amount: String,
    val isIncome: Boolean,
    val iconRes: Int = R.drawable.ic_mod_food
)

class CategoryActivity : AppCompatActivity() {

    private val categories = mutableListOf(
        CategoryModel("Makanan & Minuman", 0, R.drawable.ic_mod_food, R.color.monetra_purple, false, false),
        CategoryModel("Transportasi", 0, R.drawable.ic_mod_transport, R.color.monetra_green, false, false),
        CategoryModel("Belanja", 0, R.drawable.ic_mod_shopping, R.color.monetra_yellow, false, false),
        CategoryModel("Tagihan", 0, R.drawable.ic_mod_bills, R.color.monetra_red, false, false),
        CategoryModel("Kesehatan", 0, R.drawable.ic_mod_health, R.color.monetra_purple, false, false),
        CategoryModel("Pendidikan", 0, R.drawable.ic_mod_bills, R.color.monetra_green, false, false),
        CategoryModel("Lainnya", 0, R.drawable.ic_mod_more_purple, R.color.monetra_gray_text, false, false),
        CategoryModel("Gaji Bulanan", 0, R.drawable.ic_mod_wallet, R.color.monetra_green, false, true),
        CategoryModel("Freelance", 0, R.drawable.ic_mod_bonus, R.color.monetra_blue, false, true)
    )

    private var showingIncome = false
    private lateinit var adapter: CategoryAdapter
    private lateinit var rvCategories: RecyclerView
    private lateinit var tvActiveCount: TextView
    private lateinit var repository: TransactionRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_category)
        window.statusBarColor = ContextCompat.getColor(this, R.color.monetra_bg)
        window.navigationBarColor = ContextCompat.getColor(this, android.R.color.white)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        repository = TransactionRepository(this)
        loadCustomCategories()

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        AccountRepository(this).getUser { user ->
            val initial = user?.name?.firstOrNull()?.uppercase() ?: "R"
            findViewById<TextView>(R.id.btnProfileAvatarCat)?.text = initial
        }
        findViewById<View>(R.id.btnProfileAvatarCat)?.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(MainActivity.EXTRA_OPEN_PROFILE, true)
                }
            )
        }

        rvCategories = findViewById(R.id.rvCategories)
        tvActiveCount = findViewById(R.id.tvActiveCount)
        rvCategories.layoutManager = GridLayoutManager(this, 2)

        val tabPengeluaran = findViewById<TextView>(R.id.tabPengeluaran)
        val tabPemasukan = findViewById<TextView>(R.id.tabPemasukan)

        tabPengeluaran.setOnClickListener {
            showingIncome = false
            tabPengeluaran.setBackgroundResource(R.drawable.bg_brutal_button_red)
            tabPengeluaran.setTextColor(ContextCompat.getColor(this, R.color.monetra_white))
            tabPemasukan.setBackgroundResource(R.drawable.bg_brutal_button_white)
            tabPemasukan.setTextColor(ContextCompat.getColor(this, R.color.monetra_black))
            updateList()
        }

        tabPemasukan.setOnClickListener {
            showingIncome = true
            tabPemasukan.setBackgroundResource(R.drawable.bg_brutal_button_red)
            tabPemasukan.setTextColor(ContextCompat.getColor(this, R.color.monetra_white))
            tabPengeluaran.setBackgroundResource(R.drawable.bg_brutal_button_white)
            tabPengeluaran.setTextColor(ContextCompat.getColor(this, R.color.monetra_black))
            updateList()
        }

        findViewById<View>(R.id.btnTambahKategoriBottom).setOnClickListener {
            showAddCategoryDialog()
        }

        updateList()
    }

    override fun onResume() {
        super.onResume()
        refreshCounts()
    }

    private fun saveCustomCategories() {
        val prefs = getSharedPreferences("monetra_custom_cats", MODE_PRIVATE)
        val customCats = categories.filter { it.isCustom }
        val set = customCats.map { "${it.name}|${it.iconRes}|${it.accentColorRes}|${it.isIncome}" }.toSet()
        prefs.edit().putStringSet("saved_cats", set).apply()
    }

    private fun loadCustomCategories() {
        val prefs = getSharedPreferences("monetra_custom_cats", MODE_PRIVATE)
        val set = prefs.getStringSet("saved_cats", emptySet()) ?: emptySet()
        for (item in set) {
            val parts = item.split("|")
            if (parts.size == 4) {
                val name = parts[0]
                val iconRes = parts[1].toIntOrNull() ?: R.drawable.ic_mod_food
                val colorRes = parts[2].toIntOrNull() ?: R.color.monetra_purple
                val isInc = parts[3].toBoolean()
                if (categories.none { it.name.equals(name, true) }) {
                    categories.add(CategoryModel(name, 0, iconRes, colorRes, true, isInc))
                }
            }
        }
    }

    private fun refreshCounts() {
        repository.loadAll { transactions ->
            categories.forEach { category ->
                category.txCount = transactions.count { it.category == category.name }
            }
            updateList()
        }
    }

    private fun updateList() {
        val filtered = categories.filter { it.isIncome == showingIncome }
        tvActiveCount.text = "● ${filtered.size} KATEGORI AKTIF"
        adapter = CategoryAdapter(filtered,
            onItemClick = { cat -> showCategoryDetailDialog(cat) },
            onDeleteClick = { cat -> showDeleteCategoryDialog(cat) }
        )
        rvCategories.adapter = adapter
    }

    private fun showAddCategoryDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_category, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val etName = dialogView.findViewById<EditText>(R.id.etCategoryName)
        val btnPengeluaran = dialogView.findViewById<TextView>(R.id.btnModalPengeluaran)
        val btnPemasukan = dialogView.findViewById<TextView>(R.id.btnModalPemasukan)

        val tvColorName = dialogView.findViewById<TextView>(R.id.tvColorName)
        val previewIvIcon = dialogView.findViewById<ImageView>(R.id.previewIvIcon)
        val previewTvName = dialogView.findViewById<TextView>(R.id.previewTvName)
        val previewTvType = dialogView.findViewById<TextView>(R.id.previewTvType)
        val previewIconBox = dialogView.findViewById<FrameLayout>(R.id.previewIconBox)

        var isModalIncome = showingIncome
        var selectedIconRes = R.drawable.ic_mod_food
        var selectedColorRes = R.color.monetra_purple
        var colorNameStr = "Tab Ungu"

        fun updatePreview() {
            previewIvIcon.setImageResource(selectedIconRes)
            previewIvIcon.imageTintList = null
            previewIconBox.setBackgroundResource(if (isModalIncome) R.drawable.bg_icon_soft_green else R.drawable.bg_icon_soft_purple)
            tvColorName.text = "● $colorNameStr"

            val nameText = etName.text.toString().trim()
            previewTvName.text = if (nameText.isEmpty()) "Skincare" else nameText
            previewTvType.text = if (isModalIncome) "Kategori Pemasukan" else "Kategori Pengeluaran"
            previewTvType.setTextColor(ContextCompat.getColor(this, if (isModalIncome) R.color.monetra_green else R.color.monetra_red))
        }

        val iconsPengeluaran = listOf(
            R.drawable.ic_mod_food,
            R.drawable.ic_mod_transport,
            R.drawable.ic_mod_shopping,
            R.drawable.ic_mod_bills,
            R.drawable.ic_mod_health,
            R.drawable.ic_mod_more_purple
        )

        val iconsPemasukan = listOf(
            R.drawable.ic_mod_wallet,
            R.drawable.ic_mod_bonus,
            R.drawable.ic_mod_store,
            R.drawable.ic_mod_gift,
            R.drawable.ic_mod_more_green
        )

        val iconBoxes = listOf(
            dialogView.findViewById<FrameLayout>(R.id.iconOpt1),
            dialogView.findViewById<FrameLayout>(R.id.iconOpt2),
            dialogView.findViewById<FrameLayout>(R.id.iconOpt3),
            dialogView.findViewById<FrameLayout>(R.id.iconOpt4),
            dialogView.findViewById<FrameLayout>(R.id.iconOpt5),
            dialogView.findViewById<FrameLayout>(R.id.iconOpt6)
        )

        fun bindIcons() {
            val resList = if (isModalIncome) iconsPemasukan else iconsPengeluaran
            for (i in iconBoxes.indices) {
                val box = iconBoxes[i]
                if (i >= resList.size) {
                    box?.visibility = View.GONE
                } else {
                    box?.visibility = View.VISIBLE
                    val res = resList[i]
                    val iv = box?.getChildAt(0) as? ImageView
                    iv?.setImageResource(res)
                    box?.setOnClickListener {
                        selectedIconRes = res
                        iconBoxes.forEach { it?.backgroundTintList = null }
                        box.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.monetra_yellow_light))
                        updatePreview()
                    }
                }
            }
        }

        fun updateModalTabs() {
            if (isModalIncome) {
                btnPemasukan.setBackgroundResource(R.drawable.bg_brutal_button_red)
                btnPemasukan.setTextColor(ContextCompat.getColor(this, R.color.monetra_white))
                btnPengeluaran.setBackgroundResource(R.drawable.bg_brutal_button_white)
                btnPengeluaran.setTextColor(ContextCompat.getColor(this, R.color.monetra_black))
            } else {
                btnPengeluaran.setBackgroundResource(R.drawable.bg_brutal_button_red)
                btnPengeluaran.setTextColor(ContextCompat.getColor(this, R.color.monetra_white))
                btnPemasukan.setBackgroundResource(R.drawable.bg_brutal_button_white)
                btnPemasukan.setTextColor(ContextCompat.getColor(this, R.color.monetra_black))
            }
            bindIcons()
            updatePreview()
        }
        updateModalTabs()

        btnPengeluaran.setOnClickListener { isModalIncome = false; updateModalTabs() }
        btnPemasukan.setOnClickListener { isModalIncome = true; updateModalTabs() }

        etName.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { updatePreview() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        val colors = listOf(
            Triple(dialogView.findViewById<View>(R.id.colorOptGreen), R.color.monetra_green, "Tab Hijau"),
            Triple(dialogView.findViewById<View>(R.id.colorOptRed), R.color.monetra_red, "Tab Merah"),
            Triple(dialogView.findViewById<View>(R.id.colorOptPurple), R.color.monetra_purple, "Tab Ungu"),
            Triple(dialogView.findViewById<View>(R.id.colorOptYellow), R.color.monetra_yellow, "Tab Kuning")
        )
        for ((v, colorRes, name) in colors) {
            v?.setOnClickListener {
                selectedColorRes = colorRes
                colorNameStr = name
                updatePreview()
            }
        }

        dialogView.findViewById<ImageView>(R.id.btnCloseDialog).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<TextView>(R.id.btnCancelModal).setOnClickListener { dialog.dismiss() }

        dialogView.findViewById<TextView>(R.id.btnSaveModal).setOnClickListener {
            val name = etName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "Nama kategori tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (categories.any { it.name.equals(name, ignoreCase = true) }) {
                Toast.makeText(this, "Kategori '$name' sudah ada", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val newCat = CategoryModel(
                name = name,
                txCount = 0,
                iconRes = selectedIconRes,
                accentColorRes = selectedColorRes,
                isCustom = true,
                isIncome = isModalIncome
            )
            categories.add(newCat)
            saveCustomCategories()
            showingIncome = isModalIncome
            updateList()
            Toast.makeText(this, "Kategori '$name' berhasil ditambahkan", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showDeleteCategoryDialog(cat: CategoryModel) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_delete_category, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<TextView>(R.id.tvDelCatName).text = "Hapus '${cat.name}' dari daftar?"
        dialogView.findViewById<TextView>(R.id.btnCancelDeleteCat).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<TextView>(R.id.btnConfirmDeleteCat).setOnClickListener {
            categories.remove(cat)
            saveCustomCategories()
            updateList()
            Toast.makeText(this, "Kategori '${cat.name}' dihapus", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showCategoryDetailDialog(cat: CategoryModel) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_category_detail, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<TextView>(R.id.tvDetailTitle).text = cat.name
        val tvCount = dialogView.findViewById<TextView>(R.id.tvDetailCount)
        val rvTx = dialogView.findViewById<RecyclerView>(R.id.rvCategoryTransactions)
        rvTx.layoutManager = LinearLayoutManager(this)

        fun refreshDetail() {
            repository.loadByCategory(cat.name) { transactions ->
                tvCount.text = "${transactions.size} transaksi tercatat"
                cat.txCount = transactions.size
                updateList()
                rvTx.adapter = CategoryTransactionAdapter(
                    transactions.map { tx ->
                        CategoryTransaction(
                            id = tx.id,
                            title = tx.description,
                            meta = "${tx.category} • ${FormatUtils.relativeDate(tx.dateMillis)}",
                            amount = FormatUtils.signedRupiah(tx.amount, tx.type == TransactionEntity.TYPE_INCOME),
                            isIncome = tx.type == TransactionEntity.TYPE_INCOME,
                            iconRes = cat.iconRes
                        )
                    }
                ) { tx ->
                    showDeleteTransactionDialog(tx) { refreshDetail() }
                }
            }
        }
        refreshDetail()

        dialogView.findViewById<TextView>(R.id.btnAddTxInFolder).setOnClickListener {
            showAddTransactionDialog(cat) {
                refreshDetail()
            }
        }

        dialogView.findViewById<ImageView>(R.id.btnCloseDetail).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<TextView>(R.id.btnCloseDetailBottom).setOnClickListener { dialog.dismiss() }

        dialog.show()
    }

    private fun showAddTransactionDialog(cat: CategoryModel, onAdded: () -> Unit) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_transaction, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val tvAddTxTitle = dialogView.findViewById<TextView>(R.id.tvAddTxTitle)
        tvAddTxTitle.text = if (cat.isIncome) "Tambah Pemasukan" else "Tambah Transaksi"

        val etTitle = dialogView.findViewById<EditText>(R.id.etTxTitle)
        val etAmount = dialogView.findViewById<EditText>(R.id.etTxAmount)

        dialogView.findViewById<ImageView>(R.id.btnCloseAddTx).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<TextView>(R.id.btnCancelAddTx).setOnClickListener { dialog.dismiss() }

        dialogView.findViewById<TextView>(R.id.btnSaveAddTx).setOnClickListener {
            val title = etTitle.text.toString().trim()
            val amountStr = etAmount.text.toString().trim()

            if (title.isEmpty() || amountStr.isEmpty()) {
                Toast.makeText(this, "Mohon isi nama dan nominal transaksi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val rawAmount = amountStr.toLongOrNull() ?: 0L
            val newTx = TransactionEntity(
                type = if (cat.isIncome) TransactionEntity.TYPE_INCOME else TransactionEntity.TYPE_EXPENSE,
                amount = rawAmount,
                category = cat.name,
                description = title,
                dateMillis = System.currentTimeMillis(),
                source = "manual"
            )

            repository.insert(newTx) {
                onAdded()
                Toast.makeText(this, "Transaksi '$title' ditambahkan", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun showDeleteTransactionDialog(tx: CategoryTransaction, onDeleted: () -> Unit) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_delete_transaction, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<TextView>(R.id.tvDelTxTitle).text = tx.title
        val tvAmt = dialogView.findViewById<TextView>(R.id.tvDelTxAmount)
        tvAmt.text = tx.amount
        tvAmt.setTextColor(ContextCompat.getColor(this, if (tx.isIncome) R.color.monetra_green else R.color.monetra_red))

        dialogView.findViewById<TextView>(R.id.btnCancelDeleteTx).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<TextView>(R.id.btnConfirmDeleteTx).setOnClickListener {
            repository.deleteById(tx.id) {
                onDeleted()
                Toast.makeText(this, "Transaksi '${tx.title}' berhasil dihapus", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }

        dialog.show()
    }
}

private fun TransactionEntity.toCategoryTransaction() = CategoryTransaction(
    id = id,
    title = description,
    meta = "$category • ${FormatUtils.relativeDate(dateMillis)}",
    amount = FormatUtils.signedRupiah(amount, type == TransactionEntity.TYPE_INCOME),
    isIncome = type == TransactionEntity.TYPE_INCOME,
    iconRes = CategoryCatalog.iconFor(category)
)

class CategoryAdapter(
    private val items: List<CategoryModel>,
    private val onItemClick: (CategoryModel) -> Unit,
    private val onDeleteClick: (CategoryModel) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val folderTabColor: View = view.findViewById(R.id.folderTabColor)
        val catIconBox: FrameLayout = view.findViewById(R.id.catIconBox)
        val ivCatIcon: ImageView = view.findViewById(R.id.ivCatIcon)
        val tvBadgeBawaan: View = view.findViewById(R.id.tvBadgeBawaan)
        val customActions: View = view.findViewById(R.id.customActions)
        val btnDeleteCat: ImageView = view.findViewById(R.id.btnDeleteCat)
        val tvCatName: TextView = view.findViewById(R.id.tvCatName)
        val tvBadgeKustom: TextView = view.findViewById(R.id.tvBadgeKustom)
        val tvTxCount: TextView = view.findViewById(R.id.tvTxCount)
        val dotAccent: View = view.findViewById(R.id.dotAccent)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_category_card, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context
        val colorInt = ContextCompat.getColor(context, item.accentColorRes)

        holder.folderTabColor.backgroundTintList = ColorStateList.valueOf(colorInt)
        holder.dotAccent.backgroundTintList = ColorStateList.valueOf(colorInt)
        holder.catIconBox.setBackgroundResource(if (item.isIncome) R.drawable.bg_icon_soft_green else R.drawable.bg_icon_soft_purple)
        holder.ivCatIcon.setImageResource(item.iconRes)
        holder.ivCatIcon.imageTintList = null
        holder.tvCatName.text = item.name
        holder.tvTxCount.text = "${item.txCount} transaksi"

        if (item.isCustom) {
            holder.tvBadgeBawaan.visibility = View.GONE
            holder.customActions.visibility = View.VISIBLE
            holder.tvBadgeKustom.visibility = View.VISIBLE
        } else {
            holder.tvBadgeBawaan.visibility = View.VISIBLE
            holder.customActions.visibility = View.GONE
            holder.tvBadgeKustom.visibility = View.GONE
        }

        holder.btnDeleteCat.setOnClickListener { onDeleteClick(item) }
        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount() = items.size
}

class CategoryTransactionAdapter(
    private val items: List<CategoryTransaction>,
    private val onItemClick: (CategoryTransaction) -> Unit
) : RecyclerView.Adapter<CategoryTransactionAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val iconContainer: FrameLayout = view.findViewById(R.id.iconContainer)
        val ivCategoryIcon: ImageView = view.findViewById(R.id.ivCategoryIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvTransactionTitle)
        val tvMeta: TextView = view.findViewById(R.id.tvTransactionMeta)
        val tvAmount: TextView = view.findViewById(R.id.tvTransactionAmount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context
        holder.iconContainer.backgroundTintList = null
        holder.iconContainer.setBackgroundResource(if (item.isIncome) R.drawable.bg_icon_soft_green else R.drawable.bg_icon_soft_purple)
        holder.ivCategoryIcon.setImageResource(item.iconRes)
        holder.ivCategoryIcon.imageTintList = null

        holder.tvTitle.text = item.title
        holder.tvMeta.text = item.meta
        holder.tvAmount.text = item.amount
        holder.tvAmount.setTextColor(ContextCompat.getColor(context, if (item.isIncome) R.color.monetra_green else R.color.monetra_red))
        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount() = items.size
}
