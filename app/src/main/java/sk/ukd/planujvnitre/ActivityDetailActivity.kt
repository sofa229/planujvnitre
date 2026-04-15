package sk.ukd.planujvnitre

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import sk.ukd.planujvnitre.models.Activity

class ActivityDetailActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private var isFavourite = false
    private var maxCapacity = 0
    private var isAdmin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        val activity = intent.getSerializableExtra("EXTRA_ACTIVITY") as? Activity

        if (activity != null) {
            val imgDetail: ImageView = findViewById(R.id.imgDetail)
            val tvTitle: TextView = findViewById(R.id.tvDetailTitle)
            val tvSub: TextView = findViewById(R.id.tvDetailSub)
            val tvDesc: TextView = findViewById(R.id.tvDetailDesc)
            val tvPrice: TextView = findViewById(R.id.tvDetailPrice)
            val tvCapacity: TextView = findViewById(R.id.tvDetailCapacity)
            val btnReserve: TextView = findViewById(R.id.btnReserve)
            val btnWeb: TextView = findViewById(R.id.btnWeb)
            val btnCall: TextView = findViewById(R.id.btnCall)
            val btnMap: TextView = findViewById(R.id.btnMap)
            val imgFavourite: ImageView = findViewById(R.id.imgFavourite)
            val imgShare: ImageView = findViewById(R.id.imgShare)

            imgShare.setColorFilter(android.graphics.Color.WHITE)

            tvTitle.text = activity.name
            tvSub.text = activity.subcategory
            tvDesc.text = activity.description
            tvPrice.text = "Cena: ${activity.price}"

            if (activity.capacity > 0) {
                val remaining = activity.getRemainingSpots()
                maxCapacity = remaining
                tvCapacity.text = "Voľné miesta: $remaining / ${activity.capacity}"
                tvCapacity.visibility = View.VISIBLE

                if (activity.isFull()) {
                    btnReserve.text = "KAPACITA NAPLNENÁ"
                    btnReserve.isEnabled = false
                    btnReserve.alpha = 0.6f
                }
            } else {
                tvCapacity.visibility = View.GONE
            }

            if (activity.Urlphoto.isNotEmpty()) {
                Glide.with(this)
                    .load(activity.Urlphoto)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(imgDetail)
            }

            val uid = auth.currentUser?.uid
            if (uid != null) {
                db.collection("users").document(uid).get()
                    .addOnSuccessListener { document ->
                        val role = document.getString("role")
                        isAdmin = role == "admin"
                        if (isAdmin) {
                            btnReserve.text = "REZERVÁCIA NEDOSTUPNÁ PRE ADMINA"
                            btnReserve.isEnabled = false
                            btnReserve.alpha = 0.4f
                        } else {
                            checkIfReserved(activity.id, btnReserve)
                        }
                    }
            }

            checkIfFavourite(activity.id, imgFavourite)

            imgFavourite.setOnClickListener {
                toggleFavourite(activity, imgFavourite)
            }

            imgShare.setOnClickListener {
                val shareText = """
                    Pozri túto aktivitu v Nitre!
                    
                    ${activity.name}
                    ${activity.category} - ${activity.subcategory}
                    Miesto: ${activity.location}
                    Dátum: ${activity.dateFrom}
                    Cena: ${activity.price}
                """.trimIndent()

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                startActivity(Intent.createChooser(shareIntent, "Zdieľať aktivitu"))
            }

            btnReserve.setOnClickListener {
                if (!isAdmin) showReservationDialog(activity, btnReserve)
            }

            btnWeb.setOnClickListener {
                if (activity.webUrl.isNotEmpty()) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activity.webUrl)))
                } else {
                    Toast.makeText(this, "Web nie je k dispozícii", Toast.LENGTH_SHORT).show()
                }
            }

            btnCall.setOnClickListener {
                if (activity.phone.isNotEmpty()) {
                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${activity.phone}")))
                } else {
                    Toast.makeText(this, "Číslo nie je k dispozícii", Toast.LENGTH_SHORT).show()
                }
            }

            btnMap.setOnClickListener {
                val location = if (activity.latitude != 0.0 && activity.longitude != 0.0) {
                    "${activity.latitude},${activity.longitude}"
                } else {
                    activity.location
                }
                val uri = Uri.parse("geo:0,0?q=${Uri.encode(location)}")
                val mapIntent = Intent(Intent.ACTION_VIEW, uri)
                if (mapIntent.resolveActivity(packageManager) != null) {
                    startActivity(mapIntent)
                } else {
                    val browserUri = Uri.parse("https://maps.google.com/?q=${Uri.encode(location)}")
                    startActivity(Intent(Intent.ACTION_VIEW, browserUri))
                }
            }

        } else {
            Toast.makeText(this, "Dáta neprišli!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun showReservationDialog(activity: Activity, btnReserve: TextView) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_reservation, null)
        val btnMinus = dialogView.findViewById<TextView>(R.id.btnMinus)
        val btnPlus = dialogView.findViewById<TextView>(R.id.btnPlus)
        val tvCount = dialogView.findViewById<TextView>(R.id.tvGuestCount)
        var count = 1

        btnMinus.setOnClickListener {
            if (count > 1) { count--; tvCount.text = count.toString() }
        }
        btnPlus.setOnClickListener {
            if (maxCapacity <= 0 || count < maxCapacity) {
                count++; tvCount.text = count.toString()
            } else {
                Toast.makeText(this, "Nie je dostatok voľných miest", Toast.LENGTH_SHORT).show()
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Rezervovať miesta")
            .setView(dialogView)
            .setPositiveButton("Rezervovať") { _, _ ->
                reserveActivity(activity, btnReserve, count)
            }
            .setNegativeButton("Zrušiť", null)
            .show()
    }

    private fun setButtonReserved(button: TextView) {
        button.text = "REZERVOVANÉ"
        button.isEnabled = false
        button.alpha = 0.6f
    }

    private fun checkIfFavourite(activityId: String, imgFavourite: ImageView) {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid)
            .collection("favourites")
            .document(activityId)
            .get()
            .addOnSuccessListener { document ->
                isFavourite = document.exists()
                imgFavourite.setImageResource(
                    if (isFavourite) R.drawable.ic_heart_filled
                    else R.drawable.ic_heart_outline
                )
            }
    }

    private fun toggleFavourite(activity: Activity, imgFavourite: ImageView) {
        val uid = auth.currentUser?.uid ?: return
        val favRef = db.collection("users").document(uid)
            .collection("favourites")
            .document(activity.id)

        if (isFavourite) {
            favRef.delete()
                .addOnSuccessListener {
                    isFavourite = false
                    imgFavourite.setImageResource(R.drawable.ic_heart_outline)
                    Toast.makeText(this, "Odstránené z obľúbených", Toast.LENGTH_SHORT).show()
                }
        } else {
            val favourite = hashMapOf(
                "id" to activity.id,
                "name" to activity.name,
                "subcategory" to activity.subcategory,
                "category" to activity.category,
                "location" to activity.location,
                "date" to activity.date,
                "dateFrom" to activity.dateFrom,
                "dateTo" to activity.dateTo,
                "price" to activity.price,
                "Urlphoto" to activity.Urlphoto,
                "webUrl" to activity.webUrl,
                "phone" to activity.phone,
                "description" to activity.description,
                "targetGender" to activity.targetGender,
                "minAge" to activity.minAge,
                "latitude" to activity.latitude,
                "longitude" to activity.longitude
            )
            favRef.set(favourite)
                .addOnSuccessListener {
                    isFavourite = true
                    imgFavourite.setImageResource(R.drawable.ic_heart_filled)
                    Toast.makeText(this, "Pridané do obľúbených!", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun checkIfReserved(activityId: String, btnReserve: TextView) {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid)
            .collection("reservations")
            .document(activityId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val guestCount = document.getLong("guestCount")?.toInt() ?: 1
                    btnReserve.text = "REZERVOVANÉ ($guestCount)"
                    btnReserve.isEnabled = false
                    btnReserve.alpha = 0.6f
                }
            }
    }

    private fun reserveActivity(activity: Activity, btnReserve: TextView, count: Int) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "Musíte byť prihlásený", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("activities").document(activity.id).get()
            .addOnSuccessListener { document ->
                val capacity = when (val cap = document.get("capacity")) {
                    is Long -> cap.toInt()
                    is Int -> cap
                    is String -> cap.toIntOrNull() ?: 0
                    else -> 0
                }
                val registeredCount = when (val cnt = document.get("registeredCount")) {
                    is Long -> cnt.toInt()
                    is Int -> cnt
                    is String -> cnt.toIntOrNull() ?: 0
                    else -> 0
                }

                if (capacity > 0 && registeredCount + count > capacity) {
                    Toast.makeText(this, "Nie je dostatok voľných miest!", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val reservation = hashMapOf(
                    "id" to activity.id,
                    "name" to activity.name,
                    "subcategory" to activity.subcategory,
                    "category" to activity.category,
                    "location" to activity.location,
                    "date" to activity.date,
                    "dateFrom" to activity.dateFrom,
                    "dateTo" to activity.dateTo,
                    "price" to activity.price,
                    "Urlphoto" to activity.Urlphoto,
                    "webUrl" to activity.webUrl,
                    "phone" to activity.phone,
                    "description" to activity.description,
                    "targetGender" to activity.targetGender,
                    "minAge" to activity.minAge,
                    "latitude" to activity.latitude,
                    "longitude" to activity.longitude,
                    "guestCount" to count,
                    "reservedAt" to com.google.firebase.Timestamp.now()
                )

                db.collection("users").document(uid)
                    .collection("reservations")
                    .document(activity.id)
                    .set(reservation)
                    .addOnSuccessListener {
                        db.collection("activities").document(activity.id)
                            .update("registeredCount", FieldValue.increment(count.toLong()))
                        Toast.makeText(this, "Rezervované pre $count ${if (count == 1) "osobu" else "osoby"}!",
                            Toast.LENGTH_SHORT).show()
                        btnReserve.text = "REZERVOVANÉ ($count)"
                        btnReserve.isEnabled = false
                        btnReserve.alpha = 0.6f
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Chyba rezervácie: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
    }
}








