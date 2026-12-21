package com.example.ui.screens.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAcademyText
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.PureWhite

private enum class LearningFilterGroup(val label: String) {
    ALL("All Topics"),
    FOUNDATIONS("Foundations"),
    TECHNIQUE("Kicks & Forms"),
    SPARRING("Sparring & Defense")
}

private data class TaekwondoCurriculumModule(
    val id: String,
    val number: Int,
    val title: String,
    val koreanTerm: String,
    val group: LearningFilterGroup,
    val beltFocus: String,
    val summary: String,
    val keyPoints: List<String>,
    val safetyNote: String,
    val icon: ImageVector
)

private val learningModules = listOf(
    TaekwondoCurriculumModule(
        id = "history_philosophy",
        number = 1,
        title = "History & Philosophy",
        koreanTerm = "Taekwondo Dojang Tenets",
        group = LearningFilterGroup.FOUNDATIONS,
        beltFocus = "All Belts",
        summary = "Origins of Korean Taekwondo and the 5 Tenets practiced on and off the mat.",
        keyPoints = listOf(
            "Courtesy (Ye-Ui): Bowing upon entering the Dojang, respecting masters and peers.",
            "Integrity (Yom-Chi): Honesty in training, grading, and accountability.",
            "Perseverance (In-Nae): Consistent effort through difficult drills.",
            "Self-Control (Guk-Gi): Precision and restraint during sparring and techniques.",
            "Indomitable Spirit (Baekjul Boolgool): Courage under pressure without arrogance."
        ),
        safetyNote = "Philosophy is evaluated orally and through Dojang conduct at every belt test.",
        icon = Icons.Default.HistoryEdu
    ),
    TaekwondoCurriculumModule(
        id = "basic_stances",
        number = 2,
        title = "Basic Stances",
        koreanTerm = "Seogi",
        group = LearningFilterGroup.FOUNDATIONS,
        beltFocus = "White – Yellow",
        summary = "Balanced lower-body posture creating power, stability, and quick footwork transitions.",
        keyPoints = listOf(
            "Ap Seogi (Walking Stance): One natural step length, front knee straight.",
            "Ap Kubi (Front Long Stance): 1.5 shoulder lengths, front knee bent, back leg straight.",
            "Juchum Seogi (Horse Riding Stance): Wide parallel feet, knees bent outward.",
            "Dwit Kubi (Back Stance): L-shaped foot alignment with ~70% weight on the rear leg."
        ),
        safetyNote = "Keep knees aligned over toes and avoid locking joints abruptly.",
        icon = Icons.Default.FitnessCenter
    ),
    TaekwondoCurriculumModule(
        id = "punches_blocks",
        number = 3,
        title = "Punches & Blocks",
        koreanTerm = "Jireugi & Makgi",
        group = LearningFilterGroup.FOUNDATIONS,
        beltFocus = "White – Green",
        summary = "Core upper-body defensive blocks and straight strikes using hip rotation.",
        keyPoints = listOf(
            "Arae Makgi (Low Block): Protects lower torso from front kicks.",
            "Momtong Makgi (Middle Inward Block): Deflects mid-section strikes.",
            "Olgul Makgi (High Rising Block): Shields the head from downward strikes.",
            "Momtong Jireugi (Middle Punch): Strike with the first two knuckles aligned with the wrist."
        ),
        safetyNote = "Always return the opposite fist tightly to the hip (Hikite) for balance and power.",
        icon = Icons.Default.PanTool
    ),
    TaekwondoCurriculumModule(
        id = "basic_kicks",
        number = 4,
        title = "Basic Kicks",
        koreanTerm = "Chagi",
        group = LearningFilterGroup.TECHNIQUE,
        beltFocus = "White – Blue",
        summary = "Chamber, extension, snap, and re-chamber mechanics for foundational kicks.",
        keyPoints = listOf(
            "Ap Chagi (Front Snap Kick): Strike with the ball of the foot (Apchuk).",
            "Dollyo Chagi (Roundhouse Kick): Pivot standing foot 180° and strike with instep.",
            "Yop Chagi (Side Kick): Thrust heel along a straight line using the foot blade.",
            "Naeryo Chagi (Axe Kick): Raise leg high and bring heel downward cleanly."
        ),
        safetyNote = "Always warm up hamstrings and hips before high extensions.",
        icon = Icons.Default.SportsMartialArts
    ),
    TaekwondoCurriculumModule(
        id = "advanced_kicks",
        number = 5,
        title = "Advanced Kicks",
        koreanTerm = "Gogeup Chagi",
        group = LearningFilterGroup.TECHNIQUE,
        beltFocus = "Blue – Black",
        summary = "Spinning, back, and jumping combinations requiring spatial awareness and timing.",
        keyPoints = listOf(
            "Dwit Chagi (Back Kick): Turn over the shoulder and drive heel straight back.",
            "Dwi Huryo Chagi (Spinning Hook Kick): Track target first before releasing the whip.",
            "Twieo Ap / Yop Chagi (Jumping Kicks): Tuck knee sharply at apex of jump.",
            "Double Dollyo & Step-up Combinations: Maintain guard hands throughout pivots."
        ),
        safetyNote = "Practice spinning drills slowly with partner pads before full speed.",
        icon = Icons.Default.SportsMartialArts
    ),
    TaekwondoCurriculumModule(
        id = "poomsae_forms",
        number = 6,
        title = "Poomsae (Forms)",
        koreanTerm = "Taegeuk 1–8 Jang",
        group = LearningFilterGroup.TECHNIQUE,
        beltFocus = "Yellow – Red/Black",
        summary = "Choreographed defensive and offensive patterns demonstrating rhythm, breath, and precision.",
        keyPoints = listOf(
            "Taegeuk Il (1) Jang: Heaven (Geon) — Walking stance, low block, front kick.",
            "Taegeuk I (2) & Sam (3) Jang: Joy & Fire — High punches and knife-hand transitions.",
            "Taegeuk Sa (4) – Chil (7) Jang: Back stance blocks, side kicks, elbow/knee control.",
            "Taegeuk Pal (8) Jang: Black Belt preparation — Jumping front kick and double blocks."
        ),
        safetyNote = "End your final Kiap on the exact starting spot (Won-jeom) to verify stance consistency.",
        icon = Icons.Default.MenuBook
    ),
    TaekwondoCurriculumModule(
        id = "sparring_rules",
        number = 7,
        title = "Sparring Rules",
        koreanTerm = "Kyorugi Competition Rules",
        group = LearningFilterGroup.SPARRING,
        beltFocus = "Green – Black",
        summary = "World Taekwondo competition scoring zones, legal techniques, and Gam-jeom penalties.",
        keyPoints = listOf(
            "Valid Trunk Kick: 2 pts; Turning Trunk Kick: 4 pts; Head Kick: 3 pts; Turning Head: 5 pts.",
            "Valid Punch to Trunk Protector: 1 pt.",
            "Gam-jeom (Penalty -1 to opponent's favor): Falling, grabbing, stepping out of bounds, hitting below belt.",
            "Full protective gear (Hogu, headgear, forearm/shin guards, groin guard, mouthguard) mandatory."
        ),
        safetyNote = "Listen immediately to 'Kal-yeo' (Break) and 'Geu-man' (Stop) from the referee.",
        icon = Icons.Default.Gavel
    ),
    TaekwondoCurriculumModule(
        id = "self_defense",
        number = 8,
        title = "Self-Defense",
        koreanTerm = "Hoshinsul",
        group = LearningFilterGroup.SPARRING,
        beltFocus = "Blue – Black",
        summary = "Practical situational awareness, de-escalation, wrist escapes, and balance control.",
        keyPoints = listOf(
            "Awareness & Distance: Keep clear exit paths and calm verbal boundaries.",
            "Wrist Escapes: Rotate toward the attacker's thumb (weakest grip point).",
            "Bear-Hug Releases: Drop center of gravity, create space, and exit safely.",
            "Breakfalls (Nakbeop): Tuck chin to chest and slap mat with forearm to protect head."
        ),
        safetyNote = "Self-defense techniques are only practiced under coach supervision with partner tapping.",
        icon = Icons.Default.Security
    ),
    TaekwondoCurriculumModule(
        id = "korean_terminology",
        number = 9,
        title = "Korean Terminology",
        koreanTerm = "Dojang Commands & Numbers",
        group = LearningFilterGroup.FOUNDATIONS,
        beltFocus = "All Belts",
        summary = "Essential Dojang commands, class etiquette phrases, and Korean counting 1 to 10.",
        keyPoints = listOf(
            "Commands: Charyeot (Attention), Gyeongnye (Bow), Junbi (Ready), Sijak (Begin), Guman (Stop).",
            "Respect: Sabumnim (Instructor), Gwanjangnim (Grandmaster/Head), Kamsahamnida (Thank you).",
            "Uniform: Dobok (Uniform), Ti (Belt), Dojang (Training Hall).",
            "Numbers 1–10: Hana, Dul, Set, Net, Daseot, Yeoseot, Ilgop, Yeodeol, Ahop, Yeol."
        ),
        safetyNote = "Pronunciation and command response are tested during belt promotions.",
        icon = Icons.Default.Translate
    )
)

