package pl.pum.topspot.ui.qr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.pum.topspot.data.local.entity.SpotEntity
import pl.pum.topspot.data.model.GradeConverter
import pl.pum.topspot.data.model.GradeScale
import pl.pum.topspot.ui.theme.CardWhite
import pl.pum.topspot.ui.theme.InkText
import pl.pum.topspot.ui.theme.LimestoneBorder
import pl.pum.topspot.ui.theme.StoneGray
import pl.pum.topspot.ui.theme.SurfaceContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareQrBottomSheet(
    spot: SpotEntity,
    preferredScale: GradeScale,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val gradeLabel = GradeConverter.displayGrade(spot, preferredScale)

    val qrBitmap = remember(spot.id, spot.updatedAt, spot.gradeV, spot.gradeFr) {
        val payload = SpotQrCodec.encodeSpot(spot)
        SpotQrCodec.generateQrBitmap(payload, sizePx = 720).asImageBitmap()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Górny pasek: tytuł + przycisk zamknij
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Udostępnij punkt",
                    style = MaterialTheme.typography.titleMedium,
                    color = StoneGray
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Zamknij",
                        tint = InkText
                    )
                }
            }

            // Podsumowanie: Nazwa • Wycena • Kategoria
            Text(
                text = "${spot.name} • $gradeLabel • ${spot.category.displayName}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = InkText,
                textAlign = TextAlign.Center
            )

            // Kod QR w ramce
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, LimestoneBorder)
            ) {
                Image(
                    bitmap = qrBitmap,
                    contentDescription = "Kod QR punktu ${spot.name}",
                    modifier = Modifier
                        .size(230.dp)
                        .padding(14.dp)
                )
            }

            // Informacja o braku zdjęć w kodzie QR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceContainer)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = StoneGray,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Kod zawiera dane punktu (bez zdjęć).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StoneGray
                )
            }

            // Przycisk Zamknij
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LimestoneBorder)
            ) {
                Text(
                    text = "Zamknij",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
