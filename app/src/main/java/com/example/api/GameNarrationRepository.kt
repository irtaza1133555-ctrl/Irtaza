package com.example.api

import com.example.BuildConfig
import com.example.model.LogType
import com.example.model.PlayerState
import com.example.model.WeatherType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class NarrationResult(
    val storyText: String,
    val cashChange: Int = 0,
    val woodChange: Int = 0,
    val metalChange: Int = 0,
    val componentsChange: Int = 0,
    val healthChange: Int = 0,
    val hungerChange: Int = 0,
    val hydrationChange: Int = 0,
    val expChange: Int = 10,
    val alertMessage: String = ""
)

object GameNarrationRepository {

    private const val DEFAULT_SYSTEM_INSTRUCTION = 
        "You are the dynamic Game Director for 'Outlaw Survival RPG', an open-world survival game modeled after GTA V. " +
        "Provide short, gripping, action-filled stories of the player's survival endeavors based on their location, action, " +
        "and the weather. Always append a reward token at the very end on a single line starting with 'REWARDS:' to dictate status changes."

    suspend fun conductAction(
        location: String,
        actionType: String, // "SCAVENGE" or "HEIST"
        playerState: PlayerState,
        weather: WeatherType,
        crewSize: Int = 0
    ): NarrationResult = withContext(Dispatchers.IO) {
        val isApiKeyValid = BuildConfig.GEMINI_API_KEY.isNotEmpty() && 
                BuildConfig.GEMINI_API_KEY != "MY_GEMINI_API_KEY" && 
                !BuildConfig.GEMINI_API_KEY.contains("PLACEHOLDER")

        if (!isApiKeyValid) {
            return@withContext generateOfflineOutcome(location, actionType, playerState, weather, crewSize)
        }

        val actionName = if (actionType == "SCAVENGE") "scavenge and scout the area" else "pull off a tactical heist/robbery"
        val prompt = """
            Generate an encounter narrative.
            Player is choosing to $actionName at the location '$location'.
            Current Weather condition is '${weather.title}' (${weather.description}).
            Player Status: Level ${playerState.level}, Health ${playerState.health}%, Cash $${playerState.cash}, Crew hired: $crewSize.
            Equipped Weapons/Gear: Shotgun=${playerState.hasShotgun}, Armor=${playerState.equippedArmor}, Lockpick=${playerState.hasLockpick}.
            
            Write exactly 2 paragraphs of thrilling, gritty, high-stakes narration about their encounter, the risks they ran, some GTA/survival action, and how it completed.
            
            At the VERY END, on a separate line, output the game mechanics outcome exactly in this format (no stars, no bullet points, just this single line):
            REWARDS: Cash=C, Wood=W, Metal=M, Components=K, HealthChange=H, HungerChange=HU, HydrationChange=HY, Exp=E
            
            Scale values standardly:
            - Scavenge rewards values: Cash (10 to 80), Wood/Metal/Components (0 to 4), HealthChange (-15 to 0 unless weather is severe, then -25 to -10), HungerChange (-15 to -8), HydrationChange (-18 to -10), Exp (10 to 25).
            - Heist rewards values (risky but higher payout!): Cash (150 to 450), Wood/Metal/Components (1 to 5), HealthChange (-35 to -5 due to guns/cops, significantly offset if shotgun/armor equipped!), HungerChange (-20 to -12), HydrationChange (-22 to -15), Exp (35 to 60).
            
            Keep the text immersive, matching GTA elements like rival gangs, corrupt cops, dusty badlands, neon corporate highrises, and survival tension!
        """.trimIndent()

        try {
            val content = Content(parts = listOf(Part(text = prompt)))
            val req = GenerateContentRequest(
                contents = listOf(content),
                systemInstruction = Content(parts = listOf(Part(text = DEFAULT_SYSTEM_INSTRUCTION))),
                generationConfig = GenerationConfig(temperature = 0.85f)
            )
            
            val response = RetrofitClient.service.generateContent(BuildConfig.GEMINI_API_KEY, req)
            val generatedText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            
            if (generatedText != null) {
                parseNarrationOutput(generatedText)
            } else {
                generateOfflineOutcome(location, actionType, playerState, weather, crewSize, "Gemini returned empty candidate. Running fallback simulation.")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            generateOfflineOutcome(location, actionType, playerState, weather, crewSize, "Simulated via local reactor (${e.localizedMessage ?: "Network Err"})")
        }
    }

    private fun parseNarrationOutput(rawText: String): NarrationResult {
        val lines = rawText.split("\n").map { it.trim() }
        val rewardsLine = lines.firstOrNull { it.startsWith("REWARDS:", ignoreCase = true) }
        
        // Clean story text by stripping the REWARDS line
        val storyText = rawText.substringBeforeLast("REWARDS:").trim()

        if (rewardsLine != null) {
            try {
                val cleanLine = rewardsLine.substringAfter("REWARDS:", "").trim()
                val pairs = cleanLine.split(",")
                    .map { it.split("=") }
                    .associate { it[0].trim().lowercase() to it[1].trim() }

                val cash = pairs["cash"]?.toIntOrNull() ?: 0
                val wood = pairs["wood"]?.toIntOrNull() ?: 0
                val metal = pairs["metal"]?.toIntOrNull() ?: 0
                val components = pairs["components"]?.toIntOrNull() ?: 0
                val health = pairs["healthchange"]?.toIntOrNull() ?: 0
                val hunger = pairs["hungerchange"]?.toIntOrNull() ?: -10
                val hydration = pairs["hydrationchange"]?.toIntOrNull() ?: -12
                val exp = pairs["exp"]?.toIntOrNull() ?: 15

                return NarrationResult(
                    storyText = storyText,
                    cashChange = cash,
                    woodChange = wood,
                    metalChange = metal,
                    componentsChange = components,
                    healthChange = health,
                    hungerChange = hunger,
                    hydrationChange = hydration,
                    expChange = exp,
                    alertMessage = "AI-Driven Narration active. Rewards processed."
                )
            } catch (e: Exception) {
                // Parsing failed, build default
            }
        }

        return NarrationResult(
            storyText = rawText,
            expChange = 15,
            alertMessage = "Narration parsed mechanically (Rewards fallback applied)."
        )
    }

    private fun generateOfflineOutcome(
        location: String,
        actionType: String,
        playerState: PlayerState,
        weather: WeatherType,
        crewSize: Int,
        noteMessage: String = "Playing Offline (Enter Gemini API Key in secrets to unlock dynamic AI stories)"
    ): NarrationResult {
        val rand = Random(System.currentTimeMillis())
        val weatherPenalty = weather.hazardMultiplier
        
        val storyText: String
        var cash = 0
        var wood = 0
        var metal = 0
        val components: Int
        var health = 0
        var hunger = 0
        var hydration = 0
        var exp = 10

        if (actionType == "SCAVENGE") {
            hunger = -(8 + rand.nextInt(8))
            hydration = -(10 + rand.nextInt(8))
            
            when (location) {
                "Downtown" -> {
                    storyText = "Sneaking through the back alleys of Downtown, you dodge a passing police cruiser flashing its sirens. You sift through an abandoned tech storefront and find valuable parts. The cold city rain sops your boots, but you secure clean components."
                    cash = 40 + rand.nextInt(50)
                    wood = rand.nextInt(2)
                    metal = rand.nextInt(2)
                    components = 1 + rand.nextInt(3)
                    health = if (weather == WeatherType.ACID_RAIN) -15 else -rand.nextInt(5)
                    exp = 15
                }
                "Sandy Shores" -> {
                    storyText = "You scavenge the windblown sun-scorched airfields of Sandy Shores. Crates of scrap are piled up in an industrial metal graveyard. Digging beneath rusted auto parts, you haul away salvage. The weather makes transport painstaking but rewarding."
                    cash = 10 + rand.nextInt(25)
                    wood = 2 + rand.nextInt(4)
                    metal = 1 + rand.nextInt(3)
                    components = rand.nextInt(2)
                    health = if (weather == WeatherType.SEVERE_STORM) -20 else -rand.nextInt(8)
                    exp = 12
                }
                "Industrial Port" -> {
                    storyText = "Locked shipping crates line the docks of the Industrial Port. You use the dark shadows to pry open a supply container. Inside you unearth dense reinforcement plates and custom electronic parts. A pack of local wild dogs bay in the distance, but you extract cleanly."
                    cash = 30 + rand.nextInt(40)
                    wood = rand.nextInt(2)
                    metal = 2 + rand.nextInt(3)
                    components = 1 + rand.nextInt(2)
                    health = -rand.nextInt(10)
                    exp = 18
                }
                "Safehouse Base" -> {
                    storyText = "You take some downtime inside your safehouse. You barricade the doors, filter your supply containers, and repair critical structural pillars. Taking off your combat boots, you drink some stored pure water and rest your nerves."
                    cash = 0
                    wood = 0
                    metal = 0
                    components = 0
                    health = 20 // Restores health!
                    hunger = -5
                    hydration = 5
                    exp = 5
                }
                else -> {
                    storyText = "You scout around the outer dust roads. You pack some basic metal fittings and leftover structural timber into your bag before returning."
                    cash = 20
                    wood = 1
                    metal = 1
                    components = 0
                }
            }
        } else {
            // HEIST
            hunger = -(15 + rand.nextInt(10))
            hydration = -(18 + rand.nextInt(10))
            exp = 40

            // Apply gear modifiers to reduce risk!
            val combatModifier = (if (playerState.hasShotgun) 25 else 0) + (if (playerState.equippedArmor != "None") 15 else 0) + (crewSize * 10)
            val successChance = 45 + combatModifier
            val isSuccess = rand.nextInt(100) < successChance

            when (location) {
                "Downtown" -> {
                    if (isSuccess) {
                        storyText = "Operation Goldrush: You and your crew execute a flawless jewelry store grab. Your lockpick lets you pop the safe, sliding gold bars into your tactical pack. You punch through the high-rise exit, escaping in a stolen neon street racer just as police sirens wail in the background."
                        cash = 250 + rand.nextInt(300)
                        components = 1 + rand.nextInt(2)
                        health = -rand.nextInt(15)
                    } else {
                        storyText = "Operation Goldrush Failed: A security tripwire triggers immediately. Guards open fire and bullets graze your shoulder. You are forced to trigger a smoke grenade and scramble out the ventilation shaft empty-handed, taking heavy heavy hits."
                        cash = 0
                        components = 0
                        health = -40 + (combatModifier / 2)
                    }
                }
                "Sandy Shores" -> {
                    if (isSuccess) {
                        storyText = "Operation Fuel Hijack: You catch a military logistics supply truck traveling down Route 68. Pulling alongside with a roar of engines, you boards the trailer, hijack the cargo, and take full crates of components and ammo, driving off into an oasis dust storm."
                        cash = 180 + rand.nextInt(220)
                        metal = 2 + rand.nextInt(3)
                        components = 2 + rand.nextInt(3)
                        health = -rand.nextInt(20)
                    } else {
                        storyText = "Operation Fuel Hijack Failed: The logistics driver slams the brakes, causing your vehicle to spin out into rocky debris. The crew receives gunshot wounds. You barely escape on foot, leaving your transport ruined."
                        cash = 0
                        metal = 0
                        components = 0
                        health = -50 + (combatModifier / 2)
                    }
                }
                "Industrial Port" -> {
                    if (isSuccess) {
                        storyText = "Operation Dockside Smuggle: You slip past corporate freight sensors to grab a military cargo pallet. With a driver standing by in a speedboat, you slice the lock and transfer heavy containers of cash and electronics directly, escaping into open dark water."
                        cash = 300 + rand.nextInt(250)
                        metal = 1 + rand.nextInt(2)
                        components = 3 + rand.nextInt(3)
                        health = -rand.nextInt(25)
                    } else {
                        storyText = "Operation Dockside Smuggle Failed: Dock surveillance drone locks onto your position. Armored port enforcers corner you. A bloody gunfight erupts on Pier 400. You break out, but your gear is shredded and you suffer major gunshot trauma."
                        cash = 0
                        metal = 0
                        components = 0
                        health = -60 + (combatModifier / 2)
                    }
                }
                else -> {
                    storyText = "You raid a minor street deal. Cash was light, but you made it out."
                    cash = 100
                    components = 1
                    health = -10
                }
            }
        }

        // Apply weather difficulty modifiers to health outcomes
        val survivalInjuryVal = (health * weatherPenalty).toInt()

        return NarrationResult(
            storyText = storyText,
            cashChange = cash,
            woodChange = wood,
            metalChange = metal,
            componentsChange = components,
            healthChange = survivalInjuryVal,
            hungerChange = hunger,
            hydrationChange = hydration,
            expChange = exp,
            alertMessage = noteMessage
        )
    }
}
