package pl.pum.topspot.ui.qr

import android.Manifest
import android.content.pm.PackageManager
import android.view.View
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import com.journeyapps.barcodescanner.DefaultDecoderFactory
import pl.pum.topspot.ui.theme.CardWhite
import pl.pum.topspot.ui.theme.ErrorRed
import pl.pum.topspot.ui.theme.InkText
import pl.pum.topspot.ui.theme.Terracotta

@Composable
fun QrScannerScreen(
    state: QrScannerUiState,
    onCodeScanned: (String) -> Unit,
    onClearError: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(state.errorMessage) {
        val message = state.errorMessage ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        onClearError()
    }

    var lastScanTimestamp by remember { mutableStateOf(0L) }

    val barcodeView = remember {
        DecoratedBarcodeView(context).apply {
            decoderFactory = DefaultDecoderFactory(listOf(BarcodeFormat.QR_CODE))
            setStatusText("")
            // Ukrywamy domyślny prostokątny celownik ZXing, żeby została wyłącznie nasza ramka TopSpot
            viewFinder.visibility = View.GONE
            statusView.visibility = View.GONE
            decodeContinuous(object : BarcodeCallback {
                override fun barcodeResult(result: BarcodeResult?) {
                    val text = result?.text ?: return
                    val now = System.currentTimeMillis()
                    if (now - lastScanTimestamp < 2000L) return
                    lastScanTimestamp = now
                    onCodeScanned(text)
                }
            })
        }
    }

    DisposableEffect(lifecycleOwner, barcodeView, hasCameraPermission) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (hasCameraPermission) {
                        barcodeView.resume()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    barcodeView.pause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (hasCameraPermission) {
            barcodeView.resume()
        }
        onDispose {
            barcodeView.pause()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkText)
    ) {
        if (hasCameraPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { barcodeView }
            )
            // Delikatne przyciemnienie wokół ramki skanera
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(InkText.copy(alpha = 0.45f))
            )
        }

        // Górny przycisk powrotu
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 16.dp)
                .size(44.dp)
                .clip(CircleShape)
                .clickable(onClick = onBackClick),
            shape = CircleShape,
            color = CardWhite
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Wróć",
                    tint = InkText
                )
            }
        }

        // Środkowa ramka skanowania QR + podpowiedź
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .border(
                        border = BorderStroke(2.dp, Terracotta),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(14.dp)
                    .border(
                        border = BorderStroke(1.dp, CardWhite.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!hasCameraPermission) {
                    Icon(
                        imageVector = Icons.Outlined.QrCodeScanner,
                        contentDescription = null,
                        tint = CardWhite.copy(alpha = 0.7f),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Text(
                text = if (hasCameraPermission) {
                    "Nakieruj aparat na kod QR\npunktu TopSpot"
                } else {
                    "Brak dostępu do aparatu.\nNadaj uprawnienie, aby zeskanować kod QR."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = if (hasCameraPermission) CardWhite else ErrorRed,
                textAlign = TextAlign.Center
            )
        }

        // Dolny przycisk Anuluj skanowanie
        Button(
            onClick = onBackClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .height(48.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = CardWhite,
                contentColor = InkText
            )
        ) {
            Text(
                text = "Anuluj skanowanie",
                style = MaterialTheme.typography.labelLarge,
                color = InkText,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}
