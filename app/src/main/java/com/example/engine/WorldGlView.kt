package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.HudSnapshot

@SuppressLint("ViewConstructor")
class WorldGlSurfaceView(
    context: Context,
    private val engine: GameWorldEngine,
    onHudTick: (HudSnapshot) -> Unit,
) : GLSurfaceView(context) {

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var dragging = false

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(WorldGlRenderer(engine, onHudTick))
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val sens = engine.settings.cameraSensitivity
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                dragging = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (dragging) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    lastTouchX = event.x
                    lastTouchY = event.y
                    synchronized(engine.lock) {
                        engine.cameraYawOffset -= dx * 0.0065f * sens
                        engine.cameraPitch = (engine.cameraPitch + dy * 0.0042f * sens).coerceIn(0.14f, 0.85f)
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

@Composable
fun WorldGlViewport(
    engine: GameWorldEngine,
    onHudTick: (HudSnapshot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var glViewRef: WorldGlSurfaceView? = null
    AndroidView(
        modifier = modifier,
        factory = {
            WorldGlSurfaceView(context, engine, onHudTick).also { glViewRef = it }
        },
        update = { glViewRef = it },
    )
    DisposableEffect(Unit) {
        onDispose {
            glViewRef?.onPause()
        }
    }
}
