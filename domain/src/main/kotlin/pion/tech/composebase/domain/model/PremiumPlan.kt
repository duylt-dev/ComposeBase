package pion.tech.composebase.domain.model

/**
 * One row of the paywall.
 *
 * @property price formatted for the user's country by the store. Never build it in the app.
 * @property freeTrialDays 0 when there is no trial.
 */
data class PremiumPlan(
    val id: String,
    val period: PlanPeriod,
    val price: String,
    val freeTrialDays: Int = 0,
)

enum class PlanPeriod { WEEKLY, MONTHLY, YEARLY, LIFETIME }
