package sk.ukd.planujvnitre

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.google.ai.client.generativeai.GenerativeModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import sk.ukd.planujvnitre.models.Activity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ResultsActivity : AppCompatActivity() {

    private var userName: String = ""
    private var userEmail: String = ""
    private var selectedInterests: ArrayList<String> = arrayListOf()

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val dateFormat = SimpleDateFormat("d.M.yyyy HH:mm", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        userName = intent.getStringExtra("USER_NAME") ?: "Cestovateľ"
        userEmail = intent.getStringExtra("USER_EMAIL") ?: ""
        selectedInterests = intent.getStringArrayListExtra("SELECTED_INTERESTS") ?: arrayListOf()

        if (userEmail.isNotEmpty()) {
            sendEmailViaEmailJS()
        }

        loadActivitiesAndAskAI()
    }

    private fun loadActivitiesAndAskAI() {
        val now = Date()
        val uid = auth.currentUser?.uid ?: run {
            goToMain()
            return
        }

        db.collection("activities").get()
            .addOnSuccessListener { documents ->
                val allActivities = mutableListOf<Activity>()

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
                        if (activity.dateTo.isNotEmpty()) {
                            val dateTo = dateFormat.parse(activity.dateTo)
                            if (dateTo != null && dateTo.before(now)) continue
                        }
                    } catch (e: Exception) {}

                    allActivities.add(activity)
                }

                askGemini(allActivities, uid)
            }
            .addOnFailureListener {
                goToMain()
            }
    }

    private fun askGemini(allActivities: List<Activity>, uid: String) {
        val activitiesText = allActivities.joinToString("\n") {
            "ID: ${it.id}, Názov: ${it.name}, Kategória: ${it.category}, Podkategória: ${it.subcategory}"
        }

        val prompt = """
            Si asistent ktorý odporúča voľnočasové aktivity v meste Nitra.
            Záujmy používateľa: ${selectedInterests.joinToString(", ")}
            Dostupné aktivity:
            $activitiesText
            Vyber a zoraď aktivity ktoré sú najvhodnejšie pre tohto používateľa.
            Odpovedz LEN zoznamom ID aktivít oddelených čiarkou, nič iné.
        """.trimIndent()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val model = GenerativeModel(
                    modelName = "gemini-2.0-flash",
                    apiKey = "AIzaSyA57ZMRwp-DCznYvsy1ilP3Ez8H5U4RL_4"
                )

                val response = model.generateContent(prompt)
                val responseText = response.text?.trim() ?: ""
                val recommendedIds = responseText.split(",").map { it.trim() }

                db.collection("users").document(uid)
                    .update("aiRecommendations", recommendedIds)
                    .addOnSuccessListener {
                        Log.d("GEMINI", "AI odporúčania uložené")
                    }

                withContext(Dispatchers.Main) {
                    goToMain()
                }

            } catch (e: Exception) {
                Log.e("GEMINI", "Chyba AI: ${e.message}")

                val filtered = allActivities.filter { activity ->
                    selectedInterests.any {
                        activity.category.contains(it, ignoreCase = true) ||
                                activity.subcategory.contains(it, ignoreCase = true)
                    }
                }
                val fallbackIds = (if (filtered.isNotEmpty()) filtered else allActivities)
                    .map { it.id }

                db.collection("users").document(uid)
                    .update("aiRecommendations", fallbackIds)

                withContext(Dispatchers.Main) {
                    goToMain()
                }
            }
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun sendEmailViaEmailJS() {
        Thread {
            try {
                val client = OkHttpClient()
                val interestsText = selectedInterests.joinToString(", ")

                val json = JSONObject().apply {
                    put("service_id", "service_haebwzj")
                    put("template_id", "template_ro079ae")
                    put("user_id", "UHrk9WcTuC2yDZylW")
                    put("accessToken", "Zxth_KkEu5mm67EgWhy9-")
                    put("template_params", JSONObject().apply {
                        put("user_name", userName)
                        put("user_email", userEmail)
                        put("selected_interests", interestsText)
                    })
                }

                val body = json.toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("https://api.emailjs.com/api/v1.0/email/send")
                    .post(body)
                    .build()

                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    Log.d("EMAIL", "Mail odoslaný na: $userEmail")
                } else {
                    Log.e("EMAIL", "Chyba: ${response.code}")
                }
            } catch (e: Exception) {
                Log.e("EMAIL", "Výnimka: ${e.message}")
            }
        }.start()
    }
}