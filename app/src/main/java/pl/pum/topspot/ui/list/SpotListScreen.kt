package pl.pum.topspot.ui.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pl.pum.topspot.data.local.PhotoStorage
import pl.pum.topspot.data.local.entity.SpotWithPhotos
import pl.pum.topspot.data.model.GradeConverter
import pl.pum.topspot.data.model.GradeScale
import pl.pum.topspot.data.model.SpotCategory
import pl.pum.topspot.ui.components.CategoryBadge
import pl.pum.topspot.ui.components.GradeBadge
import pl.pum.topspot.ui.theme.CardWhite
import pl.pum.topspot.ui.theme.ChalkBackground
import pl.pum.topspot.ui.theme.InkText
import pl.pum.topspot.ui.theme.LimestoneBorder
import pl.pum.topspot.ui.theme.OnPineContainer
import pl.pum.topspot.ui.theme.PineContainer
import pl.pum.topspot.ui.theme.PineGreen
import pl.pum.topspot.ui.theme.StoneGray
import pl.pum.topspot.ui.theme.SurfaceContainer
import pl.pum.topspot.ui.theme.Terracotta
import kotlin.math.roundToInt

@Composable
fun SpotListScreen(
    state: SpotListUiState,
    photoStorage: PhotoStorage,
    onSelectAll: () -> Unit,
    onToggleFavorites: () -> Unit,
    onToggleTopped: () -> Unit,
    onToggleCategory: (SpotCategory) -> Unit,
    onGradeRangeChange: (Int, Int) -> Unit,
    onSpotClick: (Long) -> Unit,
    onFavoriteClick: (Long, Boolean) -> Unit
) {
    val filters = state.filters
    val scale = state.preferredScale

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ChalkBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Nagłówek
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Twoje trasy",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkText
                )
                Text(
                    text = formatSpotCountSubtitle(state.totalSpotCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = StoneGray
                )
            }
        }

        // Filtry główne
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipButton(
                        label = "Wszystkie",
                        selected = filters.isAllSelected,
                        onClick = onSelectAll
                    )
                    FilterChipButton(
                        label = "Tylko polubione",
                        selected = filters.favoritesOnly,
                        icon = Icons.Outlined.FavoriteBorder,
                        iconTint = if (filters.favoritesOnly) Color.White else Terracotta,
                        onClick = onToggleFavorites
                    )
                    FilterChipButton(
                        label = "Zaliczone",
                        selected = filters.toppedOnly,
                        icon = Icons.Outlined.CheckCircle,
                        iconTint = if (filters.toppedOnly) Color.White else PineGreen,
                        onClick = onToggleTopped
                    )
                }

                // Filtry kategorii: Boulder / Droga z liną
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpotCategory.entries.forEach { category ->
                        FilterChipButton(
                            label = category.displayName,
                            selected = filters.selectedCategory == category,
                            onClick = { onToggleCategory(category) }
                        )
                    }
                }
            }
        }

        // Suwak trudności
        item {
            GradeRangeFilterCard(
                minLevel = filters.minLevel,
                maxLevel = filters.maxLevel,
                scale = scale,
                onRangeChange = onGradeRangeChange
            )
        }

        // Lista punktów
        if (state.spots.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, LimestoneBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Landscape,
                            contentDescription = null,
                            tint = StoneGray.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (state.totalSpotCount == 0) {
                                "Nie masz jeszcze żadnych punktów."
                            } else {
                                "Brak tras pasujących do filtrów."
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = InkText
                        )
                        Text(
                            text = if (state.totalSpotCount == 0) {
                                "Przytrzymaj mapę, aby dodać pierwszą skałę."
                            } else {
                                "Zmień filtry lub zakres trudności."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = StoneGray
                        )
                    }
                }
            }
        } else {
            items(state.spots, key = { it.spot.id }) { item ->
                SpotListCard(
                    item = item,
                    scale = scale,
                    photoStorage = photoStorage,
                    onClick = { onSpotClick(item.spot.id) },
                    onFavoriteClick = {
                        onFavoriteClick(item.spot.id, item.spot.isFavorite)
                    }
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddLocationAlt,
                    contentDescription = null,
                    tint = StoneGray,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Nowe punkty dodasz przytrzymując punkt na mapie.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StoneGray
                )
            }
        }
    }
}

@Composable
private fun FilterChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    iconTint: Color = InkText
) {
    Surface(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) PineGreen else CardWhite,
        border = if (selected) null else BorderStroke(1.dp, LimestoneBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else InkText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GradeRangeFilterCard(
    minLevel: Int,
    maxLevel: Int,
    scale: GradeScale,
    onRangeChange: (Int, Int) -> Unit
) {
    val minLabel = GradeConverter.displayGradeForLevel(minLevel, scale)
    val maxLabel = GradeConverter.displayGradeForLevel(maxLevel, scale)
    val midLevel = (GradeConverter.MIN_LEVEL + GradeConverter.MAX_LEVEL) / 2

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, LimestoneBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Zakres trudności",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkText
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PineContainer
                ) {
                    Text(
                        text = "$minLabel – $maxLabel",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = OnPineContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            RangeSlider(
                value = minLevel.toFloat()..maxLevel.toFloat(),
                onValueChange = { range ->
                    onRangeChange(range.start.roundToInt(), range.endInclusive.roundToInt())
                },
                valueRange = GradeConverter.MIN_LEVEL.toFloat()..GradeConverter.MAX_LEVEL.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = PineGreen,
                    activeTrackColor = PineGreen,
                    inactiveTrackColor = LimestoneBorder
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = GradeConverter.displayGradeForLevel(GradeConverter.MIN_LEVEL, scale),
                    style = MaterialTheme.typography.labelSmall,
                    color = StoneGray
                )
                Text(
                    text = GradeConverter.displayGradeForLevel(midLevel, scale),
                    style = MaterialTheme.typography.labelSmall,
                    color = StoneGray
                )
                Text(
                    text = GradeConverter.displayGradeForLevel(GradeConverter.MAX_LEVEL, scale),
                    style = MaterialTheme.typography.labelSmall,
                    color = StoneGray
                )
            }
        }
    }
}

@Composable
private fun SpotListCard(
    item: SpotWithPhotos,
    scale: GradeScale,
    photoStorage: PhotoStorage,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    val spot = item.spot
    val gradeLabel = GradeConverter.displayGrade(spot, scale)
    val coverPath = item.coverPhotoPath

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, LimestoneBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Miniaturka zdjęcia lub placeholder
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                if (coverPath != null) {
                    AsyncImage(
                        model = photoStorage.resolveFile(coverPath),
                        contentDescription = spot.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Landscape,
                        contentDescription = null,
                        tint = StoneGray,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GradeBadge(
                        grade = gradeLabel,
                        isTopped = item.isTopped
                    )
                    CategoryBadge(label = spot.category.displayName)
                }

                Text(
                    text = spot.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Próby: ${spot.attempts} • Topy: ${spot.tops}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StoneGray
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onFavoriteClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (spot.isFavorite) {
                        Icons.Filled.Favorite
                    } else {
                        Icons.Outlined.FavoriteBorder
                    },
                    contentDescription = if (spot.isFavorite) {
                        "Usuń z ulubionych"
                    } else {
                        "Dodaj do ulubionych"
                    },
                    tint = if (spot.isFavorite) Terracotta else StoneGray,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private fun formatSpotCountSubtitle(count: Int): String = when {
    count == 1 -> "1 zapisany punkt"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "$count zapisane punkty"
    else -> "$count zapisanych punktów"
}
