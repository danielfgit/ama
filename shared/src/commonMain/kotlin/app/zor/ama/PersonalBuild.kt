package app.zor.ama

/**
 * The personal build (GUIA.md section 9 and section 10, improvements 23 and 33): only `ama.dedication` decides it, never
 * the personal folder, because a build always has one (personal/ or personal-ejemplo/).
 */
internal fun isPersonalBuild(dedication: String): Boolean = dedication.isNotBlank()

/** True when this build has a dedication ([DEDICATION], from local.properties). */
internal val PERSONAL_BUILD: Boolean = isPersonalBuild(DEDICATION)
