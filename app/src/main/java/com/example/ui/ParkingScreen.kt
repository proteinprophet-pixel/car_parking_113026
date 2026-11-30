package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ParkingSpotEntity
import com.example.location.LocationHelper
import com.example.ui.components.HistorySheet
import com.example.ui.components.MapChooserDialog
import com.example.ui.components.PhotoViewerOverlay
import com.example.ui.components.SaveParkingDialog
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.GpsEmerald
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MutedSky
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeepBackground
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.OnSafetyYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SafetyYellow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ParkingScreen(
    viewModel: ParkingViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbarMessage()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fineGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            viewModel.startSaveParkingFlow()
        } else {
            viewModel.showMessage(context.getString(R.string.error_location_permission_denied))
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.onCameraResult(success)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = viewModel.prepareCameraOutputUri()
            takePictureLauncher.launch(uri)
        } else {
            viewModel.showMessage(context.getString(R.string.error_camera_permission_denied))
        }
    }

    val onSaveParkingClick: () -> Unit = {
        if (LocationHelper.hasLocationPermission(context)) {
            viewModel.startSaveParkingFlow()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val onTakePhotoClick: () -> Unit = {
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPermission) {
            val uri = viewModel.prepareCameraOutputUri()
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0C1D3A), NavyDeepBackground)
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = SafetyYellow,
                        contentColor = OnSafetyYellow,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWideLayout = maxWidth >= 720.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TopStatusHeader(
                        isParked = uiState.activeSpot != null,
                        historyCount = uiState.historySpots.size,
                        onOpenHistory = viewModel::openHistorySheet,
                        modifier = Modifier.widthIn(max = if (isWideLayout) 960.dp else 600.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    val activeSpot = uiState.activeSpot
                    if (activeSpot == null) {
                        EmptyParkingContent(
                            stagedPhotoPath = uiState.stagedPhotoPath,
                            onSaveParkingClick = onSaveParkingClick,
                            onTakePhotoClick = onTakePhotoClick,
                            onRemoveStagedPhoto = viewModel::removeStagedPhoto,
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    } else if (isWideLayout) {
                        Row(
                            modifier = Modifier.widthIn(max = 960.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                ParkedStatusHeroCard(
                                    spot = activeSpot,
                                    nowMillis = uiState.currentTimeMillis,
                                    onEditMemo = viewModel::openEditMemoDialog,
                                    onCopyCoords = {
                                        copyCoordsToClipboard(context, activeSpot)
                                        viewModel.showMessage("GPS 좌표가 복사되었습니다.")
                                    }
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                ParkedPrimaryActionButtons(
                                    hasPhoto = !activeSpot.photoPath.isNullOrBlank(),
                                    onNavigateClick = viewModel::onNavigateToCarClicked,
                                    onTakePhotoClick = onTakePhotoClick,
                                    onReSaveParkingClick = onSaveParkingClick,
                                    onClearParkingClick = viewModel::requestClearParking
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                PillarPhotoSectionCard(
                                    photoPath = activeSpot.photoPath,
                                    onTakePhotoClick = onTakePhotoClick,
                                    onOpenViewer = viewModel::openPhotoViewer
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.widthIn(max = 600.dp)
                        ) {
                            ParkedStatusHeroCard(
                                spot = activeSpot,
                                nowMillis = uiState.currentTimeMillis,
                                onEditMemo = viewModel::openEditMemoDialog,
                                onCopyCoords = {
                                    copyCoordsToClipboard(context, activeSpot)
                                    viewModel.showMessage("GPS 좌표가 복사되었습니다.")
                                }
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            ParkedPrimaryActionButtons(
                                hasPhoto = !activeSpot.photoPath.isNullOrBlank(),
                                onNavigateClick = viewModel::onNavigateToCarClicked,
                                onTakePhotoClick = onTakePhotoClick,
                                onReSaveParkingClick = onSaveParkingClick,
                                onClearParkingClick = viewModel::requestClearParking
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            PillarPhotoSectionCard(
                                photoPath = activeSpot.photoPath,
                                onTakePhotoClick = onTakePhotoClick,
                                onOpenViewer = viewModel::openPhotoViewer
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.isPhotoViewerVisible && !uiState.activeSpot?.photoPath.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val photoPath = uiState.activeSpot?.photoPath
            if (!photoPath.isNullOrBlank()) {
                PhotoViewerOverlay(
                    photoPath = photoPath,
                    memo = uiState.activeSpot?.memo.orEmpty(),
                    onRetakePhoto = onTakePhotoClick,
                    onDeletePhoto = viewModel::removeActivePhoto,
                    onDismiss = viewModel::closePhotoViewer
                )
            }
        }
    }

    if (uiState.isSaveDialogVisible) {
        SaveParkingDialog(
            isFetchingGps = uiState.isFetchingGps,
            pendingGpsFix = uiState.pendingGpsFix,
            gpsErrorMessage = uiState.gpsErrorMessage,
            stagedPhotoPath = uiState.stagedPhotoPath,
            initialMemo = "",
            isEditOnly = false,
            onRetryGps = viewModel::retryFetchGps,
            onDismiss = viewModel::dismissSaveDialog,
            onConfirmSave = viewModel::confirmSaveParking
        )
    }

    if (uiState.isEditMemoDialogVisible && uiState.activeSpot != null) {
        SaveParkingDialog(
            isFetchingGps = false,
            pendingGpsFix = null,
            gpsErrorMessage = null,
            stagedPhotoPath = null,
            initialMemo = uiState.activeSpot?.memo.orEmpty(),
            isEditOnly = true,
            onRetryGps = {},
            onDismiss = viewModel::dismissEditMemoDialog,
            onConfirmSave = viewModel::saveUpdatedMemo
        )
    }

    if (uiState.isMapChooserVisible) {
        MapChooserDialog(
            options = uiState.installedMapOptions,
            onSelectMap = viewModel::launchSpecificMap,
            onDismiss = viewModel::dismissMapChooser
        )
    }

    if (uiState.isHistorySheetVisible) {
        HistorySheet(
            historySpots = uiState.historySpots,
            onNavigateSpot = viewModel::navigateToHistorySpot,
            onDeleteSpot = viewModel::deleteHistorySpot,
            onDismiss = viewModel::closeHistorySheet
        )
    }

    if (uiState.isClearConfirmVisible) {
        AlertDialog(
            onDismissRequest = viewModel::dismissClearParking,
            containerColor = NavySurface,
            titleContentColor = PureWhite,
            textContentColor = IceWhite,
            title = {
                Text(
                    text = "출차를 완료할까요?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "현재 주차 위치는 최근 주차 기록으로 이동하며, 홈 화면에서 새 주차 위치를 저장할 수 있습니다.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmClearParking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyYellow,
                        contentColor = OnSafetyYellow
                    ),
                    modifier = Modifier.testTag("confirm_clear_parking_button")
                ) {
                    Text("출차 완료", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissClearParking,
                    modifier = Modifier.testTag("cancel_clear_parking_button")
                ) {
                    Text("취소", color = PureWhite)
                }
            }
        )
    }
}

@Composable
private fun TopStatusHeader(
    isParked: Boolean,
    historyCount: Int,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SafetyYellow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsCar,
                        contentDescription = null,
                        tint = OnSafetyYellow,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isParked) GpsEmerald.copy(alpha = 0.16f) else NavySurfaceElevated,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isParked) GpsEmerald else NavyBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isParked) GpsEmerald else SafetyYellow)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isParked) {
                            stringResource(R.string.status_parked_badge)
                        } else {
                            stringResource(R.string.status_empty_badge)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isParked) GpsEmerald else PureWhite
                    )
                }
            }
        }

        Surface(
            onClick = onOpenHistory,
            shape = RoundedCornerShape(14.dp),
            color = NavySurfaceElevated,
            border = BorderStroke(1.5.dp, PureWhite.copy(alpha = 0.7f)),
            modifier = Modifier
                .height(48.dp)
                .testTag("open_history_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = stringResource(R.string.cd_history_icon),
                    tint = SafetyYellow,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (historyCount > 0) "기록 $historyCount" else "기록",
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite
                )
            }
        }
    }
}

