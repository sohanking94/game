package com.example.model

import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    fun distXZ(other: Vec3): Float {
        val dx = x - other.x
        val dz = z - other.z
        return sqrt(dx * dx + dz * dz)
    }

    fun distXZ(ox: Float, oz: Float): Float {
        val dx = x - ox
        val dz = z - oz
        return sqrt(dx * dx + dz * dz)
    }
}

enum class District(val title: String) {
    DOWNTOWN("Downtown City"),
    RESIDENTIAL("City Heights"),
    COMMERCIAL("Metro Plaza"),
    AIRPORT_TRANSIT("Transit & Airport"),
    RIVERSIDE("Padma Waterfront"),
    VILLAGE("Shonar Village"),
    FARMLAND("Emerald Paddies"),
    MARKET("Village Bazaar"),
}

enum class WeatherType(val label: String) {
    CLEAR("Clear"),
    CLOUDY("Cloudy"),
    RAIN("Rain"),
    STORM("Storm"),
    FOG("Fog"),
}

enum class Season(val label: String) {
    SPRING("Spring"),
    SUMMER("Summer"),
    MONSOON("Monsoon"),
    WINTER("Winter"),
}

enum class GraphicsQuality(val label: String, val drawDistance: Float, val showProps: Boolean, val rainCount: Int) {
    LOW("Low", 120f, false, 60),
    MEDIUM("Medium", 185f, true, 140),
    HIGH("High", 260f, true, 240),
}

enum class CameraMode(val label: String) {
    THIRD_PERSON("3P"),
    FIRST_PERSON("1P"),
}

enum class VehicleType(
    val displayName: String,
    val price: Int,
    val maxSpeed: Float,
    val accel: Float,
    val turnRate: Float,
    val length: Float,
    val width: Float,
    val height: Float,
    val maxFuel: Float,
    val isEmergency: Boolean = false,
) {
    SPORTS("Apex GT Sports", 18000, 38f, 22f, 2.3f, 4.4f, 2.0f, 1.25f, 100f),
    SEDAN("Civic Sedan", 7500, 26f, 14f, 2.0f, 4.3f, 1.9f, 1.45f, 100f),
    SUV("Highland SUV", 12000, 27f, 15f, 1.85f, 4.6f, 2.1f, 1.85f, 120f),
    TRUCK("Cargo Truck", 15000, 20f, 9f, 1.45f, 6.2f, 2.35f, 2.7f, 160f),
    BUS("Metro City Bus", 22000, 19f, 8f, 1.25f, 8.2f, 2.5f, 2.95f, 200f),
    MOTORCYCLE("Street Moto", 3800, 33f, 24f, 2.7f, 2.2f, 0.85f, 1.15f, 55f),
    BICYCLE("Village Cycle", 450, 12f, 9f, 2.9f, 1.8f, 0.65f, 1.1f, 100f),
    POLICE("Police Cruiser", 24000, 34f, 20f, 2.2f, 4.5f, 2.0f, 1.55f, 110f, true),
    AMBULANCE("City Ambulance", 25000, 28f, 14f, 1.8f, 5.4f, 2.2f, 2.35f, 130f, true),
}

enum class BuildingType(val label: String, val enterable: Boolean = false, val interiorKind: InteriorKind? = null) {
    SKYSCRAPER("Skyscraper"),
    APARTMENT("Residential Tower"),
    HOUSE("City House", true, InteriorKind.HOUSE),
    MALL("Shopping Mall", true, InteriorKind.SHOP),
    SUPERMARKET("Supermarket", true, InteriorKind.SHOP),
    HOSPITAL("City Hospital", true, InteriorKind.HOSPITAL),
    SCHOOL("School & College", true, InteriorKind.SCHOOL),
    RESTAURANT("Padma Restaurant", true, InteriorKind.RESTAURANT),
    BANK("National Bank", true, InteriorKind.BANK),
    POLICE_STATION("Police Station"),
    FIRE_STATION("Fire Station"),
    BUS_STATION("Bus Terminal"),
    RAILWAY_STATION("Railway Station"),
    AIRPORT("Airport Terminal"),
    GARAGE("Auto Garage", true, InteriorKind.GARAGE),
    HOTEL("Grand Hotel", true, InteriorKind.HOTEL),
    GYM("Fitness Gym"),
    VILLAGE_HOUSE("Village Home", true, InteriorKind.HOUSE),
    TEA_STALL("Cha Dokan", true, InteriorKind.RESTAURANT),
    MARKET_STALL("Bazaar Stall", true, InteriorKind.SHOP),
    MOSQUE("Shonar Mosque"),
    FARM_BARN("Farm Barn"),
}

