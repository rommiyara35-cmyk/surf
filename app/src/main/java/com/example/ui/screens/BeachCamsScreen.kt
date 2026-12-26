package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CustomCamEntity
import com.example.data.model.IsraelSurfSpots
import com.example.data.model.SurfRegion
import com.example.data.model.SurfSpot
import com.example.ui.components.GlassCard
import com.example.ui.components.RegionFilterRow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepSlateText
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.MistGray
import com.example.ui.theme.NeonSeafoam
import com.example.ui.theme.OceanGlassBorder
import com.example.ui.theme.OceanNightDeep
import com.example.ui.theme.OceanNightElevated
import com.example.ui.theme.OceanNightMid
import com.example.ui.theme.SunsetAmber
import java.net.URLEncoder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BeachCamsScreen(
    selectedRegion: SurfRegion,
    selectedSpot: SurfSpot,
    customCams: List<CustomCamEntity>,
    onSelectRegion: (SurfRegion) -> Unit,
    onJumpToSpotForecast: (SurfSpot) -> Unit,
    onAddCustomCam: (spotId: String, title: String, rawUrl: String, onResult: (String?) -> Unit) -> Unit,
    onDeleteCustomCam: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var addModalSpot by remember { mutableStateOf<SurfSpot?>(null) }
    var activeEmbedCam by remember { mutableStateOf<CustomCamEntity?>(null) }

    val filteredSpots = remember(selectedRegion, selectedSpot) {
        val list = if (selectedRegion == SurfRegion.ALL) IsraelSurfSpots.all
        else IsraelSurfSpots.all.filter { it.region == selectedRegion }
        // Put the currently selected spot first if it belongs to this filter
        list.sortedByDescending { it.id == selectedSpot.id }
    }

    val openUrl: (String) -> Unit = { url ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Atmospheric Hero Header with Generated Drawable via Coil AsyncImage
        item {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_cams_hero_1798299752805)
            } else null

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(16f / 8.5f)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_cams_hero_1798299752805,
                    contentDescription = "מצלמות חופי ישראל בלילה",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    OceanNightDeep.copy(alpha = 0.25f),
                                    OceanNightDeep.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "מצלמות חוף חיות — ישראל",
                        style = MaterialTheme.typography.headlineSmall,
                        color = FoamWhite
                    )
                    Text(
                        text = "נגן מובנה לשידורי YouTube פתוחים + קישורים מאומתים לפורטלים הישראליים (GoSurf, BeachCam, SeaNow, WaveHub, Surfo).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray
                    )
                }
            }
        }

        // Active Embedded Open Stream Player (if user opened one)
        activeEmbedCam?.let { cam ->
            item {
                EmbeddedYouTubePlayerCard(
                    cam = cam,
                    onOpenExternal = { openUrl("https://www.youtube.com/watch?v=${cam.youtubeVideoId}") },
                    onClose = { activeEmbedCam = null },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        item {
            RegionFilterRow(
                selectedRegion = selectedRegion,
                onSelectRegion = onSelectRegion
            )
        }

        items(filteredSpots, key = { it.id }) { spot ->
            val spotCams = customCams.filter { it.spotId == spot.id }
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("cam_card_${spot.id}"),
                accentBorder = if (spot.id == selectedSpot.id) NeonSeafoam.copy(alpha = 0.55f) else OceanGlassBorder,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spot.nameHe, style = MaterialTheme.typography.titleMedium, color = FoamWhite)
                        Text(
                            "${spot.region.labelHe} · ${spot.subNameHe}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistGray
                        )
                    }
                    FilledTonalButton(
                        onClick = { onJumpToSpotForecast(spot) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = OceanNightElevated,
                            contentColor = NeonSeafoam
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Waves, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("לתחזית", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // User-Added Open Embeddable YouTube Streams for this beach
                if (spotCams.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        spotCams.forEach { cam ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = NeonSeafoam.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, NeonSeafoam.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cam.title, style = MaterialTheme.typography.labelLarge, color = FoamWhite)
                                        Text("שידור פתוח מובנה · YouTube", style = MaterialTheme.typography.labelSmall, color = NeonSeafoam)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { activeEmbedCam = cam }) {
                                            Icon(Icons.Rounded.PlayCircle, "נגן באפליקציה", tint = NeonSeafoam)
                                        }
                                        IconButton(onClick = { openUrl("https://www.youtube.com/watch?v=${cam.youtubeVideoId}") }) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, "פתח ישירות", tint = ElectricCyan, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = {
                                            if (activeEmbedCam?.id == cam.id) activeEmbedCam = null
                                            onDeleteCustomCam(cam.id)
                                        }) {
                                            Icon(Icons.Rounded.Delete, "מחק מצלמה", tint = CoralAlert, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Verified Guaranteed-Working Israeli Cam Portals
                Text(
                    text = "פורטלים מאומתים:",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    spot.camPortals.forEach { portal ->
                        OutlinedButton(
                            onClick = { openUrl(portal.url) },
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = portal.portalName,
                                style = MaterialTheme.typography.labelMedium,
                                color = FoamWhite
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                spot.camPortals.forEach { portal ->
                    Text(
                        text = "• ${portal.portalName}: ${portal.camHint}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGray
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { addModalSpot = spot },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = NeonSeafoam.copy(alpha = 0.16f),
                            contentColor = NeonSeafoam
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_cam_button_${spot.id}")
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("הוסף מצלמה פתוחה", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            val encoded = URLEncoder.encode(spot.youtubeSearchQuery, "UTF-8")
                            openUrl("https://www.youtube.com/results?search_query=$encoded&sp=EgJAAQ%3D%3D")
                        },
                        border = BorderStroke(1.dp, SunsetAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = SunsetAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("חפש לייב ביוטיוב", style = MaterialTheme.typography.labelSmall, color = SunsetAmber)
                    }
                }
            }
        }
    }

    addModalSpot?.let { targetSpot ->
        AddOpenCamDialog(
            spot = targetSpot,
            onDismiss = { addModalSpot = null },
            onSave = { title, url, onError ->
                onAddCustomCam(targetSpot.id, title, url) { err ->
                    if (err == null) {
                        addModalSpot = null
                    } else {
                        onError(err)
                    }
                }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedYouTubePlayerCard(
    cam: CustomCamEntity,
    onOpenExternal: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val embedUrl = "https://www.youtube.com/embed/${cam.youtubeVideoId}?autoplay=0&playsinline=1&rel=0"
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        accentBorder = NeonSeafoam,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "שידור חי: ${cam.title}",
                style = MaterialTheme.typography.titleSmall,
                color = NeonSeafoam,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onOpenExternal) {
                    Text("פתח ישירות", color = ElectricCyan)
                }
                TextButton(onClick = onClose) {
                    Text("סגור", color = MistGray)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        var webViewRef by remember { mutableStateOf<WebView?>(null) }
        androidx.compose.runtime.DisposableEffect(embedUrl) {
            onDispose {
                webViewRef?.apply {
                    stopLoading()
                    loadUrl("about:blank")
                    destroy()
                }
                webViewRef = null
            }
        }
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mediaPlaybackRequiresUserGesture = false
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: android.webkit.WebResourceRequest?
                        ): Boolean {
                            val host = request?.url?.host.orEmpty().lowercase()
                            return !(host.endsWith("youtube.com") ||
                                host.endsWith("youtube-nocookie.com") ||
                                host.endsWith("googlevideo.com") ||
                                host.endsWith("ytimg.com"))
                        }
                    }
                    webViewRef = this
                    loadUrl(embedUrl)
                }
            },
            update = { webView ->
                webViewRef = webView
                if (webView.url != embedUrl) {
                    webView.loadUrl(embedUrl)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
        )
    }
}

@Composable
private fun AddOpenCamDialog(
    spot: SurfSpot,
    onDismiss: () -> Unit,
    onSave: (title: String, url: String, onError: (String) -> Unit) -> Unit
) {
    var title by remember { mutableStateOf("לייב ${spot.nameHe.substringBefore(" (")}") }
    var url by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OceanNightMid,
        titleContentColor = FoamWhite,
        textContentColor = MistGray,
        title = { Text("+ הוסף מצלמה פתוחה ל${spot.nameHe}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "הדבק קישור YouTube Live פתוח (watch?v=, youtu.be או youtube.com/live) והנגן ימיר אותו אוטומטית לשידור מובנה.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistGray
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("שם המצלמה") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonSeafoam,
                        unfocusedBorderColor = OceanGlassBorder,
                        focusedTextColor = FoamWhite,
                        unfocusedTextColor = FoamWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        errorMsg = null
                    },
                    label = { Text("קישור YouTube Live") },
                    placeholder = { Text("https://www.youtube.com/watch?v=...", color = DeepSlateText) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonSeafoam,
                        unfocusedBorderColor = OceanGlassBorder,
                        focusedTextColor = FoamWhite,
                        unfocusedTextColor = FoamWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_cam_url_input")
                )
                errorMsg?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = CoralAlert)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, url) { errorMsg = it } },
                colors = ButtonDefaults.buttonColors(containerColor = NeonSeafoam, contentColor = OceanNightDeep),
                modifier = Modifier.testTag("save_custom_cam_button")
            ) {
                Text("שמור והטמע")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ביטול", color = MistGray)
            }
        }
    )
}
