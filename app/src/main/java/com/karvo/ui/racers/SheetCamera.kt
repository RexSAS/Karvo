package com.karvo.ui.racers

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.compose.BackHandler
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.content.ContextCompat
import com.karvo.R
import com.karvo.ui.components.accentGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * A camera for a results sheet: one tap per page, as many pages as it has, then Done hands them all over at once,
 * in the order they were taken. A page can be dropped from the strip (its ✕) before Done. Needs the camera permission.
 * Drawn over the whole page it's put on (back closes it).
 */
@Composable
fun SheetCamera(maxPages: Int, onDone: (List<Uri>) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY // small print: every pixel helps
            isTapToFocusEnabled = true
        }
    }
    DisposableEffect(lifecycleOwner) {
        controller.bindToLifecycle(lifecycleOwner)
        onDispose { controller.unbind() }
    }
    val dir = remember { File(context.cacheDir, "results").apply { mkdirs() } }
    val shots = remember { mutableStateListOf<File>() }
    var busy by remember { mutableStateOf(false) }
    val flash = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val strip = rememberLazyListState()
    LaunchedEffect(shots.size) { if (shots.isNotEmpty()) strip.animateScrollToItem(shots.size - 1) }
    fun shoot() {
        if (busy || shots.size >= maxPages) return
        busy = true
        val file = File(dir, "page-${System.currentTimeMillis()}.jpg")
        controller.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    busy = false
                    shots += file
                }

                override fun onError(e: ImageCaptureException) { busy = false }
            },
        )
        // A white blink: the page is taken.
        scope.launch { flash.snapTo(0.7f); flash.animateTo(0f, tween(250)) }
    }

    BackHandler(onBack = onCancel)
    run {
        // Swallows taps so nothing on the page under it reacts.
        Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {}) {
            AndroidView(
                factory = { PreviewView(it).apply { this.controller = controller; scaleType = PreviewView.ScaleType.FIT_CENTER } },
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = flash.value)))
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cancel), tint = Color.White) }
                Text(
                    stringResource(R.string.race_camera_hint),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).navigationBarsPadding().padding(vertical = 12.dp)) {
                // The pages so far, newest on the right; ✕ drops one.
                LazyRow(state = strip, horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), modifier = Modifier.height(if (shots.isEmpty()) 0.dp else 76.dp)) {
                    itemsIndexed(shots, key = { _, f -> f.name }) { i, file ->
                        Box {
                            Thumb(file, Modifier.size(width = 54.dp, height = 72.dp).clip(RoundedCornerShape(6.dp)).border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(6.dp)))
                            Text("${i + 1}", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.BottomStart).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 4.dp))
                            Box(
                                Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.7f))
                                    .clickable { shots.remove(file); file.delete() },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.delete), tint = Color.White, modifier = Modifier.size(14.dp)) }
                        }
                    }
                }
                if (shots.isNotEmpty()) Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    // The shutter: a white ring, gold while a page is being saved.
                    Box(
                        Modifier.size(72.dp).border(4.dp, Color.White, CircleShape).padding(6.dp).clip(CircleShape)
                            .background(if (busy) accentGold() else Color.White).clickable(enabled = !busy && shots.size < maxPages, onClick = ::shoot),
                    )
                    Button(
                        onClick = { onDone(shots.map { Uri.fromFile(it) }) },
                        enabled = shots.isNotEmpty() && !busy,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) { Text(if (shots.isEmpty()) stringResource(R.string.race_camera_done_empty) else pluralStringResource(R.plurals.race_camera_done, shots.size, shots.size)) }
                }
            }
        }
    }
}

/** A small copy of a page photo for the strip, decoded off the main thread. */
@Composable
private fun Thumb(file: File, modifier: Modifier) {
    val image by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                // Android 9+ turns it upright as the camera saved it; older ones show it as stored (it still reads fine).
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(file)) { d, info, _ ->
                        d.setTargetSize(info.size.width / 16, info.size.height / 16)
                    }.asImageBitmap()
                } else BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = 16 })?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier.background(Color.DarkGray)) {
        image?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}
