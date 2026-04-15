package sk.ukd.planujvnitre

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class AdminUserAdapter(
    private val userList: List<Map<String, Any>>
) : RecyclerView.Adapter<AdminUserAdapter.UserViewHolder>() {

    private val db = FirebaseFirestore.getInstance()
    private val expandedPositions = mutableSetOf<Int>()

    class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tvUserName)
        val tvEmail: TextView = itemView.findViewById(R.id.tvUserEmail)
        val tvPhone: TextView = itemView.findViewById(R.id.tvUserPhone)
        val tvAge: TextView = itemView.findViewById(R.id.tvUserAge)
        val tvReservations: TextView = itemView.findViewById(R.id.tvUserReservations)
        val tvReservationDetails: TextView = itemView.findViewById(R.id.tvReservationDetails)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_user, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = userList[position]
        val uid = user["uid"] as? String ?: ""

        holder.tvName.text = user["fullName"] as? String ?: "Neznámy"
        holder.tvEmail.text = "Email: ${user["email"] as? String ?: ""}"

        val phone = user["phone"] as? String
        if (!phone.isNullOrEmpty()) {
            holder.tvPhone.text = "Tel: $phone"
            holder.tvPhone.visibility = View.VISIBLE
        } else {
            holder.tvPhone.visibility = View.GONE
        }

        val birthDate = user["birthDate"] as? String
        val age = user["age"]
        if (!birthDate.isNullOrEmpty()) {
            holder.tvAge.text = "Narodený: $birthDate  |  Vek: $age rokov"
        } else if (age != null) {
            holder.tvAge.text = "Vek: $age rokov"
        }

        if (uid.isNotEmpty()) {
            db.collection("users").document(uid)
                .collection("reservations")
                .get()
                .addOnSuccessListener { docs ->
                    val count = docs.size()
                    holder.tvReservations.text = if (count > 0) {
                        "Rezervácie: $count — klikni pre detail"
                    } else {
                        "Bez rezervácií"
                    }

                    holder.itemView.setOnClickListener {
                        if (count > 0) {
                            if (expandedPositions.contains(position)) {
                                expandedPositions.remove(position)
                                holder.tvReservationDetails.visibility = View.GONE
                                holder.tvReservations.text = "Rezervácie: $count — klikni pre detail"
                            } else {
                                expandedPositions.add(position)
                                val sb = StringBuilder()
                                for (doc in docs) {
                                    val name = doc.getString("name") ?: ""
                                    val dateFrom = doc.getString("dateFrom") ?: ""
                                    val dateTo = doc.getString("dateTo") ?: ""
                                    val location = doc.getString("location") ?: ""
                                    val price = doc.getString("price") ?: ""
                                    val guestCount = doc.getLong("guestCount")?.toInt() ?: 1
                                    sb.append("• $name\n")
                                    sb.append("  Dátum: $dateFrom — $dateTo\n")
                                    sb.append("  Miesto: $location\n")
                                    sb.append("  Cena: $price  |  Osoby: $guestCount\n\n")
                                }
                                holder.tvReservationDetails.text = sb.toString().trimEnd()
                                holder.tvReservationDetails.visibility = View.VISIBLE
                                holder.tvReservations.text = "Rezervácie: $count — skryť"
                            }
                        }
                    }
                }
        }
    }

    override fun getItemCount(): Int = userList.size
}