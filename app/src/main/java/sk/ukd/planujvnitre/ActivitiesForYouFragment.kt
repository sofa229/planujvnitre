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
import com.google.ai.client.generativeai.GenerativeModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sk.ukd.planujvnitre.models.Activity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ActivitiesForYouFragment : Fragment() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val activityList = mutableListOf<Activity>()
    private lateinit var adapter: ActivityAdapter
    private val dateFormat = SimpleDateFormat("d.M.yyyy HH:mm", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_activities_for_you, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewForYou)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = ActivityAdapter(activityList)
        recyclerView.adapter = adapter

        val tvNoActivities = view.findViewById<TextView>(R.id.tvNoActivities)
        tvNoActivities.text = "Načítavam aktivity pre teba..."
        tvNoActivities.visibility = View.VISIBLE

        loadUserDataAndActivities(tvNoActivities)
    }

    private fun loadUserDataAndActivities(tvNoActivities: TextView) {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val interests = document.get("interests") as? List<*> ?: listOf<String>()
                val gender = document.getString("gender") ?: ""
                val age = document.getLong("age")?.toInt() ?: 0

                val cachedIds = document.get("aiRecommendations") as? List<*>

                if (!cachedIds.isNullOrEmpty()) {
                    Log.d("GEMINI", "Načítavam uložené odporúčania: $cachedIds")
                    loadActivitiesFromCache(cachedIds.map { it.toString() }, tvNoActivities)
                } else {
                    Log.d("GEMINI", "Volám AI...")
                    loadActivitiesAndAskAI(interests.map { it.toString() }, gender, age, tvNoActivities, uid)
                }
            }
            .addOnFailureListener { e ->
                Log.e("FORYOU", "Chyba načítania profilu: ${e.message}")
            }
    }

    private fun parseActivity(document: com.google.firebase.firestore.DocumentSnapshot): Activity {
        val activity = document.toObject(Activity::class.java)!!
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
        return activity
    }

    private fun loadActivitiesFromCache(cachedIds: List<String>, tvNoActivities: TextView) {
        val now = Date()

        db.collection("activities").get()
            .addOnSuccessListener { documents ->
                val allActivities = mutableListOf<Activity>()

                for (document in documents) {
                    val activity = parseActivity(document)
                    try {
                        if (activity.dateTo.isNotEmpty()) {
                            val dateTo = dateFormat.parse(activity.dateTo)
                            if (dateTo != null && dateTo.before(now)) continue
                        }
                    } catch (e: Exception) {
                        Log.e("FORYOU", "Chyba dátumu: ${e.message}")
                    }
                    allActivities.add(activity)
                }

                val sortedActivities = mutableListOf<Activity>()
                cachedIds.forEach { id ->
                    allActivities.find { it.id == id }?.let { sortedActivities.add(it) }
                }
                allActivities.forEach { activity ->
                    if (!sortedActivities.contains(activity)) sortedActivities.add(activity)
                }

                activityList.clear()
                activityList.addAll(sortedActivities)
                adapter.notifyDataSetChanged()

                if (activityList.isEmpty()) {
                    tvNoActivities.visibility = View.VISIBLE
                    tvNoActivities.text = "Žiadne aktivity pre teba"
                } else {
                    tvNoActivities.visibility = View.GONE
                }

                Log.d("GEMINI", "Načítaných z cache: ${activityList.size}")
            }
    }

    private fun loadActivitiesAndAskAI(
        interests: List<String>,
        gender: String,
        age: Int,
        tvNoActivities: TextView,
        uid: String
    ) {
        val now = Date()

        db.collection("activities").get()
            .addOnSuccessListener { documents ->
                val allActivities = mutableListOf<Activity>()

                for (document in documents) {
                    val activity = parseActivity(document)
                    try {
                        if (activity.dateTo.isNotEmpty()) {
                            val dateTo = dateFormat.parse(activity.dateTo)
                            if (dateTo != null && dateTo.before(now)) continue
                        }
                    } catch (e: Exception) {
                        Log.e("FORYOU", "Chyba dátumu: ${e.message}")
                    }
                    allActivities.add(activity)
                }

                askGeminiForRecommendations(allActivities, interests, gender, age, tvNoActivities, uid)
            }
            .addOnFailureListener { e ->
                Log.e("FORYOU", "Chyba: ${e.message}")
            }
    }

    private fun askGeminiForRecommendations(
        allActivities: List<Activity>,
        interests: List<String>,
        gender: String,
        age: Int,
        tvNoActivities: TextView,
        uid: String
    ) {
        val activitiesText = allActivities.joinToString("\n") { activity ->
            "ID: ${activity.id}, Názov: ${activity.name}, Kategória: ${activity.category}, Podkategória: ${activity.subcategory}"
        }

        val prompt = """
            Si asistent ktorý odporúča voľnočasové aktivity v meste Nitra.
            
            Profil používateľa:
            - Vek: $age rokov
            - Pohlavie: $gender
            - Záujmy: ${interests.joinToString(", ")}
            
            Dostupné aktivity:
            $activitiesText
            
            Vyber a zoraď aktivity ktoré sú najvhodnejšie pre tohto používateľa.
            Odpovedz LEN zoznamom ID aktivít oddelených čiarkou, nič iné.
            Príklad odpovede: id1,id2,id3
        """.trimIndent()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val model = GenerativeModel(
                    modelName = "gemini-2.0-flash",
                    apiKey = "AIzaSyA57ZMRwp-DCznYvsy1ilP3Ez8H5U4RL_4"
                )

                val response = model.generateContent(prompt)
                val responseText = response.text?.trim() ?: ""
                Log.d("GEMINI", "Odpoveď AI: $responseText")

                val recommendedIds = responseText.split(",").map { it.trim() }

                db.collection("users").document(uid)
                    .update("aiRecommendations", recommendedIds)
                    .addOnSuccessListener {
                        Log.d("GEMINI", "AI odporúčania uložené do Firebase")
                    }

                val sortedActivities = mutableListOf<Activity>()
                recommendedIds.forEach { id ->
                    allActivities.find { it.id == id }?.let { sortedActivities.add(it) }
                }
                allActivities.forEach { activity ->
                    if (!sortedActivities.contains(activity)) sortedActivities.add(activity)
                }

                withContext(Dispatchers.Main) {
                    activityList.clear()
                    activityList.addAll(sortedActivities)
                    adapter.notifyDataSetChanged()

                    if (activityList.isEmpty()) {
                        tvNoActivities.visibility = View.VISIBLE
                        tvNoActivities.text = "Žiadne aktivity pre teba"
                    } else {
                        tvNoActivities.visibility = View.GONE
                    }

                    Log.d("FORYOU", "AI odporúčaných aktivít: ${activityList.size}")
                }

            } catch (e: Exception) {
                Log.e("GEMINI", "Chyba AI: ${e.message}")

                val filtered = allActivities.filter { activity ->
                    val categoryLower = activity.category.lowercase()
                    val subcategoryLower = activity.subcategory.lowercase()
                    interests.any { interest ->
                        categoryLower.contains(interest.lowercase()) ||
                                subcategoryLower.contains(interest.lowercase())
                    }
                }

                withContext(Dispatchers.Main) {
                    activityList.clear()
                    activityList.addAll(if (filtered.isNotEmpty()) filtered else allActivities)
                    adapter.notifyDataSetChanged()
                    tvNoActivities.visibility = View.GONE
                    Log.d("FORYOU", "Fallback algoritmus: ${activityList.size} aktivít")
                }
            }
        }
    }
}