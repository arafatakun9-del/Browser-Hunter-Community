package com.am.arafat.browserhunter

/** Orders Safe Browsing responses: prefer the supported back-to-safety action, then try a safe fallback. */
internal object SafeBrowsingResponsePolicy {
    enum class Action {
        BACK_TO_SAFETY,
        SHOW_INTERSTITIAL
    }

    fun responseOrder(
        backToSafetySupported: Boolean,
        interstitialSupported: Boolean
    ): List<Action> {
        val actions = mutableListOf<Action>()
        if (backToSafetySupported) actions.add(Action.BACK_TO_SAFETY)
        if (interstitialSupported) actions.add(Action.SHOW_INTERSTITIAL)
        if (Action.BACK_TO_SAFETY !in actions) actions.add(Action.BACK_TO_SAFETY)
        if (Action.SHOW_INTERSTITIAL !in actions) actions.add(Action.SHOW_INTERSTITIAL)
        return actions
    }
}
