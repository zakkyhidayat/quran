package io.zakkyhidayat.quran.reader

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.DpSize
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import kotlinx.coroutines.launch
import io.zakkyhidayat.quran.settings.ReadingMode
import io.zakkyhidayat.quran.settings.icon
import io.zakkyhidayat.quran.settings.labelRes
import io.zakkyhidayat.quran.settings.next
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.res.stringResource
import io.zakkyhidayat.quran.R
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import io.zakkyhidayat.quran.BuildConfig
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.TextStyle
import io.zakkyhidayat.quran.ui.JumpToAyahDialog
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.zakkyhidayat.quran.AppViewModel
import io.zakkyhidayat.quran.data.AyahRef
import io.zakkyhidayat.quran.data.Surah
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import io.zakkyhidayat.quran.data.AyahRange
import io.zakkyhidayat.quran.data.AyahText
import io.zakkyhidayat.quran.data.BookmarkKind
import io.zakkyhidayat.quran.data.DivisionMath
import io.zakkyhidayat.quran.data.DivisionProgress
import io.zakkyhidayat.quran.data.PageLine
import io.zakkyhidayat.quran.data.SunnahReading
import io.zakkyhidayat.quran.settings.AppSettings
import io.zakkyhidayat.quran.settings.CounterMode
import io.zakkyhidayat.quran.ui.AppIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import io.zakkyhidayat.quran.ui.reducedMotion

private const val PAGE_COUNT = 604
// Dua halaman berdampingan (buku terbuka) bila area baca cukup lebar; halaman ganjil di kanan, genap di kiri.
private const val SPREAD_MIN_DP = 800
private val SpreadGap = 16.dp
private val PageMaxWidth = 640.dp
// Margin tidak simetris: kiri rapat ke tepi layar, kanan memberi sedikit ruang.
private val PageEndPadding = 8.dp

