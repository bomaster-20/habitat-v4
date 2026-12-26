package com.habitat.companion.v4.core.domain.friction

/** Original blunt quote pools for the Anti-Bum Friction Gate and Curbox Tamper Watch. */
object BluntQuotePool {
    val realityCheckQuotes: List<String> = listOf(
        "You already know whether this break is earned or just hiding.",
        "Ten minutes of scrolling rarely fixes an unfinished hour.",
        "If you stop now, Future You inherits the exact same pile.",
        "Be honest: are you recharging, or avoiding the first hard sentence?",
        "Your phone can wait. Your exam window cannot.",
        "Close the app while it still feels slightly annoying to do so.",
        "Tiny escapes stack faster than deep blocks.",
        "You don't need motivation to lock the door—just one tap.",
        "Boredom is usually five minutes away from traction.",
        "Protect the version of today you'll actually respect tonight.",
        "Momentum hates cheap dopamine detours.",
        "One clean re-lock beats an hour of pretending to rest.",
        "If you're actually tired, lie down—don't feed the algorithm.",
        "Nothing worth keeping is hiding behind another swipe.",
        "Choose the boring move that actually gets you out of here.",
    )

    val confessions: List<String> = listOf(
        "Am I choosing to be a bum?",
        "Am I trading earned calm for ten cheap minutes?",
        "Is this a real rest, or just dodging the hard part?",
        "Do I want this unlock, or am I just reaching on autopilot?",
        "Will I defend this spend to myself tonight?",
    )

    val tamperCallouts: List<String> = listOf(
        "What the fuck are you doing? Why are you being a bum?",
        "You touched your own guardrails. Put the rules back.",
        "Quietly loosening a group still counts as breaking the deal.",
        "Nice try moving the fence. The baseline remembers.",
        "Hard rules only work if you stop negotiating with them mid-week.",
    )

    fun realityCheckFor(seed: Int): String =
        realityCheckQuotes[seed.mod(realityCheckQuotes.size)]

    fun confessionFor(seed: Int): String =
        confessions[seed.mod(confessions.size)]

    fun tamperCalloutFor(seed: Int): String =
        tamperCallouts[seed.mod(tamperCallouts.size)]
}
