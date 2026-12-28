package com.example.engine3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.db.BuildingEntity
import com.example.data.db.LandPlotEntity
import com.example.domain.model.*
import com.example.domain.simulation.RealTimeClock
import com.example.domain.simulation.SimulationEngine
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*
import kotlin.random.Random

data class CampusSceneState(
    val buildings: List<BuildingEntity> = emptyList(),
    val plots: List<LandPlotEntity> = emptyList(),
    val studentCount: Int = 0,
    val staffCount: Int = 0,
    val weather: WeatherType = WeatherType.SUNNY,
    val hourOfDay: Float = 13.5f,
    val quality: GraphicQuality = GraphicQuality.HIGH,
    val shadowsEnabled: Boolean = true,
    val maxVisibleCharacters: Int = 36,
    val selectedBuildingId: String? = null,
    val buildTool: BuildTool = BuildTool.NONE,
    val selectedFacility: FacilityType = FacilityType.CLASSROOM,
    val previewGridX: Int = 10,
    val previewGridZ: Int = 10,
    val previewRotationDeg: Int = 0,
    val previewValid: Boolean = true,
    val cameraMode: CameraMode = CameraMode.AERIAL
)

private data class ActorAgent(
    var x: Float,
    var z: Float,
    var targetX: Float,
    var targetZ: Float,
    val speed: Float,
    val shirtColor: FloatArray,
    val isTeacher: Boolean,
    var bobPhase: Float
)

private data class WeatherDrop(
    var x: Float,
    var y: Float,
    var z: Float,
    val speed: Float
)

class CampusRenderer : GLSurfaceView.Renderer {

    companion object {
        const val CELL_SIZE = 2.0f
        const val GRID_CENTER = (SimulationEngine.GRID_WIDTH * CELL_SIZE) / 2f

        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER_CLEAN = """
            precision mediump float;
            uniform vec4 uColor;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uCameraPos;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform float uEmissive;
            uniform float uSpecularStrength;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            void main() {
                vec3 n = normalize(vNormal);
                vec3 l = normalize(uSunDir);
                float diff = max(dot(n, l), 0.0);
                vec3 viewDir = normalize(uCameraPos - vWorldPos);
                vec3 halfVec = normalize(l + viewDir);
                float spec = pow(max(dot(n, halfVec), 0.0), 24.0) * uSpecularStrength;
                vec3 lit = uColor.rgb * (uAmbientColor + uSunColor * diff) + uSunColor * spec + uColor.rgb * uEmissive;
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp((dist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);
                vec3 finalRgb = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, uColor.a);
            }
        """
    }

    @Volatile
    var sceneState: CampusSceneState = CampusSceneState()

    // Smooth camera state
    @Volatile var targetCamX = GRID_CENTER
    @Volatile var targetCamZ = GRID_CENTER
    @Volatile var targetYaw = 38f
    @Volatile var targetPitch = 40f
    @Volatile var targetDistance = 38f

    private var camX = GRID_CENTER
    private var camZ = GRID_CENTER
    private var camYaw = 38f
    private var camPitch = 40f
    private var camDistance = 38f

    private var viewWidth = 1
    private var viewHeight = 1

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Shader handles
    private var program = 0
    private var aPositionLoc = 0
    private var aNormalLoc = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uColorLoc = 0
    private var uSunDirLoc = 0
    private var uSunColorLoc = 0
    private var uAmbientLoc = 0
    private var uCamPosLoc = 0
    private var uFogColorLoc = 0
    private var uFogStartLoc = 0
    private var uFogEndLoc = 0
    private var uEmissiveLoc = 0
    private var uSpecLoc = 0

    // Meshes
    private lateinit var boxMesh: MeshBuffer
    private lateinit var roofMesh: MeshBuffer
    private lateinit var domeMesh: MeshBuffer
    private lateinit var quadMesh: MeshBuffer

    // Dynamic world state
    private val actors = mutableListOf<ActorAgent>()
    private val weatherDrops = mutableListOf<WeatherDrop>()
    private var lastFrameMs = System.currentTimeMillis()
    private var simTime = 0f
    private var busProgress = 0f
    private val rng = Random(42)

    private val lampCoords = listOf(
        14.5f to 14.5f, 33.5f to 14.5f, 14.5f to 33.5f, 33.5f to 33.5f,
        24f to 14.5f, 24f to 33.5f, 14.5f to 24f, 33.5f to 24f
    )

