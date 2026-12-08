package app.project.monetra

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

data class TransactionItem(
    val title: String,
    val meta: String,
    val amount: String,
    val isIncome: Boolean,
    val iconBgColorRes: Int,
    val iconRes: Int
)

class TransactionAdapter(private val items: List<TransactionItem>) :
    RecyclerView.Adapter<TransactionAdapter.ViewHolder>() {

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

        holder.tvTitle.text = item.title
        holder.tvMeta.text = item.meta
        holder.tvAmount.text = item.amount

        val amountColor =
            if (item.isIncome) R.color.monetra_green else R.color.monetra_red

        holder.tvAmount.setTextColor(
            ContextCompat.getColor(context, amountColor)
        )

        holder.iconContainer.backgroundTintList =
            ColorStateList.valueOf(
                ContextCompat.getColor(context, item.iconBgColorRes)
            )

        holder.ivCategoryIcon.setImageResource(item.iconRes)
        holder.ivCategoryIcon.imageTintList =
            ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.monetra_white)
            )
    }

    override fun getItemCount() = items.size
}
