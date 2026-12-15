package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution

import tech.medo.shared.infrastructure.runtime.runtimeEngineImageReference as resolveImageReference

internal fun runtimeEngineImageReference(image: String, digest: String?): String = resolveImageReference(image, digest)
