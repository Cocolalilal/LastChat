package me.rerere.rikkahub.ui.components.avatar.animated

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Fixed stills of the soft-3D mark so Android and iOS screenshots can be compared.
 * The frames are frozen; live motion uses the same [AnimatedMarkAvatar] engine.
 */
@Composable
fun AvatarParityBoard() {
    Column(
        modifier = Modifier.fillMaxSize().background(Color.White),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        mark("blob", "generical", "#009FE0", "azure", MotionFrame())
        mark(
            "heart",
            "grok",
            "#000000",
            "black",
            MotionFrame(exprFrom = "Happy", exprTo = "Happy", exprT = 1f),
        )
        mark(
            "star",
            "generical",
            "#7C5CFF",
            "indigo",
            MotionFrame(spinYaw = 18f, headLookX = 0.35f, exprFrom = "Neutral", exprTo = "Neutral"),
        )
    }
}

@Composable
private fun mark(
    shapeId: String,
    eyeType: String,
    colorHex: String,
    colorPreset: String,
    frame: MotionFrame,
) {
    AnimatedMarkAvatar(
        shapeId = shapeId,
        eyeType = eyeType,
        colorHex = colorHex,
        colorPreset = colorPreset,
        isLoading = false,
        calmPreview = true,
        debugFrame = frame,
        animate = false,
        modifier = Modifier.size(168.dp),
    )
}

/** Live blink and expression cycle, captured as a short recording on both hosts. */
@Composable
fun AvatarMotionCapture() {
    Column(
        modifier = Modifier.fillMaxSize().background(Color.White),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        AnimatedMarkAvatar(
            shapeId = "blob",
            eyeType = "generical",
            colorHex = "#009FE0",
            colorPreset = "azure",
            isLoading = false,
            modifier = Modifier.size(168.dp),
        )
        AnimatedMarkAvatar(
            shapeId = "heart",
            eyeType = "grok",
            colorHex = "#000000",
            colorPreset = "black",
            isLoading = false,
            modifier = Modifier.size(168.dp),
        )
        AnimatedMarkAvatar(
            shapeId = "star",
            eyeType = "generical",
            colorHex = "#7C5CFF",
            colorPreset = "indigo",
            isLoading = false,
            modifier = Modifier.size(168.dp),
        )
    }
}