enum class InteriorKind(val title: String) {
    HOUSE("Modern Home Interior"),
    SHOP("Supermarket & Shop"),
    RESTAURANT("Restaurant & Tea Cafe"),
    HOSPITAL("Hospital Clinic"),
    SCHOOL("Classroom Hall"),
    BANK("Bank Lobby & ATM"),
    GARAGE("Auto Repair Garage"),
    HOTEL("Hotel Lobby Suite"),
}

enum class NpcRole(val title: String) {
    CITIZEN("Resident"),
    SHOPKEEPER("Shopkeeper"),
    DOCTOR("Doctor"),
    TEACHER("Teacher"),
    FARMER("Farmer"),
    DRIVER("Driver"),
    POLICE("Traffic Police"),
    WORKER("Worker"),
    CHILD("Child"),
    ELDER("Elder"),
    MECHANIC("Mechanic"),
    CHEF("Chef"),
}

enum class NpcState {
    IDLE,
    WALKING,
    WORKING,
    TALKING,
    SHOPPING,
    RESTING,
    REACTING,
}

enum class JobType(
    val title: String,
    val basePay: Int,
    val description: String,
    val locationName: String,
    val x: Float,
    val z: Float,
    val checkpoints: Int,
) {
    TAXI("Taxi Driver", 220, "Pick up passengers and drop them at city landmarks.", "Downtown Plaza", -28f, -12f, 3),
    DELIVERY("Delivery Driver", 260, "Deliver parcels from Metro Plaza across the bridge.", "Metro Plaza", -52f, 18f, 3),
    BUS("Bus Driver", 310, "Complete the bus terminal route stop by stop.", "Bus Terminal", -76f, 64f, 4),
    FARMER("Village Farmer", 180, "Tend the emerald rice paddies and bring harvest to barn.", "Emerald Paddies", 112f, -14f, 3),
    SHOPKEEPER("Shopkeeper", 160, "Assist bazaar customers and restock market goods.", "Village Bazaar", 76f, 12f, 2),
    RESTAURANT("Restaurant Worker", 190, "Serve fresh biryani and cha to hungry diners.", "Padma Diner", -18f, 20f, 2),
    CONSTRUCTION("Construction Worker", 240, "Haul materials between tower site and depot.", "City Heights", -100f, -20f, 3),
    MECHANIC("Auto Mechanic", 250, "Inspect engines and tune cars at Central Garage.", "Central Garage", -52f, -64f, 2),
    OFFICE("Office Worker", 290, "Complete corporate reports at Apex Tower.", "Downtown Tower", -30f, -20f, 2),
}

enum class MissionCategory(val label: String) {
    DELIVERY("Delivery"),
    DRIVING("Driving"),
    BUSINESS("Business"),
    FARMING("Farming"),
    RESCUE("Rescue"),
    SHOPPING("Shopping"),
    EXPLORATION("Exploration"),
    SPORTS("Sports"),
}

enum class SportType(val title: String, val x: Float, val z: Float, val reward: Int) {
    FOOTBALL("Football Penalty", -76f, -20f, 140),
    CRICKET("Cricket Power Shot", 98f, 58f, 160),
    FISHING("Padma River Fishing", 56f, 0f, 130),
    GYM("Gym Power Workout", -30f, 64f, 120),
    RACING("Bridge Sprint Race", -20f, -40f, 280),
}

data class WorldBuilding(
    val id: String,
    val name: String,
    val type: BuildingType,
    val x: Float,
    val z: Float,
    val width: Float,
    val depth: Float,
    val height: Float,
    val primaryColor: Int,
    val accentColor: Int,
    val roofColor: Int,
    val district: District,
    val entranceOffsetX: Float = 0f,
    val entranceOffsetZ: Float = 0f,
) {
    val entranceX: Float get() = x + entranceOffsetX
    val entranceZ: Float get() = z + entranceOffsetZ
}

data class WorldProp(
    val id: String,
    val kind: PropKind,
    val x: Float,
    val z: Float,
    val scale: Float = 1f,
    val rotY: Float = 0f,
)