    private val treeCoords = listOf(
        4f to 4f, 6f to 5f, 3f to 12f, 5f to 18f, 4f to 26f, 6f to 34f,
        4f to 42f, 12f to 44f, 20f to 43f, 29f to 44f, 39f to 43f, 43f to 36f,
        44f to 27f, 43f to 19f, 44f to 10f, 41f to 4f, 32f to 4f, 22f to 4f,
        13f to 4f, 17f to 19f, 31f to 29f, 17f to 31f, 31f to 18f
    )

    init {
        repeat(72) { i ->
            val isTeacher = i % 6 == 0
            val color = if (isTeacher) {
                floatArrayOf(0.95f, 0.72f, 0.08f, 1f) // Gold blazer for faculty
            } else {
                when (i % 5) {
                    0 -> floatArrayOf(0.22f, 0.62f, 0.94f, 1f)
                    1 -> floatArrayOf(0.94f, 0.34f, 0.34f, 1f)
                    2 -> floatArrayOf(0.16f, 0.78f, 0.56f, 1f)
                    3 -> floatArrayOf(0.75f, 0.42f, 0.95f, 1f)
                    else -> floatArrayOf(0.96f, 0.96f, 0.98f, 1f)
                }
            }
            actors.add(
                ActorAgent(
                    x = 18f + rng.nextFloat() * 12f,
                    z = 18f + rng.nextFloat() * 12f,
                    targetX = 18f + rng.nextFloat() * 12f,
                    targetZ = 18f + rng.nextFloat() * 12f,
                    speed = if (isTeacher) 1.6f else (2.1f + rng.nextFloat() * 0.9f),
                    shirtColor = color,
                    isTeacher = isTeacher,
                    bobPhase = rng.nextFloat() * 6.28f
                )
            )
        }
        repeat(180) {
            weatherDrops.add(
                WeatherDrop(
                    x = rng.nextFloat() * 62f - 7f,
                    y = rng.nextFloat() * 28f,
                    z = rng.nextFloat() * 62f - 7f,
                    speed = 11f + rng.nextFloat() * 9f
                )
            )
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER_CLEAN)
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }

        aPositionLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(program, "aNormal")
        uMvpLoc = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModelLoc = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uColorLoc = GLES20.glGetUniformLocation(program, "uColor")
        uSunDirLoc = GLES20.glGetUniformLocation(program, "uSunDir")
        uSunColorLoc = GLES20.glGetUniformLocation(program, "uSunColor")
        uAmbientLoc = GLES20.glGetUniformLocation(program, "uAmbientColor")
        uCamPosLoc = GLES20.glGetUniformLocation(program, "uCameraPos")
        uFogColorLoc = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogStartLoc = GLES20.glGetUniformLocation(program, "uFogStart")
        uFogEndLoc = GLES20.glGetUniformLocation(program, "uFogEnd")
        uEmissiveLoc = GLES20.glGetUniformLocation(program, "uEmissive")
        uSpecLoc = GLES20.glGetUniformLocation(program, "uSpecularStrength")

        boxMesh = MeshBuilder.createUnitBox()
        roofMesh = MeshBuilder.createPitchedRoof()
        domeMesh = MeshBuilder.createDome()
        quadMesh = MeshBuilder.createGroundQuad()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        val ratio = viewWidth.toFloat() / viewHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, ratio, 0.8f, 220f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowMs = System.currentTimeMillis()
        val dt = ((nowMs - lastFrameMs) / 1000f).coerceIn(0.001f, 0.08f)
        lastFrameMs = nowMs
        simTime += dt

        val state = sceneState
        updateCamera(dt, state)
        updateActors(dt, state)
        updateWeather(dt, state.weather)

        // Day/night sky & lighting computation
        val hour = state.hourOfDay
        val sunPhase = (((hour - 6f) / 14f) * PI).toFloat()
        val daylight = if (hour in 5.5f..20.5f) sin(sunPhase).coerceIn(0f, 1f) else 0f
        val duskFactor = if (hour in 5.5f..8.5f || hour in 17.5f..20.5f) (1f - abs(daylight - 0.35f) * 2.2f).coerceIn(0f, 1f) else 0f
        val stormDarken = when (state.weather) {
            WeatherType.STORM -> 0.45f
            WeatherType.RAIN -> 0.68f
            WeatherType.CLOUDY, WeatherType.FOG -> 0.78f
            WeatherType.SNOW -> 0.84f
            else -> 1.0f
        }
        val nightBlend = (1f - daylight).coerceIn(0f, 1f)

