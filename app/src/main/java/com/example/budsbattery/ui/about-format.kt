package com.example.budsbattery.ui

/**
 * The version shown in About, as Settings › About phone shows its own.
 *
 * @param name - versionName from the installed package, or null if it has none
 * @param code - versionCode, the build number
 * @returns "1.3.0 (build 8)", or "build 8" without a name
 */
fun versionLabel(name: String?, code: Long): String = name?.let { "$it (build $code)" } ?: "build $code"
