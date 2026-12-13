package com.tool.decluttr.presentation.screens.dashboard

/**
 * Whether the storage hero earns its place at the top of Discover.
 *
 * The hero is the screen's one reading: how much space archiving can return. That
 * reading is only real once Usage Access is granted, so before approval the
 * permission card carries the screen instead of a hero that shows a dash. Space
 * already saved is the exception - it comes from the archive rows, not the usage
 * signal - so a user who archived from the full app list keeps that record.
 */
internal fun shouldShowStorageHero(
    hasInstalledApps: Boolean,
    hasUsagePermission: Boolean,
    hasSavedSpace: Boolean
): Boolean = hasInstalledApps && (hasUsagePermission || hasSavedSpace)
