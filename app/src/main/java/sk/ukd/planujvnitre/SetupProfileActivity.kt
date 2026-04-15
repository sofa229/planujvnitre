package sk.ukd.planujvnitre

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Patterns
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class SetupProfileActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private var userFullName: String = ""
    private var userEmail: String = ""
    private var userAge: Int = 0
    private var userGender: String = ""
    private var userBirthDate: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup_profile)

        val editFullName = findViewById<EditText>(R.id.editFullName)
        val editEmail = findViewById<EditText>(R.id.editEmail)
        val editPassword = findViewById<EditText>(R.id.editPassword)
        val editAge = findViewById<EditText>(R.id.editAge)
        val spinnerGender = findViewById<Spinner>(R.id.spinnerGender)
        val btnNext = findViewById<Button>(R.id.btnNextStep)
        val imgShowPassword = findViewById<ImageView>(R.id.imgShowPassword)

        editAge.isFocusable = false
        editAge.setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
                val formattedDate = "$selectedDay.${selectedMonth + 1}.$selectedYear"
                editAge.setText(formattedDate)
                userBirthDate = formattedDate

                val today = Calendar.getInstance()
                userAge = today.get(Calendar.YEAR) - selectedYear -
                        if (today.get(Calendar.DAY_OF_YEAR) < Calendar.getInstance().apply {
                                set(selectedYear, selectedMonth, selectedDay)
                            }.get(Calendar.DAY_OF_YEAR)) 1 else 0

            }, year - 18, month, day).show()
        }

        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.gender_options,
            R.layout.spinner_item
        )
        adapter.setDropDownViewResource(R.layout.spinner_item)
        spinnerGender.adapter = adapter
        spinnerGender.setPopupBackgroundResource(R.drawable.rounded_form_background)

        btnNext.setOnClickListener {
            userFullName = editFullName.text.toString().trim()
            userEmail = editEmail.text.toString().trim()
            val password = editPassword.text.toString().trim()
            userGender = spinnerGender.selectedItem.toString()

            if (userFullName.isEmpty()) {
                editFullName.error = "Zadajte meno"
                return@setOnClickListener
            }
            if (userEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(userEmail).matches()) {
                editEmail.error = "Zadajte platný e-mail"
                return@setOnClickListener
            }
            if (password.length < 6) {
                editPassword.error = "Heslo musí mať aspoň 6 znakov"
                return@setOnClickListener
            }
            if (userBirthDate.isEmpty()) {
                editAge.error = "Zadajte dátum narodenia"
                return@setOnClickListener
            }
            if (userGender == "Vyber pohlavie" || userGender == "Pohlavie") {
                Toast.makeText(this, "Vyberte pohlavie", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnNext.isEnabled = false

            auth.createUserWithEmailAndPassword(userEmail, password)
                .addOnSuccessListener { authResult ->
                    val uid = authResult.user?.uid ?: ""

                    val userData = hashMapOf(
                        "uid" to uid,
                        "fullName" to userFullName,
                        "email" to userEmail,
                        "age" to userAge,
                        "birthDate" to userBirthDate,
                        "gender" to userGender,
                        "interests" to mutableListOf<String>()
                    )

                    db.collection("users").document(uid).set(userData)
                        .addOnSuccessListener {
                            val intent = Intent(this, InterestsActivity::class.java)
                            intent.putExtra("USER_NAME", userFullName)
                            intent.putExtra("USER_EMAIL", userEmail)
                            intent.putExtra("USER_GENDER", userGender)
                            startActivity(intent)
                            finish()
                        }
                        .addOnFailureListener { e ->
                            btnNext.isEnabled = true
                            Toast.makeText(this, "Chyba DB: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                }
                .addOnFailureListener { e ->
                    btnNext.isEnabled = true
                    Toast.makeText(this, "Chyba registrácie: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }

        var isPasswordVisible = false
        imgShowPassword.setOnClickListener {
            if (isPasswordVisible) {
                editPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                imgShowPassword.setImageResource(R.drawable.ic_visibility)
            } else {
                editPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
                imgShowPassword.setImageResource(R.drawable.ic_visibility_off)
            }
            isPasswordVisible = !isPasswordVisible
            editPassword.setSelection(editPassword.text.length)
        }
    }

    fun getUserFullName(): String = userFullName
    fun setUserFullName(name: String) { this.userFullName = name }
    fun getUserEmail(): String = userEmail
    fun setUserEmail(email: String) { this.userEmail = email }
    fun getUserAge(): Int = userAge
    fun setUserAge(age: Int) { this.userAge = age }
    fun getUserGender(): String = userGender
    fun setUserGender(gender: String) { this.userGender = gender }
}