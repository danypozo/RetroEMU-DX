package com.example

data class CoreInfo(
    val name: String = "No Core Loaded",
    val version: String = "-",
    val validExtensions: String = "gb|gbc|zip|7z",
    val isDynamic: Boolean = false
)

data class LocalCoreItem(
    val fileName: String,
    val displayName: String,
    val filePath: String,
    val isSelected: Boolean = false,
    val isInternal: Boolean = false
)
