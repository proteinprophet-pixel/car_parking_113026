package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ParkingDatabase
import com.example.data.local.ParkingSpotEntity
import com.example.data.repository.ParkingRepository
import com.example.location.LocationFetchResult
import com.example.location.LocationHelper
import com.example.navigation.MapAppOption
import com.example.navigation.MapNavigationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PendingGpsFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?
)

data class ParkingUiState(
    val activeSpot: ParkingSpotEntity? = null,
    val historySpots: List<ParkingSpotEntity> = emptyList(),
    val currentTimeMillis: Long = System.currentTimeMillis(),
    val isSaveDialogVisible: Boolean = false,
    val isFetchingGps: Boolean = false,
    val pendingGpsFix: PendingGpsFix? = null,
    val gpsErrorMessage: String? = null,
    val stagedPhotoPath: String? = null,
    val isEditMemoDialogVisible: Boolean = false,
    val isPhotoViewerVisible: Boolean = false,
    val isMapChooserVisible: Boolean = false,
    val isHistorySheetVisible: Boolean = false,
    val isClearConfirmVisible: Boolean = false,
    val installedMapOptions: List<MapAppOption> = emptyList(),
    val snackbarMessage: String? = null
)

class ParkingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ParkingRepository by lazy {
        val dao = ParkingDatabase.getInstance(application).parkingDao()
        ParkingRepository(application, dao)
    }

    private val _dialogState = MutableStateFlow(DialogAndTransientState())
    private val _tickerMillis = MutableStateFlow(System.currentTimeMillis())

    private var pendingCameraFilePath: String? = null

    init {
        viewModelScope.launch {
            while (isActive) {
                _tickerMillis.value = System.currentTimeMillis()
                delay(15_000L)
            }
        }
    }

    val uiState: StateFlow<ParkingUiState> = combine(
        repository.activeSpot,
        repository.historySpots,
        _dialogState,
        _tickerMillis
    ) { active, history, transient, now ->
        ParkingUiState(
            activeSpot = active,
            historySpots = history,
            currentTimeMillis = now,
            isSaveDialogVisible = transient.isSaveDialogVisible,
            isFetchingGps = transient.isFetchingGps,
            pendingGpsFix = transient.pendingGpsFix,
            gpsErrorMessage = transient.gpsErrorMessage,
            stagedPhotoPath = transient.stagedPhotoPath,
            isEditMemoDialogVisible = transient.isEditMemoDialogVisible,
            isPhotoViewerVisible = transient.isPhotoViewerVisible,
            isMapChooserVisible = transient.isMapChooserVisible,
            isHistorySheetVisible = transient.isHistorySheetVisible,
            isClearConfirmVisible = transient.isClearConfirmVisible,
            installedMapOptions = transient.installedMapOptions,
            snackbarMessage = transient.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ParkingUiState()
    )

    fun startSaveParkingFlow() {
        _dialogState.value = _dialogState.value.copy(
            isSaveDialogVisible = true,
            isFetchingGps = true,
            pendingGpsFix = null,
            gpsErrorMessage = null
        )
        fetchGpsForSaveDialog()
    }

    fun retryFetchGps() {
        _dialogState.value = _dialogState.value.copy(
            isFetchingGps = true,
            gpsErrorMessage = null
        )
        fetchGpsForSaveDialog()
    }

    private fun fetchGpsForSaveDialog() {
        viewModelScope.launch {
            when (val result = LocationHelper.fetchCurrentLocation(getApplication())) {
                is LocationFetchResult.Success -> {
                    _dialogState.value = _dialogState.value.copy(
                        isFetchingGps = false,
                        pendingGpsFix = PendingGpsFix(
                            latitude = result.latitude,
                            longitude = result.longitude,
                            accuracyMeters = result.accuracyMeters
                        ),
                        gpsErrorMessage = null
                    )
                }
                is LocationFetchResult.Failure -> {
                    _dialogState.value = _dialogState.value.copy(
                        isFetchingGps = false,
                        gpsErrorMessage = result.reason
                    )
                }
            }
        }
    }

    fun dismissSaveDialog() {
        _dialogState.value = _dialogState.value.copy(
            isSaveDialogVisible = false,
            isFetchingGps = false,
            gpsErrorMessage = null
        )
    }

    fun confirmSaveParking(memo: String) {
        val gps = _dialogState.value.pendingGpsFix ?: return
        val stagedPhoto = _dialogState.value.stagedPhotoPath
        viewModelScope.launch {
            repository.saveNewParkingSpot(
                latitude = gps.latitude,
                longitude = gps.longitude,
                accuracyMeters = gps.accuracyMeters,
                memo = memo,
                photoPath = stagedPhoto
            )
            _dialogState.value = _dialogState.value.copy(
                isSaveDialogVisible = false,
                pendingGpsFix = null,
                stagedPhotoPath = null,
                snackbarMessage = "현재 주차 위치가 저장되었습니다."
            )
        }
    }

    fun openEditMemoDialog() {
        _dialogState.value = _dialogState.value.copy(isEditMemoDialogVisible = true)
    }

    fun dismissEditMemoDialog() {
        _dialogState.value = _dialogState.value.copy(isEditMemoDialogVisible = false)
    }

    fun saveUpdatedMemo(memo: String) {
        val active = uiState.value.activeSpot ?: return
        viewModelScope.launch {
            repository.updateMemo(active.id, memo)
            _dialogState.value = _dialogState.value.copy(
                isEditMemoDialogVisible = false,
                snackbarMessage = "층수/구역 메모가 수정되었습니다."
            )
        }
    }

    fun prepareCameraOutputUri(): Uri {
        val capture = repository.createPhotoCaptureTarget()
        pendingCameraFilePath = capture.file.absolutePath
        return capture.contentUri
    }

    fun onCameraResult(success: Boolean) {
        val path = pendingCameraFilePath
        pendingCameraFilePath = null
        if (!success || path == null) {
            if (path != null) {
                viewModelScope.launch { repository.deleteFileQuietly(path) }
            }
            return
        }

        val active = uiState.value.activeSpot
        if (active != null) {
            viewModelScope.launch {
                repository.updatePhoto(active.id, path)
                _dialogState.value = _dialogState.value.copy(
                    snackbarMessage = "주차 기둥 사진이 저장되었습니다."
                )
            }
        } else {
            // User took a pillar photo before saving GPS; stage it and prompt GPS save
            val oldStaged = _dialogState.value.stagedPhotoPath
            if (oldStaged != null && oldStaged != path) {
                viewModelScope.launch { repository.deleteFileQuietly(oldStaged) }
            }
            _dialogState.value = _dialogState.value.copy(
                stagedPhotoPath = path,
                snackbarMessage = "기둥 사진이 촬영되었습니다. 주차 위치도 함께 저장해 주세요."
            )
        }
    }

    fun removeStagedPhoto() {
        val staged = _dialogState.value.stagedPhotoPath ?: return
        viewModelScope.launch {
            repository.deleteFileQuietly(staged)
            _dialogState.value = _dialogState.value.copy(stagedPhotoPath = null)
        }
    }

    fun removeActivePhoto() {
        val active = uiState.value.activeSpot ?: return
        viewModelScope.launch {
            repository.removePhoto(active.id)
            _dialogState.value = _dialogState.value.copy(
                isPhotoViewerVisible = false,
                snackbarMessage = "기둥 사진이 삭제되었습니다."
            )
        }
    }

    fun openPhotoViewer() {
        _dialogState.value = _dialogState.value.copy(isPhotoViewerVisible = true)
    }

    fun closePhotoViewer() {
        _dialogState.value = _dialogState.value.copy(isPhotoViewerVisible = false)
    }

    fun onNavigateToCarClicked() {
        val active = uiState.value.activeSpot ?: return
        val context = getApplication<Application>()
        val installed = MapNavigationHelper.getInstalledPreferredMaps(context)
        if (installed.size >= 2) {
            _dialogState.value = _dialogState.value.copy(
                isMapChooserVisible = true,
                installedMapOptions = installed + MapAppOption.SYSTEM_CHOOSER
            )
        } else {
            val launched = MapNavigationHelper.launchWalkingDirections(
                context = context,
                latitude = active.latitude,
                longitude = active.longitude,
                label = active.memo.ifBlank { "내 차 주차 위치" },
                preferredOption = installed.firstOrNull()
            )
            if (!launched) {
                showMessage("지도 앱을 실행할 수 없습니다.")
            }
        }
    }

    fun launchSpecificMap(option: MapAppOption) {
        val active = uiState.value.activeSpot ?: return
        _dialogState.value = _dialogState.value.copy(isMapChooserVisible = false)
        val launched = MapNavigationHelper.launchWalkingDirections(
            context = getApplication(),
            latitude = active.latitude,
            longitude = active.longitude,
            label = active.memo.ifBlank { "내 차 주차 위치" },
            preferredOption = option
        )
        if (!launched) {
            showMessage("선택한 지도 앱을 열 수 없습니다.")
        }
    }

    fun dismissMapChooser() {
        _dialogState.value = _dialogState.value.copy(isMapChooserVisible = false)
    }

    fun requestClearParking() {
        _dialogState.value = _dialogState.value.copy(isClearConfirmVisible = true)
    }

    fun dismissClearParking() {
        _dialogState.value = _dialogState.value.copy(isClearConfirmVisible = false)
    }

    fun confirmClearParking() {
        viewModelScope.launch {
            repository.finishParkingSession()
            _dialogState.value = _dialogState.value.copy(
                isClearConfirmVisible = false,
                snackbarMessage = "출차 처리되어 최근 기록으로 이동했습니다."
            )
        }
    }

    fun openHistorySheet() {
        _dialogState.value = _dialogState.value.copy(isHistorySheetVisible = true)
    }

    fun closeHistorySheet() {
        _dialogState.value = _dialogState.value.copy(isHistorySheetVisible = false)
    }

    fun deleteHistorySpot(spot: ParkingSpotEntity) {
        viewModelScope.launch {
            repository.deleteHistorySpot(spot)
        }
    }

    fun navigateToHistorySpot(spot: ParkingSpotEntity) {
        _dialogState.value = _dialogState.value.copy(isHistorySheetVisible = false)
        val launched = MapNavigationHelper.launchWalkingDirections(
            context = getApplication(),
            latitude = spot.latitude,
            longitude = spot.longitude,
            label = spot.memo.ifBlank { "이전 주차 위치" },
            preferredOption = null
        )
        if (!launched) {
            showMessage("지도 앱을 실행할 수 없습니다.")
        }
    }

    fun showMessage(message: String) {
        _dialogState.value = _dialogState.value.copy(snackbarMessage = message)
    }

    fun consumeSnackbarMessage() {
        _dialogState.value = _dialogState.value.copy(snackbarMessage = null)
    }
}

private data class DialogAndTransientState(
    val isSaveDialogVisible: Boolean = false,
    val isFetchingGps: Boolean = false,
    val pendingGpsFix: PendingGpsFix? = null,
    val gpsErrorMessage: String? = null,
    val stagedPhotoPath: String? = null,
    val isEditMemoDialogVisible: Boolean = false,
    val isPhotoViewerVisible: Boolean = false,
    val isMapChooserVisible: Boolean = false,
    val isHistorySheetVisible: Boolean = false,
    val isClearConfirmVisible: Boolean = false,
    val installedMapOptions: List<MapAppOption> = emptyList(),
    val snackbarMessage: String? = null
)
