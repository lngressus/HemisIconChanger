package io.github.zetahemis.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.zetahemis.ui.components.AvatarCropperDialog
import io.github.zetahemis.ui.components.StatusBannerCard
import io.github.zetahemis.ui.components.ZetaHemisPreviewCard
import io.github.zetahemis.util.HookMode
import io.github.zetahemis.util.HookStatus
import io.github.zetahemis.util.RootStorageManager
import io.github.zetahemis.util.TargetAppInfo
import io.github.zetahemis.util.ZetaConfig
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val moduleActive = remember { HookStatus.isModuleActive() }
    var rootGranted by remember { mutableStateOf(false) }
    var targetInfo by remember { mutableStateOf(TargetAppInfo(false, "")) }
    var config by remember { mutableStateOf(RootStorageManager.loadLocalConfig(context)) }
    var activeBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSyncing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        rootGranted = RootStorageManager.checkRootAccess()
        targetInfo = RootStorageManager.getTargetAppInfo(context)
        activeBitmap = RootStorageManager.loadLocalPreview(context)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = RootStorageManager.decodeUriSafely(context, uri)
                if (decoded != null) {
                    pendingCropBitmap = decoded
                } else {
                    snackbarHostState.showSnackbar("Не удалось декодировать изображение")
                }
            }
        }
    }

    fun applyAndSync(newBitmap: Bitmap?, newConfig: ZetaConfig, toastMsg: String) {
        scope.launch {
            isSyncing = true
            val res = RootStorageManager.syncToSharedStorage(context, newBitmap, newConfig)
            res.onSuccess { saved ->
                config = saved
                if (newBitmap != null) activeBitmap = newBitmap
                snackbarHostState.showSnackbar(toastMsg)
            }.onFailure { err ->
                snackbarHostState.showSnackbar(err.message ?: "Ошибка синхронизации")
            }
            isSyncing = false
        }
    }

    pendingCropBitmap?.let { raw ->
        AvatarCropperDialog(
            sourceBitmap = raw,
            circleGuide = config.circleCrop,
            onDismiss = { pendingCropBitmap = null },
            onConfirm = { cropped ->
                pendingCropBitmap = null
                applyAndSync(cropped, config, "Аватар сохранён и синхронизирован через Root")
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "ZetaHemis",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "LSPosed Avatar Customizer • v1.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                StatusBannerCard(
                    moduleActive = moduleActive,
                    rootGranted = rootGranted,
                    targetInfo = targetInfo
                )
            }

            item {
                ZetaHemisPreviewCard(
                    avatarBitmap = activeBitmap,
                    circleCrop = config.circleCrop,
                    revision = config.revision,
                    onToggleShape = { circle ->
                        val updated = config.copy(circleCrop = circle)
                        applyAndSync(activeBitmap, updated, "Форма маски обновлена")
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Выбрать фото")
                    }

                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                RootStorageManager.forceRestartHemis(context)
                                    .onSuccess {
                                        snackbarHostState.showSnackbar("HEMIS перезапущен")
                                    }
                                    .onFailure {
                                        snackbarHostState.showSnackbar("Не удалось перезапустить HEMIS")
                                    }
                            }
                        },
                        modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.RocketLaunch, contentDescription = "Перезапустить HEMIS")
                        Spacer(Modifier.width(6.dp))
                        Text("Перезапуск")
                    }
                }
            }

            if (activeBitmap != null) {
                item {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                RootStorageManager.clearCustomAvatar(context)
                                activeBitmap = null
                                snackbarHostState.showSnackbar("Пользовательский аватар удалён")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Сбросить на оригинальный аватар HEMIS")
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Режим перехвата и параметры",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Подмена включена", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Мгновенно отключает замену без удаления фото",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.enabled,
                                onCheckedChange = {
                                    applyAndSync(
                                        activeBitmap,
                                        config.copy(enabled = it),
                                        if (it) "Подмена включена" else "Подмена приостановлена"
                                    )
                                }
                            )
                        }

                        HookMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = config.hookMode == mode,
                                        onClick = {
                                            applyAndSync(
                                                activeBitmap,
                                                config.copy(hookMode = mode),
                                                "Режим: ${mode.title}"
                                            )
                                        },
                                        role = Role.RadioButton
                                    )
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = config.hookMode == mode,
                                    onClick = null
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        mode.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Подробные логи LSPosed", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Записывать URL и ID элементов в XposedBridge.log",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.debugLog,
                                onCheckedChange = {
                                    applyAndSync(
                                        activeBitmap,
                                        config.copy(debugLog = it),
                                        if (it) "Отладка в логах LSPosed включена" else "Отладка отключена"
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Памятка по настройке (как в ZetaCard)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "1. Активируйте ZetaHemis в LSPosed Manager.
" +
                                "2. В области действия (Scope) отметьте только com.tmetjem.hemis.
" +
                                "3. В Magisk / KernelSU / APatch отключите Umount modules / DenyList для HEMIS.
" +
                                "4. Выберите фото выше и нажмите «Перезапуск».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
