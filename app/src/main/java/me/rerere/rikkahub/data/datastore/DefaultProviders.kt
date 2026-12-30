package me.rerere.rikkahub.data.datastore

import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.nvidiaAutoModel
import kotlin.uuid.Uuid

/** Fixed identity avoids needless provider/model IDs changing between backups or restarts. */
val DEFAULT_PROVIDERS: List<ProviderSetting> = listOf(ProviderSetting.OpenAI(
    id = Uuid.parse("18471caa-cc2f-4ca4-9331-3d4aaa010001"),
    name = "NVIDIA NIM",
    baseUrl = "https://integrate.api.nvidia.com/v1",
    customIconUri = "icons/nvidia.svg",
    models = listOf(nvidiaAutoModel().copy(id = Uuid.parse("18471caa-cc2f-4ca4-9331-3d4aaa010002"))),
))
