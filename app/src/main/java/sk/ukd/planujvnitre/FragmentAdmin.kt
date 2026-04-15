package sk.ukd.planujvnitre

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import sk.ukd.planujvnitre.models.Activity

class FragmentAdmin : Fragment() {

    private val db = FirebaseFirestore.getInstance()
    private val activityList = mutableListOf<Activity>()
    private val userList = mutableListOf<Map<String, Any>>()
    private lateinit var adapter: AdminActivityAdapter
    private lateinit var userAdapter: AdminUserAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_admin, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewAdmin)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        val recyclerViewUsers = view.findViewById<RecyclerView>(R.id.recyclerViewUsers)
        recyclerViewUsers.layoutManager = LinearLayoutManager(requireContext())

        val layoutActivities = view.findViewById<LinearLayout>(R.id.layoutActivities)
        val btnTabActivities = view.findViewById<Button>(R.id.btnTabActivities)
        val btnTabUsers = view.findViewById<Button>(R.id.btnTabUsers)

        adapter = AdminActivityAdapter(
            activityList,
            onEdit = { activity -> showEditDialog(activity) },
            onDelete = { activity -> showDeleteDialog(activity) },
            onDuplicate = { activity -> duplicateActivity(activity) }
        )
        recyclerView.adapter = adapter

        userAdapter = AdminUserAdapter(userList)
        recyclerViewUsers.adapter = userAdapter

        view.findViewById<Button>(R.id.btnAddActivity).setOnClickListener {
            showAddDialog()
        }

        btnTabActivities.setOnClickListener {
            layoutActivities.visibility = View.VISIBLE
            recyclerViewUsers.visibility = View.GONE
            btnTabActivities.backgroundTintList =
                android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#6A1B9A"))
            btnTabActivities.setTextColor(android.graphics.Color.WHITE)
            btnTabUsers.backgroundTintList =
                android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#CCCCCC"))
            btnTabUsers.setTextColor(android.graphics.Color.parseColor("#333333"))
        }

        btnTabUsers.setOnClickListener {
            layoutActivities.visibility = View.GONE
            recyclerViewUsers.visibility = View.VISIBLE
            btnTabUsers.backgroundTintList =
                android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#6A1B9A"))
            btnTabUsers.setTextColor(android.graphics.Color.WHITE)
            btnTabActivities.backgroundTintList =
                android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#CCCCCC"))
            btnTabActivities.setTextColor(android.graphics.Color.parseColor("#333333"))
            loadUsers()
        }

        loadActivities()
    }

    private fun loadUsers() {
        db.collection("users").get()
            .addOnSuccessListener { documents ->
                userList.clear()
                for (document in documents) {
                    val user = document.data.toMutableMap()
                    user["uid"] = document.id
                    userList.add(user)
                }
                userList.sortBy { it["fullName"] as? String ?: "" }
                userAdapter.notifyDataSetChanged()
                Log.d("ADMIN", "Načítaných používateľov: ${userList.size}")
            }
            .addOnFailureListener { e ->
                Log.e("ADMIN", "Chyba: ${e.message}")
            }
    }

    private fun loadActivities() {
        db.collection("activities")
            .get()
            .addOnSuccessListener { documents ->
                activityList.clear()
                for (document in documents) {
                    val activity = document.toObject(Activity::class.java)
                    activity.id = document.id
                    activityList.add(activity)
                }
                activityList.sortBy { it.name }
                adapter.notifyDataSetChanged()
                Log.d("ADMIN", "Načítaných aktivít: ${activityList.size}")
            }
            .addOnFailureListener { e ->
                Log.e("ADMIN", "Chyba: ${e.message}")
            }
    }

    private fun duplicateActivity(activity: Activity) {
        AlertDialog.Builder(requireContext())
            .setTitle("Duplikovať aktivitu")
            .setMessage("Chcete duplikovať '${activity.name}'?")
            .setPositiveButton("Duplikovať") { _, _ ->
                val duplicate = hashMapOf(
                    "name" to "${activity.name} (kópia)",
                    "category" to activity.category,
                    "subcategory" to activity.subcategory,
                    "location" to activity.location,
                    "dateFrom" to activity.dateFrom,
                    "dateTo" to activity.dateTo,
                    "date" to activity.dateFrom,
                    "price" to activity.price,
                    "description" to activity.description,
                    "phone" to activity.phone,
                    "webUrl" to activity.webUrl,
                    "Urlphoto" to activity.Urlphoto,
                    "targetGender" to activity.targetGender,
                    "minAge" to activity.minAge,
                    "latitude" to activity.latitude,
                    "longitude" to activity.longitude,
                    "capacity" to activity.capacity,
                    "registeredCount" to 0
                )

                db.collection("activities").add(duplicate)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Aktivita duplikovaná!", Toast.LENGTH_SHORT).show()
                        loadActivities()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(requireContext(), "Chyba: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Zrušiť", null)
            .show()
    }

    private fun showAddDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_activity_form, null)

        AlertDialog.Builder(requireContext())
            .setTitle("Pridať aktivitu")
            .setView(dialogView)
            .setPositiveButton("Pridať") { _, _ ->
                val name = dialogView.findViewById<android.widget.EditText>(R.id.editActivityName).text.toString()
                val category = dialogView.findViewById<android.widget.EditText>(R.id.editActivityCategory).text.toString()
                val subcategory = dialogView.findViewById<android.widget.EditText>(R.id.editActivitySubcategory).text.toString()
                val location = dialogView.findViewById<android.widget.EditText>(R.id.editActivityLocation).text.toString()
                val dateFrom = dialogView.findViewById<android.widget.EditText>(R.id.editActivityDateFrom).text.toString()
                val dateTo = dialogView.findViewById<android.widget.EditText>(R.id.editActivityDateTo).text.toString()
                val price = dialogView.findViewById<android.widget.EditText>(R.id.editActivityPrice).text.toString()
                val description = dialogView.findViewById<android.widget.EditText>(R.id.editActivityDescription).text.toString()
                val phone = dialogView.findViewById<android.widget.EditText>(R.id.editActivityPhone).text.toString()
                val webUrl = dialogView.findViewById<android.widget.EditText>(R.id.editActivityWeb).text.toString()
                val urlPhoto = dialogView.findViewById<android.widget.EditText>(R.id.editActivityPhoto).text.toString()

                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Zadajte názov", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val newActivity = hashMapOf(
                    "name" to name,
                    "category" to category,
                    "subcategory" to subcategory,
                    "location" to location,
                    "dateFrom" to dateFrom,
                    "dateTo" to dateTo,
                    "date" to dateFrom,
                    "price" to price,
                    "description" to description,
                    "phone" to phone,
                    "webUrl" to webUrl,
                    "Urlphoto" to urlPhoto,
                    "targetGender" to "Všetci",
                    "minAge" to 0,
                    "latitude" to 0.0,
                    "longitude" to 0.0,
                    "capacity" to 0,
                    "registeredCount" to 0
                )

                db.collection("activities").add(newActivity)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Aktivita pridaná!", Toast.LENGTH_SHORT).show()
                        loadActivities()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(requireContext(), "Chyba: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Zrušiť", null)
            .show()
    }

    private fun showEditDialog(activity: Activity) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_activity_form, null)

        dialogView.findViewById<android.widget.EditText>(R.id.editActivityName).setText(activity.name)
        dialogView.findViewById<android.widget.EditText>(R.id.editActivityCategory).setText(activity.category)
        dialogView.findViewById<android.widget.EditText>(R.id.editActivitySubcategory).setText(activity.subcategory)
        dialogView.findViewById<android.widget.EditText>(R.id.editActivityLocation).setText(activity.location)
        dialogView.findViewById<android.widget.EditText>(R.id.editActivityDateFrom).setText(activity.dateFrom)
        dialogView.findViewById<android.widget.EditText>(R.id.editActivityDateTo).setText(activity.dateTo)
        dialogView.findViewById<android.widget.EditText>(R.id.editActivityPrice).setText(activity.price)
        dialogView.findViewById<android.widget.EditText>(R.id.editActivityDescription).setText(activity.description)
        dialogView.findViewById<android.widget.EditText>(R.id.editActivityPhone).setText(activity.phone)
        dialogView.findViewById<android.widget.EditText>(R.id.editActivityWeb).setText(activity.webUrl)
        dialogView.findViewById<android.widget.EditText>(R.id.editActivityPhoto).setText(activity.Urlphoto)

        AlertDialog.Builder(requireContext())
            .setTitle("Upraviť aktivitu")
            .setView(dialogView)
            .setPositiveButton("Uložiť") { _, _ ->
                val updatedActivity = hashMapOf(
                    "name" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityName).text.toString(),
                    "category" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityCategory).text.toString(),
                    "subcategory" to dialogView.findViewById<android.widget.EditText>(R.id.editActivitySubcategory).text.toString(),
                    "location" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityLocation).text.toString(),
                    "dateFrom" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityDateFrom).text.toString(),
                    "dateTo" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityDateTo).text.toString(),
                    "date" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityDateFrom).text.toString(),
                    "price" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityPrice).text.toString(),
                    "description" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityDescription).text.toString(),
                    "phone" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityPhone).text.toString(),
                    "webUrl" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityWeb).text.toString(),
                    "Urlphoto" to dialogView.findViewById<android.widget.EditText>(R.id.editActivityPhoto).text.toString(),
                    "targetGender" to activity.targetGender,
                    "minAge" to activity.minAge,
                    "latitude" to activity.latitude,
                    "longitude" to activity.longitude,
                    "capacity" to activity.capacity,
                    "registeredCount" to activity.registeredCount
                )

                db.collection("activities").document(activity.id)
                    .set(updatedActivity)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Aktivita upravená!", Toast.LENGTH_SHORT).show()
                        loadActivities()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(requireContext(), "Chyba: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Zrušiť", null)
            .show()
    }

    private fun showDeleteDialog(activity: Activity) {
        AlertDialog.Builder(requireContext())
            .setTitle("Zmazať aktivitu")
            .setMessage("Naozaj chcete zmazať '${activity.name}'?")
            .setPositiveButton("Zmazať") { _, _ ->
                db.collection("activities").document(activity.id)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Aktivita zmazaná!", Toast.LENGTH_SHORT).show()
                        loadActivities()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(requireContext(), "Chyba: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Zrušiť", null)
            .show()
    }
}