// Blok halaman digeser ke luar tepi kiri layar sebesar ini (dan dilebarkan sama besar) supaya margin kiri lebih sempit.
private val PageStartBleed = (-2).dp
// Kertas B5: 176 x 250 mm.
private const val PageHeightOverWidth = 250f / 176f

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReaderScreen(
    vm: AppViewModel,
    settings: AppSettings,
    /** Kembali ke daftar (ponsel); null di layar lebar, karena daftar tampil di samping. */
    onBack: (() -> Unit)?,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSurahInfo: (Int) -> Unit,
) {
    io.zakkyhidayat.quran.ui.KeepScreenOn(settings.keepScreenOn)
    val surahs by vm.surahs.collectAsStateWithLifecycle()
    val pageMeta by vm.pageMeta.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val sheetVisible by vm.sheetVisible.collectAsStateWithLifecycle()
    val detail by vm.detail.collectAsStateWithLifecycle()
    val tafsir by vm.tafsir.collectAsStateWithLifecycle()
    val extras by vm.ayahExtras.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarkStore.bookmarks.collectAsStateWithLifecycle()

    val startPage = remember { (vm.pendingPage.value ?: settings.lastPage).coerceIn(1, PAGE_COUNT) }
    val pagerState = rememberPagerState(initialPage = startPage - 1) { PAGE_COUNT }
    val mode = settings.readingMode
    val listMode = mode != ReadingMode.Mushaf
    // Mode daftar terakhir: saat kembali ke mushaf, lapisan daftar masih memudar dan harus tetap tampil seperti sebelumnya
    // (dulu sempat berubah jadi "terjemahan saja" sepersekian detik).
    var lastListMode by remember { mutableStateOf(if (listMode) mode else ReadingMode.AyahTranslation) }
    if (listMode) lastListMode = mode
    // Mode daftar punya pager sendiri (satu layar = satu halaman mushaf); posisinya disamakan saat berganti mode.
    val listPagerState = rememberPagerState(initialPage = startPage - 1) { PAGE_COUNT }
    // Lebar area baca: di layar lebar ada panel daftar di sampingnya. Dua halaman berdampingan bila cukup lebar.
    val screenDp = LocalConfiguration.current.screenWidthDp
    val readerDp = if (screenDp >= 840) screenDp - 360 else minOf(screenDp, 720)
    val spreadOn = !listMode && readerDp >= SPREAD_MIN_DP
    // Satu pager per buku terbuka: indeks = nomor spread (halaman ganjil dan genapnya).
    // Nomor spread (dua halaman) yang sedang tampil; digeser langsung oleh gestur, tanpa pager.
    var spreadIdx by remember { mutableIntStateOf((startPage - 1) / 2) }
    var turnDir by remember { mutableIntStateOf(0) }   // +1 maju, -1 mundur, 0 diam
    val turn = remember { Animatable(0f) }             // progres membalik halaman 0..1
    var turnWidthPx by remember { mutableFloatStateOf(1f) }
    var touchX by remember { mutableFloatStateOf(0f) }
    val pageRoll = remember { if (android.os.Build.VERSION.SDK_INT >= 33) PageRoll() else null }
    val currentPage by remember(listMode, spreadOn) {
        derivedStateOf {
            when {
                listMode -> listPagerState.currentPage + 1
                spreadOn -> spreadIdx * 2 + 1
                else -> pagerState.currentPage + 1
            }
        }
    }
    // Ayat tujuan di mode daftar (lompat ke ayat, baca terakhir): halaman itu digulir sampai ayatnya terlihat.
    var listTargetAyah by remember { mutableStateOf(vm.selected.value) }
    var listTargetToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(listMode, spreadOn) {
        vm.pendingPage.collect { page ->
            if (page != null) {
                if (listMode) {
                    listTargetAyah = vm.selected.value
                    listTargetToken++
                }
                when {
                    listMode -> listPagerState.scrollToPage(page - 1)
                    spreadOn -> spreadIdx = (page - 1) / 2
                    else -> pagerState.scrollToPage(page - 1)
                }
                vm.pendingPage.value = null
            }
        }
    }
    // Berpindah mode (daftar, satu halaman, dua halaman) tetap di halaman yang sama.
    var prevList by remember { mutableStateOf(listMode) }
    var prevSpread by remember { mutableStateOf(spreadOn) }
    LaunchedEffect(listMode, spreadOn) {
        val pageIdx = when {
            prevList -> listPagerState.currentPage
            prevSpread -> spreadIdx * 2
            else -> pagerState.currentPage
        }
        prevList = listMode
        prevSpread = spreadOn
        when {
            listMode -> listPagerState.scrollToPage(pageIdx)
            spreadOn -> spreadIdx = pageIdx / 2
            else -> pagerState.scrollToPage(pageIdx)
        }
    }
    val prefetchContext = LocalContext.current
    val prefetchPalette = GlyphPalette.of(settings.tajweed, MaterialTheme.colorScheme.background.luminance() < 0.5f)
    LaunchedEffect(prefetchPalette) {
        snapshotFlow { currentPage }.collectLatest { page ->
            withContext(Dispatchers.IO) { prefetchPageFonts(prefetchContext, page, prefetchPalette) }
        }
    }
    // Baca terakhir mengikuti pager yang sedang aktif (mushaf atau daftar).
    LaunchedEffect(listMode, spreadOn) {
        snapshotFlow { currentPage }.collectLatest { page ->
            vm.currentPage.value = page
            delay(600)
            // Baca terakhir per ayat: ayat yang sedang dipilih bila ada di halaman ini, kalau tidak ayat pertama halaman.
            val chosen = vm.selected.value
            val ayah = if (chosen != null && vm.mushaf.ayahPage(chosen.surah, chosen.ayah) == page) chosen else vm.mushaf.firstAyahOnPage(page)
            vm.settingsRepository.setPosition(page, ayah.surah, ayah.ayah)
        }
    }

    var showJump by remember { mutableStateOf(false) }
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val meta = pageMeta.getOrNull(currentPage - 1)
    val currentSurah = meta?.let { surahs[it.surah] }
    // Ayat untuk penghitung: di mode mushaf ayat pertama halaman; di mode daftar ayat pertama yang terlihat.
    var listFirst by remember { mutableStateOf<Pair<Int, AyahRef>?>(null) }
    val pageFirstAyah by produceState<AyahRef?>(null, currentPage) { value = vm.mushaf.firstAyahOnPage(currentPage) }
    val counterAyah = listFirst?.takeIf { listMode && it.first == currentPage }?.second ?: pageFirstAyah
    val counterMode = settings.counterMode
    val counter by produceState<CounterValue?>(null, counterAyah, counterMode, surahs, listMode, currentPage) {
        val a = counterAyah
        if (a == null || surahs.isEmpty()) return@produceState
        val divisions = CounterMode.entries.associateWith { mode ->
            if (mode == CounterMode.Surah) {
                DivisionProgress(a.surah + 1, a.ayah, surahs[a.surah]?.ayahCount ?: 0)
            } else {
                // Di mushaf, bagian yang dimulai di halaman ini (mis. juz 7 di halaman 121) dihitung dari awalnya,
                // supaya penghitung sejalan dengan judul halaman; di mode daftar tetap ayat yang terlihat.
                val anchor = if (listMode) a else vm.mushaf.divisionAnchor(mode.kind(), currentPage, a)
                vm.mushaf.divisionProgress(mode.kind(), anchor.surah, anchor.ayah)
            }
        }
        // Rentang unit yang sedang dibaca untuk setiap jenis counter; markers di-cache oleh repository.
        val ayahCounts = surahs.toSortedMap().values.map { it.ayahCount }
        val ranges = CounterMode.entries.filter { it != CounterMode.Surah }.mapNotNull { mode ->
            val spans = DivisionMath.spans(
                vm.mushaf.markers(mode.kind()).map { AyahRef(it.surah, it.ayah) },
                ayahCounts,
            )
            val index = divisions.getValue(mode).index
            spans.getOrNull(index - 1)?.let { (start, end) -> mode to divisionRangeLabel(surahs, start, end) }
        }.toMap()
        value = CounterValue(counterMode, a, divisions, ranges)
    }
    val pageBookmarked = bookmarks.any { it.kind == BookmarkKind.Page && it.page == currentPage }
    // Progres lama dari bacaan yang tidak lagi melacak progres diabaikan: tidak ada petunjuk mengambang untuknya.
    val sunnahReading = SunnahReading.entries.firstOrNull { it.name == settings.sunnahReadingId }?.takeIf { it.tracksProgress }
    val sunnahRanges = remember(sunnahReading, settings.sunnahReadingStep, surahs) {
        sunnahReading?.let { reading ->
            AyahRange.parseList(reading.refs).mapNotNull { range ->
                val end = if (range.to == 0) surahs[range.surah]?.ayahCount ?: 0 else range.to
                range.copy(to = end).takeIf { end >= range.from }
            }
        }.orEmpty()
    }
    val sunnahStep = settings.sunnahReadingStep.coerceIn(0, sunnahRanges.lastIndex.coerceAtLeast(0))
    val activeSunnahRange = sunnahRanges.getOrNull(sunnahStep)
    val nextSunnahRange = sunnahRanges.getOrNull(sunnahStep + 1)
    val sunnahStepReached by produceState(false, activeSunnahRange, currentPage) {
        value = activeSunnahRange?.let { range ->
            currentPage >= vm.mushaf.ayahPage(range.surah, range.to)
        } ?: false
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { scaffoldPadding ->
        // Inset ditangani sendiri (systemBars); padding Scaffold di sini selalu nol karena contentWindowInsets kosong.
        Column(Modifier.fillMaxSize().padding(scaffoldPadding).windowInsetsPadding(WindowInsets.systemBars)) {
            // Bilah atas permanen; halaman berada di ruang di bawahnya.
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Column(Modifier.clickable(onClickLabel = stringResource(R.string.jump_to_ayah)) { showJump = true }) {
                        Text(currentSurah?.nameLatin.orEmpty(), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.juz_page, meta?.juz ?: "", currentPage), style = MaterialTheme.typography.bodySmall)
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, contentDescription = stringResource(R.string.back)) }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSearch) { Icon(AppIcons.Search, contentDescription = stringResource(R.string.search)) }
                    // Mode berikutnya dihitung sekali di sini dan dipakai untuk label sekaligus untuk diterapkan,
                    // sehingga yang diumumkan sama dengan yang berlaku.
                    val themeNext = settings.themeMode.next(isSystemInDarkTheme())
                    IconButton(onClick = { scope.launch { vm.settingsRepository.setThemeMode(themeNext) } }) {
                        Icon(
                            settings.themeMode.icon(),
                            contentDescription = stringResource(
                                R.string.theme_toggle_cd,
                                stringResource(settings.themeMode.labelRes()),
                                stringResource(themeNext.labelRes()),
                            ),
                        )
                    }
                    IconButton(onClick = { vm.togglePageBookmark(currentPage) }) {
                        Icon(
                            if (pageBookmarked) AppIcons.Bookmark else AppIcons.BookmarkBorder,
                            contentDescription = if (pageBookmarked) stringResource(R.string.remove_page_bookmark) else stringResource(R.string.bookmark_page),
                        )
                    }
                    IconButton(onClick = onOpenSettings) { Icon(AppIcons.Settings, contentDescription = stringResource(R.string.settings)) }
                },
            )
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            ) {
                TajweedReaderControls(
                    enabled = settings.tajweed,
                    onEnabledChange = { enabled -> scope.launch { vm.settingsRepository.setTajweed(enabled) } },
                )
                counter?.let { c ->
                    ReaderCounter(c, surahs[c.ayah.surah]) { selectedMode ->
                        scope.launch { vm.settingsRepository.setCounterMode(selectedMode) }
                    }
                }
            }
            // Halaman mushaf dan daftar ayat tetap tersusun berdampingan; berganti mode hanya memudarkan lapisan dan
            // menaikkan yang aktif ke atas (menerima sentuhan). Menyusun ulang halaman mushaf dari nol (font, ukuran)
            // memakan ~300 ms dan membuat transisi tersendat.
            // Pudar berurutan: lapisan yang keluar memudar di paruh pertama, yang masuk muncul di paruh kedua, sehingga
            // glif mushaf dan teks daftar tidak pernah tampak bertumpuk. Durasi total sama dengan sebelumnya.
            val modeProgress by animateFloatAsState(if (listMode) 1f else 0f, reducedMotion(motion.defaultEffectsSpec()), label = "modeProgress")
            val listAlpha = (2f * modeProgress - 1f).coerceIn(0f, 1f)
            val mushafAlpha = (1f - 2f * modeProgress).coerceIn(0f, 1f)
            var listShown by remember { mutableStateOf(listMode) }
            if (listMode) listShown = true
            // Siapkan daftar ayat di belakang setelah halaman pertama tampil, agar perpindahan pertama tidak tersendat.
            LaunchedEffect(Unit) {
                delay(1_500)
                listShown = true
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .zIndex(if (listMode) 0f else 1f)
                        .graphicsLayer {
                            alpha = mushafAlpha
                            // Halaman mushaf membesar dari 94% saat masuk dari daftar; sama halusnya saat kembali.
                            val zoom = 0.94f + 0.06f * mushafAlpha
                            scaleX = zoom
                            scaleY = zoom
                        }
                        // Lapisan tersembunyi (alpha 0) tetap tersusun tapi tidak digambar sama sekali.
                        .drawWithContent { if (mushafAlpha > 0f) drawContent() }
                        .then(if (listMode) Modifier.clearAndSetSemantics { } else Modifier),
                ) {
                // Halaman mushaf selalu kiri-ke-kanan secara tata letak (halaman berikutnya di kiri, nama surah di kiri atas),
                // juga saat antarmuka berbahasa Arab/Urdu/Persia yang RTL.
                BoxWithConstraints(Modifier.fillMaxSize()) {
                // Ukuran blok halaman dihitung sekali di luar pager (sama untuk semua halaman), bukan per halaman.
                // Blok halaman berproporsi kertas B5 (176 x 250 mm), seperti mushaf cetak; header dan nomor menempel di sekelilingnya.
                val bleed = if (maxWidth - PageEndPadding < PageMaxWidth) PageStartBleed else 0.dp
                val available = minOf(maxWidth - PageEndPadding + bleed, PageMaxWidth)
                val addedLineSpacing = MushafPageExtraHeight
                val fitHeight = (maxHeight - addedLineSpacing).coerceAtLeast(0.dp) / PageHeightOverWidth
                // Di layar pendek (lanskap ponsel) halaman yang dimuatkan ke tinggi menjadi terlalu kecil untuk dibaca;
                // halaman dibuat selebar layar dan digulir vertikal.
                val scrollPage = fitHeight < available * 0.6f
                val blockWidth = if (scrollPage) available else minOf(available, fitHeight)
                val blockHeight = blockWidth * PageHeightOverWidth + addedLineSpacing
                // Di layar sempit blok menempel ke kiri; di layar lebar sisa ruang dibagi dua agar halaman tetap di tengah.
                val startOffset = ((maxWidth - blockWidth - PageEndPadding) / 2).coerceAtLeast(0.dp) - bleed
                if (spreadOn) {
                    val halfWidth = (maxWidth - SpreadGap) / 2
                    val spreadBlockWidth = minOf(
                        halfWidth - PageEndPadding,
                        PageMaxWidth,
                        (maxHeight - MushafPageExtraHeight).coerceAtLeast(0.dp) / PageHeightOverWidth,
                    )
                    val spreadBlockHeight = spreadBlockWidth * PageHeightOverWidth + MushafPageExtraHeight
                    val outIdx = spreadIdx
                    // Mode debug (hanya build debug): file filesDir/roll.txt berisi "arah progres sentuhX" untuk memeriksa
                    // gulungan tanpa geseran. Tidak aktif di rilis.
                    val dbg = if (BuildConfig.DEBUG) readRollDebug(LocalContext.current) else null
                    val dirNow = dbg?.dir ?: turnDir
                    val inIdx = (spreadIdx + dirNow).coerceIn(0, PAGE_COUNT / 2 - 1)
                    val p = dbg?.progress ?: turn.value
                    val touchNow = dbg?.touchX ?: touchX
                    val turning = dirNow != 0 && p > 0f
                    val fwd = dirNow > 0
                    val rollEasing = reducedMotion(motion.defaultSpatialSpec<Float>())
                    val gapPx = with(LocalDensity.current) { SpreadGap.toPx() }
                    val scopeSettle = scope
                    // Satu lapisan = satu baris dengan dua paruh; paruh kosong (null) tidak menggambar apa-apa.
                    @Composable
                    fun RowScope.Half(page: Int?, mod: Modifier) {
                        Box(mod.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            if (page != null) {
                                MushafPageBlock(page, spreadBlockWidth, spreadBlockHeight, selected, settings.tajweed, surahs, vm, onOpenSurahInfo)
                            }
                        }
                    }
                    @Composable
                    fun Layer(left: Int?, right: Int?, leftMod: Modifier, rightMod: Modifier) {
                        Row(
                            Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(SpreadGap),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Half(left, leftMod)
                            Half(right, rightMod)
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .onSizeChanged { turnWidthPx = it.width.toFloat() }
                            .pointerInput(Unit) {
                                var dragSum = 0f
                                suspend fun settle() {
                                    val dir = turnDir
                                    if (dir != 0 && turn.value > 0.35f) {
                                        turn.animateTo(1f, rollEasing)
                                        turnDir = 0
                                        spreadIdx = (spreadIdx + dir).coerceIn(0, PAGE_COUNT / 2 - 1)
                                    } else {
                                        turn.animateTo(0f, rollEasing)
                                        turnDir = 0
                                    }
                                    turn.snapTo(0f)
                                }
                                detectHorizontalDragGestures(
                                    onDragStart = { offset -> dragSum = 0f; touchX = offset.x },
                                    onDragEnd = { scopeSettle.launch { settle() } },
                                    onDragCancel = { scopeSettle.launch { settle() } },
                                    onHorizontalDrag = { change, amount ->
                                        change.consume()
                                        dragSum += amount
                                        // Arah dikunci pada gestur pertama; gulungan mengikuti jarak geseran.
                                        if (turnDir == 0) {
                                            turnDir = when {
                                                dragSum > 12f && spreadIdx < PAGE_COUNT / 2 - 1 -> 1
                                                dragSum < -12f && spreadIdx > 0 -> -1
                                                else -> 0
                                            }
                                        }
                                        if (turnDir != 0) {
                                            val frac = (kotlin.math.abs(dragSum) / turnWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                            scopeSettle.launch { turn.snapTo(frac) }
                                        }
                                    },
                                )
                            }
                            .pointerInput(selected) {
                                detectTapGestures(onTap = { if (selected != null) vm.clearSelection() })
                            },
                    ) {
                        if (!turning) {
                            // Diam: dua halaman spread saat ini.
                            Layer(outIdx * 2 + 2, outIdx * 2 + 1, Modifier, Modifier)
                            // Spread tetangga dimuat diam-diam (tak terlihat) agar saat dibalik halamannya sudah siap.
                            val hidden = Modifier.graphicsLayer { alpha = 0f }
                            val hasNext = outIdx + 1 < PAGE_COUNT / 2
                            val hasPrev = outIdx - 1 >= 0
                            Layer(if (hasNext) (outIdx + 1) * 2 + 2 else null, if (hasNext) (outIdx + 1) * 2 + 1 else null, hidden, hidden)
                            Layer(if (hasPrev) (outIdx - 1) * 2 + 2 else null, if (hasPrev) (outIdx - 1) * 2 + 1 else null, hidden, hidden)
                        } else if (fwd) {
                            // Maju: halaman kanan berikutnya di bawah; halaman kiri tetap; halaman kanan saat ini berputar ke kiri.
                            Layer(null, inIdx * 2 + 1, Modifier, Modifier)
                            Layer(outIdx * 2 + 2, null, Modifier, Modifier)
                            val pageWPx = (turnWidthPx - gapPx) / 2f
                            val spineFwd = pageWPx + gapPx
                            Box(Modifier.fillMaxSize().graphicsLayer {
                                val roll = pageRoll
                                if (roll != null) {
                                    val w = size.width
                                    val touchU = (touchNow - spineFwd).coerceAtLeast(0f)
                                    val axis = touchU * (1f - p)
                                    roll.set(w, size.height, spineFwd, pageWPx, axis, (2f * (pageWPx - axis) / kotlin.math.PI.toFloat()).coerceAtLeast(1f), mirror = false)
                                    renderEffect = roll.effect.asComposeRenderEffect()
                                } else {
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    rotationY = -180f * p
                                    cameraDistance = 12f * density
                                    alpha = if (p >= 0.5f) 0f else 1f
                                }
                            }) {
                                Layer(null, outIdx * 2 + 1, Modifier, Modifier)
                            }
                        } else {
                            // Mundur: halaman kiri sebelumnya di bawah; halaman kanan tetap; halaman kiri saat ini berputar ke kanan.
                            Layer(inIdx * 2 + 2, null, Modifier, Modifier)
                            Layer(null, outIdx * 2 + 1, Modifier, Modifier)
                            val pageWPxB = (turnWidthPx - gapPx) / 2f
                            Box(Modifier.fillMaxSize().graphicsLayer {
                                val roll = pageRoll
                                if (roll != null) {
                                    val w = size.width
                                    val touchU = (pageWPxB - touchNow).coerceAtLeast(0f)
                                    val axis = touchU * (1f - p)
                                    roll.set(w, size.height, pageWPxB, pageWPxB, axis, (2f * (pageWPxB - axis) / kotlin.math.PI.toFloat()).coerceAtLeast(1f), mirror = true)
                                    renderEffect = roll.effect.asComposeRenderEffect()
                                } else {
                                    transformOrigin = TransformOrigin(1f, 0.5f)
                                    rotationY = 180f * p
                                    cameraDistance = 12f * density
                                    alpha = if (p >= 0.5f) 0f else 1f
                                }
                            }) {
                                Layer(outIdx * 2 + 2, null, Modifier, Modifier)
                            }
                        }
                    }
                } else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    HorizontalPager(
                        state = pagerState,
                        reverseLayout = true,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize(),
                    ) { index ->
                        val page = index + 1
                        val lines by produceState<List<PageLine>?>(null, page) { value = vm.mushaf.page(page) }
                        val ayahTexts by produceState<List<AyahText>>(emptyList(), page) { value = vm.mushaf.pageAyahs(page) }
                        Box(
                            Modifier.fillMaxSize()
                                .then(if (scrollPage) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                                .pointerInput(selected) {
                                    detectTapGestures(onTap = { if (selected != null) vm.clearSelection() })
                                },
                        ) {
                            Column(Modifier.align(Alignment.CenterStart).offset(x = startOffset), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(blockWidth, blockHeight), contentAlignment = Alignment.Center) {
                                    Crossfade(
                                        targetState = lines,
                                        animationSpec = reducedMotion(motion.defaultEffectsSpec()),
                                        label = "mushafPageLoad",
                                    ) { loaded ->
                                    if (loaded == null) {
                                        LoadingIndicator(Modifier.size(56.dp))
                                    } else {
                                        MushafPage(
                                            pageSize = DpSize(blockWidth, blockHeight),
                                            page = page,
                                            lines = loaded,
                                            ayahTexts = ayahTexts,
                                            surahs = surahs,
                                            selected = selected,
                                            onAyahClick = { vm.toggleAyahSelection(it) },
                                            tajweed = settings.tajweed,
                                            onSurahClick = onOpenSurahInfo,
                                        )
                                    }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
                if (listShown) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .zIndex(if (listMode) 1f else 0f)
                            .graphicsLayer { alpha = listAlpha }
                            .drawWithContent { if (listAlpha > 0f) drawContent() }
                            .then(if (listMode) Modifier else Modifier.clearAndSetSemantics { }),
                    ) {
                AyahListReader(
                    vm = vm,
                    surahs = surahs,
                    translationIds = settings.translationIds,
                    showArabic = lastListMode == ReadingMode.AyahTranslation,
                    tajweed = settings.tajweed,
                    // Animasi teks Arab hanya saat daftar sudah terlihat; dari mushaf, daftar langsung muncul dalam mode tujuan.
                    animateArabic = listMode && listAlpha > 0f,
                    state = listPagerState,
                    targetAyah = listTargetAyah,
                    targetToken = listTargetToken,
                    onFirstVisible = { page, ayah -> listFirst = page to ayah },
                    modifier = Modifier.fillMaxSize(),
                )
            }
                }
                // Petunjuk sekali untuk pengguna baru: mengambang di atas halaman, tidak mengubah ukurannya.
                androidx.compose.animation.AnimatedVisibility(
                    visible = !listMode && !settings.gestureHintDone,
                    enter = fadeIn(reducedMotion(motion.defaultEffectsSpec())),
                    exit = fadeOut(reducedMotion(motion.fastEffectsSpec())),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 76.dp).zIndex(2f),
                ) {
                    GestureHint { scope.launch { vm.settingsRepository.setGestureHintDone() } }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeSunnahRange != null && sunnahStepReached,
                    enter = fadeIn(reducedMotion(motion.defaultEffectsSpec())),
                    exit = fadeOut(reducedMotion(motion.fastEffectsSpec())),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).zIndex(3f),
                ) {
                    val label = nextSunnahRange?.let { range ->
                        stringResource(R.string.sunnah_next_segment, surahs[range.surah]?.nameLatin.orEmpty())
                    } ?: stringResource(R.string.sunnah_finish_reading)
                    FilledTonalButton(
                        onClick = { vm.advanceSunnahReading() },
                        colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        ),
                    ) {
                        Icon(AppIcons.MenuBook, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label)
                    }
                }
            }
            ReadingModeBar(
                mode = mode,
                onSelect = { scope.launch { vm.settingsRepository.setReadingMode(it) } },
            )
        }
    }

    if (showJump) {
        JumpToAyahDialog(
            surahs = surahs,
            initial = selected ?: meta?.let { AyahRef(it.surah, 1) },
            onDismiss = { showJump = false },
            onJump = { surah, ayah -> showJump = false; vm.goToAyah(surah, ayah) },
        )
    }

    val shown = detail
    if (sheetVisible && shown != null) {
        val ref = AyahRef(shown.surah, shown.ayah)
        ModalBottomSheet(onDismissRequest = vm::dismissSheet) {
            AyahSheetContent(
                detail = shown,
                surah = surahs[shown.surah],
                bookmarked = bookmarks.any { it.kind == BookmarkKind.Ayah && it.surah == shown.surah && it.ayah == shown.ayah },
                onToggleBookmark = { vm.toggleAyahBookmark(ref, shown.page) },
                onPrevious = { vm.moveSelection(-1) },
                onNext = { vm.moveSelection(1) },
                showTransliteration = settings.showTransliteration,
                showArabicText = false,
                extras = extras,
                tafsir = tafsir,
                onOpenAyah = { s, a -> vm.goToAyah(s, a, openSheet = true) },
                surahNames = surahs,
            )
        }
    }
}

