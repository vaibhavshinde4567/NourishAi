package com.example.data.model

enum class WorkoutDifficulty(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

data class ExerciseItem(
    val id: String,
    val name: String,
    val category: String,
    val difficulty: WorkoutDifficulty,
    val durationSec: Int,
    val restSec: Int,
    val repsHint: String,
    val instructions: String,
    val safetyGuidance: String,
    val targetMuscles: String,
    val metValue: Double,
    val equipment: String = "No Equipment"
)

data class WorkoutRoutine(
    val id: String,
    val title: String,
    val category: String,
    val difficulty: WorkoutDifficulty,
    val description: String,
    val emoji: String,
    val exercises: List<ExerciseItem>
) {
    val totalDurationMinutes: Int
        get() = ((exercises.sumOf { it.durationSec + it.restSec }) / 60).coerceAtLeast(1)

    fun estimateCaloriesKcal(weightKg: Double = 68.0): Int {
        val total = exercises.sumOf { ex ->
            (ex.metValue * weightKg * (ex.durationSec / 3600.0))
        }
        return total.toInt().coerceAtLeast(10)
    }
}

data class YogaPose(
    val id: String,
    val sanskritName: String,
    val englishName: String,
    val category: String,
    val difficulty: WorkoutDifficulty,
    val durationSec: Int,
    val restSec: Int,
    val steps: List<String>,
    val alignmentCue: String,
    val breathingCue: String,
    val beginnerModification: String,
    val precautions: String,
    val metValue: Double = 2.5
)

data class YogaSequence(
    val id: String,
    val title: String,
    val category: String,
    val difficulty: WorkoutDifficulty,
    val focusNote: String,
    val emoji: String,
    val poses: List<YogaPose>
) {
    val totalDurationMinutes: Int
        get() = ((poses.sumOf { it.durationSec + it.restSec }) / 60).coerceAtLeast(1)

    fun estimateCaloriesKcal(weightKg: Double = 68.0): Int {
        val total = poses.sumOf { p ->
            (p.metValue * weightKg * (p.durationSec / 3600.0))
        }
        return total.toInt().coerceAtLeast(8)
    }
}

object WorkoutCatalogData {

    val workoutCategories = listOf(
        "All",
        "Beginner",
        "Strength",
        "Cardio & HIIT",
        "Walking & Running",
        "Mobility & Flexibility",
        "Desk & Recovery",
        "Low-Impact & Senior"
    )

    val yogaCategories = listOf(
        "All",
        "Morning",
        "Beginner",
        "Flexibility",
        "Balance",
        "Strength",
        "Back & Posture",
        "Stress Relief",
        "Evening Relaxation",
        "Recovery & Breathing"
    )

    // Distinct, zero-duplicate exercise catalog covering all 17 categories
    val exercises: List<ExerciseItem> = listOf(
        ExerciseItem(
            id = "ex_march_arm_swing",
            name = "Brisk Marching with Arm Swings",
            category = "Walking & Running",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 45,
            restSec = 15,
            repsHint = "Continuous steady pace",
            instructions = "Lift knees comfortably toward hip height while swinging bent arms naturally from the shoulders.",
            safetyGuidance = "Land softly through midfoot; hold a stable chair back if balance feels unsteady.",
            targetMuscles = "Hip flexors, calves, shoulders",
            metValue = 3.8
        ),
        ExerciseItem(
            id = "ex_wall_pushup",
            name = "Incline Wall Push-Up",
            category = "Low-Impact & Senior",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 40,
            restSec = 20,
            repsHint = "10–14 controlled reps",
            instructions = "Stand arm's length from a wall, place palms slightly wider than shoulders, bend elbows to lower chest gently, then press away.",
            safetyGuidance = "Keep neck neutral and ribs tucked; stop immediately if wrists or shoulders pinch.",
            targetMuscles = "Chest, front shoulders, triceps, core",
            metValue = 3.2
        ),
        ExerciseItem(
            id = "ex_chair_sit_stand",
            name = "Controlled Chair Sit-to-Stand",
            category = "Low-Impact & Senior",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 45,
            restSec = 20,
            repsHint = "10–12 reps",
            instructions = "Start seated near the edge of a sturdy chair, press through heels to stand tall without locking knees, then lower slowly.",
            safetyGuidance = "Keep knees tracking over second toe; use armrests if recovering from knee discomfort.",
            targetMuscles = "Quadriceps, glutes, core",
            metValue = 3.5,
            equipment = "Sturdy Chair"
        ),
        ExerciseItem(
            id = "ex_seated_thoracic_twist",
            name = "Desk Thoracic Openers & Neck Reset",
            category = "Desk & Recovery",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 40,
            restSec = 10,
            repsHint = "5 slow rotations per side",
            instructions = "Sit tall with feet flat, gently rotate ribcage toward one side holding the chair back, then draw shoulders down away from ears.",
            safetyGuidance = "Rotate smoothly from mid-back rather than forcing the lower lumbar spine.",
            targetMuscles = "Thoracic spine, upper back, neck",
            metValue = 1.8,
            equipment = "Chair"
        ),
        ExerciseItem(
            id = "ex_wrist_ankle_circles",
            name = "Wrist, Shoulder & Ankle Mobility Circles",
            category = "Desk & Recovery",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 45,
            restSec = 10,
            repsHint = "8 circles each direction",
            instructions = "Roll shoulders backward in wide slow arcs, rotate wrists through full gentle circles, and lift each foot slightly to trace ankle circles.",
            safetyGuidance = "Move only within comfortable joint range; avoid sharp snapping sensations.",
            targetMuscles = "Joint capsules, forearms, ankles, rotator cuff",
            metValue = 1.9
        ),
        ExerciseItem(
            id = "ex_glute_bridge",
            name = "Floor Glute Bridge Hold & Pulse",
            category = "Beginner",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 45,
            restSec = 15,
            repsHint = "12–15 slow lifts",
            instructions = "Lie face up with knees bent and heels under knees, brace your abdomen, and squeeze glutes to lift hips into a straight line.",
            safetyGuidance = "Avoid arching your lower back at the top; stop on hamstring cramping.",
            targetMuscles = "Glutes, hamstrings, lower back",
            metValue = 3.0,
            equipment = "Exercise Mat"
        ),
        ExerciseItem(
            id = "ex_bird_dog",
            name = "Alternating Bird-Dog Reach",
            category = "Mobility & Flexibility",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 45,
            restSec = 15,
            repsHint = "8 reps per side",
            instructions = "From tabletop on hands and knees, extend right arm forward and left leg straight back while keeping hips square to the floor.",
            safetyGuidance = "Place a folded towel under knees if sensitive; exhale as limbs lengthen.",
            targetMuscles = "Deep core, spinal erectors, glutes, shoulders",
            metValue = 2.8,
            equipment = "Exercise Mat"
        ),
        ExerciseItem(
            id = "ex_cat_cow_reach",
            name = "Standing Hip Hinge & Cat-Cow Stretch",
            category = "Mobility & Flexibility",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 45,
            restSec = 10,
            repsHint = "8–10 rhythmic cycles",
            instructions = "Hands on thighs just above knees, inhale as you gently lengthen chest forward, exhale as you round spine smoothly upward.",
            safetyGuidance = "Keep knees softly bent throughout; avoid sudden neck extension.",
            targetMuscles = "Spine, hamstrings, shoulders",
            metValue = 2.2
        ),
        ExerciseItem(
            id = "ex_bodyweight_squat",
            name = "Tempo Bodyweight Squat",
            category = "Strength",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationSec = 45,
            restSec = 20,
            repsHint = "12–16 reps (3s down)",
            instructions = "Feet shoulder-width apart, send hips back and down over three counts keeping chest proud, then drive through mid-foot to rise.",
            safetyGuidance = "Keep heels planted on the floor; reduce depth if hip or knee joints pinch.",
            targetMuscles = "Quads, glutes, adductors, core",
            metValue = 5.0
        ),
        ExerciseItem(
            id = "ex_reverse_lunge",
            name = "Alternating Reverse Lunge",
            category = "Strength",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationSec = 45,
            restSec = 20,
            repsHint = "10 reps per leg",
            instructions = "Step one leg comfortably backward, lower rear knee toward floor keeping front shin nearly vertical, then press back to standing.",
            safetyGuidance = "Keep torso upright and lightly graze a wall if balance waivers.",
            targetMuscles = "Glutes, quadriceps, calves",
            metValue = 5.2
        ),
        ExerciseItem(
            id = "ex_plank_shoulder_tap",
            name = "Forearm or High Plank Shoulder Taps",
            category = "Strength",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationSec = 40,
            restSec = 20,
            repsHint = "16 alternating taps",
            instructions = "Hold a solid high plank with feet hip-width apart; tap opposite shoulder slowly while keeping pelvis steady without swaying.",
            safetyGuidance = "Drop to knees anytime hips begin to sag or lower back feels strained.",
            targetMuscles = "Transverse abdominis, obliques, shoulders",
            metValue = 4.5,
            equipment = "Exercise Mat"
        ),
        ExerciseItem(
            id = "ex_pushup_standard",
            name = "Full or Knee-Supported Push-Up",
            category = "Strength",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationSec = 40,
            restSec = 25,
            repsHint = "8–15 clean reps",
            instructions = "Form a rigid line from head to heels (or knees), track elbows at ~45 degrees backward, lower chest near floor, and push evenly.",
            safetyGuidance = "Avoid flaring elbows straight out to ears; exhale during the press up.",
            targetMuscles = "Pectorals, triceps, anterior deltoids, core",
            metValue = 5.5,
            equipment = "Exercise Mat"
        ),
        ExerciseItem(
            id = "ex_step_jack",
            name = "Low-Impact Step Jacks",
            category = "Cardio & HIIT",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 45,
            restSec = 15,
            repsHint = "Brisk alternating steps",
            instructions = "Tap one foot out to the side while raising both arms overhead, return center, and alternate sides smoothly at an energizing rhythm.",
            safetyGuidance = "Zero jumping shock; bend knees slightly to absorb motion.",
            targetMuscles = "Shoulders, outer thighs, cardiovascular system",
            metValue = 4.4
        ),
        ExerciseItem(
            id = "ex_mountain_climber",
            name = "Tempo Mountain Climbers",
            category = "Cardio & HIIT",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationSec = 35,
            restSec = 25,
            repsHint = "20–30 knee drives",
            instructions = "Start in a strong high plank with wrists stacked under shoulders; drive knees alternately toward chest without bouncing hips.",
            safetyGuidance = "Elevate hands onto a sturdy table edge if lower back tires.",
            targetMuscles = "Core, hip flexors, shoulders, cardio",
            metValue = 7.5
        ),
        ExerciseItem(
            id = "ex_skater_stride",
            name = "Athletic Lateral Skater Bounds",
            category = "Cardio & HIIT",
            difficulty = WorkoutDifficulty.ADVANCED,
            durationSec = 40,
            restSec = 20,
            repsHint = "16 lateral bounds",
            instructions = "Push laterally from one foot to land softly on the opposite leg, sweeping the trailing leg behind without touching down if steady.",
            safetyGuidance = "Ensure clear non-slip floor space; step laterally instead of bounding if joints feel stiff.",
            targetMuscles = "Glutes, outer hips, calves, agility",
            metValue = 8.0
        ),
        ExerciseItem(
            id = "ex_burpee_stepback",
            name = "Power Squat Thrust / Full Burpee",
            category = "Cardio & HIIT",
            difficulty = WorkoutDifficulty.ADVANCED,
            durationSec = 35,
            restSec = 25,
            repsHint = "8–12 crisp reps",
            instructions = "Squat down to plant palms firmly, jump or step feet to plank, snap feet forward outside hands, and stand or leap vertically.",
            safetyGuidance = "Stop immediately upon lightheadedness, chest pain, or joint pain.",
            targetMuscles = "Full body, cardiovascular conditioning",
            metValue = 8.8
        ),
        ExerciseItem(
            id = "ex_cadence_walk_stride",
            name = "Cadence Stride Pickups (Walk-Jog Intervals)",
            category = "Walking & Running",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationSec = 60,
            restSec = 20,
            repsHint = "High cadence quick steps",
            instructions = "Shorten stride slightly and aim for quick, light foot strikes beneath your center of mass while keeping posture tall.",
            safetyGuidance = "Stay hydrated and keep conversational breathing pace; ease to steady walk if breath gets ragged.",
            targetMuscles = "Legs, heart, aerobic endurance",
            metValue = 6.2
        ),
        ExerciseItem(
            id = "ex_box_breathing_cooldown",
            name = "4-4-6-2 Diaphragmatic Recovery Breathing",
            category = "Desk & Recovery",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 60,
            restSec = 10,
            repsHint = "5 calm breath cycles",
            instructions = "Inhale quietly through the nose for 4 seconds letting ribs expand, hold softly for 4, exhale slowly for 6, and pause 2 seconds.",
            safetyGuidance = "Skip breath holds and breathe normally if you ever feel dizzy or pregnant.",
            targetMuscles = "Diaphragm, nervous system down-regulation",
            metValue = 1.3
        )
    )

    val routines: List<WorkoutRoutine> = listOf(
        WorkoutRoutine(
            id = "rt_morning_activation",
            title = "Morning Joint Mobility & Energy",
            category = "Beginner",
            difficulty = WorkoutDifficulty.BEGINNER,
            description = "Gentle warm-up combining marching, mobility circles, spinal waves, and recovery breath.",
            emoji = "☀️",
            exercises = listOf(
                exercises.first { it.id == "ex_wrist_ankle_circles" },
                exercises.first { it.id == "ex_cat_cow_reach" },
                exercises.first { it.id == "ex_march_arm_swing" },
                exercises.first { it.id == "ex_bird_dog" },
                exercises.first { it.id == "ex_box_breathing_cooldown" }
            )
        ),
        WorkoutRoutine(
            id = "rt_metabolic_strength",
            title = "Full-Body Metabolic Strength",
            category = "Strength",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            description = "Compound bodyweight training targeting legs, push muscles, and deep core stability.",
            emoji = "💪",
            exercises = listOf(
                exercises.first { it.id == "ex_march_arm_swing" },
                exercises.first { it.id == "ex_bodyweight_squat" },
                exercises.first { it.id == "ex_pushup_standard" },
                exercises.first { it.id == "ex_reverse_lunge" },
                exercises.first { it.id == "ex_plank_shoulder_tap" },
                exercises.first { it.id == "ex_glute_bridge" }
            )
        ),
        WorkoutRoutine(
            id = "rt_hiit_cardioburn",
            title = "Cardio & HIIT Conditioning",
            category = "Cardio & HIIT",
            difficulty = WorkoutDifficulty.ADVANCED,
            description = "High-energy interval circuit balancing explosive effort with measured recovery.",
            emoji = "🔥",
            exercises = listOf(
                exercises.first { it.id == "ex_step_jack" },
                exercises.first { it.id == "ex_mountain_climber" },
                exercises.first { it.id == "ex_skater_stride" },
                exercises.first { it.id == "ex_burpee_stepback" },
                exercises.first { it.id == "ex_box_breathing_cooldown" }
            )
        ),
        WorkoutRoutine(
            id = "rt_desk_office_reset",
            title = "Desk & Office Posture Reset",
            category = "Desk & Recovery",
            difficulty = WorkoutDifficulty.BEGINNER,
            description = "Release neck stiffness, open tight shoulders, and wake up legs right beside your desk.",
            emoji = "🪑",
            exercises = listOf(
                exercises.first { it.id == "ex_seated_thoracic_twist" },
                exercises.first { it.id == "ex_wrist_ankle_circles" },
                exercises.first { it.id == "ex_wall_pushup" },
                exercises.first { it.id == "ex_chair_sit_stand" },
                exercises.first { it.id == "ex_box_breathing_cooldown" }
            )
        ),
        WorkoutRoutine(
            id = "rt_senior_joint_friendly",
            title = "Joint-Friendly Low-Impact Flow",
            category = "Low-Impact & Senior",
            difficulty = WorkoutDifficulty.BEGINNER,
            description = "Zero-jumping balance, leg strength, and shoulder care designed for gentle progression.",
            emoji = "🌿",
            exercises = listOf(
                exercises.first { it.id == "ex_wrist_ankle_circles" },
                exercises.first { it.id == "ex_chair_sit_stand" },
                exercises.first { it.id == "ex_wall_pushup" },
                exercises.first { it.id == "ex_step_jack" },
                exercises.first { it.id == "ex_box_breathing_cooldown" }
            )
        ),
        WorkoutRoutine(
            id = "rt_walk_run_prep",
            title = "Walk & Run Stride Prep",
            category = "Walking & Running",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            description = "Prepare ankles, hips, and aerobic cadence before or alongside an outdoor GPS walk/run.",
            emoji = "🏃",
            exercises = listOf(
                exercises.first { it.id == "ex_wrist_ankle_circles" },
                exercises.first { it.id == "ex_march_arm_swing" },
                exercises.first { it.id == "ex_cadence_walk_stride" },
                exercises.first { it.id == "ex_reverse_lunge" },
                exercises.first { it.id == "ex_glute_bridge" }
            )
        )
    )

    // Dedicated Yoga Pose Catalog covering all 10 categories
    val yogaPoses: List<YogaPose> = listOf(
        YogaPose(
            id = "yp_tadasana",
            sanskritName = "Tadasana",
            englishName = "Mountain Pose",
            category = "Beginner",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 40,
            restSec = 10,
            steps = listOf(
                "Stand with feet hip-width apart and weight balanced across heels and toe mounds.",
                "Soften knees slightly, engage thighs gently, and lengthen the crown of your head skyward.",
                "Relax shoulders down and turn palms softly forward."
            ),
            alignmentCue = "Stack ears over shoulders, shoulders over hips, and hips over ankles.",
            breathingCue = "Inhale slowly for 4 seconds lifting the ribcage; exhale for 4 seconds grounding through both feet.",
            beginnerModification = "Stand with heels resting near a wall for posture feedback.",
            precautions = "Widen stance slightly if you feel lightheaded or unsteady."
        ),
        YogaPose(
            id = "yp_marjaryasana_bitilasana",
            sanskritName = "Marjaryasana–Bitilasana",
            englishName = "Cat–Cow Spinal Flow",
            category = "Back & Posture",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 50,
            restSec = 10,
            steps = listOf(
                "Start on hands and knees with wrists directly beneath shoulders and knees under hips.",
                "Inhale: drop belly gently, widen collarbones, and lift gaze softly (Cow).",
                "Exhale: press palms into the mat, tuck tailbone, and round upper back (Cat)."
            ),
            alignmentCue = "Distribute motion evenly through the spine instead of hinging solely at the neck.",
            breathingCue = "Match every spinal extension to a full inhale and every flexion to a steady exhale.",
            beginnerModification = "Perform seated on a chair with hands resting on knees, or cushion knees with a folded blanket.",
            precautions = "Avoid extreme neck flexion or extension if you have cervical disc sensitivity."
        ),
        YogaPose(
            id = "yp_adho_mukha_svanasana",
            sanskritName = "Adho Mukha Svanasana",
            englishName = "Downward-Facing Dog",
            category = "Morning",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 45,
            restSec = 15,
            steps = listOf(
                "From tabletop, tuck toes under and lift hips up and back into an inverted V shape.",
                "Spread fingers wide, press firmly through index knuckle and thumb base.",
                "Pedal heels slowly left and right to ease calf and hamstring tightness."
            ),
            alignmentCue = "Prioritize a long, straight spine over straight legs—keep knees generously bent if needed.",
            breathingCue = "Take 5 deep nasal breaths expanding the side ribs.",
            beginnerModification = "Place hands on the seat of a sturdy chair or wall for Half Downward Dog.",
            precautions = "Skip prolonged inversions with uncontrolled high blood pressure, glaucoma, or wrist pain."
        ),
        YogaPose(
            id = "yp_bhujangasana",
            sanskritName = "Bhujangasana",
            englishName = "Gentle Cobra Pose",
            category = "Back & Posture",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 40,
            restSec = 15,
            steps = listOf(
                "Lie flat on your abdomen with tops of feet pressing lightly into the mat.",
                "Slide palms under shoulders with elbows hugging close to ribs.",
                "Inhale to lift chest a few inches using upper-back muscles without jamming into hands."
            ),
            alignmentCue = "Keep pubic bone grounded and lengthen sternum forward rather than crunching the lower back.",
            breathingCue = "Inhale softly as chest opens; hold with slow smooth nasal breathing.",
            beginnerModification = "Rest on forearms (Sphinx Pose) for lighter lumbar compression.",
            precautions = "Avoid if recovering from abdominal surgery, acute back spasm, or pregnancy."
        ),
        YogaPose(
            id = "yp_vrikshasana",
            sanskritName = "Vrikshasana",
            englishName = "Tree Balance Pose",
            category = "Balance",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 45,
            restSec = 15,
            steps = listOf(
                "Shift weight steadily into your left foot and place right foot against ankle or inner calf.",
                "Keep standing hip stacked cleanly rather than jutting outward.",
                "Bring palms together at heart center and fix gaze softly on an unmoving spot ahead."
            ),
            alignmentCue = "NEVER press the lifted foot sideways directly against your standing knee joint.",
            breathingCue = "Steady, unhurried breaths help stabilize micro-adjustments in the ankle.",
            beginnerModification = "Keep big toes touching the floor as a kickstand, or keep one hand lightly touching a wall.",
            precautions = "Switch sides halfway through; exit smoothly if vertigo occurs."
        ),
        YogaPose(
            id = "yp_virabhadrasana_2",
            sanskritName = "Virabhadrasana II",
            englishName = "Warrior II",
            category = "Strength",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationSec = 45,
            restSec = 15,
            steps = listOf(
                "Step feet wide apart, turn right toes forward and angle back heel slightly outward.",
                "Bend right knee directly above right ankle while keeping outer edge of back foot anchored.",
                "Extend arms out at shoulder height and gaze gently over right fingertips."
            ),
            alignmentCue = "Draw front knee slightly toward pinky toe so it stays aligned over the ankle.",
            breathingCue = "Inhale to broaden collarbones; exhale to soften shoulders down.",
            beginnerModification = "Shorten stance width and keep bend shallower.",
            precautions = "Avoid deep knee bend if experiencing acute meniscus or patellar soreness."
        ),
        YogaPose(
            id = "yp_setu_bandhasana",
            sanskritName = "Setu Bandhasana",
            englishName = "Supported Bridge Pose",
            category = "Recovery & Breathing",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 50,
            restSec = 15,
            steps = listOf(
                "Lie flat on your back with knees bent, heels hip-width apart close to glutes.",
                "Press feet evenly downward as you raise hips gently without straining the neck.",
                "Keep chin slightly lifted away from chest so the airway stays open."
            ),
            alignmentCue = "Keep thighs parallel—imagine gently holding a small cushion between your knees.",
            breathingCue = "Slow belly breaths lifting on inhales and softening ribs on exhales.",
            beginnerModification = "Slide a folded towel or yoga block under your sacrum for a restorative supported bridge.",
            precautions = "Do not turn your head side-to-side while weight rests across the shoulders and neck."
        ),
        YogaPose(
            id = "yp_paschimottanasana",
            sanskritName = "Paschimottanasana",
            englishName = "Seated Forward Fold (Soft Knee)",
            category = "Flexibility",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationSec = 50,
            restSec = 10,
            steps = listOf(
                "Sit tall with legs extended forward, flexing toes gently upward.",
                "Bend knees generously enough to hinge forward cleanly from hip creases rather than rounding lower back.",
                "Rest hands comfortably on shins, ankles, or a strap."
            ),
            alignmentCue = "Reach crown forward toward toes rather than pulling nose down toward knees.",
            breathingCue = "Inhale to lengthen spine; exhale gently into the stretch without bouncing.",
            beginnerModification = "Sit on the edge of a folded blanket and keep knees distinctly bent.",
            precautions = "Avoid deep forward folding with acute sciatica flare-ups or lumbar disc herniation."
        ),
        YogaPose(
            id = "yp_balasana",
            sanskritName = "Balasana",
            englishName = "Child's Pose",
            category = "Stress Relief",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 60,
            restSec = 10,
            steps = listOf(
                "Kneel with big toes touching and knees separated comfortably wide.",
                "Walk hands forward on the mat and rest forehead softly on the floor or stacked fists.",
                "Let hips settle back toward heels while relaxing shoulders."
            ),
            alignmentCue = "Support forehead on a pillow or block if hips lift steeply away from heels.",
            breathingCue = "Breathe into the back ribs, lengthening each exhale to calm heart rate.",
            beginnerModification = "Place a rolled towel behind knees or practice seated forward lean resting forearms on thighs.",
            precautions = "Use cushions under shins or skip deep knee flexion if knee joints feel pinched."
        ),
        YogaPose(
            id = "yp_viparita_karani",
            sanskritName = "Viparita Karani",
            englishName = "Legs-Up-the-Wall Rest",
            category = "Evening Relaxation",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 75,
            restSec = 10,
            steps = listOf(
                "Sit sideways beside a clear wall, swing legs gently upward as you lower your back onto the mat.",
                "Rest calves and heels softly against the wall with arms relaxed out to sides, palms up.",
                "Close eyes lightly and let face, jaw, and belly unwind."
            ),
            alignmentCue = "Scinch hips a few inches back from the wall if hamstrings feel pulled tight.",
            breathingCue = "Inhale 4 seconds, exhale 6 seconds—zero effort, allowing passive venous relaxation.",
            beginnerModification = "Rest calves horizontally across the seat of a sofa or sturdy chair (90/90 rest).",
            precautions = "Avoid prolonged inversion with glaucoma, severe uncontrolled hypertension, or neck discomfort; roll sideways slowly to exit."
        ),
        YogaPose(
            id = "yp_anulom_vilom",
            sanskritName = "Nadi Shodhana",
            englishName = "Guided Alternate Nostril Breath",
            category = "Recovery & Breathing",
            difficulty = WorkoutDifficulty.BEGINNER,
            durationSec = 60,
            restSec = 10,
            steps = listOf(
                "Sit comfortably upright with spine long and shoulders relaxed.",
                "Close right nostril gently with thumb, inhale slowly through left nostril for 4 counts.",
                "Seal left nostril with ring finger, release thumb, and exhale softly through right nostril for 5 counts, then reverse."
            ),
            alignmentCue = "Sit on a pillow if hips tighten; keep head centered without tilting toward hand.",
            breathingCue = "Keep airflow whisper-quiet and smooth—never force breath retention.",
            beginnerModification = "Practice simple slow nasal breathing with hands resting on lap if nasal passages feel congested.",
            precautions = "Stop and breathe naturally immediately if you notice lightheadedness."
        )
    )

    val yogaSequences: List<YogaSequence> = listOf(
        YogaSequence(
            id = "ys_morning_energy",
            title = "Morning Awakening Yoga",
            category = "Morning",
            difficulty = WorkoutDifficulty.BEGINNER,
            focusNote = "Gentle spine lubrication, posture grounding, and steady morning alertness.",
            emoji = "🌅",
            poses = listOf(
                yogaPoses.first { it.id == "yp_tadasana" },
                yogaPoses.first { it.id == "yp_marjaryasana_bitilasana" },
                yogaPoses.first { it.id == "yp_adho_mukha_svanasana" },
                yogaPoses.first { it.id == "yp_bhujangasana" },
                yogaPoses.first { it.id == "yp_vrikshasana" }
            )
        ),
        YogaSequence(
            id = "ys_back_posture",
            title = "Back, Neck & Posture Relief",
            category = "Back & Posture",
            difficulty = WorkoutDifficulty.BEGINNER,
            focusNote = "Counteracts prolonged sitting and screen hunch without aggressive spinal loading.",
            emoji = "🧘",
            poses = listOf(
                yogaPoses.first { it.id == "yp_marjaryasana_bitilasana" },
                yogaPoses.first { it.id == "yp_bhujangasana" },
                yogaPoses.first { it.id == "yp_setu_bandhasana" },
                yogaPoses.first { it.id == "yp_balasana" }
            )
        ),
        YogaSequence(
            id = "ys_strength_balance",
            title = "Yoga Strength & Balance",
            category = "Strength",
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            focusNote = "Single-leg ankle stability, lower-body endurance, and shoulder openness.",
            emoji = "⚖️",
            poses = listOf(
                yogaPoses.first { it.id == "yp_tadasana" },
                yogaPoses.first { it.id == "yp_adho_mukha_svanasana" },
                yogaPoses.first { it.id == "yp_virabhadrasana_2" },
                yogaPoses.first { it.id == "yp_vrikshasana" },
                yogaPoses.first { it.id == "yp_paschimottanasana" }
            )
        ),
        YogaSequence(
            id = "ys_evening_calm",
            title = "Evening Downshift & Breath",
            category = "Evening Relaxation",
            difficulty = WorkoutDifficulty.BEGINNER,
            focusNote = "Calms evening tension with longer exhales and supported restorative postures.",
            emoji = "🌙",
            poses = listOf(
                yogaPoses.first { it.id == "yp_paschimottanasana" },
                yogaPoses.first { it.id == "yp_balasana" },
                yogaPoses.first { it.id == "yp_viparita_karani" },
                yogaPoses.first { it.id == "yp_anulom_vilom" }
            )
        )
    )
}
