package sk.ukd.planujvnitre.models

import java.io.Serializable

data class User(
    var uid: String = "",
    var email: String = "",
    var fullName: String = "",
    var age: Int = 0,
    var gender: String = "",
    var interests: MutableList<String> = mutableListOf()
) : Serializable {
    constructor() : this("", "", "", 0, "", mutableListOf())
}