package com.example.data

import android.content.Context
import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local atomic JSON save system (Android equivalent of IndexedDB persistence).
 * Stores player progress, money, bank, inventory, properties, owned vehicles,
 * customization, completed missions, world weather/time, and settings.
 */
class SaveManager(context: Context) {
    private val saveFile = File(context.filesDir, "sohan_world_save_v1.json")

    fun hasSavedGame(): Boolean = saveFile.exists() && saveFile.length() > 10L

    fun save(data: WorldSaveData): Boolean {
        return try {
            val root = JSONObject().apply {
                put("hasSave", true)
                put("playerX", data.playerX.toDouble())
                put("playerY", data.playerY.toDouble())
                put("playerZ", data.playerZ.toDouble())
                put("playerYaw", data.playerYaw.toDouble())
                put("health", data.health.toDouble())
                put("energy", data.energy.toDouble())
                put("hunger", data.hunger.toDouble())
                put("thirst", data.thirst.toDouble())
                put("cash", data.cash)
                put("bank", data.bank)
                put("xp", data.xp)
                put("level", data.level)
                put("wantedLevel", data.wantedLevel)
                put("dayNumber", data.dayNumber)
                put("timeOfDay", data.timeOfDay.toDouble())
                put("weather", data.weather.name)
                put("season", data.season.name)
                put("activeMissionId", data.activeMissionId)

                put("customization", JSONObject().apply {
                    put("name", data.customization.name)
                    put("skinColor", data.customization.skinColor)
                    put("hairColor", data.customization.hairColor)
                    put("shirtColor", data.customization.shirtColor)
                    put("pantsColor", data.customization.pantsColor)
                    put("shoeColor", data.customization.shoeColor)
                    put("accessory", data.customization.accessory)
                    put("bodyScale", data.customization.bodyScale.toDouble())
                    put("hairStyle", data.customization.hairStyle)
                    put("faceStyle", data.customization.faceStyle)
                })

                put("inventory", JSONObject().apply {
                    data.inventory.forEach { (k, v) -> put(k, v) }
                })

                put("ownedVehicles", JSONArray().apply {
                    data.ownedVehicleIds.forEach { put(it) }
                })

                put("vehicleColors", JSONObject().apply {
                    data.vehicleColors.forEach { (k, v) -> put(k, v) }
                })

                put("businesses", JSONObject().apply {
                    data.businesses.forEach { (id, b) ->
                        put(id, JSONObject().apply {
                            put("owned", b.owned)
                            put("employees", b.employees)
                            put("stock", b.stock)
                            put("level", b.level)
                            put("storedProfit", b.storedProfit)
                            put("totalEarned", b.totalEarned)
                            put("totalExpenses", b.totalExpenses)
                        })
                    }
                })

                put("completedMissions", JSONArray().apply {
                    data.completedMissions.forEach { put(it) }
                })

                put("settings", JSONObject().apply {
                    put("graphicsQuality", data.settings.graphicsQuality.name)
                    put("masterVolume", data.settings.masterVolume.toDouble())
                    put("musicVolume", data.settings.musicVolume.toDouble())
                    put("ambienceVolume", data.settings.ambienceVolume.toDouble())
                    put("sfxVolume", data.settings.sfxVolume.toDouble())
                    put("engineVolume", data.settings.engineVolume.toDouble())
                    put("cameraSensitivity", data.settings.cameraSensitivity.toDouble())
                    put("autoSaveEnabled", data.settings.autoSaveEnabled)
                })
            }
            val tmp = File(saveFile.parentFile, "sohan_world_save_v1.tmp")
            tmp.writeText(root.toString())
            if (saveFile.exists()) saveFile.delete()
            tmp.renameTo(saveFile)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun load(): WorldSaveData? {
        if (!hasSavedGame()) return null
        return try {
            val j = JSONObject(saveFile.readText())
            val cj = j.optJSONObject("customization")
            val custom = if (cj != null) {
                CharacterCustomization(
                    name = cj.optString("name", "Sohan"),
                    skinColor = cj.optInt("skinColor", 0xFFC68642.toInt()),
                    hairColor = cj.optInt("hairColor", 0xFF1F1A17.toInt()),
                    shirtColor = cj.optInt("shirtColor", 0xFF22C55E.toInt()),
                    pantsColor = cj.optInt("pantsColor", 0xFF1E293B.toInt()),
                    shoeColor = cj.optInt("shoeColor", 0xFFF8FAFC.toInt()),
                    accessory = cj.optInt("accessory", 0),
                    bodyScale = cj.optDouble("bodyScale", 1.0).toFloat(),
                    hairStyle = cj.optInt("hairStyle", 0),
                    faceStyle = cj.optInt("faceStyle", 0),
                )
            } else CharacterCustomization()

            val invMap = mutableMapOf<String, Int>()
            j.optJSONObject("inventory")?.let { ij ->
                ij.keys().forEach { k -> invMap[k] = ij.optInt(k, 0) }
            }

            val ownedVeh = mutableListOf<String>()
            j.optJSONArray("ownedVehicles")?.let { arr ->
                for (i in 0 until arr.length()) ownedVeh.add(arr.getString(i))
            }

            val vehColors = mutableMapOf<String, Int>()
            j.optJSONObject("vehicleColors")?.let { vc ->
                vc.keys().forEach { k -> vehColors[k] = vc.optInt(k) }
            }

            val bizMap = mutableMapOf<String, BusinessState>()
            j.optJSONObject("businesses")?.let { bj ->
                bj.keys().forEach { id ->
                    val bo = bj.getJSONObject(id)
                    bizMap[id] = BusinessState(
                        id = id,
                        owned = bo.optBoolean("owned", false),
                        employees = bo.optInt("employees", 0),
                        stock = bo.optInt("stock", 50),
                        level = bo.optInt("level", 1),
                        storedProfit = bo.optInt("storedProfit", 0),
                        totalEarned = bo.optInt("totalEarned", 0),
                        totalExpenses = bo.optInt("totalExpenses", 0),
                    )
                }
            }

            val doneMissions = mutableSetOf<Int>()
            j.optJSONArray("completedMissions")?.let { arr ->
                for (i in 0 until arr.length()) doneMissions.add(arr.getInt(i))
            }

            val sj = j.optJSONObject("settings")
            val settings = if (sj != null) {
                GameSettings(
                    graphicsQuality = runCatching { GraphicsQuality.valueOf(sj.optString("graphicsQuality", "MEDIUM")) }.getOrDefault(GraphicsQuality.MEDIUM),
                    masterVolume = sj.optDouble("masterVolume", 0.8).toFloat(),
                    musicVolume = sj.optDouble("musicVolume", 0.45).toFloat(),
                    ambienceVolume = sj.optDouble("ambienceVolume", 0.65).toFloat(),
                    sfxVolume = sj.optDouble("sfxVolume", 0.85).toFloat(),
                    engineVolume = sj.optDouble("engineVolume", 0.7).toFloat(),
                    cameraSensitivity = sj.optDouble("cameraSensitivity", 1.0).toFloat(),
                    autoSaveEnabled = sj.optBoolean("autoSaveEnabled", true),
                )
            } else GameSettings()

            WorldSaveData(
                hasSave = true,
                playerX = j.optDouble("playerX", -18.0).toFloat(),
                playerY = j.optDouble("playerY", 0.0).toFloat(),
                playerZ = j.optDouble("playerZ", -24.0).toFloat(),
                playerYaw = j.optDouble("playerYaw", 0.0).toFloat(),
                health = j.optDouble("health", 100.0).toFloat(),
                energy = j.optDouble("energy", 100.0).toFloat(),
                hunger = j.optDouble("hunger", 92.0).toFloat(),
                thirst = j.optDouble("thirst", 90.0).toFloat(),
                cash = j.optInt("cash", 2500),
                bank = j.optInt("bank", 5000),
                xp = j.optInt("xp", 0),
                level = j.optInt("level", 1),
                wantedLevel = j.optInt("wantedLevel", 0),
                dayNumber = j.optInt("dayNumber", 1),
                timeOfDay = j.optDouble("timeOfDay", 16.5).toFloat(),
                weather = runCatching { WeatherType.valueOf(j.optString("weather", "CLEAR")) }.getOrDefault(WeatherType.CLEAR),
                season = runCatching { Season.valueOf(j.optString("season", "SPRING")) }.getOrDefault(Season.SPRING),
                customization = custom,
                inventory = invMap.ifEmpty { mapOf("water" to 2, "cha" to 2, "biryani" to 1, "first_aid" to 1) },
                ownedVehicleIds = ownedVeh.ifEmpty { listOf("veh_sports_1", "veh_sedan_1", "veh_bike_1") },
                vehicleColors = vehColors,
                businesses = bizMap,
                completedMissions = doneMissions,
                activeMissionId = j.optInt("activeMissionId", 1),
                settings = settings,
            )
        } catch (_: Throwable) {
            null
        }
    }
}
