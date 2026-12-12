package app.project.monetra

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import app.project.monetra.data.NotificationEntity
import app.project.monetra.data.TransactionEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationAdapter(
    private var notifications: List<NotificationEntity>
) : RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    class NotificationViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tvDescription: TextView =
            itemView.findViewById(R.id.tvNotificationDescription)

        val tvCategory: TextView =
            itemView.findViewById(R.id.tvNotificationCategory)

        val tvDate: TextView =
            itemView.findViewById(R.id.tvNotificationDate)

        val tvAmount: TextView =
            itemView.findViewById(R.id.tvNotificationAmount)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)

        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: NotificationViewHolder,
        position: Int
    ) {
        val notification = notifications[position]

        holder.tvDescription.text =
            notification.description.ifBlank { notification.message }

        holder.tvCategory.text =
            notification.category.ifBlank { "Transaksi" }

        val dateToShow = if (notification.dateMillis > 0) {
            notification.dateMillis
        } else {
            notification.createdAt
        }

        val dateFormat = SimpleDateFormat(
            "dd MMM yyyy",
            Locale("id", "ID")
        )

        holder.tvDate.text =
            dateFormat.format(Date(dateToShow))

        if (notification.amount > 0) {
            val formatter = NumberFormat.getCurrencyInstance(
                Locale("id", "ID")
            ).apply {
                maximumFractionDigits = 0
                minimumFractionDigits = 0
            }

            val isIncome =
                notification.type == TransactionEntity.TYPE_INCOME

            val sign = if (isIncome) "+" else "-"
            holder.tvAmount.text =
                sign + formatter.format(notification.amount)

            holder.tvAmount.setTextColor(
                if (isIncome) {
                    Color.parseColor("#22C55E")
                } else {
                    Color.parseColor("#F87171")
                }
            )
        } else {
            // Notifikasi lama belum memiliki data nominal.
            holder.tvAmount.text = "—"
            holder.tvAmount.setTextColor(Color.DKGRAY)
        }
    }

    override fun getItemCount(): Int = notifications.size

    fun updateData(newNotifications: List<NotificationEntity>) {
        notifications = newNotifications
        notifyDataSetChanged()
    }
}