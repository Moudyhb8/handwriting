@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import com.handscript.app.R
import com.handscript.app.presentation.theme.InkBlue
import com.handscript.app.presentation.theme.DeepBlue
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.navigation.compose.*
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import kotlinx.coroutines.flow.MutableStateFlow

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.handscript.app.data.model.DocumentContent

import android.graphics.RectF
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Paint as Pen
import android.graphics.Typeface
import android.graphics.Path as Curve

val scheme @Composable get()=MaterialTheme.colorScheme
val muted @Composable get()=scheme.onSurfaceVariant
val accent @Composable get()=scheme.primary
internal val actionColors = listOf(InkBlue, DeepBlue)
val blueGradient = Brush.linearGradient(actionColors)
val panel=RoundedCornerShape(24.dp)

@Composable
fun Heading(text: String, size: Int=32) {
    Text(text,Modifier.semantics { heading() },fontSize=size.sp,lineHeight=(size+5).sp,fontWeight=FontWeight.Bold,
        letterSpacing=(-size*.026).sp)
}

@Composable
fun Detail(text:String,modifier:Modifier=Modifier) {
    Text(text,modifier,fontSize=15.sp,lineHeight=22.sp,color=muted)
}

@Composable
fun RoundButton(icon: ImageVector,description: String,onClick: ()->Unit) {
    IconButton(onClick,Modifier.size(48.dp)) {
        Box(Modifier.size(40.dp).background(scheme.surface,CircleShape),contentAlignment=Alignment.Center) {
            Icon(icon,description,Modifier.size(21.dp),tint=scheme.onSurface)
        }
    }
}

@Composable
fun Badge(icon: ImageVector, tint: Color=accent, large: Boolean=false) {
    Box(Modifier.size(if (large) 56.dp else 42.dp).background(tint.copy(alpha=.105f),RoundedCornerShape(if(large) 18.dp else 14.dp)),
        contentAlignment=Alignment.Center) {
        Icon(icon,null,Modifier.size(if (large) 28.dp else 22.dp),tint)
    }
}

@Composable
fun Option(icon: ImageVector,title: String,detail: String="",tint: Color=accent,onClick: ()->Unit) {
    val large = LocalDensity.current.fontScale >= 1.5f
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(role=Role.Button,onClick=onClick)
        .heightIn(min=56.dp).padding(14.dp,14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        if (!large) Badge(icon,tint)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(title,fontSize=17.sp,lineHeight=23.sp,fontWeight=FontWeight.SemiBold)
            if (detail.isNotEmpty()) Text(detail,color=muted,fontSize=15.sp,lineHeight=21.sp)
        }
        Icon(Icons.Outlined.ChevronRight,null,Modifier.size(20.dp),tint=muted)
    }
}

@Composable
fun Group(content: @Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().clip(panel).background(scheme.surface),content=content)
}

@Composable
fun Rule() = HorizontalDivider(Modifier.padding(start=72.dp),thickness=.6.dp,color=scheme.outlineVariant)

@Composable
fun Action(label: String,primary: Boolean=false,enabled: Boolean=true,icon: ImageVector?=null,onClick: ()->Unit) {
    val bg=if(primary) blueGradient else Brush.linearGradient(listOf(scheme.surface,scheme.surface))
    val color=if(primary) Color.White else accent
    val showIcon=icon!=null && LocalDensity.current.fontScale < 1.4f
    Row(Modifier.fillMaxWidth().alpha(if(enabled) 1f else .5f).clip(RoundedCornerShape(18.dp)).background(bg)
        .clickable(enabled=enabled,role=Role.Button,onClick=onClick).heightIn(min=56.dp).padding(horizontal=16.dp,vertical=13.dp),
        horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
        if (showIcon && icon!=null) {
            Icon(icon,null,Modifier.size(21.dp),color)
            Spacer(Modifier.width(9.dp))
        }
        Text(label,Modifier.weight(1f,fill=!showIcon),fontWeight=FontWeight.SemiBold,color=color,fontSize=17.sp,lineHeight=23.sp,textAlign=TextAlign.Center)
    }
}

@Composable
fun Logo(markOnly: Boolean = false) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.matchParentSize())
            // The adaptive foreground includes padding for launcher masks.
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(48.dp))
        }
        if(!markOnly) Text("Handwriting",fontSize=19.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.6).sp)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text,Modifier.semantics { heading() },style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,letterSpacing=(-.5).sp)
}

