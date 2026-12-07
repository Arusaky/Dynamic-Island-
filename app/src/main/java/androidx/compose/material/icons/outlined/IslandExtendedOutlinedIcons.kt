package androidx.compose.material.icons.outlined

import androidx.compose.material.icons.IconPathSpec
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.buildIslandMaterialIcon
import androidx.compose.ui.graphics.vector.ImageVector

private var _alarm: ImageVector? = null
val Icons.Outlined.Alarm: ImageVector
    get() = _alarm ?: buildIslandMaterialIcon("Outlined.Alarm", false, IconPathSpec("M12.5,8 L11,8 v6 l4.75,2.85 l0.75,-1.23 l-4,-2.37 Z M17.337,1.81 l4.607,3.845 l-1.28,1.535 l-4.61,-3.843 Z M6.663,1.81 l1.282,1.536 L3.337,7.19 l-1.28,-1.536 Z M12,4 c-4.97,0 -9,4.03 -9,9 s4.03,9 9,9 s9,-4.03 9,-9 s-4.03,-9 -9,-9 Z M12,20 c-3.86,0 -7,-3.14 -7,-7 s3.14,-7 7,-7 s7,3.14 7,7 s-3.14,7 -7,7 Z")).also { _alarm = it }

private var _batteryAlert: ImageVector? = null
val Icons.Outlined.BatteryAlert: ImageVector
    get() = _batteryAlert ?: buildIslandMaterialIcon("Outlined.BatteryAlert", false, IconPathSpec("M15.67,4 L14,4 L14,2 h-4 v2 L8.33,4 C7.6,4 7,4.6 7,5.33 v15.33 C7,21.4 7.6,22 8.33,22 h7.33 c0.74,0 1.34,-0.6 1.34,-1.33 L17,5.33 C17,4.6 16.4,4 15.67,4 Z M13,18 h-2 v-2 h2 v2 Z M13,14 h-2 L11,9 h2 v5 Z")).also { _batteryAlert = it }

private var _bolt: ImageVector? = null
val Icons.Outlined.Bolt: ImageVector
    get() = _bolt ?: buildIslandMaterialIcon("Outlined.Bolt", false, IconPathSpec("M11,21 h-1 l1,-7 H7.5 c-0.88,0 -0.33,-0.75 -0.31,-0.78 C8.48,10.94 10.42,7.54 13.01,3 h1 l-1,7 h3.51 c0.4,0 0.62,0.19 0.4,0.66 C12.97,17.55 11,21 11,21 Z")).also { _bolt = it }

private var _flashlightOn: ImageVector? = null
val Icons.Outlined.FlashlightOn: ImageVector
    get() = _flashlightOn ?: buildIslandMaterialIcon("Outlined.FlashlightOn", false, IconPathSpec("M18,2 H6 v6 l2,3 v11 h8 V11 l2,-3 V2 Z M16,4 v1 H8 V4 H16 Z M14,10.4 V20 h-4 v-9.61 l-2,-3 V7 h8 v0.39 L14,10.4 Z"), IconPathSpec("M12,14 m-1.5,0 a1.5,1.5 0 1 1 3,0 a1.5,1.5 0 1 1 -3,0")).also { _flashlightOn = it }

private var _headphones: ImageVector? = null
val Icons.Outlined.Headphones: ImageVector
    get() = _headphones ?: buildIslandMaterialIcon("Outlined.Headphones", false, IconPathSpec("M12,3 c-4.97,0 -9,4.03 -9,9 v7 c0,1.1 0.9,2 2,2 h4 v-8 H5 v-1 c0,-3.87 3.13,-7 7,-7 s7,3.13 7,7 v1 h-4 v8 h4 c1.1,0 2,-0.9 2,-2 v-7 C21,7.03 16.97,3 12,3 Z M7,15 v4 H5 v-4 H7 Z M19,19 h-2 v-4 h2 V19 Z")).also { _headphones = it }

private var _hourglassEmpty: ImageVector? = null
val Icons.Outlined.HourglassEmpty: ImageVector
    get() = _hourglassEmpty ?: buildIslandMaterialIcon("Outlined.HourglassEmpty", false, IconPathSpec("M6,2 v6 h0.01 L6,8.01 L10,12 l-4,4 l0.01,0.01 L6,16.01 L6,22 h12 v-5.99 h-0.01 L18,16 l-4,-4 l4,-3.99 l-0.01,-0.01 L18,8 L18,2 L6,2 Z M16,16.5 L16,20 L8,20 v-3.5 l4,-4 l4,4 Z M12,11.5 l-4,-4 L8,4 h8 v3.5 l-4,4 Z")).also { _hourglassEmpty = it }

