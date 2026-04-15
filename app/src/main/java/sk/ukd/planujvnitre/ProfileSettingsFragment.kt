package sk.ukd.planujvnitre

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileSettingsFragment : Fragment() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnChangePassword = view.findViewById<Button>(R.id.btnChangePassword)
        val btnChangeInterests = view.findViewById<Button>(R.id.btnChangeInterests)
        val btnLogout = view.findViewById<Button>(R.id.btnLogout)

        btnChangePassword.setOnClickListener {
            showChangePasswordDialog()
        }

        btnChangeInterests.setOnClickListener {
            val uid = auth.currentUser?.uid ?: return@setOnClickListener
            db.collection("users").document(uid).get()
                .addOnSuccessListener { document ->
                    val intent = Intent(requireContext(), InterestsActivity::class.java)
                    intent.putExtra("USER_NAME", document.getString("fullName") ?: "")
                    intent.putExtra("USER_EMAIL", document.getString("email") ?: "")
                    intent.putExtra("USER_GENDER", document.getString("gender") ?: "")
                    startActivity(intent)
                }
        }

        btnLogout.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Odhlásenie")
                .setMessage("Naozaj sa chcete odhlásiť?")
                .setPositiveButton("Odhlásiť") { _, _ ->
                    auth.signOut()
                    val intent = Intent(requireContext(), IntroActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                }
                .setNegativeButton("Zrušiť", null)
                .show()
        }
    }

    private fun showChangePasswordDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_change_password, null)

        AlertDialog.Builder(requireContext())
            .setTitle("Zmena hesla")
            .setView(dialogView)
            .setPositiveButton("Zmeniť") { _, _ ->
                val currentPassword = dialogView.findViewById<android.widget.EditText>(R.id.editCurrentPassword).text.toString()
                val newPassword = dialogView.findViewById<android.widget.EditText>(R.id.editNewPassword).text.toString()

                if (currentPassword.isEmpty() || newPassword.isEmpty()) {
                    Toast.makeText(requireContext(), "Vyplňte všetky polia", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (newPassword.length < 6) {
                    Toast.makeText(requireContext(), "Nové heslo musí mať aspoň 6 znakov", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val user = auth.currentUser ?: return@setPositiveButton
                val credential = EmailAuthProvider.getCredential(user.email ?: "", currentPassword)

                user.reauthenticate(credential)
                    .addOnSuccessListener {
                        user.updatePassword(newPassword)
                            .addOnSuccessListener {
                                Toast.makeText(requireContext(), "Heslo zmenené!", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(requireContext(), "Chyba: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "Nesprávne aktuálne heslo", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Zrušiť", null)
            .show()
    }
}