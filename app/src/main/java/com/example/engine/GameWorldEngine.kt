package com.example.engine

import com.example.model.*
import com.example.world.GameplayCatalog
import com.example.world.WorldCatalog
import kotlin.math.*
import kotlin.random.Random

/**
 * Authoritative simulation engine for SOHAN REAL WORLD 3D.
 * Runs decoupled from Compose and exposes immutable HudSnapshot updates.
 */
class GameWorldEngine {
    val lock = Any()

    // Player physical state
    var playerX = -18f
    var playerY = 0f
    var playerZ = -24f
    var playerVy = 0f
    var playerYaw = 0f
    var isGrounded = true
    var isSwimming = false
    var playerMoveSpeed = 0f
    var playerAnimPhase = 0f
    var isSprinting = false

    // Camera state
    var cameraMode = CameraMode.THIRD_PERSON
    var cameraYawOffset = 0f
    var cameraPitch = 0.30f

    // Player stats & economy
    var health = 100f
    var energy = 100f
    var hunger = 92f
    var thirst = 90f
    var cash = 2500
    var bank = 5000
    var xp = 0
    var level = 1
    var wantedLevel = 0
    private var wantedDecayTimer = 0f

    // World environment
    var dayNumber = 1
    var timeOfDay = 16.5f // Start in breathtaking golden hour
    var weather = WeatherType.CLEAR
    var season = Season.SPRING
    var weatherTimer = 95f
    var animTime = 0f

    // Customization, inventory, progression
    var customization = CharacterCustomization()
    var inventory: MutableMap<String, Int> = mutableMapOf("water" to 2, "cha" to 2, "biryani" to 1, "first_aid" to 1)
    var vehicles: MutableList<VehicleEntity> = WorldCatalog.initialVehicles().toMutableList()
    var activeVehicleId: String? = null
    var npcs: MutableList<NpcEntity> = WorldCatalog.initialNpcs().toMutableList()
    var trafficLights: MutableList<TrafficLightState> = WorldCatalog.initialTrafficLights().toMutableList()
    private var trafficTimer = 0f

    var businessStates: MutableMap<String, BusinessState> = mutableMapOf()
    private var businessCycleTimer = 0f

    var completedMissions: MutableSet<Int> = mutableSetOf()
    var activeMissionId: Int = 1

    var activeJob: ActiveJobState? = null
    var gpsX: Float? = null
    var gpsZ: Float? = null
    var gpsLabel: String = ""

    var settings = GameSettings()

    // Interior state
    var insideBuilding: WorldBuilding? = null
    private var returnX = 0f
    private var returnZ = 0f

    // Inputs updated by UI/keyboard
    @Volatile var inputMoveX = 0f
    @Volatile var inputMoveY = 0f // +1 forward, -1 backward
    @Volatile var inputSteer = 0f
    @Volatile var inputThrottle = 0f
    @Volatile var inputBrake = 0f
    @Volatile var inputSprint = false
    @Volatile var jumpQueued = false
    @Volatile var paused = true

    // Audio event queue flags consumed by SoundEngine
    @Volatile var pendingSoundEvent: String? = null

    // Toast notification
    private var toastText = ""
    private var toastSeq = 0
    private var toastClearTimer = 0f

    // Current prompt for HUD button
    var currentPrompt: InteractPrompt? = null
        private set

    init {
        GameplayCatalog.businesses.forEach { def ->
            businessStates[def.id] = BusinessState(id = def.id)
        }
    }

    fun pushToast(msg: String) {
        toastText = msg
        toastSeq++
        toastClearTimer = 3.2f
    }

    fun emitSound(name: String) {
        pendingSoundEvent = name
    }

    fun resetNewGame() = synchronized(lock) {
        playerX = -18f; playerY = 0f; playerZ = -24f; playerVy = 0f; playerYaw = 1.57f
        isGrounded = true; isSwimming = false; playerMoveSpeed = 0f; playerAnimPhase = 0f
        cameraMode = CameraMode.THIRD_PERSON; cameraYawOffset = 0f; cameraPitch = 0.30f
        health = 100f; energy = 100f; hunger = 92f; thirst = 90f
        cash = 2500; bank = 5000; xp = 0; level = 1; wantedLevel = 0
        dayNumber = 1; timeOfDay = 16.5f; weather = WeatherType.CLEAR; season = Season.SPRING
        insideBuilding = null
        activeVehicleId = null
        activeJob = null
        gpsX = null; gpsZ = null; gpsLabel = ""
        completedMissions = mutableSetOf()
        activeMissionId = 1
        inventory = mutableMapOf("water" to 2, "cha" to 2, "biryani" to 1, "first_aid" to 1)
        vehicles = WorldCatalog.initialVehicles().toMutableList()
        npcs = WorldCatalog.initialNpcs().toMutableList()
        businessStates = mutableMapOf<String, BusinessState>().apply {
            GameplayCatalog.businesses.forEach { put(it.id, BusinessState(id = it.id)) }
        }
        pushToast("Welcome to Sohan Real World 3D! Cross the bridge to explore the village.")
    }