private var _keyboardVoice: ImageVector? = null
val Icons.Outlined.KeyboardVoice: ImageVector
    get() = _keyboardVoice ?: buildIslandMaterialIcon("Outlined.KeyboardVoice", false, IconPathSpec("M12,15 c1.66,0 2.99,-1.34 2.99,-3 L15,6 c0,-1.66 -1.34,-3 -3,-3 S9,4.34 9,6 v6 c0,1.66 1.34,3 3,3 Z M10.8,5.9 c0,-0.66 0.54,-1.2 1.2,-1.2 s1.2,0.54 1.2,1.2 l-0.01,6.2 c0,0.66 -0.53,1.2 -1.19,1.2 s-1.2,-0.54 -1.2,-1.2 L10.8,5.9 Z M17.3,12 c0,3 -2.54,5.1 -5.3,5.1 S6.7,15 6.7,12 L5,12 c0,3.41 2.72,6.23 6,6.72 L11,22 h2 v-3.28 c3.28,-0.48 6,-3.3 6,-6.72 h-1.7 Z")).also { _keyboardVoice = it }

private var _musicNote: ImageVector? = null
val Icons.Outlined.MusicNote: ImageVector
    get() = _musicNote ?: buildIslandMaterialIcon("Outlined.MusicNote", false, IconPathSpec("M12,3 l0.01,10.55 c-0.59,-0.34 -1.27,-0.55 -2,-0.55 C7.79,13 6,14.79 6,17 s1.79,4 4.01,4 S14,19.21 14,17 L14,7 h4 L18,3 h-6 Z M10.01,19 c-1.1,0 -2,-0.9 -2,-2 s0.9,-2 2,-2 s2,0.9 2,2 s-0.9,2 -2,2 Z")).also { _musicNote = it }

private var _pause: ImageVector? = null
val Icons.Outlined.Pause: ImageVector
    get() = _pause ?: buildIslandMaterialIcon("Outlined.Pause", false, IconPathSpec("M6,19 h4 L10,5 L6,5 v14 Z M14,5 v14 h4 L18,5 h-4 Z")).also { _pause = it }

private var _radioButtonChecked: ImageVector? = null
val Icons.Outlined.RadioButtonChecked: ImageVector
    get() = _radioButtonChecked ?: buildIslandMaterialIcon("Outlined.RadioButtonChecked", false, IconPathSpec("M12,2 C6.48,2 2,6.48 2,12 s4.48,10 10,10 s10,-4.48 10,-10 S17.52,2 12,2 Z M12,20 c-4.42,0 -8,-3.58 -8,-8 s3.58,-8 8,-8 s8,3.58 8,8 s-3.58,8 -8,8 Z"), IconPathSpec("M12,12 m-5,0 a5,5 0 1 1 10,0 a5,5 0 1 1 -10,0")).also { _radioButtonChecked = it }

private var _widgets: ImageVector? = null
val Icons.Outlined.Widgets: ImageVector
    get() = _widgets ?: buildIslandMaterialIcon("Outlined.Widgets", false, IconPathSpec("M16.66,4.52 l2.83,2.83 l-2.83,2.83 l-2.83,-2.83 l2.83,-2.83 M9,5 v4 L5,9 L5,5 h4 m10,10 v4 h-4 v-4 h4 M9,15 v4 L5,19 v-4 h4 m7.66,-13.31 L11,7.34 L16.66,13 l5.66,-5.66 l-5.66,-5.65 Z M11,3 L3,3 v8 h8 L11,3 Z M21,13 h-8 v8 h8 v-8 Z M11,13 L3,13 v8 h8 v-8 Z")).also { _widgets = it }

private var _wifi: ImageVector? = null
val Icons.Outlined.Wifi: ImageVector
    get() = _wifi ?: buildIslandMaterialIcon("Outlined.Wifi", false, IconPathSpec("M1,9 l2,2 c4.97,-4.97 13.03,-4.97 18,0 l2,-2 C16.93,2.93 7.08,2.93 1,9 Z M9,17 l3,3 l3,-3 c-1.65,-1.66 -4.34,-1.66 -6,0 Z M5,13 l2,2 c2.76,-2.76 7.24,-2.76 10,0 l2,-2 C15.14,9.14 8.87,9.14 5,13 Z")).also { _wifi = it }

