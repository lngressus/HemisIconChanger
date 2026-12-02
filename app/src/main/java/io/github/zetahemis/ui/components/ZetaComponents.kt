package io.github.zetahemis.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.zetahemis.ui.theme.ZetaAmber
import io.github.zetahemis.ui.theme.ZetaCyan
import io.github.zetahemis.ui.theme.ZetaEmerald
import io.github.zetahemis.ui.theme.ZetaIndigo
import io.github.zetahemis.ui.theme.ZetaRose
import io.github.zetahemis.util.RootStorageManager
import io.github.zetahemis.util.TargetAppInfo

@Composable
fun StatusBannerCard(
    moduleActive: Boolean,
    rootGranted: Boolean,
    targetInfo: TargetAppInfo
) {
    val accent = when {
        moduleActive && rootGranted && targetInfo.installed -> ZetaEmerald
        moduleActive || rootGranted -> ZetaAmber
        else -> ZetaRose
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (moduleActive) Icons.Rounded.VerifiedUser else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (moduleActive) "Модуль активен в LSPosed" else "Модуль не активирован",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (moduleActive) {
                            "Хуки готовы для com.tmetjem.hemis"
                        } else {
                            "Включите ZetaHemis в менеджере LSPosed"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(
                    modifier = Modifier.weight(1f),
                    label = if (rootGranted) "Root: OK" else "Нет Root",
                    ok = rootGranted
                )
                StatusPill(
                    modifier = Modifier.weight(1f),
                    label = if (targetInfo.installed) "HEMIS v${targetInfo.versionName}" else "HEMIS не найден",
                    ok = targetInfo.installed
                )
            }
        }
    }
}

@Composable
private fun StatusPill(
    modifier: Modifier = Modifier,
    label: String,
    ok: Boolean
) {
    val pillColor = if (ok) ZetaEmerald else ZetaRose
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = pillColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, pillColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                contentDescription = null,
                tint = pillColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ZetaHemisPreviewCard(
    avatarBitmap: Bitmap?,
    circleCrop: Boolean,
    revision: Long,
    onToggleShape: (Boolean) -> Unit
) {
    val cardGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0F172A),
            Color(0xFF1E1B4B),
            Color(0xFF0C4A6E)
        ),
        start = Offset.Zero,
        end = Offset(900f, 500f)
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(listOf(ZetaCyan, ZetaIndigo))
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardGradient)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HEMIS STUDENT ID",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZetaCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = "REV #$revision",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val avatarShape = if (circleCrop) CircleShape else RoundedCornerShape(20.dp)
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(avatarShape)
                            .background(Color(0xFF1E293B))
                            .border(2.dp, ZetaCyan, avatarShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap.asImageBitmap(),
                                contentDescription = "Выбранный аватар",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = ZetaCyan.copy(alpha = 0.7f),
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Локальная подмена фото",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (avatarBitmap != null) {
                                "512×512 PNG • Готово к внедрению"
                            } else {
                                "Выберите фото из галереи ниже"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !circleCrop,
                        onClick = { onToggleShape(false) },
                        label = { Text("Квадрат / Авто") }
                    )
                    FilterChip(
                        selected = circleCrop,
                        onClick = { onToggleShape(true) },
                        label = { Text("Круглая маска") }
                    )
                }
            }
        }
    }
}

@Composable
fun AvatarCropperDialog(
    sourceBitmap: Bitmap,
    circleGuide: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Кадрирование аватара",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Перетаскивайте и масштабируйте фото двумя пальцами или ползунком.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF090D16))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 4f)
                                val maxOffset = (scale - 1f) * 0.5f + 0.35f
                                offsetX = (offsetX + pan.x / size.width).coerceIn(-maxOffset, maxOffset)
                                offsetY = (offsetY + pan.y / size.height).coerceIn(-maxOffset, maxOffset)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX * size.width
                                translationY = offsetY * size.height
                            }
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 3.dp.toPx())
                        if (circleGuide) {
                            drawCircle(
                                color = ZetaCyan,
                                radius = size.minDimension / 2f - 4.dp.toPx(),
                                style = stroke
                            )
                        } else {
                            drawRect(
                                color = ZetaCyan,
                                style = stroke
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Масштаб",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = 1f..4f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cropped = RootStorageManager.renderCroppedSquare(
                        source = sourceBitmap,
                        scale = scale,
                        offsetXFraction = offsetX,
                        offsetYFraction = offsetY,
                        outputSize = 512
                    )
                    onConfirm(cropped)
                }
            ) {
                Text("Готово")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