    fun loadSaveData(save: WorldSaveData) = synchronized(lock) {
        playerX = save.playerX; playerY = save.playerY; playerZ = save.playerZ; playerYaw = save.playerYaw
        health = save.health; energy = save.energy; hunger = save.hunger; thirst = save.thirst
        cash = save.cash; bank = save.bank; xp = save.xp; level = save.level; wantedLevel = save.wantedLevel
        dayNumber = save.dayNumber; timeOfDay = save.timeOfDay; weather = save.weather; season = save.season
        customization = save.customization
        inventory = save.inventory.toMutableMap()
        completedMissions = save.completedMissions.toMutableSet()
        activeMissionId = save.activeMissionId.coerceIn(1, GameplayCatalog.missions.size)
        settings = save.settings
        insideBuilding = null
        activeVehicleId = null
        vehicles = WorldCatalog.initialVehicles().map { v ->
            val owned = save.ownedVehicleIds.contains(v.id)
            val customCol = save.vehicleColors[v.id] ?: v.color
            v.copy(owned = owned, color = customCol)
        }.toMutableList()
        businessStates = mutableMapOf<String, BusinessState>().apply {
            GameplayCatalog.businesses.forEach { def ->
                put(def.id, save.businesses[def.id] ?: BusinessState(id = def.id))
            }
        }
        pushToast("Progress loaded — Day $dayNumber")
    }

    fun exportSaveData(): WorldSaveData = synchronized(lock) {
        WorldSaveData(
            hasSave = true,
            playerX = playerX, playerY = playerY, playerZ = playerZ, playerYaw = playerYaw,
            health = health, energy = energy, hunger = hunger, thirst = thirst,
            cash = cash, bank = bank, xp = xp, level = level, wantedLevel = wantedLevel,
            dayNumber = dayNumber, timeOfDay = timeOfDay, weather = weather, season = season,
            customization = customization,
            inventory = inventory.toMap(),
            ownedVehicleIds = vehicles.filter { it.owned }.map { it.id },
            vehicleColors = vehicles.associate { it.id to it.color },
            businesses = businessStates.toMap(),
            completedMissions = completedMissions.toSet(),
            activeMissionId = activeMissionId,
            settings = settings,
        )
    }

    fun step(rawDt: Float) = synchronized(lock) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        animTime += dt
        if (toastClearTimer > 0f) {
            toastClearTimer -= dt
            if (toastClearTimer <= 0f) toastText = ""
        }
        if (paused) return

        // Time of day progression (1 game hour ≈ 40 real seconds)
        timeOfDay += dt / 40f
        if (timeOfDay >= 24f) {
            timeOfDay -= 24f
            dayNumber++
            if (dayNumber % 5 == 0) {
                season = Season.entries[(season.ordinal + 1) % Season.entries.size]
                pushToast("New season: ${season.label}!")
            }
        }

        // Dynamic weather shifts
        weatherTimer -= dt
        if (weatherTimer <= 0f) {
            weatherTimer = Random.nextFloat() * 55f + 50f
            weather = when {
                season == Season.MONSOON -> listOf(WeatherType.RAIN, WeatherType.STORM, WeatherType.CLOUDY, WeatherType.CLEAR).random()
                season == Season.WINTER -> listOf(WeatherType.FOG, WeatherType.CLEAR, WeatherType.CLEAR).random()
                else -> listOf(WeatherType.CLEAR, WeatherType.CLEAR, WeatherType.CLOUDY, WeatherType.RAIN).random()
            }
        }

        // Traffic lights cycling
        trafficTimer += dt
        if (trafficTimer > 9f) {
            trafficTimer = 0f
            for (i in trafficLights.indices) {
                val tl = trafficLights[i]
                trafficLights[i] = tl.copy(isNorthSouthGreen = !tl.isNorthSouthGreen, isYellow = false)
            }
        } else if (trafficTimer > 7.2f) {
            for (i in trafficLights.indices) {
                trafficLights[i] = trafficLights[i].copy(isYellow = true)
            }
        }

        // Passive business profit cycle every 18 seconds
        businessCycleTimer += dt
        if (businessCycleTimer >= 18f) {
            businessCycleTimer = 0f
            for (def in GameplayCatalog.businesses) {
                val st = businessStates[def.id] ?: continue
                if (!st.owned) continue
                val empBonus = st.employees * 45
                val stockFactor = if (st.stock > 10) 1.0f else 0.45f
                val gross = ((def.incomePerCycle * st.level + empBonus) * stockFactor).toInt()
                val expense = def.expensePerCycle + st.employees * 30
                val net = (gross - expense).coerceAtLeast(35)
                businessStates[def.id] = st.copy(
                    storedProfit = st.storedProfit + net,
                    totalEarned = st.totalEarned + gross,
                    totalExpenses = st.totalExpenses + expense,
                    stock = (st.stock - 4).coerceAtLeast(0),
                )
            }
        }

        // Gentle life-sim needs decay
        val activityFactor = if (isSprinting) 1.8f else 1.0f
        hunger = (hunger - dt * 0.22f * activityFactor).coerceAtLeast(0f)
        thirst = (thirst - dt * 0.30f * activityFactor).coerceAtLeast(0f)
        if (playerMoveSpeed > 0.5f && activeVehicleId == null) {
            energy = (energy - dt * (if (isSprinting) 1.3f else 0.25f)).coerceAtLeast(0f)
        } else {
            energy = (energy + dt * 1.1f).coerceAtMost(100f)
        }
        if (hunger < 10f || thirst < 10f) {
            health = (health - dt * 0.6f).coerceAtLeast(15f)
        } else if (hunger > 65f && thirst > 65f && health < 100f) {
            health = (health + dt * 0.4f).coerceAtMost(100f)
        }

        // Wanted level decay when away from violations
        if (wantedLevel > 0) {
            wantedDecayTimer += dt
            if (wantedDecayTimer > 22f) {
                wantedDecayTimer = 0f
                wantedLevel--
                if (wantedLevel == 0) pushToast("Traffic alert cleared. Drive safely!")
            }
        }

