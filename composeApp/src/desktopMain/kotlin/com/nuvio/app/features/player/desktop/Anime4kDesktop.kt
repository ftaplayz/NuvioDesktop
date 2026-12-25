package com.nuvio.app.features.player.desktop

import co.touchlab.kermit.Logger
import com.nuvio.app.core.storage.DesktopCache
import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.features.settings.Anime4kQualityPreset
import com.nuvio.app.features.settings.Anime4kSettingsBridge
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

internal object Anime4kDesktop {
    private const val STORE_NAME = "nuvio_anime4k"
    private const val KEY_QUALITY_PRESET = "quality_preset"
    private const val KEY_SHADER_MODE = "shader_mode"
    private const val DEFAULT_MODE_ID = 1 // Mode A (matches mpv.conf)

    private val log = Logger.withTag("Anime4kDesktop")
    private val store by lazy { DesktopStorage.store(STORE_NAME) }
    private val revisionCounter = AtomicInteger(0)

    @Volatile
    private var initialized = false

    @Volatile
    private var qualityPreset: Anime4kQualityPreset = Anime4kQualityPreset.HIGH

    @Volatile
    private var selectedModeId: Int = DEFAULT_MODE_ID

    @Volatile
    private var shaderDir: File? = null

    val isSupported: Boolean
        get() = DesktopHostOs.current == DesktopHostOs.WINDOWS

    private val allShaderFiles = listOf(
        "Anime4K_AutoDownscalePre_x2.glsl",
        "Anime4K_AutoDownscalePre_x4.glsl",
        "Anime4K_Clamp_Highlights.glsl",
        "Anime4K_Restore_CNN_M.glsl",
        "Anime4K_Restore_CNN_S.glsl",
        "Anime4K_Restore_CNN_Soft_M.glsl",
        "Anime4K_Restore_CNN_Soft_S.glsl",
        "Anime4K_Restore_CNN_Soft_VL.glsl",
        "Anime4K_Restore_CNN_VL.glsl",
        "Anime4K_Upscale_CNN_x2_M.glsl",
        "Anime4K_Upscale_CNN_x2_S.glsl",
        "Anime4K_Upscale_CNN_x2_VL.glsl",
        "Anime4K_Upscale_Denoise_CNN_x2_M.glsl",
        "Anime4K_Upscale_Denoise_CNN_x2_VL.glsl",
    )

    internal data class ShaderMode(
        val id: Int,
        val shortLabel: String,
        val title: String,
        val description: String,
        val highShaders: List<String>,
        val lowShaders: List<String>,
    )

