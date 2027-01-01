// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import fr.jeancyrilp.gesturesearch.recognition.Candidate
import fr.jeancyrilp.gesturesearch.recognition.GlyphSegmenter
import fr.jeancyrilp.gesturesearch.recognition.MlKitCharacterRecognizer
import fr.jeancyrilp.gesturesearch.recognition.ScreenGesture
import fr.jeancyrilp.gesturesearch.recognition.Stroke
import fr.jeancyrilp.gesturesearch.recognition.StrokePoint
import fr.jeancyrilp.gesturesearch.recognition.classifyGesture
import fr.jeancyrilp.gesturesearch.recognition.deleteOfflineModel
import fr.jeancyrilp.gesturesearch.search.AliasEntry
import fr.jeancyrilp.gesturesearch.search.AliasStore
import fr.jeancyrilp.gesturesearch.search.ContactNumber
import fr.jeancyrilp.gesturesearch.search.ExclusionStore
import fr.jeancyrilp.gesturesearch.search.LearningStore
import fr.jeancyrilp.gesturesearch.search.MessagingApp
import fr.jeancyrilp.gesturesearch.search.MessagingOpenResult
import fr.jeancyrilp.gesturesearch.search.QueryGlyph
import fr.jeancyrilp.gesturesearch.search.SearchEngine
import fr.jeancyrilp.gesturesearch.search.SearchItem
import fr.jeancyrilp.gesturesearch.search.UsageStore
import fr.jeancyrilp.gesturesearch.search.normalizeGlyphText
import fr.jeancyrilp.gesturesearch.search.buildCallIntent
import fr.jeancyrilp.gesturesearch.search.buildDialIntent
import fr.jeancyrilp.gesturesearch.search.buildSmsIntent
import fr.jeancyrilp.gesturesearch.search.hasReadContacts
import fr.jeancyrilp.gesturesearch.search.loadApps
import fr.jeancyrilp.gesturesearch.search.loadContacts
import fr.jeancyrilp.gesturesearch.search.loadInstalledMessagingApps
import fr.jeancyrilp.gesturesearch.search.loadSettingShortcuts
import fr.jeancyrilp.gesturesearch.search.normalizeText
import fr.jeancyrilp.gesturesearch.search.openMessagingApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class ModelState { Preparing, Ready, Failed, Deleted }

private enum class DialogKind { Settings, Changelog, Help }

private enum class ContactMode { Call, Message }

private data class GlyphSlot(val id: Long, val query: QueryGlyph?)

private data class ContactChoice(val contact: SearchItem.Contact, val mode: ContactMode)

private fun toast(context: Context, res: Int) =
    Toast.makeText(context, res, Toast.LENGTH_SHORT).show()

