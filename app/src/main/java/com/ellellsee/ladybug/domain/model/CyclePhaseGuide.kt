package com.ellellsee.ladybug.domain.model

data class CyclePhaseGuide(
    val phase: CyclePhase,
    val title: String,
    val typicalTiming: String,
    val overview: String,
    val moodAndMindset: String,
    val energyAndFitness: String,
    val nutritionFocus: String,
    val practicalTip: String
)

fun CyclePhase.detailedGuide(): CyclePhaseGuide = when (this) {
    CyclePhase.MENSTRUAL -> CyclePhaseGuide(
        phase = CyclePhase.MENSTRUAL,
        title = "Menstrual Phase",
        typicalTiming = "Typically Days 1–5",
        overview = "Your cycle begins as both estrogen and progesterone drop to their lowest levels and the uterine lining sheds. Because hormone levels are low and your body is actively recovering, it is completely normal to feel quieter, slower, or more inward-focused.",
        moodAndMindset = "You may notice a stronger desire for rest, calm routines, and personal space. Rather than forcing high output, treat this phase as a natural reset—lower expectations around perfection and give yourself permission to move at a gentler pace.",
        energyAndFitness = "Energy and strength drive often dip during the first few days, then gradually lift as bleeding tapers off. Gentle walks, mobility work, yoga, or lighter technique-focused sessions can ease cramps and support circulation without draining recovery.",
        nutritionFocus = "Replenish iron losses with iron-rich foods (lean red meat, lentils, spinach, pumpkin seeds) paired with vitamin C (citrus, berries, bell peppers) for better absorption. Prioritize warm, easy-to-digest meals, electrolytes, steady hydration, and omega-3 fats to help calm inflammation.",
        practicalTip = "Rest is productive here. Protecting sleep, hydration, and steady meals now sets up stronger energy heading into your follicular phase."
    )

    CyclePhase.FOLLICULAR -> CyclePhaseGuide(
        phase = CyclePhase.FOLLICULAR,
        title = "Follicular Phase",
        typicalTiming = "Typically Days 6–13",
        overview = "As bleeding ends, estrogen steadily rises while your body prepares an egg for ovulation. Rising estrogen supports brain chemistry linked to optimism, focus, and physical resilience—making this one of the most energized windows of your cycle.",
        moodAndMindset = "Expect clearer thinking, rising motivation, and a lighter, more resilient mood. This is a great window to tackle ambitious goals, start a new habit, plan projects, or lean into consistency while willpower feels more natural.",
        energyAndFitness = "Physical energy, recovery speed, and insulin sensitivity tend to climb. Take advantage of your rising fitness drive with progressive strength training, heavier lifts, higher-intensity conditioning, or learning new skills.",
        nutritionFocus = "Fuel training with steady lean protein (protecting muscle and satiety) alongside vibrant fiber-rich carbs (oats, quinoa, fruit, cruciferous vegetables) and healthy fats. If you have a fat-loss goal, calorie deficits typically feel noticeably easier and more sustainable here.",
        practicalTip = "Ride the momentum without overextending—build consistent meal and training rhythms now that feel good to carry forward."
    )

    CyclePhase.OVULATORY -> CyclePhaseGuide(
        phase = CyclePhase.OVULATORY,
        title = "Ovulatory Phase",
        typicalTiming = "Typically Days 14–16",
        overview = "Estrogen peaks alongside a brief surge in luteinizing hormone (LH) and a small rise in testosterone as an egg is released. For many people, this short window brings peak physical stamina, sharper social energy, and heightened confidence.",
        moodAndMindset = "Confidence, verbal fluency, and social drive often peak here. Leverage that natural momentum for big conversations, collaborative work, challenging goals, or anything that benefits from extra self-assurance—while staying grounded if slight sensitivity appears right after the peak.",
        energyAndFitness = "This is often your strongest window for high-output workouts, personal records, power sessions, or energetic group classes. Warm up thoroughly—peaking estrogen can slightly increase joint laxity, so pair high effort with crisp form.",
        nutritionFocus = "Support peak output and healthy hormone metabolism with plenty of water, antioxidant-rich produce (berries, leafy greens, broccoli), balanced carbohydrates around workouts, and consistent protein to support recovery.",
        practicalTip = "Enjoy the high energy and confidence, and remember to keep hydration and recovery habits strong so the transition into your luteal phase feels smooth."
    )

    CyclePhase.LUTEAL -> CyclePhaseGuide(
        phase = CyclePhase.LUTEAL,
        title = "Luteal Phase",
        typicalTiming = "Typically Days 17–28",
        overview = "After ovulation, progesterone rises and becomes the dominant hormone while basal body temperature and resting metabolic rate tick slightly upward. Late in this phase, if pregnancy does not occur, both estrogen and progesterone decline toward your next period.",
        moodAndMindset = "As progesterone rises and later falls, you may feel more sensitive to stress, criticism, or fatigue—and scale weight can temporarily bump up from normal water retention. Name it for what it is: a temporary hormonal shift, not a loss of progress. Simplify your to-do list and buffer stress.",
        energyAndFitness = "Energy often starts steady in the early luteal phase and tapers in the final week. Shift toward moderate strength work, steady-state cardio, Pilates, or planned deloads when recovery feels slower—showing up consistently beats pushing to exhaustion.",
        nutritionFocus = "Hunger and carb cravings commonly rise because your body is burning slightly more energy and serotonin dips. Emphasize complex carbs (sweet potatoes, oats, brown rice, beans), magnesium-rich foods (dark chocolate, leafy greens, nuts), steady protein, and hormone-essential fats. Turning on Luteal Maintenance Mode lets you eat at maintenance without guilt.",
        practicalTip = "You don't need to white-knuckle a steep deficit when your body is asking for extra fuel. Shifting to maintenance protects adherence, mood, and long-term progress."
    )

    CyclePhase.RECOVERY_MANUAL -> CyclePhaseGuide(
        phase = CyclePhase.RECOVERY_MANUAL,
        title = "Recovery Day",
        typicalTiming = "Whenever your body needs a pause",
        overview = "Recovery Day is a manual maintenance override you can activate during any cycle phase—whether after poor sleep, travel, illness, high life stress, or a demanding training block.",
        moodAndMindset = "Stepping off a deficit intentionally removes the all-or-nothing cycle. Choosing recovery on purpose builds long-term trust with your body and keeps one tough day from spiraling.",
        energyAndFitness = "Focus on restorative movement like walking, stretching, or full rest. Giving your nervous system and muscles space to recover pays off in better training quality over the coming week.",
        nutritionFocus = "Eat comfortably around your estimated maintenance calories while keeping protein and healthy fats steady. Prioritize hydrating fluids, electrolytes, and nourishing whole foods that leave you feeling restored.",
        practicalTip = "Consistency is built over months, not a single day. Taking a deliberate recovery day keeps your momentum sustainable."
    )
}