@Composable
fun StudentLearningCentreScreen(
    viewModel: StudentPortalViewModel,
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val text = LocalAcademyText.current
    val currentBelt = state.portalData?.student?.belt?.takeIf { it.isNotBlank() } ?: "White Belt"

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(LearningFilterGroup.ALL) }
    var expandedId by remember { mutableStateOf<String?>("history_philosophy") }

    val filteredModules = remember(searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        learningModules.filter { mod ->
            val groupMatch = selectedFilter == LearningFilterGroup.ALL || mod.group == selectedFilter
            val searchMatch = q.isBlank() ||
                mod.title.lowercase().contains(q) ||
                mod.koreanTerm.lowercase().contains(q) ||
                mod.summary.lowercase().contains(q) ||
                mod.beltFocus.lowercase().contains(q)
            groupMatch && searchMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackground)
    ) {
        StudentTopBar(
            eyebrow = "CURRICULUM",
            title = text.learningCentre,
            onBack = onBack
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("student_learning_centre_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = NavyDeep),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_learning_centre_hero")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(NavyElevated, NavyDeep)))
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "BIRUK TAEKWONDO CURRICULUM",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldBright
                            )
                            Text(
                                text = "9 Core Study Modules",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite
                            )
                            Text(
                                text = "Study guide tailored alongside your current rank: $currentBelt.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search stances, kicks, poomsae, Korean terms…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.iconTint) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search", tint = colors.textSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.brandHeading,
                            unfocusedBorderColor = colors.divider,
                            focusedContainerColor = colors.cardSurface,
                            unfocusedContainerColor = colors.cardSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("learning_centre_search_input")
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LearningFilterGroup.entries) { grp ->
                            FilterChip(
                                selected = selectedFilter == grp,
                                onClick = { selectedFilter = grp },
                                label = { Text(grp.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyDeep,
                                    selectedLabelColor = GoldBright,
                                    containerColor = colors.cardSurface,
                                    labelColor = colors.textPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedFilter == grp,
                                    borderColor = colors.divider,
                                    selectedBorderColor = GoldPrimary
                                ),
                                modifier = Modifier.testTag("learning_filter_${grp.name.lowercase()}")
                            )
                        }
                    }
                }

                if (filteredModules.isEmpty()) {
                    item {
                        StudentEmptyStateCard(
                            icon = Icons.Default.SportsKabaddi,
                            title = "No Matching Modules",
                            description = "Try clearing your search or selecting All Topics.",
                            testTag = "learning_centre_empty_card"
                        )
                    }
                } else {
                    items(filteredModules, key = { it.id }) { mod ->
                        val expanded = expandedId == mod.id
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = BorderStroke(1.dp, if (expanded) GoldPrimary.copy(alpha = 0.7f) else colors.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                                .clickable { expandedId = if (expanded) null else mod.id }
                                .testTag("learning_module_${mod.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(shape = RoundedCornerShape(12.dp), color = colors.goldChipBg) {
                                            Icon(
                                                imageVector = mod.icon,
                                                contentDescription = mod.title,
                                                tint = colors.goldChipFg,
                                                modifier = Modifier.padding(10.dp).size(22.dp)
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "MODULE ${mod.number} • ${mod.beltFocus.uppercase()}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = colors.brandHeading
                                            )
                                            Text(
                                                text = mod.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = mod.koreanTerm,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (expanded) "Collapse" else "Expand",
                                        tint = colors.textSecondary
                                    )
                                }

                                Text(mod.summary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)

                                AnimatedVisibility(visible = expanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        HorizontalDivider(color = colors.divider)
                                        mod.keyPoints.forEach { point ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text("•", color = GoldPrimary, fontWeight = FontWeight.Bold)
                                                Text(point, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                            }
                                        }
                                        Surface(shape = RoundedCornerShape(10.dp), color = colors.infoBg, modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = "Dojang Tip: ${mod.safetyNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.infoFg,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardSurface,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Additional coach-uploaded training videos and PDF manuals will appear here automatically when backend curriculum sync is enabled.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
