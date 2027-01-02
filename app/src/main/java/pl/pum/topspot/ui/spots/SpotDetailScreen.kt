package pl.pum.topspot.ui.spots

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pl.pum.topspot.data.local.PhotoStorage
import pl.pum.topspot.data.model.GradeConverter
import pl.pum.topspot.ui.components.CategoryBadge
import pl.pum.topspot.ui.components.GradeBadge
import pl.pum.topspot.ui.qr.ShareQrBottomSheet
import pl.pum.topspot.ui.theme.CardWhite
import pl.pum.topspot.ui.theme.ChalkBackground
import pl.pum.topspot.ui.theme.CounterValueStyle
import pl.pum.topspot.ui.theme.ErrorRed
import pl.pum.topspot.ui.theme.InkText
import pl.pum.topspot.ui.theme.LimestoneBorder
import pl.pum.topspot.ui.theme.MonoCoordsStyle
import pl.pum.topspot.ui.theme.OnTerracottaSoft
import pl.pum.topspot.ui.theme.PineGreen
import pl.pum.topspot.ui.theme.StoneGray
import pl.pum.topspot.ui.theme.SurfaceContainer
import pl.pum.topspot.ui.theme.Terracotta
import pl.pum.topspot.ui.theme.TerracottaSoft
import pl.pum.topspot.util.HapticFeedbackHelper
import java.util.Locale

