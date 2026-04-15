package sk.ukd.planujvnitre

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class ProfileInfoFragment : Fragment() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile_info, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvName = view.findViewById<TextView>(R.id.tvProfileName)
        val tvEmail = view.findViewById<TextView>(R.id.tvProfileEmail)
        val tvAge = view.findViewById<TextView>(R.id.tvProfileAge)
        val tvBirthDate = view.findViewById<TextView>(R.id.tvProfileBirthDate)
        val tvGender = view.findViewById<TextView>(R.id.tvProfileGender)
        val btnEditProfile = view.findViewById<TextView>(R.id.btnEditProfile)

        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("users").document(uid).get()
                .addOnSuccessListener { document ->
                    if (document != null) {
                        tvName.text = document.getString("fullName") ?: ""
                        tvEmail.text = "Email: ${document.getString("email") ?: ""}"
                        tvGender.text = "Pohlavie: ${document.getString("gender") ?: ""}"

                        val birthDate = document.getString("birthDate")
                        val age = document.getLong("age")?.toInt()

                        tvBirthDate.text = if (!birthDate.isNullOrEmpty()) {
                            "Dátum narodenia: $birthDate"
                        } else ""

                        tvAge.text = if (age != null && age > 0) {
                            "Vek: $age rokov"
                        } else ""
                    }
                }
        }

        btnEditProfile.setOnClickListener {
            showEditProfileDialog(tvName, tvEmail, tvAge, tvBirthDate, tvGender)
        }
    }

    private fun showEditProfileDialog(
        tvName: TextView,
        tvEmail: TextView,
        tvAge: TextView,
        tvBirthDate: TextView,
        tvGender: TextView
    ) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_edit_profile, null)

        val editName = dialogView.findViewById<EditText>(R.id.editProfileName)
        val editBirthDate = dialogView.findViewById<EditText>(R.id.editProfileBirthDate)
        val spinnerGender = dialogView.findViewById<Spinner>(R.id.spinnerProfileGender)

        editName.setText(tvName.text)

        val currentBirthDate = tvBirthDate.text.toString().replace("Dátum narodenia: ", "")
        editBirthDate.setText(currentBirthDate)

        val genderOptions = arrayOf("Muž", "Žena", "Iné")
        val genderAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, genderOptions)
        genderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerGender.adapter = genderAdapter

        val currentGender = tvGender.text.toString().replace("Pohlavie: ", "")
        val genderIndex = genderOptions.indexOf(currentGender).takeIf { it >= 0 } ?: 0
        spinnerGender.setSelection(genderIndex)

        editBirthDate.isFocusable = false
        editBirthDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(requireContext(), { _, year, month, day ->
                val formatted = "$day.${month + 1}.$year"
                editBirthDate.setText(formatted)
            }, calendar.get(Calendar.YEAR) - 18,
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show()
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Upraviť profil")
            .setView(dialogView)
            .setPositiveButton("Uložiť") { _, _ ->
                val newName = editName.text.toString().trim()
                val newBirthDate = editBirthDate.text.toString().trim()
                val newGender = spinnerGender.selectedItem.toString()

                if (newName.isEmpty()) {
                    Toast.makeText(requireContext(), "Meno nemôže byť prázdne", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                var newAge = 0
                if (newBirthDate.isNotEmpty()) {
                    try {
                        val parts = newBirthDate.split(".")
                        val day = parts[0].toInt()
                        val month = parts[1].toInt() - 1
                        val year = parts[2].toInt()
                        val today = Calendar.getInstance()
                        val birthCal = Calendar.getInstance().apply { set(year, month, day) }
                        newAge = today.get(Calendar.YEAR) - birthCal.get(Calendar.YEAR)
                        if (today.get(Calendar.DAY_OF_YEAR) < birthCal.get(Calendar.DAY_OF_YEAR)) newAge--
                    } catch (e: Exception) {}
                }

                val uid = auth.currentUser?.uid ?: return@setPositiveButton
                val updates = hashMapOf<String, Any>(
                    "fullName" to newName,
                    "gender" to newGender,
                    "birthDate" to newBirthDate,
                    "age" to newAge
                )

                db.collection("users").document(uid).update(updates)
                    .addOnSuccessListener {
                        tvName.text = newName
                        tvEmail.text = "Email: ${auth.currentUser?.email ?: ""}"
                        tvBirthDate.text = if (newBirthDate.isNotEmpty()) "Dátum narodenia: $newBirthDate" else ""
                        tvAge.text = if (newAge > 0) "Vek: $newAge rokov" else ""
                        tvGender.text = "Pohlavie: $newGender"
                        Toast.makeText(requireContext(), "Profil aktualizovaný!", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "Chyba uloženia", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Zrušiť", null)
            .show()
    }
}