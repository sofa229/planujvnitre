package sk.ukd.planujvnitre

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class InterestsActivity : AppCompatActivity() {

    private var userName: String = ""
    private var userEmail: String = ""
    private var userGender: String = ""
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val selectedInterests = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_interests)

        userName = intent.getStringExtra("USER_NAME") ?: "Cestovateľ"
        userEmail = intent.getStringExtra("USER_EMAIL") ?: ""
        userGender = intent.getStringExtra("USER_GENDER") ?: ""

        val btnFinish = findViewById<Button>(R.id.btnFinishRegistration)
        val gridMuzi = findViewById<GridLayout>(R.id.gridMuzi)
        val gridZeny = findViewById<GridLayout>(R.id.gridZeny)

        if (userGender == "Žena") {
            gridMuzi.visibility = View.GONE
            gridZeny.visibility = View.VISIBLE
            setupZenyGrid()
        } else {
            gridMuzi.visibility = View.VISIBLE
            gridZeny.visibility = View.GONE
            setupMuziGrid()
        }

        btnFinish.setOnClickListener {
            if (selectedInterests.isEmpty()) {
                Toast.makeText(this, "Vyberte aspoň jeden záujem", Toast.LENGTH_SHORT).show()
            } else {
                val uid = auth.currentUser?.uid
                if (uid != null) {
                    db.collection("users").document(uid)
                        .update("interests", selectedInterests)
                        .addOnSuccessListener {
                            android.util.Log.d("INTERESTS", "Záujmy uložené: $selectedInterests")
                        }
                        .addOnFailureListener { e ->
                            android.util.Log.e("INTERESTS", "Chyba: ${e.message}")
                        }
                }

                val intent = Intent(this, ResultsActivity::class.java)
                intent.putExtra("USER_NAME", userName)
                intent.putExtra("USER_EMAIL", userEmail)
                intent.putStringArrayListExtra("SELECTED_INTERESTS", ArrayList(selectedInterests))
                startActivity(intent)
                finish()
            }
        }
    }

    private fun loadImage(imageViewId: Int, drawableRes: Int) {
        Glide.with(this)
            .load(drawableRes)
            .centerCrop()
            .into(findViewById(imageViewId))
    }

    private fun setupMuziGrid() {
        loadImage(R.id.imgBox, R.drawable.img_muzi_box)
        loadImage(R.id.imgFitko, R.drawable.img_muzi_fitko)
        loadImage(R.id.imgFutbal, R.drawable.img_muzi_futbal)
        loadImage(R.id.imgHokej, R.drawable.img_muzi_hokej)
        loadImage(R.id.imgLezenie, R.drawable.img_muzi_lezenie)
        loadImage(R.id.imgProgramovanie, R.drawable.img_muzi_programovanie)

        setupCardClickListener(R.id.cardBox, "BOX")
        setupCardClickListener(R.id.cardFitko, "FITKO")
        setupCardClickListener(R.id.cardFutbal, "FUTBAL")
        setupCardClickListener(R.id.cardHokej, "HOKEJ")
        setupCardClickListener(R.id.cardLezenie, "LEZENIE")
        setupCardClickListener(R.id.cardProgramovanie, "PROGRAMOVANIE")
    }

    private fun setupZenyGrid() {
        loadImage(R.id.imgKeramika, R.drawable.img_zeny_keramika)
        loadImage(R.id.imgMalovanie, R.drawable.img_zeny_malovanie)
        loadImage(R.id.imgSauna, R.drawable.img_zeny_sauna)
        loadImage(R.id.imgTanec, R.drawable.img_zeny_tanec)
        loadImage(R.id.imgVarenie, R.drawable.img_zeny_varenie)
        loadImage(R.id.imgYoga, R.drawable.img_zeny_yoga)

        setupCardClickListener(R.id.cardKeramika, "KERAMIKA")
        setupCardClickListener(R.id.cardMalovanie, "MAĽOVANIE")
        setupCardClickListener(R.id.cardSauna, "SAUNA")
        setupCardClickListener(R.id.cardTanec, "TANEC")
        setupCardClickListener(R.id.cardVarenie, "VARENIE")
        setupCardClickListener(R.id.cardYoga, "YOGA")
    }

    private fun setupCardClickListener(cardId: Int, interestName: String) {
        val card = findViewById<CardView>(cardId)
        val relativeLayout = card.getChildAt(0) as android.widget.RelativeLayout
        val overlay = relativeLayout.getChildAt(1) as View

        card.setOnClickListener {
            if (selectedInterests.contains(interestName)) {
                selectedInterests.remove(interestName)
                overlay.setBackgroundColor(android.graphics.Color.parseColor("#66000000"))
            } else {
                if (selectedInterests.size < 4) {
                    selectedInterests.add(interestName)
                    overlay.setBackgroundColor(android.graphics.Color.parseColor("#AA6A1B9A"))
                } else {
                    Toast.makeText(this, "Môžete vybrať maximálne 4 aktivity", Toast.LENGTH_SHORT).show()
                }
            }
            findViewById<TextView>(R.id.tvCounter).text = "Vyberte max. 4 aktivity (${selectedInterests.size}/4)"
        }
    }

    fun getUserName(): String = userName
    fun setUserName(name: String) { this.userName = name }
    fun getUserEmail(): String = userEmail
    fun setUserEmail(email: String) { this.userEmail = email }
    fun getUserGender(): String = userGender
    fun setUserGender(gender: String) { this.userGender = gender }
    fun getSelectedInterests(): List<String> = selectedInterests
}