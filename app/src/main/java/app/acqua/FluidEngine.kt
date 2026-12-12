package app.acqua

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Render-driven primitives. Static gradients only, native text/layout and accessibility. */
internal object FluidEngine {
    @Composable
    fun Panel(modifier: Modifier = Modifier, radius: Dp = 22.dp, hero: Boolean = false,
              content: @Composable BoxScope.() -> Unit) {
        val cs = MaterialTheme.colorScheme
        val dark = cs.background == FluidDesign.dark.background
        val shape = RoundedCornerShape(radius)
        val upper = lerp(cs.surfaceContainer, cs.primary, if(dark) .065f else .025f)
        val lower = lerp(cs.surfaceContainer, cs.background, if(dark) .26f else .13f)
        Box(modifier.clip(shape).background(Brush.linearGradient(listOf(upper,lower)))
            .border(1.dp, Brush.linearGradient(listOf(cs.outlineVariant,cs.outlineVariant.copy(alpha=.45f))),shape)) {
            if(hero) Waves(Modifier.matchParentSize(),cs.primary,dark)
            content()
        }
    }

    /** Always center against the full tile width, not the intrinsic label width. */
    @Composable
    fun ActionTile(label: String, modifier: Modifier = Modifier, onClick: () -> Unit,
                   icon: @Composable () -> Unit) {
        Panel(modifier.clip(RoundedCornerShape(16.dp)).clickable(role=Role.Button,onClick=onClick),radius=16.dp) {
            Column(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(horizontal=3.dp,vertical=9.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                Box(Modifier.size(24.dp),contentAlignment=Alignment.Center) { icon() }
                Spacer(Modifier.height(5.dp))
                Text(label,Modifier.fillMaxWidth(),style=MaterialTheme.typography.labelMedium,
                    textAlign=TextAlign.Center,fontWeight=FontWeight.Medium)
            }
        }
    }

    @Composable
    private fun Waves(modifier: Modifier, accent: Color, dark: Boolean) {
        Canvas(modifier) {
            val w=size.width; val h=size.height
            val wave=Path().apply {
                moveTo(0f,h*.80f)
                cubicTo(w*.16f,h*.64f,w*.24f,h*.99f,w*.45f,h*.91f)
                cubicTo(w*.66f,h*.69f,w*.73f,h*1.04f,w,h*.85f)
                lineTo(w,h);lineTo(0f,h);close()
            }
            drawPath(wave,Brush.verticalGradient(listOf(accent.copy(alpha=0f),accent.copy(alpha=if(dark) .26f else .13f)),startY=h*.66f,endY=h))
            val ridge=Path().apply {
                moveTo(0f,h*.80f)
                cubicTo(w*.16f,h*.64f,w*.24f,h*.99f,w*.45f,h*.91f)
                cubicTo(w*.66f,h*.69f,w*.73f,h*1.04f,w,h*.85f)
            }
            drawPath(ridge,accent.copy(alpha=if(dark) .26f else .15f),style=Stroke(width=1.dp.toPx()))
        }
    }

    @Composable
    fun Ring(progress: Float, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
        val cs=MaterialTheme.colorScheme
        val start=lerp(cs.primary,Color.White,.65f)
        val end=lerp(cs.primary,Color(0xFF009BD8),.6f)
        Box(modifier,contentAlignment=Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                val stroke=9.dp.toPx()
                val inset=stroke/2
                val extent=Size(size.width-stroke,size.height-stroke)
                if(extent.width>0 && extent.height>0) {
                    drawArc(cs.primary.copy(alpha=.23f),-90f,360f,false,Offset(inset,inset),extent,style=Stroke(stroke,cap=StrokeCap.Round))
                    val amount=progress.coerceIn(0f,1f)
                    if(amount>0) drawArc(Brush.linearGradient(listOf(start,cs.primary,end)),
                        -90f,360f*amount,false,Offset(inset,inset),extent,style=Stroke(stroke,cap=StrokeCap.Round))
                }
            }
            content()
        }
    }

    @Composable
    fun Meter(progress: Float, modifier: Modifier = Modifier) {
        val cs=MaterialTheme.colorScheme
        Box(modifier.height(8.dp).clip(RoundedCornerShape(50)).background(cs.primary.copy(alpha=.22f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f,1f))
                .clip(RoundedCornerShape(50)).background(Brush.verticalGradient(listOf(lerp(cs.primary,Color.White,.25f),cs.primary))))
        }
    }
}
