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
    var x by remember { mutableStateOf(0f..1f) }
    var y by remember { mutableStateOf(0f..1f) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest=dismiss,title={Text(tr("Zuschneiden","Crop")+" · "+sample.char)},text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().aspectRatio(bitmap.width.toFloat()/bitmap.height)) {
                Image(bitmap.asImageBitmap(),sample.char.toString(),Modifier.fillMaxSize())
                Canvas(Modifier.matchParentSize()) {
                    val shade=Color.Black.copy(alpha=.45f)
                    drawRect(shade,size=Size(size.width*x.start,size.height))
                    drawRect(shade,Offset(size.width*x.endInclusive,0f),Size(size.width*(1-x.endInclusive),size.height))
                    drawRect(shade,size=Size(size.width,size.height*y.start))
                    drawRect(shade,Offset(0f,size.height*y.endInclusive),Size(size.width,size.height*(1-y.endInclusive)))
                }
            }
            Text(tr("Links und rechts","Left and right"))
            RangeSlider(x,{ if (it.endInclusive-it.start>.05f) x=it })
            Text(tr("Oben und unten","Top and bottom"))
            RangeSlider(y,{ if (it.endInclusive-it.start>.05f) y=it })
            if (error) Text(tr("Mehr Abstand zur Tinte lassen oder neu schreiben.","Leave space around the ink or write again."))
            TextButton({apply(sample.copy(quality=Quality.UNCLEAR,glyph=null))}) {
                Text(tr("Probe auslassen","Skip sample"))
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
