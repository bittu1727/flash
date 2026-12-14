package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SosPreferencesRepository
import com.example.hardware.BatteryMonitor
import com.example.hardware.DistressAudioPlayer
import com.example.hardware.FlashlightController
import com.example.hardware.HapticController
import com.example.signal.BeaconColor
import com.example.signal.EncodedMorseSequence
import com.example.signal.MorseEncoder
import com.example.signal.SignalMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SosBeaconUiState(
    val mode: SignalMode = SignalMode.SOS,
    val isTransmitting: Boolean = false,
    val isPulseLit: Boolean = false,
    val hasHardwareFlash: Boolean = false,
    val isCameraBusy: Boolean = false,
    val maxTorchStrength: Int = 1,
    val torchStrength: Int = 1,
    val unitDurationMs: Int = 200,
    val strobeHz: Int = 6,
    val screenSyncEnabled: Boolean = false,
    val audioToneEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val customMessage: String = "HELP",
    val loopCustomMorse: Boolean = true,
    val encodedMorse: EncodedMorseSequence = MorseEncoder.sosSequence,
    val activeElementId: Int? = null,
    val activeCharIndex: Int = -1,
    val cycleCount: Int = 0,
    val batteryPercent: Int = 100,
    val isFullScreenBeaconOpen: Boolean = false,
    val beaconColor: BeaconColor = BeaconColor.RED,
    val isEmergencyDialSheetOpen: Boolean = false
)

class SosBeaconViewModel(application: Application) : AndroidViewModel(application) {

    private val flashlightController = FlashlightController(application)
    private val audioPlayer = DistressAudioPlayer()
    private val hapticController = HapticController(application)
    private val batteryMonitor = BatteryMonitor(application)
    private val preferencesRepository = SosPreferencesRepository(application)

    private val _uiState = MutableStateFlow(
        SosBeaconUiState(
            hasHardwareFlash = flashlightController.status.value.hasHardwareFlash,
            maxTorchStrength = flashlightController.status.value.maxStrengthLevel,
            torchStrength = flashlightController.status.value.maxStrengthLevel,
            batteryPercent = batteryMonitor.batteryPercent.value
        )
    )
    val uiState: StateFlow<SosBeaconUiState> = _uiState.asStateFlow()

    private var signalJob: Job? = null
    private var prefsLoaded = false