        val skyR = lerp(0.04f, 0.48f, daylight) * stormDarken + duskFactor * 0.28f
        val skyG = lerp(0.08f, 0.72f, daylight) * stormDarken + duskFactor * 0.11f
        val skyB = lerp(0.18f, 0.94f, daylight) * stormDarken + duskFactor * 0.02f

        GLES20.glClearColor(skyR.coerceIn(0f, 1f), skyG.coerceIn(0f, 1f), skyB.coerceIn(0f, 1f), 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val sunDir = RealTimeClock.computeSunDirection(hour)
        val sunColorR = (lerp(0.28f, 1.0f, daylight) + duskFactor * 0.25f) * stormDarken
        val sunColorG = (lerp(0.32f, 0.96f, daylight) + duskFactor * 0.04f) * stormDarken
        val sunColorB = lerp(0.55f, 0.88f, daylight) * stormDarken

        val ambR = lerp(0.22f, 0.46f, daylight) * stormDarken
        val ambG = lerp(0.26f, 0.50f, daylight) * stormDarken
        val ambB = lerp(0.42f, 0.56f, daylight) * stormDarken

        // Compute camera eye position
        val pitchRad = Math.toRadians(camPitch.toDouble())
        val yawRad = Math.toRadians(camYaw.toDouble())
        val eyeX = camX + (cos(pitchRad) * sin(yawRad) * camDistance).toFloat()
        val eyeY = (sin(pitchRad) * camDistance).toFloat().coerceAtLeast(3.5f)
        val eyeZ = camZ + (cos(pitchRad) * cos(yawRad) * camDistance).toFloat()

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, camX, 0.5f, camZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uSunDirLoc, sunDir[0], sunDir[1], sunDir[2])
        GLES20.glUniform3f(uSunColorLoc, sunColorR, sunColorG, sunColorB)
        GLES20.glUniform3f(uAmbientLoc, ambR, ambG, ambB)
        GLES20.glUniform3f(uCamPosLoc, eyeX, eyeY, eyeZ)
        GLES20.glUniform3f(uFogColorLoc, skyR.coerceIn(0f, 1f), skyG.coerceIn(0f, 1f), skyB.coerceIn(0f, 1f))
        val fogStart = when (state.weather) {
            WeatherType.FOG -> 18f
            WeatherType.STORM, WeatherType.RAIN -> 36f
            else -> state.quality.drawDistance * 0.52f
        }
        val fogEnd = when (state.weather) {
            WeatherType.FOG -> 56f
            else -> state.quality.drawDistance
        }
        GLES20.glUniform1f(uFogStartLoc, fogStart)
        GLES20.glUniform1f(uFogEndLoc, fogEnd)

