package com.example.engine3d

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.model.CameraMode
import kotlin.math.abs
import kotlin.math.atan2

@SuppressLint("ClickableViewAccessibility")
@Composable
fun CampusGLView(
    sceneState: CampusSceneState,
    cameraResetTrigger: Int,
    onCellTapped: (gridX: Int, gridZ: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentState by rememberUpdatedState(sceneState)
    val currentOnTap by rememberUpdatedState(onCellTapped)
    var rendererRef by remember { mutableStateOf<CampusRenderer?>(null) }

    LaunchedEffect(cameraResetTrigger, sceneState.cameraMode) {
        val focused = currentState.buildings.firstOrNull { it.id == currentState.selectedBuildingId }
        rendererRef?.applyCameraPreset(currentState.cameraMode, focused)
    }

    LaunchedEffect(sceneState) {
        rendererRef?.sceneState = sceneState
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            val renderer = CampusRenderer().apply {
                this.sceneState = currentState
            }
            rendererRef = renderer

            GLSurfaceView(context).apply {
                setEGLContextClientVersion(2)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY

                var lastX = 0f
                var lastY = 0f
                var downX = 0f
                var downY = 0f
                var totalDrag = 0f
                var prevAngle = 0f
                var isRotatingTwoFinger = false

                val scaleDetector = ScaleGestureDetector(
                    context,
                    object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                        override fun onScale(detector: ScaleGestureDetector): Boolean {
                            renderer.orbitAndZoom(0f, 0f, detector.scaleFactor)
                            return true
                        }
                    }
                )

                setOnTouchListener { _, ev ->
                    scaleDetector.onTouchEvent(ev)

                    when (ev.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = ev.x
                            downY = ev.y
                            lastX = ev.x
                            lastY = ev.y
                            totalDrag = 0f
                            isRotatingTwoFinger = false
                        }

                        MotionEvent.ACTION_POINTER_DOWN -> {
                            if (ev.pointerCount >= 2) {
                                prevAngle = Math.toDegrees(
                                    atan2(
                                        (ev.getY(1) - ev.getY(0)).toDouble(),
                                        (ev.getX(1) - ev.getX(0)).toDouble()
                                    )
                                ).toFloat()
                                isRotatingTwoFinger = true
                            }
                        }

                        MotionEvent.ACTION_MOVE -> {
                            if (ev.pointerCount >= 2 && isRotatingTwoFinger) {
                                val curAngle = Math.toDegrees(
                                    atan2(
                                        (ev.getY(1) - ev.getY(0)).toDouble(),
                                        (ev.getX(1) - ev.getX(0)).toDouble()
                                    )
                                ).toFloat()
                                var dAngle = curAngle - prevAngle
                                if (dAngle > 180f) dAngle -= 360f
                                if (dAngle < -180f) dAngle += 360f
                                renderer.orbitAndZoom(-dAngle * 0.9f, 0f, 1f)
                                prevAngle = curAngle
                                totalDrag += 20f
                            } else if (ev.pointerCount == 1 && !scaleDetector.isInProgress) {
                                val dx = ev.x - lastX
                                val dy = ev.y - lastY
                                totalDrag += abs(dx) + abs(dy)
                                lastX = ev.x
                                lastY = ev.y
                                if (currentState.cameraMode == CameraMode.FREE) {
                                    renderer.orbitAndZoom(-dx * 0.25f, dy * 0.18f, 1f)
                                } else {
                                    renderer.panCamera(dx, dy)
                                }
                            }
                        }

                        MotionEvent.ACTION_UP -> {
                            if (totalDrag < 22f && !isRotatingTwoFinger) {
                                val hit = renderer.pickGroundCell(ev.x, ev.y)
                                if (hit != null) {
                                    currentOnTap(hit.first, hit.second)
                                }
                            }
                        }

                        MotionEvent.ACTION_POINTER_UP -> {
                            if (ev.pointerCount <= 2) {
                                isRotatingTwoFinger = false
                            }
                        }
                    }
                    true
                }
            }
        }
    )
}
