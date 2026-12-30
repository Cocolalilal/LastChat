package me.rerere.locallm

/** Resolved set of backends for one engine load. */
data class ResolvedBackends(
    val main: LocalAccelerator,
    val vision: LocalAccelerator?,
    val audio: LocalAccelerator?,
    /** The effective accelerator actually chosen (after AUTO resolution + crash fallback). */
    val effective: LocalAccelerator,
    val usingGpu: Boolean,
)

object AcceleratorProbe {
    fun resolve(model: InstalledLocalModel): ResolvedBackends {
        val prefersGpu = model.defaultConfig.accelerators.firstOrNull()?.equals("gpu", ignoreCase = true) == true
        val gpuBlocked = model.runtimeFlags.gpuCrashed

        val useGpu = when (model.config.accelerator) {
            LocalAccelerator.CPU -> false
            LocalAccelerator.GPU -> !gpuBlocked
            LocalAccelerator.AUTO -> prefersGpu && !gpuBlocked
        }

        val main: LocalAccelerator = if (useGpu) LocalAccelerator.GPU else LocalAccelerator.CPU
        val vision: LocalAccelerator? = if (model.supportsImage && !model.runtimeFlags.visionUnavailable) {
            val visionPrefersGpu =
                model.defaultConfig.visionAccelerator?.equals("gpu", ignoreCase = true) == true
            if (useGpu && visionPrefersGpu) LocalAccelerator.GPU else LocalAccelerator.CPU
        } else null
        val audio: LocalAccelerator? = if (model.supportsAudio) {
            if (useGpu) LocalAccelerator.GPU else LocalAccelerator.CPU
        } else null

        return ResolvedBackends(
            main = main,
            vision = vision,
            audio = audio,
            effective = if (useGpu) LocalAccelerator.GPU else LocalAccelerator.CPU,
            usingGpu = useGpu,
        )
    }
}