        drawGroundAndRoads(state)
        drawLandPlots(state)
        drawBuildings(state, nightBlend, sunDir)
        drawBuildGhost(state)
        drawTrees(state.weather)
        drawLampposts(nightBlend)
        drawBus(nightBlend)
        drawActors(state)
        drawWeatherEffects(state.weather, state.quality)
    }

    private fun updateCamera(dt: Float, state: CampusSceneState) {
        if (state.cameraMode == CameraMode.FOLLOW_CHARACTER && actors.isNotEmpty()) {
            val lead = actors.first()
            targetCamX = lead.x
            targetCamZ = lead.z
        }
        val smooth = (dt * 7.5f).coerceIn(0.05f, 1f)
        camX += (targetCamX - camX) * smooth
        camZ += (targetCamZ - camZ) * smooth
        camYaw += (targetYaw - camYaw) * smooth
        camPitch += (targetPitch - camPitch) * smooth
        camDistance += (targetDistance - camDistance) * smooth
    }

    fun applyCameraPreset(mode: CameraMode, focusBuilding: BuildingEntity? = null) {
        when (mode) {
            CameraMode.AERIAL -> {
                targetPitch = 40f
                targetDistance = 36f
            }
            CameraMode.FREE -> {
                targetPitch = 28f
                targetDistance = 26f
            }
            CameraMode.FOLLOW_CHARACTER -> {
                targetPitch = 26f
                targetDistance = 14f
            }
            CameraMode.BUILDING -> {
                if (focusBuilding != null) {
                    val f = runCatching { FacilityType.valueOf(focusBuilding.facilityType) }.getOrNull() ?: FacilityType.CLASSROOM
                    val (w, d) = SimulationEngine.getFootprint(f, focusBuilding.rotationDeg)
                    targetCamX = (focusBuilding.gridX + w / 2f) * CELL_SIZE
                    targetCamZ = (focusBuilding.gridZ + d / 2f) * CELL_SIZE
                }
                targetPitch = 30f
                targetDistance = 16f
            }
            CameraMode.BUILD -> {
                targetPitch = 58f
                targetDistance = 32f
            }
            CameraMode.MANAGEMENT -> {
                targetCamX = GRID_CENTER
                targetCamZ = GRID_CENTER
                targetPitch = 72f
                targetDistance = 48f
            }
        }
    }

    fun panCamera(dxScreen: Float, dyScreen: Float) {
        val scale = (camDistance * 0.00145f).coerceAtLeast(0.02f)
        val yawRad = Math.toRadians(camYaw.toDouble())
        val rightX = cos(yawRad).toFloat()
        val rightZ = -sin(yawRad).toFloat()
        val fwdX = -sin(yawRad).toFloat()
        val fwdZ = -cos(yawRad).toFloat()

        targetCamX = (targetCamX - (dxScreen * rightX - dyScreen * fwdX) * scale).coerceIn(-6f, GRID_CENTER * 2f + 6f)
        targetCamZ = (targetCamZ - (dxScreen * rightZ - dyScreen * fwdZ) * scale).coerceIn(-6f, GRID_CENTER * 2f + 6f)
    }

    fun orbitAndZoom(deltaYaw: Float, deltaPitch: Float, zoomFactor: Float) {
        targetYaw = (targetYaw + deltaYaw) % 360f
        targetPitch = (targetPitch + deltaPitch).coerceIn(18f, 78f)
        targetDistance = (targetDistance / zoomFactor.coerceIn(0.6f, 1.6f)).coerceIn(11f, 68f)
    }

    fun pickGroundCell(touchX: Float, touchY: Float): Pair<Int, Int>? {
        val hit = Math3D.screenPointToGroundPlane(touchX, touchY, viewWidth, viewHeight, viewMatrix, projMatrix) ?: return null
        val gx = floor(hit.first / CELL_SIZE).toInt()
        val gz = floor(hit.second / CELL_SIZE).toInt()
        if (gx < 0 || gz < 0 || gx >= SimulationEngine.GRID_WIDTH || gz >= SimulationEngine.GRID_DEPTH) return null
        return gx to gz
    }

    private fun updateActors(dt: Float, state: CampusSceneState) {
        val buildings = state.buildings
        val activeCap = min(state.maxVisibleCharacters, max(6, state.studentCount + state.staffCount))
        for (i in 0 until min(activeCap, actors.size)) {
            val a = actors[i]
            val dx = a.targetX - a.x
            val dz = a.targetZ - a.z
            val dist = sqrt(dx * dx + dz * dz)
            if (dist < 0.4f) {
                if (buildings.isNotEmpty()) {
                    val dest = buildings[rng.nextInt(buildings.size)]
                    a.targetX = (dest.gridX + 1.2f + rng.nextFloat() * 1.6f) * CELL_SIZE
                    a.targetZ = (dest.gridZ + 1.2f + rng.nextFloat() * 1.6f) * CELL_SIZE
                } else {
                    a.targetX = 16f + rng.nextFloat() * 16f
                    a.targetZ = 16f + rng.nextFloat() * 16f
                }
            } else {
                a.x += (dx / dist) * a.speed * dt
                a.z += (dz / dist) * a.speed * dt
                a.bobPhase += dt * 11f
            }
        }
        busProgress = (busProgress + dt * 0.055f) % 1f
    }

    private fun updateWeather(dt: Float, weather: WeatherType) {
        if (weather != WeatherType.RAIN && weather != WeatherType.STORM && weather != WeatherType.SNOW) return
        val isSnow = weather == WeatherType.SNOW
        for (d in weatherDrops) {
            d.y -= (if (isSnow) d.speed * 0.22f else d.speed) * dt
            if (isSnow) {
                d.x += sin(simTime + d.z) * 0.8f * dt
            } else {
                d.x -= 2.2f * dt
            }
            if (d.y < 0f) {
                d.y = 26f + rng.nextFloat() * 4f
                d.x = rng.nextFloat() * 62f - 7f
                d.z = rng.nextFloat() * 62f - 7f
            }
        }
    }

    private fun drawGroundAndRoads(state: CampusSceneState) {
        // Distant lush landscape base
        val snowTint = state.weather == WeatherType.SNOW
        val grassR = if (snowTint) 0.78f else 0.24f
        val grassG = if (snowTint) 0.84f else 0.49f
        val grassB = if (snowTint) 0.89f else 0.28f
        drawMesh(quadMesh, GRID_CENTER, -0.06f, GRID_CENTER, 180f, 1f, 180f, 0f, grassR * 0.8f, grassG * 0.8f, grassB * 0.8f, 1f)

        // Campus manicured lawn base
        drawMesh(quadMesh, GRID_CENTER, -0.03f, GRID_CENTER, GRID_CENTER * 2f + 2f, 1f, GRID_CENTER * 2f + 2f, 0f, grassR, grassG, grassB, 1f)

        // Subtle checkerboard grass grid on campus for spatial scale
        for (gz in 0 until SimulationEngine.GRID_DEPTH step 2) {
            for (gx in 0 until SimulationEngine.GRID_WIDTH step 2) {
                if (((gx + gz) / 2) % 2 == 0) {
                    val wx = (gx + 1f) * CELL_SIZE
                    val wz = (gz + 1f) * CELL_SIZE
                    drawMesh(
                        quadMesh, wx, -0.015f, wz, CELL_SIZE * 2f, 1f, CELL_SIZE * 2f, 0f,
                        grassR * 1.07f, grassG * 1.06f, grassB * 1.05f, 1f
                    )
                }
            }
        }

        // Perimeter campus asphalt boulevard
        val roadY = 0.0f
        val roadCol = if (snowTint) 0.55f else 0.17f
        val max = GRID_CENTER * 2f
        drawMesh(quadMesh, GRID_CENTER, roadY, -1.6f, max + 10f, 1f, 3.2f, 0f, roadCol, roadCol + 0.01f, roadCol + 0.03f, 1f)
        drawMesh(quadMesh, GRID_CENTER, roadY, max + 1.6f, max + 10f, 1f, 3.2f, 0f, roadCol, roadCol + 0.01f, roadCol + 0.03f, 1f)
        drawMesh(quadMesh, -1.6f, roadY, GRID_CENTER, 3.2f, 1f, max + 10f, 0f, roadCol, roadCol + 0.01f, roadCol + 0.03f, 1f)
        drawMesh(quadMesh, max + 1.6f, roadY, GRID_CENTER, 3.2f, 1f, max + 10f, 0f, roadCol, roadCol + 0.01f, roadCol + 0.03f, 1f)

        // Central cross stone walkways
        drawMesh(quadMesh, GRID_CENTER, 0.01f, GRID_CENTER, max, 1f, 1.4f, 0f, 0.72f, 0.71f, 0.67f, 1f)
        drawMesh(quadMesh, GRID_CENTER, 0.01f, GRID_CENTER, 1.4f, 1f, max, 0f, 0.72f, 0.71f, 0.67f, 1f)
    }

    private fun drawLandPlots(state: CampusSceneState) {
        for (p in state.plots) {
            val wx = (p.minX + p.sizeX / 2f) * CELL_SIZE
            val wz = (p.minZ + p.sizeZ / 2f) * CELL_SIZE
            val ww = p.sizeX * CELL_SIZE
            val wd = p.sizeZ * CELL_SIZE
            if (!p.owned) {
                // Dim translucent parcel overlay so expansion lots stand out clearly
                val isBuyMode = state.buildTool == BuildTool.BUY_LAND
                val alpha = if (isBuyMode) 0.42f else 0.18f
                val r = if (isBuyMode) 0.95f else 0.08f
                val g = if (isBuyMode) 0.72f else 0.14f
                val b = if (isBuyMode) 0.08f else 0.24f
                drawMesh(quadMesh, wx, 0.025f, wz, ww - 0.16f, 1f, wd - 0.16f, 0f, r, g, b, alpha)
            } else if (state.buildTool == BuildTool.PLACE_BUILDING) {
                // Subtle gold grid border when building
                drawMesh(quadMesh, wx, 0.018f, wz, ww - 0.08f, 1f, wd - 0.08f, 0f, 0.95f, 0.85f, 0.35f, 0.08f)
            }
        }
    }

    private fun drawBuildings(state: CampusSceneState, nightBlend: Float, sunDir: FloatArray) {
        for (b in state.buildings) {
            val f = runCatching { FacilityType.valueOf(b.facilityType) }.getOrNull() ?: FacilityType.CLASSROOM
            val (wCells, dCells) = SimulationEngine.getFootprint(f, b.rotationDeg)
            val cx = (b.gridX + wCells / 2f) * CELL_SIZE
            val cz = (b.gridZ + dCells / 2f) * CELL_SIZE
            val bw = wCells * CELL_SIZE - 0.35f
            val bd = dCells * CELL_SIZE - 0.35f
            val isSelected = b.id == state.selectedBuildingId

            // Ground selection ring
            if (isSelected) {
                drawMesh(quadMesh, cx, 0.04f, cz, bw + 0.9f, 1f, bd + 0.9f, 0f, 0.95f, 0.72f, 0.05f, 0.55f, emissive = 0.35f)
            }

            // Special flat ground facilities
            if (f == FacilityType.SPORTS_COURT) {
                drawMesh(quadMesh, cx, 0.03f, cz, bw, 1f, bd, 0f, 0.14f, 0.50f, 0.36f, 1f)
                drawMesh(quadMesh, cx, 0.045f, cz, bw * 0.85f, 1f, bd * 0.85f, 0f, 0.88f, 0.50f, 0.25f, 1f)
                drawMesh(quadMesh, cx, 0.055f, cz, 0.15f, 1f, bd * 0.85f, 0f, 0.96f, 0.96f, 0.98f, 1f)
                continue
            }
            if (f == FacilityType.GARDEN_PLAZA) {
                drawMesh(quadMesh, cx, 0.03f, cz, bw, 1f, bd, 0f, 0.76f, 0.74f, 0.69f, 1f)
                drawMesh(quadMesh, cx, 0.06f, cz, bw * 0.45f, 1f, bd * 0.45f, 0f, 0.16f, 0.58f, 0.82f, 0.92f, specular = 0.6f)
                drawMesh(boxMesh, cx, 0.06f, cz, 0.4f, 0.9f, 0.4f, 0f, 0.88f, 0.86f, 0.82f, 1f)
                continue
            }

            val floors = max(1, b.floors)
            val floorH = 1.65f
            val totalH = floors * floorH

            // Projected ground contact shadow (enabled by GraphicQuality)
            if (state.shadowsEnabled) {
                val sx = cx - sunDir[0] * totalH * 0.45f
                val sz = cz - sunDir[2] * totalH * 0.45f
                drawMesh(quadMesh, sx, 0.028f, sz, bw + 0.35f, 1f, bd + 0.35f, 0f, 0.04f, 0.06f, 0.10f, 0.28f)
            }

            val facadeColor = if (b.facadeColorHex != 0L) b.facadeColorHex else f.facadeColorHex
            val fr = ((facadeColor shr 16) and 0xFF) / 255f
            val fg = ((facadeColor shr 8) and 0xFF) / 255f
            val fb = (facadeColor and 0xFF) / 255f

            val rr = ((f.roofColorHex shr 16) and 0xFF) / 255f
            val rg = ((f.roofColorHex shr 8) and 0xFF) / 255f
            val rb = (f.roofColorHex and 0xFF) / 255f

            // Concrete plinth foundation
            drawMesh(boxMesh, cx, 0f, cz, bw + 0.25f, 0.28f, bd + 0.25f, 0f, 0.52f, 0.54f, 0.57f, 1f)

            // Main building body
            drawMesh(boxMesh, cx, 0.25f, cz, bw, totalH, bd, 0f, fr, fg, fb, 1f, specular = 0.08f)

            // Floor cornice trim bands + glowing window strips
            val winR = lerp(0.18f, 1.0f, nightBlend)
            val winG = lerp(0.42f, 0.84f, nightBlend)
            val winB = lerp(0.68f, 0.46f, nightBlend)
            val winEmissive = nightBlend * 0.92f
            val winSpec = lerp(0.75f, 0.15f, nightBlend)

            for (fl in 0 until floors) {
                val fy = 0.25f + fl * floorH
                // Trim ledge
                drawMesh(boxMesh, cx, fy + floorH - 0.16f, cz, bw + 0.16f, 0.16f, bd + 0.16f, 0f, fr * 0.86f, fg * 0.86f, fb * 0.86f, 1f)
                // Illuminated window ribbon wrapping the floor
                drawMesh(boxMesh, cx, fy + 0.42f, cz, bw + 0.05f, 0.62f, bd * 0.86f, 0f, winR, winG, winB, 1f, emissive = winEmissive, specular = winSpec)
                drawMesh(boxMesh, cx, fy + 0.42f, cz, bw * 0.86f, 0.62f, bd + 0.05f, 0f, winR, winG, winB, 1f, emissive = winEmissive, specular = winSpec)
            }

            // Entrance canopy on south face
            drawMesh(boxMesh, cx, 0.25f, cz + bd / 2f + 0.18f, 1.3f, 0.85f, 0.35f, 0f, rr, rg, rb, 1f)

            // Roof geometry
            val roofY = 0.25f + totalH
            when {
                f == FacilityType.OBSERVATORY -> {
                    drawMesh(boxMesh, cx, roofY, cz, bw + 0.2f, 0.35f, bd + 0.2f, 0f, 0.78f, 0.80f, 0.84f, 1f)
                    drawMesh(domeMesh, cx, roofY + 0.32f, cz, min(bw, bd) * 0.92f, 2.2f, min(bw, bd) * 0.92f, 0f, 0.88f, 0.90f, 0.95f, 1f, specular = 0.45f)
                }
                f.hasPitchedRoof -> {
                    drawMesh(roofMesh, cx, roofY, cz, bw + 0.15f, 1.35f, bd + 0.15f, b.rotationDeg.toFloat(), rr, rg, rb, 1f)
                }
                else -> {
                    drawMesh(boxMesh, cx, roofY, cz, bw + 0.28f, 0.3f, bd + 0.28f, 0f, rr, rg, rb, 1f)
                    // Rooftop HVAC / skylight detail
                    drawMesh(boxMesh, cx - bw * 0.2f, roofY + 0.3f, cz - bd * 0.1f, bw * 0.28f, 0.42f, bd * 0.26f, 0f, 0.68f, 0.72f, 0.76f, 1f)
                }
            }
        }
    }

    private fun drawBuildGhost(state: CampusSceneState) {
        if (state.buildTool != BuildTool.PLACE_BUILDING) return
        val f = state.selectedFacility
        val (wCells, dCells) = SimulationEngine.getFootprint(f, state.previewRotationDeg)
        val cx = (state.previewGridX + wCells / 2f) * CELL_SIZE
        val cz = (state.previewGridZ + dCells / 2f) * CELL_SIZE
        val bw = wCells * CELL_SIZE - 0.2f
        val bd = dCells * CELL_SIZE - 0.2f
        val h = max(1, f.defaultFloors) * 1.65f
        val r = if (state.previewValid) 0.08f else 0.96f
        val g = if (state.previewValid) 0.88f else 0.20f
        val b = if (state.previewValid) 0.52f else 0.20f
        drawMesh(boxMesh, cx, 0.08f, cz, bw, h, bd, 0f, r, g, b, 0.52f, emissive = 0.28f)
    }

    private fun drawTrees(weather: WeatherType) {
        val sway = if (weather == WeatherType.WIND || weather == WeatherType.STORM) sin(simTime * 3.8f) * 0.16f else sin(simTime * 1.2f) * 0.04f
        val isSnow = weather == WeatherType.SNOW
        for ((i, pt) in treeCoords.withIndex()) {
            val (tx, tz) = pt
            val scale = 0.85f + (i % 3) * 0.18f
            drawMesh(boxMesh, tx, 0f, tz, 0.28f * scale, 1.35f * scale, 0.28f * scale, 0f, 0.42f, 0.28f, 0.17f, 1f)
            val lr = if (isSnow) 0.85f else 0.18f + (i % 3) * 0.04f
            val lg = if (isSnow) 0.90f else 0.48f + (i % 3) * 0.06f
            val lb = if (isSnow) 0.94f else 0.22f
            drawMesh(domeMesh, tx + sway, 1.0f * scale, tz, 1.85f * scale, 1.55f * scale, 1.85f * scale, 0f, lr, lg, lb, 1f)
        }
    }

    private fun drawLampposts(nightBlend: Float) {
        val glow = nightBlend * 1.25f
        for ((lx, lz) in lampCoords) {
            drawMesh(boxMesh, lx, 0f, lz, 0.12f, 2.6f, 0.12f, 0f, 0.18f, 0.22f, 0.28f, 1f)
            drawMesh(boxMesh, lx, 2.55f, lz, 0.36f, 0.24f, 0.36f, 0f, 1.0f, 0.92f, 0.65f, 1f, emissive = glow)
        }
    }

    private fun drawBus(nightBlend: Float) {
        val max = GRID_CENTER * 2f + 1.6f
        val p = busProgress * 4f
        val bx: Float; val bz: Float; val rot: Float
        when {
            p < 1f -> { bx = lerp(-1.6f, max, p); bz = -1.6f; rot = 0f }
            p < 2f -> { bx = max; bz = lerp(-1.6f, max, p - 1f); rot = 90f }
            p < 3f -> { bx = lerp(max, -1.6f, p - 2f); bz = max; rot = 180f }
            else -> { bx = -1.6f; bz = lerp(max, -1.6f, p - 3f); rot = 270f }
        }
        // Campus electric shuttle bus
        drawMesh(boxMesh, bx, 0.18f, bz, 2.7f, 1.15f, 1.25f, rot, 0.95f, 0.72f, 0.06f, 1f, specular = 0.4f)
        drawMesh(boxMesh, bx, 0.75f, bz, 2.3f, 0.42f, 1.3f, rot, 0.15f, 0.25f, 0.38f, 1f, emissive = nightBlend * 0.55f)
    }

    private fun drawActors(state: CampusSceneState) {
        val visible = min(state.maxVisibleCharacters, min(actors.size, max(6, state.studentCount + state.staffCount)))
        for (i in 0 until visible) {
            val a = actors[i]
            val bob = abs(sin(a.bobPhase)) * 0.08f
            // Body
            drawMesh(boxMesh, a.x, 0.08f + bob, a.z, 0.34f, 0.62f, 0.26f, 0f, a.shirtColor[0], a.shirtColor[1], a.shirtColor[2], 1f)
            // Head
            drawMesh(boxMesh, a.x, 0.72f + bob, a.z, 0.26f, 0.26f, 0.26f, 0f, 0.92f, 0.76f, 0.62f, 1f)
        }
    }

    private fun drawWeatherEffects(weather: WeatherType, quality: GraphicQuality) {
        if (weather != WeatherType.RAIN && weather != WeatherType.STORM && weather != WeatherType.SNOW) return
        val isSnow = weather == WeatherType.SNOW
        val count = (weatherDrops.size * quality.weatherParticleFactor).toInt().coerceIn(20, weatherDrops.size)
        for (i in 0 until count) {
            val d = weatherDrops[i]
            if (isSnow) {
                drawMesh(boxMesh, d.x, d.y, d.z, 0.18f, 0.18f, 0.18f, 0f, 0.95f, 0.97f, 1f, 0.85f, emissive = 0.25f)
            } else {
                drawMesh(boxMesh, d.x, d.y, d.z, 0.04f, 0.95f, 0.04f, 12f, 0.65f, 0.82f, 0.98f, 0.58f, emissive = 0.2f)
            }
        }
    }

    private fun drawMesh(
        mesh: MeshBuffer,
        tx: Float, ty: Float, tz: Float,
        sx: Float, sy: Float, sz: Float,
        rotYDeg: Float,
        r: Float, g: Float, b: Float, a: Float,
        emissive: Float = 0f,
        specular: Float = 0.04f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        if (rotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(uColorLoc, r, g, b, a)
        GLES20.glUniform1f(uEmissiveLoc, emissive)
        GLES20.glUniform1f(uSpecLoc, specular)

        GLES20.glEnableVertexAttribArray(aPositionLoc)
        GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.vertexBuffer)

        GLES20.glEnableVertexAttribArray(aNormalLoc)
        GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.normalBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)

        GLES20.glDisableVertexAttribArray(aPositionLoc)
        GLES20.glDisableVertexAttribArray(aNormalLoc)
    }

    private fun compileShader(type: Int, code: String): Int {
        return GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, code)
            GLES20.glCompileShader(shader)
        }
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t.coerceIn(0f, 1f)
}
