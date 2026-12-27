package com.akira.island.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.Sensor
import android.hardware.display.DisplayManager
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.akira.island.core.Controls
import com.akira.island.core.GlassTilt
import com.akira.island.core.GlassTiltFilter
import com.akira.island.core.glassTiltFromGravity
import com.akira.island.core.IslandBus
import com.akira.island.core.ServiceCommand
import com.akira.island.core.tr
import com.akira.island.R
import com.akira.island.core.LangScope
import com.akira.island.data.IslandSettings
import com.akira.island.data.LandscapeMode
import com.akira.island.data.LockScreenMode
import com.akira.island.data.ExtrasRepo
import com.akira.island.data.SettingsRepo
import com.akira.island.data.CardKind
import com.akira.island.data.shouldUpdateDeadlines
import com.akira.island.island.Egg
import com.akira.island.island.ISLAND_PAD_DP
import com.akira.island.island.IslandOverlay
import com.akira.island.island.IslandTheme
import com.akira.island.island.IslandType
import com.akira.island.island.Rotated
import com.akira.island.update.UpdateChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Служба спец. возможностей: только она может рисовать поверх строки состояния
 * (TYPE_ACCESSIBILITY_OVERLAY), поэтому капсула живёт здесь.
 *
 * Окон два. Окно рисования — полоса во всю ширину экрана, сквозь неё проходят касания. Её размер
 * не меняется, пока остров работает: при перекладке окна система на миг показывает старую картинку
 * в новом месте или, на некоторых оболочках (ColorOS), не показывает окно вовсе — остров мигает.
 * Меняется оно только с настройками и поворотом экрана. Невидимое окно касаний лежит ровно над
 * островом и передаёт касания в окно рисования; его перекладывают, когда остров замер.
 */
