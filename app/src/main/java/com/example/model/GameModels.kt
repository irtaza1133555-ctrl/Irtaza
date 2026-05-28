package com.example.model

enum class WeatherType(
    val title: String,
    val description: String,
    val colorHex: String,
    val hazardMultiplier: Float // High means dangerous
) {
    SUNNY("Clear Sky", "Optimal foraging and looting. Low threat level.", "#00FF66", 1.0f),
    HEAVY_RAIN("Downpour", "Poor visibility. Reduced success chance, but easier to stealth past guards.", "#33A1FF", 1.2f),
    FOGGY("Dense Fog", "Very low sight. Sneak actions get bonus success, scavenging yields fewer electronics.", "#A0A0A0", 1.1f),
    SEVERE_STORM("Thunderstorm", "Lightning hazards. High risk of safehouse structural leak. Stay indoors!", "#FF3366", 1.5f),
    ACID_RAIN("Acid Rain", "Toxic rain. Standing outside drains health steadily unless equipped with gas mask or armor.", "#BCFF33", 1.8f),
    HEATWAVE("Solar Flare", "Intense heat waves. Hydration drains twice as fast.", "#FF8033", 1.4f)
}

data class PlayerState(
    val health: Int = 100,
    val maxHealth: Int = 100,
    val hunger: Int = 100,
    val hydration: Int = 100,
    val level: Int = 1,
    val exp: Int = 0,
    val cash: Int = 500,
    val currentLocation: String = "Oasis Strip",
    val equippedArmor: String = "None",
    val hasGasMask: Boolean = false,
    val hasLockpick: Boolean = false,
    val hasShotgun: Boolean = false
) {
    val healthPercent: Float get() = health.toFloat() / maxHealth.toFloat()
    val hungerPercent: Float get() = hunger.toFloat() / 100f
    val hydrationPercent: Float get() = hydration.toFloat() / 100f
}

data class InventoryItem(
    val id: String,
    val name: String,
    val count: Int,
    val category: String, // "Resource", "Tool", "Weapon", "Consumable"
    val description: String,
    val iconName: String
)

data class BaseFacility(
    val id: String,
    val name: String,
    val level: Int,
    val maxLevel: Int = 5,
    val description: String,
    val costWood: Int,
    val costMetal: Int,
    val costComponents: Int,
    val currentProductionRate: String // e.g. "3 Metal / min"
)

data class Friend(
    val id: String,
    val name: String,
    val level: Int,
    val status: String, // "Ready", "Hired", "Scavenging", "Idle"
    val ratePerHour: Int, // Crew hire cost
    val role: String, // "Driver", "Gunman", "Hacker", "Muscle"
    val isOnline: Boolean,
    val isHired: Boolean = false
)

data class ChatRoomMessage(
    val sender: String,
    val text: String,
    val timestamp: String,
    val isSystem: Boolean = false,
    val isUser: Boolean = false
)

data class HeistMission(
    val id: String,
    val name: String,
    val description: String,
    val location: String,
    val dangerLevel: String, // "Low", "Medium", "High", "Extreme"
    val healthRisk: Int,
    val cashReward: Int,
    val expReward: Int,
    val resourcesReward: List<Pair<String, Int>>,
    val requiredTool: String? = null
)

data class HistoricalLog(
    val message: String,
    val type: LogType, // "EXPLORATION", "CRAFTING", "WEATHER", "MULTIPLAYER", "BASE"
    val timestamp: String
)

enum class LogType {
    EXPLORATION, CRAFTING, WEATHER, MULTIPLAYER, BASE, INFO
}

data class CraftingRecipe(
    val id: String,
    val resultName: String,
    val category: String,
    val description: String,
    val ingredients: Map<String, Int>, // item_id to quantity
    val yieldCount: Int = 1
)
