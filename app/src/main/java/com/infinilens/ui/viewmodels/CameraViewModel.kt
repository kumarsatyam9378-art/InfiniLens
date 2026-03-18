package com.infinilens.ui.viewmodels

import android.content.Context
import android.net.Uri
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infinilens.camera.CameraController
import com.infinilens.camera.FlashMode
import com.infinilens.camera.ShootingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CameraUiState(
    val zoomLevel: Float = 1f,
    val flashMode: FlashMode = FlashMode.AUTO,
    val shootingMode: ShootingMode = ShootingMode.PHOTO,
    val isRecording: Boolean = false,
    val isPhotoMode: Boolean = true,
    val aiSceneLabel: String = "",
    val lastCapturedUri: Uri? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,

    // Pro/Manual controls
    val iso: Int = 100,
    val shutterSpeedMs: Long = 10,
    val whiteBalance: Int = 6500,
    val evCompensation: Float = 0f
)

class CameraViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private lateinit var cameraController: CameraController

    fun initCamera(context: Context, lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        cameraController = CameraController(context)
        viewModelScope.launch {
            cameraController.initialize(lifecycleOwner, previewView)
        }
    }

    fun toggleFlash() {
        val nextMode = when (_uiState.value.flashMode) {
            FlashMode.AUTO -> FlashMode.ON
            FlashMode.ON -> FlashMode.OFF
            FlashMode.OFF -> FlashMode.AUTO
        }
        _uiState.update { it.copy(flashMode = nextMode) }
        cameraController.setFlashMode(nextMode)
    }

    fun setShootingMode(mode: ShootingMode) {
        _uiState.update { it.copy(
            shootingMode = mode,
            isPhotoMode = mode != ShootingMode.VIDEO
        )}
        cameraController.setMode(mode)
    }

    fun setZoom(zoom: Float) {
        val clampedZoom = zoom.coerceIn(1f, 100f)
        _uiState.update { it.copy(zoomLevel = clampedZoom) }
        cameraController.setZoom(clampedZoom)
    }

    fun flipCamera() {
        viewModelScope.launch {
            cameraController.flipCamera()
        }
    }

    fun capture() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                if (_uiState.value.isPhotoMode) {
                    val uri = cameraController.capturePhoto()
                    _uiState.update { it.copy(lastCapturedUri = uri, isLoading = false) }
                } else {
                    if (_uiState.value.isRecording) {
                        cameraController.stopRecording()
                        _uiState.update { it.copy(isRecording = false, isLoading = false) }
                    } else {
                        cameraController.startRecording { uri ->
                            _uiState.update { it.copy(lastCapturedUri = uri) }
                        }
                        _uiState.update { it.copy(isRecording = true, isLoading = false) }
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    // Pro manual controls
    fun setISO(iso: Int) {
        _uiState.update { it.copy(iso = iso) }
        cameraController.setISO(iso)
    }

    fun setShutterSpeed(ms: Long) {
        _uiState.update { it.copy(shutterSpeedMs = ms) }
        cameraController.setShutterSpeed(ms)
    }

    fun setWhiteBalance(kelvin: Int) {
        _uiState.update { it.copy(whiteBalance = kelvin) }
        cameraController.setWhiteBalance(kelvin)
    }

    fun setEVCompensation(ev: Float) {
        _uiState.update { it.copy(evCompensation = ev) }
        cameraController.setEVCompensation(ev)
    }

    fun updateAIScene(label: String) {
        _uiState.update { it.copy(aiSceneLabel = label) }
    }

    override fun onCleared() {
        super.onCleared()
        if (::cameraController.isInitialized) {
            cameraController.release()
        }
    }
}
