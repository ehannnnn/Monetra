package app.project.monetra

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.project.monetra.data.NotificationRepository

class NotificationDialog {

    companion object {

        fun show(
            context: Context,
            repository: NotificationRepository,
            onRead: () -> Unit
        ) {
            val dialog = Dialog(context)
            dialog.setContentView(R.layout.dialog_notifications)
            dialog.setCancelable(true)

            val rvNotifications =
                dialog.findViewById<RecyclerView>(R.id.rvNotifications)

            val tvEmpty =
                dialog.findViewById<TextView>(R.id.tvEmptyNotifications)

            val btnClose =
                dialog.findViewById<TextView>(R.id.btnCloseNotifications)

            val adapter = NotificationAdapter(emptyList())

            rvNotifications.layoutManager =
                LinearLayoutManager(context)

            rvNotifications.adapter = adapter

            btnClose.setOnClickListener {
                dialog.dismiss()
            }

            dialog.window?.setBackgroundDrawable(
                ColorDrawable(Color.TRANSPARENT)
            )

            dialog.show()

            val width = (context.resources.displayMetrics.widthPixels * 0.90).toInt()
            val height = (520 * context.resources.displayMetrics.density).toInt()

            dialog.window?.setLayout(width, height)

            // Tandai seluruh notifikasi sebagai sudah dibaca.
            repository.markAllAsRead {
                onRead()

                // Ambil ulang data setelah status baca diperbarui.
                repository.loadAll { notifications ->

                    if (!dialog.isShowing) return@loadAll

                    adapter.updateData(notifications)

                    if (notifications.isEmpty()) {
                        rvNotifications.visibility = View.GONE
                        tvEmpty.visibility = View.VISIBLE
                    } else {
                        rvNotifications.visibility = View.VISIBLE
                        tvEmpty.visibility = View.GONE
                    }
                }
            }
        }
    }
}