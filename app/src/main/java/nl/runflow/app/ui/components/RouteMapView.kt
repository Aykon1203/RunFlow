package nl.runflow.app.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import nl.runflow.app.model.TrackPoint
import nl.runflow.app.ui.theme.RunFlowColors
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polyline

/**
 * OpenStreetMap routekaart (via osmdroid, gratis en zonder API-key) met donkere sportstijl
 * en elektrisch limoengroene routelijn.
 */
@Composable
fun RouteMapView(
    trackPoints: List<TrackPoint>,
    followLatest: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            controller.setZoom(16.0)
            // Standaard Nederland (Utrecht) zolang er nog geen GPS-fix is
            controller.setCenter(GeoPoint(52.0907, 5.1214))

            // Subtiele donkere kaart-stijl passend bij AMOLED thema
            val darkMatrix = ColorMatrix(
                floatArrayOf(
                    -0.88f, 0f, 0f, 0f, 235f,
                    0f, -0.88f, 0f, 0f, 235f,
                    0f, 0f, -0.82f, 0f, 235f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(darkMatrix))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(RunFlowColors.Surface)
    ) {
        AndroidView(
            factory = { mapView },
            update = { mv ->
                mv.overlays.clear()
                if (trackPoints.isNotEmpty()) {
                    val geoPoints = trackPoints.map { GeoPoint(it.latitude, it.longitude) }

                    val line = Polyline(mv).apply {
                        setPoints(geoPoints)
                        outlinePaint.color = android.graphics.Color.parseColor("#C6FF00")
                        outlinePaint.strokeWidth = 11f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                    }
                    mv.overlays.add(line)

                    if (followLatest) {
                        mv.controller.animateTo(geoPoints.last())
                        if (mv.zoomLevelDouble < 15.5) {
                            mv.controller.setZoom(16.5)
                        }
                    } else if (geoPoints.size >= 2) {
                        val box = BoundingBox.fromGeoPointsSafe(geoPoints)
                        mv.post {
                            try {
                                mv.zoomToBoundingBox(box.increaseByScale(1.25f), false, 48)
                            } catch (_: Exception) {
                                mv.controller.setCenter(geoPoints.first())
                            }
                        }
                    } else {
                        mv.controller.setCenter(geoPoints.first())
                        mv.controller.setZoom(16.5)
                    }
                }
                mv.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        if (trackPoints.isEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC090B0E))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (followLatest) "Wachten op GPS-signaal..." else "Geen GPS-route vastgelegd",
                    color = RunFlowColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}
