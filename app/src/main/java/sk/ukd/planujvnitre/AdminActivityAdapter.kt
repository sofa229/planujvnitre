package sk.ukd.planujvnitre

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import sk.ukd.planujvnitre.models.Activity

class AdminActivityAdapter(
    private val activityList: List<Activity>,
    private val onEdit: (Activity) -> Unit,
    private val onDelete: (Activity) -> Unit,
    private val onDuplicate: (Activity) -> Unit
) : RecyclerView.Adapter<AdminActivityAdapter.AdminViewHolder>() {

    class AdminViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tvAdminName)
        val tvDate: TextView = itemView.findViewById(R.id.tvAdminDate)
        val tvCategory: TextView = itemView.findViewById(R.id.tvAdminCategory)
        val btnEdit: Button = itemView.findViewById(R.id.btnEdit)
        val btnDelete: Button = itemView.findViewById(R.id.btnDelete)
        val btnDuplicate: Button = itemView.findViewById(R.id.btnDuplicate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AdminViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_activity, parent, false)
        return AdminViewHolder(view)
    }

    override fun onBindViewHolder(holder: AdminViewHolder, position: Int) {
        val activity = activityList[position]

        holder.tvName.text = activity.name
        holder.tvCategory.text = "${activity.category} - ${activity.subcategory}"
        holder.tvDate.text = if (activity.dateFrom.isNotEmpty()) {
            activity.dateFrom
        } else activity.date

        holder.btnEdit.setOnClickListener { onEdit(activity) }
        holder.btnDelete.setOnClickListener { onDelete(activity) }
        holder.btnDuplicate.setOnClickListener { onDuplicate(activity) }
    }

    override fun getItemCount(): Int = activityList.size
}