@Composable
fun SearchScreen(
    settings: SettingsSnapshot,
    onSettingsChange: (SettingsSnapshot) -> Unit,
    usageStore: UsageStore,
    settingsStore: SettingsStore,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val minSwipePx = remember(density) { with(density) { 96.dp.toPx() } }
    val settingShortcuts = remember(context) { loadSettingShortcuts(context) }
    val effectiveLanguage = remember(settings.languageTag, settings.appLanguageTag) {
        effectiveModelLanguageTag(settings)
    }
    val recognizer = remember(effectiveLanguage) { MlKitCharacterRecognizer(effectiveLanguage) }
    DisposableEffect(recognizer) {
        onDispose { recognizer.close() }
    }
    val segmenter = remember { GlyphSegmenter(settings.pauseMs) }
    val aliasStore = remember { AliasStore(context) }
    val learningStore = remember { LearningStore(context) }
    val exclusionStore = remember { ExclusionStore(context) }
    val iconCache = remember { LruCache<String, ImageBitmap>(64) }

    var modelState by remember { mutableStateOf(ModelState.Preparing) }
    var deletedLanguages by remember { mutableStateOf(settingsStore.deletedModelLanguages()) }
    var modelRetry by remember { mutableStateOf(0) }
    var modelEpoch by remember { mutableStateOf(0) }
    var glyphs by remember { mutableStateOf(emptyList<GlyphSlot>()) }
    var nextGlyphId by remember { mutableStateOf(0L) }
    var lastCandidates by remember { mutableStateOf(emptyList<Candidate>()) }
    var candidatesGlyphId by remember { mutableStateOf<Long?>(null) }
    var pending by remember { mutableStateOf(emptyList<Stroke>()) }
    val activePoints = remember { mutableStateListOf<StrokePoint>() }
    val recognitionJobs = remember { mutableMapOf<Long, Job>() }
    var pauseJob by remember { mutableStateOf<Job?>(null) }
    var dialog by rememberSaveable { mutableStateOf<DialogKind?>(null) }
    var contactChoice by remember { mutableStateOf<ContactChoice?>(null) }
    var aliasItem by remember { mutableStateOf<SearchItem?>(null) }
    var usageVersion by remember { mutableStateOf(0) }
    var aliasVersion by remember { mutableStateOf(0) }
    var excludeVersion by remember { mutableStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(glyphs) {
        listState.scrollToItem(0)
    }

    var contacts by remember { mutableStateOf(emptyList<SearchItem.Contact>()) }
    var apps by remember { mutableStateOf(emptyList<SearchItem.App>()) }
    var messagingApps by remember { mutableStateOf(emptyList<MessagingApp>()) }
    var contactsReload by remember { mutableStateOf(0) }
    var appsReload by remember { mutableStateOf(0) }
    var contactsGranted by remember { mutableStateOf(hasReadContacts(context)) }
    var pendingCall by rememberSaveable { mutableStateOf<String?>(null) }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) toast(context, R.string.contacts_permission_denied)
        contactsGranted = granted
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val number = pendingCall
        pendingCall = null
        if (number != null) {
            if (granted) placeCall(context, number) else dial(context, number)
        }
    }

    fun clearCandidates() {
        lastCandidates = emptyList()
        candidatesGlyphId = null
    }

    fun cancelRecognition(id: Long) {
        recognitionJobs.remove(id)?.cancel()
    }

    fun cancelAllRecognitions() {
        recognitionJobs.values.forEach { it.cancel() }
        recognitionJobs.clear()
    }

    fun resetSearch() {
        pauseJob?.cancel()
        pauseJob = null
        cancelAllRecognitions()
        clearCandidates()
        segmenter.take()
        pending = emptyList()
        glyphs = emptyList()
        activePoints.clear()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                contactsGranted = hasReadContacts(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(context, settings.contactsEnabled, contactsGranted) {
        if (!settings.contactsEnabled || !contactsGranted) {
            onDispose { }
        } else {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    contactsReload++
                }
            }
            val registered = runCatching {
                context.contentResolver.registerContentObserver(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    true,
                    observer,
                )
            }.isSuccess
            onDispose {
                if (registered) {
                    runCatching { context.contentResolver.unregisterContentObserver(observer) }
                }
            }
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                appsReload++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        val registered = runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        }.isSuccess
        onDispose {
            if (registered) runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(settings.pauseMs) {
        segmenter.maxGapMs = settings.pauseMs
    }

    LaunchedEffect(recognizer, deletedLanguages, modelRetry) {
        pauseJob?.cancel()
        cancelAllRecognitions()
        clearCandidates()
        segmenter.take()
        pending = emptyList()
        glyphs = emptyList()
        if (effectiveLanguage in deletedLanguages) {
            modelState = ModelState.Deleted
            return@LaunchedEffect
        }
        modelState = ModelState.Preparing
        recognizer.prepare()
            .onSuccess { modelState = ModelState.Ready }
            .onFailure { modelState = ModelState.Failed }
        modelEpoch++
    }

    val lastContactsEnabled = remember { mutableStateOf(settings.contactsEnabled) }
    LaunchedEffect(settings.contactsEnabled) {
        val wasEnabled = lastContactsEnabled.value
        lastContactsEnabled.value = settings.contactsEnabled
        if (settings.contactsEnabled && !hasReadContacts(context) &&
            (!wasEnabled || !settingsStore.isContactsPermissionAsked())
        ) {
            settingsStore.setContactsPermissionAsked()
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    LaunchedEffect(context, settings.contactsEnabled, contactsGranted, contactsReload) {
        contacts = if (settings.contactsEnabled && contactsGranted) {
            withContext(Dispatchers.IO) { loadContacts(context) }
        } else {
            emptyList()
        }
    }

    LaunchedEffect(context, settings.appsEnabled, appsReload) {
        apps = if (settings.appsEnabled) {
            withContext(Dispatchers.IO) { loadApps(context) }
        } else {
            emptyList()
        }
    }

    LaunchedEffect(context, appsReload) {
        messagingApps = withContext(Dispatchers.IO) { loadInstalledMessagingApps(context) }
    }

    fun recordUse(id: String) {
        usageStore.record(id)
        usageVersion++
    }

    fun callNumber(number: String) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            placeCall(context, number)
        } else {
            pendingCall = number
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    fun smsNumber(number: String) {
        runCatching { context.startActivity(buildSmsIntent(number)) }
            .onFailure { toast(context, R.string.error_open) }
    }

    fun openNumber(contact: SearchItem.Contact, mode: ContactMode, number: String) {
        recordUse(contact.id)
        resetSearch()
        if (mode == ContactMode.Call) callNumber(number) else smsNumber(number)
    }

    fun openMessaging(contact: SearchItem.Contact, app: MessagingApp, number: ContactNumber) {
        recordUse(contact.id)
        resetSearch()
        val copied = app == MessagingApp.Snapchat && runCatching {
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            clipboard?.setPrimaryClip(ClipData.newPlainText("phone", number.number))
            clipboard != null
        }.getOrDefault(false)
        when (openMessagingApp(context, app, number)) {
            MessagingOpenResult.ChatOpened -> Unit
            MessagingOpenResult.AppOpened -> toast(
                context,
                if (copied) R.string.messaging_snapchat_copied else R.string.messaging_app_opened,
            )
            MessagingOpenResult.Failed -> toast(context, R.string.error_open)
        }
    }

    fun openContactCard(contact: SearchItem.Contact) {
        recordUse(contact.id)
        runCatching {
            context.startActivity(
                android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(contact.contactUri),
                )
            )
        }.onFailure { toast(context, R.string.error_open) }
    }

    fun openContact(contact: SearchItem.Contact, mode: ContactMode) {
        when {
            contact.numbers.isEmpty() -> openContactCard(contact)
            contact.numbers.size == 1 && (mode == ContactMode.Call || messagingApps.isEmpty()) ->
                openNumber(contact, mode, contact.numbers[0].number)
            else -> contactChoice = ContactChoice(contact, mode)
        }
    }

    fun openItem(item: SearchItem) {
        when (item) {
            is SearchItem.Contact -> openContactCard(item)
            is SearchItem.App -> {
                recordUse(item.id)
                val intent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                if (intent == null) {
                    toast(context, R.string.error_open)
                } else {
                    runCatching { context.startActivity(intent) }
                        .onFailure { toast(context, R.string.error_open) }
                }
            }
            is SearchItem.SettingShortcut -> {
                recordUse(item.id)
                runCatching { context.startActivity(android.content.Intent(item.action)) }
                    .onFailure { toast(context, R.string.error_open) }
            }
        }
    }

    fun recognizeGlyph(strokes: List<Stroke>) {
        if (strokes.isEmpty() || modelState != ModelState.Ready) return
        val id = nextGlyphId++
        glyphs = glyphs + GlyphSlot(id, null)
        val job = scope.launch {
            val result = recognizer.recognize(strokes).getOrNull() ?: return@launch
            if (glyphs.none { it.id == id }) return@launch
            val query = QueryGlyph.fromCandidates(result) { top, chosen ->
                learningStore.count(top, chosen)
            }
            glyphs = glyphs.map { if (it.id == id) GlyphSlot(id, query) else it }
            val lastSlot = glyphs.lastOrNull()
            if (lastSlot?.id == id) {
                if (!query.isSpace && query.candidates.isNotEmpty()) {
                    lastCandidates = result
                    candidatesGlyphId = id
                } else {
                    clearCandidates()
                }
            }
        }
        recognitionJobs[id] = job
        job.invokeOnCompletion { recognitionJobs.remove(id) }
    }

    fun appendSpace() {
        pauseJob?.cancel()
        pauseJob = null
        if (segmenter.pending.isNotEmpty()) {
            val pendingGlyph = segmenter.take()
            pending = emptyList()
            recognizeGlyph(pendingGlyph)
        }
        if (glyphs.isNotEmpty() && glyphs.last().query?.isSpace != true) {
            glyphs = glyphs + GlyphSlot(nextGlyphId++, QueryGlyph.SPACE)
            clearCandidates()
        }
    }

    fun clearAll() {
        resetSearch()
    }

    fun chooseCandidate(candidate: Candidate) {
        val chosen = normalizeGlyphText(candidate.text) ?: return
        val id = candidatesGlyphId ?: return
        val slot = glyphs.firstOrNull { it.id == id } ?: return
        val current = slot.query?.takeIf { !it.isSpace } ?: return
        val top = current.originalTop.ifEmpty { current.candidates.firstOrNull() ?: chosen }
        learningStore.record(top, chosen)
        val reordered = QueryGlyph(
            candidates = listOf(chosen) + current.candidates.filter { it != chosen },
            originalTop = top,
        )
        glyphs = glyphs.map { if (it.id == id) GlyphSlot(id, reordered) else it }
    }

    fun onStroke(stroke: Stroke) {
        val gesture = classifyGesture(stroke, minSwipePx)
        if (gesture != null) {
            pauseJob?.cancel()
            val hadPending = segmenter.pending.isNotEmpty()
            val pendingGlyph = if (hadPending) segmenter.take() else emptyList()
            pending = emptyList()
            when (gesture) {
                ScreenGesture.Backspace -> if (!hadPending) {
                    glyphs.lastOrNull()?.let { cancelRecognition(it.id) }
                    glyphs = glyphs.dropLast(1)
                    clearCandidates()
                }
                ScreenGesture.Space -> {
                    if (hadPending) recognizeGlyph(pendingGlyph)
                    appendSpace()
                }
            }
            return
        }
        pauseJob?.cancel()
        segmenter.add(stroke)?.let { recognizeGlyph(it) }
        pending = segmenter.pending
        pauseJob = scope.launch {
            delay(segmenter.maxGapMs)
            pending = emptyList()
            recognizeGlyph(segmenter.take())
        }
    }

    fun onStrokeStart() {
        // Le délai de pause ne court pas pendant qu'un trait est en cours (doigt posé).
        pauseJob?.cancel()
        pauseJob = null
    }

    fun downloadModel() {
        deletedLanguages = deletedLanguages - effectiveLanguage
        settingsStore.setModelDeleted(effectiveLanguage, false)
        modelRetry++
    }

    val queryGlyphs = glyphs.mapNotNull { it.query }
    val allItems = remember(contacts, apps, settings.settingsEnabled, settingShortcuts) {
        buildList {
            addAll(contacts)
            addAll(apps)
            if (settings.settingsEnabled) addAll(settingShortcuts)
        }
    }
    val aliasMap = remember(aliasVersion) { aliasStore.all() }
    val normalizedAliasMap = remember(aliasMap) {
        aliasMap.mapValues { (_, alias) -> normalizeText(alias) }
    }
    val usageCounts = remember(usageVersion) { usageStore.all() }
    val exclusionMap = remember(excludeVersion) { exclusionStore.all() }
    var results by remember { mutableStateOf(emptyList<SearchItem>()) }
    val searchableItems = remember(allItems, exclusionMap) {
        allItems.filterNot { it.id in exclusionMap }
    }
    LaunchedEffect(searchableItems, queryGlyphs, normalizedAliasMap, usageCounts) {
        delay(40)
        results = withContext(Dispatchers.Default) {
            SearchEngine.search(
                items = searchableItems,
                glyphs = queryGlyphs,
                usageCount = { usageCounts[it] ?: 0 },
                normalizedAliasOf = { normalizedAliasMap[it] },
                isCancelled = { !isActive },
            )
        }
    }
    val aliasEntries = remember(allItems, aliasMap) {
        val labels = allItems.associate { it.id to it.label }
        aliasMap.map { (id, alias) ->
            AliasEntry(id = id, label = labels[id] ?: id, alias = alias)
        }
    }
    val exclusionEntries = remember(exclusionMap) {
        exclusionMap.entries
            .sortedBy { it.value.lowercase() }
            .map { it.key to it.value }
    }

    val status = when (modelState) {
        ModelState.Preparing -> stringResource(R.string.demo_preparing)
        ModelState.Ready -> searchTitle(
            contacts = settings.contactsEnabled,
            apps = settings.appsEnabled,
            settings = settings.settingsEnabled,
        )
        ModelState.Failed -> stringResource(R.string.demo_error)
        ModelState.Deleted -> stringResource(R.string.status_model_deleted)
    }
    val inkColor = MaterialTheme.colorScheme.primary
    val drawingReady = modelState == ModelState.Ready
    val onStrokeCallback: (Stroke) -> Unit = { stroke -> onStroke(stroke) }
    val currentOnStroke by rememberUpdatedState(onStrokeCallback)
    val currentOnStrokeStart by rememberUpdatedState { onStrokeStart() }

    Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconBadge(modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(status, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = { dialog = DialogKind.Help }) {
                Icon(
                    painter = painterResource(R.drawable.ic_help),
                    contentDescription = stringResource(R.string.help_open),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = { dialog = DialogKind.Settings }) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.settings_open),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (results.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(0.58f)) {
                Text(
                    stringResource(R.string.search_no_result),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().weight(0.58f)) {
                items(results, key = { it.id }) { item ->
                    val alias = aliasStore.get(item.id)
                    val highlightRanges = remember(queryGlyphs, item.label) {
                        SearchEngine.matchedRanges(item.label, queryGlyphs)
                    }
                    val aliasHighlightRanges = remember(queryGlyphs, alias) {
                        alias?.let { SearchEngine.matchedRanges(it, queryGlyphs) } ?: emptyList()
                    }
                    ResultRow(
                        item = item,
                        alias = alias,
                        highlightRanges = highlightRanges,
                        aliasHighlightRanges = aliasHighlightRanges,
                        onOpen = { openItem(item) },
                        onLongClick = { aliasItem = item },
                        onCall = { openContact(it, ContactMode.Call) },
                        onMessage = { openContact(it, ContactMode.Message) },
                        iconCache = iconCache,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(Brush.horizontalGradient(listOf(Color(0xFFFFA94A), Color(0xFFE2530A)))),
        )

        Box(modifier = Modifier.fillMaxWidth().weight(0.42f)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(drawingReady) {
                        if (!drawingReady) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            currentOnStrokeStart()
                            val points = mutableListOf(
                                StrokePoint(down.position.x, down.position.y, down.uptimeMillis)
                            )
                            activePoints.clear()
                            activePoints += points[0]
                            try {
                                drag(down.id) { change ->
                                    val point = StrokePoint(
                                        change.position.x,
                                        change.position.y,
                                        change.uptimeMillis,
                                    )
                                    points += point
                                    activePoints += point
                                    change.consume()
                                }
                            } finally {
                                activePoints.clear()
                            }
                            currentOnStroke(Stroke(points))
                        }
                    }
            ) {
                val width = settings.strokeWidthDp.dp.toPx()
                val strokesToDraw = if (activePoints.isEmpty()) {
                    pending
                } else {
                    pending + Stroke(activePoints.toList())
                }
                for (stroke in strokesToDraw) {
                    if (stroke.points.size == 1) {
                        val p = stroke.points[0]
                        drawCircle(inkColor, radius = width / 2, center = Offset(p.x, p.y))
                        continue
                    }
                    val path = Path()
                    stroke.points.forEachIndexed { i, p ->
                        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                    }
                    drawPath(
                        path,
                        color = inkColor,
                        style = DrawStroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                val modelUnavailable = modelState == ModelState.Failed || modelState == ModelState.Deleted
                when {
                    modelUnavailable -> {
                        Text(
                            stringResource(
                                if (modelState == ModelState.Deleted) {
                                    R.string.model_deleted_draw_message
                                } else {
                                    R.string.model_unavailable_draw_message
                                }
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            stringResource(R.string.model_download_link),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { downloadModel() }
                                .padding(vertical = 6.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline,
                        )
                    }
                    !drawingReady -> {
                        Text(
                            stringResource(R.string.demo_preparing),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> {
                        if (glyphs.isEmpty()) {
                            Text(
                                stringResource(R.string.search_draw_hint),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                glyphs.joinToString("") { it.query?.displayText ?: "…" },
                                style = MaterialTheme.typography.headlineLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (lastCandidates.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                for (candidate in lastCandidates.take(5)) {
                                    Text(
                                        "${candidate.text} ${(candidate.score * 100).roundToInt()}%",
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { chooseCandidate(candidate) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { appendSpace() }) {
                                Text(stringResource(R.string.action_space))
                            }
                            TextButton(onClick = { clearAll() }) {
                                Text(stringResource(R.string.demo_clear))
                            }
                        }
                    }
                }
            }
        }
    }

    when (dialog) {
        DialogKind.Settings -> SettingsDialog(
            settings = settings,
            onSettingsChange = onSettingsChange,
            onClearUsage = {
                usageStore.clear()
                usageVersion++
            },
            aliases = aliasEntries,
            onSetAlias = { id, alias ->
                aliasStore.set(id, alias)
                aliasVersion++
            },
            exclusions = exclusionEntries,
            onRestoreExclusion = { id ->
                exclusionStore.restore(id)
                excludeVersion++
            },
            backupProvider = {
                AppBackup(
                    settings = settings,
                    aliases = aliasStore.all(),
                    usage = usageStore.all(),
                    learning = learningStore.all(),
                    exclusions = exclusionStore.all(),
                )
            },
            onRestoreBackup = { backup ->
                if (BackupPart.Settings in backup.parts) {
                    onSettingsChange(backup.settings)
                    modelEpoch++
                }
                if (BackupPart.Aliases in backup.parts) {
                    aliasStore.replaceAll(backup.aliases)
                    aliasVersion++
                }
                if (BackupPart.Usage in backup.parts) {
                    usageStore.replaceAll(backup.usage)
                    usageVersion++
                }
                if (BackupPart.Learning in backup.parts) {
                    learningStore.replaceAll(backup.learning)
                }
                if (BackupPart.Exclusions in backup.parts) {
                    exclusionStore.replaceAll(backup.exclusions)
                    excludeVersion++
                }
            },
            modelEpoch = modelEpoch,
            modelReady = modelState == ModelState.Ready,
            modelPreparing = modelState == ModelState.Preparing,
            onDownloadModel = { downloadModel() },
            onDeleteModel = {
                val language = effectiveLanguage
                scope.launch {
                    if (deleteOfflineModel(language).isSuccess) {
                        settingsStore.setModelDeleted(language, true)
                        deletedLanguages = deletedLanguages + language
                        modelEpoch++
                    } else {
                        toast(context, R.string.model_delete_failed)
                    }
                }
            },
            onShowChangelog = { dialog = DialogKind.Changelog },
            onDismiss = { dialog = null },
        )
        DialogKind.Changelog -> ChangelogDialog(onDismiss = { dialog = null })
        DialogKind.Help -> HelpDialog(onDismiss = { dialog = null })
        null -> Unit
    }

    aliasItem?.let { item ->
        AliasEditDialog(
            title = stringResource(R.string.alias_title, item.label),
            initial = aliasStore.get(item.id).orEmpty(),
            onSave = { alias ->
                aliasStore.set(item.id, alias)
                aliasVersion++
            },
            onExclude = {
                exclusionStore.exclude(item.id, item.label)
                excludeVersion++
            },
            onResetUsage = if ((usageCounts[item.id] ?: 0) > 0) {
                {
                    usageStore.reset(item.id)
                    usageVersion++
                    toast(context, R.string.usage_reset_done)
                }
            } else {
                null
            },
            onDismiss = { aliasItem = null },
        )
    }

    contactChoice?.let { choice ->
        LocalizedAlertDialog(
            onDismissRequest = { contactChoice = null },
            title = { Text(choice.contact.label) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (choice.mode == ContactMode.Call) {
                        Text(stringResource(R.string.choose_number_call))
                        for (number in choice.contact.numbers) {
                            TextButton(
                                onClick = {
                                    contactChoice = null
                                    openNumber(choice.contact, ContactMode.Call, number.number)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_call),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(number.display(includeLabel = true))
                            }
                        }
                    } else {
                        Text(stringResource(R.string.choose_number_sms))
                        for (number in choice.contact.numbers) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(
                                    number.display(includeLabel = true),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    TextButton(onClick = {
                                        contactChoice = null
                                        openNumber(choice.contact, ContactMode.Message, number.number)
                                    }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_message),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_sms))
                                    }
                                    for (app in messagingApps) {
                                        TextButton(onClick = {
                                            contactChoice = null
                                            openMessaging(choice.contact, app, number)
                                        }) {
                                            Icon(
                                                painter = painterResource(messagingAppIconRes(app)),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(app.displayName)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { contactChoice = null }) {
                    Text(stringResource(R.string.dialog_close))
                }
            },
        )
    }
}

@Composable
private fun AppIconBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFFFA94A), Color(0xFFE2530A)))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = 1.5f, scaleY = 1.5f),
        )
    }
}

@Composable
private fun searchTitle(contacts: Boolean, apps: Boolean, settings: Boolean): String {
    val parts = buildList {
        if (contacts) add(stringResource(R.string.search_category_contact))
        if (apps) add(stringResource(R.string.search_category_app))
        if (settings) add(stringResource(R.string.search_category_setting))
    }
    return when (parts.size) {
        0 -> stringResource(R.string.search_title_none)
        1 -> stringResource(R.string.search_title_one, parts[0])
        2 -> stringResource(R.string.search_title_two, parts[0], parts[1])
        else -> stringResource(R.string.search_title_three, parts[0], parts[1], parts[2])
    }
}

private fun decodeContactPhoto(context: Context, uri: Uri, targetPx: Int): ImageBitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sampleSize = 1
    while (bounds.outWidth / (sampleSize * 2) >= targetPx &&
        bounds.outHeight / (sampleSize * 2) >= targetPx
    ) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
        }
    }.getOrNull()
}

@Composable
private fun ResultLeadingIcon(
    item: SearchItem,
    iconCache: LruCache<String, ImageBitmap>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val iconSizePx = with(LocalDensity.current) { 32.dp.roundToPx() }
    when (item) {
        is SearchItem.Contact -> {
            val photoKey = item.photoUri?.takeIf { it.isNotBlank() }?.let { "contact:$it" }
            val photo = produceState<ImageBitmap?>(
                initialValue = photoKey?.let(iconCache::get),
                key1 = photoKey,
            ) {
                if (photoKey == null) {
                    value = null
                    return@produceState
                }
                val cached = iconCache.get(photoKey)
                if (cached != null) {
                    value = cached
                    return@produceState
                }
                val loaded = withContext(Dispatchers.IO) {
                    decodeContactPhoto(
                        context,
                        Uri.parse(photoKey.removePrefix("contact:")),
                        iconSizePx,
                    )
                }
                if (loaded != null) iconCache.put(photoKey, loaded)
                value = loaded
            }.value
            Box(
                modifier = modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                if (photo != null) {
                    Image(
                        bitmap = photo,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                } else {
                    Text(
                        item.label.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        is SearchItem.App -> {
            val iconKey = "app:${item.packageName}"
            val icon = produceState<ImageBitmap?>(
                initialValue = iconCache.get(iconKey),
                key1 = item.packageName,
            ) {
                val cached = iconCache.get(iconKey)
                if (cached != null) {
                    value = cached
                    return@produceState
                }
                val loaded = withContext(Dispatchers.IO) {
                    runCatching {
                        context.packageManager.getApplicationIcon(item.packageName)
                            .toBitmap(iconSizePx, iconSizePx).asImageBitmap()
                    }.getOrNull()
                }
                if (loaded != null) iconCache.put(iconKey, loaded)
                value = loaded
            }.value
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                    )
                }
            }
        }
        is SearchItem.SettingShortcut -> {
            Box(
                modifier = modifier.clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun highlighted(text: String, ranges: List<IntRange>): AnnotatedString = buildAnnotatedString {
    append(text)
    for (range in ranges) {
        val start = range.first.coerceIn(0, text.length)
        val end = (range.last + 1).coerceIn(start, text.length)
        if (end > start) addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ResultRow(
    item: SearchItem,
    alias: String?,
    highlightRanges: List<IntRange>,
    aliasHighlightRanges: List<IntRange>,
    onOpen: () -> Unit,
    onLongClick: () -> Unit,
    onCall: (SearchItem.Contact) -> Unit,
    onMessage: (SearchItem.Contact) -> Unit,
    iconCache: LruCache<String, ImageBitmap>,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onOpen, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResultLeadingIcon(item = item, iconCache = iconCache, modifier = Modifier.size(32.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = highlighted(item.label, highlightRanges),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (alias != null) {
                val aliasLine = stringResource(R.string.alias_label_prefix) + alias
                val aliasOffset = aliasLine.length - alias.length
                Text(
                    text = highlighted(
                        aliasLine,
                        aliasHighlightRanges.map { (it.first + aliasOffset)..(it.last + aliasOffset) },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when (item) {
                is SearchItem.Contact -> Text(
                    item.numbers.joinToString(" · ") { number ->
                        number.display(includeLabel = item.numbers.size > 1)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                is SearchItem.App -> Text(
                    stringResource(R.string.category_app),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                is SearchItem.SettingShortcut -> Text(
                    stringResource(R.string.category_setting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (item is SearchItem.Contact) {
            val contact = item
            TextButton(onClick = { onCall(contact) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_call),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.action_call))
            }
            TextButton(onClick = { onMessage(contact) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_message),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.action_message))
            }
        }
    }
}

private fun messagingAppIconRes(app: MessagingApp): Int = when (app) {
    MessagingApp.WhatsApp -> R.drawable.ic_provider_whatsapp
    MessagingApp.Signal -> R.drawable.ic_provider_signal
    MessagingApp.Telegram -> R.drawable.ic_provider_telegram
    MessagingApp.Snapchat -> R.drawable.ic_provider_snapchat
}

private fun placeCall(context: Context, number: String) {
    try {
        context.startActivity(buildCallIntent(number))
    } catch (_: SecurityException) {
        dial(context, number)
    } catch (_: Exception) {
        toast(context, R.string.error_open)
    }
}

private fun dial(context: Context, number: String) {
    runCatching { context.startActivity(buildDialIntent(number)) }
        .onFailure { toast(context, R.string.error_open) }
}
