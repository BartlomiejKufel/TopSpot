package pl.pum.topspot.ui.spots

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import pl.pum.topspot.data.local.PhotoStorage
import pl.pum.topspot.data.model.SpotCategory
import pl.pum.topspot.data.repository.PhotoItemInput
import pl.pum.topspot.data.repository.SpotRepository
import pl.pum.topspot.ui.auth.topSpotFieldColors
import pl.pum.topspot.ui.components.TopSpotPrimaryButton
import pl.pum.topspot.ui.theme.CardWhite
import pl.pum.topspot.ui.theme.ChalkBackground
import pl.pum.topspot.ui.theme.ErrorRed
import pl.pum.topspot.ui.theme.GradeSmallStyle
import pl.pum.topspot.ui.theme.InkText
import pl.pum.topspot.ui.theme.LimestoneBorder
import pl.pum.topspot.ui.theme.MonoCoordsStyle
import pl.pum.topspot.ui.theme.PineGreen
import pl.pum.topspot.ui.theme.StoneGray
import pl.pum.topspot.ui.theme.SurfaceContainer
import pl.pum.topspot.ui.theme.Terracotta
import pl.pum.topspot.ui.theme.TerracottaSoft
import java.util.Locale

@Composable
fun SpotFormScreen(
    state: SpotFormUiState,
    photoStorage: PhotoStorage,
    onNameChange: (String) -> Unit,
    onCategoryChange: (SpotCategory) -> Unit,
    onGradeSelected: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onAddPhotos: (List<Uri>) -> Unit,
    onRemovePhotoAt: (Int) -> Unit,
    onSaveClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    val context = LocalContext.current
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onAddPhotos(listOf(uri))
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = photoStorage.createTempCameraUri()
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Brak uprawnienia do aparatu.", Toast.LENGTH_SHORT).show()
        }
    }

    val gallerySingleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAddPhotos(listOf(uri))
        }
    }

    val galleryMultiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(SpotRepository.MAX_PHOTOS_PER_SPOT)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPhotos(uris)
        }
    }

    fun launchCamera() {
        if (state.remainingPhotoSlots <= 0) return
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val uri = photoStorage.createTempCameraUri()
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGallery() {
        val remaining = state.remainingPhotoSlots
        if (remaining <= 0) return
        if (remaining == 1) {
            gallerySingleLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } else {
            galleryMultiLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    Scaffold(
        containerColor = ChalkBackground,
        topBar = {
            Column(modifier = Modifier.background(ChalkBackground)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onCloseClick),
                            shape = CircleShape,
                            color = CardWhite,
                            border = BorderStroke(1.dp, LimestoneBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Zamknij",
                                    tint = InkText
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (state.isEditMode) "Edytuj punkt" else "Nowy punkt",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkText
                        )
                    }

                    // Plakietka współrzędnych
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TerracottaSoft,
                        border = BorderStroke(1.dp, LimestoneBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = Terracotta,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.4f, %.4f",
                                    state.latitude,
                                    state.longitude
                                ),
                                style = MonoCoordsStyle,
                                color = InkText
                            )
                        }
                    }
                }
                HorizontalDivider(color = LimestoneBorder)
            }
        },
        bottomBar = {
            Surface(color = ChalkBackground) {
                Column {
                    HorizontalDivider(color = LimestoneBorder)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        TopSpotPrimaryButton(
                            text = if (state.isSaving) "Zapisywanie..." else "Zapisz punkt",
                            onClick = onSaveClick,
                            enabled = !state.isSaving && !state.isLoading
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PineGreen)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Zdjęcia (max 3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Zdjęcia (maks. ${SpotRepository.MAX_PHOTOS_PER_SPOT})",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (index in 0 until SpotRepository.MAX_PHOTOS_PER_SPOT) {
                            val photo = state.photos.getOrNull(index)
                            PhotoSlotCard(
                                photo = photo,
                                photoStorage = photoStorage,
                                onAddClick = { launchGallery() },
                                onRemoveClick = { onRemovePhotoAt(index) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PhotoSourceButton(
                            icon = Icons.Outlined.PhotoCamera,
                            label = "Aparat",
                            enabled = state.remainingPhotoSlots > 0,
                            onClick = { launchCamera() },
                            modifier = Modifier.weight(1f)
                        )
                        PhotoSourceButton(
                            icon = Icons.Outlined.PhotoLibrary,
                            label = "Galeria",
                            enabled = state.remainingPhotoSlots > 0,
                            onClick = { launchGallery() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Nazwa punktu
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Nazwa punktu",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkText
                    )
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = onNameChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("np. Okap nad Potokiem", color = StoneGray) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = topSpotFieldColors()
                    )
                }

                // Kategoria
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Kategoria",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpotCategory.entries.forEach { category ->
                            val selected = state.category == category
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onCategoryChange(category) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) PineGreen else CardWhite,
                                border = if (selected) null else BorderStroke(1.dp, LimestoneBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = category.displayName,
                                        color = if (selected) Color.White else InkText,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // Trudność trasy
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Trudność",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkText
                        )
                        Text(
                            text = "Odpowiednik: ${state.alternativeGradeLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StoneGray
                        )
                    }

                    val options = state.gradeOptions
                    val gradeListState = rememberLazyListState()
                    val selectedIndex = options.indexOf(state.selectedGradeLabel).coerceAtLeast(0)

                    LaunchedEffect(selectedIndex, state.category, state.preferredScale) {
                        gradeListState.animateScrollToItem((selectedIndex - 2).coerceAtLeast(0))
                    }

                    LazyRow(
                        state = gradeListState,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(options) { option ->
                            val selected = option.equals(state.selectedGradeLabel, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .clickable { onGradeSelected(option) },
                                shape = CircleShape,
                                color = if (selected) Terracotta else CardWhite,
                                border = if (selected) null else BorderStroke(1.dp, LimestoneBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = option,
                                        style = GradeSmallStyle,
                                        color = if (selected) Color.White else InkText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Notatki
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Notatki",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkText
                    )
                    OutlinedTextField(
                        value = state.notes,
                        onValueChange = onNotesChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        placeholder = {
                            Text(
                                "Wskazówki, chwyty, warunki (np. najlepiej na sucho)",
                                color = StoneGray
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = topSpotFieldColors()
                    )
                }

                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage,
                        color = ErrorRed,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PhotoSlotCard(
    photo: PhotoItemInput?,
    photoStorage: PhotoStorage,
    onAddClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (photo != null) {
        val model: Any = when (photo) {
            is PhotoItemInput.Existing -> photoStorage.resolveFile(photo.relativePath)
            is PhotoItemInput.NewUri -> photo.uri
        }
        Box(
            modifier = modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceContainer)
        ) {
            AsyncImage(
                model = model,
                contentDescription = "Zdjęcie skały",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemoveClick),
                shape = CircleShape,
                color = CardWhite,
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Usuń zdjęcie",
                        tint = InkText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    } else {
        val dashColor = StoneGray.copy(alpha = 0.45f)
        Box(
            modifier = modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(CardWhite)
                .drawBehind {
                    drawRoundRect(
                        color = dashColor,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        ),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                }
                .clickable(onClick = onAddClick),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddAPhoto,
                    contentDescription = null,
                    tint = StoneGray,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "+ Dodaj zdjęcie",
                    style = MaterialTheme.typography.labelSmall,
                    color = StoneGray,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PhotoSourceButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) CardWhite else SurfaceContainer,
        border = BorderStroke(1.dp, LimestoneBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) PineGreen else StoneGray,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) InkText else StoneGray
            )
        }
    }
}
