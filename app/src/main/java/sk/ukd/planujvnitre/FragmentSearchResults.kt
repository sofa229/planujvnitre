package sk.ukd.planujvnitre

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import sk.ukd.planujvnitre.models.Activity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FragmentSearchResults : Fragment() {

    companion object {
        fun newInstance(date: String, category: String): FragmentSearchResults {
            val fragment = FragmentSearchResults()
            val args = Bundle()
            args.putString("date", date)
            args.putString("category", category)
            fragment.arguments = args
            return fragment
        }
    }

    private val db = FirebaseFirestore.getInstance()
    private val allActivities = mutableListOf<Activity>()
    private val activityList = mutableListOf<Activity>()
    private lateinit var adapter: ActivityAdapter
    private val dateFormat = SimpleDateFormat("d.M.yyyy HH:mm", Locale.getDefault())
    private val searchDateFormat = SimpleDateFormat("d.M.yyyy", Locale.getDefault())

    private var searchDate: String = ""
    private var searchCategory: String = "Všetky kategórie"
    private var searchQuery = ""

    private val selectedCategories = mutableSetOf<String>()
    private val selectedDates = mutableSetOf<String>()
    private val selectedPrices = mutableSetOf<String>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_search_results, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        searchDate = arguments?.getString("date") ?: ""
        searchCategory = arguments?.getString("category") ?: "Všetky kategórie"

        if (searchCategory != "Všetky kategórie") {
            selectedCategories.add(searchCategory)
        }

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewResults)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = ActivityAdapter(activityList)
        recyclerView.adapter = adapter

        val btnFilter = view.findViewById<TextView>(R.id.btnFilterResults)
        val btnBack = view.findViewById<TextView>(R.id.btnBack)

        view.findViewById<EditText>(R.id.editSearchResults).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s.toString().trim()
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnFilter.setOnClickListener { showFilterDialog(btnFilter) }
        btnBack.setOnClickListener { parentFragmentManager.popBackStack() }

        loadAllActivities()
    }

    private fun showFilterDialog(btnFilter: TextView) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_filter, null)

        val cbSport = dialogView.findViewById<CheckBox>(R.id.cbSport)
        val cbKreativna = dialogView.findViewById<CheckBox>(R.id.cbKreativna)
        val cbWellness = dialogView.findViewById<CheckBox>(R.id.cbWellness)
        val cbTanec = dialogView.findViewById<CheckBox>(R.id.cbTanec)
        val cbGastro = dialogView.findViewById<CheckBox>(R.id.cbGastro)
        val cbTyzdent = dialogView.findViewById<CheckBox>(R.id.cbTyzdent)
        val cbMesiac = dialogView.findViewById<CheckBox>(R.id.cbMesiac)
        val cbZadarmo = dialogView.findViewById<CheckBox>(R.id.cbZadarmo)
        val cbDo10 = dialogView.findViewById<CheckBox>(R.id.cbDo10)
        val cbDo20 = dialogView.findViewById<CheckBox>(R.id.cbDo20)

        cbSport.isChecked = "Sport" in selectedCategories
        cbKreativna.isChecked = "Kreatívna činnosť" in selectedCategories
        cbWellness.isChecked = "Wellness" in selectedCategories
        cbTanec.isChecked = "Tanec" in selectedCategories
        cbGastro.isChecked = "Gastro" in selectedCategories
        cbTyzdent.isChecked = "Tento týždeň" in selectedDates
        cbMesiac.isChecked = "Tento mesiac" in selectedDates
        cbZadarmo.isChecked = "Zadarmo" in selectedPrices
        cbDo10.isChecked = "Do 10€" in selectedPrices
        cbDo20.isChecked = "Do 20€" in selectedPrices

        AlertDialog.Builder(requireContext())
            .setTitle("Filtrovať aktivity")
            .setView(dialogView)
            .setPositiveButton("Použiť") { _, _ ->
                selectedCategories.clear()
                selectedDates.clear()
                selectedPrices.clear()

                if (cbSport.isChecked) selectedCategories.add("Sport")
                if (cbKreativna.isChecked) selectedCategories.add("Kreatívna činnosť")
                if (cbWellness.isChecked) selectedCategories.add("Wellness")
                if (cbTanec.isChecked) selectedCategories.add("Tanec")
                if (cbGastro.isChecked) selectedCategories.add("Gastro")
                if (cbTyzdent.isChecked) selectedDates.add("Tento týždeň")
                if (cbMesiac.isChecked) selectedDates.add("Tento mesiac")
                if (cbZadarmo.isChecked) selectedPrices.add("Zadarmo")
                if (cbDo10.isChecked) selectedPrices.add("Do 10€")
                if (cbDo20.isChecked) selectedPrices.add("Do 20€")

                applyFilters()
                val count = selectedCategories.size + selectedDates.size + selectedPrices.size
                btnFilter.text = if (count > 0) "Filtrovať ($count)" else "Filtrovať"
            }
            .setNeutralButton("Vymazať") { _, _ ->
                selectedCategories.clear()
                selectedDates.clear()
                selectedPrices.clear()
                if (searchCategory != "Všetky kategórie") selectedCategories.add(searchCategory)
                btnFilter.text = "Filtrovať"
                applyFilters()
            }
            .setNegativeButton("Zrušiť", null)
            .show()
    }

    private fun isZadarmo(price: String): Boolean {
        val p = price.replace("€", "").replace(",", ".").trim().lowercase()
        return p.isEmpty() || p == "zadarmo" || p == "0" || p.toDoubleOrNull() == 0.0
    }

    private fun applyFilters() {
        val now = Date()
        val calendar = Calendar.getInstance()

        activityList.clear()
        activityList.addAll(allActivities.filter { activity ->

            val dateSearchMatch = if (searchDate.isEmpty()) {
                true
            } else {
                try {
                    val activityDate = dateFormat.parse(activity.dateFrom)
                    val searchDateParsed = searchDateFormat.parse(searchDate)
                    if (activityDate != null && searchDateParsed != null) {
                        val actCal = Calendar.getInstance().apply { time = activityDate }
                        val srchCal = Calendar.getInstance().apply { time = searchDateParsed }
                        actCal.get(Calendar.DAY_OF_YEAR) == srchCal.get(Calendar.DAY_OF_YEAR) &&
                                actCal.get(Calendar.YEAR) == srchCal.get(Calendar.YEAR)
                    } else true
                } catch (e: Exception) { true }
            }

            val searchMatch = searchQuery.isEmpty() ||
                    activity.name.contains(searchQuery, ignoreCase = true) ||
                    activity.subcategory.contains(searchQuery, ignoreCase = true) ||
                    activity.category.contains(searchQuery, ignoreCase = true)

            val categoryMatch = selectedCategories.isEmpty() ||
                    selectedCategories.any {
                        activity.category.contains(it, ignoreCase = true) ||
                                activity.subcategory.contains(it, ignoreCase = true)
                    }

            val dateMatch = selectedDates.isEmpty() || selectedDates.any { date ->
                when (date) {
                    "Tento týždeň" -> {
                        try {
                            val dateFrom = dateFormat.parse(activity.dateFrom)
                            calendar.time = now
                            val weekEnd = calendar.apply { add(Calendar.DAY_OF_YEAR, 7) }.time
                            dateFrom != null && dateFrom.after(now) && dateFrom.before(weekEnd)
                        } catch (e: Exception) { false }
                    }
                    "Tento mesiac" -> {
                        try {
                            val dateFrom = dateFormat.parse(activity.dateFrom)
                            calendar.time = now
                            val monthEnd = calendar.apply { add(Calendar.MONTH, 1) }.time
                            dateFrom != null && dateFrom.after(now) && dateFrom.before(monthEnd)
                        } catch (e: Exception) { false }
                    }
                    else -> false
                }
            }

            val priceMatch = selectedPrices.isEmpty() || selectedPrices.any { price ->
                when (price) {
                    "Zadarmo" -> isZadarmo(activity.price)
                    "Do 10€" -> {
                        try {
                            val p = activity.price.replace("€", "").replace(",", ".").trim().toDouble()
                            p <= 10.0
                        } catch (e: Exception) { false }
                    }
                    "Do 20€" -> {
                        try {
                            val p = activity.price.replace("€", "").replace(",", ".").trim().toDouble()
                            p <= 20.0
                        } catch (e: Exception) { false }
                    }
                    else -> false
                }
            }

            dateSearchMatch && searchMatch && categoryMatch && dateMatch && priceMatch
        })

        adapter.notifyDataSetChanged()
    }

    private fun loadAllActivities() {
        db.collection("activities").get()
            .addOnSuccessListener { documents ->
                allActivities.clear()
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
                    allActivities.add(activity)
                }

                allActivities.sortWith(Comparator { a, b ->
                    try {
                        val dateA = if (a.dateFrom.isNotEmpty()) dateFormat.parse(a.dateFrom) else null
                        val dateB = if (b.dateFrom.isNotEmpty()) dateFormat.parse(b.dateFrom) else null
                        when {
                            dateA == null && dateB == null -> 0
                            dateA == null -> 1
                            dateB == null -> -1
                            else -> dateA.compareTo(dateB)
                        }
                    } catch (e: Exception) { 0 }
                })

                Log.d("SEARCH", "Načítaných aktivít: ${allActivities.size}")
                applyFilters()
            }
            .addOnFailureListener { e ->
                Log.e("SEARCH", "Chyba: ${e.message}")
            }
    }
}