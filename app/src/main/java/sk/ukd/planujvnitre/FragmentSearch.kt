package sk.ukd.planujvnitre

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import sk.ukd.planujvnitre.models.Activity
import java.util.Calendar

class FragmentSearch : Fragment() {

    private var selectedDate: String = ""
    private var selectedCategory: String = "Všetky kategórie"
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val forYouList = mutableListOf<Activity>()
    private lateinit var forYouAdapter: ActivityAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_search, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvSelectedDate = view.findViewById<TextView>(R.id.tvSelectedDate)
        val tvSelectedCategory = view.findViewById<TextView>(R.id.tvSelectedCategory)
        val btnSearch = view.findViewById<TextView>(R.id.btnSearch)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewForYouSearch)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        forYouAdapter = ActivityAdapter(forYouList)
        recyclerView.adapter = forYouAdapter

        tvSelectedDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            val datePicker = DatePickerDialog(requireContext(), { _, y, m, d ->
                selectedDate = "$d.${m + 1}.$y"
                tvSelectedDate.text = selectedDate
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))

            datePicker.setButton(DatePickerDialog.BUTTON_NEUTRAL, "Kedykoľvek") { _, _ ->
                selectedDate = ""
                tvSelectedDate.text = "Kedykoľvek"
            }
            datePicker.show()
        }

        tvSelectedCategory.setOnClickListener {
            val categories = arrayOf(
                "Všetky kategórie", "Sport", "Kreatívna činnosť",
                "Wellness", "Tanec", "Gastro"
            )
            val currentIndex = categories.indexOf(selectedCategory).takeIf { it >= 0 } ?: 0

            AlertDialog.Builder(requireContext())
                .setTitle("Vyber kategóriu")
                .setSingleChoiceItems(categories, currentIndex) { dialog, which ->
                    selectedCategory = categories[which]
                    tvSelectedCategory.text = selectedCategory
                    dialog.dismiss()
                }
                .setNegativeButton("Zrušiť", null)
                .show()
        }

        btnSearch.setOnClickListener {
            val fragment = FragmentSearchResults.newInstance(selectedDate, selectedCategory)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        loadForYouActivities()
    }

    private fun loadForYouActivities() {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val cachedIds = document.get("aiRecommendations") as? List<*>
                if (!cachedIds.isNullOrEmpty()) {
                    db.collection("activities").get()
                        .addOnSuccessListener { documents ->
                            val allActivities = mutableListOf<Activity>()
                            for (doc in documents) {
                                val activity = doc.toObject(Activity::class.java)
                                activity.id = doc.id
                                activity.capacity = when (val cap = doc.get("capacity")) {
                                    is Long -> cap.toInt()
                                    is Int -> cap
                                    is String -> cap.toIntOrNull() ?: 0
                                    else -> 0
                                }
                                activity.registeredCount = when (val count = doc.get("registeredCount")) {
                                    is Long -> count.toInt()
                                    is Int -> count
                                    is String -> count.toIntOrNull() ?: 0
                                    else -> 0
                                }
                                allActivities.add(activity)
                            }

                            val sorted = mutableListOf<Activity>()
                            cachedIds.forEach { id ->
                                allActivities.find { it.id == id.toString() }?.let { sorted.add(it) }
                            }

                            forYouList.clear()
                            forYouList.addAll(sorted)
                            forYouAdapter.notifyDataSetChanged()
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.e("SEARCH", "Chyba: ${e.message}")
            }
    }
}