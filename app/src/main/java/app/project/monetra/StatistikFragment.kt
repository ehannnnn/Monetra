
package app.project.monetra

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import app.project.monetra.data.CategoryCatalog
import app.project.monetra.data.FormatUtils
import app.project.monetra.data.NotificationRepository
import app.project.monetra.data.TransactionEntity
import app.project.monetra.data.TransactionRepository
import java.util.Calendar
import androidx.core.content.res.ResourcesCompat
import java.text.SimpleDateFormat
import java.util.Locale

class StatistikFragment : Fragment(R.layout.fragment_statistik) {

    private lateinit var repository: TransactionRepository
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var notificationDot: View

    private lateinit var tvStatIncome: TextView
    private lateinit var tvStatExpense: TextView
    private lateinit var tvStatNet: TextView
    private lateinit var tvStatSurplusBadge: TextView
    private lateinit var tvCategoryCountStat: TextView
    private lateinit var tvTotalKeluarStat: TextView
    private lateinit var layoutCategoryBreakdown: LinearLayout
    private lateinit var tvHighestPercentageBadge: TextView
    private lateinit var highestIvIcon: ImageView
    private lateinit var tvHighestCatName: TextView
    private lateinit var tvHighestCatMeta: TextView
    private lateinit var tvHighestCatAmount: TextView
    private lateinit var tvHighestCatSubAmount: TextView
    private lateinit var tvHighestInsight: TextView

    private lateinit var donutChartView: DonutChartView
    private lateinit var weeklyBarChartView: WeeklyBarChartView

    private lateinit var btnTabWeekly: TextView
    private lateinit var btnTabMonthly: TextView

    private var isMonthly = true
    private var allTransactions: List<TransactionEntity> = emptyList()

    private var rootView: View? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ViewCompat.setOnApplyWindowInsetsListener(view.findViewById(R.id.headerStat)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val originalTop = (v.tag as? Int) ?: v.paddingTop
            v.tag = originalTop
            v.setPadding(v.paddingLeft, originalTop + systemBars.top, v.paddingRight, v.paddingBottom)
            insets
        }

        rootView = view
        repository = TransactionRepository(requireContext())
        notificationRepository = NotificationRepository(requireContext())

        bindViews(view)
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

        setupTabs()

