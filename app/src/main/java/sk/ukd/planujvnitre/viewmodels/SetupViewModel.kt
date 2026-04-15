package sk.ukd.planujvnitre.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import sk.ukd.planujvnitre.models.User

class SetupViewModel : ViewModel() {

    private val _userProfile = MutableLiveData<User>()
    val userProfile: LiveData<User> = _userProfile

    init {
        _userProfile.value = User()
    }

    fun updateAge(newAge: Int) {
        _userProfile.value = _userProfile.value?.apply {
            age = newAge
        }
    }

    fun updateGender(newGender: String) {
        _userProfile.value = _userProfile.value?.apply {
            gender = newGender
        }
    }

    fun toggleInterest(interest: String) {
        _userProfile.value = _userProfile.value?.apply {
            if (interests.contains(interest)) {
                interests.remove(interest)
            } else {
                interests.add(interest)
            }
        }
    }

    fun getCurrentUser(): User? = _userProfile.value
}