    private val modes = listOf(
        ShaderMode(
            id = 0,
            shortLabel = "Off",
            title = "Off",
            description = "Disable GLSL shaders",
            highShaders = emptyList(),
            lowShaders = emptyList(),
        ),
        ShaderMode(
            id = 1,
            shortLabel = "A",
            title = "Mode A",
            description = "Balanced restore + upscale",
            highShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Restore_CNN_VL.glsl",
                "Anime4K_Upscale_CNN_x2_VL.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
            ),
            lowShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Restore_CNN_M.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Upscale_CNN_x2_S.glsl",
            ),
        ),
        ShaderMode(
            id = 2,
            shortLabel = "B",
            title = "Mode B",
            description = "Soft restore + upscale",
            highShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Restore_CNN_Soft_VL.glsl",
                "Anime4K_Upscale_CNN_x2_VL.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
            ),
            lowShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Restore_CNN_Soft_M.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Upscale_CNN_x2_S.glsl",
            ),
        ),
        ShaderMode(
            id = 3,
            shortLabel = "C",
            title = "Mode C",
            description = "Upscale + denoise",
            highShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Upscale_Denoise_CNN_x2_VL.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
            ),
            lowShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Upscale_Denoise_CNN_x2_M.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Upscale_CNN_x2_S.glsl",
            ),
        ),
        ShaderMode(
            id = 4,
            shortLabel = "A+A",
            title = "Mode A+A",
            description = "Double restore + upscale",
            highShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Restore_CNN_VL.glsl",
                "Anime4K_Upscale_CNN_x2_VL.glsl",
                "Anime4K_Restore_CNN_M.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
            ),
            lowShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Restore_CNN_M.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
                "Anime4K_Restore_CNN_S.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Upscale_CNN_x2_S.glsl",
            ),
        ),
        ShaderMode(
            id = 5,
            shortLabel = "B+B",
            title = "Mode B+B",
            description = "Double soft restore + upscale",
            highShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Restore_CNN_Soft_VL.glsl",
                "Anime4K_Upscale_CNN_x2_VL.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Restore_CNN_Soft_M.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
            ),
            lowShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Restore_CNN_Soft_M.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Restore_CNN_Soft_S.glsl",
                "Anime4K_Upscale_CNN_x2_S.glsl",
            ),
        ),
        ShaderMode(
            id = 6,
            shortLabel = "C+A",
            title = "Mode C+A",
            description = "Denoise + restore + upscale",
            highShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Upscale_Denoise_CNN_x2_VL.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Restore_CNN_M.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
            ),
            lowShaders = listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Upscale_Denoise_CNN_x2_M.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_AutoDownscalePre_x4.glsl",
                "Anime4K_Restore_CNN_S.glsl",
                "Anime4K_Upscale_CNN_x2_S.glsl",
            ),
        ),
    )

    fun initialize() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            qualityPreset = Anime4kQualityPreset.fromStorage(store.getString(KEY_QUALITY_PRESET))
            val storedMode = store.getInt(KEY_SHADER_MODE)
            selectedModeId = if (qualityPreset == Anime4kQualityPreset.OFF) {
                0
            } else {
                (storedMode ?: DEFAULT_MODE_ID).coerceIn(0, modes.lastIndex)
            }
            Anime4kSettingsBridge.register(qualityPreset, ::setQualityPreset)
            initialized = true
        }
    }

    fun setQualityPreset(preset: Anime4kQualityPreset) {
        initialize()
        synchronized(this) {
            qualityPreset = preset
            store.putString(KEY_QUALITY_PRESET, preset.storageValue)
            when (preset) {
                Anime4kQualityPreset.OFF -> {
                    selectedModeId = 0
                    store.putInt(KEY_SHADER_MODE, 0)
                }
                Anime4kQualityPreset.LOW,
                Anime4kQualityPreset.HIGH -> {
                    if (selectedModeId == 0) {
                        selectedModeId = DEFAULT_MODE_ID
                        store.putInt(KEY_SHADER_MODE, DEFAULT_MODE_ID)
                    }
                }
            }
            revisionCounter.incrementAndGet()
        }
        Anime4kSettingsBridge.publishPreset(preset)
    }

    fun setMode(handle: Long, modeId: Int) {
        initialize()
        val clamped = modeId.coerceIn(0, modes.lastIndex)
        synchronized(this) {
            selectedModeId = clamped
            store.putInt(KEY_SHADER_MODE, clamped)
            revisionCounter.incrementAndGet()
        }
        applyToHandle(handle)
    }

    fun controlsRevision(): Int {
        initialize()
        return revisionCounter.get()
    }

    fun applyToHandle(handle: Long) {
        if (!isSupported || handle == 0L) return
        initialize()
        val modeId = selectedModeId
        val tier = effectiveTier()
        val shaderList = buildShaderListString(tier, modeId)
        if (modeId > 0 && shaderList.isEmpty()) {
            log.w { "Anime4K shaders could not be resolved; disabling shaders for mode=$modeId tier=$tier" }
            return
        }
        runCatching {
            NativePlayerBridge.setGlslShaders(handle, shaderList)
        }.onSuccess {
            val label = if (modeId == 0) "Off" else "${modes[modeId].title} (${tierSuffix(tier)})"
            log.d { "applied Anime4K preset=$label handle=$handle" }
        }.onFailure { error ->
            log.w(error) { "failed to apply Anime4K shaders (rebuild player_bridge.dll on Windows if missing symbol)" }
        }
    }

    fun appendControlsJson(builder: StringBuilder) {
        initialize()
        val supported = isSupported
        val tier = effectiveTier()
        val suffix = tierSuffix(tier)
        val activeId = if (supported) selectedModeId else 0
        builder.append("\"anime4k\":{")
        builder.append("\"supported\":").append(supported)
        builder.append(",\"qualityPreset\":").append(jsonString(qualityPreset.storageValue))
        builder.append(",\"activeTier\":").append(jsonString(tier.storageValue))
        builder.append(",\"activeTierLabel\":").append(jsonString(suffix))
        builder.append(",\"selectedMode\":").append(activeId)
        builder.append(",\"modes\":[")
        modes.forEachIndexed { index, mode ->
            if (index > 0) builder.append(',')
            val displayTitle = if (mode.id == 0) mode.title else "${mode.title} ($suffix)"
            builder.append('{')
            builder.append("\"id\":").append(mode.id)
            builder.append(",\"shortLabel\":").append(jsonString(mode.shortLabel))
            builder.append(",\"title\":").append(jsonString(displayTitle))
            builder.append(",\"description\":").append(jsonString(mode.description))
            builder.append('}')
        }
        builder.append("]}")
    }

    private fun effectiveTier(): Anime4kQualityPreset =
        if (qualityPreset == Anime4kQualityPreset.LOW) Anime4kQualityPreset.LOW else Anime4kQualityPreset.HIGH

    private fun tierSuffix(tier: Anime4kQualityPreset): String =
        if (tier == Anime4kQualityPreset.LOW) "Fast" else "HQ"

    private fun buildShaderListString(tier: Anime4kQualityPreset, modeId: Int): String {
        if (modeId == 0) return ""
        val mode = modes.firstOrNull { it.id == modeId } ?: return ""
        val names = if (tier == Anime4kQualityPreset.LOW) mode.lowShaders else mode.highShaders
        val directory = ensureShadersExtracted() ?: return ""
        val resolvedPaths = names.mapNotNull { name ->
            val file = directory.resolve(name)
            if (file.isFile) {
                file.absolutePath.replace('\\', '/')
            } else {
                log.w { "missing Anime4K shader file: ${file.absolutePath}" }
                null
            }
        }
        return if (resolvedPaths.size == names.size) {
            resolvedPaths.joinToString(separator = ";")
        } else {
            ""
        }
    }

    private fun ensureShadersExtracted(): File? {
        shaderDir?.takeIf(File::isDirectory)?.let { return it }
        return synchronized(this) {
            shaderDir?.takeIf(File::isDirectory)?.let { return@synchronized it }
            runCatching {
                val files = linkedMapOf<String, ByteArray>()
                allShaderFiles.forEach { name ->
                    val resourcePath = "/anime4k/shaders/$name"
                    val bytes = Anime4kDesktop::class.java.getResourceAsStream(resourcePath)
                        ?.use { it.readBytes() }
                        ?: error("Missing Anime4K shader resource: $resourcePath")
                    files[name] = bytes
                }
                DesktopCache.installVersionedFiles("anime4k-shaders", files).toFile()
            }.onSuccess { extracted ->
                shaderDir = extracted
            }.onFailure { error ->
                log.e(error) { "failed to extract Anime4K shaders" }
            }.getOrNull()
        }
    }

    private fun jsonString(value: String): String =
        buildString(value.length + 2) {
            append('"')
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
            append('"')
        }
}
