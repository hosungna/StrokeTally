package com.hosungna.golfscorecard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoundScreen(
    settings: AppSettings,
    courses: List<Course>,
    regions: List<String>,
    attribution: String,
    active: Round?,
    onResume: () -> Unit,
    onStart: (Course?, String, String, Tee?, Int) -> Unit,
    onSettings: (AppSettings) -> Unit
) {
    val pal = LocalPalette.current
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = pal.ink, unfocusedTextColor = pal.ink,
        focusedBorderColor = pal.primary, unfocusedBorderColor = pal.border,
        cursorColor = pal.primary, focusedContainerColor = pal.card, unfocusedContainerColor = pal.card
    )
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var typedName by rememberSaveable { mutableStateOf("") }
    var nameEdited by rememberSaveable { mutableStateOf(false) }
    var dateIso by rememberSaveable {
        mutableStateOf(
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                val now = LocalDate.now()
                Core.isoDate(now.year, now.monthValue, now.dayOfMonth)
            } else "2026-01-01"
        )
    }
    var teeName by rememberSaveable { mutableStateOf("") }
    var holes by rememberSaveable { mutableStateOf(18) }
    var showPicker by remember { mutableStateOf(false) }
    var pickerQuery by remember { mutableStateOf("") }
    var pickerRegion by remember { mutableStateOf(Core.REGION_ALL) }
    var tplQuery by remember { mutableStateOf("") }
    var tplRegion by remember { mutableStateOf(Core.REGION_ALL) }
    var editingCourse by remember { mutableStateOf<Course?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deletingCourse by remember { mutableStateOf<Course?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val selected = courses.firstOrNull { it.id == selectedId }
    val nameValue = if (nameEdited) typedName else (selected?.name ?: "")
    val tees = selected?.tees ?: emptyList()
    val tee: Tee? = tees.firstOrNull { it.name == teeName } ?: tees.firstOrNull()

    fun pickCourse(c: Course?) {
        if (c == null) {
            // Bug fix: switching back to "Start without course" clears the auto-filled course name,
            // but keeps a name the user typed in manually.
            selectedId = null
            if (!nameEdited) typedName = ""
            teeName = ""
            if (holes == 9 && selected?.holes == 9) holes = 18
        } else {
            selectedId = c.id
            nameEdited = false
            typedName = ""
            holes = if (c.holes == 9) 9 else 18
            teeName = c.tees.firstOrNull()?.name ?: ""
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp, bottom = 28.dp)
    ) {
        // ── Active / resumable round card ────────────────────────────────
        if (active != null) {
            CardBox(Modifier.padding(top = 6.dp, bottom = 14.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        str(R.string.round_in_progress),
                        color = pal.gold, fontSize = 11.5.sp, fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(active.courseName, color = pal.ink, fontSize = 21.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        str(
                            R.string.round_card_meta,
                            active.dateIso,
                            active.teeName.ifEmpty { "—" },
                            Core.holesEntered(active),
                            active.holes,
                            Core.dispToPar(Core.netTotal(active)),
                            Core.grossTotal(active)?.toString() ?: "—"
                        ),
                        color = pal.muted, fontSize = 12.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    BigButton(text = str(R.string.resume_round), onClick = onResume)
                }
            }
        }

        // ── Start a new round ────────────────────────────────────────────
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(str(R.string.start_new_round), color = pal.ink, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            if (settings.helpDismissed) {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .border(1.dp, pal.border, CircleShape)
                        .clickable { onSettings(settings.copy(helpDismissed = false)) },
                    contentAlignment = Alignment.Center
                ) { Text(str(R.string.help_reopen), color = pal.muted, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (!settings.helpDismissed) {
            val shape = RoundedCornerShape(14.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(pal.primarySoft)
                    .border(1.dp, pal.primary, shape)
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(str(R.string.how_it_works), color = pal.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, pal.ink, CircleShape)
                            .clickable { onSettings(settings.copy(helpDismissed = true)) },
                        contentAlignment = Alignment.Center
                    ) { Text("×", color = pal.ink, fontSize = 14.sp, fontWeight = FontWeight.Black) }
                }
                Spacer(Modifier.height(6.dp))
                Text(str(R.string.how_1), color = pal.ink, fontSize = 12.sp, lineHeight = 17.sp)
                Spacer(Modifier.height(4.dp))
                Text(str(R.string.how_2), color = pal.ink, fontSize = 12.sp, lineHeight = 17.sp)
                Spacer(Modifier.height(4.dp))
                Text(str(R.string.how_3), color = pal.ink, fontSize = 12.sp, lineHeight = 17.sp)
            }
            Spacer(Modifier.height(12.dp))
        }

        // Course template selector (opens the searchable bottom sheet)
        FieldLabel(str(R.string.course_template_optional))
        val selShape = RoundedCornerShape(12.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(selShape)
                .background(pal.card)
                .border(1.5.dp, if (selected != null) pal.primary else pal.border, selShape)
                .clickable { showPicker = true }
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selected?.let { it.name } ?: str(R.string.course_none_title),
                color = pal.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text("▸", color = pal.ink, fontSize = 14.sp, fontWeight = FontWeight.Black)
        }
        if (selected == null) {
            Spacer(Modifier.height(4.dp))
            Text(str(R.string.course_none_hint), color = pal.muted, fontSize = 11.5.sp)
        } else if (selected.isPartial) {
            Spacer(Modifier.height(4.dp))
            Text(str(R.string.partial_info), color = pal.gold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        // Course name
        FieldLabel(str(R.string.course_name_label))
        OutlinedTextField(
            value = nameValue,
            onValueChange = { typedName = it; nameEdited = true },
            singleLine = true,
            placeholder = { Text(str(R.string.course_name_placeholder), color = pal.muted, fontSize = 14.sp) },
            textStyle = TextStyle(fontSize = 14.sp, color = pal.ink),
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        // Date + Tee
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                FieldLabel(str(R.string.date_label))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(selShape)
                        .background(pal.card)
                        .border(1.dp, pal.border, selShape)
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(dateIso, color = pal.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("📅", fontSize = 13.sp)
                }
            }
            Column(Modifier.weight(1f)) {
                FieldLabel(str(R.string.tee_label))
                var teeMenu by remember { mutableStateOf(false) }
                Box {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(selShape)
                            .background(pal.card)
                            .border(1.dp, pal.border, selShape)
                            .clickable(enabled = tees.isNotEmpty()) { teeMenu = true }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            tee?.name ?: str(R.string.tee_none),
                            color = if (tees.isEmpty()) pal.muted else pal.ink,
                            fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                        )
                        Text("▾", color = pal.muted, fontSize = 12.sp)
                    }
                    DropdownMenu(expanded = teeMenu, onDismissRequest = { teeMenu = false }) {
                        for (t in tees) {
                            DropdownMenuItem(
                                text = { Text(t.name, fontWeight = if (t.name == tee?.name) FontWeight.Black else FontWeight.Normal) },
                                onClick = { teeName = t.name; teeMenu = false }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Holes toggle
        FieldLabel(str(R.string.holes_label))
        val canChoose18 = selected?.holes != 9
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip(
                text = str(R.string.holes_9), selected = holes == 9, onClick = { holes = 9 },
                modifier = Modifier.weight(1f)
            )
            Chip(
                text = str(R.string.holes_18), selected = holes == 18, onClick = { holes = 18 },
                modifier = Modifier.weight(1f), enabled = canChoose18
            )
        }
        Spacer(Modifier.height(14.dp))

        BigButton(
            text = str(R.string.start_round),
            onClick = { onStart(selected, nameValue, dateIso, tee, holes) }
        )

        // ── Course Templates management ──────────────────────────────────
        Spacer(Modifier.height(26.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(str(R.string.course_templates), color = pal.ink, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .border(1.5.dp, pal.primary, RoundedCornerShape(50))
                    .clickable { editingCourse = null; showEditor = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) { Text(str(R.string.add_template), color = pal.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Black) }
        }
        Spacer(Modifier.height(4.dp))
        Text(str(R.string.templates_hint), color = pal.muted, fontSize = 11.5.sp, lineHeight = 16.sp)
        Spacer(Modifier.height(3.dp))
        Text(str(R.string.course_count, courses.size), color = pal.gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = tplQuery,
            onValueChange = { tplQuery = it },
            singleLine = true,
            placeholder = { Text(str(R.string.search_courses_placeholder), color = pal.muted, fontSize = 13.5.sp) },
            textStyle = TextStyle(fontSize = 14.sp, color = pal.ink),
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        RegionChips(regions = regions, selected = tplRegion, onSelect = { tplRegion = it })

        val tplList = Core.orderPicker(courses, tplQuery, tplRegion, settings.recents, settings.favorites)
        val shown = tplList.take(30)
        Spacer(Modifier.height(10.dp))
        if (shown.isEmpty()) {
            Text(str(R.string.no_results), color = pal.muted, fontSize = 13.sp)
        }
        for (c in shown) {
            TemplateCard(
                c = c,
                isFav = settings.favorites.contains(c.id),
                isRecent = settings.recents.contains(c.id),
                isSelected = c.id == selectedId,
                onPick = { pickCourse(c) },
                onToggleFav = { onSettings(settings.copy(favorites = Core.toggleFavorite(settings.favorites, c.id))) },
                onEdit = { editingCourse = c; showEditor = true },
                onDelete = { deletingCourse = c }
            )
            Spacer(Modifier.height(8.dp))
        }
        if (tplList.size > shown.size) {
            Spacer(Modifier.height(2.dp))
            Text(
                str(R.string.course_count, tplList.size) + " · " + str(R.string.search_courses_placeholder),
                color = pal.muted, fontSize = 11.5.sp
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(attribution.ifEmpty { str(R.string.attribution) }, color = pal.muted, fontSize = 11.sp)
    }

    // ── Searchable course picker bottom sheet ───────────────────────────
    if (showPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = sheetState,
            containerColor = pal.bg
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(str(R.string.picker_title), color = pal.ink, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    singleLine = true,
                    placeholder = { Text(str(R.string.search_courses_placeholder), color = pal.muted, fontSize = 13.5.sp) },
                    textStyle = TextStyle(fontSize = 14.sp, color = pal.ink),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                RegionChips(regions = regions, selected = pickerRegion, onSelect = { pickerRegion = it })
                Spacer(Modifier.height(8.dp))
                val shape = RoundedCornerShape(12.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(if (selectedId == null) pal.primarySoft else pal.card)
                        .border(1.5.dp, if (selectedId == null) pal.primary else pal.border, shape)
                        .clickable { pickCourse(null); showPicker = false }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        str(R.string.start_without_course),
                        color = pal.ink, fontSize = 14.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f)
                    )
                    if (selectedId == null) Text("✓", color = pal.primary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
                val list = Core.orderPicker(courses, pickerQuery, pickerRegion, settings.recents, settings.favorites)
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                    items(list, key = { it.id }) { c ->
                        PickerRow(
                            c = c,
                            isFav = settings.favorites.contains(c.id),
                            isRecent = settings.recents.contains(c.id),
                            isSelected = c.id == selectedId,
                            onClick = { pickCourse(c); showPicker = false },
                            onToggleFav = { onSettings(settings.copy(favorites = Core.toggleFavorite(settings.favorites, c.id))) }
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    // ── Date picker ─────────────────────────────────────────────────────
    if (showDatePicker) {
        val initMillis = remember {
            try {
                LocalDate.parse(dateIso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            } catch (_: Throwable) {
                System.currentTimeMillis()
            }
        }
        val dpState = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dpState.selectedDateMillis
                    if (millis != null) {
                        // Selected millis is UTC midnight of the chosen calendar day: read it in UTC,
                        // so the round stores the LOCAL calendar date the user picked.
                        val d = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        dateIso = Core.isoDate(d.year, d.monthValue, d.dayOfMonth)
                    }
                    showDatePicker = false
                }) { Text(str(R.string.ok), color = pal.primary, fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(str(R.string.cancel), color = pal.muted) }
            }
        ) {
            DatePicker(state = dpState)
        }
    }

    // ── Template editor dialog ──────────────────────────────────────────
    if (showEditor) {
        TemplateEditorDialog(
            original = editingCourse,
            regions = regions,
            onDismiss = { showEditor = false },
            onSave = { c ->
                val others = settings.customCourses.filter { it.id != c.id }
                onSettings(settings.copy(customCourses = others + c))
                showEditor = false
            }
        )
    }

    // ── Delete / reset template confirmation ────────────────────────────
    val del = deletingCourse
    if (del != null) {
        val seededOverride = !del.custom || courses.any { it.id == del.id && !it.custom }
        AlertDialog(
            onDismissRequest = { deletingCourse = null },
            containerColor = pal.card,
            titleContentColor = pal.ink,
            textContentColor = pal.ink,
            title = { Text(str(R.string.delete_template), fontWeight = FontWeight.Black) },
            text = {
                Text(
                    del.name + "\n" + str(if (del.custom && seededOverride) R.string.delete_template_seeded_confirm else R.string.delete_template_confirm),
                    color = pal.ink, fontSize = 13.5.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSettings(settings.copy(customCourses = settings.customCourses.filter { it.id != del.id }))
                    if (selectedId == del.id) pickCourse(null)
                    deletingCourse = null
                }) { Text(str(R.string.delete), color = pal.danger, fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { deletingCourse = null }) { Text(str(R.string.cancel), color = pal.muted) }
            }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    val pal = LocalPalette.current
    Text(text, color = pal.muted, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 5.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegionChips(regions: List<String>, selected: String, onSelect: (String) -> Unit) {
    val all = listOf(Core.REGION_ALL) + regions.filter { it != Core.REGION_ALL }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (r in all) {
            val label = if (r == Core.REGION_ALL) str(R.string.region_all) else r
            Chip(text = label, selected = selected == r, onClick = { onSelect(r) }, small = true)
        }
    }
}

@Composable
private fun teeSummary(c: Course): String {
    if (c.tees.isEmpty()) return str(R.string.partial_info)
    return c.tees.joinToString(" · ") { t ->
        val parts = mutableListOf(t.name)
        t.yards?.let { parts.add(Core.fmtInt(it)) }
        if (t.rating != null && t.slope != null) parts.add(Core.fmt1(t.rating) + "/" + t.slope)
        parts.joinToString(" ")
    }
}

@Composable
private fun TemplateCard(
    c: Course,
    isFav: Boolean,
    isRecent: Boolean,
    isSelected: Boolean,
    onPick: () -> Unit,
    onToggleFav: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isSelected) pal.primarySoft else pal.card)
            .border(if (isSelected) 1.5.dp else 1.dp, if (isSelected) pal.primary else pal.border, shape)
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 12.dp)) {
            Column(Modifier.weight(1f).clickable(onClick = onPick)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(c.name, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    if (isRecent) {
                        Spacer(Modifier.width(6.dp))
                        Text(str(R.string.recent_tag), color = pal.gold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                    if (c.custom) {
                        Spacer(Modifier.width(6.dp))
                        Text(str(R.string.custom_tag), color = pal.gold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    (listOf(c.city, c.region).filter { it.isNotEmpty() } + str(R.string.holes_short, c.holes) +
                        (c.par?.let { listOf(str(R.string.par_word) + " $it") } ?: emptyList())).joinToString(" · "),
                    color = pal.muted, fontSize = 11.5.sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    teeSummary(c),
                    color = if (c.isPartial) pal.gold else pal.muted, fontSize = 11.5.sp,
                    fontWeight = if (c.isPartial) FontWeight.Bold else FontWeight.Normal, lineHeight = 15.sp
                )
            }
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (isFav) pal.gold else pal.card)
                    .border(1.dp, if (isFav) pal.gold else pal.border, CircleShape)
                    .clickable(onClick = onToggleFav),
                contentAlignment = Alignment.Center
            ) { Text(if (isFav) "★" else "☆", color = if (isFav) pal.onGold else pal.muted, fontSize = 16.sp) }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallOutlineButton(str(R.string.edit_template), pal.primary, Modifier.weight(1f), onEdit)
            SmallOutlineButton(str(R.string.delete_template), pal.danger, Modifier.weight(1f), onDelete)
        }
    }
}

@Composable
private fun SmallOutlineButton(text: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalPalette.current
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .border(1.2.dp, color, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = if (color == pal.primary) pal.ink else color, fontSize = 12.5.sp, fontWeight = FontWeight.Black) }
}

@Composable
private fun PickerRow(
    c: Course,
    isFav: Boolean,
    isRecent: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleFav: () -> Unit
) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(shape)
            .background(if (isSelected) pal.primarySoft else pal.card)
            .border(1.dp, if (isSelected) pal.primary else pal.border, shape)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.name, color = pal.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (isRecent) {
                    Spacer(Modifier.width(5.dp))
                    Text(str(R.string.recent_tag), color = pal.gold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                (listOf(c.city, c.region).filter { it.isNotEmpty() } + str(R.string.holes_short, c.holes) +
                    (c.par?.let { listOf(str(R.string.par_word) + " $it") } ?: emptyList())).joinToString(" · "),
                color = pal.muted, fontSize = 11.5.sp
            )
            Text(
                teeSummary(c), color = if (c.isPartial) pal.gold else pal.muted, fontSize = 11.sp,
                fontWeight = if (c.isPartial) FontWeight.Bold else FontWeight.Normal, lineHeight = 14.5.sp
            )
        }
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (isFav) pal.gold else pal.card)
                .border(1.dp, if (isFav) pal.gold else pal.border, CircleShape)
                .clickable(onClick = onToggleFav),
            contentAlignment = Alignment.Center
        ) { Text(if (isFav) "★" else "☆", color = if (isFav) pal.onGold else pal.muted, fontSize = 16.sp) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplateEditorDialog(
    original: Course?,
    regions: List<String>,
    onDismiss: () -> Unit,
    onSave: (Course) -> Unit
) {
    val pal = LocalPalette.current
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = pal.ink, unfocusedTextColor = pal.ink,
        focusedBorderColor = pal.primary, unfocusedBorderColor = pal.border,
        cursorColor = pal.primary, focusedContainerColor = pal.card, unfocusedContainerColor = pal.card
    )
    var name by remember { mutableStateOf(original?.name ?: "") }
    var city by remember { mutableStateOf(original?.city ?: "") }
    var region by remember { mutableStateOf(original?.region ?: regions.firstOrNull() ?: "LA") }
    var holes by remember { mutableStateOf(original?.holes ?: 18) }
    var parText by remember { mutableStateOf(original?.par?.toString() ?: "") }
    val firstTee = original?.tees?.firstOrNull()
    var teeName by remember { mutableStateOf(firstTee?.name ?: "") }
    var yardsText by remember { mutableStateOf(firstTee?.yards?.toString() ?: "") }
    var ratingText by remember { mutableStateOf(firstTee?.rating?.let { Core.fmt1(it) } ?: "") }
    var slopeText by remember { mutableStateOf(firstTee?.slope?.toString() ?: "") }
    var regionMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val errName = str(R.string.tpl_name_required)
    val errNumber = str(R.string.tpl_invalid_number)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.card,
        titleContentColor = pal.ink,
        textContentColor = pal.ink,
        title = { Text(str(if (original == null) R.string.new_template else R.string.edit_template), fontWeight = FontWeight.Black) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                FieldLabel(str(R.string.tpl_name))
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, textStyle = TextStyle(fontSize = 14.sp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                FieldLabel(str(R.string.tpl_city))
                OutlinedTextField(value = city, onValueChange = { city = it }, singleLine = true, textStyle = TextStyle(fontSize = 14.sp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                FieldLabel(str(R.string.tpl_region))
                Box {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).border(1.dp, pal.border, RoundedCornerShape(8.dp)).clickable { regionMenu = true }.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(region, color = pal.ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text("▾", color = pal.muted, fontSize = 12.sp)
                    }
                    DropdownMenu(expanded = regionMenu, onDismissRequest = { regionMenu = false }) {
                        for (r in regions) {
                            DropdownMenuItem(text = { Text(r) }, onClick = { region = r; regionMenu = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                FieldLabel(str(R.string.tpl_holes))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(str(R.string.holes_9), holes == 9, { holes = 9 }, Modifier.weight(1f), small = true)
                    Chip(str(R.string.holes_18), holes == 18, { holes = 18 }, Modifier.weight(1f), small = true)
                }
                Spacer(Modifier.height(8.dp))
                FieldLabel(str(R.string.tpl_par))
                OutlinedTextField(value = parText, onValueChange = { parText = it.filter { ch -> ch.isDigit() } }, singleLine = true, textStyle = TextStyle(fontSize = 14.sp), colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Text(str(R.string.tpl_tee_section), color = pal.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(6.dp))
                FieldLabel(str(R.string.tpl_tee_name))
                OutlinedTextField(value = teeName, onValueChange = { teeName = it }, singleLine = true, textStyle = TextStyle(fontSize = 14.sp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        FieldLabel(str(R.string.tpl_yards))
                        OutlinedTextField(value = yardsText, onValueChange = { yardsText = it.filter { ch -> ch.isDigit() } }, singleLine = true, textStyle = TextStyle(fontSize = 14.sp), colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    }
                    Column(Modifier.weight(1f)) {
                        FieldLabel(str(R.string.tpl_rating))
                        OutlinedTextField(value = ratingText, onValueChange = { ratingText = it.filter { ch -> ch.isDigit() || ch == '.' } }, singleLine = true, textStyle = TextStyle(fontSize = 14.sp), colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    }
                    Column(Modifier.weight(1f)) {
                        FieldLabel(str(R.string.tpl_slope))
                        OutlinedTextField(value = slopeText, onValueChange = { slopeText = it.filter { ch -> ch.isDigit() } }, singleLine = true, textStyle = TextStyle(fontSize = 14.sp), colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    }
                }
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = pal.danger, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val nm = name.trim()
                if (nm.isEmpty()) { error = errName; return@TextButton }
                val par: Int? = parText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                val yards: Int? = yardsText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                val rating: Double? = ratingText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                val slope: Int? = slopeText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                val badPar = parText.isNotBlank() && (par == null || par !in 27..80)
                val badYards = yardsText.isNotBlank() && (yards == null || yards !in 500..10000)
                val badRating = ratingText.isNotBlank() && (rating == null || rating !in 50.0..80.0)
                val badSlope = slopeText.isNotBlank() && (slope == null || slope !in 55..155)
                if (badPar || badYards || badRating || badSlope) { error = errNumber; return@TextButton }

                val newTee = Tee(name = teeName.trim().ifEmpty { "White" }, yards = yards, rating = rating, slope = slope)
                val unchangedTee = firstTee != null && newTee.copy(name = teeName.trim()) == firstTee.copy(name = teeName.trim()) &&
                    yards == firstTee.yards && rating == firstTee.rating && slope == firstTee.slope
                val tees: List<Tee> = when {
                    original != null && unchangedTee -> original.tees
                    yards == null && rating == null && slope == null && teeName.isBlank() -> original?.tees ?: emptyList()
                    else -> listOf(newTee)
                }
                val id = original?.id ?: ("custom-" + System.currentTimeMillis().toString())
                val saved = Course(
                    id = id,
                    name = nm,
                    city = city.trim(),
                    region = region,
                    holes = holes,
                    par = par ?: original?.par,
                    tees = tees,
                    holeInfo = original?.holeInfo ?: emptyList(),
                    custom = true
                )
                onSave(saved)
            }) { Text(str(R.string.save), color = pal.primary, fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(str(R.string.cancel), color = pal.muted) } }
    )
}
