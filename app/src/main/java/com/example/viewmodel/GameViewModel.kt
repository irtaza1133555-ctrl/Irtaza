package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GameNarrationRepository
import com.example.api.NarrationResult
import com.example.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class GameViewModel : ViewModel() {

    private val _playerState = MutableStateFlow(PlayerState())
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _inventory = MutableStateFlow<List<InventoryItem>>(emptyList())
    val inventory: StateFlow<List<InventoryItem>> = _inventory.asStateFlow()

    private val _facilities = MutableStateFlow<List<BaseFacility>>(emptyList())
    val facilities: StateFlow<List<BaseFacility>> = _facilities.asStateFlow()

    private val _friends = MutableStateFlow<List<Friend>>(emptyList())
    val friends: StateFlow<List<Friend>> = _friends.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatRoomMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatRoomMessage>> = _chatMessages.asStateFlow()

    private val _activeWeather = MutableStateFlow(WeatherType.SUNNY)
    val activeWeather: StateFlow<WeatherType> = _activeWeather.asStateFlow()

    private val _activityLogs = MutableStateFlow<List<HistoricalLog>>(emptyList())
    val activityLogs: StateFlow<List<HistoricalLog>> = _activityLogs.asStateFlow()

    private val _isActionLoading = MutableStateFlow(false)
    val isActionLoading: StateFlow<Boolean> = _isActionLoading.asStateFlow()

    private val _currentNarration = MutableStateFlow<NarrationResult?>(null)
    val currentNarration: StateFlow<NarrationResult?> = _currentNarration.asStateFlow()

    private val _gameStateMessage = MutableStateFlow<String>("")
    val gameStateMessage: StateFlow<String> = _gameStateMessage.asStateFlow()

    // Crafting Recipes
    val recipes = listOf(
        CraftingRecipe("medkit", "Field Medkit", "Consumable", "Restores 50 Health and some nourishment.", mapOf("wood" to 2, "components" to 1)),
        CraftingRecipe("lockpick", "Lockpick Kit", "Tool", "Allows quiet entries. Unlocks Downtown luxury safes.", mapOf("metal" to 4, "components" to 2)),
        CraftingRecipe("shotgun", "Makeshift Shotgun", "Weapon", "Lethal firepower. Permanently reduces heist health risks.", mapOf("metal" to 8, "components" to 5)),
        CraftingRecipe("armor", "Tactical Armor", "Weapon", "High-grade lining. Drastically mitigates shootout damage.", mapOf("metal" to 10, "components" to 8))
    )

    private val rand = Random(System.currentTimeMillis())

    init {
        initializeGame()
        startGameLoops()
    }

    private fun initializeGame() {
        // Initial inventory setup
        val initInv = listOf(
            InventoryItem("wood", "Industrial Timber", 8, "Resource", "Raw wood scavenged from crates and structures.", "ic_wood"),
            InventoryItem("metal", "Scrap Metal plating", 6, "Resource", "Dense parts used for armor reinforcement and triggers.", "ic_metal"),
            InventoryItem("components", "Micro Components", 4, "Resource", "Fuses, wires and boards needed for electronics and gunsmithing.", "ic_components"),
            InventoryItem("herbs", "Botanical Herbs", 3, "Resource", "Wild forest growth used to brew emergency medicine.", "ic_herbs"),
            InventoryItem("medkit", "Field Medkit", 1, "Consumable", "Pre-packed pharmaceutical bandages and stimulants.", "ic_medkit")
        )
        _inventory.value = initInv

        // Initial base facilities setup
        val initFac = listOf(
            BaseFacility("solar", "Solar Array Hub", 1, 5, "Harnesses ambient radiation to feed backup batteries.", 4, 6, 4, "+$15 passive/cycle"),
            BaseFacility("recycler", "Scrap Sorter & Recycler", 0, 5, "Grinds junk into usable lumber and metallic filings.", 5, 5, 2, "Inactive (Not yet built)"),
            BaseFacility("gate", "Reinforced Safehouse Bastion", 0, 5, "Heavy metal bolts and security spikes to lock out hostiles.", 8, 8, 3, "Inactive (Not yet built)"),
            BaseFacility("garden", "Hydroponic Crop Beds", 0, 3, "Simulates solar soil beds to produce nourishing flora over time.", 6, 4, 3, "Inactive")
        )
        _facilities.value = initFac

        // Initial friends
        val initFriends = listOf(
            Friend("lester", "Lester_The_Brain", 5, "Ready", 250, "Hacker", true),
            Friend("franklin", "Franklin_F", 4, "Ready", 180, "Driver", true),
            Friend("trevor", "T-Rev_Ramped", 8, "Scavenging", 350, "Gunman", true),
            Friend("michael", "M_DeSanta", 6, "Idle", 300, "Gunman", false),
            Friend("chop", "Chop_K9", 2, "Ready", 75, "Muscle", true)
        )
        _friends.value = initFriends

        // Initial Chat Room Messages
        _chatMessages.value = listOf(
            ChatRoomMessage("Game Engine", "Welcome to Outlaw Survival RPG Multiplayer Network. Connection established.", getTimestamp(), isSystem = true),
            ChatRoomMessage("Lester_The_Brain", "Anyone up to hit the ATM hub in Downtown? I got the electronic keys.", getTimestamp()),
            ChatRoomMessage("Franklin_F", "I'm detailing my buffalo right now Lester, let's roll in 10.", getTimestamp())
        )

        // Initial Log
        addLog("Game Initialized. Set up safehouse base camp in Oasis Strip.", LogType.INFO)
    }

    private fun startGameLoops() {
        // Run passive generation loop: Every 30 seconds
        viewModelScope.launch {
            while (true) {
                delay(30000)
                processPassiveBaseYields()
            }
        }

        // Run weather dynamic simulation loop: Every 50 seconds
        viewModelScope.launch {
            while (true) {
                delay(50000)
                simulateWeatherCycle()
            }
        }

        // Run chat conversation sim loop: Every 12-18 seconds
        viewModelScope.launch {
            while (true) {
                delay((10000 + rand.nextInt(8000)).toLong())
                triggerSimulatedChat()
            }
        }
    }

    // --- Weather Logic ---
    private fun simulateWeatherCycle() {
        val weatherPool = WeatherType.values()
        val newWeather = weatherPool[rand.nextInt(weatherPool.size)]
        if (newWeather != _activeWeather.value) {
            _activeWeather.value = newWeather
            addLog("METEOROLOGICAL COMPASS changed: Weather is now ${newWeather.title}!", LogType.WEATHER)
            
            // Add alert message to system chat
            val chatAlert = when (newWeather) {
                WeatherType.SUNNY -> "Skies are clear, ready for heists! Safe roads ahead."
                WeatherType.HEAVY_RAIN -> "Downpour alert! Visibility drops, heists get easier sneak rolls."
                WeatherType.FOGGY -> "Thick smog and cold fog rolling in. Safe driving!"
                WeatherType.SEVERE_STORM -> "WARNING: High velocity Thunderstorm! Lightning hazards. Secure your Safehouses!"
                WeatherType.ACID_RAIN -> "ALERT: Acid rain falling. Health decays while outdoors without tactical protection!"
                WeatherType.HEATWAVE -> "SOLAR RADIATION ADVISORY: Heatwave peaks. Water drains super-fast."
            }
            addChatMessage("Weather-Service", "[DANGER LEVEL: ${newWeather.hazardMultiplier}x] $chatAlert", isSystem = true)
        }
    }

    // --- Passive Production Loop ---
    private fun processPassiveBaseYields() {
        var CashPassive = 0
        var woodGenerated = 0
        var metalGenerated = 0
        val gardenNourishment = 0

        _facilities.value.forEach { facility ->
            if (facility.level > 0) {
                when (facility.id) {
                    "solar" -> CashPassive += 15 * facility.level
                    "recycler" -> {
                        woodGenerated += 1 * facility.level
                        metalGenerated += 1 * facility.level
                    }
                    "garden" -> {
                        // Hydroponics restores minor Food reserves
                    }
                }
            }
        }

        if (CashPassive > 0 || woodGenerated > 0 || metalGenerated > 0) {
            _playerState.update { it.copy(cash = it.cash + CashPassive) }
            if (woodGenerated > 0) addInventoryCount("wood", woodGenerated)
            if (metalGenerated > 0) addInventoryCount("metal", metalGenerated)
            
            addLog(
                "Safehouse Output: Distributed +$$CashPassive Passive, +$woodGenerated Wood, +$metalGenerated Metal.",
                LogType.BASE
            )
        }
    }

    // --- Core Scavenge & Heist Actions ---
    fun runGameAction(actionType: String) {
        if (_isActionLoading.value) return
        
        val player = _playerState.value
        // Verify survival requirements before making physical moves!
        if (player.health <= 0) {
            _gameStateMessage.value = "CRITICAL METRIC: You are incapacitated! Trigger Emergency Med-Evac."
            return
        }

        _isActionLoading.value = true
        _gameStateMessage.value = "Exploring ${player.currentLocation}..."

        val crewHired = _friends.value.count { it.isHired }

        viewModelScope.launch {
            val result = GameNarrationRepository.conductAction(
                location = player.currentLocation,
                actionType = actionType,
                playerState = player,
                weather = _activeWeather.value,
                crewSize = crewHired
            )

            // Resolve Outcomes
            _currentNarration.value = result
            
            _playerState.update { current ->
                val newHealth = (current.health + result.healthChange).coerceIn(0, current.maxHealth)
                
                // Hunger & Hydration drains
                val weatherMultiplier = if (_activeWeather.value == WeatherType.HEATWAVE) 2 else 1
                val newHunger = (current.hunger + result.hungerChange).coerceIn(0, 100)
                val newHydration = (current.hydration + (result.hydrationChange * weatherMultiplier)).coerceIn(0, 100)

                // Exp Level-Up calculations
                val tentativeExp = current.exp + result.expChange
                var targetLevel = current.level
                var currentExp = tentativeExp
                val requiredExp = targetLevel * 120
                
                if (tentativeExp >= requiredExp) {
                    targetLevel += 1
                    currentExp -= requiredExp
                    addLog("LEVEL CLIMB: Promoted to Level $targetLevel! Health capacity expanded.", LogType.INFO)
                    addChatMessage("System", "SURVIVOR UPDATE: Player leveled up to Level $targetLevel!", isSystem = true)
                }

                current.copy(
                    cash = (current.cash + result.cashChange).coerceAtLeast(0),
                    health = newHealth,
                    hunger = newHunger,
                    hydration = newHydration,
                    level = targetLevel,
                    exp = currentExp
                )
            }

            // Apply resources increments
            if (result.woodChange > 0) addInventoryCount("wood", result.woodChange)
            if (result.metalChange > 0) addInventoryCount("metal", result.metalChange)
            if (result.componentsChange > 0) addInventoryCount("components", result.componentsChange)

            // Add narration notification to log
            addLog(
                "[Move Done] ${actionType.capitalize()} at ${player.currentLocation}: Cash ${if (result.cashChange >= 0) "+" else ""}${result.cashChange}, Health ${result.healthChange}%",
                if (actionType == "SCAVENGE") LogType.EXPLORATION else LogType.MULTIPLAYER
            )

            _isActionLoading.value = false
            _gameStateMessage.value = "Move completed: ${result.alertMessage}"
        }
    }

    // --- Survival Consumables Restoring Stats ---
    fun consumeItem(itemId: String) {
        val count = getItemCount(itemId)
        if (count <= 0) return

        when (itemId) {
            "medkit" -> {
                _playerState.update { it.copy(
                    health = (it.health + 50).coerceIn(0, it.maxHealth),
                    hunger = (it.hunger + 15).coerceIn(0, 100)
                ) }
            }
            "herbs" -> {
                _playerState.update { it.copy(
                    health = (it.health + 10).coerceIn(0, it.maxHealth),
                    hydration = (it.hydration + 5).coerceIn(0, 100)
                ) }
            }
        }
        addInventoryCount(itemId, -1)
        addLog("Consumed: $itemId from back-pack inventory. Requisite statistics replenished.", LogType.CRAFTING)
    }

    // Buy emergency rations using Cash directly inside Base
    fun buyRations() {
        if (_playerState.value.cash < 75) {
            _gameStateMessage.value = "INSUFFICIENT FUNDS: Energy fuel paste costs ${'$'}75 Cash."
            return
        }
        _playerState.update { it.copy(
            cash = it.cash - 75,
            hunger = (it.hunger + 40).coerceIn(0, 100),
            hydration = (it.hydration + 45).coerceIn(0, 100)
        ) }
        addLog("Nourished: Exchanged ${'$'}75 cash for tactical meals. Stats replenished.", LogType.INFO)
    }

    // Direct Med-Evac fallback if health hits 0
    fun triggerEmergencyRevive() {
        val currentCash = _playerState.value.cash
        val deductions = (currentCash * 0.15).toInt() // 15% hospital fee
        _playerState.update { it.copy(
            health = 75,
            hunger = 60,
            hydration = 60,
            cash = currentCash - deductions
        ) }
        _currentNarration.value = null
        addLog("MED-EVAC TRACER: Rushed by emergency airlift. Hospital billed ${'$'}$deductions. Re-stabilized.", LogType.INFO)
    }

    // --- Crafting Logic ---
    fun craftItem(recipe: CraftingRecipe) {
        // Double check ingredients
        var canCraft = true
        recipe.ingredients.forEach { (item, reqCount) ->
            if (getItemCount(item) < reqCount) {
                canCraft = false
            }
        }

        if (!canCraft) {
            _gameStateMessage.value = "CRAFT FAILURE: Insufficient raw components to form ${recipe.resultName}!"
            return
        }

        // Deduct materials
        recipe.ingredients.forEach { (item, reqCount) ->
            addInventoryCount(item, -reqCount)
        }

        // Apply Crafted tools markers
        _playerState.update { current ->
            when (recipe.id) {
                "lockpick" -> current.copy(hasLockpick = true)
                "shotgun" -> current.copy(hasShotgun = true)
                "armor" -> current.copy(equippedArmor = "Modular Tactical Vest")
                else -> current // Medkit falls under standard consumables counter instead
            }
        }

        if (recipe.id == "medkit") {
            addInventoryCount("medkit", recipe.yieldCount)
        }

        addLog("CRAFT SUCCESS: Compacted blueprints into '${recipe.resultName}'. Set active.", LogType.CRAFTING)
        _gameStateMessage.value = "Crafted: ${recipe.resultName}"
    }

    // --- Base Upgrade Logic ---
    fun upgradeFacility(facilityId: String) {
        val facility = _facilities.value.firstOrNull { it.id == facilityId } ?: return
        if (facility.level >= facility.maxLevel) return

        val costWood = facility.costWood * (facility.level + 1)
        val costMetal = facility.costMetal * (facility.level + 1)
        val costComp = facility.costComponents * (facility.level + 1)

        if (getItemCount("wood") < costWood || getItemCount("metal") < costMetal || getItemCount("components") < costComp) {
            _gameStateMessage.value = "BUILD BLOCKED: Upgrade requires: Wood($costWood), Metal($costMetal), Components($costComp)."
            return
        }

        // Deduct
        addInventoryCount("wood", -costWood)
        addInventoryCount("metal", -costMetal)
        addInventoryCount("components", -costComp)

        _facilities.value = _facilities.value.map { fac ->
            if (fac.id == facilityId) {
                val nextLevel = fac.level + 1
                val prodRate = when (fac.id) {
                    "solar" -> "+$${15 * nextLevel} production/cycle"
                    "recycler" -> "+$nextLevel Wood and Metal/cycle"
                    "gate" -> "Shields dynamic storm risks by ${nextLevel * 15}%"
                    "garden" -> "Locks passive health rate to +${nextLevel * 4}/cycle"
                    else -> "$nextLevel Production"
                }
                fac.copy(
                    level = nextLevel,
                    currentProductionRate = prodRate
                )
            } else fac
        }

        // Apply structural health or passive triggers if safehouse bastion changed
        addLog("BASE UPGRADED: Expanded facility '${facility.name}' to Level ${facility.level + 1}.", LogType.BASE)
    }

    // --- Friend Adding & Hiring ---
    fun addOnlineFriend(name: String, role: String) {
        if (name.isBlank()) return
        val sanitized = name.trim().replace("\\s".toRegex(), "_")
        
        // Add user friend to roster
        val fId = sanitized.lowercase()
        val newFriend = Friend(
            id = fId,
            name = sanitized,
            level = 1,
            status = "Ready",
            ratePerHour = 50 + rand.nextInt(80),
            role = role,
            isOnline = true
        )
        _friends.update { list -> list + newFriend }
        addLog("FRIEND ADDED: Successfully integrated $sanitized as tactical $role to your roster.", LogType.MULTIPLAYER)
        addChatMessage("System", "FRIEND NETWORK OUTFLOW: Added new contact $sanitized ($role)", isSystem = true)
    }

    fun hireFriendToCrew(friendId: String) {
        val friend = _friends.value.firstOrNull { it.id == friendId } ?: return
        val player = _playerState.value

        if (friend.isHired) {
            // Dismiss friend
            _friends.update { list ->
                list.map { if (it.id == friendId) it.copy(isHired = false, status = "Ready") else it }
            }
            addLog("CREW UPDATE: Dismissed contact ${friend.name} from tactical roster.", LogType.MULTIPLAYER)
            return
        }

        if (player.cash < friend.ratePerHour) {
            _gameStateMessage.value = "CASH EXHAUSTED: Hiring ${friend.name} requires ${'$'}${friend.ratePerHour} Outlay Cash."
            return
        }

        // Hire friend
        _playerState.update { it.copy(cash = it.cash - friend.ratePerHour) }
        _friends.update { list ->
            list.map { if (it.id == friendId) it.copy(isHired = true, status = "Hired") else it }
        }
        addLog("CREW ACQUIRED: Contracted ${friend.name} for tactical heist protection.", LogType.MULTIPLAYER)
        addChatMessage("Crew", "Yo, ready to hit some banks! I'm in the vehicle, let's drive.", isSystem = true)
    }

    // --- Travel Location System ---
    fun travelTo(locationName: String) {
        if (_playerState.value.health <= 0) return
        _playerState.update { it.copy(currentLocation = locationName) }
        addLog("TRAVEL CONFIRMED: Transported player navigator to $locationName.", LogType.EXPLORATION)
        _gameStateMessage.value = "Arrived at $locationName"
    }

    // --- Dynamic Simulated Chat Responses ---
    fun triggerUserChatMessage(userText: String) {
        if (userText.isBlank()) return
        
        // User Message
        _chatMessages.update { list -> list + ChatRoomMessage("You (Navigator)", userText, getTimestamp(), isUser = true) }

        viewModelScope.launch {
            delay(1000)
            // Pick a responder friend or generic player
            val randomSender = _friends.value.filter { it.isOnline }.randomOrNull()?.name ?: "GamerTagX"
            val responseText = when {
                userText.contains("weather", ignoreCase = true) || userText.contains("rain", ignoreCase = true) -> {
                    "The atmospheric forecast feels completely wild right now. ${_activeWeather.value.title} is locking down sectors."
                }
                userText.contains("heist", ignoreCase = true) || userText.contains("rob", ignoreCase = true) || userText.contains("cash", ignoreCase = true) -> {
                    "Downtown jewelry or the smuggler pier holds the absolute best loot! Hire muscle shooters, or you will get busted by cops."
                }
                userText.contains("craft", ignoreCase = true) || userText.contains("item", ignoreCase = true) -> {
                    "Go build the Scrap Sorter first! Inactive recyclers mean zero automatic wood or metal streams."
                }
                userText.contains("add me", ignoreCase = true) || userText.contains("friends", ignoreCase = true) -> {
                    "Added! Feel free to hire me anytime. My heist speed is top tier."
                }
                else -> {
                    val genericResponses = listOf(
                        "Sick base you got. We should trade spare components soon.",
                        "Are you hitting the docks? The security waves are crazy there today.",
                        "Looking for solid muscle for a heist, text me",
                        "Nice! I just hit Downtown for 450 cash! Barely escaped the grid lock.",
                        "Damn, acid rain is draining my shielding armor fast..."
                    )
                    genericResponses.random()
                }
            }

            _chatMessages.update { list -> list + ChatRoomMessage(randomSender, responseText, getTimestamp()) }
        }
    }

    private fun triggerSimulatedChat() {
        val users = _friends.value.map { it.name } + listOf("Ghost_X", "SlickVince", "Outlaw202", "Trevor_Rox", "SandyScavenger")
        val texts = listOf(
            "Heads up! Acid rain in Sandy Shores is burning right through vehicle tires.",
            "Lester, what's clean yield for a vault heist? I need cash for upgraded turrets.",
            "Docks on storm weather are basically impossible. Don't go there without Tactical Vests.",
            "Looking to trade 5 Metal scrap for micro components, ping me at Oasis Safehouse.",
            "Lol Franklin just cracked a corporate ATM and crashed his cruiser on the freeway, total wreck!",
            "Finally built my Level 3 Solar Array, absolute passive cash fountain.",
            "Need to craft some lockpicks fast, Downtown offices have been restocking safes.",
            "Is anyone else experiencing heavy fog? Safe stealth bonuses are high under this smog!"
        )

        _chatMessages.update { list -> 
            val updated = list + ChatRoomMessage(users.random(), texts.random(), getTimestamp())
            if (updated.size > 22) updated.drop(1) else updated
        }
    }

    // --- Helper Getters and Setters ---
    private fun addInventoryCount(id: String, count: Int) {
        _inventory.update { current ->
            var found = false
            val updated = current.map { item ->
                if (item.id == id) {
                    found = true
                    item.copy(count = (item.count + count).coerceAtLeast(0))
                } else item
            }
            if (found) updated else {
                // Register missing
                updated + InventoryItem(id, id.capitalize(), count.coerceAtLeast(0), "Resource", "Loose resources scavenged.", "ic_resource")
            }
        }
    }

    private fun getItemCount(id: String): Int {
        return _inventory.value.firstOrNull { it.id == id }?.count ?: 0
    }

    private fun addLog(message: String, type: LogType) {
        val newLog = HistoricalLog(message, type, getTimestamp())
        _activityLogs.update { list -> 
            val updated = listOf(newLog) + list
            if (updated.size > 25) updated.dropLast(1) else updated
        }
    }

    private fun addChatMessage(sender: String, text: String, isSystem: Boolean = false) {
        _chatMessages.update { list ->
            val updated = list + ChatRoomMessage(sender, text, getTimestamp(), isSystem = isSystem)
            if (updated.size > 22) updated.drop(1) else updated
        }
    }

    private fun getTimestamp(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }
}

// Simple Helper function for string capitalization
fun String.capitalize(): String = replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