@Composable
fun PageColumn(content: @Composable ColumnScope.()->Unit) {
    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter) {
        Column(Modifier.widthIn(max=620.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp,14.dp,22.dp,32.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp),content=content)
    }
}

/** Original pen and stationery illustration. The sample on the card is Caveat (OFL), never a user profile. */
@Composable
fun Stationery(modifier: Modifier,grid: Boolean=false, monogram: Boolean=false) {
    val assets=LocalContext.current.assets
    val face=remember { Typeface.createFromAsset(assets,"fonts/caveat.ttf") }
    val hello=if (monogram) "Aa" else tr("Hallo!","Hello!")
    Canvas(modifier) {
        val c=drawContext.canvas.nativeCanvas
        c.save()
        val k=minOf(size.width/340,size.height/256)
        c.translate(size.width/2,size.height/2)
        c.scale(k,k)
        c.translate(-170f,-128f)
        val p=Pen(Pen.ANTI_ALIAS_FLAG)
        fun rounded(x: Float,y: Float,w: Float,h: Float,r: Float,color: Long) {
            p.color=color.toInt()
            c.drawRoundRect(x,y,x+w,y+h,r,r,p)
        }
        fun layer(angle: Float, color: Long) {
            c.rotate(angle,166f,128f)
            for (i in 10 downTo 1) rounded(52f-i,45f-i*.3f,228f+2*i,169f+i,20f,0x042e377e)
            rounded(52f,39f,228f,169f,18f,color)
        }
        layer(10f,0xff859cf9)
        layer(-11f,0xffc7d7ff)
        layer(-6f,0xffffffff)
        p.strokeWidth=1f
        p.color=0xffdce6fa.toInt()
        for (i in 0..6) c.drawLine(65f,70f+i*19,266f,70f+i*19,p)
        if(grid) {
            for (i in 0..9) c.drawLine(74f+i*19,60f,74f+i*19,192f,p)
        }
        p.color=0xff344ec4.toInt()
        p.typeface=face
        p.textSize=if(grid) 34f else if (monogram) 96f else 68f
        if(grid) {
            c.drawText("a    b    c    s",81f,112f,p)
            c.drawText("√   ( )   π   +",82f,168f,p)
        } else {
            c.drawText(hello,if(monogram) 101f else 79f,145f,p)
            p.strokeWidth=3.5f
            p.strokeCap=Pen.Cap.ROUND
            p.style=Pen.Style.STROKE
            c.drawPath(Curve().apply { moveTo(87f,165f); quadTo(150f,150f,208f,163f) },p)
            p.style=Pen.Style.FILL
        }
        c.rotate(7f,166f,128f)
        c.save()
        c.translate(215f,196f)
        c.rotate(34f)
        for(i in 1..6) rounded(-8f-i,-180f+i,21f+2*i,164f,10f,0x0a15234e)
        fun nib(w:Float,top:Float,color:Long) {
            p.color=color.toInt()
            c.drawPath(Curve().apply {moveTo(-w,top); lineTo(0f,1f); lineTo(w,top);close()},p)
        }
        nib(11f,-28f,0xffc8cee2)
        nib(3f,-8f,0xff252846)
        p.shader=LinearGradient(-11f,0f,11f,0f,intArrayOf(0xff2e43aa.toInt(),0xff819fff.toInt(),0xff4a61e9.toInt(),0xff2c3c9f.toInt()),null,Shader.TileMode.CLAMP)
        rounded(-11f,-190f,22f,165f,9f,0xffffffff)
        p.shader=null
        rounded(-11f,-155f,22f,3.8f,1f,0xffccd8ff)
        rounded(2f,-178f,4f,53f,2f,0xffc9d3ff)
        c.restore()
        fun star(x:Float,y:Float,r:Float) {
            p.color=0xff738aff.toInt()
            c.drawPath(Curve().apply {
                moveTo(x,y-r); quadTo(x+2f,y-2f,x+r,y);quadTo(x+2f,y+2f,x,y+r)
                quadTo(x-2f,y+2f,x-r,y);quadTo(x-2f,y-2f,x,y-r)
            },p)
        }
        star(44f,33f,16f)
        star(24f,59f,7f)
        star(299f,202f,12f)
        c.restore()
    }
}
