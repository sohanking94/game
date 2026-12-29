package com.example.engine

import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.*
import com.example.world.WorldCatalog
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*
import kotlin.random.Random

class WorldGlRenderer(
    private val engine: GameWorldEngine,
    private val onHudTick: (HudSnapshot) -> Unit,
) : GLSurfaceView.Renderer {

    private lateinit var shader: ShaderProgram

    // Static batched meshes (ultra-fast rendering!)
    private lateinit var terrainMesh: GlMesh
    private lateinit var roadsMesh: GlMesh
    private lateinit var waterMesh: GlMesh
    private lateinit var buildingsMesh: GlMesh
    private lateinit var glassMesh: GlMesh
    private lateinit var propsMesh: GlMesh
    private lateinit var lampsGlowMesh: GlMesh
    private lateinit var interiorMesh: GlMesh

    // Unit reusable primitives for dynamic objects
    private lateinit var unitCube: GlMesh
    private lateinit var unitCyl: GlMesh
    private lateinit var sunOrb: GlMesh
    private lateinit var shadowDisc: GlMesh
    private lateinit var beaconRing: GlMesh
    private lateinit var beaconPillar: GlMesh
    private lateinit var cloudMesh: GlMesh
    private lateinit var rainMesh: GlMesh

    // Matrices (pre-allocated to avoid GC churn)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val childMatrix = FloatArray(16)

    private var lastFrameNs = 0L
    private var hudAccum = 0f

    // Rain particle offsets
    private val rainSeeds = FloatArray(240 * 3) { i ->
        when (i % 3) {
            0 -> (Random.nextFloat() - 0.5f) * 55f
            1 -> Random.nextFloat() * 28f
            else -> (Random.nextFloat() - 0.5f) * 55f
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        shader = ShaderProgram()
        buildStaticWorld()
        buildPrimitives()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, w, h)
        val aspect = w.toFloat() / h.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 58f, aspect, 0.25f, 340f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastFrameNs == 0L) 0.016f else ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNs = now

        engine.step(dt)
        hudAccum += dt
        if (hudAccum >= 0.065f) { // ~15 Hz smooth HUD updates
            hudAccum = 0f
            onHudTick(engine.buildSnapshot())
        }

        // Snapshot minimal frame state under lock
        val inside: WorldBuilding?
        val px: Float; val py: Float; val pz: Float; val pyaw: Float
        val animPhase: Float; val moveSpd: Float; val swimming: Boolean
        val timeOfDay: Float; val weather: WeatherType; val season: Season
        val camMode: CameraMode; val camYawOff: Float; val camPitch: Float
        val animT: Float
        val quality: GraphicsQuality
        val custom: CharacterCustomization
        val activeVehId: String?
        val gpsX: Float?; val gpsZ: Float?
        val missionX: Float?; val missionZ: Float?
        val jobX: Float?; val jobZ: Float?

        synchronized(engine.lock) {
            inside = engine.insideBuilding
            px = engine.playerX; py = engine.playerY; pz = engine.playerZ; pyaw = engine.playerYaw
            animPhase = engine.playerAnimPhase; moveSpd = engine.playerMoveSpeed; swimming = engine.isSwimming
            timeOfDay = engine.timeOfDay; weather = engine.weather; season = engine.season
            camMode = engine.cameraMode; camYawOff = engine.cameraYawOffset; camPitch = engine.cameraPitch
            animT = engine.animTime
            quality = engine.settings.graphicsQuality
            custom = engine.customization
            activeVehId = engine.activeVehicleId
            gpsX = engine.gpsX; gpsZ = engine.gpsZ
            val m = com.example.world.GameplayCatalog.missions.firstOrNull { it.id == engine.activeMissionId }
            missionX = m?.targetX; missionZ = m?.targetZ
            jobX = engine.activeJob?.targetX; jobZ = engine.activeJob?.targetZ
        }

        // Compute dynamic sun / sky / fog palette
        val lighting = computeAtmosphere(timeOfDay, weather)
        if (inside != null) {
            GLES20.glClearColor(0.08f, 0.10f, 0.13f, 1f)
        } else {
            GLES20.glClearColor(lighting.fogR, lighting.fogG, lighting.fogB, 1f)
        }
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Compute camera eye + target
        val camYaw = if (activeVehId != null && camMode == CameraMode.THIRD_PERSON) pyaw + camYawOff else camYawOff
        val eyeX: Float; val eyeY: Float; val eyeZ: Float
        val tgtX: Float; val tgtY: Float; val tgtZ: Float

        if (inside != null) {
            eyeX = px + sin(camYaw) * 5.2f
            eyeY = 3.2f
            eyeZ = pz + cos(camYaw) * 5.2f
            tgtX = px; tgtY = 1.2f; tgtZ = pz
        } else if (camMode == CameraMode.FIRST_PERSON) {
            eyeX = px
            eyeY = py + if (activeVehId != null) 1.35f else 1.72f
            eyeZ = pz
            tgtX = eyeX - sin(pyaw + camYawOff) * 10f
            tgtY = eyeY - sin(camPitch - 0.15f) * 4f
            tgtZ = eyeZ - cos(pyaw + camYawOff) * 10f
        } else {
            val camDist = if (activeVehId != null) 10.2f else 7.6f
            val pitch = camPitch.coerceIn(0.14f, 0.85f)
            eyeX = px + sin(camYaw) * cos(pitch) * camDist
            eyeY = py + 1.6f + sin(pitch) * camDist
            eyeZ = pz + cos(camYaw) * cos(pitch) * camDist
            tgtX = px; tgtY = py + 1.3f; tgtZ = pz
        }

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, tgtX, tgtY, tgtZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        shader.use()
        GLES20.glUniform3f(shader.uSunDir, lighting.sunX, lighting.sunY, lighting.sunZ)
        GLES20.glUniform3f(shader.uSunColor, lighting.sunR, lighting.sunG, lighting.sunB)
        GLES20.glUniform3f(shader.uSkyAmbient, lighting.skyR, lighting.skyG, lighting.skyB)
        GLES20.glUniform3f(shader.uGroundAmbient, lighting.gndR, lighting.gndG, lighting.gndB)
        GLES20.glUniform3f(shader.uFogColor, lighting.fogR, lighting.fogG, lighting.fogB)
        val fogDens = if (inside != null) 0.008f else lighting.fogDensity
        GLES20.glUniform1f(shader.uFogDensity, fogDens)
        GLES20.glUniform3f(shader.uCameraPos, eyeX, eyeY, eyeZ)

        if (inside != null) {
            drawInteriorScene(inside)
            if (camMode == CameraMode.THIRD_PERSON) {
                drawCharacter(px, py, pz, pyaw, animPhase, moveSpd, false, custom.skinColor, custom.shirtColor, custom.pantsColor, custom.hairColor, custom.shoeColor, custom.bodyScale, custom.accessory)
            }
            return
        }

        // === OUTDOOR OPEN WORLD ===
        // 1. Sun/Moon orb
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, px + lighting.sunX * 140f, max(12f, lighting.sunY * 140f), pz + lighting.sunZ * 140f)
        Matrix.scaleM(modelMatrix, 0, 8f, 8f, 8f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        shader.draw(sunOrb, mvpMatrix, modelMatrix, specular = 0f, emissive = 1.0f, tintR = lighting.sunOrbR, tintG = lighting.sunOrbG, tintB = lighting.sunOrbB)

        // 2. Terrain (with subtle seasonal foliage/grass tint!)
        val (sR, sG, sB) = when (season) {
            Season.SPRING -> Triple(1.0f, 1.04f, 0.96f)
            Season.SUMMER -> Triple(1.06f, 1.02f, 0.88f)
            Season.MONSOON -> Triple(0.86f, 1.08f, 0.90f)
            Season.WINTER -> Triple(0.95f, 0.97f, 1.06f)
        }
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        shader.draw(terrainMesh, mvpMatrix, modelMatrix, specular = 0.02f, tintR = sR, tintG = sG, tintB = sB)
        shader.draw(roadsMesh, mvpMatrix, modelMatrix, specular = 0.08f)

        // 3. Static Buildings & Glossy Glass Bands
        val isNight = timeOfDay < 6.3f || timeOfDay > 17.8f
        shader.draw(buildingsMesh, mvpMatrix, modelMatrix, specular = 0.16f)
        shader.draw(
            glassMesh, mvpMatrix, modelMatrix,
            specular = if (isNight) 0.25f else 0.75f,
            emissive = if (isNight) 0.85f else 0.05f,
            tintR = if (isNight) 1.25f else 1f,
            tintG = if (isNight) 1.08f else 1f,
            tintB = if (isNight) 0.70f else 1f,
        )

        // 4. Props (trees, palms, banyans, lamp posts, boats, umbrellas)
        if (quality.showProps) {
            shader.draw(propsMesh, mvpMatrix, modelMatrix, specular = 0.05f, tintR = sR, tintG = sG, tintB = sB)
        }

        // 5. Street lamp warm glow at dusk/night/rain
        val lampsOn = isNight || weather == WeatherType.RAIN || weather == WeatherType.STORM
        shader.draw(
            lampsGlowMesh, mvpMatrix, modelMatrix,
            specular = 0f,
            emissive = if (lampsOn) 1.0f else 0.0f,
            tintR = 1f, tintG = if (lampsOn) 0.92f else 0.8f, tintB = if (lampsOn) 0.65f else 0.75f,
        )

        // 6. Traffic Lights (live red/yellow/green bulbs)
        drawTrafficLights(px, pz)

        // 7. Animated Vehicles
        val vehList = synchronized(engine.lock) { engine.vehicles.toList() }
        for (v in vehList) {
            if (distSq(v.x, v.z, px, pz) > quality.drawDistance * quality.drawDistance) continue
            drawVehicle(v)
        }

        // 8. Articulated NPCs (culled by draw distance)
        val npcList = synchronized(engine.lock) { engine.npcs.toList() }
        val maxNpcDistSq = min(quality.drawDistance, 95f).let { it * it }
        for (npc in npcList) {
            if (distSq(npc.x, npc.z, px, pz) > maxNpcDistSq) continue
            val npcMove = if (npc.state == NpcState.WALKING) 2.2f else 0f
            drawCharacter(npc.x, 0f, npc.z, npc.yaw, npc.animPhase, npcMove, false, npc.skinColor, npc.shirtColor, npc.pantsColor, npc.hairColor, 0xFF1F2937.toInt(), npc.scale, if (npc.role == NpcRole.POLICE) 1 else 0)
        }

        // 9. Player Character (hidden in 1P mode or inside vehicle)
        if (camMode == CameraMode.THIRD_PERSON && activeVehId == null) {
            drawCharacter(px, py, pz, pyaw, animPhase, moveSpd, swimming, custom.skinColor, custom.shirtColor, custom.pantsColor, custom.hairColor, custom.shoeColor, custom.bodyScale, custom.accessory)
        }

        // 10. Animated Padma River water surface
        val waveY = sin(animT * 1.9f) * 0.04f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, waveY, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        shader.draw(waterMesh, mvpMatrix, modelMatrix, specular = 0.85f, emissive = 0.06f)

        // 11. Active Mission / Job / GPS glowing beacons
        missionX?.let { mx -> missionZ?.let { mz -> drawBeacon(mx, mz, animT, 0.96f, 0.62f, 0.04f) } }
        jobX?.let { jx -> jobZ?.let { jz -> drawBeacon(jx, jz, animT, 0.13f, 0.77f, 0.37f) } }
        gpsX?.let { gx -> gpsZ?.let { gz -> drawBeacon(gx, gz, animT, 0.02f, 0.71f, 0.83f) } }

        // 12. Drifting sky clouds
        drawClouds(px, pz, animT, weather)

        // 13. Rain / Thunderstorm streaks
        if (weather == WeatherType.RAIN || weather == WeatherType.STORM) {
            drawRain(px, pz, animT, quality.rainCount)
        }
    }

    private fun drawInteriorScene(b: WorldBuilding) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        shader.draw(interiorMesh, mvpMatrix, modelMatrix, specular = 0.12f)
        // Warm glowing ceiling light panel
        drawBox(0f, 3.65f, 0f, 3.2f, 0.12f, 1.8f, 1f, 0.96f, 0.82f, emissive = 1.0f)
        // Exit mat glowing emerald at Z = 4.6
        drawBox(0f, 0.04f, 4.6f, 2.6f, 0.06f, 1.2f, 0.13f, 0.77f, 0.37f, emissive = 0.55f)
        // Context-specific hero furniture piece
        when (b.type.interiorKind) {
            InteriorKind.HOUSE, InteriorKind.HOTEL -> {
                drawBox(-3.6f, 0.45f, -3.2f, 2.6f, 0.7f, 3.2f, 0.92f, 0.94f, 0.97f) // Bed mattress
                drawBox(-3.6f, 0.85f, -4.2f, 2.3f, 0.35f, 0.8f, 0.13f, 0.77f, 0.37f) // Pillows
                drawBox(3.4f, 0.45f, -2.8f, 3.0f, 0.75f, 1.3f, 0.52f, 0.33f, 0.18f) // Wooden table
            }
            InteriorKind.BANK -> {
                drawBox(0f, 0.6f, -3.4f, 7.6f, 1.1f, 1.0f, 0.25f, 0.33f, 0.44f) // Teller counter
                drawBox(-4.8f, 1.0f, -2.0f, 1.1f, 2.0f, 0.9f, 0.06f, 0.65f, 0.91f, emissive = 0.25f) // ATM
            }
            InteriorKind.GARAGE -> {
                drawBox(0f, 0.7f, -2.2f, 3.8f, 1.0f, 1.9f, 0.93f, 0.27f, 0.27f) // Service car bay
                drawBox(-4.6f, 0.6f, -3.6f, 2.2f, 1.2f, 0.8f, 0.97f, 0.45f, 0.09f) // Tool chest
            }
            InteriorKind.HOSPITAL -> {
                drawBox(-3.4f, 0.5f, -2.8f, 2.2f, 0.65f, 3.2f, 0.95f, 0.97f, 1.0f) // Clinic bed
                drawBox(3.2f, 0.6f, -3.2f, 3.4f, 1.1f, 1.0f, 0.93f, 0.27f, 0.27f) // Reception desk
            }
            else -> {
                // Shop / Restaurant / School counter & shelves
                drawBox(0f, 0.55f, -3.0f, 7.2f, 1.0f, 1.1f, 0.65f, 0.36f, 0.12f)
                drawBox(-4.2f, 1.1f, -0.5f, 1.0f, 2.1f, 4.0f, 0.22f, 0.55f, 0.32f)
                drawBox(4.2f, 1.1f, -0.5f, 1.0f, 2.1f, 4.0f, 0.85f, 0.55f, 0.18f)
            }
        }
    }

    private fun drawTrafficLights(px: Float, pz: Float) {
        val lights = synchronized(engine.lock) { engine.trafficLights.toList() }
        for (tl in lights) {
            if (distSq(tl.x, tl.z, px, pz) > 125f * 125f) continue
            // Pole
            drawBox(tl.x + 5.6f, 2.6f, tl.z + 5.6f, 0.25f, 5.2f, 0.25f, 0.22f, 0.26f, 0.32f)
            // Housing box
            drawBox(tl.x + 5.6f, 5.2f, tl.z + 5.6f, 0.7f, 1.6f, 0.65f, 0.09f, 0.11f, 0.14f)
            val rOn = !tl.isNorthSouthGreen && !tl.isYellow
            val yOn = tl.isYellow
            val gOn = tl.isNorthSouthGreen && !tl.isYellow
            drawBox(tl.x + 5.6f, 5.65f, tl.z + 5.95f, 0.38f, 0.38f, 0.1f, if (rOn) 1f else 0.22f, if (rOn) 0.18f else 0.05f, 0.08f, emissive = if (rOn) 1f else 0f)
            drawBox(tl.x + 5.6f, 5.2f, tl.z + 5.95f, 0.38f, 0.38f, 0.1f, if (yOn) 1f else 0.22f, if (yOn) 0.8f else 0.16f, 0.06f, emissive = if (yOn) 1f else 0f)
            drawBox(tl.x + 5.6f, 4.75f, tl.z + 5.95f, 0.38f, 0.38f, 0.1f, 0.08f, if (gOn) 1f else 0.2f, if (gOn) 0.38f else 0.08f, emissive = if (gOn) 1f else 0f)
        }
    }

    private fun drawVehicle(v: VehicleEntity) {
        val spec = v.type
        // Soft ground contact shadow
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, v.x, v.y + 0.04f, v.z)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, spec.width * 1.15f, 1f, spec.length * 1.05f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        shader.draw(shadowDisc, mvpMatrix, modelMatrix, specular = 0f, tintR = 0.03f, tintG = 0.05f, tintB = 0.07f, tintA = 0.48f)

        val r = Color.red(v.color) / 255f
        val g = Color.green(v.color) / 255f
        val b = Color.blue(v.color) / 255f

        // Base transform with suspension pitch/roll
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, v.x, v.y + 0.48f, v.z)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.bodyPitch.toDouble()).toFloat(), 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.bodyRoll.toDouble()).toFloat(), 0f, 0f, 1f)

        // Chassis body
        val bodyH = if (spec == VehicleType.BUS || spec == VehicleType.TRUCK) spec.height * 0.65f else spec.height * 0.48f
        drawChildBox(modelMatrix, 0f, bodyH * 0.5f, 0f, spec.width, bodyH, spec.length, r, g, b, specular = 0.65f)

        // Upper cabin / windshield
        if (spec != VehicleType.MOTORCYCLE && spec != VehicleType.BICYCLE) {
            val cabW = spec.width * 0.86f
            val cabH = spec.height * 0.45f
            val cabL = if (spec == VehicleType.BUS) spec.length * 0.92f else if (spec == VehicleType.TRUCK) spec.length * 0.34f else spec.length * 0.52f
            val cabZ = if (spec == VehicleType.TRUCK) -spec.length * 0.28f else 0.1f
            drawChildBox(modelMatrix, 0f, bodyH + cabH * 0.45f, cabZ, cabW, cabH, cabL, 0.14f, 0.22f, 0.30f, specular = 0.9f)
            // Roof cap
            drawChildBox(modelMatrix, 0f, bodyH + cabH * 0.90f, cabZ, cabW * 0.96f, 0.14f, cabL * 0.92f, r, g, b, specular = 0.55f)
            // Truck cargo box
            if (spec == VehicleType.TRUCK) {
                drawChildBox(modelMatrix, 0f, bodyH + 0.95f, spec.length * 0.16f, spec.width * 0.96f, 1.85f, spec.length * 0.60f, 0.88f, 0.90f, 0.92f, specular = 0.2f)
            }
        } else {
            // Rider seat + handlebars
            drawChildBox(modelMatrix, 0f, 0.52f, -spec.length * 0.28f, spec.width * 1.1f, 0.12f, 0.18f, 0.15f, 0.18f, 0.22f, specular = 0.4f)
        }

        // Headlights (front = -Z) & Taillights (back = +Z)
        val lightEm = if (v.headlightsOn) 1.0f else 0.15f
        val hlX = spec.width * 0.34f
        drawChildBox(modelMatrix, -hlX, bodyH * 0.55f, -spec.length * 0.51f, 0.32f, 0.2f, 0.12f, 1f, 0.96f, 0.72f, emissive = lightEm)
        drawChildBox(modelMatrix, hlX, bodyH * 0.55f, -spec.length * 0.51f, 0.32f, 0.2f, 0.12f, 1f, 0.96f, 0.72f, emissive = lightEm)
        drawChildBox(modelMatrix, -hlX, bodyH * 0.55f, spec.length * 0.51f, 0.36f, 0.18f, 0.1f, 0.98f, 0.16f, 0.16f, emissive = 0.75f)
        drawChildBox(modelMatrix, hlX, bodyH * 0.55f, spec.length * 0.51f, 0.36f, 0.18f, 0.1f, 0.98f, 0.16f, 0.16f, emissive = 0.75f)

        // Flashing Police / Ambulance roof lightbar
        if (spec.isEmergency) {
            val flash = sin(v.sirenPhase) > 0f
            val ly = spec.height + 0.18f
            drawChildBox(modelMatrix, -0.35f, ly, -0.1f, 0.42f, 0.22f, 0.32f, if (flash) 1f else 0.2f, 0.1f, 0.12f, emissive = if (flash) 1f else 0f)
            drawChildBox(modelMatrix, 0.35f, ly, -0.1f, 0.42f, 0.22f, 0.32f, 0.1f, 0.35f, if (!flash) 1f else 0.2f, emissive = if (!flash) 1f else 0f)
        }

        // 4 spinning wheels (or 2 for cycle/moto)
        val wx = if (spec == VehicleType.MOTORCYCLE || spec == VehicleType.BICYCLE) 0f else spec.width * 0.48f
        val wz = spec.length * 0.31f
        val wheelPositions = if (wx == 0f) listOf(0f to -wz, 0f to wz) else listOf(-wx to -wz, wx to -wz, -wx to wz, wx to wz)
        val wheelR = if (spec == VehicleType.TRUCK || spec == VehicleType.BUS) 0.48f else 0.38f
        for ((ox, oz) in wheelPositions) {
            drawChildBox(modelMatrix, ox, -0.12f, oz, 0.28f, wheelR * 2f, wheelR * 2f, 0.11f, 0.12f, 0.14f, specular = 0.15f)
        }
    }

    private fun drawCharacter(
        x: Float, y: Float, z: Float, yaw: Float, animPhase: Float, moveSpeed: Float,
        swimming: Boolean, skinArgb: Int, shirtArgb: Int, pantsArgb: Int, hairArgb: Int,
        shoeArgb: Int, scale: Float, accessory: Int,
    ) {
        // Blob contact shadow
        if (!swimming) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, WorldCatalog.groundHeightAt(x, z) + 0.03f, z)
            Matrix.scaleM(modelMatrix, 0, 0.95f * scale, 1f, 0.95f * scale)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            shader.draw(shadowDisc, mvpMatrix, modelMatrix, specular = 0f, tintR = 0.04f, tintG = 0.05f, tintB = 0.06f, tintA = 0.42f)
        }

        val swing = if (moveSpeed > 0.3f) sin(animPhase) * (if (swimming) 0.85f else 0.48f) else 0f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        if (swimming) Matrix.rotateM(modelMatrix, 0, -58f, 1f, 0f, 0f)

        val skR = Color.red(skinArgb) / 255f; val skG = Color.green(skinArgb) / 255f; val skB = Color.blue(skinArgb) / 255f
        val shR = Color.red(shirtArgb) / 255f; val shG = Color.green(shirtArgb) / 255f; val shB = Color.blue(shirtArgb) / 255f
        val ptR = Color.red(pantsArgb) / 255f; val ptG = Color.green(pantsArgb) / 255f; val ptB = Color.blue(pantsArgb) / 255f
        val hrR = Color.red(hairArgb) / 255f; val hrG = Color.green(hairArgb) / 255f; val hrB = Color.blue(hairArgb) / 255f
        val soR = Color.red(shoeArgb) / 255f; val soG = Color.green(shoeArgb) / 255f; val soB = Color.blue(shoeArgb) / 255f

        // Legs + shoes
        drawLimb(modelMatrix, -0.14f, 0.72f, 0f, swing, 0.21f, 0.62f, 0.22f, ptR, ptG, ptB)
        drawLimb(modelMatrix, 0.14f, 0.72f, 0f, -swing, 0.21f, 0.62f, 0.22f, ptR, ptG, ptB)
        drawLimb(modelMatrix, -0.14f, 0.18f, 0f, swing * 0.6f, 0.21f, 0.14f, 0.28f, soR, soG, soB)
        drawLimb(modelMatrix, 0.14f, 0.18f, 0f, -swing * 0.6f, 0.21f, 0.14f, 0.28f, soR, soG, soB)

        // Torso
        drawChildBox(modelMatrix, 0f, 1.08f, 0f, 0.56f, 0.68f, 0.32f, shR, shG, shB)
        // Arms
        drawLimb(modelMatrix, -0.38f, 1.36f, 0f, -swing, 0.17f, 0.56f, 0.18f, shR, shG, shB)
        drawLimb(modelMatrix, 0.38f, 1.36f, 0f, swing, 0.17f, 0.56f, 0.18f, shR, shG, shB)
        // Hands
        drawLimb(modelMatrix, -0.38f, 0.86f, 0f, -swing, 0.14f, 0.14f, 0.14f, skR, skG, skB)
        drawLimb(modelMatrix, 0.38f, 0.86f, 0f, swing, 0.14f, 0.14f, 0.14f, skR, skG, skB)

        // Head & hair
        drawChildBox(modelMatrix, 0f, 1.62f, 0f, 0.36f, 0.36f, 0.36f, skR, skG, skB)
        drawChildBox(modelMatrix, 0f, 1.79f, 0.02f, 0.38f, 0.12f, 0.38f, hrR, hrG, hrB)

        // Accessories: 1=Cap, 2=Glasses, 3=Cap+Glasses, 4=Panjabi Scarf
        if (accessory == 1 || accessory == 3) {
            drawChildBox(modelMatrix, 0f, 1.84f, -0.05f, 0.40f, 0.10f, 0.46f, 0.96f, 0.62f, 0.04f)
        }
        if (accessory == 2 || accessory == 3) {
            drawChildBox(modelMatrix, 0f, 1.65f, -0.19f, 0.32f, 0.08f, 0.04f, 0.08f, 0.10f, 0.14f, specular = 0.9f)
        }
        if (accessory == 4) {
            drawChildBox(modelMatrix, 0f, 1.38f, -0.17f, 0.28f, 0.16f, 0.08f, 0.98f, 0.80f, 0.18f)
        }
    }

    private fun drawLimb(parent: FloatArray, px: Float, pivotY: Float, pz: Float, rotXRad: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float) {
        val local = FloatArray(16)
        Matrix.setIdentityM(local, 0)
        Matrix.translateM(local, 0, px, pivotY, pz)
        Matrix.rotateM(local, 0, Math.toDegrees(rotXRad.toDouble()).toFloat(), 1f, 0f, 0f)
        Matrix.translateM(local, 0, 0f, -sy * 0.5f, 0f)
        Matrix.scaleM(local, 0, sx, sy, sz)
        Matrix.multiplyMM(childMatrix, 0, parent, 0, local, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, childMatrix, 0)
        shader.draw(unitCube, mvpMatrix, childMatrix, specular = 0.08f, tintR = r, tintG = g, tintB = b)
    }

    private fun drawChildBox(parent: FloatArray, ox: Float, oy: Float, oz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, specular: Float = 0.12f, emissive: Float = 0f) {
        val local = FloatArray(16)
        Matrix.setIdentityM(local, 0)
        Matrix.translateM(local, 0, ox, oy, oz)
        Matrix.scaleM(local, 0, sx, sy, sz)
        Matrix.multiplyMM(childMatrix, 0, parent, 0, local, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, childMatrix, 0)
        shader.draw(unitCube, mvpMatrix, childMatrix, specular = specular, emissive = emissive, tintR = r, tintG = g, tintB = b)
    }

    private fun drawBox(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, emissive: Float = 0f) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        shader.draw(unitCube, mvpMatrix, modelMatrix, specular = 0.1f, emissive = emissive, tintR = r, tintG = g, tintB = b)
    }

    private fun drawBeacon(x: Float, z: Float, animT: Float, r: Float, g: Float, b: Float) {
        val gy = WorldCatalog.groundHeightAt(x, z)
        val pulse = 1.0f + sin(animT * 3.8f) * 0.16f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, gy + 0.14f, z)
        Matrix.scaleM(modelMatrix, 0, pulse, 1f, pulse)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        shader.draw(beaconRing, mvpMatrix, modelMatrix, specular = 0f, emissive = 1.0f, tintR = r, tintG = g, tintB = b, tintA = 0.9f)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, gy + 12f, z)
        Matrix.scaleM(modelMatrix, 0, 0.7f, 24f, 0.7f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        shader.draw(beaconPillar, mvpMatrix, modelMatrix, specular = 0f, emissive = 1.0f, tintR = r, tintG = g, tintB = b, tintA = 0.24f)
    }

    private fun drawClouds(px: Float, pz: Float, animT: Float, weather: WeatherType) {
        val shade = if (weather == WeatherType.STORM) 0.50f else if (weather == WeatherType.RAIN || weather == WeatherType.CLOUDY) 0.72f else 0.98f
        val drift = (animT * 1.4f) % 160f
        val offsets = listOf(-80f to -60f, -20f to -110f, 55f to -40f, 110f to 30f, -65f to 55f, 15f to 95f)
        for ((ox, oz) in offsets) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, ((ox + drift + 160f) % 240f) - 120f + px * 0.2f, 56f, oz + pz * 0.2f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            shader.draw(cloudMesh, mvpMatrix, modelMatrix, specular = 0f, emissive = 0.25f, tintR = shade, tintG = shade, tintB = shade * 1.02f, tintA = 0.85f)
        }
    }

    private fun drawRain(px: Float, pz: Float, animT: Float, count: Int) {
        val n = count.coerceAtMost(240)
        for (i in 0 until n) {
            val rx = px + rainSeeds[i * 3]
            val ry = ((rainSeeds[i * 3 + 1] - animT * 32f) % 28f + 28f) % 28f
            val rz = pz + rainSeeds[i * 3 + 2]
            drawBox(rx, ry, rz, 0.06f, 1.35f, 0.06f, 0.72f, 0.86f, 1.0f, emissive = 0.45f)
        }
    }

    // === STATIC WORLD BUILDER ===
    private fun buildStaticWorld() {
        val terrain = MeshBuilder(16384)
        // West City Grass + East Village Grass (split around river X=[26, 54])
        terrain.flatRect(-69f, -0.02f, 0f, 190f, 325f, 0xFF3E7A38.toInt())
        terrain.flatRect(112f, -0.02f, 0f, 116f, 325f, 0xFF4F9A3D.toInt())
        // Sandy riverbanks
        terrain.flatRect(25f, -0.04f, 0f, 4f, 325f, 0xFFC2A878.toInt())
        terrain.flatRect(55f, -0.04f, 0f, 4f, 325f, 0xFFC2A878.toInt())
        // Riverbed beneath water
        terrain.flatRect(40f, -1.55f, 0f, 30f, 325f, 0xFF1A434E.toInt())
        // Rice fields (emerald paddies with irrigation bunds)
        for (rf in WorldCatalog.riceFields) {
            val cx = (rf.xMin + rf.xMax) * 0.5f; val cz = (rf.zMin + rf.zMax) * 0.5f
            val sx = rf.xMax - rf.xMin; val sz = rf.zMax - rf.zMin
            terrain.box(cx, -0.05f, cz, sx + 0.8f, 0.22f, sz + 0.8f, 0xFF7B6340.toInt())
            terrain.flatRect(cx, 0.19f, cz, sx - 0.4f, sz - 0.4f, rf.color)
            terrain.flatRect(cx, 0.21f, cz, sx * 0.96f, 0.35f, 0xFF76B848.toInt())
        }
        // Football pitch & Cricket ground
        val fp = WorldCatalog.footballPitch
        terrain.flatRect((fp.xMin + fp.xMax) * 0.5f, 0.03f, (fp.zMin + fp.zMax) * 0.5f, fp.xMax - fp.xMin, fp.zMax - fp.zMin, fp.color)
        terrain.flatRect((fp.xMin + fp.xMax) * 0.5f, 0.05f, (fp.zMin + fp.zMax) * 0.5f, 0.35f, fp.zMax - fp.zMin, 0xFFF8FAFC.toInt())
        val cr = WorldCatalog.cricketField
        terrain.flatRect((cr.xMin + cr.xMax) * 0.5f, 0.03f, (cr.zMin + cr.zMax) * 0.5f, cr.xMax - cr.xMin, cr.zMax - cr.zMin, cr.color)
        terrain.flatRect((cr.xMin + cr.xMax) * 0.5f, 0.06f, (cr.zMin + cr.zMax) * 0.5f, 2.6f, 12f, 0xFFD4A373.toInt())
        // Airport Runway
        val rw = WorldCatalog.airportRunway
        terrain.flatRect((rw.xMin + rw.xMax) * 0.5f, 0.04f, (rw.zMin + rw.zMax) * 0.5f, rw.xMax - rw.xMin, rw.zMax - rw.zMin, rw.color)
        for (rx in -152..-114 step 6) {
            terrain.flatRect(rx.toFloat(), 0.06f, 110f, 3.2f, 0.35f, 0xFFF8FAFC.toInt())
        }
        terrainMesh = terrain.build()

        // Roads, sidewalks, dashed markings, bridges & village ghat pier
        val roads = MeshBuilder(16384)
        val asphalt = 0xFF283038.toInt()
        val sidewalk = 0xFF94A3B8.toInt()
        val laneYellow = 0xFFF5C542.toInt()
        val ruralRoad = 0xFFA4805A.toInt()

        // City East-West avenues
        for (rz in listOf(-88f, -40f, 0f, 40f, 88f)) {
            val maxX = if (rz == -40f || rz == 40f) 26f else 22f
            val minX = -150f
            val cx = (minX + maxX) * 0.5f
            val len = maxX - minX
            roads.flatRect(cx, 0.02f, rz, len, 13.6f, sidewalk)
            roads.flatRect(cx, 0.04f, rz, len, 10.6f, asphalt)
            var lx = minX + 4f
            while (lx < maxX - 3f) {
                roads.flatRect(lx, 0.06f, rz, 2.8f, 0.25f, laneYellow)
                lx += 7f
            }
        }
        // City North-South avenues
        for (rx in listOf(-100f, -52f, -8f)) {
            roads.flatRect(rx, 0.02f, -4f, 13.6f, 224f, sidewalk)
            roads.flatRect(rx, 0.04f, -4f, 10.6f, 224f, asphalt)
            var lz = -108f
            while (lz < 102f) {
                roads.flatRect(rx, 0.06f, lz, 0.25f, 2.8f, laneYellow)
                lz += 7f
            }
        }
        // Two wide modern bridges across the river
        for (bz in listOf(-40f, 40f)) {
            roads.box(40f, -0.25f, bz, 32f, 0.80f, 12.8f, 0xFF64748B.toInt())
            roads.flatRect(40f, 0.57f, bz, 32f, 10.2f, asphalt)
            // Side guard rails
            roads.box(40f, 0.55f, bz - 6.0f, 32f, 1.1f, 0.55f, 0xFFE2E8F0.toInt())
            roads.box(40f, 0.55f, bz + 6.0f, 32f, 1.1f, 0.55f, 0xFFE2E8F0.toInt())
            // Iconic bridge cable towers
            roads.box(34f, 0.5f, bz - 6.0f, 1.4f, 14f, 1.4f, 0xFFF8FAFC.toInt())
            roads.box(34f, 0.5f, bz + 6.0f, 1.4f, 14f, 1.4f, 0xFFF8FAFC.toInt())
            roads.box(46f, 0.5f, bz - 6.0f, 1.4f, 14f, 1.4f, 0xFFF8FAFC.toInt())
            roads.box(46f, 0.5f, bz + 6.0f, 1.4f, 14f, 1.4f, 0xFFF8FAFC.toInt())
            roads.box(34f, 13.8f, bz, 1.2f, 1.0f, 12.6f, 0xFFF59E0B.toInt())
            roads.box(46f, 13.8f, bz, 1.2f, 1.0f, 12.6f, 0xFFF59E0B.toInt())
            for (lx in listOf(28f, 34f, 40f, 46f, 52f)) {
                roads.flatRect(lx, 0.59f, bz, 2.8f, 0.25f, laneYellow)
            }
        }
        // Village brick/dirt roads
        for (rz in listOf(-40f, 0f, 40f)) {
            roads.flatRect(104f, 0.03f, rz, 100f, 8.2f, ruralRoad)
        }
        roads.flatRect(76f, 0.03f, 0f, 8.2f, 160f, ruralRoad)
        roads.flatRect(122f, 0.03f, -10f, 7.6f, 156f, ruralRoad)
        // Padma Fishing Ghat wooden pier
        roads.box(55f, -0.3f, 0f, 11f, 0.55f, 6.2f, 0xFF78350F.toInt())
        roads.box(49.5f, -1.2f, -2.5f, 0.5f, 1.9f, 0.5f, 0xFF451A03.toInt())
        roads.box(49.5f, -1.2f, 2.5f, 0.5f, 1.9f, 0.5f, 0xFF451A03.toInt())
        roadsMesh = roads.build()

        // River water plane
        val water = MeshBuilder(1024)
        water.flatRect(40f, WorldCatalog.WATER_LEVEL_Y, 0f, 29f, 325f, 0xFF0891B2.toInt(), alpha = 0.84f)
        // Subtle foam shimmer strips
        for (wz in -140..140 step 22) {
            water.flatRect(35f + (wz % 9), WorldCatalog.WATER_LEVEL_Y + 0.03f, wz.toFloat(), 0.7f, 6.5f, 0xFF67E8F9.toInt(), alpha = 0.55f)
        }
        waterMesh = water.build()

        // Buildings & glass window bands
        val blds = MeshBuilder(32768)
        val glass = MeshBuilder(16384)
        for (b in WorldCatalog.buildings) {
            when (b.type) {
                BuildingType.MOSQUE -> {
                    blds.box(b.x, 0f, b.z, b.width, b.height * 0.72f, b.depth, b.primaryColor)
                    blds.box(b.x, b.height * 0.72f, b.z, b.width + 0.8f, 0.7f, b.depth + 0.8f, b.accentColor)
                    // Iconic White Mosque Dome
                    blds.dome(b.x, b.height * 0.74f, b.z, 5.2f, 6, 12, 0xFFF8FAFC.toInt())
                    blds.cylinder(b.x, b.height * 0.74f + 5.0f, b.z, 0.16f, 0.04f, 1.8f, 6, 0xFFF59E0B.toInt())
                    // Twin minarets
                    for (sx in listOf(-b.width * 0.45f, b.width * 0.45f)) {
                        blds.cylinder(b.x + sx, 0f, b.z - b.depth * 0.45f, 0.95f, 0.75f, 18f, 8, 0xFFF8FAFC.toInt())
                        blds.dome(b.x + sx, 18f, b.z - b.depth * 0.45f, 1.1f, 4, 8, b.accentColor)
                    }
                    glass.windowBands(b.x, 0f, b.z, b.width, b.height * 0.7f, b.depth, 0xFF10B981.toInt(), 2)
                }
                BuildingType.VILLAGE_HOUSE, BuildingType.FARM_BARN, BuildingType.TEA_STALL, BuildingType.MARKET_STALL -> {
                    blds.box(b.x, 0f, b.z, b.width, b.height * 0.68f, b.depth, b.primaryColor)
                    blds.gableRoof(b.x, b.height * 0.68f, b.z, b.width + 1.4f, b.height * 0.42f, b.depth + 1.4f, b.roofColor)
                    // Porch awning
                    blds.box(b.x, b.height * 0.48f, b.z + b.depth * 0.5f + 0.9f, b.width * 0.85f, 0.25f, 1.8f, b.accentColor)
                    glass.windowBands(b.x, 0f, b.z, b.width, b.height * 0.65f, b.depth, 0xFFFDE68A.toInt(), 1)
                }
                else -> {
                    blds.box(b.x, 0f, b.z, b.width, b.height, b.depth, b.primaryColor)
                    blds.box(b.x, b.height, b.z, b.width + 0.7f, 0.9f, b.depth + 0.7f, b.roofColor)
                    val floors = (b.height / 4.2f).toInt().coerceIn(1, 9)
                    glass.windowBands(b.x, 0f, b.z, b.width, b.height, b.depth, b.accentColor, floors)
                    // Rooftop details
                    if (b.type == BuildingType.SKYSCRAPER) {
                        blds.box(b.x, b.height + 0.9f, b.z, b.width * 0.65f, 5.5f, b.depth * 0.65f, b.roofColor)
                        blds.cylinder(b.x, b.height + 6.4f, b.z, 0.25f, 0.08f, 9f, 6, 0xFFE2E8F0.toInt())
                    }
                    if (b.type == BuildingType.HOSPITAL) {
                        // Bold red cross emblem on roof
                        blds.box(b.x, b.height + 1.0f, b.z, 5.4f, 0.5f, 1.5f, 0xFFEF4444.toInt())
                        blds.box(b.x, b.height + 1.0f, b.z, 1.5f, 0.5f, 5.4f, 0xFFEF4444.toInt())
                    }
                    if (b.type == BuildingType.AIRPORT) {
                        // Control tower beside terminal
                        blds.box(b.x + b.width * 0.4f, 0f, b.z - b.depth * 0.2f, 4.2f, 22f, 4.2f, 0xFFE2E8F0.toInt())
                        glass.box(b.x + b.width * 0.4f, 22f, b.z - b.depth * 0.2f, 5.8f, 3.2f, 5.8f, 0xFF38BDF8.toInt())
                    }
                }
            }
            // Entrance doorway indicator
            blds.box(b.entranceX, 0f, b.entranceZ, 2.4f, 0.14f, 1.8f, if (b.type.enterable) 0xFF22C55E.toInt() else 0xFF94A3B8.toInt())
        }
        buildingsMesh = blds.build()
        glassMesh = glass.build()

        // Props + glowing street lamp globes
        val props = MeshBuilder(16384)
        val glow = MeshBuilder(2048)
        for (p in WorldCatalog.props) {
            when (p.kind) {
                PropKind.TREE -> {
                    props.cylinder(p.x, 0f, p.z, 0.42f * p.scale, 0.28f * p.scale, 3.2f * p.scale, 6, 0xFF5C4033.toInt())
                    props.dome(p.x, 2.8f * p.scale, p.z, 2.2f * p.scale, 4, 8, 0xFF1E6F3A.toInt())
                    props.dome(p.x, 4.1f * p.scale, p.z, 1.5f * p.scale, 3, 7, 0xFF2B8A44.toInt())
                }
                PropKind.BANYAN -> {
                    props.cylinder(p.x, 0f, p.z, 1.2f * p.scale, 0.85f * p.scale, 4.2f * p.scale, 7, 0xFF4A3327.toInt())
                    props.dome(p.x, 3.6f * p.scale, p.z, 4.4f * p.scale, 4, 10, 0xFF165B2C.toInt())
                }
                PropKind.PALM -> {
                    val h = 7.4f * p.scale
                    props.cylinder(p.x, 0f, p.z, 0.34f, 0.18f, h, 6, 0xFF7D5A3E.toInt())
                    for (i in 0 until 6) {
                        val ang = i * 1.047f + p.rotY
                        props.box(p.x + cos(ang) * 1.5f, h - 0.1f, p.z + sin(ang) * 1.5f, 3.0f * (if (abs(cos(ang)) > abs(sin(ang))) 1f else 0.38f), 0.22f, 3.0f * (if (abs(sin(ang)) >= abs(cos(ang))) 1f else 0.38f), 0xFF2E7D32.toInt())
                    }
                }
                PropKind.LAMP_POST -> {
                    props.cylinder(p.x, 0f, p.z, 0.14f, 0.10f, 6.2f, 6, 0xFF334155.toInt())
                    glow.box(p.x, 6.2f, p.z, 0.55f, 0.55f, 0.55f, 0xFFFFE4A0.toInt())
                }
                PropKind.BRIDGE_PIER -> {
                    props.box(p.x, -1.6f, p.z, 2.2f, 2.0f, 12.2f, 0xFF475569.toInt())
                }
                PropKind.BOAT -> {
                    props.box(p.x, WorldCatalog.WATER_LEVEL_Y, p.z, 1.8f * p.scale, 0.55f, 5.2f * p.scale, 0xFF5C3A21.toInt())
                    props.dome(p.x, WorldCatalog.WATER_LEVEL_Y + 0.5f, p.z, 0.95f * p.scale, 3, 6, 0xFFD4A373.toInt())
                }
                PropKind.GOALPOST -> {
                    props.box(p.x, 0f, p.z - 3.2f, 0.25f, 2.6f, 0.25f, 0xFFF8FAFC.toInt())
                    props.box(p.x, 0f, p.z + 3.2f, 0.25f, 2.6f, 0.25f, 0xFFF8FAFC.toInt())
                    props.box(p.x, 2.5f, p.z, 0.25f, 0.25f, 6.6f, 0xFFF8FAFC.toInt())
                }
                PropKind.STALL_UMBRELLA -> {
                    props.cylinder(p.x, 0f, p.z, 0.1f, 0.1f, 2.9f, 5, 0xFF78350F.toInt())
                    props.dome(p.x, 2.7f, p.z, 1.8f, 3, 8, 0xFFF59E0B.toInt())
                }
                PropKind.BENCH -> {
                    props.box(p.x, 0f, p.z, 2.2f, 0.52f, 0.7f, 0xFF7C4A26.toInt())
                }
            }
        }
        propsMesh = props.build()
        lampsGlowMesh = glow.build()

        // Generic enterable room shell
        val inter = MeshBuilder(2048)
        inter.flatRect(0f, 0f, 0f, 14f, 12f, 0xFFD8D4CC.toInt())
        inter.box(0f, 0f, -6f, 14f, 3.8f, 0.3f, 0xFF475569.toInt())
        inter.box(-7f, 0f, 0f, 0.3f, 3.8f, 12f, 0xFF3F4E62.toInt())
        inter.box(7f, 0f, 0f, 0.3f, 3.8f, 12f, 0xFF3F4E62.toInt())
        inter.box(0f, 0f, 6f, 14f, 3.8f, 0.3f, 0xFF334155.toInt())
        interiorMesh = inter.build()
    }

    private fun buildPrimitives() {
        unitCube = MeshBuilder(512).apply { centeredBox(1f, 1f, 1f, 0xFFFFFFFF.toInt()) }.build()
        unitCyl = MeshBuilder(512).apply { cylinder(0f, -0.5f, 0f, 0.5f, 0.5f, 1f, 10, 0xFFFFFFFF.toInt()) }.build()
        sunOrb = MeshBuilder(512).apply { dome(0f, 0f, 0f, 1f, 4, 10, 0xFFFFFFFF.toInt()); dome(0f, 0f, 0f, -1f, 4, 10, 0xFFFFFFFF.toInt()) }.build()
        shadowDisc = MeshBuilder(512).apply { ring(0f, 0f, 0f, 0f, 0.65f, 10, 0xFFFFFFFF.toInt(), 1f) }.build()
        beaconRing = MeshBuilder(512).apply { ring(0f, 0f, 0f, 2.2f, 2.9f, 18, 0xFFFFFFFF.toInt(), 1f) }.build()
        beaconPillar = MeshBuilder(512).apply { cylinder(0f, -0.5f, 0f, 1.2f, 0.65f, 1f, 10, 0xFFFFFFFF.toInt()) }.build()
        cloudMesh = MeshBuilder(512).apply {
            box(0f, 0f, 0f, 16f, 3.2f, 9f, 0xFFFFFFFF.toInt())
            box(-5f, 1.8f, 1f, 8f, 2.4f, 6f, 0xFFFFFFFF.toInt())
            box(4f, 1.5f, -1f, 9f, 2.8f, 6.5f, 0xFFFFFFFF.toInt())
        }.build()
        rainMesh = unitCube
    }

    private data class Atmosphere(
        val sunX: Float, val sunY: Float, val sunZ: Float,
        val sunR: Float, val sunG: Float, val sunB: Float,
        val sunOrbR: Float, val sunOrbG: Float, val sunOrbB: Float,
        val skyR: Float, val skyG: Float, val skyB: Float,
        val gndR: Float, val gndG: Float, val gndB: Float,
        val fogR: Float, val fogG: Float, val fogB: Float,
        val fogDensity: Float,
    )

    private fun computeAtmosphere(hour: Float, weather: WeatherType): Atmosphere {
        // Sun arc across sky: 6:00 sunrise (+X), 12:00 zenith (+Y), 18:00 sunset (-X)
        val sunAngle = ((hour - 6f) / 12f) * Math.PI.toFloat()
        val sunX = cos(sunAngle)
        val sunY = sin(sunAngle).coerceAtLeast(0.18f)
        val sunZ = 0.35f

        val isNight = hour < 5.5f || hour > 19.3f
        val isGolden = (hour in 5.5f..7.6f) || (hour in 15.8f..19.3f)

        var fogR: Float; var fogG: Float; var fogB: Float
        var sunR: Float; var sunG: Float; var sunB: Float
        var skyR: Float; var skyG: Float; var skyB: Float
        var orbR = 1f; var orbG = 0.96f; var orbB = 0.80f

        when {
            isNight -> {
                fogR = 0.05f; fogG = 0.08f; fogB = 0.14f
                sunR = 0.28f; sunG = 0.36f; sunB = 0.56f
                skyR = 0.14f; skyG = 0.20f; skyB = 0.32f
                orbR = 0.85f; orbG = 0.92f; orbB = 1.0f
            }
            isGolden -> {
                fogR = 0.88f; fogG = 0.62f; fogB = 0.42f
                sunR = 1.05f; sunG = 0.72f; sunB = 0.42f
                skyR = 0.58f; skyG = 0.48f; skyB = 0.54f
                orbR = 1.0f; orbG = 0.78f; orbB = 0.38f
            }
            else -> {
                fogR = 0.58f; fogG = 0.78f; fogB = 0.95f
                sunR = 0.95f; sunG = 0.92f; sunB = 0.86f
                skyR = 0.48f; skyG = 0.58f; skyB = 0.70f
            }
        }

        var fogDensity = 0.0048f
        when (weather) {
            WeatherType.CLOUDY -> {
                fogR *= 0.82f; fogG *= 0.84f; fogB *= 0.86f
                sunR *= 0.68f; sunG *= 0.70f; sunB *= 0.74f
                fogDensity = 0.0068f
            }
            WeatherType.RAIN -> {
                fogR = 0.36f; fogG = 0.44f; fogB = 0.52f
                sunR = 0.42f; sunG = 0.48f; sunB = 0.56f
                fogDensity = 0.0095f
            }
            WeatherType.STORM -> {
                fogR = 0.18f; fogG = 0.23f; fogB = 0.30f
                sunR = 0.26f; sunG = 0.30f; sunB = 0.38f
                fogDensity = 0.0125f
            }
            WeatherType.FOG -> {
                fogR = (fogR + 0.76f) * 0.5f; fogG = (fogG + 0.80f) * 0.5f; fogB = (fogB + 0.84f) * 0.5f
                fogDensity = 0.0165f
            }
            WeatherType.CLEAR -> Unit
        }

        return Atmosphere(
            sunX, sunY, sunZ,
            sunR, sunG, sunB,
            orbR, orbG, orbB,
            skyR, skyG, skyB,
            gndR = 0.20f, gndG = 0.24f, gndB = 0.20f,
            fogR, fogG, fogB,
            fogDensity,
        )
    }

    private fun distSq(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x1 - x2; val dz = z1 - z2
        return dx * dx + dz * dz
    }
}