    init {
        viewModelScope.launch {
            flashlightController.status.collect { hw ->
                _uiState.update { state ->
                    state.copy(
                        hasHardwareFlash = hw.hasHardwareFlash,
                        maxTorchStrength = hw.maxStrengthLevel,
                        isCameraBusy = hw.isCameraBusy
                    )
                }
            }
        }

        viewModelScope.launch {
            batteryMonitor.batteryPercent.collect { percent ->
                _uiState.update { it.copy(batteryPercent = percent) }
            }
        }

        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                val maxStrength = flashlightController.status.value.maxStrengthLevel.coerceAtLeast(1)
                val resolvedStrength = if (!prefsLoaded && prefs.torchStrength == 1 && maxStrength > 1) {
                    maxStrength
                } else {
                    prefs.torchStrength.coerceIn(1, maxStrength)
                }
                prefsLoaded = true
                _uiState.update { state ->
                    val updatedSequence = when (state.mode) {
                        SignalMode.CUSTOM_MORSE -> MorseEncoder.encode(prefs.customMessage)
                        else -> MorseEncoder.sosSequence
                    }
                    state.copy(
                        unitDurationMs = prefs.unitDurationMs,
                        strobeHz = prefs.strobeHz,
                        torchStrength = resolvedStrength,
                        screenSyncEnabled = prefs.screenSyncEnabled,
                        audioToneEnabled = prefs.audioToneEnabled,
                        hapticsEnabled = prefs.hapticsEnabled,
                        customMessage = prefs.customMessage,
                        loopCustomMorse = prefs.loopCustomMorse,
                        beaconColor = prefs.beaconColor,
                        encodedMorse = updatedSequence
                    )
                }
            }
        }
    }

    fun toggleTransmission() {
        val currentlyActive = _uiState.value.isTransmitting
        if (currentlyActive) {
            stopTransmission()
            if (_uiState.value.hapticsEnabled) {
                hapticController.confirmToggle(false)
            }
        } else {
            if (_uiState.value.hapticsEnabled) {
                hapticController.confirmToggle(true)
            }
            startTransmission()
        }
    }

    fun selectMode(mode: SignalMode) {
        val current = _uiState.value
        if (current.mode == mode) return
        if (current.hapticsEnabled) {
            hapticController.tick()
        }

        val sequence = when (mode) {
            SignalMode.CUSTOM_MORSE -> MorseEncoder.encode(current.customMessage)
            else -> MorseEncoder.sosSequence
        }
        val wasTransmitting = current.isTransmitting

        _uiState.update {
            it.copy(
                mode = mode,
                encodedMorse = sequence,
                activeElementId = null,
                activeCharIndex = -1,
                cycleCount = 0
            )
        }

        if (wasTransmitting) {
            startTransmission()
        }
    }

    fun updateUnitDurationMs(ms: Int) {
        val clamped = ms.coerceIn(100, 400)
        _uiState.update { it.copy(unitDurationMs = clamped) }
        viewModelScope.launch { preferencesRepository.updateUnitDurationMs(clamped) }
    }

    fun updateStrobeHz(hz: Int) {
        val clamped = hz.coerceIn(1, 15)
        _uiState.update { it.copy(strobeHz = clamped) }
        viewModelScope.launch { preferencesRepository.updateStrobeHz(clamped) }
    }

    fun updateTorchStrength(level: Int) {
        val max = _uiState.value.maxTorchStrength.coerceAtLeast(1)
        val clamped = level.coerceIn(1, max)
        _uiState.update { it.copy(torchStrength = clamped) }
        if (_uiState.value.isTransmitting && _uiState.value.mode == SignalMode.TORCH) {
            flashlightController.setTorch(enabled = true, strengthLevel = clamped)
        }
        viewModelScope.launch { preferencesRepository.updateTorchStrength(clamped) }
    }

    fun toggleScreenSync() {
        val next = !_uiState.value.screenSyncEnabled
        if (_uiState.value.hapticsEnabled) hapticController.tick()
        _uiState.update { it.copy(screenSyncEnabled = next) }
        viewModelScope.launch { preferencesRepository.updateScreenSync(next) }
    }

    fun toggleAudioTone() {
        val next = !_uiState.value.audioToneEnabled
        if (_uiState.value.hapticsEnabled) hapticController.tick()
        _uiState.update { it.copy(audioToneEnabled = next) }
        if (!next) {
            audioPlayer.setToneActive(false)
        }
        viewModelScope.launch { preferencesRepository.updateAudioTone(next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        if (next) hapticController.tick()
        _uiState.update { it.copy(hapticsEnabled = next) }
        viewModelScope.launch { preferencesRepository.updateHaptics(next) }
    }

    fun updateCustomMessage(text: String) {
        val sanitized = text.uppercase().filter { it.isLetterOrDigit() || it == ' ' }.take(24)
        val encoded = MorseEncoder.encode(sanitized)
        val wasTransmittingMorse =
            _uiState.value.isTransmitting && _uiState.value.mode == SignalMode.CUSTOM_MORSE

        _uiState.update {
            it.copy(
                customMessage = sanitized,
                encodedMorse = if (it.mode == SignalMode.CUSTOM_MORSE) encoded else it.encodedMorse,
                activeElementId = null,
                activeCharIndex = -1
            )
        }
        viewModelScope.launch { preferencesRepository.updateCustomMessage(sanitized) }
        if (wasTransmittingMorse) {
            startTransmission()
        }
    }

    fun toggleLoopCustomMorse() {
        val next = !_uiState.value.loopCustomMorse
        if (_uiState.value.hapticsEnabled) hapticController.tick()
        _uiState.update { it.copy(loopCustomMorse = next) }
        viewModelScope.launch { preferencesRepository.updateLoopCustomMorse(next) }
    }

    fun openFullScreenBeacon() {
        if (_uiState.value.hapticsEnabled) hapticController.tick()
        _uiState.update { it.copy(isFullScreenBeaconOpen = true) }
        if (!_uiState.value.isTransmitting) {
            startTransmission()
        }
    }

    fun closeFullScreenBeacon() {
        _uiState.update { it.copy(isFullScreenBeaconOpen = false) }
    }

    fun selectBeaconColor(color: BeaconColor) {
        if (_uiState.value.hapticsEnabled) hapticController.tick()
        _uiState.update { it.copy(beaconColor = color) }
        viewModelScope.launch { preferencesRepository.updateBeaconColor(color) }
    }

    fun setEmergencyDialSheetOpen(open: Boolean) {
        if (open && _uiState.value.hapticsEnabled) hapticController.tick()
        _uiState.update { it.copy(isEmergencyDialSheetOpen = open) }
    }

    private fun startTransmission() {
        signalJob?.cancel()
        val mode = _uiState.value.mode
        val sequence = when (mode) {
            SignalMode.CUSTOM_MORSE -> MorseEncoder.encode(_uiState.value.customMessage)
            else -> MorseEncoder.sosSequence
        }

        _uiState.update {
            it.copy(
                isTransmitting = true,
                encodedMorse = sequence,
                activeElementId = null,
                activeCharIndex = -1,
                cycleCount = if (mode == SignalMode.SOS || mode == SignalMode.CUSTOM_MORSE) 1 else 0
            )
        }

        signalJob = viewModelScope.launch(Dispatchers.Default) {
            try {
                when (mode) {
                    SignalMode.SOS -> runMorseLoop(sequence = MorseEncoder.sosSequence, loop = true)
                    SignalMode.CUSTOM_MORSE -> runMorseLoop(sequence = sequence, loop = null)
                    SignalMode.STROBE -> runStrobeLoop()
                    SignalMode.TORCH -> runSteadyTorch()
                }
            } catch (_: CancellationException) {
                // Expected on stop/mode switch
            } finally {
                turnAllOutputsOff()
            }
        }
    }

    private suspend fun runMorseLoop(sequence: EncodedMorseSequence, loop: Boolean?) {
        var cycle = 1
        while (viewModelScope.isActive && _uiState.value.isTransmitting) {
            _uiState.update { it.copy(cycleCount = cycle) }

            for (step in sequence.steps) {
                if (!_uiState.value.isTransmitting) return

                val state = _uiState.value
                applyLightAndAudio(
                    lightOn = step.isLightOn,
                    strength = state.torchStrength,
                    playAudio = state.audioToneEnabled,
                    triggerHaptic = step.isLightOn && state.hapticsEnabled
                )
                _uiState.update {
                    it.copy(
                        isPulseLit = step.isLightOn,
                        activeElementId = step.activeElementId,
                        activeCharIndex = step.activeCharIndex
                    )
                }

                val unitMs = _uiState.value.unitDurationMs.toLong()
                delay(step.durationUnits * unitMs)
            }

            val shouldRepeat = loop ?: _uiState.value.loopCustomMorse
            if (!shouldRepeat) {
                _uiState.update {
                    it.copy(
                        isTransmitting = false,
                        isPulseLit = false,
                        activeElementId = null,
                        activeCharIndex = -1
                    )
                }
                return
            }
            cycle++
        }
    }

    private suspend fun runStrobeLoop() {
        while (viewModelScope.isActive && _uiState.value.isTransmitting) {
            val state = _uiState.value
            val hz = state.strobeHz.coerceIn(1, 15)
            val periodMs = (1000L / hz).coerceAtLeast(66L)
            val onMs = ((periodMs * 45L) / 100L).coerceAtLeast(25L)
            val offMs = (periodMs - onMs).coerceAtLeast(25L)

            applyLightAndAudio(
                lightOn = true,
                strength = state.torchStrength,
                playAudio = state.audioToneEnabled,
                triggerHaptic = false
            )
            _uiState.update { it.copy(isPulseLit = true) }
            delay(onMs)

            if (!_uiState.value.isTransmitting) return

            applyLightAndAudio(
                lightOn = false,
                strength = state.torchStrength,
                playAudio = false,
                triggerHaptic = false
            )
            _uiState.update { it.copy(isPulseLit = false) }
            delay(offMs)
        }
    }

    private suspend fun runSteadyTorch() {
        val state = _uiState.value
        flashlightController.setTorch(enabled = true, strengthLevel = state.torchStrength)
        audioPlayer.setToneActive(false)
        _uiState.update { it.copy(isPulseLit = true) }

        while (viewModelScope.isActive && _uiState.value.isTransmitting) {
            delay(250L)
        }
    }

    private fun applyLightAndAudio(
        lightOn: Boolean,
        strength: Int,
        playAudio: Boolean,
        triggerHaptic: Boolean
    ) {
        flashlightController.setTorch(enabled = lightOn, strengthLevel = strength)
        audioPlayer.setToneActive(lightOn && playAudio)
        if (triggerHaptic) {
            hapticController.pulse(durationMs = 24L, amplitude = 95)
        }
    }

    private fun turnAllOutputsOff() {
        flashlightController.turnOff()
        audioPlayer.setToneActive(false)
        _uiState.update {
            it.copy(
                isPulseLit = false,
                activeElementId = null,
                activeCharIndex = -1
            )
        }
    }

    fun stopTransmission() {
        signalJob?.cancel()
        signalJob = null
        _uiState.update { it.copy(isTransmitting = false) }
        turnAllOutputsOff()
    }

    override fun onCleared() {
        super.onCleared()
        stopTransmission()
        flashlightController.release()
        audioPlayer.release()
        batteryMonitor.release()
    }
}
