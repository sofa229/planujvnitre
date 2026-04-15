package sk.ukd.planujvnitre

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class IntroActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_intro)

        val logoContainer = findViewById<LinearLayout>(R.id.logoContainer)
        val buttonContainer = findViewById<LinearLayout>(R.id.buttonContainer)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnRegister = findViewById<Button>(R.id.btnRegister)

        Handler(Looper.getMainLooper()).postDelayed({

            logoContainer.animate()
                .translationY(-150f)
                .setDuration(1000)
                .setInterpolator(DecelerateInterpolator())
                .start()

            buttonContainer.visibility = View.VISIBLE
            buttonContainer.alpha = 0f
            buttonContainer.translationY = 100f

            buttonContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(1000)
                .setStartDelay(300)
                .start()

        }, 3500)

        btnLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }

        btnRegister.setOnClickListener {
            val intent = Intent(this, SetupProfileActivity::class.java)
            startActivity(intent)
        }
    }
}