package pl.pum.topspot.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.pum.topspot.ui.theme.GradeLargeStyle
import pl.pum.topspot.ui.theme.GradeSmallStyle
import pl.pum.topspot.ui.theme.InkText
import pl.pum.topspot.ui.theme.LimestoneBorder
import pl.pum.topspot.ui.theme.PineContainer
import pl.pum.topspot.ui.theme.PineGreen
import pl.pum.topspot.ui.theme.StoneGray
import pl.pum.topspot.ui.theme.SurfaceContainer
import pl.pum.topspot.ui.theme.Terracotta

/**
 * Pastylka z wyceną wspinaczkową (np. V5, 6C, 7a).
 * Zielona dla zaliczonych punktów (≥ 1 top), terakota dla niezaliczonych.
 */
@Composable
fun GradeBadge(
    grade: String,
    isTopped: Boolean,
    modifier: Modifier = Modifier,
    large: Boolean = false
) {
    val bgColor = if (isTopped) PineGreen else Terracotta
    val textColor = Color.White
    val horizontalPadding = if (large) 14.dp else 10.dp
    val verticalPadding = if (large) 6.dp else 4.dp
    val textStyle = if (large) GradeLargeStyle else GradeSmallStyle

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = grade,
            color = textColor,
            style = textStyle,
            maxLines = 1
        )
    }
}

/**
 * Etykieta kategorii punktu (Boulder / Droga z liną).
 */
@Composable
fun CategoryBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(SurfaceContainer)
            .border(1.dp, LimestoneBorder, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = StoneGray,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}

/**
 * Logo TopSpot (ekrany logowania i rejestracji).
 */
@Composable
fun TopSpotLogo(
    modifier: Modifier = Modifier,
    subtitle: String? = "Terenowy notatnik wspinaczkowy"
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(PineGreen),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Landscape,
                contentDescription = null,
                tint = PineContainer,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = "TopSpot",
                color = InkText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = StoneGray,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

/**
 * Główny przycisk akcji (min. 52.dp wysokości pod obsługę w terenie).
 */
@Composable
fun TopSpotPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = PineGreen
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White,
            disabledContainerColor = SurfaceContainer,
            disabledContentColor = StoneGray
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