        if (insideBuilding != null) {
            updateInteriorPlayer(dt)
        } else {
            val activeVeh = vehicles.firstOrNull { it.id == activeVehicleId }
            if (activeVeh != null) {
                updateDriving(activeVeh, dt)
            } else {
                updateOnFoot(dt)
            }
            updateNpcs(dt)
            updateAmbientVehicles(dt)
            checkMissionProximity()
            checkActiveJob(dt)
        }
        updateInteractPrompt()
    }

    private fun updateInteriorPlayer(dt: Float) {
        val mx = inputMoveX
        val my = inputMoveY
        val mag = sqrt(mx * mx + my * my).coerceAtMost(1f)
        if (mag > 0.08f) {
            val forwardX = sin(playerYaw + cameraYawOffset)
            val forwardZ = -cos(playerYaw + cameraYawOffset)
            val rightX = cos(playerYaw + cameraYawOffset)
            val rightZ = sin(playerYaw + cameraYawOffset)
            val vx = (forwardX * my + rightX * mx)
            val vz = (forwardZ * my + rightZ * mx)
            val norm = sqrt(vx * vx + vz * vz).coerceAtLeast(0.001f)
            val spd = 5.5f * mag
            playerX = (playerX + (vx / norm) * spd * dt).coerceIn(-6.2f, 6.2f)
            playerZ = (playerZ + (vz / norm) * spd * dt).coerceIn(-5.2f, 6.2f)
            playerMoveSpeed = spd
            playerAnimPhase += dt * spd * 1.9f
        } else {
            playerMoveSpeed = 0f
        }
        playerY = 0f
        isGrounded = true
        isSwimming = false
    }

    private fun updateOnFoot(dt: Float) {
        val mx = inputMoveX
        val my = inputMoveY
        val mag = sqrt(mx * mx + my * my).coerceAtMost(1f)
        isSprinting = inputSprint && energy > 8f && mag > 0.2f
        val moveYaw = cameraYawOffset
        val fwdX = -sin(moveYaw)
        val fwdZ = -cos(moveYaw)
        val rightX = cos(moveYaw)
        val rightZ = -sin(moveYaw)

        if (mag > 0.06f) {
            var vx = fwdX * my + rightX * mx
            var vz = fwdZ * my + rightZ * mx
            val len = sqrt(vx * vx + vz * vz).coerceAtLeast(0.001f)
            vx /= len; vz /= len
            val targetYaw = atan2(-vx, -vz)
            playerYaw = lerpAngle(playerYaw, targetYaw, (dt * 11f).coerceAtMost(1f))
            val baseSpeed = if (isSwimming) 4.4f else if (isSprinting) 11.2f else 6.6f
            val speed = baseSpeed * mag
            val nextX = (playerX + vx * speed * dt).coerceIn(-WorldCatalog.WORLD_HALF_X, WorldCatalog.WORLD_HALF_X)
            val nextZ = (playerZ + vz * speed * dt).coerceIn(-WorldCatalog.WORLD_HALF_Z, WorldCatalog.WORLD_HALF_Z)
            val resolved = resolveBuildingCollisions(nextX, nextZ, 0.55f)
            playerX = resolved.first
            playerZ = resolved.second
            playerMoveSpeed = speed
            playerAnimPhase += dt * speed * 1.75f
        } else {
            playerMoveSpeed = 0f
        }

        isSwimming = WorldCatalog.isInRiverWater(playerX, playerZ)
        val groundY = WorldCatalog.groundHeightAt(playerX, playerZ)

        if (jumpQueued) {
            jumpQueued = false
            if (isGrounded || isSwimming) {
                playerVy = if (isSwimming) 4.8f else 7.4f
                isGrounded = false
                emitSound(if (isSwimming) "splash" else "jump")
            }
        }

        if (isSwimming) {
            val targetSwimY = WorldCatalog.WATER_LEVEL_Y - 0.52f + sin(animTime * 2.8f) * 0.05f
            playerY += (targetSwimY - playerY) * (dt * 6f).coerceAtMost(1f)
            playerVy = 0f
            isGrounded = false
        } else {
            playerVy -= 19.5f * dt
            playerY += playerVy * dt
            if (playerY <= groundY) {
                playerY = groundY
                playerVy = 0f
                isGrounded = true
            }
        }
    }

    private fun updateDriving(v: VehicleEntity, dt: Float) {
        val spec = v.type
        val throttle = inputThrottle
        val brake = inputBrake
        val steer = inputSteer

        // Fuel check
        val hasFuel = spec == VehicleType.BICYCLE || v.fuel > 0.2f
        if (hasFuel) {
            if (throttle > 0.05f) {
                v.speed += spec.accel * throttle * dt
            } else if (brake > 0.05f) {
                if (v.speed > 0.8f) {
                    v.speed -= spec.accel * 1.8f * brake * dt
                } else {
                    v.speed -= spec.accel * 0.7f * brake * dt
                }
            } else {
                // Tire rolling friction
                val drag = if (abs(v.speed) < 0.4f) 0f else v.speed * dt * 2.1f
                v.speed -= drag
                if (abs(v.speed) < 0.25f) v.speed = 0f
            }
        } else {
            v.speed *= (1f - dt * 2.8f).coerceAtLeast(0f)
            if (throttle > 0.2f && toastClearTimer <= 0f) {
                pushToast("Out of fuel! Refuel in Garage or use a Fuel Canister.")
            }
        }

        v.speed = v.speed.coerceIn(-spec.maxSpeed * 0.35f, spec.maxSpeed)
        val speedFactor = (abs(v.speed) / 6f).coerceIn(0f, 1f)
        val dirSign = if (v.speed >= -0.1f) 1f else -1f
        v.steerAngle += (steer * 0.55f - v.steerAngle) * (dt * 9f).coerceAtMost(1f)
        v.yaw -= steer * spec.turnRate * speedFactor * dirSign * dt

        val vx = -sin(v.yaw) * v.speed
        val vz = -cos(v.yaw) * v.speed
        val nextX = (v.x + vx * dt).coerceIn(-WorldCatalog.WORLD_HALF_X, WorldCatalog.WORLD_HALF_X)
        val nextZ = (v.z + vz * dt).coerceIn(-WorldCatalog.WORLD_HALF_Z, WorldCatalog.WORLD_HALF_Z)

        // Avoid driving deep into river water unless on bridges
        val blockedByWater = WorldCatalog.isInRiverWater(nextX, nextZ)
        val resolved = if (blockedByWater) {
            v.speed *= -0.25f
            v.x to v.z
        } else {
            resolveBuildingCollisions(nextX, nextZ, spec.width * 0.58f)
        }
        if (resolved.first != nextX || resolved.second != nextZ) {
            if (abs(v.speed) > 9f) {
                v.health = (v.health - 4f).coerceAtLeast(25f)
                emitSound("bump")
            }
            v.speed *= 0.25f
        }
        v.x = resolved.first
        v.z = resolved.second
        v.y = WorldCatalog.groundHeightAt(v.x, v.z)
        v.wheelSpin += v.speed * dt * 2.4f

        // Suspension pitch & roll for juicy driving feel
        val targetPitch = (throttle - brake) * 0.04f
        val targetRoll = steer * speedFactor * 0.06f
        v.bodyPitch += (targetPitch - v.bodyPitch) * (dt * 8f).coerceAtMost(1f)
        v.bodyRoll += (targetRoll - v.bodyRoll) * (dt * 8f).coerceAtMost(1f)

        if (spec != VehicleType.BICYCLE && abs(v.speed) > 1f) {
            v.fuel = (v.fuel - dt * (0.28f + abs(v.speed) * 0.015f)).coerceAtLeast(0f)
        }
        if (spec.isEmergency) {
            v.sirenPhase += dt * 7f
        }

        // Red-light traffic rule check (gentle wanted level)
        if (abs(v.speed) > 16f && !spec.isEmergency) {
            for (tl in trafficLights) {
                if (v.x - tl.x in -5f..5f && v.z - tl.z in -5f..5f) {
                    val movingNS = abs(cos(v.yaw)) > 0.7f
                    val runningRed = (movingNS && !tl.isNorthSouthGreen) || (!movingNS && tl.isNorthSouthGreen)
                    if (runningRed && wantedLevel < 3) {
                        wantedLevel = (wantedLevel + 1).coerceAtMost(3)
                        wantedDecayTimer = 0f
                        pushToast("Traffic violation! Red light ran — Wanted ★$wantedLevel")
                    }
                }
            }
        }

        // Lock player to vehicle
        playerX = v.x
        playerY = v.y + 0.3f
        playerZ = v.z
        playerYaw = v.yaw
        playerMoveSpeed = abs(v.speed)
    }

    private fun updateAmbientVehicles(dt: Float) {
        for (v in vehicles) {
            if (v.id == activeVehicleId) continue
            if (v.type.isEmergency) v.sirenPhase += dt * 6f
        }
    }

    private fun updateNpcs(dt: Float) {
        val isNight = timeOfDay < 5.5f || timeOfDay > 21.5f
        for (npc in npcs) {
            npc.stateTimer -= dt
            val distToPlayer = sqrt((npc.x - playerX).pow(2) + (npc.z - playerZ).pow(2))
            if (distToPlayer < 4.5f && activeVehicleId == null) {
                npc.state = NpcState.REACTING
                val lookYaw = atan2(-(playerX - npc.x), -(playerZ - npc.z))
                npc.yaw = lerpAngle(npc.yaw, lookYaw, (dt * 6f).coerceAtMost(1f))
                continue
            }

            if (npc.stateTimer <= 0f) {
                val baseX = if (isNight) npc.homeX else npc.workX
                val baseZ = if (isNight) npc.homeZ else npc.workZ
                val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
                val rad = Random.nextFloat() * 8f + 1.5f
                var tx = (baseX + cos(angle) * rad).coerceIn(-WorldCatalog.WORLD_HALF_X + 10f, WorldCatalog.WORLD_HALF_X - 10f)
                val tz = (baseZ + sin(angle) * rad).coerceIn(-WorldCatalog.WORLD_HALF_Z + 10f, WorldCatalog.WORLD_HALF_Z - 10f)
                if (WorldCatalog.isInRiverWater(tx, tz)) tx = npc.workX
                npc.targetX = tx
                npc.targetZ = tz
                npc.state = if (Random.nextFloat() < 0.72f) NpcState.WALKING else NpcState.IDLE
                npc.stateTimer = Random.nextFloat() * 6f + 4f
            }

            if (npc.state == NpcState.WALKING) {
                val dx = npc.targetX - npc.x
                val dz = npc.targetZ - npc.z
                val d = sqrt(dx * dx + dz * dz)
                if (d > 0.8f) {
                    val spd = if (npc.role == NpcRole.CHILD) 2.6f else if (npc.role == NpcRole.ELDER) 1.4f else 2.0f
                    val nx = npc.x + (dx / d) * spd * dt
                    val nz = npc.z + (dz / d) * spd * dt
                    if (!WorldCatalog.isInRiverWater(nx, nz)) {
                        npc.x = nx
                        npc.z = nz
                    }
                    npc.yaw = lerpAngle(npc.yaw, atan2(-dx, -dz), (dt * 5f).coerceAtMost(1f))
                    npc.animPhase += dt * spd * 2.2f
                } else {
                    npc.state = NpcState.IDLE
                }
            }
        }
    }

    private fun resolveBuildingCollisions(x: Float, z: Float, radius: Float): Pair<Float, Float> {
        var rx = x
        var rz = z
        for (b in WorldCatalog.buildings) {
            val hx = b.width * 0.5f + radius
            val hz = b.depth * 0.5f + radius
            val dx = rx - b.x
            val dz = rz - b.z
            if (abs(dx) < hx && abs(dz) < hz) {
                val penX = hx - abs(dx)
                val penZ = hz - abs(dz)
                if (penX < penZ) {
                    rx += if (dx >= 0) penX else -penX
                } else {
                    rz += if (dz >= 0) penZ else -penZ
                }
            }
        }
        return rx to rz
    }

    private fun checkMissionProximity() {
        val mission = GameplayCatalog.missions.firstOrNull { it.id == activeMissionId } ?: return
        if (completedMissions.contains(mission.id)) return
        val dist = sqrt((playerX - mission.targetX).pow(2) + (playerZ - mission.targetZ).pow(2))
        if (dist < 7.5f) {
            completeMission(mission)
        }
    }

    private fun completeMission(mission: MissionDef) {
        completedMissions.add(mission.id)
        cash += mission.rewardCash
        gainXp(mission.rewardXp)
        emitSound("cash")
        pushToast("Mission Complete: ${mission.title}! +$${mission.rewardCash}")
        // Advance to next incomplete mission
        val next = GameplayCatalog.missions.firstOrNull { !completedMissions.contains(it.id) }
        if (next != null) activeMissionId = next.id
    }

    private fun checkActiveJob(dt: Float) {
        val job = activeJob ?: return
        val updatedTime = job.timeLeftSec - dt
        if (updatedTime <= 0f) {
            activeJob = null
            pushToast("Shift expired. Start a new job anytime!")
            return
        }
        val dist = sqrt((playerX - job.targetX).pow(2) + (playerZ - job.targetZ).pow(2))
        if (dist < 7.5f) {
            val nextStep = job.currentStep + 1
            if (nextStep >= job.jobType.checkpoints) {
                val bonus = if ((inventory["fertilizer"] ?: 0) > 0 && job.jobType == JobType.FARMER) 65 else 0
                val payout = job.jobType.basePay + bonus
                cash += payout
                gainXp(45)
                emitSound("cash")
                activeJob = null
                pushToast("${job.jobType.title} shift finished! +$$payout")
            } else {
                val nextTarget = pickJobCheckpoint(job.jobType, nextStep)
                activeJob = job.copy(
                    currentStep = nextStep,
                    targetX = nextTarget.first,
                    targetZ = nextTarget.second,
                    targetLabel = nextTarget.third,
                    timeLeftSec = 110f,
                )
                emitSound("chime")
                pushToast("Stop $nextStep complete! Next: ${nextTarget.third}")
            }
        } else {
            activeJob = job.copy(timeLeftSec = updatedTime)
        }
    }

    private fun updateInteractPrompt() {
        insideBuilding?.let { b ->
            if (playerZ > 4.2f) {
                currentPrompt = InteractPrompt("Exit", b.name, InteractActionKind.EXIT_BUILDING, b.id)
                return
            }
            if (b.type == BuildingType.HOUSE || b.type == BuildingType.VILLAGE_HOUSE || b.type == BuildingType.HOTEL) {
                if (playerZ < -1.5f) {
                    currentPrompt = InteractPrompt("Rest & Sleep", "Restore HP & Energy", InteractActionKind.REST_BED)
                    return
                }
            }
            if (b.type == BuildingType.BANK) {
                currentPrompt = InteractPrompt("Use ATM", "Manage Cash & Bank", InteractActionKind.OPEN_BANK)
                return
            }
            if (b.type == BuildingType.MALL || b.type == BuildingType.SUPERMARKET || b.type == BuildingType.RESTAURANT || b.type == BuildingType.TEA_STALL || b.type == BuildingType.MARKET_STALL) {
                currentPrompt = InteractPrompt("Shop Counter", "Buy Food & Supplies", InteractActionKind.OPEN_SHOP)
                return
            }
            if (b.type == BuildingType.GARAGE) {
                currentPrompt = InteractPrompt("Garage Lift", "Service & Paint Vehicles", InteractActionKind.OPEN_GARAGE)
                return
            }
            currentPrompt = InteractPrompt("Exit", b.name, InteractActionKind.EXIT_BUILDING, b.id)
            return
        }

        if (activeVehicleId != null) {
            currentPrompt = null
            return
        }

        // Check enterable buildings
        for (b in WorldCatalog.buildings) {
            if (!b.type.enterable) continue
            val d = sqrt((playerX - b.entranceX).pow(2) + (playerZ - b.entranceZ).pow(2))
            if (d < 5.5f) {
                currentPrompt = InteractPrompt("Enter", b.name, InteractActionKind.ENTER_BUILDING, b.id)
                return
            }
        }

        // Check sports locations
        for (sp in SportType.entries) {
            val d = sqrt((playerX - sp.x).pow(2) + (playerZ - sp.z).pow(2))
            if (d < 6.8f) {
                currentPrompt = InteractPrompt("Play", sp.title, InteractActionKind.PLAY_SPORT, sp.name)
                return
            }
        }

        // Check nearby NPC
        for (npc in npcs) {
            val d = sqrt((playerX - npc.x).pow(2) + (playerZ - npc.z).pow(2))
            if (d < 4.5f) {
                currentPrompt = InteractPrompt("Talk", npc.name, InteractActionKind.TALK_NPC, npc.id)
                return
            }
        }

        currentPrompt = null
    }

    fun toggleVehicle() = synchronized(lock) {
        if (insideBuilding != null) return
        if (activeVehicleId != null) {
            val v = vehicles.firstOrNull { it.id == activeVehicleId }
            activeVehicleId = null
            if (v != null) {
                v.speed = 0f
                playerX = v.x - cos(v.yaw) * 2.2f
                playerZ = v.z + sin(v.yaw) * 2.2f
                playerY = WorldCatalog.groundHeightAt(playerX, playerZ)
            }
            emitSound("chime")
            return
        }
        val nearest = findNearestVehicle(6.5f)
        if (nearest != null) {
            activeVehicleId = nearest.id
            nearest.headlightsOn = timeOfDay < 6.5f || timeOfDay > 17.5f || weather == WeatherType.RAIN || weather == WeatherType.STORM
            emitSound("engine_start")
            pushToast("Driving ${nearest.type.displayName}")
        }
    }

    fun findNearestVehicle(maxDist: Float): VehicleEntity? {
        var best: VehicleEntity? = null
        var bestD = maxDist
        for (v in vehicles) {
            val d = sqrt((v.x - playerX).pow(2) + (v.z - playerZ).pow(2))
            if (d < bestD) {
                bestD = d
                best = v
            }
        }
        return best
    }

    fun toggleHeadlights() = synchronized(lock) {
        val v = vehicles.firstOrNull { it.id == activeVehicleId } ?: return
        v.headlightsOn = !v.headlightsOn
        emitSound("chime")
    }

    fun soundHorn() = synchronized(lock) {
        emitSound("horn")
    }

    fun toggleCameraMode() = synchronized(lock) {
        cameraMode = if (cameraMode == CameraMode.THIRD_PERSON) CameraMode.FIRST_PERSON else CameraMode.THIRD_PERSON
        emitSound("chime")
    }

    fun enterBuildingById(id: String) = synchronized(lock) {
        val b = WorldCatalog.buildings.firstOrNull { it.id == id } ?: return
        returnX = b.entranceX
        returnZ = b.entranceZ
        insideBuilding = b
        playerX = 0f
        playerZ = 3.8f
        playerY = 0f
        playerYaw = 0f
        activeVehicleId = null
        emitSound("chime")
        pushToast("Inside ${b.name}")
    }

    fun exitInterior() = synchronized(lock) {
        if (insideBuilding == null) return
        insideBuilding = null
        playerX = returnX
        playerZ = returnZ
        playerY = WorldCatalog.groundHeightAt(returnX, returnZ)
        emitSound("chime")
    }

    fun restAndSleep() = synchronized(lock) {
        health = 100f
        energy = 100f
        timeOfDay = 7.0f
        dayNumber++
        emitSound("chime")
        pushToast("Rested well! Welcome to Day $dayNumber.")
    }

    fun fastTravel(point: FastTravelPoint) = synchronized(lock) {
        insideBuilding = null
        activeVehicleId = null
        playerX = point.x
        playerZ = point.z
        playerY = WorldCatalog.groundHeightAt(point.x, point.z)
        gpsX = null; gpsZ = null; gpsLabel = ""
        emitSound("chime")
        pushToast("Fast traveled to ${point.name}")
    }

    fun setGps(x: Float, z: Float, label: String) = synchronized(lock) {
        gpsX = x; gpsZ = z; gpsLabel = label
        pushToast("GPS set to $label")
    }

    fun clearGps() = synchronized(lock) {
        gpsX = null; gpsZ = null; gpsLabel = ""
    }

    fun startJob(jobType: JobType) = synchronized(lock) {
        val target = pickJobCheckpoint(jobType, 0)
        activeJob = ActiveJobState(jobType, 0, target.first, target.second, target.third, 120f)
        setGps(target.first, target.second, target.third)
        emitSound("chime")
        pushToast("Started ${jobType.title} shift! Head to ${target.third}.")
    }

    fun quitJob() = synchronized(lock) {
        activeJob = null
        pushToast("Job shift ended.")
    }

    private fun pickJobCheckpoint(jobType: JobType, step: Int): Triple<Float, Float, String> {
        return when (jobType) {
            JobType.TAXI -> listOf(
                Triple(-28f, -10f, "Sohan Center"),
                Triple(-58f, 20f, "Metro Mall"),
                Triple(68f, -10f, "Village Cha Dokan"),
                Triple(-2f, -62f, "National Bank"),
            )[step % 4]
            JobType.DELIVERY -> listOf(
                Triple(-52f, 18f, "Metro Plaza"),
                Triple(68f, 12f, "Village Bazaar"),
                Triple(-126f, 100f, "Airport Cargo"),
            )[step % 3]
            JobType.BUS -> listOf(
                Triple(-108f, 62f, "Bus Terminal"),
                Triple(-28f, 96f, "Rail Station"),
                Triple(-28f, 34f, "City Hospital"),
                Triple(-76f, -52f, "Supermarket"),
            )[step % 4]
            JobType.FARMER -> listOf(
                Triple(102f, -18f, "West Paddy"),
                Triple(140f, -18f, "East Paddy"),
                Triple(122f, -82f, "Harvest Barn"),
            )[step % 3]
            JobType.SHOPKEEPER -> listOf(
                Triple(68f, 12f, "Bazaar Grocery"),
                Triple(82f, 12f, "Spice Stall"),
            )[step % 2]
            JobType.RESTAURANT -> listOf(
                Triple(-2f, 20f, "Padma Diner"),
                Triple(68f, -10f, "Tea Stall Pickup"),
            )[step % 2]
            JobType.CONSTRUCTION -> listOf(
                Triple(-92f, -38f, "Steel Yard"),
                Triple(-28f, -50f, "Apex Tower Site"),
                Triple(-76f, -94f, "Emerald Tower"),
            )[step % 3]
            JobType.MECHANIC -> listOf(
                Triple(-52f, -52f, "Central Garage"),
                Triple(-10f, -36f, "Roadside Assist"),
            )[step % 2]
            JobType.OFFICE -> listOf(
                Triple(-28f, -18f, "Sohan Center"),
                Triple(-2f, -62f, "National Bank"),
            )[step % 2]
        }
    }

    fun selectMission(missionId: Int) = synchronized(lock) {
        val m = GameplayCatalog.missions.firstOrNull { it.id == missionId } ?: return
        activeMissionId = m.id
        setGps(m.targetX, m.targetZ, m.targetName)
    }

    fun buyShopItem(itemId: String): Boolean = synchronized(lock) {
        val item = GameplayCatalog.shopItems.firstOrNull { it.id == itemId } ?: return false
        if (cash < item.price) {
            pushToast("Not enough cash for ${item.name}.")
            return false
        }
        cash -= item.price
        inventory[itemId] = (inventory[itemId] ?: 0) + 1
        emitSound("cash")
        pushToast("Bought ${item.name}")
        return true
    }

    fun useInventoryItem(itemId: String): Boolean = synchronized(lock) {
        val count = inventory[itemId] ?: 0
        if (count <= 0) return false
        val item = GameplayCatalog.shopItems.firstOrNull { it.id == itemId } ?: return false
        if (item.fuelGain > 0f) {
            val v = vehicles.firstOrNull { it.id == activeVehicleId } ?: findNearestVehicle(8f)
            if (v == null) {
                pushToast("Stand near or drive a vehicle to refuel!")
                return false
            }
            v.fuel = (v.fuel + item.fuelGain).coerceAtMost(v.type.maxFuel)
        }
        if (itemId == "repair_kit") {
            val v = vehicles.firstOrNull { it.id == activeVehicleId } ?: findNearestVehicle(8f) ?: return false
            v.health = 100f
        }
        hunger = (hunger + item.hungerGain).coerceAtMost(100f)
        thirst = (thirst + item.thirstGain).coerceAtMost(100f)
        energy = (energy + item.energyGain).coerceAtMost(100f)
        health = (health + item.healthGain).coerceAtMost(100f)
        inventory[itemId] = count - 1
        emitSound("chime")
        pushToast("Used ${item.name}")
        return true
    }

    fun depositBank(amount: Int) = synchronized(lock) {
        val amt = amount.coerceIn(0, cash)
        if (amt <= 0) return
        cash -= amt
        bank += amt
        emitSound("cash")
        pushToast("Deposited $$amt to National Bank")
    }

    fun withdrawBank(amount: Int) = synchronized(lock) {
        val amt = amount.coerceIn(0, bank)
        if (amt <= 0) return
        bank -= amt
        cash += amt
        emitSound("cash")
        pushToast("Withdrew $$amt from bank")
    }

    fun buyVehicle(vehicleId: String): Boolean = synchronized(lock) {
        val v = vehicles.firstOrNull { it.id == vehicleId } ?: return false
        if (v.owned) return true
        if (cash < v.type.price) {
            pushToast("Need $${v.type.price} cash to buy ${v.type.displayName}.")
            return false
        }
        cash -= v.type.price
        v.owned = true
        emitSound("cash")
        pushToast("Purchased ${v.type.displayName}!")
        return true
    }

    fun spawnVehicleNearPlayer(vehicleId: String) = synchronized(lock) {
        val v = vehicles.firstOrNull { it.id == vehicleId } ?: return
        insideBuilding = null
        var sx = playerX + sin(playerYaw + 1.57f) * 4.5f
        val sz = playerZ - cos(playerYaw + 1.57f) * 4.5f
        if (WorldCatalog.isInRiverWater(sx, sz)) sx = playerX - 4.5f
        v.x = sx; v.z = sz; v.y = WorldCatalog.groundHeightAt(sx, sz)
        v.speed = 0f
        activeVehicleId = v.id
        emitSound("engine_start")
        pushToast("${v.type.displayName} ready!")
    }

    fun refuelVehicle(vehicleId: String) = synchronized(lock) {
        val v = vehicles.firstOrNull { it.id == vehicleId } ?: return
        val cost = 60
        if (cash < cost) {
            pushToast("Need $$cost to refuel.")
            return
        }
        cash -= cost
        v.fuel = v.type.maxFuel
        v.health = 100f
        emitSound("cash")
        pushToast("${v.type.displayName} refueled & serviced!")
    }

    fun repaintVehicle(vehicleId: String, argb: Int) = synchronized(lock) {
        val v = vehicles.firstOrNull { it.id == vehicleId } ?: return
        v.color = argb
        emitSound("chime")
    }

    fun buyBusiness(bizId: String) = synchronized(lock) {
        val def = GameplayCatalog.businesses.firstOrNull { it.id == bizId } ?: return
        val st = businessStates[bizId] ?: return
        if (st.owned) return
        if (cash < def.buyPrice) {
            pushToast("Need $${def.buyPrice} to purchase ${def.name}.")
            return
        }
        cash -= def.buyPrice
        businessStates[bizId] = st.copy(owned = true, stock = 80, employees = 1)
        emitSound("cash")
        gainXp(120)
        pushToast("You now own ${def.name}!")
    }

    fun collectBusinessProfit(bizId: String) = synchronized(lock) {
        val st = businessStates[bizId] ?: return
        if (st.storedProfit <= 0) return
        cash += st.storedProfit
        emitSound("cash")
        pushToast("Collected $${st.storedProfit} profit!")
        businessStates[bizId] = st.copy(storedProfit = 0)
    }

    fun hireEmployee(bizId: String) = synchronized(lock) {
        val st = businessStates[bizId] ?: return
        val cost = 450
        if (!st.owned || cash < cost || st.employees >= 6) return
        cash -= cost
        businessStates[bizId] = st.copy(employees = st.employees + 1, totalExpenses = st.totalExpenses + cost)
        emitSound("chime")
        pushToast("Hired a new staff member!")
    }

    fun restockBusiness(bizId: String) = synchronized(lock) {
        val st = businessStates[bizId] ?: return
        val cost = 180
        if (!st.owned || cash < cost) return
        cash -= cost
        businessStates[bizId] = st.copy(stock = 100, totalExpenses = st.totalExpenses + cost)
        emitSound("chime")
        pushToast("Business restocked to 100%!")
    }

    fun upgradeBusiness(bizId: String) = synchronized(lock) {
        val st = businessStates[bizId] ?: return
        val cost = 1500 * st.level
        if (!st.owned || cash < cost || st.level >= 5) return
        cash -= cost
        businessStates[bizId] = st.copy(level = st.level + 1, totalExpenses = st.totalExpenses + cost)
        emitSound("cash")
        gainXp(80)
        pushToast("Upgraded to Level ${st.level + 1}!")
    }

    fun awardSportReward(sport: SportType, score: Int) = synchronized(lock) {
        val bonusItem = when (sport) {
            SportType.FISHING -> if ((inventory["fishing_rod"] ?: 0) > 0) 60 else 0
            SportType.FOOTBALL -> if ((inventory["football"] ?: 0) > 0) 50 else 0
            SportType.CRICKET -> if ((inventory["cricket_bat"] ?: 0) > 0) 70 else 0
            else -> 0
        }
        val reward = (sport.reward * score / 3).coerceAtLeast(30) + bonusItem
        cash += reward
        if (sport == SportType.GYM) energy = (energy + 35f).coerceAtMost(100f)
        gainXp(30 + score * 10)
        emitSound("cash")
        pushToast("${sport.title} complete! +$$reward")
    }

    fun payTrafficFine() = synchronized(lock) {
        val fine = wantedLevel * 120
        if (fine <= 0) return
        val paid = min(fine, cash)
        cash -= paid
        wantedLevel = 0
        emitSound("chime")
        pushToast("Paid traffic fine ($$paid). Wanted level cleared!")
    }

    private fun gainXp(amount: Int) {
        xp += amount
        val needed = level * 200
        if (xp >= needed) {
            xp -= needed
            level++
            cash += 500
            pushToast("Level Up! Now Level $level (+$500 bonus)")
        }
    }

    fun getNpc(id: String): NpcEntity? = synchronized(lock) {
        npcs.firstOrNull { it.id == id }
    }

    fun buildSnapshot(): HudSnapshot = synchronized(lock) {
        val activeVeh = vehicles.firstOrNull { it.id == activeVehicleId }
        val nearestVeh = if (activeVeh == null) findNearestVehicle(6.5f) else null
        val activeMission = GameplayCatalog.missions.firstOrNull { it.id == activeMissionId }
        val missionDist = if (activeMission != null) {
            sqrt((playerX - activeMission.targetX).pow(2) + (playerZ - activeMission.targetZ).pow(2)).toInt()
        } else 0

        HudSnapshot(
            playerX = playerX,
            playerY = playerY,
            playerZ = playerZ,
            playerYaw = playerYaw,
            isSwimming = isSwimming,
            isInInterior = insideBuilding != null,
            interiorTitle = insideBuilding?.name ?: "",
            districtTitle = if (insideBuilding != null) insideBuilding!!.type.interiorKind?.title ?: "Interior" else WorldCatalog.districtAt(playerX, playerZ).title,
            health = health,
            energy = energy,
            hunger = hunger,
            thirst = thirst,
            cash = cash,
            bank = bank,
            xp = xp,
            level = level,
            wantedLevel = wantedLevel,
            dayNumber = dayNumber,
            timeOfDay = timeOfDay,
            weather = weather,
            season = season,
            cameraMode = cameraMode,
            inVehicle = activeVeh != null,
            vehicleName = activeVeh?.type?.displayName ?: "",
            vehicleSpeedKmh = activeVeh?.let { (abs(it.speed) * 4.2f).toInt() } ?: 0,
            vehicleFuel = activeVeh?.let { (it.fuel / it.type.maxFuel * 100f) } ?: 100f,
            vehicleHeadlights = activeVeh?.headlightsOn ?: false,
            canEnterVehicle = nearestVeh != null && insideBuilding == null,
            nearestVehicleName = nearestVeh?.type?.displayName ?: "",
            activeMissionTitle = activeMission?.title ?: "All Missions Done",
            activeMissionTarget = activeMission?.targetName ?: "",
            activeMissionDist = missionDist,
            activeMissionX = activeMission?.targetX,
            activeMissionZ = activeMission?.targetZ,
            completedMissionsCount = completedMissions.size,
            gpsX = gpsX,
            gpsZ = gpsZ,
            gpsLabel = gpsLabel,
            activeJob = activeJob,
            interactPrompt = currentPrompt,
            nearbyNpcs = npcs.filter { abs(it.x - playerX) < 65f && abs(it.z - playerZ) < 65f }.map {
                MiniMapDot(it.x, it.z, if (it.role == NpcRole.POLICE) 0xFF3B82F6.toInt() else 0xFFE2E8F0.toInt(), 2.2f)
            },
            nearbyVehicles = vehicles.map {
                MiniMapDot(it.x, it.z, if (it.owned) 0xFF22C55E.toInt() else 0xFFF59E0B.toInt(), 3.0f)
            },
            toastText = toastText,
            toastSeq = toastSeq,
        )
    }

    private fun lerpAngle(from: Float, to: Float, t: Float): Float {
        var diff = (to - from) % (Math.PI.toFloat() * 2f)
        if (diff > Math.PI) diff -= Math.PI.toFloat() * 2f
        if (diff < -Math.PI) diff += Math.PI.toFloat() * 2f
        return from + diff * t
    }
}
