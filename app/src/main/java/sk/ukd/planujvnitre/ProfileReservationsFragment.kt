package sk.ukd.planujvnitre

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import sk.ukd.planujvnitre.models.Activity

class ProfileReservationsFragment : Fragment() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val reservationsList = mutableListOf<Activity>()
    private lateinit var adapter: ActivityAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile_reservations, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvNoReservations = view.findViewById<TextView>(R.id.tvNoReservations)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewReservations)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = ActivityAdapter(reservationsList)
        recyclerView.adapter = adapter

        val uid = auth.currentUser?.uid ?: return

        db.collection("users").document(uid)
            .collection("reservations")
            .get()
            .addOnSuccessListener { documents ->
                reservationsList.clear()
                if (documents.isEmpty) {
                    tvNoReservations.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                } else {
                    tvNoReservations.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    for (document in documents) {
                        val activity = document.toObject(Activity::class.java)
                        activity.id = document.id
                        reservationsList.add(activity)
                    }
                    adapter.notifyDataSetChanged()
                }
                Log.d("RESERVATIONS", "Načítaných rezervácií: ${reservationsList.size}")
            }
            .addOnFailureListener { e ->
                Log.e("RESERVATIONS", "Chyba: ${e.message}")
            }
    }
}