enum class PropKind {
    TREE,
    PALM,
    BANYAN,
    LAMP_POST,
    BENCH,
    BOAT,
    BRIDGE_PIER,
    GOALPOST,
    STALL_UMBRELLA,
}

data class TrafficLightState(
    val id: String,
    val x: Float,
    val z: Float,
    val isNorthSouthGreen: Boolean = true,
    val isYellow: Boolean = false,
)

data class CharacterCustomization(
    val name: String = "Sohan",
    val skinColor: Int = 0xFFC68642.toInt(),
    val hairColor: Int = 0xFF1F1A17.toInt(),
    val shirtColor: Int = 0xFF22C55E.toInt(),
    val pantsColor: Int = 0xFF1E293B.toInt(),
    val shoeColor: Int = 0xFFF8FAFC.toInt(),
    val accessory: Int = 0, // 0=None, 1=Cap, 2=Glasses, 3=Cap+Glasses, 4=Panjabi Scarf
    val bodyScale: Float = 1.0f, // 0.90..1.12
    val hairStyle: Int = 0, // 0=Short, 1=Spiky, 2=Classic, 3=Long
    val faceStyle: Int = 0, // 0=Neutral, 1=Smile, 2=Focused
)

data class VehicleEntity(
    val id: String,
    val type: VehicleType,
    var x: Float,
    var y: Float = 0f,
    var z: Float,
    var yaw: Float = 0f,
    var speed: Float = 0f,
    var steerAngle: Float = 0f,
    var wheelSpin: Float = 0f,
    var bodyPitch: Float = 0f,
    var bodyRoll: Float = 0f,
    var color: Int,
    var fuel: Float = 100f,
    var health: Float = 100f,
    var headlightsOn: Boolean = false,
    var owned: Boolean = false,
    var sirenPhase: Float = 0f,
)

data class NpcEntity(
    val id: String,
    val name: String,
    val role: NpcRole,
    var x: Float,
    var z: Float,
    var yaw: Float = 0f,
    val homeX: Float,
    val homeZ: Float,
    val workX: Float,
    val workZ: Float,
    val skinColor: Int,
    val shirtColor: Int,
    val pantsColor: Int,
    val hairColor: Int,
    val scale: Float = 1f,
    val greeting: String,
    var state: NpcState = NpcState.WALKING,
    var targetX: Float = workX,
    var targetZ: Float = workZ,
    var animPhase: Float = 0f,
    var stateTimer: Float = 2f,
)

data class BusinessDef(
    val id: String,
    val name: String,
    val kind: String,
    val buyPrice: Int,
    val incomePerCycle: Int,
    val expensePerCycle: Int,
    val x: Float,
    val z: Float,
    val description: String,
)

data class BusinessState(
    val id: String,
    val owned: Boolean = false,
    val employees: Int = 0,
    val stock: Int = 50,
    val level: Int = 1,
    val storedProfit: Int = 0,
    val totalEarned: Int = 0,
    val totalExpenses: Int = 0,
)

data class ShopItem(
    val id: String,
    val name: String,
    val price: Int,
    val category: String,
    val hungerGain: Float = 0f,
    val thirstGain: Float = 0f,
    val energyGain: Float = 0f,
    val healthGain: Float = 0f,
    val fuelGain: Float = 0f,
    val description: String,
)

data class MissionDef(
    val id: Int,
    val title: String,
    val category: MissionCategory,
    val description: String,
    val targetName: String,
    val targetX: Float,
    val targetZ: Float,
    val rewardCash: Int,
    val rewardXp: Int,
    val stepsRequired: Int = 1,
)

data class ActiveJobState(
    val jobType: JobType,
    val currentStep: Int = 0,
    val targetX: Float,
    val targetZ: Float,
    val targetLabel: String,
    val timeLeftSec: Float = 120f,
)

data class FastTravelPoint(
    val id: String,
    val name: String,
    val district: District,
    val x: Float,
    val z: Float,
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val masterVolume: Float = 0.8f,
    val musicVolume: Float = 0.45f,
    val ambienceVolume: Float = 0.65f,
    val sfxVolume: Float = 0.85f,
    val engineVolume: Float = 0.7f,
    val cameraSensitivity: Float = 1.0f,
    val autoSaveEnabled: Boolean = true,
)

