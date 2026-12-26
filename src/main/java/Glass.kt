package app.rates.pocket

import android.graphics.RenderEffect as AndroidEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

// This layer contains only the app's scrolling content. Never record the controls.
class Backdrop(val layer:GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
    fun capture(enabled:Boolean):Modifier = if(!enabled) Modifier else Modifier
        .onGloballyPositioned { origin=it.positionInRoot() }
        .drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
}

@RequiresApi(33)
private fun refract(size:IntSize,blur:AndroidEffect):AndroidEffect {
    val shader=RuntimeShader("""
        uniform shader scene;
        uniform float2 extent;
        half4 main(float2 p) {
            float radius=extent.y*0.5;
            float2 q=p-extent*0.5;
            float span=max(0.0,extent.x*0.5-radius);
            float2 dir=q-float2(clamp(q.x,-span,span),0.0);
            float dist=length(dir);
            float edge=smoothstep(0.55,1.0,dist/radius);
            float2 uv=p-dir/max(1.0,dist)*(radius*0.18*edge);
            return scene.eval(uv);
        }
    """.trimIndent())
    shader.setFloatUniform("extent",size.width.toFloat(),size.height.toFloat())
    return AndroidEffect.createChainEffect(AndroidEffect.createRuntimeShaderEffect(shader,"scene"),blur)
}

@RequiresApi(31)
private fun glassEffect(size:IntSize,radius:Float):RenderEffect {
    val blur=AndroidEffect.createBlurEffect(radius,radius,Shader.TileMode.CLAMP)
    val effect=if(Build.VERSION.SDK_INT>=33)runCatching { refract(size,blur) }.getOrDefault(blur) else blur
    return effect.asComposeRenderEffect()
}

@Composable fun GlassControl(backdrop:Backdrop,enabled:Boolean,dark:Boolean,modifier:Modifier,content:@Composable ()->Unit) {
    var point by remember { mutableStateOf(Offset.Zero) }
    var pixels by remember { mutableStateOf(IntSize.Zero) }
    val radius=with(LocalDensity.current){ 7.dp.toPx() }
    val effect=remember(enabled,pixels,radius) {
        if(enabled && Build.VERSION.SDK_INT>=31 && pixels.width>0 && pixels.height>0)
            runCatching { glassEffect(pixels,radius) }.getOrNull() else null
    }
    val surface=if(dark)MaterialTheme.colorScheme.surfaceContainer else Color.White
    val rim=Brush.linearGradient(listOf(Color.White.copy(alpha=if(dark).38f else .98f),
        Color.White.copy(.06f),Color.Black.copy(.10f),Color.White.copy(.40f)))
    Box(modifier.shadow(8.dp,CircleShape,clip=false).clip(CircleShape)
        .onGloballyPositioned { point=it.positionInRoot(); pixels=it.size }
        .border(1.dp,rim,CircleShape)) {
        if(effect!=null) {
            Spacer(Modifier.matchParentSize().graphicsLayer { renderEffect=effect }.drawBehind {
                val delta=backdrop.origin-point
                translate(delta.x,delta.y){ drawLayer(backdrop.layer) }
            })
            Spacer(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
                surface.copy(alpha=if(dark).73f else .79f),surface.copy(alpha=if(dark).57f else .59f),
                surface.copy(alpha=if(dark).70f else .76f)))))
        } else Spacer(Modifier.matchParentSize().background(surface))
        content()
    }
}
