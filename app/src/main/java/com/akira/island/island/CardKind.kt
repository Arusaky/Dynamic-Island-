package com.akira.island.island

import com.akira.island.core.NoticeStyle
import com.akira.island.data.CardKind

// The global editor previews the defaults even when this particular card has its own look.
internal val LocalGlobalAppearance = androidx.compose.runtime.staticCompositionLocalOf { false }

internal fun Act.cardKind(): CardKind = when (this) {
    Act.Idle -> CardKind.CLOCK
    is Act.TimerA -> CardKind.TIMER
    is Act.StopwatchA -> CardKind.STOPWATCH
    is Act.AlarmA -> CardKind.ALARM
    is Act.TorchA -> CardKind.FLASH
    is Act.MediaA -> CardKind.MUSIC
    is Act.ProgressA -> CardKind.DOWNLOAD
    is Act.CallA -> CardKind.CALL
    is Act.LiveA -> CardKind.LIVE
    is Act.InboxA -> CardKind.MESSAGE
    is Act.ChargingA -> CardKind.CHARGE
    is Act.NoticeA -> when (n.style) {
        NoticeStyle.ALARM -> CardKind.ALARM
        NoticeStyle.LIVE -> CardKind.LIVE
        NoticeStyle.MESSAGE, NoticeStyle.SENT -> CardKind.MESSAGE
        else -> CardKind.EVENT
    }
    is Act.ChronoA, is Act.HotspotA, is Act.PayA -> CardKind.EVENT
}
