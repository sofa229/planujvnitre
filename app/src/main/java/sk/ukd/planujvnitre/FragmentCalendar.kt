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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FragmentCalendar : Fragment() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val upcomingList = mutableListOf<Activity>()
    private val pastList = mutableListOf<Activity>()
    private lateinit var upcomingAdapter: CalendarAdapter
    private lateinit var pastAdapter: CalendarAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_calendar, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvEmpty = view.findViewById<TextView>(R.id.tvNoReservations)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewCalendar)
        val tvPastTitle = view.findViewById<TextView>(R.id.tvPastTitle)
        val recyclerViewPast = view.findViewById<RecyclerView>(R.id.recyclerViewPast)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        upcomingAdapter = CalendarAdapter(upcomingList) { loadReservations(tvEmpty, recyclerView, tvPastTitle, recyclerViewPast) }
        recyclerView.adapter = upcomingAdapter

        recyclerViewPast.layoutManager = LinearLayoutManager(requireContext())
        pastAdapter = CalendarAdapter(pastList) { loadReservations(tvEmpty, recyclerView, tvPastTitle, recyclerViewPast) }
        recyclerViewPast.adapter = pastAdapter

        loadReservations(tvEmpty, recyclerView, tvPastTitle, recyclerViewPast)
    }

    private fun loadReservations(
        tvEmpty: TextView,
        recyclerView: RecyclerView,
        tvPastTitle: TextView,
        recyclerViewPast: RecyclerView
    ) {
        val uid = auth.currentUser?.uid ?: return
        val dateFormat = SimpleDateFormat("d.M.yyyy HH:mm", Locale.getDefault())
        val now = Date()

        db.collection("users").document(uid)
            .collection("reservations")
            .get()
            .addOnSuccessListener { documents ->
                upcomingList.clear()
                pastList.clear()

                for (document in documents) {
                    val activity = document.toObject(Activity::class.java)
                    activity.id = document.id
                    activity.capacity = when (val cap = document.get("capacity")) {
                        is Long -> cap.toInt()
                        is Int -> cap
                        is String -> cap.toIntOrNull() ?: 0
                        else -> 0
                    }
                    activity.registeredCount = when (val count = document.get("registeredCount")) {
                        is Long -> count.toInt()
                        is Int -> count
                        is String -> count.toIntOrNull() ?: 0
                        else -> 0
                    }

                    try {
                        val dateTo = dateFormat.parse(activity.dateTo)
                        if (dateTo != null && dateTo.after(now)) {
                            upcomingList.add(activity)
                        } else {
                            pastList.add(activity)
                        }
                    } catch (e: Exception) {
                        upcomingList.add(activity)
                        Log.e("CALENDAR", "Chyba dátumu: ${e.message}")
                    }
                }

                val comparator = Comparator<Activity> { a, b ->
                    try {
                        val dateA = dateFormat.parse(a.dateFrom)
                        val dateB = dateFormat.parse(b.dateFrom)
                        dateA?.compareTo(dateB) ?: 0
                    } catch (e: Exception) { 0 }
                }
                upcomingList.sortWith(comparator)
                pastList.sortWith(comparator.reversed())

                if (upcomingList.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                }

                if (pastList.isEmpty()) {
                    tvPastTitle.visibility = View.GONE
                    recyclerViewPast.visibility = View.GONE
                } else {
                    tvPastTitle.visibility = View.VISIBLE
                    recyclerViewPast.visibility = View.VISIBLE
                }

                upcomingAdapter.notifyDataSetChanged()
                pastAdapter.notifyDataSetChanged()

                Log.d("CALENDAR", "Nadchádzajúce: ${upcomingList.size}, Minulé: ${pastList.size}")
            }
            .addOnFailureListener { e ->
                Log.e("CALENDAR", "Chyba: ${e.message}")
            }
    }
}