@Composable
private fun EmptyParkingContent(
    stagedPhotoPath: String?,
    onSaveParkingClick: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onRemoveStagedPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NavySurface,
            border = BorderStroke(1.5.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_parking_hero),
                        contentDescription = stringResource(R.string.cd_hero_parking),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, NavySurface)
                                )
                            )
                    )
                }

                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Text(
                        text = stringResource(R.string.empty_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.empty_description),
                        style = MaterialTheme.typography.bodyLarge,
                        color = IceWhite
                    )
                }
            }
        }

        if (!stagedPhotoPath.isNullOrBlank() && File(stagedPhotoPath).exists()) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavySurfaceElevated,
                border = BorderStroke(1.5.dp, SafetyYellow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = File(stagedPhotoPath),
                        contentDescription = stringResource(R.string.cd_pillar_photo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "기둥 사진 촬영됨",
                            style = MaterialTheme.typography.titleMedium,
                            color = SafetyYellow
                        )
                        Text(
                            text = "아래 '현재 주차 위치 저장'을 누르면 사진과 함께 저장됩니다.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite
                        )
                    }
                    IconButton(
                        onClick = onRemoveStagedPhoto,
                        modifier = Modifier.testTag("remove_staged_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete_photo),
                            tint = AlertCoral
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onSaveParkingClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = SafetyYellow,
                contentColor = OnSafetyYellow
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .testTag("save_parking_location_button")
        ) {
            Icon(
                imageVector = Icons.Filled.AddLocationAlt,
                contentDescription = stringResource(R.string.cd_gps_icon),
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.action_save_parking),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedButton(
            onClick = onTakePhotoClick,
            border = BorderStroke(2.dp, PureWhite),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = NavySurfaceElevated,
                contentColor = PureWhite
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .testTag("take_pillar_photo_button")
        ) {
            Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = stringResource(R.string.cd_camera_icon),
                tint = SafetyYellow,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.action_take_pillar_photo),
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
        }
    }
}

