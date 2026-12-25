
package app.project.monetra

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.project.monetra.data.AccountRepository
import app.project.monetra.data.CategoryCatalog
import app.project.monetra.data.FormatUtils
import app.project.monetra.data.NotificationRepository
import app.project.monetra.data.TransactionEntity
import app.project.monetra.data.TransactionRepository
import java.util.Calendar

class DashboardFragment : Fragment(R.layout.fragment_dashboard) {

    private lateinit var repository: TransactionRepository
    private lateinit var accountRepository: AccountRepository
    private lateinit var notificationRepository: NotificationRepository

    private lateinit var notificationDot: View

    private var rootView: View? = null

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

        repository = TransactionRepository(requireContext())
        accountRepository = AccountRepository(requireContext())
        notificationRepository = NotificationRepository(requireContext())

        notificationDot = view.findViewById(R.id.notificationDot)

        val rvTransactions =
            view.findViewById<RecyclerView>(R.id.rvRecentTransactions)

        rvTransactions.layoutManager = LinearLayoutManager(requireContext())

        // Navigasi ke ChatFragment
        view.findViewById<View>(R.id.fabCatat).setOnClickListener {
            findNavController().navigate(R.id.chatFragment)
        }

        // Navigasi ke RiwayatActivity (sementara)
        view.findViewById<View>(R.id.btnSeeAllTransactions).setOnClickListener {
            startActivity(Intent(requireContext(), RiwayatActivity::class.java))
        }

        view.findViewById<View>(R.id.btnNotification).setOnClickListener {
            NotificationDialog.show(
                requireContext(),
                notificationRepository
            ) {
                updateNotificationDot()
            }
        }

        // Navigasi ke CategoryActivity (sementara)
        view.findViewById<View>(R.id.btnAddCategoryHome).setOnClickListener {
            startActivity(Intent(requireContext(), CategoryActivity::class.java))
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
        val currentView = rootView ?: return

        accountRepository.getUser { user ->
            if (!isAdded || rootView == null) return@getUser

            user?.let {
                currentView.findViewById<TextView>(R.id.tvGreeting).text =
                    "Halo, ${it.name}"
            }

            repository.loadAll { transactions ->
                if (!isAdded || rootView == null) return@loadAll

                updateSummary(
                    currentView,
                    transactions,
                    user?.initialBalance ?: 0L
                )

                renderRecent(transactions.take(5))
                renderChart(transactions)
            }
        }
    }

    private fun updateSummary(
        view: View,
        transactions: List<TransactionEntity>,
        initialBalance: Long
    ) {
        val income = transactions
            .filter { it.type == TransactionEntity.TYPE_INCOME }
            .sumOf { it.amount }

        val expense = transactions
            .filter { it.type == TransactionEntity.TYPE_EXPENSE }
            .sumOf { it.amount }

        view.findViewById<TextView>(R.id.tvTotalBalance).text =
            FormatUtils.rupiah(initialBalance + income - expense)

        view.findViewById<TextView>(R.id.tvTotalIncome).text =
            FormatUtils.rupiah(income)

        view.findViewById<TextView>(R.id.tvTotalExpense).text =
            FormatUtils.rupiah(expense)
    }

    private fun renderRecent(transactions: List<TransactionEntity>) {
        val currentView = rootView ?: return

        val items = transactions.map { transaction ->
            val isIncome =
                transaction.type == TransactionEntity.TYPE_INCOME

            TransactionItem(
                title = transaction.description,
                meta = "${transaction.category} • ${
                    FormatUtils.relativeDate(transaction.dateMillis)
                }",
                amount = FormatUtils.signedRupiah(
                    transaction.amount,
                    isIncome
                ),
                isIncome = isIncome,
                iconBgColorRes = CategoryCatalog.colorFor(transaction.category),
                iconRes = CategoryCatalog.iconFor(requireContext(), transaction.category)
            )
        }

        currentView.findViewById<RecyclerView>(
            R.id.rvRecentTransactions
        ).adapter = TransactionAdapter(items)

        currentView.findViewById<TextView>(
            R.id.tvEmptyTransactions
        ).visibility = if (items.isEmpty()) {
            View.VISIBLE
        } else {
            View.GONE
        }
    }

    private fun renderChart(transactions: List<TransactionEntity>) {
        val calendar = Calendar.getInstance()
        val dailyMap = mutableMapOf<Int, Pair<Long, Long>>()

        for (i in 1..7) {
            dailyMap[i] = Pair(0L, 0L)
        }

        for (transaction in transactions) {
            calendar.timeInMillis = transaction.dateMillis

            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
            val index = if (dayOfWeek == Calendar.SUNDAY) {
                7
            } else {
                dayOfWeek - 1
            }

            val current = dailyMap[index] ?: Pair(0L, 0L)

            if (transaction.type == TransactionEntity.TYPE_INCOME) {
                dailyMap[index] = Pair(
                    current.first + transaction.amount,
                    current.second
                )
            } else {
                dailyMap[index] = Pair(
                    current.first,
                    current.second + transaction.amount
                )
            }
        }

        val labels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
        val dailyBars = mutableListOf<DailyBarData>()

        for (i in 1..7) {
            val pair = dailyMap[i] ?: Pair(0L, 0L)

            dailyBars.add(
                DailyBarData(
                    dayLabel = labels[i - 1],
                    income = pair.first,
                    expense = pair.second
                )
            )
        }

        rootView?.findViewById<DashboardBarChartView>(
            R.id.dashboardBarChartView
        )?.setData(dailyBars)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        rootView = null
    }
}