class IslandService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private var wm: WindowManager? = null
    private var display: FrameLayout? = null
    private var touch: TouchRoot? = null
    private var networkRateMonitor: NetworkRateMonitor? = null
    private var backdrop: IslandBackdropBlur? = null
    private var thirdBackdrop: IslandBackdropBlur? = null
    private var bubbleBackdrop: IslandBackdropBlur? = null
    private var bannerBackdrop: IslandBackdropBlur? = null
    private var bannerSampler: (() -> Rect)? = null
    private var bannerArea = Rect.Zero
    private var backdropGeometry: com.akira.island.island.BackdropGeometry? = null
    private var backdropPending = false
    private var backdropSampler: (() -> Unit)? = null
    private var circleSampler: (() -> Rect)? = null
    private var thirdSampler: (() -> Rect)? = null
    private var circleArea = Rect.Zero
    private var thirdArea = Rect.Zero
    private var backdropClosed = false
    private val backdropUpdate = Runnable {
        if (backdropPending && !backdropClosed) {
            backdropPending = false
            updateBackdrop()
        }
    }
    private val owner = OverlayLifecycleOwner()
    private var events: SystemEvents? = null
    private var faceUnlock: com.akira.island.face.FaceUnlockController? = null
    private var torch: TorchController? = null
    private var alarm: TimerAlarm? = null
    private var calls: CallMonitor? = null
    private var navReader: NavScreenReader? = null
    private var clockReader: ClockScreenReader? = null
    private var payReader: PayScreenReader? = null
    private var scrollToTop: ScrollToTop? = null
    private var alarmMonitor: AlarmMonitor? = null
    private var screenEvents = false
    private var connected = false
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }
    /** Экран блокировки был на экране — ждём, когда он уйдёт, чтобы сразу показать разблокировку */
    private var keyguardShown = false

    /** Клавиатура уже появлялась, пока открыт ввод ответа: когда её спрячут, ввод закрывается */
    private var keyboardSeen = false
    /** Звонит таймер или идёт входящий вызов; [wakeBlocked] — экран выключили кнопкой, пока звонило */
    private var alerting = false
    private var wakeBlocked = false
    private var lastScreenOn = true
    private var inputSince = 0L
    @Volatile private var imeSnapshot = ImeSnapshot(0L, emptySet())

    private var tiltOn = false
    private val tiltFilter = GlassTiltFilter()
    private var screenRotation = Surface.ROTATION_0
    private val tiltListener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            if (!tiltOn) return
            val next = tiltFilter.update(glassTiltFromGravity(e.values[0], e.values[1], screenRotation,
                IslandBus.contentRotation.value), e.timestamp)
            val previous = IslandBus.glassTilt.value
            if (abs(next.x - previous.x) > 0.01f || abs(next.y - previous.y) > 0.01f) IslandBus.glassTilt.value = next
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private var visible = true
    private var islandVisible = false
    private var body = Rect.Zero
    private var bubble = Rect.Zero
    private var banner = Rect.Zero
    private var bannerTouch: TouchRoot? = null
    private val bannerParams by lazy {
        WindowManager.LayoutParams().apply {
            copyFrom(touchParams)
            flags = flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
            title = "DynamicIslandMessage"
        }
    }
    private var touchPending = false
    private val touchUpdate = Runnable {
        touchPending = false
        updateTouchWindow()
    }
    /** Скриншот без острова: снимок — когда окно уже прозрачное, остров возвращается после */
    private val shoot = Runnable {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
    }
    private val showAgain = Runnable { display?.alpha = 1f; scheduleBackdrop() }

    /** Поворот экрана: при «У камеры» в альбомной ориентации окно острова встаёт у края с камерой */
    private val displays by lazy { getSystemService(DisplayManager::class.java) }
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) {
                val state = IslandBus.displayState.value
                val rotation = screenRotation
                readDisplayState()
                // Refresh-rate switches alone do not change the overlay geometry.
                if (state != IslandBus.displayState.value || rotation != screenRotation) applyCurrentSettings()
            }
        }
    }

    private val displayParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        title = "DynamicIsland"
        cutoutAlways()
    }

    private val touchParams = WindowManager.LayoutParams(
        1,
        1,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        title = "DynamicIslandTouch"
        flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        x = -10
        y = -10
        cutoutAlways()
    }

    private fun windowsReady() = display?.isAttachedToWindow == true && touch?.isAttachedToWindow == true

    override fun onServiceConnected() {
        super.onServiceConnected()
        SettingsRepo.init(this)
        // Android may reconnect this same service instance. Do not create duplicate collectors/windows.
        if (connected) {
            if (display?.isAttachedToWindow == false && display?.parent == null) display = null
            if (touch?.isAttachedToWindow == false && touch?.parent == null) touch = null
            if (!windowsReady()) attachWindows?.invoke()
            KeepAliveService.recoverIfNeeded(this)
            applyCurrentSettings()
            return
        }
        connected = true
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        IslandBus.landscape.value = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        readDisplayState()
        // Поворот на 180° (из одной альбомной в другую) конфигурацию не меняет — о нём сообщает только экран
        runCatching { displays?.registerDisplayListener(displayListener, handler) }

        createWindows()
        scope.launch {
            combine(IslandBus.expanded, IslandBus.messageDetail) { expanded, detail -> expanded to detail }
                .drop(1).collect { requestMotionRate() }
        }
        scope.launch {
            SettingsRepo.state.map { it.enabled && it.keepAlive }.distinctUntilChanged().collect {
                KeepAliveService.sync(this@IslandService)
            }
        }
        IslandTile.refresh(this)
        events = SystemEvents(this).also { runCatching { it.start() } }
        keyguardShown = keyguard?.isKeyguardLocked == true
        torch = TorchController(this).also { runCatching { it.start() } }
        alarm = TimerAlarm(this, scope).also { runCatching { it.start() } }
        calls = CallMonitor(this, scope).also { runCatching { it.start() } }
        navReader = NavScreenReader(this, scope)
        clockReader = ClockScreenReader(this, scope).also { ClockControl.reader = it }
        payReader = PayScreenReader(this, scope)
        scrollToTop = ScrollToTop(scope, { windows },
            canRun = { IslandBus.screenOn.value && !IslandBus.locked.value && !IslandBus.keyguard.value &&
                keyguard?.isKeyguardLocked == false && getSystemService(PowerManager::class.java)?.isInteractive == true },
            isExcluded = { pkg, cls -> pkg == packageName || pkg == "com.android.systemui" || isKeyboard(pkg, cls) },
            report = { result ->
                val message = when (result) {
                    ScrollTopResult.UNSUPPORTED -> tr("На этом экране нет доступной прокрутки вверх", "No supported upward scroll action on this screen")
                    ScrollTopResult.LIMIT_REACHED -> tr("Прокрутка остановлена. Повторите жест, чтобы продолжить.", "Scrolling stopped. Repeat the gesture to continue.")
                    else -> null
                }
                if (message != null) Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            })
        alarmMonitor = AlarmMonitor(this).also { runCatching { it.start() } }
        scope.launch {
            SettingsRepo.state.map { it.alarmDisplayOffset }.distinctUntilChanged().drop(1).collect {
                alarmMonitor?.onWake()
            }
        }
        scope.launch {
            ExtrasRepo.state.map { it.alarmIconSeconds }.distinctUntilChanged().drop(1).collect {
                val hidden = IslandBus.hiddenAlarm.value
                if (hidden?.timeoutSeconds != null) IslandBus.hiddenAlarm.compareAndSet(hidden, null)
            }
        }
        scope.launch {
            ExtrasRepo.state.map { it.needsShadeState to it.pinnedGoogleScore }
                .distinctUntilChanged().drop(1).collect { applyCurrentSettings() }
        }
        scope.watchPinnedScore {
            if (keyguard?.isKeyguardLocked != false || !IslandBus.screenOn.value || IslandBus.locked.value) null
            else withWindowSnapshot { openWindows ->
                val dm = resources.displayMetrics
                openWindows.asSequence().mapNotNull { readScoreWindow(it, dm.widthPixels, dm.heightPixels) }.singleOrNull()
            }
        }
        WeatherRepo.start(this, scope)
        IslandBus.serviceRunning.value = windowsReady()
        faceUnlock = com.akira.island.face.FaceUnlockController(this, scope).also { it.start() }
        networkRateMonitor = NetworkRates.monitor().also { it.start(scope) }

        // Входящий смахнули — он скрыт, пока звонит; перестал звонить — следующий входящий снова в острове.
        // Здесь, а не в острове: пока остров спрятан, он не рисуется и ничего бы не сбросил
        scope.launch {
            IslandBus.calls.map { calls -> calls.values.any { it.incoming } }.distinctUntilChanged()
                .collect { ringing -> if (!ringing) IslandBus.callHidden.value = false }
        }

        // То, что умеет только служба: скриншот, блокировка, выключение и прокрутка по жесту
        scope.launch {
            IslandBus.commands.collect { cmd ->
                when (cmd) {
                    ServiceCommand.SCREENSHOT -> screenshotWithoutIsland()
                    ServiceCommand.LOCK -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                    ServiceCommand.TURN_OFF -> disableSelf()
                    ServiceCommand.SCROLL_TOP -> scrollToTop?.request()
                }
            }
        }

        // Only the active editor needs a focusable overlay window.
        scope.launch {
            combine(IslandBus.reply, IslandBus.clockInput) { reply, field -> reply != null || field != null }
                .distinctUntilChanged().collect { editing ->
                    keyboardSeen = false
                    inputSince = SystemClock.elapsedRealtime()
                    setInputFocus(editing)
                }
        }
        // Звонит таймер, будильник «Часов» или входящий вызов: экран включается и не гаснет, пока звонит
        scope.launch {
            combine(IslandBus.timer, IslandBus.calls, IslandBus.ringingAlarms, IslandBus.screenOn) { t, calls, alarms, on ->
                (t?.ringing == true || calls.values.any { it.incoming } || alarms.isNotEmpty()) to on
            }.distinctUntilChanged().collect { (alert, on) -> onAlert(alert, on) }
        }
        // Экран погас — дальше будет экран блокировки, ждём его ухода; оплаты телефоном уже не будет
        scope.launch {
            IslandBus.screenOn.collect {
                applyCurrentSettings()
                if (it) {
                    alarmMonitor?.onWake()
                    KeepAliveService.recoverIfNeeded(this@IslandService)
                } else {
                    releaseMotionRate.run()
                    scrollToTop?.cancel()
                    IslandBus.shadeOpen.value = false
                    keyguardShown = true
                    PayMonitor.clearReady()
                }
            }
        }
        // The listener's own retry handler disappears when Android destroys its service.
        // On wake/re-enable, give the platform its normal bind grace period first.
        scope.launch {
            combine(SettingsRepo.state, IslandBus.screenOn, NotifListener.connection) { s, screen, bound ->
                s.enabled && screen && !bound
            }.distinctUntilChanged().collectLatest { needsListener ->
                if (!needsListener) return@collectLatest
                // The listener's own handler may have disappeared while the screen was on.
                // Share its rate limit and stop as soon as the connection or permission changes.
                repeat(3) { attempt ->
                    delay(if (attempt == 0) 2500L else REBIND_INTERVAL_MS)
                    if (!connected || NotifListener.isConnected ||
                        !com.akira.island.ui.Perms.notifications(this@IslandService)) return@collectLatest
                    NotifListener.requestReconnect(this@IslandService)
                }
            }
        }
        // Телефон заблокировали — отвечать с экрана блокировки нельзя
        scope.launch { IslandBus.locked.collect { if (it) { endTextInput(); scrollToTop?.cancel() } } }
        scope.launch { IslandBus.keyguard.collect { if (it) scrollToTop?.cancel() } }

        // Новая версия на GitHub: проверка сама ограничена разом в 3 часа, здесь только будим её
        scope.launch {
            while (isActive) {
                if (IslandBus.screenOn.value) UpdateChecker.check(this@IslandService, force = false, announce = true)
                delay(60 * 60 * 1000L)
            }
        }

        // Датчик не нужен при выключенном экране, статичных эффектах и экономии заряда.
        scope.launch {
            combine(SettingsRepo.state, IslandBus.screenOn, IslandBus.powerSave) { saved, on, saving ->
                val s = saved.forPowerSave(saving)
                s.liquidGlass && s.enabled && !s.reduceEffects && on
            }
                .distinctUntilChanged()
                .collect { refreshTilt() }
        }

        scope.launch {
            combine(SettingsRepo.state, IslandBus.landscape, IslandBus.offSchedule, IslandBus.keyguard, IslandBus.displayRotation) { s, land, _, kg, rot ->
                Placement(s, land, kg, rot)
            }.collect { p -> applySettings(p.s, p.landscape, p.keyguard, p.rotation) }
        }

        scope.launch {
            IslandBus.chrono.map { items -> items.values.any { it.screenRecording } }
                .distinctUntilChanged().collect { applyCurrentSettings() }
        }

        // «По расписанию»: проверяем ровно на границах часов и со включением экрана (пока телефон спит, ожидание стоит)
        scope.launch {
            val schedule = SettingsRepo.state.map { Triple(it.scheduleOn, it.scheduleFrom, it.scheduleTo) to it.hideOnAod }
                .distinctUntilChanged()
            combine(schedule, IslandBus.screenOn, IslandBus.displayState, IslandBus.screenWakeRevision) { (hours, hideOnAod), on, state, wake ->
                Triple(hours, wake, shouldUpdateDeadlines(on, state, hideOnAod))
            }.distinctUntilChanged()
                .collectLatest { (hours, _, updateDeadlines) ->
                    if (!updateDeadlines) return@collectLatest
                    val (on) = hours
                    while (true) {
                        val now = Calendar.getInstance()
                        IslandBus.offSchedule.value = !SettingsRepo.current.inSchedule(now.get(Calendar.HOUR_OF_DAY))
                        if (!on) break
                        val next = (now.clone() as Calendar).apply {
                            add(Calendar.HOUR_OF_DAY, 1)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        delay(next.timeInMillis - now.timeInMillis + 500)
                    }
                }
        }

        // Обновились — один раз карточка «Обновлено», как в ролике (первая установка молчит)
        val version = UpdateChecker.currentVersion(this)
        val seen = SettingsRepo.current.islandVersion
        if (seen != version) {
            if (seen.isNotEmpty() && SettingsRepo.current.autoUpdateCheck) {
                IslandBus.post(UpdateChecker.updatedNotice(this, version))
            }
            SettingsRepo.update { copy(islandVersion = version) }
        }

        // Пасхалка: та самая песня играет — остров празднует (эффектам хватает высоты окна)
        Egg.watch(this, scope)
    }

    private var attachWindows: (() -> Unit)? = null
    private var attachJob: kotlinx.coroutines.Job? = null

    private fun createWindows() {
        backdropClosed = false
        val compose = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                IslandTheme {
                    LangScope {
                        // «У камеры» в альбомной ориентации: остров повёрнут к краю с камерой, как будто экран не поворачивали
                        val rotation by IslandBus.contentRotation.collectAsState()
                        Rotated(rotation) {
                            IslandOverlay(
                                // До целых пикселей: доли пикселя в конце пружины не двигают окна
                                onBodyBounds = { r -> val q = r.snapped(); if (q != body) { body = q; onBoundsChanged() } },
                                onBubbleBounds = { r -> val q = r.snapped(); if (q != bubble) { bubble = q; onBoundsChanged() } },
                                onBannerBounds = { r -> val q = r.snapped(); if (q != banner) { banner = q; scheduleTouchWindow() } },
                                onBannerSampler = { sampler ->
                                    bannerSampler = sampler
                                    scheduleBackdrop()
                                },
                                onIslandVisible = { shown ->
                                    islandVisible = shown
                                    refreshTilt()
                                },
                                onIdleNetworkVisible = { NetworkRates.idleVisible.value = it },
                                rotation = rotation,
                                onCircleSampler = { third, sampler ->
                                    if (third) thirdSampler = sampler else circleSampler = sampler
                                    scheduleBackdrop()
                                },
                                onBackdropSampler = { sampler ->
                                    backdropSampler = sampler
                                    if (sampler == null) backdropGeometry = null
                                    scheduleBackdrop()
                                },
                                onBackdropShape = { geometry ->
                                    if (backdropGeometry != geometry) {
                                        backdropGeometry = geometry
                                        // Already in pre-draw. Do not schedule another frame.
                                        backdropPending = true
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
        val drawRoot = object : FrameLayout(this) {
            // Пока вводят ответ, окно острова в фокусе и «Назад» приходит сюда: закрываем ввод, а не глотаем жест
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && editingText) {
                    if (event.action == KeyEvent.ACTION_UP) endTextInput()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }
        drawRoot.addView(compose)
        drawRoot.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> scheduleTouchWindow() }
        val beforeDraw = android.view.ViewTreeObserver.OnPreDrawListener {
            // Sample animated graphics-layer transforms even when content itself is cached.
            backdropSampler?.invoke()
            if (circleSampler != null || thirdSampler != null || !circleArea.isEmpty || !thirdArea.isEmpty) {
                val second = circleSampler?.invoke() ?: Rect.Zero
                val third = thirdSampler?.invoke() ?: Rect.Zero
                if (second != circleArea || third != thirdArea) {
                    circleArea = second
                    thirdArea = third
                    backdropPending = true
                }
            }
            // The liquid banner can outlive the capsule and changes shape before it accepts taps.
            // Its sampler already returns window coordinates, including camera-side rotation.
            if (!backdropClosed && (bannerSampler != null || !bannerArea.isEmpty)) {
                val next = bannerSampler?.invoke()?.let(::bannerBlurArea) ?: Rect.Zero
                if (next != bannerArea) {
                    val visibilityChanged = bannerArea.isEmpty != next.isEmpty
                    bannerArea = next
                    if (visibilityChanged) refreshTilt()
                    backdropPending = true
                }
            }
            // Layout has supplied the current bounds; prepare the material before foreground draw.
            if (backdropPending) backdropUpdate.run()
            // Forward taps against this layout, not the previous animation frame.
            if (touchPending) {
                drawRoot.removeCallbacks(touchUpdate)
                handler.removeCallbacks(touchUpdate)
                touchUpdate.run()
            }
            true
        }
        owner.create()
        owner.attach(drawRoot)
        placeDisplayWindow(SettingsRepo.current, IslandBus.contentRotation.value)
        val touchRoot = TouchRoot(this, { display }, ::onOutsideTouch)
        val attachment = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                if (view === drawRoot) view.viewTreeObserver.addOnPreDrawListener(beforeDraw)
                if (connected && windowsReady()) {
                    IslandBus.serviceRunning.value = true
                    scheduleTouchWindow()
                    drawRoot.postInvalidateOnAnimation()
                }
            }

            override fun onViewDetachedFromWindow(view: View) {
                if (view === drawRoot && view.viewTreeObserver.isAlive) {
                    view.viewTreeObserver.removeOnPreDrawListener(beforeDraw)
                }
                if (!connected || (view !== display && view !== touch)) return
                IslandBus.serviceRunning.value = false
                if (view === drawRoot) {
                    display = null
                    drawRoot.removeCallbacks(touchUpdate)
                    touchPending = false
                    body = Rect.Zero
                    bubble = Rect.Zero
                    banner = Rect.Zero
                    updateTouchWindow()
                    hideBackdrops()
                } else touch = null
                // Wait for WindowManager to finish removing the old root.
                handler.post {
                    if (connected && IslandBus.screenOn.value && SettingsRepo.current.enabled) attachWindows?.invoke()
                }
            }
        }
        drawRoot.addOnAttachStateChangeListener(attachment)
        touchRoot.addOnAttachStateChangeListener(attachment)
        // The accessibility token may be temporarily unavailable during a reconnect.
        // Attach each root once, retrying only failed attachments.
        attachWindows = {
            attachJob?.cancel()
            attachJob = scope.launch {
                var attempt = 0
                while (isActive && connected) {
                    val wait = windowRetryDelayMs(attempt++)
                    if (wait != 0L) {
                        delay(wait)
                        if (!IslandBus.screenOn.value || !SettingsRepo.current.enabled) return@launch
                    }
                    val manager = wm ?: return@launch
                    // Reuse a still-attached root. addView returning successfully does
                    // not mean that Android completed the first traversal.
                    fun ensureAttached(root: View, params: WindowManager.LayoutParams): Boolean {
                        if (root.isAttachedToWindow) return true
                        if (root.parent != null) return true // waiting for an attach/detach callback
                        return runCatching { manager.addView(root, params) }.isSuccess
                    }
                    if (display == null && ensureAttached(drawRoot, displayParams)) {
                        display = drawRoot
                        applyCurrentSettings()
                    }
                    if (display != null && touch == null && ensureAttached(touchRoot, touchParams)) touch = touchRoot
                    if (windowsReady()) {
                        IslandBus.serviceRunning.value = true
                        scheduleTouchWindow()
                        return@launch
                    }
                    if (display?.parent == null && !drawRoot.isAttachedToWindow) display = null
                    if (touch?.parent == null && !touchRoot.isAttachedToWindow) touch = null
                }
            }
        }
        attachWindows?.invoke()
        scope.launch {
            combine(SettingsRepo.state, IslandBus.screenOn) { settings, on -> settings.enabled && on }
                .distinctUntilChanged().collectLatest { active ->
                    if (!active) {
                        attachJob?.cancel()
                        return@collectLatest
                    }
                    if ((display == null || touch == null) && attachJob?.isActive != true) attachWindows?.invoke()
                    // Check soon after wake/re-enable, then leave the normal idle interval alone.
                    delay(1_500)
                    while (connected && isActive) {
                        KeepAliveService.recoverIfNeeded(this@IslandService)
                        if (attachJob?.isActive != true) {
                            if (display?.let { !it.isAttachedToWindow && it.parent == null } == true) display = null
                            if (touch?.let { !it.isAttachedToWindow && it.parent == null } == true) touch = null
                            if (!windowsReady()) {
                                IslandBus.serviceRunning.value = false
                                attachWindows?.invoke()
                            }
                        }
                        delay(60_000)
                    }
                }
        }
        scope.launch {
            ExtrasRepo.state.map { it.cardLooks }.distinctUntilChanged().collect { scheduleBackdrop() }
        }
        scope.launch {
            combine(SettingsRepo.state, IslandBus.expanded, IslandBus.screenOn, IslandBus.powerSave, IslandBus.locked) {
                    _, _, _, _, _ -> Unit
            }.collect { scheduleBackdrop() }
        }
    }

    /**
     * Касание мимо раскрытого острова сворачивает его, если не включено сохранение карточки.
     * Касание мимо поля ответа закрывает ввод по прежнему правилу клавиатуры.
     * Нажатия на клавиатуру тоже приходят сюда как «мимо» (она — отдельное окно), а где именно
     * коснулись, система не сообщает. Поэтому, пока клавиатура на экране, ввод не закрываем:
     * его закрывает «Назад» (клавиатура прячется) или смахивание плашки вверх.
     */
    private fun onOutsideTouch() {
        val replyOpen = editingText
        when (com.akira.island.core.outsideTouchDecision(IslandBus.expanded.value, IslandBus.messageDetail.value,
            replyOpen, replyOpen && keyboardShown(), SettingsRepo.current.keepExpandedOnOutsideTouch)) {
            com.akira.island.core.OutsideTouchDecision.KEEP -> Unit
            com.akira.island.core.OutsideTouchDecision.CLOSE_REPLY -> endTextInput()
            com.akira.island.core.OutsideTouchDecision.COLLAPSE -> {
                IslandBus.messageDetail.value = false
                Controls.collapse()
            }
        }
    }

    /** Видна ли клавиатура. Если список окон недоступен, считаем, что видна, — так ввод не оборвётся. */
    private fun keyboardShown(): Boolean = withWindowSnapshot { keyboardShown(it) }

    private fun keyboardShown(openWindows: List<AccessibilityWindowInfo>): Boolean = runCatching {
        openWindows.isEmpty() || openWindows.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
    }.getOrDefault(true)

    private val releaseMotionRate = Runnable { setMotionRate(0f) }

    private fun requestMotionRate() {
        val s = SettingsRepo.current
        if (Build.VERSION.SDK_INT < 30 || !visible || !IslandBus.screenOn.value || IslandBus.powerSave.value ||
            (s.collapseOnShade && IslandBus.shadeOpen.value) ||
            s.fxRate != com.akira.island.data.FxRate.MAX || s.reduceEffects ||
            s.expandStyle == com.akira.island.data.ExpandStyle.INSTANT) return
        if (displayParams.preferredRefreshRate == 0f) {
            val screen = display?.display ?: return
            val mode = screen.mode
            // Android 11 has no alternativeRefreshRates. Stay at the current resolution
            // and express a preference only, never force a particular display mode.
            val rates = if (Build.VERSION.SDK_INT >= 31) mode.alternativeRefreshRates
                else screen.supportedModes.filter {
                    it.physicalWidth == mode.physicalWidth && it.physicalHeight == mode.physicalHeight
                }.map { it.refreshRate }.toFloatArray()
            val rate = transitionRate(mode.refreshRate, rates)
            if (rate == 0f) return
            setMotionRate(rate)
        }
        handler.removeCallbacks(releaseMotionRate)
        handler.postDelayed(releaseMotionRate, 800L)
    }

    private fun setMotionRate(rate: Float) {
        if (displayParams.preferredRefreshRate == rate) return
        displayParams.preferredRefreshRate = rate
        display?.let { view -> runCatching { wm?.updateViewLayout(view, displayParams) } }
    }

    private fun applyCurrentSettings() {
        applySettings(SettingsRepo.current, IslandBus.landscape.value,
            IslandBus.keyguard.value, IslandBus.displayRotation.value)
        scheduleBackdrop()
    }

    private fun hideBackdrops() {
        backdrop?.hide()
        bubbleBackdrop?.hide()
        thirdBackdrop?.hide()
        bannerBackdrop?.hide()
    }

    private fun closeBackdrops() {
        backdrop?.close(); backdrop = null
        bubbleBackdrop?.close(); bubbleBackdrop = null
        thirdBackdrop?.close(); thirdBackdrop = null
        bannerBackdrop?.close(); bannerBackdrop = null
    }

    private fun scheduleBackdrop() {
        if (backdropClosed || Build.VERSION.SDK_INT < 31) return
        val s = SettingsRepo.current
        if (!s.usesBackdropBlur) {
            closeBackdrops()
            return
        }
        if (!s.enabled || !visible || !IslandBus.screenOn.value || IslandBus.locked.value ||
            IslandBus.powerSave.value || s.reduceEffects) {
            hideBackdrops()
            return
        }
        // An earlier draw may have set pending without scheduling another frame.
        // Invalidate even when geometry is unchanged (material or density switch).
        backdropPending = true
        val view = display
        if (view?.isAttachedToWindow == true) view.postInvalidateOnAnimation()
        else handler.post(backdropUpdate)
    }

    private fun updateBackdrop() {
        val s = SettingsRepo.current
        val geometry = backdropGeometry
        val allowed = backdropAllowed(s.usesBackdropBlur, s.enabled, visible && display?.alpha == 1f,
            IslandBus.screenOn.value, IslandBus.locked.value, IslandBus.powerSave.value, s.reduceEffects,
            geometry?.usable == true || !bannerArea.isEmpty)
        if (!allowed || Build.VERSION.SDK_INT < 31) {
            hideBackdrops()
            return
        }
        val view = display ?: return
        val area = bannerArea
        if (!area.isEmpty && s.glassBlurStrength > 0 &&
            backdropTransmits(s, card = true, look = ExtrasRepo.state.value.cardLooks[CardKind.MESSAGE.name])) {
            val layer = bannerBackdrop ?: IslandBackdropBlur(this, view).also { bannerBackdrop = it }
            layer.update(android.graphics.Rect(area.left.toInt(), area.top.toInt(), area.right.toInt(), area.bottom.toInt()),
                bannerBlurRadius(area, resources.displayMetrics.density), true, strengthPercent = s.glassBlurStrength)
        } else bannerBackdrop?.hide()
        if (geometry?.usable == true && backdropTransmits(s, geometry.card, geometry.look) && !body.isEmpty && !geometry.area.isEmpty) {
            val layer = backdrop ?: IslandBackdropBlur(this, view).also { backdrop = it }
            layer.update(android.graphics.Rect(ceil(geometry.area.left).toInt(), ceil(geometry.area.top).toInt(),
                floor(geometry.area.right).toInt(), floor(geometry.area.bottom).toInt()), geometry.bottomRadius, true,
                geometry.topRadius, strengthPercent = s.glassBlurStrength)
        } else backdrop?.hide()
        if (geometry?.usable == true && !IslandBus.expanded.value && !bubble.isEmpty && backdropTransmits(s, card = false)) {
            fun renderCircle(blur: IslandBackdropBlur?, bounds: Rect): IslandBackdropBlur? {
                if (bounds.isEmpty) {
                    blur?.hide()
                    return blur
                }
                val layer = blur ?: IslandBackdropBlur(this, view)
                layer.update(android.graphics.Rect(ceil(bounds.left).toInt(), ceil(bounds.top).toInt(),
                    floor(bounds.right).toInt(), floor(bounds.bottom).toInt()), minOf(bounds.width, bounds.height) / 2f,
                    true, strengthPercent = s.glassBlurStrength)
                return layer
            }
            bubbleBackdrop = renderCircle(bubbleBackdrop, circleArea)
            thirdBackdrop = renderCircle(thirdBackdrop, thirdArea)
        } else {
            bubbleBackdrop?.hide()
            thirdBackdrop?.hide()
        }
    }

    private fun isAmbientDisplay(): Boolean {
        val state = IslandBus.displayState.value
        return !IslandBus.screenOn.value || state == Display.STATE_DOZE || state == Display.STATE_DOZE_SUSPEND || state == Display.STATE_OFF
    }

    private fun applySettings(s: IslandSettings, landscape: Boolean, keyguard: Boolean, rotation: Int) {
        IslandType.apply(this, s)
        // Read SystemUI panel identifiers only for features that react to the notification shade.
        val checkShade = s.watchShade
        if (!checkShade) IslandBus.shadeOpen.value = false
        serviceInfo?.let { info ->
            val needIds = checkShade || (s.autoScores && ExtrasRepo.state.value.pinnedGoogleScore)
            val wanted = if (needIds) info.flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                else info.flags and AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS.inv()
            if (wanted != info.flags) {
                info.flags = wanted
                runCatching { serviceInfo = info }
            }
        }
        visible = s.enabled && !(s.hideWhileRecording && IslandBus.chrono.value.values.any { it.screenRecording }) &&
            !(landscape && s.landscape == LandscapeMode.HIDE) && !IslandBus.offSchedule.value &&
            !(keyguard && s.lockScreen == LockScreenMode.HIDE) && !(s.hideOnAod && isAmbientDisplay())
        // «У камеры»: в альбомной ориентации остров повёрнут к краю с камерой; иначе — как обычно, сверху
        val turn = if (landscape && s.landscape == LandscapeMode.CAMERA) rotation else 0
        IslandBus.contentRotation.value = turn
        IslandBus.overlayVisible.value = visible
        display?.visibility = if (visible) View.VISIBLE else View.GONE
        // Остров спрятан — выключен, вне расписания, на экране блокировки или в повороте (скажем, смотрят видео):
        // Compose в его окне не рисует и не просыпается ради анимаций и эквалайзера, пока остров снова не покажется.
        // С погашенным экраном так не делаем: включили экран — остров сразу показывает то, что есть сейчас,
        // а украшения и без того ждут экрана
        owner.setActive(visible)
        refreshTilt()
        if (!visible) Controls.collapse()
        if (placeDisplayWindow(s, turn)) display?.let { v -> runCatching { wm?.updateViewLayout(v, displayParams) } }
        updateTouchWindow()
    }

    /**
     * Где окно острова: обычно — полоса сверху во всю ширину, высотой с раскрытый остров; «У камеры»
     * в альбомной ориентации — такая же полоса вдоль края с камерой. Возвращает true, если что-то поменялось.
     */
    private fun placeDisplayWindow(s: IslandSettings, rotation: Int): Boolean {
        val band = dp(windowBandDp(s))
        val offsetDp = s.topOffsetDp - ISLAND_PAD_DP
        val offset = if (offsetDp % 1f == 0f) dp(offsetDp.toInt()) else
            kotlin.math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, offsetDp, resources.displayMetrics)).toInt()
        val p = displayParams
        val oldW = p.width
        val oldH = p.height
        val oldX = p.x
        val oldY = p.y
        val oldGravity = p.gravity
        if (rotation == 0) {
            p.width = WindowManager.LayoutParams.MATCH_PARENT
            p.height = band
            p.gravity = Gravity.TOP or Gravity.START
            p.x = 0
            p.y = offset
        } else {
            p.width = band
            p.height = WindowManager.LayoutParams.MATCH_PARENT
            p.gravity = (if (rotation < 0) Gravity.LEFT else Gravity.RIGHT) or Gravity.TOP
            p.x = offset
            p.y = 0
        }
        return oldW != p.width || oldH != p.height || oldX != p.x || oldY != p.y || oldGravity != p.gravity
    }

    /** Поворот экрана: камера слева (90°) — остров повёрнут на −90°, камера справа (270°) — на 90°. */
    private fun readDisplayState() {
        val current = runCatching { displays?.getDisplay(Display.DEFAULT_DISPLAY) }.getOrNull()
        IslandBus.displayState.value = current?.state ?: Display.STATE_UNKNOWN
        val rotation = current?.rotation ?: Surface.ROTATION_0
        screenRotation = rotation
        IslandBus.displayRotation.value = when (rotation) {
            Surface.ROTATION_90 -> -90
            Surface.ROTATION_270 -> 90
            else -> 0
        }
    }

    /**
     * Скриншот без острова. Системный скриншот кнопками острову не подвластен: Android не даёт прятать
     * наложение от него. Поэтому снимок делает сам остров: окно становится прозрачным, через кадр-другой
     * Android снимает экран уже без него, потом остров возвращается.
     */
    private fun screenshotWithoutIsland() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        Controls.collapse()
        hideBackdrops()
        val view = display ?: return
        view.alpha = 0f
        handler.removeCallbacks(shoot)
        handler.removeCallbacks(showAgain)
        handler.postDelayed(shoot, 250)
        handler.postDelayed(showAgain, 1_600)
    }

    private fun onBoundsChanged() {
        // Bounds are delivered by Compose during layout. Pre-draw will consume them this frame.
        if (SettingsRepo.current.usesBackdropBlur) backdropPending = true
        scheduleTouchWindow()
    }

    private fun scheduleTouchWindow() {
        if (touchPending) return
        touchPending = true
        val view = display
        if (view?.isAttachedToWindow == true) view.postOnAnimation(touchUpdate)
        else handler.post(touchUpdate)
    }

    private val touchOrigin = IntArray(2)
    private var touchUpdateFailed = false
    private var bannerUpdateFailed = false

    private fun updateTouchWindow() {
        val view = touch ?: return
        val area = when {
            body.isEmpty -> bubble
            bubble.isEmpty -> body
            else -> Rect(
                minOf(body.left, bubble.left), minOf(body.top, bubble.top),
                maxOf(body.right, bubble.right), maxOf(body.bottom, bubble.bottom),
            )
        }
        val origin = touchOrigin
        display?.getLocationOnScreen(origin)
        updateBannerTouch(origin)
        val left = origin[0] + floor(area.left).toInt()
        val right = origin[0] + ceil(area.right).toInt()
        val bottom = origin[1] + ceil(area.bottom).toInt()
        val top = maxOf(origin[1] + floor(area.top).toInt(), if (IslandBus.contentRotation.value == 0) dp(STATUS_BAR_SWIPE_DP) else 0)
        val usable = visible && IslandBus.screenOn.value && !shadeBlocksTouch && !area.isEmpty && bottom > top && right > left
        val x = if (usable) left else -10
        val y = if (usable) top else -10
        val w = if (usable) right - left else 1
        val h = if (usable) bottom - top else 1
        val flags = if (usable) touchParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        else touchParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        if (!touchUpdateFailed && touchParams.x == x && touchParams.y == y && touchParams.width == w && touchParams.height == h &&
            touchParams.flags == flags
        ) return
        touchParams.x = x
        touchParams.y = y
        touchParams.width = w
        touchParams.height = h
        touchParams.flags = flags
        // A transient WindowManager failure must not make these coordinates
        // look applied. Retry once next frame, then wait for a real layout change.
        val retry = !touchUpdateFailed
        touchUpdateFailed = runCatching { wm?.updateViewLayout(view, touchParams) }.isFailure
        if (connected && retry && touchUpdateFailed) scheduleTouchWindow()
    }

    private val shadeBlocksTouch get() = SettingsRepo.current.collapseOnShade && IslandBus.shadeOpen.value

    // Keep the gap beside the neck and the status bar transparent to input.
    // The forwarding view exists only once the visible card reaches its hit bounds.
    private fun updateBannerTouch(origin: IntArray) {
        if (banner.isEmpty || !visible || !IslandBus.screenOn.value || shadeBlocksTouch) {
            bannerTouch?.let { runCatching { wm?.removeViewImmediate(it) } }
            bannerTouch = null
            bannerUpdateFailed = false
            return
        }
        val p = bannerParams
        val x = origin[0] + banner.left.toInt()
        val y = origin[1] + banner.top.toInt()
        val w = banner.width.toInt()
        val h = banner.height.toInt()
        if (!bannerUpdateFailed && bannerTouch != null && x == p.x && y == p.y && w == p.width && h == p.height) return
        p.x = x
        p.y = y
        p.width = w
        p.height = h
        p.flags = p.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        val manager = wm ?: return
        val view = bannerTouch
        val retry = !bannerUpdateFailed
        bannerUpdateFailed = runCatching {
            if (view == null) {
                val root = TouchRoot(this, { display }) {}
                manager.addView(root, p)
                bannerTouch = root
            } else manager.updateViewLayout(view, p)
        }.isFailure
        if (connected && retry && bannerUpdateFailed) scheduleTouchWindow()
    }

    private fun refreshTilt() {
        val s = SettingsRepo.current.forPowerSave(IslandBus.powerSave.value)
        setTiltEnabled(visible && (islandVisible || !bannerArea.isEmpty) && s.liquidGlass && s.enabled &&
            !s.reduceEffects && IslandBus.screenOn.value)
    }

    private fun setTiltEnabled(on: Boolean) {
        if (on == tiltOn) return
        tiltOn = on
        val sm = getSystemService(SensorManager::class.java) ?: return
        if (on) {
            val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
            sm.registerListener(tiltListener, sensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sm.unregisterListener(tiltListener)
            tiltFilter.reset()
            IslandBus.glassTilt.value = GlassTilt.Zero
        }
    }

    private val editingText get() = IslandBus.reply.value != null || IslandBus.clockInput.value != null

    private fun endTextInput() {
        IslandBus.reply.value = null
        IslandBus.clockInput.value = null
    }

    private fun setInputFocus(on: Boolean) {
        val view = display ?: return
        val flag = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        val flags = if (on) displayParams.flags and flag.inv() else displayParams.flags or flag
        if (flags == displayParams.flags) return
        displayParams.flags = flags
        displayParams.softInputMode = if (on) WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        else WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED
        runCatching { wm?.updateViewLayout(view, displayParams) }
    }

    /**
     * Звонит таймер или идёт входящий вызов — экран включается и не гаснет. Если его выключили кнопкой
     * питания, пока звонит, остров больше не включает его до следующего звонка.
     */
    private fun onAlert(alert: Boolean, screenOn: Boolean) {
        if (!alert) {
            wakeBlocked = false
        } else if (alerting && lastScreenOn && !screenOn) {
            wakeBlocked = true
        }
        // Настройка «Включать экран» выключена — остров экран не трогает
        val wake = SettingsRepo.current.wakeForAlerts
        if (wake && alert && !alerting && !screenOn) ScreenWaker.wake(this, scope) { alerting && !wakeBlocked }
        alerting = alert
        lastScreenOn = screenOn
        setAlarmScreen(keepOn = wake && alert, turnOn = wake && alert && !wakeBlocked)
    }

    /**
     * Флаг «включить экран» у окна без Activity система выполняет при каждой его перекладке, если экран
     * погашен, — так остров будит телефон сам. «Не гасить экран» держит его включённым, пока звонит.
     */
    @Suppress("DEPRECATION")
    private fun setAlarmScreen(keepOn: Boolean, turnOn: Boolean) {
        val view = display ?: return
        val mask = WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        var flags = displayParams.flags and mask.inv()
        if (keepOn) flags = flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        if (turnOn) flags = flags or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        if (flags == displayParams.flags) return
        displayParams.flags = flags
        runCatching { wm?.updateViewLayout(view, displayParams) }
    }

    /**
     * Высота окна острова: раскрытый остров, карточка уведомления и список истории помещаются с запасом,
     * а с крупным текстом из «Оформления» — ещё выше.
     */
    private fun windowBandDp(s: IslandSettings): Int = maxOf(
        (WINDOW_BAND_DP * maxOf(1f, s.contentScale / 100f)).toInt(),
        s.expandedMaxHeight.coerceIn(180, 480) + 2 * ISLAND_PAD_DP,
    ) + if (s.expandBelowStatusBar) 96 else 0

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        scrollToTop?.onAccessibilityEvent(event)
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> onWindowsChanged(event)
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> onWindowState(event)
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                clockReader?.onContentChanged(event)
                payReader?.onContentChanged(event)
            }
            AccessibilityEvent.TYPE_VIEW_CLICKED -> clockReader?.onClicked(event)
        }
    }

    /**
     * Пока открыты «Часы» или кошелёк, службе нужны изменения их экрана и нажатия — так таймер в острове
     * появляется сразу, а «Оплачено» — как только кошелёк показал сумму. В остальное время эти события
     * выключены: их много, а остров они не касаются.
     */
    private fun setScreenEvents(on: Boolean) {
        if (on == screenEvents) return
        screenEvents = on
        val info = serviceInfo ?: return
        val extra = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or AccessibilityEvent.TYPE_VIEW_CLICKED
        info.eventTypes = if (on) info.eventTypes or extra else info.eventTypes and extra.inv()
        runCatching { serviceInfo = info }
    }

    /**
     * Best effort from the accessible SystemUI tree. Never mistake the lock screen, keyboard or a
     * generic full-screen system window for the shade; OEMs without exposed panel IDs stay unchanged.
     */
    private val shadeVisibility = ShadeVisibility()
    private var shadeScanPending = false
    private var lastShadeScan = -80L
    private val trailingShadeScan = Runnable {
        shadeScanPending = false
        if (connected && IslandBus.screenOn.value) {
            val s = SettingsRepo.current
            if (s.watchShade) withWindowSnapshot {
                updateShadeState(it, s.collapseOnShade, trailing = true)
            }
        }
    }

    private fun deferShadeScan(now: Long): Boolean {
        // Window position changes may arrive every frame during a shade drag. Bound
        // SystemUI tree walks, always sampling the final state even on a short drag.
        val interval = if (IslandBus.shadeOpen.value) 100L else 40L
        if (now - lastShadeScan < interval) {
            if (!shadeScanPending) {
                shadeScanPending = true
                handler.postAtTime(trailingShadeScan, lastShadeScan + interval)
            }
            return true
        }
        return false
    }

    private fun updateShadeState(openWindows: List<AccessibilityWindowInfo>, collapseOnShade: Boolean, trailing: Boolean = false) {
        val now = SystemClock.uptimeMillis()
        if (!trailing && deferShadeScan(now)) return
        handler.removeCallbacks(trailingShadeScan)
        shadeScanPending = false
        lastShadeScan = now
        if (!IslandBus.screenOn.value || keyguard?.isKeyguardLocked == true) {
            setShadeOpen(false, collapseOnShade)
            return
        }
        val detected = runCatching { openWindows.any(::isShadeWindow) }.getOrDefault(false)
        val open = shadeVisibility.sample(IslandBus.shadeOpen.value, detected)
        if (shadeVisibility.confirmingClose) deferShadeScan(now)
        setShadeOpen(open, collapseOnShade)
    }

    private fun setShadeOpen(open: Boolean, collapseOnShade: Boolean) {
        if (open != IslandBus.shadeOpen.value) {
            scheduleTouchWindow()
            IslandBus.shadeOpen.value = open
            if (open && collapseOnShade) {
                endTextInput()
                Controls.collapse()
            }
        }
    }

    @Suppress("DEPRECATION") // Node recycling is still useful on Android 12 and earlier.
    private fun isShadeWindow(window: AccessibilityWindowInfo): Boolean {
        if (window.type != AccessibilityWindowInfo.TYPE_SYSTEM || !(window.isActive || window.isFocused)) return false
        val root = window.root ?: return false
        val pending = java.util.ArrayDeque<AccessibilityNodeInfo>()
        pending.add(root)
        var remaining = 128
        try {
            if (root.packageName?.toString() != "com.android.systemui") return false
            while (pending.isNotEmpty()) {
                val node = pending.removeFirst()
                remaining--
                try {
                    if (node.isVisibleToUser && ShadeDetection.isPanel(node.viewIdResourceName.orEmpty(), node.className?.toString().orEmpty())) {
                        return true
                    }
                    val childLimit = minOf(node.childCount, remaining - pending.size)
                    for (i in 0 until childLimit) node.getChild(i)?.let(pending::add)
                } finally {
                    node.recycle()
                }
            }
            return false
        } finally {
            pending.forEach { it.recycle() }
        }
    }

    @Suppress("DEPRECATION")
    private inline fun <T> withWindowSnapshot(action: (List<AccessibilityWindowInfo>) -> T): T {
        val list = runCatching { windows.orEmpty() }.getOrDefault(emptyList())
        try {
            return action(list)
        } finally {
            list.forEach { it.recycle() }
        }
    }

    /** Пока открыт ввод ответа: клавиатуру спрятали («Назад») — ввод закрывается, как в шторке. */
    private fun onWindowsChanged(event: AccessibilityEvent) {
        if (!IslandBus.screenOn.value) return
        checkUnlock()
        val settings = SettingsRepo.current
        val checkShade = settings.watchShade
        val foregroundChanges = AccessibilityEvent.WINDOWS_CHANGE_ACTIVE or AccessibilityEvent.WINDOWS_CHANGE_FOCUSED or
            AccessibilityEvent.WINDOWS_CHANGE_ADDED or AccessibilityEvent.WINDOWS_CHANGE_REMOVED
        val checkForeground = !IslandBus.keyguard.value && (Build.VERSION.SDK_INT < 28 || event.windowChanges and foregroundChanges != 0)
        // Layout changes from our own touch window also produce WINDOWS_CHANGED.
        // Throttle before fetching the entire window list over Binder, not just its roots.
        if (!checkForeground && !editingText && (!checkShade || deferShadeScan(SystemClock.uptimeMillis()))) return
        withWindowSnapshot { openWindows ->
            if (checkShade) updateShadeState(openWindows, settings.collapseOnShade)
            if (checkForeground) {
                val observed = foregroundWindow(openWindows)
                IslandBus.profilePackage.value = observed?.first
                observed?.let { (pkg, cls) ->
                    if (pkg != IslandBus.foregroundPackage.value) updateForeground(pkg, cls)
                }
            }
            if (!editingText) return
            if (keyboardShown(openWindows)) {
                keyboardSeen = true
            } else if (keyboardSeen && SystemClock.elapsedRealtime() - inputSince > 1000) {
                // Первую секунду не смотрим: клавиатура другого приложения может спрятаться перед нашей
                endTextInput()
            }
        }
    }

    /**
     * Экран блокировки ушёл — разблокировка показывается сразу, не дожидаясь USER_PRESENT. И наоборот:
     * если блокировка включилась позже экрана (блокировка через несколько секунд), замок появится и тогда.
     */
    private fun checkUnlock() {
        if (!keyguardShown && IslandBus.screenOn.value && !IslandBus.keyguard.value && keyguard?.isKeyguardLocked == true) {
            keyguardShown = true
            IslandBus.keyguard.value = true
            IslandBus.locked.value = keyguard?.isDeviceLocked == true
            return
        }
        if (!keyguardShown || !IslandBus.screenOn.value) return
        if (keyguard?.isKeyguardLocked == false) {
            keyguardShown = false
            faceUnlock?.onDevicePresent()
            events?.onUnlocked()
        }
    }

    private fun onWindowState(event: AccessibilityEvent) {
        if (!IslandBus.screenOn.value) return
        val settings = SettingsRepo.current
        // Some SystemUI builds send the panel class before the tree becomes visible.
        if (settings.watchShade && event.packageName?.toString() == "com.android.systemui" &&
            keyguard?.isKeyguardLocked == false && ShadeDetection.isPanel("", event.className?.toString().orEmpty())) {
            shadeVisibility.sample(IslandBus.shadeOpen.value, true)
            setShadeOpen(true, settings.collapseOnShade)
            lastShadeScan = SystemClock.uptimeMillis()
            deferShadeScan(lastShadeScan)
            return
        }
        withWindowSnapshot { openWindows ->
            if (settings.watchShade) updateShadeState(openWindows, settings.collapseOnShade)
            val pkg = event.packageName?.toString() ?: return
            // Шторка, клавиатура и сам остров не меняют «открытое приложение»
            val cls = event.className?.toString().orEmpty()
            if (pkg == "com.android.systemui" || isKeyboard(pkg, cls)) return
            // Окно оплаты из сервисов Google (поднесли телефон к терминалу) — не «открытое приложение»
            if (pkg == PayMonitor.GMS && PayScreenParser.isCredentialWindow(cls)) {
                payReader?.stop()
                PayMonitor.clearReady()
                setScreenEvents(clockReader?.active == true)
                return
            }
            if (pkg == PayMonitor.GMS && PayScreenParser.isGooglePaymentCandidate(cls)) {
                payReader?.onTapAndPay()
                setScreenEvents(true)
                return
            }
            if (pkg == packageName && !cls.endsWith("Activity")) return
            val focused = foregroundWindow(openWindows)
            if (focused == null || pkg == focused.first) updateForeground(pkg, cls)
        }
    }

    private fun foregroundWindow(openWindows: List<AccessibilityWindowInfo>): Pair<String, String>? = runCatching {
        openWindows.asSequence()
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && (it.isActive || it.isFocused) }
            .sortedByDescending { it.isActive }
            .mapNotNull { window ->
                val root = window.root ?: return@mapNotNull null
                val pkg = root.packageName?.toString().orEmpty()
                val cls = root.className?.toString().orEmpty()
                @Suppress("DEPRECATION")
                root.recycle()
                (pkg to cls).takeIf {
                    pkg.isNotBlank() && pkg != "com.android.systemui" && !isKeyboard(pkg, cls) &&
                        !(pkg == PayMonitor.GMS && PayScreenParser.isGooglePaymentCandidate(cls))
                }
            }.firstOrNull()
    }.getOrNull()

    private fun updateForeground(pkg: String, cls: String) {
        // Открыли банк или кошелёк из другого приложения — подсказка оплаты; ушли из него — подсказка уходит
        PayMonitor.onForeground(pkg)
        if (IslandBus.foregroundPackage.value != pkg && pkg != packageName && !PayScreenParser.isCredentialWindow(cls))
            PayMonitor.onAppOpened(this, pkg)
        // Открыт навигатор — читаем с его экрана расстояние и манёвр, ушли из него — перестаём
        navReader?.onForeground(pkg)
        // Открыты «Часы» — читаем с экрана таймер и секундомер (если их уведомления выключены)
        clockReader?.onForeground(pkg)
        // Открыт кошелёк или банк — смотрим, когда он покажет сумму оплаты
        payReader?.onForeground(pkg, cls)
        setScreenEvents(clockReader?.active == true || payReader?.active == true)
        IslandBus.profilePackage.value = pkg
        IslandBus.foregroundPackage.value = pkg
    }

    /**
     * Окно клавиатуры: у всех клавиатур это android.inputmethodservice.SoftInputWindow, на всякий
     * случай сверяемся и со списком включённых клавиатур (обновляется раз в минуту).
     */
    private fun isKeyboard(pkg: String, cls: String): Boolean {
        if (cls.contains("inputmethod", ignoreCase = true)) return true
        val now = SystemClock.elapsedRealtime()
        val snapshot = imeSnapshot
        if (snapshot.checkedAt == 0L || now - snapshot.checkedAt > 60_000) {
            val packages = runCatching {
                getSystemService(InputMethodManager::class.java)?.enabledInputMethodList.orEmpty().map { it.packageName }.toSet()
            }.getOrDefault(emptySet())
            // Accessibility actions also consult this cache from their worker thread.
            imeSnapshot = ImeSnapshot(now, packages)
        }
        return pkg in imeSnapshot.packages
    }

    override fun onInterrupt() { scrollToTop?.cancel() }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        scrollToTop?.cancel()
        IslandBus.landscape.value = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    override fun onDestroy() {
        SettingsRepo.flush()
        com.akira.island.data.ExtrasRepo.flush()
        connected = false
        handler.removeCallbacks(releaseMotionRate)
        handler.removeCallbacks(trailingShadeScan)
        IslandBus.pinnedActivity.value = null
        faceUnlock?.stop(); faceUnlock = null
        IslandBus.overlayVisible.value = false
        NetworkRates.idleVisible.value = false
        networkRateMonitor?.stop(); networkRateMonitor = null
        backdropClosed = true
        backdropSampler = null
        circleSampler = null
        thirdSampler = null
        bannerSampler = null
        bannerArea = Rect.Zero
        display?.removeCallbacks(backdropUpdate)
        backdropPending = false
        handler.removeCallbacks(backdropUpdate)
        closeBackdrops()
        // Остров выключили в спец. возможностях — держать его процесс больше незачем
        stopService(Intent(this, KeepAliveService::class.java))
        handler.removeCallbacks(shoot)
        handler.removeCallbacks(showAgain)
        display?.removeCallbacks(touchUpdate)
        handler.removeCallbacks(touchUpdate)
        runCatching { displays?.unregisterDisplayListener(displayListener) }
        IslandBus.egg.value = false
        setTiltEnabled(false)
        attachJob?.cancel()
        attachWindows = null
        IslandBus.profilePackage.value = null
        IslandBus.serviceRunning.value = false
        IslandBus.displayState.value = Display.STATE_UNKNOWN
        IslandBus.shadeOpen.value = false
        IslandTile.refresh(this)
        events?.stop()
        torch?.stop()
        alarm?.stop()
        calls?.stop()
        navReader?.stop()
        clockReader?.stop()
        payReader?.stop()
        scrollToTop?.cancel()
        ClockControl.reader = null
        alarmMonitor?.stop()
        scope.cancel()
        bannerTouch?.let { runCatching { wm?.removeView(it) } }
        bannerTouch = null
        touch?.let { runCatching { wm?.removeView(it) } }
        display?.let { runCatching { wm?.removeView(it) } }
        touch = null
        display = null
        owner.destroy()
        super.onDestroy()
    }
}

