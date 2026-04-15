package sk.ukd.planujvnitre.utils

import sk.ukd.planujvnitre.models.Activity
import sk.ukd.planujvnitre.models.User

class RecommendationEngine {

    fun calculateMatchScore(user: User, activity: Activity): Int {
        var score = 0

        for (interest in user.interests) {
            if (activity.category.equals(interest, ignoreCase = true)) {
                score += 50
            }
        }

        if (user.age < activity.minAge) {
            score -= 100
        }

        if (activity.targetGender != "Všetci" &&
            !activity.targetGender.equals(user.gender, ignoreCase = true)) {
            score -= 30
        }

        return score
    }

    fun getRecommendations(user: User, allActivities: List<Activity>): List<Activity> {
        return allActivities.sortedByDescending { calculateMatchScore(user, it) }
    }
}