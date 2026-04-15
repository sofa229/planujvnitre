package sk.ukd.planujvnitre

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import sk.ukd.planujvnitre.models.Activity

class FragmentFavourites : Fragment() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val favouritesList = mutableListOf<Activity>()
    private lateinit var adapter: ActivityAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_favourites, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewFavourites)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = ActivityAdapter(favouritesList)
        recyclerView.adapter = adapter

        loadFavourites()
    }

    private fun loadFavourites() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users").document(uid)
            .collection("favourites")
            .get()
            .addOnSuccessListener { documents ->
                favouritesList.clear()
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
                    favouritesList.add(activity)
                }
                Log.d("FAVOURITES", "Načítaných obľúbených: ${favouritesList.size}")
                adapter.notifyDataSetChanged()
            }
            .addOnFailureListener { e ->
                Log.e("FAVOURITES", "Chyba: ${e.message}")
            }
    }
}