        view.findViewById<View>(R.id.btnOpenRiwayatFromStat)
            .setOnClickListener {
                startActivity(
                    Intent(requireContext(), RiwayatActivity::class.java)
                )
            }
    }

    private fun bindViews(view: View) {
        tvStatIncome = view.findViewById(R.id.tvStatIncome)
        tvStatExpense = view.findViewById(R.id.tvStatExpense)
        tvStatNet = view.findViewById(R.id.tvStatNet)
        tvStatSurplusBadge = view.findViewById(R.id.tvStatSurplusBadge)
        tvCategoryCountStat = view.findViewById(R.id.tvCategoryCountStat)
        tvTotalKeluarStat = view.findViewById(R.id.tvTotalKeluarStat)
        layoutCategoryBreakdown =
            view.findViewById(R.id.layoutCategoryBreakdown)

        tvHighestPercentageBadge =
            view.findViewById(R.id.tvHighestPercentageBadge)
        highestIvIcon = view.findViewById(R.id.highestIvIcon)
        tvHighestCatName = view.findViewById(R.id.tvHighestCatName)
        tvHighestCatMeta = view.findViewById(R.id.tvHighestCatMeta)
        tvHighestCatAmount = view.findViewById(R.id.tvHighestCatAmount)
        tvHighestCatSubAmount =
            view.findViewById(R.id.tvHighestCatSubAmount)
        tvHighestInsight = view.findViewById(R.id.tvHighestInsight)

        donutChartView = view.findViewById(R.id.donutChartView)
        weeklyBarChartView = view.findViewById(R.id.weeklyBarChartView)

        btnTabWeekly = view.findViewById(R.id.btnTabWeekly)
        btnTabMonthly = view.findViewById(R.id.btnTabMonthly)

        // Font Statistik
        tvStatIncome.typeface = ResourcesCompat.getFont(
            requireContext(), R.font.space_grotesk_semibold
        )
        tvStatExpense.typeface = ResourcesCompat.getFont(
            requireContext(), R.font.space_grotesk_semibold
        )
        tvStatNet.typeface = ResourcesCompat.getFont(
            requireContext(), R.font.space_grotesk_bold
        )
        tvTotalKeluarStat.typeface = ResourcesCompat.getFont(
            requireContext(), R.font.space_grotesk_bold
        )
        tvHighestCatName.typeface = ResourcesCompat.getFont(
            requireContext(), R.font.space_grotesk_semibold
        )
        tvHighestCatAmount.typeface = ResourcesCompat.getFont(
            requireContext(), R.font.space_grotesk_bold
        )

        view.findViewById<TextView>(R.id.tvMonthPicker).text =
            SimpleDateFormat("MMM yyyy", Locale("id", "ID"))
                .format(System.currentTimeMillis())
    }

    private fun setupTabs() {
        btnTabMonthly.setOnClickListener {
            isMonthly = true
            updateTabAppearance()
            renderData()
        }

        btnTabWeekly.setOnClickListener {
            isMonthly = false
            updateTabAppearance()
            renderData()
        }

        updateTabAppearance()
    }

    private fun updateTabAppearance() {
        val context = requireContext()

        if (isMonthly) {
            btnTabMonthly.setBackgroundResource(
                R.drawable.bg_brutal_button_purple
            )
            btnTabMonthly.setTextColor(
                ContextCompat.getColor(context, R.color.monetra_white)
            )

            btnTabWeekly.background = null
            btnTabWeekly.setTextColor(
                ContextCompat.getColor(context, R.color.monetra_black)
            )
        } else {
            btnTabWeekly.setBackgroundResource(
                R.drawable.bg_brutal_button_purple
            )
            btnTabWeekly.setTextColor(
                ContextCompat.getColor(context, R.color.monetra_white)
            )

            btnTabMonthly.background = null
            btnTabMonthly.setTextColor(
                ContextCompat.getColor(context, R.color.monetra_black)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        loadTransactions()
        updateNotificationDot()
    }

    private fun updateNotificationDot() {
        notificationRepository.loadUnreadCount { count ->
            if (!isAdded || rootView == null) return@loadUnreadCount

            notificationDot.visibility =
                if (count > 0) View.VISIBLE else View.GONE
        }
    }

    private fun loadTransactions() {
        repository.loadAll { transactions ->
            if (!isAdded || rootView == null) return@loadAll

            allTransactions = transactions
            renderData()
        }
    }

    private fun renderData() {
        if (rootView == null || !isAdded) return

        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()

        val filtered = allTransactions.filter { tx ->
            calendar.timeInMillis = tx.dateMillis

            val txYear = calendar.get(Calendar.YEAR)
            val txMonth = calendar.get(Calendar.MONTH)
            val nowCal = Calendar.getInstance()

            if (isMonthly) {
                txYear == nowCal.get(Calendar.YEAR) &&
                        txMonth == nowCal.get(Calendar.MONTH)
            } else {
                tx.dateMillis <= now &&
                        (now - tx.dateMillis) <= (7L * 24 * 60 * 60 * 1000)
            }
        }

        val income = filtered
            .filter { it.type == TransactionEntity.TYPE_INCOME }
            .sumOf { it.amount }

        val expense = filtered
            .filter { it.type == TransactionEntity.TYPE_EXPENSE }
            .sumOf { it.amount }

        val net = income - expense

        tvStatIncome.text = FormatUtils.rupiah(income)
        tvStatExpense.text = FormatUtils.rupiah(expense)
        tvStatNet.text = FormatUtils.rupiah(net)

        if (net >= 0) {
            tvStatSurplusBadge.text = "Surplus"
            tvStatSurplusBadge.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.monetra_black
                )
            )
            tvStatSurplusBadge.setBackgroundResource(
                R.drawable.bg_pill_green
            )
        } else {
            tvStatSurplusBadge.text = "Defisit"
            tvStatSurplusBadge.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.monetra_black
                )
            )
            tvStatSurplusBadge.setBackgroundResource(
                R.drawable.bg_card_expense
            )
        }

        // Pengeluaran per kategori dan Donut Chart
        val expenseTxs = filtered.filter {
            it.type == TransactionEntity.TYPE_EXPENSE
        }

        val categoryMap = expenseTxs.groupBy { it.category }

        val sortedCategories = categoryMap.entries.sortedByDescending { entry ->
            entry.value.sumOf { it.amount }
        }

        tvCategoryCountStat.text = "${categoryMap.size} Kategori"
        tvTotalKeluarStat.text = FormatUtils.rupiah(expense)

        val paletteColors = listOf(
            R.color.monetra_purple,
            R.color.monetra_green,
            R.color.monetra_yellow,
            R.color.monetra_red,
            R.color.monetra_blue,
            R.color.monetra_pink
        )

        val slices = mutableListOf<PieSlice>()

        for ((idx, entry) in sortedCategories.withIndex()) {
            val catSum = entry.value.sumOf { it.amount }
            val colorRes = paletteColors[idx % paletteColors.size]

            slices.add(
                PieSlice(entry.key, catSum, colorRes)
            )
        }

        donutChartView.setData(slices)

        layoutCategoryBreakdown.removeAllViews()

        if (sortedCategories.isEmpty()) {
            val emptyTv = TextView(requireContext()).apply {
                text = "Belum ada pengeluaran pada periode ini."
                setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color.monetra_gray_text
                    )
                )
                textSize = 12f
                setPadding(0, 8, 0, 8)

                typeface = ResourcesCompat.getFont(
                    requireContext(), R.font.plus_jakarta_sans_regular
                )
            }

            layoutCategoryBreakdown.addView(emptyTv)

            tvHighestPercentageBadge.text = "0% porsi"
            tvHighestCatName.text = "Belum ada data"
            tvHighestCatMeta.text = "Total 0 transaksi"
            tvHighestCatAmount.text = "Rp0"
            tvHighestCatSubAmount.text =
                "dari ${FormatUtils.rupiah(expense)}"
            tvHighestInsight.text =
                "💡 Belum ada catatan pengeluaran untuk dianalisis."
        } else {
            val highest = sortedCategories.first()
            val highestCatName = highest.key
            val highestTxs = highest.value
            val highestSum = highestTxs.sumOf { it.amount }

            val percentage =
                if (expense > 0) highestSum * 100 / expense else 0

            tvHighestPercentageBadge.text = "$percentage% porsi"
            tvHighestCatName.text = highestCatName
            tvHighestCatMeta.text = "Total ${highestTxs.size} transaksi"
            tvHighestCatAmount.text = FormatUtils.rupiah(highestSum)
            tvHighestCatSubAmount.text =
                "dari ${FormatUtils.rupiah(expense)}"

            val highestIconBox = view?.findViewById<View>(R.id.highestIconBox)
            highestIconBox?.backgroundTintList = null
            highestIconBox?.setBackgroundResource(R.drawable.bg_icon_soft_purple)
            highestIvIcon.setImageResource(
                CategoryCatalog.iconFor(requireContext(), highestCatName)
            )
            highestIvIcon.imageTintList = null

            tvHighestInsight.text =
                " Paling banyak keluar untuk $highestCatName. Terus pantau pengeluaranmu!"

            for ((idx, entry) in sortedCategories.withIndex()) {
                val catName = entry.key
                val txs = entry.value
                val catSum = txs.sumOf { it.amount }

                val catPct =
                    if (expense > 0) catSum * 100 / expense else 0

                val colorRes = paletteColors[idx % paletteColors.size]

                val rowView = layoutInflater.inflate(
                    R.layout.item_category_stat_row,
                    layoutCategoryBreakdown,
                    false
                )

                val viewColor =
                    rowView.findViewById<View>(R.id.viewCategoryColor)

                val tvLabel =
                    rowView.findViewById<TextView>(R.id.tvCategoryStatLabel)

                val tvAmount =
                    rowView.findViewById<TextView>(R.id.tvCategoryStatAmount)

                viewColor.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), colorRes)
                )

                tvLabel.text = "$catName ($catPct%)"
                tvAmount.text = FormatUtils.rupiah(catSum)

                layoutCategoryBreakdown.addView(rowView)
            }
        }

        // Data Weekly Bar Chart
        val weeklyDataList = mutableListOf(
            WeeklyData("Mgg 1", 0L, 0L),
            WeeklyData("Mgg 2", 0L, 0L),
            WeeklyData("Mgg 3", 0L, 0L),
            WeeklyData("Mgg 4", 0L, 0L)
        )

        for (tx in filtered) {
            calendar.timeInMillis = tx.dateMillis

            val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)

            val weekIndex = when (dayOfMonth) {
                in 1..7 -> 0
                in 8..14 -> 1
                in 15..21 -> 2
                else -> 3
            }

            val current = weeklyDataList[weekIndex]

            if (tx.type == TransactionEntity.TYPE_INCOME) {
                weeklyDataList[weekIndex] = current.copy(
                    income = current.income + tx.amount
                )
            } else {
                weeklyDataList[weekIndex] = current.copy(
                    expense = current.expense + tx.amount
                )
            }
        }

        weeklyBarChartView.setData(weeklyDataList)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        rootView = null
    }
}
