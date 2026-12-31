package com.wanderwildwood.ekikyo.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.ekikyo.R
import com.wanderwildwood.ekikyo.iching.JournalCodec
import com.wanderwildwood.ekikyo.iching.Method

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(state: AppState, onBack: () -> Unit, onAbout: () -> Unit, onGuide: () -> Unit) {
    // Export, restore and the kept copy sit on a page of their own, behind the Journal row.
    var journalPage by rememberSaveable { mutableStateOf(false) }
    val back: () -> Unit = { if (journalPage) journalPage = false else onBack() }
    BackHandler { back() }
    val context = LocalContext.current
    val names = rememberNames()
    // What the last save or restore did, in words along the foot. It stays until the next press:
    // on this panel a message on a timer could be gone before it had been read.
    var notice by remember { mutableStateOf<String?>(null) }
    val save = rememberLauncherForActivityResult(FilesCreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val json = JournalCodec.encode(state.entries) { names.of(it) }
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray()) } ?: error("no stream")
        }.onSuccess {
            notice = context.getString(R.string.export_done)
        }.onFailure {
            notice = context.getString(R.string.export_failed)
        }
    }
    val restore = rememberLauncherForActivityResult(FilesOpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { s -> readAtMost(s, 20 * 1024 * 1024) }
        }.getOrNull()
        val message = if (text == null) {
            context.getString(R.string.restore_unreadable)
        } else {
            try {
                val readings = JournalCodec.decodeStrict(text)
                val added = state.restore(readings)
                context.getString(R.string.restore_done, added, readings.size - added)
            } catch (e: JournalCodec.JournalException) {
                context.getString(
                    when (e.kind) {
                        JournalCodec.JournalException.Kind.NOT_A_JOURNAL -> R.string.restore_not_ours
                        JournalCodec.JournalException.Kind.NEWER -> R.string.restore_newer
                        JournalCodec.JournalException.Kind.DAMAGED -> R.string.restore_damaged
                    },
                )
            } catch (e: Exception) {
                context.getString(R.string.restore_unreadable)
            }
        }
        notice = message
    }
    val fileName = stringResource(R.string.export_file_name)
    // The copy kept of a journal that could not be read whole, handed out the way Export saves.
    val kept = state.keptCopy
    val saveKept = rememberLauncherForActivityResult(FilesCreateDocument("application/json")) { uri ->
        val from = state.keptCopy
        if (uri == null || from == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                from.inputStream().use { it.copyTo(out) }
            } ?: error("no stream")
        }.onSuccess {
            notice = context.getString(R.string.kept_done)
        }.onFailure {
            notice = context.getString(R.string.kept_failed)
        }
    }
    val keptName = stringResource(R.string.kept_file_name)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = {
                    TextMMD(text = stringResource(if (journalPage) R.string.settings_journal else R.string.settings_title))
                },
                navigationIcon = { BarButton(Icons.Back, stringResource(R.string.cd_back), back) },
                actions = { if (!journalPage) BarButton(Icons.Info, stringResource(R.string.cd_about), onAbout) },
            )
        },
        bottomBar = { notice?.let { NoticeLine(it) { notice = null } } },
    ) { padding ->
        val pageModifier = Modifier.padding(padding).fillMaxSize().testTag("settings")
        val pagePadding = PaddingValues(start = 20.dp, end = 12.dp)
        if (journalPage) {
            PagedColumn(modifier = pageModifier, contentPadding = pagePadding) {
                item { Spacer(Modifier.height(8.dp)) }
                item(key = "export") {
                    SettingRow(
                        stringResource(R.string.settings_export),
                        stringResource(R.string.settings_export_note),
                        opens = false,
                    ) {
                        // With no app on the phone to save a file, say so rather than close.
                        runCatching { save.launch(fileName) }.onFailure {
                            notice = context.getString(R.string.export_failed)
                        }
                    }
                }
                item(key = "restore") {
                    SettingRow(
                        stringResource(R.string.settings_restore),
                        stringResource(R.string.settings_restore_note),
                        opens = false,
                    ) {
                        runCatching { restore.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
                    }
                }
                if (kept != null) {
                    item(key = "kept") {
                        SettingRow(
                            stringResource(R.string.settings_kept),
                            stringResource(R.string.settings_kept_note),
                            opens = false,
                        ) {
                            runCatching { saveKept.launch(keptName) }.onFailure {
                                notice = context.getString(R.string.kept_failed)
                            }
                        }
                    }
                }
            }
        } else {
            PagedColumn(modifier = pageModifier, contentPadding = pagePadding) {
                item { Spacer(Modifier.height(8.dp)) }
                item(key = "yarrow") {
                    SwitchRow(
                        stringResource(R.string.settings_yarrow),
                        state.method == Method.YARROW,
                        note = stringResource(R.string.settings_yarrow_note),
                    ) { state.method = if (it) Method.YARROW else Method.COINS }
                }
                item(key = "text") {
                    SwitchRow(
                        stringResource(R.string.settings_german_text),
                        state.germanText,
                        note = stringResource(R.string.settings_german_text_note),
                    ) { state.germanText = it }
                }
                if (DarkMode.ownSwitch(context)) item(key = "dark") {
                    SwitchRow(
                        stringResource(R.string.settings_dark),
                        DarkMode.on,
                    ) { DarkMode.set(context, it) }
                }
                item(key = "guide") { SettingRow(stringResource(R.string.settings_guide), null, onClick = onGuide) }
                item(key = "journal") {
                    // A journal that was not read whole is said here, before the page is opened.
                    SettingRow(
                        stringResource(R.string.settings_journal),
                        stringResource(
                            if (kept != null) R.string.settings_journal_kept else R.string.settings_journal_note,
                        ),
                    ) { journalPage = true }
                }
            }
        }
    }
}