@Composable
fun SpotDetailScreen(
    state: SpotDetailUiState,
    photoStorage: PhotoStorage,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onFavoriteClick: () -> Unit,
    onIncrementAttempts: () -> Unit,
    onDecrementAttempts: () -> Unit,
    onIncrementTops: () -> Unit,
    onDecrementTops: () -> Unit,
    onShareQrClick: () -> Unit
) {
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showShareQrSheet by remember { mutableStateOf(false) }

    val spotWithPhotos = state.spotWithPhotos
    if (!state.isLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ChalkBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = PineGreen)
        }
        return
    }

    if (spotWithPhotos == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ChalkBackground)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Nie znaleziono punktu.",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkText
                )
                TextButton(onClick = onBackClick) {
                    Text("Wróć", color = PineGreen)
                }
            }
        }
        return
    }

    val spot = spotWithPhotos.spot
    val photos = spotWithPhotos.sortedPhotos
    val gradeLabel = GradeConverter.displayGrade(spot, state.preferredScale)

    Scaffold(
        containerColor = ChalkBackground,
        bottomBar = {
            Surface(color = ChalkBackground) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            showShareQrSheet = true
                            onShareQrClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PineGreen,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Udostępnij przez QR",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
        ) {
            // Górna karuzela zdjęć
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(SurfaceContainer)
            ) {
                if (photos.isNotEmpty()) {
                    val pagerState = rememberPagerState(pageCount = { photos.size })
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        AsyncImage(
                            model = photoStorage.resolveFile(photos[page].localPath),
                            contentDescription = "Zdjęcie punktu ${page + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, bottom = 14.dp),
                        shape = RoundedCornerShape(50),
                        color = CardWhite.copy(alpha = 0.92f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(photos.size) { index ->
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (pagerState.currentPage == index) PineGreen else LimestoneBorder
                                        )
                                )
                            }
                        }
                    }

                    // Licznik zdjęć
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 14.dp),
                        shape = RoundedCornerShape(50),
                        color = CardWhite.copy(alpha = 0.92f)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1}/${photos.size}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = InkText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Landscape,
                                contentDescription = null,
                                tint = StoneGray.copy(alpha = 0.6f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Brak zdjęć",
                                style = MaterialTheme.typography.labelMedium,
                                color = StoneGray
                            )
                        }
                    }
                }

                // przycisk Wstecz
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 16.dp, top = 16.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBackClick),
                    shape = CircleShape,
                    color = CardWhite.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, LimestoneBorder),
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Wróć",
                            tint = InkText
                        )
                    }
                }

                // przycisk Ulubione
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp, top = 16.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onFavoriteClick),
                    shape = CircleShape,
                    color = CardWhite.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, LimestoneBorder),
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (spot.isFavorite) {
                                Icons.Filled.Favorite
                            } else {
                                Icons.Outlined.FavoriteBorder
                            },
                            contentDescription = if (spot.isFavorite) "Usuń z ulubionych" else "Dodaj do ulubionych",
                            tint = if (spot.isFavorite) Terracotta else InkText
                        )
                    }
                }
            }

            // Szczegóły
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Nazwa i wycena
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = spot.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkText,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    GradeBadge(
                        grade = gradeLabel,
                        isTopped = spotWithPhotos.isTopped,
                        large = true
                    )
                }

                // Kategoria+gps
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryBadge(label = spot.category.displayName)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CardWhite,
                        border = BorderStroke(1.dp, LimestoneBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
                                    spot.latitude,
                                    spot.longitude
                                ),
                                style = MonoCoordsStyle,
                                color = StoneGray
                            )
                        }
                    }
                }

                // Przyciski Edytuj i Usuń
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onEditClick),
                        shape = RoundedCornerShape(50),
                        color = CardWhite,
                        border = BorderStroke(1.dp, LimestoneBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = InkText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Edytuj",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkText
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showDeleteDialog = true },
                        shape = RoundedCornerShape(50),
                        color = CardWhite,
                        border = BorderStroke(1.dp, LimestoneBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Usuń",
                                style = MaterialTheme.typography.labelLarge,
                                color = ErrorRed
                            )
                        }
                    }
                }

                // Próby & Topy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CounterCard(
                        title = "Próby",
                        value = spot.attempts,
                        isTopCard = false,
                        onDecrement = onDecrementAttempts,
                        onIncrement = onIncrementAttempts,
                        modifier = Modifier.weight(1f)
                    )
                    CounterCard(
                        title = "Topy",
                        value = spot.tops,
                        isTopCard = true,
                        onDecrement = onDecrementTops,
                        onIncrement = {
                            HapticFeedbackHelper.vibrateTopScored(context)
                            onIncrementTops()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Notatki
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, LimestoneBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notes,
                                contentDescription = null,
                                tint = PineGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Notatki",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkText
                            )
                        }
                        Text(
                            text = spot.notes.ifBlank { "Brak notatek dla tego punktu." },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (spot.notes.isBlank()) StoneGray else InkText
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Usunąć punkt?",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkText
                )
            },
            text = {
                Text(
                    text = "Punkt „${spot.name}” oraz jego zdjęcia zostaną trwale usunięte.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StoneGray
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteConfirm()
                    }
                ) {
                    Text("Usuń", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Anuluj", color = PineGreen)
                }
            }
        )
    }

    if (showShareQrSheet) {
        ShareQrBottomSheet(
            spot = spot,
            preferredScale = state.preferredScale,
            onDismiss = { showShareQrSheet = false }
        )
    }
}

@Composable
private fun CounterCard(
    title: String,
    value: Int,
    isTopCard: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isTopCard) Terracotta else LimestoneBorder
    val borderWidth = if (isTopCard) 1.5.dp else 1.dp

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isTopCard) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TerracottaSoft
                    ) {
                        Text(
                            text = "Top!",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = OnTerracottaSoft,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isTopCard) InkText else StoneGray
                )
            }

            Text(
                text = value.toString(),
                style = CounterValueStyle,
                color = InkText
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = value > 0, onClick = onDecrement),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isTopCard) TerracottaSoft else SurfaceContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Remove,
                            contentDescription = "Zmniejsz $title",
                            tint = if (value > 0) InkText else StoneGray.copy(alpha = 0.4f)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onIncrement),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isTopCard) Terracotta else SurfaceContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Zwiększ $title",
                            tint = if (isTopCard) Color.White else InkText
                        )
                    }
                }
            }
        }
    }
}
