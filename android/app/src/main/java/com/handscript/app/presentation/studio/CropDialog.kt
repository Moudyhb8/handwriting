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

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

@Composable
fun CropDialog(sample: Sample,dismiss: ()->Unit,apply: (Sample)->Unit) {
    val bitmap=sample.crop ?: return
    var left by rememberSaveable { mutableFloatStateOf(0f) }
    var right by rememberSaveable { mutableFloatStateOf(1f) }
    var top by rememberSaveable { mutableFloatStateOf(0f) }
    var bottom by rememberSaveable { mutableFloatStateOf(1f) }
    val x=left..right
    val y=top..bottom
    var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest=dismiss,title={Text(tr("Zuschneiden","Crop")+" · "+sample.char)},text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Detail(tr("Der helle Bereich bleibt erhalten.","Only the bright area will be kept."))
            Box(Modifier.padding(vertical=12.dp).fillMaxWidth().aspectRatio(bitmap.width.toFloat()/bitmap.height).background(Color.White)) {
                Image(bitmap.asImageBitmap(),sample.char.toString(),Modifier.fillMaxSize())
                Canvas(Modifier.matchParentSize()) {
                    val shade=Color.Black.copy(alpha=.45f)
                    drawRect(shade,size=Size(size.width*x.start,size.height))
                    drawRect(shade,Offset(size.width*x.endInclusive,0f),Size(size.width*(1-x.endInclusive),size.height))
                    drawRect(shade,size=Size(size.width,size.height*y.start))
                    drawRect(shade,Offset(0f,size.height*y.endInclusive),Size(size.width,size.height*(1-y.endInclusive)))
                }
            }
            val horizontal=tr("Links und rechts","Left and right")
            val vertical=tr("Oben und unten","Top and bottom")
            Text(horizontal)
            RangeSlider(x,{ if (it.endInclusive-it.start>.05f) {
                left=it.start; right=it.endInclusive; error=false
            } },modifier=Modifier.semantics { contentDescription=horizontal })
            Text(vertical)
            RangeSlider(y,{ if (it.endInclusive-it.start>.05f) {
                top=it.start; bottom=it.endInclusive; error=false
            } },modifier=Modifier.semantics { contentDescription=vertical })
            if (error) Text(tr("Lass etwas mehr Platz um das Zeichen.","Leave more space around the character."),
                Modifier.semantics { liveRegion=LiveRegionMode.Polite },color=scheme.error)
            FlowRow {
                if(left>0f || right<1f || top>0f || bottom<1f) TextButton({
                    left=0f; right=1f; top=0f; bottom=1f; error=false
                }) { Text(tr("Zurücksetzen","Reset")) }
                TextButton({apply(sample.copy(quality=Quality.UNCLEAR,glyph=null))}) {
                    Text(tr("Probe auslassen","Skip sample"))
                }
            }
        }
    },confirmButton={
        TextButton({
            val w=bitmap.width
            val h=bitmap.height
            val pixels=IntArray(w*h)
            bitmap.getPixels(pixels,0,w,0,0,w,h)
            for (i in pixels.indices) if ((i%w).toFloat()/w !in x || (i/w).toFloat()/h !in y) pixels[i]=-1
            val ink=InkMask.extract(w,h,pixels,IntArray(w*h){-1},sample.char)
            if (ink.quality!=Quality.OK) error=true
            else apply(sample.copy(quality=Quality.OK,glyph=ink.glyph(sample.char),
                crop=android.graphics.Bitmap.createBitmap(pixels,w,h,android.graphics.Bitmap.Config.ARGB_8888)))
        }) { Text(tr("Übernehmen","Apply")) }
    },dismissButton={ TextButton(dismiss) { Text(tr("Zurück","Back")) } })
}