/** A short thing to say along the foot, in plain words, until the next press. */
@Composable
private fun NoticeLine(text: String, onSeen: () -> Unit) {
    LaunchedEffect(text) {
        NextPress.await()
        onSeen()
    }
    TextMMD(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSeen)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 20.dp, vertical = 12.dp),
    )
}

private val GUIDE = listOf(
    R.string.guide_book to listOf(R.string.guide_book_1, R.string.guide_book_2, R.string.guide_book_3),
    R.string.guide_cast to listOf(R.string.guide_cast_1, R.string.guide_cast_2, R.string.guide_cast_3, R.string.guide_cast_4),
    R.string.guide_read to listOf(R.string.guide_read_1, R.string.guide_read_2, R.string.guide_read_3, R.string.guide_read_4),
    R.string.guide_text to listOf(R.string.guide_text_1, R.string.guide_text_2, R.string.guide_text_3),
)

/** A short guide to the book, the casting and the reading, one list of short sections, paged by swipe. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(onBack: () -> Unit) {
    val list = rememberLazyListState()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(R.string.guide_title)) },
                navigationIcon = { BarButton(Icons.Back, stringResource(R.string.cd_back), onBack) },
            )
        },
    ) { padding ->
        run {
            PagedColumn(state = list, modifier = Modifier.padding(padding).fillMaxSize().testTag("guide")) {
                for ((heading, paras) in GUIDE) {
                    item(key = "h$heading") {
                        TextMMD(
                            text = stringResource(heading),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 4.dp),
                        )
                    }
                    for (p in paras) {
                        item(key = "p$p") {
                            TextMMD(
                                text = stringResource(p),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 6.dp),
                            )
                        }
                    }
                    item(key = "r$heading") { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
}

/** The stream as text, or null once it runs past [limit] bytes: read no further than that. */
internal fun readAtMost(input: java.io.InputStream, limit: Int): String? {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(1 shl 16)
    while (true) {
        val n = input.read(buffer)
        if (n < 0) break
        if (out.size() + n > limit) return null
        out.write(buffer, 0, n)
    }
    return out.toString(Charsets.UTF_8.name())
}
