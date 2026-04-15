package sk.ukd.planujvnitre

import android.app.AlertDialog
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import sk.ukd.planujvnitre.models.Activity

class CalendarAdapter(
    private val activityList: List<Activity>,
    private val onCancelled: () -> Unit
) : RecyclerView.Adapter<CalendarAdapter.CalendarViewHolder>() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    class CalendarViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvDate: TextView = itemView.findViewById(R.id.tvCalendarDate)
        val tvTime: TextView = itemView.findViewById(R.id.tvCalendarTime)
        val tvName: TextView = itemView.findViewById(R.id.tvCalendarName)
        val tvSubcategory: TextView = itemView.findViewById(R.id.tvCalendarSubcategory)
        val tvLocation: TextView = itemView.findViewById(R.id.tvCalendarLocation)
        val tvPrice: TextView = itemView.findViewById(R.id.tvCalendarPrice)
        val tvGuestCount: TextView = itemView.findViewById(R.id.tvCalendarGuestCount)
        val imgActivity: ImageView = itemView.findViewById(R.id.imgCalendarActivity)
        val btnCancel: Button = itemView.findViewById(R.id.btnCancelReservation)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CalendarViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar, parent, false)
        return CalendarViewHolder(view)
    }

    override fun onBindViewHolder(holder: CalendarViewHolder, position: Int) {
        val activity = activityList[position]

        val parts = activity.dateFrom.split(" ")
        val date = if (parts.isNotEmpty()) parts[0] else activity.dateFrom
        val timeFrom = if (parts.size > 1) parts[1] else ""
        val partTo = activity.dateTo.split(" ")
        val timeTo = if (partTo.size > 1) partTo[1] else ""

        holder.tvDate.text = date
        holder.tvTime.text = if (timeFrom.isNotEmpty() && timeTo.isNotEmpty()) {
            "$timeFrom - $timeTo"
        } else timeFrom
        holder.tvName.text = activity.name
        holder.tvSubcategory.text = activity.subcategory
        holder.tvLocation.text = activity.location

        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("users").document(uid)
                .collection("reservations")
                .document(activity.id)
                .get()
                .addOnSuccessListener { document ->
                    val guestCount = document.getLong("guestCount")?.toInt() ?: 1

                    val priceStr = activity.price
                    try {
                        val priceValue = priceStr.replace("€", "").replace(",", ".").trim().toDouble()
                        if (priceValue == 0.0 || priceStr.lowercase().contains("zadarmo") || priceStr.isEmpty()) {
                            holder.tvPrice.text = "Zadarmo"
                        } else if (guestCount > 1) {
                            val total = priceValue * guestCount
                            val totalFormatted = if (total == total.toLong().toDouble()) {
                                total.toLong().toString()
                            } else {
                                String.format("%.2f", total)
                            }
                            holder.tvPrice.text = "$priceStr / os.  |  Spolu: ${totalFormatted}€"
                        } else {
                            holder.tvPrice.text = priceStr
                        }
                    } catch (e: Exception) {
                        holder.tvPrice.text = priceStr
                    }

                    if (guestCount > 1) {
                        holder.tvGuestCount.text = "Počet osôb: $guestCount"
                        holder.tvGuestCount.visibility = View.VISIBLE
                    } else {
                        holder.tvGuestCount.visibility = View.GONE
                    }
                }
        } else {
            holder.tvPrice.text = activity.price
        }

        Glide.with(holder.itemView.context)
            .load(activity.Urlphoto)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(holder.imgActivity)

        holder.btnCancel.background = ContextCompat.getDrawable(
            holder.itemView.context,
            R.drawable.rounded_button
        )
        holder.btnCancel.backgroundTintList = null
        holder.btnCancel.setTextColor(android.graphics.Color.parseColor("#1A0033"))

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, ActivityDetailActivity::class.java)
            intent.putExtra("EXTRA_ACTIVITY", activity)
            holder.itemView.context.startActivity(intent)
        }

        holder.btnCancel.setOnClickListener {
            AlertDialog.Builder(holder.itemView.context)
                .setTitle("Zrušiť rezerváciu")
                .setMessage("Naozaj chcete zrušiť rezerváciu pre '${activity.name}'?")
                .setPositiveButton("Zrušiť rezerváciu") { _, _ ->
                    val uid2 = auth.currentUser?.uid ?: return@setPositiveButton
                    db.collection("users").document(uid2)
                        .collection("reservations")
                        .document(activity.id)
                        .delete()
                        .addOnSuccessListener {
                            onCancelled()
                        }
                }
                .setNegativeButton("Späť", null)
                .show()
        }
    }

    override fun getItemCount(): Int = activityList.size
}