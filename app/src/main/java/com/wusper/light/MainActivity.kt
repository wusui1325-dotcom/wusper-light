package com.wusper.light

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.wusper.light.audio.AudioAutoTuner
import com.wusper.light.audio.DjAudioController
import com.wusper.light.audio.RhythmMode
import com.wusper.light.ui.DjModeScreen
import com.wusper.light.ui.MainScreen
import com.wusper.light.ui.theme.WusperLightTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var audioController: DjAudioController
    private var savedMusicVolume: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        audioController = DjAudioController(applicationContext)

        setContent {
            WusperLightTheme {
                var selectedUriString by rememberSaveable { mutableStateOf<String?>(null) }
                var selectedAudioName by rememberSaveable { mutableStateOf<String?>(null) }
                var selectedModeName by rememberSaveable { mutableStateOf(RhythmMode.SMOOTH.name) }
                var sensitivity by rememberSaveable { mutableFloatStateOf(0.65f) }
                var samplingRateHz by rememberSaveable { mutableIntStateOf(120) }
                var isAutoTuning by rememberSaveable { mutableStateOf(false) }
                var autoTuneNote by rememberSaveable { mutableStateOf<String?>(null) }
                var isDjMode by rememberSaveable { mutableStateOf(false) }

                val selectedMode = RhythmMode.valueOf(selectedModeName)
                val scope = rememberCoroutineScope()

                val audioPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri: Uri? ->
                    if (uri != null) {
                        try {
                            contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        } catch (_: SecurityException) {
                            // Transient read permission still works for current session.
                        }
                        selectedUriString = uri.toString()
                        selectedAudioName = resolveDisplayName(uri)
                        autoTuneNote = null
                    }
                }

                DisposableEffect(isDjMode) {
                    applyDjDisplayAndAudioBoost(isDjMode)
                    onDispose {
                        if (isDjMode) {
                            applyDjDisplayAndAudioBoost(false)
                        }
                    }
                }

                if (isDjMode && selectedUriString != null) {
                    DjModeScreen(
                        mode = selectedMode,
                        sensitivity = sensitivity,
                        samplingRateHz = samplingRateHz,
                        processor = audioController.processor,
                        onExit = {
                            audioController.stop()
                            isDjMode = false
                        }
                    )
                } else {
                    MainScreen(
                        selectedAudioName = selectedAudioName,
                        selectedMode = selectedMode,
                        sensitivity = sensitivity,
                        samplingRateHz = samplingRateHz,
                        isAutoTuning = isAutoTuning,
                        autoTuneNote = autoTuneNote,
                        onImportAudio = {
                            audioPickerLauncher.launch(arrayOf("audio/*"))
                        },
                        onSelectMode = { mode ->
                            selectedModeName = mode.name
                        },
                        onSensitivityChange = { value ->
                            sensitivity = value.coerceIn(0.10f, 1.00f)
                            autoTuneNote = null
                        },
                        onSamplingRateChange = { hz ->
                            samplingRateHz = hz.coerceIn(15, 4000)
                            autoTuneNote = null
                        },
                        onAutoTune = {
                            if (!isAutoTuning) {
                                isAutoTuning = true
                                scope.launch {
                                    val uri = selectedUriString?.let { Uri.parse(it) }
                                    val result = AudioAutoTuner.analyzeAndTune(
                                        context = applicationContext,
                                        uri = uri,
                                        mode = selectedMode
                                    )
                                    sensitivity = result.sensitivity
                                    samplingRateHz = result.samplingRateHz
                                    autoTuneNote = result.summary
                                    isAutoTuning = false
                                }
                            }
                        },
                        onStartDjMode = {
                            val uriStr = selectedUriString
                            if (uriStr != null) {
                                audioController.start(
                                    uri = Uri.parse(uriStr),
                                    sensitivity = sensitivity,
                                    samplingRateHz = samplingRateHz
                                )
                                isDjMode = true
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            audioController.stop()
            restoreMusicVolume()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        restoreMusicVolume()
        audioController.release()
    }

    /**
     * Optimizes display scheduling, peak brightness, and system media volume for DJ mode:
     * - Locks to highest supported display refresh rate (90/120/144Hz+)
     * - Boosts screen brightness to 100% + HDR peak color mode when supported
     * - Boosts system media stream volume to maximum (paired with +6dB LoudnessEnhancer)
     * - Restores original volume, brightness, color mode, and system bars on exit
     */
    private fun applyDjDisplayAndAudioBoost(enabled: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val lp = window.attributes

        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
            lp.preferredDisplayModeId = findHighestRefreshRateModeId()
            window.attributes = lp

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    window.colorMode = ActivityInfo.COLOR_MODE_HDR
                } catch (_: Exception) {
                }
            }

            boostMusicVolume()

            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            lp.preferredDisplayModeId = 0
            window.attributes = lp

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    window.colorMode = ActivityInfo.COLOR_MODE_DEFAULT
                } catch (_: Exception) {
                }
            }

            restoreMusicVolume()

            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun boostMusicVolume() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (savedMusicVolume == null) {
                savedMusicVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            }
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVol, 0)
        } catch (_: SecurityException) {
            // Some restricted profiles may deny silent volume changes; LoudnessEnhancer still boosts output.
        }
    }

    private fun restoreMusicVolume() {
        val prev = savedMusicVolume ?: return
        savedMusicVolume = null
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, prev, 0)
        } catch (_: SecurityException) {
        }
    }

    private fun findHighestRefreshRateModeId(): Int {
        val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return 0

        val activeMode = currentDisplay.mode ?: return 0
        val bestMode = currentDisplay.supportedModes
            .filter {
                it.physicalWidth == activeMode.physicalWidth &&
                    it.physicalHeight == activeMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }

        return bestMode?.modeId ?: 0
    }

    private fun resolveDisplayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "已導入音頻"
    }
}
