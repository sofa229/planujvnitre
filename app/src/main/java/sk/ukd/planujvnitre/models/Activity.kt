package sk.ukd.planujvnitre.models

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName
import java.io.Serializable

data class Activity(
    var id: String = "",
    var name: String = "",
    var subcategory: String = "",
    var description: String = "",
    var category: String = "",

    @get:PropertyName("location")
    @set:PropertyName("location")
    var location: String = "",

    var date: String = "",
    var dateFrom: String = "",
    var dateTo: String = "",
    var price: String = "",
    var phone: String = "",

    @get:PropertyName("Urlphoto")
    @set:PropertyName("Urlphoto")
    var Urlphoto: String = "",

    @get:PropertyName("webUrl")
    @set:PropertyName("webUrl")
    var webUrl: String = "",

    var latitude: Double = 0.0,
    var longitude: Double = 0.0,
    var targetGender: String = "Všetci",
    var minAge: Int = 0

) : Serializable {

    @get:Exclude
    @set:Exclude
    var capacity: Int = 0

    @get:Exclude
    @set:Exclude
    var registeredCount: Int = 0

    constructor() : this("", "", "", "", "", "", "", "", "", "", "", "", "", 0.0, 0.0, "Všetci", 0)

    fun isFull(): Boolean = capacity > 0 && registeredCount >= capacity
    fun getRemainingSpots(): Int = if (capacity > 0) capacity - registeredCount else -1
}