private fun WindowManager.LayoutParams.cutoutAlways() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
}

/** Невидимое окно над островом: пересылает касания в окно рисования. */
@SuppressLint("ViewConstructor")
class TouchRoot(
    context: Context,
    private val target: () -> View?,
    private val onOutside: () -> Unit,
) : View(context) {
    private val origin = IntArray(2)

    init { setWillNotDraw(true) }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onOutside()
            return true
        }
        val view = target() ?: return false
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            IslandBus.automaticActivity.value = null
            if (isAttachedToWindow) requestUnbufferedDispatch(ev)
        }
        view.getLocationOnScreen(origin)
        val copy = MotionEvent.obtain(ev)
        // rawX - x — это левый верхний угол окна касаний на экране
        copy.offsetLocation(ev.rawX - ev.x - origin[0], ev.rawY - ev.y - origin[1])
        try {
            view.dispatchTouchEvent(copy)
        } finally {
            copy.recycle()
        }
        return true
    }
}

/** Высота окна острова без поправки на крупный текст, dp */
private const val WINDOW_BAND_DP = 480
private const val STATUS_BAR_SWIPE_DP = 8

/** Границы до целых пикселей наружу */
private fun Rect.snapped() = Rect(floor(left), floor(top), ceil(right), ceil(bottom))

/** Что определяет, где и виден ли остров: настройки, поворот, экран блокировки. */
private val com.akira.island.data.ExtraSettings.needsShadeState: Boolean
    get() = autoExpandActivities || autoExpandMessages || alarmIconSeconds > 0

private val IslandSettings.watchShade: Boolean
    get() = collapseOnShade || faceUnlockOnly || ExtrasRepo.state.value.needsShadeState

private data class Placement(val s: IslandSettings, val landscape: Boolean, val keyguard: Boolean, val rotation: Int)

/** Immutable cache shared by the service callbacks and the scroll action worker. */
private data class ImeSnapshot(val checkedAt: Long, val packages: Set<String>)
