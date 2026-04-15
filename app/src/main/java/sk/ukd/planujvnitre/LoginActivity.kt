package sk.ukd.planujvnitre

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val editEmail = findViewById<EditText>(R.id.editLoginEmail)
        val editPassword = findViewById<EditText>(R.id.editLoginPassword)
        val btnLogin = findViewById<Button>(R.id.btnLoginSubmit)
        val imgShowPassword = findViewById<ImageView>(R.id.imgLoginShowPassword)
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)

        btnLogin.setOnClickListener {
            val email = editEmail.text.toString().trim()
            val password = editPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Vyplňte všetky údaje", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Chyba: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }

        tvForgotPassword.setOnClickListener {
            val email = editEmail.text.toString().trim()
            if (email.isEmpty()) {
                Toast.makeText(this, "Zadajte e-mail pre obnovenie hesla", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            auth.sendPasswordResetEmail(email)
                .addOnSuccessListener {
                    Toast.makeText(this, "Email na obnovenie hesla bol odoslaný!", Toast.LENGTH_LONG).show()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Chyba: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }

        var isPasswordVisible = false
        imgShowPassword.setOnClickListener {
            if (isPasswordVisible) {
                editPassword.transformationMethod = android.text.method.PasswordTransformationMethod.getInstance()
                imgShowPassword.setImageResource(R.drawable.ic_visibility)
            } else {
                editPassword.transformationMethod = android.text.method.HideReturnsTransformationMethod.getInstance()
                imgShowPassword.setImageResource(R.drawable.ic_visibility)
            }
            isPasswordVisible = !isPasswordVisible
            editPassword.setSelection(editPassword.text.length)
        }
    }
}