/** Satu halaman mushaf (teks dan ukuran) untuk mode dua halaman berdampingan. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MushafPageBlock(
    page: Int,
    blockWidth: Dp,
    blockHeight: Dp,
    selected: AyahRef?,
    tajweed: Boolean,
    surahs: Map<Int, Surah>,
    vm: AppViewModel,
    onSurahClick: (Int) -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val lines by produceState<List<PageLine>?>(null, page) { value = vm.mushaf.page(page) }
    val ayahTexts by produceState<List<AyahText>>(emptyList(), page) { value = vm.mushaf.pageAyahs(page) }
    Box(Modifier.size(blockWidth, blockHeight), contentAlignment = Alignment.Center) {
        Crossfade(
            targetState = lines,
            animationSpec = reducedMotion(motion.defaultEffectsSpec()),
            label = "mushafPageLoad",
        ) { loaded ->
            if (loaded == null) {
                LoadingIndicator(Modifier.size(56.dp))
            } else {
                MushafPage(
                    pageSize = DpSize(blockWidth, blockHeight),
                    page = page,
                    lines = loaded,
                    ayahTexts = ayahTexts,
                    surahs = surahs,
                    selected = selected,
                    onAyahClick = { vm.toggleAyahSelection(it) },
                    tajweed = tajweed,
                    onSurahClick = onSurahClick,
                )
            }
        }
    }
}

private data class RollDebug(val dir: Int, val progress: Float, val touchX: Float)

/** Mode debug membaca "arah progres sentuhX" dari filesDir/roll.txt (lihat pemakaian di ReaderScreen). */
private fun readRollDebug(context: android.content.Context): RollDebug? {
    val f = java.io.File(context.filesDir, "roll.txt")
    if (!f.exists()) return null
    val parts = f.readText().trim().split(" ")
    return RollDebug(
        dir = parts.getOrNull(0)?.toIntOrNull() ?: 0,
        progress = parts.getOrNull(1)?.toFloatOrNull() ?: 0f,
        touchX = parts.getOrNull(2)?.toFloatOrNull() ?: 540f,
    )
}