@Composable
private fun ParkedStatusHeroCard(
    spot: ParkingSpotEntity,
    nowMillis: Long,
    onEditMemo: () -> Unit,
    onCopyCoords: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("M월 d일 (E) a h:mm", Locale.KOREAN) }
    val formattedDate = dateFormatter.format(Date(spot.parkedAtMillis))
    val elapsedText = formatElapsedParkingTime(nowMillis - spot.parkedAtMillis)
    val coordsText = String.format(Locale.US, "%.5f, %.5f", spot.latitude, spot.longitude)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = NavySurface,
        border = BorderStroke(2.dp, SafetyYellow),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("parked_status_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = GpsEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.label_floor_zone_memo),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = SafetyYellow
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = SafetyYellow.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SafetyYellow)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = SafetyYellow,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = elapsedText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = SafetyYellow
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = spot.memo.ifBlank { stringResource(R.string.label_no_memo) },
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = if (spot.memo.isNotBlank()) 28.sp else 20.sp
                    ),
                    color = if (spot.memo.isNotBlank()) PureWhite else MutedSky,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    onClick = onEditMemo,
                    shape = RoundedCornerShape(12.dp),
                    color = NavySurfaceElevated,
                    border = BorderStroke(1.5.dp, PureWhite),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("edit_memo_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = stringResource(R.string.cd_edit_icon),
                            tint = SafetyYellow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "수정",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyDeepBackground,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_saved_time),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSky
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = stringResource(R.string.cd_gps_icon),
                                    tint = SafetyYellow,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.label_gps_coords),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSky
                                )
                                spot.accuracyMeters?.let { acc ->
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "±${acc.toInt()}m",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GpsEmerald
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = coordsText,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 16.sp),
                                color = SafetyYellow
                            )
                        }

                        IconButton(
                            onClick = onCopyCoords,
                            modifier = Modifier.testTag("copy_coords_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "좌표 복사",
                                tint = PureWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParkedPrimaryActionButtons(
    hasPhoto: Boolean,
    onNavigateClick: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onReSaveParkingClick: () -> Unit,
    onClearParkingClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onNavigateClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = SafetyYellow,
                contentColor = OnSafetyYellow
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .testTag("navigate_to_car_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                contentDescription = stringResource(R.string.cd_navigation_icon),
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.action_navigate_to_car),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onTakePhotoClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = PureWhite,
                contentColor = NavyDeepBackground
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .testTag("take_pillar_photo_button")
        ) {
            Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = stringResource(R.string.cd_camera_icon),
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (hasPhoto) {
                    stringResource(R.string.action_retake_pillar_photo)
                } else {
                    stringResource(R.string.action_take_pillar_photo)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onReSaveParkingClick,
                border = BorderStroke(1.5.dp, PureWhite.copy(alpha = 0.85f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NavySurfaceElevated,
                    contentColor = PureWhite
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("resave_parking_location_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddLocationAlt,
                    contentDescription = null,
                    tint = SafetyYellow,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "새 위치 저장",
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite
                )
            }

            OutlinedButton(
                onClick = onClearParkingClick,
                border = BorderStroke(1.5.dp, AlertCoral),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NavySurface,
                    contentColor = AlertCoral
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("clear_parking_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = null,
                    tint = AlertCoral,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "출차 완료",
                    style = MaterialTheme.typography.labelLarge,
                    color = AlertCoral
                )
            }
        }
    }
}

@Composable
private fun PillarPhotoSectionCard(
    photoPath: String?,
    onTakePhotoClick: () -> Unit,
    onOpenViewer: () -> Unit
) {
    val photoFile = remember(photoPath) {
        photoPath?.let { File(it) }?.takeIf { it.exists() }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = NavySurface,
        border = BorderStroke(1.5.dp, if (photoFile != null) PureWhite.copy(alpha = 0.85f) else NavyBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = SafetyYellow,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.label_pillar_photo),
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                }

                if (photoFile != null) {
                    Text(
                        text = "눌러서 확대",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = SafetyYellow
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (photoFile != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenViewer)
                        .testTag("pillar_photo_card")
                ) {
                    AsyncImage(
                        model = photoFile,
                        contentDescription = stringResource(R.string.cd_pillar_photo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = CircleShape,
                        color = NavyDeepBackground.copy(alpha = 0.85f),
                        border = BorderStroke(1.5.dp, SafetyYellow),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomIn,
                                contentDescription = null,
                                tint = SafetyYellow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "크게 보기",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                        }
                    }
                }
            } else {
                Surface(
                    onClick = onTakePhotoClick,
                    shape = RoundedCornerShape(18.dp),
                    color = NavyDeepBackground,
                    border = BorderStroke(1.5.dp, NavyBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("empty_photo_placeholder_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = null,
                            tint = SafetyYellow,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "기둥 사진이 아직 없습니다",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.label_no_photo),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSky
                        )
                    }
                }
            }
        }
    }
}

private fun formatElapsedParkingTime(elapsedMillis: Long): String {
    val totalMinutes = (elapsedMillis.coerceAtLeast(0L) / 60_000L)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        totalMinutes < 1 -> "방금 주차됨"
        hours == 0L -> "${minutes}분 경과"
        else -> "${hours}시간 ${minutes}분 경과"
    }
}

private fun copyCoordsToClipboard(context: Context, spot: ParkingSpotEntity) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return
    val coords = String.format(Locale.US, "%.6f, %.6f", spot.latitude, spot.longitude)
    clipboard.setPrimaryClip(ClipData.newPlainText("주차 위치 GPS 좌표", coords))
}
