package com.ramagro.ai

/** The only implicit native forecast reuse: a previously consented host weather selection
 * resolved locally to the exact same public catalogue town currently selected in Farm.
 */
internal object FarmSharedWeatherPolicy {
    fun canReuse(hostPublicId: String?, nativePublicId: String?): Boolean =
        !hostPublicId.isNullOrBlank() && hostPublicId == nativePublicId
}
