package com.nuvio.app.features.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.Volatile
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.settings_playback_anime4k_high
import nuvio.composeapp.generated.resources.settings_playback_anime4k_high_desc
import nuvio.composeapp.generated.resources.settings_playback_anime4k_low
import nuvio.composeapp.generated.resources.settings_playback_anime4k_low_desc
import nuvio.composeapp.generated.resources.settings_playback_anime4k_off
import nuvio.composeapp.generated.resources.settings_playback_anime4k_off_desc
import nuvio.composeapp.generated.resources.settings_playback_anime4k_preset
import nuvio.composeapp.generated.resources.settings_playback_anime4k_preset_desc
import nuvio.composeapp.generated.resources.settings_playback_anime4k_section
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal enum class Anime4kQualityPreset(val storageValue: String) {
    OFF("OFF"),
    LOW("LOW"),
    HIGH("HIGH"),
    ;

    companion object {
        fun fromStorage(value: String?): Anime4kQualityPreset =
            entries.firstOrNull { it.storageValue.equals(value, ignoreCase = true) } ?: HIGH
    }
}

internal object Anime4kSettingsBridge {
    private val _preset = MutableStateFlow(Anime4kQualityPreset.HIGH)
    val preset: StateFlow<Anime4kQualityPreset> = _preset.asStateFlow()

    @Volatile
    private var onPresetSelected: ((Anime4kQualityPreset) -> Unit)? = null

    fun register(initialPreset: Anime4kQualityPreset, setter: (Anime4kQualityPreset) -> Unit) {
        _preset.value = initialPreset
        onPresetSelected = setter
    }

    fun publishPreset(value: Anime4kQualityPreset) {
        _preset.value = value
    }

    fun selectPreset(value: Anime4kQualityPreset) {
        _preset.value = value
        onPresetSelected?.invoke(value)
    }
}

@Composable
internal fun Anime4kSettingsSection(isTablet: Boolean) {
    val selectedPreset by Anime4kSettingsBridge.preset.collectAsState()
    var expanded by remember { mutableStateOf(false) }

    SettingsSection(
        title = stringResource(Res.string.settings_playback_anime4k_section),
        isTablet = isTablet,
    ) {
        SettingsGroup(isTablet = isTablet) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.settings_playback_anime4k_preset),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stringResource(Res.string.settings_playback_anime4k_preset_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(selectedPreset.labelRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    Anime4kQualityPreset.entries.forEach { option ->
                        SettingsGroupDivider(isTablet = isTablet)
                        val isSelected = option == selectedPreset
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Anime4kSettingsBridge.selectPreset(option)
                                    expanded = false
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(option.labelRes()),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                                Text(
                                    text = stringResource(option.descriptionRes()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Anime4kQualityPreset.labelRes(): StringResource = when (this) {
    Anime4kQualityPreset.OFF -> Res.string.settings_playback_anime4k_off
    Anime4kQualityPreset.LOW -> Res.string.settings_playback_anime4k_low
    Anime4kQualityPreset.HIGH -> Res.string.settings_playback_anime4k_high
}

private fun Anime4kQualityPreset.descriptionRes(): StringResource = when (this) {
    Anime4kQualityPreset.OFF -> Res.string.settings_playback_anime4k_off_desc
    Anime4kQualityPreset.LOW -> Res.string.settings_playback_anime4k_low_desc
    Anime4kQualityPreset.HIGH -> Res.string.settings_playback_anime4k_high_desc
}