data class InteractPrompt(
    val label: String,
    val subLabel: String,
    val actionKind: InteractActionKind,
    val refId: String = "",
)

enum class InteractActionKind {
    ENTER_BUILDING,
    EXIT_BUILDING,
    TALK_NPC,
    OPEN_SHOP,
    OPEN_BANK,
    OPEN_GARAGE,
    OPEN_BUSINESS,
    REST_BED,
    USE_ATM,
    PLAY_SPORT,
    COMPLETE_MISSION_STEP,
    COMPLETE_JOB_STEP,
}

data class NpcDialogInfo(
    val npcId: String,
    val name: String,
    val roleTitle: String,
    val message: String,
)

data class SportMinigameState(
    val sport: SportType,
    val score: Int = 0,
    val attemptsLeft: Int = 3,
    val meterPos: Float = 0f,
    val resultMessage: String = "",
    val finished: Boolean = false,
)

data class MiniMapDot(
    val x: Float,
    val z: Float,
    val color: Int,
    val radius: Float,
)

data class WorldSaveData(
    val hasSave: Boolean = false,
    val playerX: Float = -18f,
    val playerY: Float = 0f,
    val playerZ: Float = -24f,
    val playerYaw: Float = 0f,
    val health: Float = 100f,
    val energy: Float = 100f,
    val hunger: Float = 92f,
    val thirst: Float = 90f,
    val cash: Int = 2500,
    val bank: Int = 5000,
    val xp: Int = 0,
    val level: Int = 1,
    val wantedLevel: Int = 0,
    val dayNumber: Int = 1,
    val timeOfDay: Float = 16.5f, // Gorgeous golden hour start!
    val weather: WeatherType = WeatherType.CLEAR,
    val season: Season = Season.SPRING,
    val customization: CharacterCustomization = CharacterCustomization(),
    val inventory: Map<String, Int> = mapOf("water" to 2, "cha" to 2, "biryani" to 1, "first_aid" to 1),
    val ownedVehicleIds: List<String> = listOf("veh_sports_1", "veh_sedan_1", "veh_bike_1"),
    val vehicleColors: Map<String, Int> = emptyMap(),
    val businesses: Map<String, BusinessState> = emptyMap(),
    val completedMissions: Set<Int> = emptySet(),
    val activeMissionId: Int = 1,
    val settings: GameSettings = GameSettings(),
)

data class HudSnapshot(
    val playerX: Float = -18f,
    val playerY: Float = 0f,
    val playerZ: Float = -24f,
    val playerYaw: Float = 0f,
    val isSwimming: Boolean = false,
    val isInInterior: Boolean = false,
    val interiorTitle: String = "",
    val districtTitle: String = District.DOWNTOWN.title,
    val health: Float = 100f,
    val energy: Float = 100f,
    val hunger: Float = 92f,
    val thirst: Float = 90f,
    val cash: Int = 2500,
    val bank: Int = 5000,
    val xp: Int = 0,
    val level: Int = 1,
    val wantedLevel: Int = 0,
    val dayNumber: Int = 1,
    val timeOfDay: Float = 16.5f,
    val weather: WeatherType = WeatherType.CLEAR,
    val season: Season = Season.SPRING,
    val cameraMode: CameraMode = CameraMode.THIRD_PERSON,
    val inVehicle: Boolean = false,
    val vehicleName: String = "",
    val vehicleSpeedKmh: Int = 0,
    val vehicleFuel: Float = 100f,
    val vehicleHeadlights: Boolean = false,
    val canEnterVehicle: Boolean = false,
    val nearestVehicleName: String = "",
    val activeMissionTitle: String = "",
    val activeMissionTarget: String = "",
    val activeMissionDist: Int = 0,
    val activeMissionX: Float? = null,
    val activeMissionZ: Float? = null,
    val completedMissionsCount: Int = 0,
    val gpsX: Float? = null,
    val gpsZ: Float? = null,
    val gpsLabel: String = "",
    val activeJob: ActiveJobState? = null,
    val interactPrompt: InteractPrompt? = null,
    val nearbyNpcs: List<MiniMapDot> = emptyList(),
    val nearbyVehicles: List<MiniMapDot> = emptyList(),
    val toastText: String = "",
    val toastSeq: Int = 0,
)
