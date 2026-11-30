package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.PendingGpsFix
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.GpsEmerald
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeepBackground
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.OnSafetyYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SafetyYellow
import java.io.File
import java.util.Locale

private val FloorQuickChips = listOf("지하 1층", "지하 2층", "지하 3층", "지상 1층", "옥상")
private val ZoneQuickChips = listOf("A구역", "B구역", "C구역", "D구역", "엘리베이터 앞")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaveParkingDialog(
    isFetchingGps: Boolean,
    pendingGpsFix: PendingGpsFix?,
    gpsErrorMessage: String?,
    stagedPhotoPath: String?,
    initialMemo: String,
    isEditOnly: Boolean,
    onRetryGps: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmSave: (String) -> Unit
) {
    var memoText by rememberSaveable(initialMemo) { mutableStateOf(initialMemo) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = NavySurface,
            border = BorderStroke(2.dp, SafetyYellow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEditOnly) {
                            stringResource(R.string.action_edit_memo)
                        } else {
                            stringResource(R.string.memo_dialog_title)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_save_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = PureWhite
                        )
                    }
                }

                if (!isEditOnly) {
                    Spacer(modifier = Modifier.height(12.dp))
                    GpsFixStatusBanner(
                        isFetchingGps = isFetchingGps,
                        pendingGpsFix = pendingGpsFix,
                        gpsErrorMessage = gpsErrorMessage,
                        onRetryGps = onRetryGps
                    )
                }

                if (!stagedPhotoPath.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NavySurfaceElevated)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = File(stagedPhotoPath),
                            contentDescription = stringResource(R.string.cd_pillar_photo),
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "촬영된 기둥 사진 첨부됨",
                                style = MaterialTheme.typography.titleMedium,
                                color = SafetyYellow
                            )
                            Text(
                                text = "저장 시 이 사진이 함께 기록됩니다.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.label_floor_zone_memo),
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = memoText,
                    onValueChange = { memoText = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.memo_hint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = SafetyYellow,
                        unfocusedBorderColor = NavyBorder,
                        focusedContainerColor = NavyDeepBackground,
                        unfocusedContainerColor = NavyDeepBackground,
                        cursorColor = SafetyYellow
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memo_text_field")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.memo_quick_chips_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (FloorQuickChips + ZoneQuickChips).forEach { chipLabel ->
                        Surface(
                            onClick = {
                                memoText = if (memoText.isBlank()) {
                                    chipLabel
                                } else if (memoText.contains(chipLabel)) {
                                    memoText
                                } else {
                                    "${memoText.trim()} $chipLabel"
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (memoText.contains(chipLabel)) SafetyYellow else NavySurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (memoText.contains(chipLabel)) SafetyYellow else NavyBorder
                            ),
                            modifier = Modifier.testTag("quick_chip_$chipLabel")
                        ) {
                            Text(
                                text = chipLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (memoText.contains(chipLabel)) OnSafetyYellow else PureWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.5.dp, PureWhite),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("cancel_save_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite
                        )
                    }

                    val canSave = isEditOnly || pendingGpsFix != null
                    Button(
                        onClick = { onConfirmSave(memoText) },
                        enabled = canSave,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafetyYellow,
                            contentColor = OnSafetyYellow,
                            disabledContainerColor = NavySurfaceElevated,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(56.dp)
                            .testTag("confirm_save_parking_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_confirm_save),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GpsFixStatusBanner(
    isFetchingGps: Boolean,
    pendingGpsFix: PendingGpsFix?,
    gpsErrorMessage: String?,
    onRetryGps: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NavyDeepBackground,
        border = BorderStroke(
            width = 1.5.dp,
            color = when {
                pendingGpsFix != null -> GpsEmerald
                gpsErrorMessage != null -> AlertCoral
                else -> SafetyYellow
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                isFetchingGps -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = SafetyYellow,
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.status_fetching_gps),
                            style = MaterialTheme.typography.titleMedium,
                            color = SafetyYellow
                        )
                        Text(
                            text = "위도와 경도를 정밀 측정하고 있습니다.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                pendingGpsFix != null -> {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(GpsEmerald.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = stringResource(R.string.cd_gps_icon),
                            tint = GpsEmerald
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GPS 좌표 확보 완료",
                            style = MaterialTheme.typography.titleMedium,
                            color = GpsEmerald
                        )
                        val coords = String.format(
                            Locale.US,
                            "%.5f, %.5f",
                            pendingGpsFix.latitude,
                            pendingGpsFix.longitude
                        )
                        val accText = pendingGpsFix.accuracyMeters?.let { " (오차 ±${it.toInt()}m)" } ?: ""
                        Text(
                            text = "$coords$accText",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )
                    }
                    IconButton(
                        onClick = onRetryGps,
                        modifier = Modifier.testTag("refresh_gps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GpsFixed,
                            contentDescription = "GPS 재측정",
                            tint = SafetyYellow
                        )
                    }
                }
                else -> {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = AlertCoral,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = gpsErrorMessage ?: stringResource(R.string.error_location_unavailable),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onRetryGps,
                        border = BorderStroke(1.dp, SafetyYellow),
                        modifier = Modifier.testTag("retry_gps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = SafetyYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("재시도", color = SafetyYellow)
                    }
                }
            }
        }
    }
}
