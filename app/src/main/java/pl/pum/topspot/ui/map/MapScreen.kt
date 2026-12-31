package pl.pum.topspot.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import pl.pum.topspot.R
import pl.pum.topspot.data.model.GradeConverter
import pl.pum.topspot.ui.theme.CardWhite
import pl.pum.topspot.ui.theme.InkText
import pl.pum.topspot.ui.theme.LimestoneBorder
import pl.pum.topspot.ui.theme.PineGreen
import pl.pum.topspot.ui.theme.Terracotta
import pl.pum.topspot.util.HapticFeedbackHelper

@Composable
fun MapScreen(
    state: MapUiState,
    initialViewport: pl.pum.topspot.data.local.MapViewport,
    onSaveViewport: (lat: Double, lng: Double, zoom: Double) -> Unit,
    onSpotClick: (Long) -> Unit,
    onAddSpotAt: (lat: Double, lng: Double) -> Unit,
    onQrScannerClick: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 20.0
            controller.setZoom(initialViewport.zoom)
            controller.setCenter(GeoPoint(initialViewport.latitude, initialViewport.longitude))
        }
    }

    val locationOverlay = remember {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView)
    }

    // Reakcja na długie przytrzymanie mapy (wibracja + przejście do dodawania punktu)
    val mapEventsOverlay = remember(onAddSpotAt) {
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean = false

            override fun longPressHelper(p: GeoPoint): Boolean {
                HapticFeedbackHelper.vibrateLongPress(context)
                onAddSpotAt(p.latitude, p.longitude)
                return true
            }
        })
    }

    // Zarządzanie cyklem życia MapView
    DisposableEffect(lifecycleOwner, mapView, hasLocationPermission) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    if (hasLocationPermission) {
                        locationOverlay.enableMyLocation()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    val center = mapView.mapCenter
                    onSaveViewport(center.latitude, center.longitude, mapView.zoomLevelDouble)
                    locationOverlay.disableMyLocation()
                    mapView.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            val center = mapView.mapCenter
            onSaveViewport(center.latitude, center.longitude, mapView.zoomLevelDouble)
            locationOverlay.disableMyLocation()
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    // Włącz overlay lokalizacji po uzyskaniu uprawnień
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            locationOverlay.enableMyLocation()
        } else {
            locationOverlay.disableMyLocation()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { mapView },
            update = { view ->
                view.overlays.clear()
                view.overlays.add(mapEventsOverlay)
                if (hasLocationPermission) {
                    view.overlays.add(locationOverlay)
                }

                state.spots.forEach { item ->
                    val spot = item.spot
                    val gradeLabel = GradeConverter.displayGrade(spot, state.preferredScale)
                    val marker = Marker(view).apply {
                        position = GeoPoint(spot.latitude, spot.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        icon = MapMarkerFactory.createGradePin(
                            context = context,
                            gradeLabel = gradeLabel,
                            isTopped = item.isTopped
                        )
                        title = "${spot.name} ($gradeLabel)"
                        setOnMarkerClickListener { _, _ ->
                            onSpotClick(spot.id)
                            true
                        }
                    }
                    view.overlays.add(marker)
                }

                view.invalidate()
            }
        )

        // Górny pasek: plakietka TopSpot + przycisk skanera QR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CardWhite,
                    border = BorderStroke(1.dp, LimestoneBorder),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.topspot_logo),
                            contentDescription = "Logo TopSpot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TopSpot",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = InkText
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onQrScannerClick),
                    shape = CircleShape,
                    color = CardWhite,
                    border = BorderStroke(1.dp, LimestoneBorder),
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.QrCodeScanner,
                            contentDescription = "Skanuj kod QR",
                            tint = InkText,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Podpowiedź gestu długiego przytrzymania
            Surface(
                shape = RoundedCornerShape(50),
                color = CardWhite,
                border = BorderStroke(1.dp, LimestoneBorder),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = Terracotta,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Przytrzymaj mapę, aby dodać punkt",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkText
                    )
                }
            }
        }

        // Przycisk wycentrowania mapy na aktualną pozycję gps
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 18.dp)
                .size(52.dp)
                .clip(CircleShape)
                .clickable {
                    if (!hasLocationPermission) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                        return@clickable
                    }
                    val myLocation = locationOverlay.myLocation
                    if (myLocation != null) {
                        mapView.controller.animateTo(myLocation, 15.5, 500L)
                    } else {
                        Toast
                            .makeText(context, "Szukanie sygnału GPS...", Toast.LENGTH_SHORT)
                            .show()
                    }
                },
            shape = CircleShape,
            color = CardWhite,
            border = BorderStroke(1.dp, LimestoneBorder),
            shadowElevation = 3.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = "Wycentruj na mojej pozycji",
                    tint = PineGreen,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
