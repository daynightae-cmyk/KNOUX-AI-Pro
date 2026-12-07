package com.knoux.ai.ui.data

/**
 * Presentation-only value shapes for the legacy "Preview" row widgets.
 *
 * These are pure types with no values. The former Phase-1 `object Fixtures`
 * was removed: it shipped fabricated device readings (GB, percentages, item
 * counts) that could be mistaken for telemetry. Nothing in the app may present
 * a design-reference number as a real scan result — see
 * docs/testing/FAKE_CLOSURE_PRODUCTION_GATE.md.
 *
 * Every screen now takes its numbers from DeviceReality / Room, or draws the
 * value as explicitly unavailable. Only the shapes below remain, because the
 * shared row components in `ui/components/Rows.kt` are typed with them.
 */
data class PreviewRow(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: Key,
)

enum class Key { Image, Video, Document, Audio, Share, Folder, Storage, Chip, Shield, Bolt, Clock }

data class MiniStat(val icon: Key, val value: String, val label: String)
