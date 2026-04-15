package sk.ukd.planujvnitre

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import sk.ukd.planujvnitre.models.Activity

class ActivityAdapter(private val activityList: List<Activity>) :
    RecyclerView.Adapter<ActivityAdapter.ActivityViewHolder>() {

    class ActivityViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val nameText: TextView = itemView.findViewById(R.id.txtName)
        val subcategoryText: TextView = itemView.findViewById(R.id.txtSubcategory)
        val locationText: TextView = itemView.findViewById(R.id.txtLocation)
        val dateText: TextView = itemView.findViewById(R.id.txtDate)
        val imageActivity: ImageView = itemView.findViewById(R.id.imgActivity)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActivityViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_activity, parent, false)
        return ActivityViewHolder(view)
    }

    override fun onBindViewHolder(holder: ActivityViewHolder, position: Int) {
        val currentActivity = activityList[position]

        holder.nameText.text = currentActivity.name
        holder.subcategoryText.text = currentActivity.subcategory

        holder.locationText.text = if (currentActivity.location.isNotEmpty()) {
            currentActivity.location
        } else ""

        holder.dateText.text = if (currentActivity.dateFrom.isNotEmpty()) {
            val parts = currentActivity.dateFrom.split(" ")
            val date = if (parts.isNotEmpty()) parts[0] else ""
            val timeFrom = if (parts.size > 1) parts[1] else ""
            val partTo = currentActivity.dateTo.split(" ")
            val timeTo = if (partTo.size > 1) partTo[1] else ""
            if (timeTo.isNotEmpty()) "$date  $timeFrom - $timeTo"
            else "$date  $timeFrom"
        } else if (currentActivity.date.isNotEmpty()) {
            currentActivity.date
        } else ""

        Glide.with(holder.itemView.context)
            .load(currentActivity.Urlphoto)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(holder.imageActivity)

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, ActivityDetailActivity::class.java)
            intent.putExtra("EXTRA_ACTIVITY", currentActivity)
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = activityList.size
}