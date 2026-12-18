package com.practice.recipesapp

internal fun profileName(raw: String): String? = raw.trim().takeIf { name ->
    name.length in 1..60 && name.none { it.isISOControl() }
}

internal fun initialName(cloud: String?, registration: String?): String =
    cloud?.let(::profileName) ?: registration?.let(::profileName).orEmpty()
