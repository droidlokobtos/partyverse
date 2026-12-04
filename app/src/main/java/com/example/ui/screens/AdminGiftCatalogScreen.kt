package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GiftEffectType
import com.example.data.GiftEvent
import com.example.data.UiState
import com.example.data.VirtualGift
import com.example.data.filterVirtualGifts
import com.example.ui.components.GiftEffectOverlay
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminGiftCatalogScreen(
    giftsState: UiState<List<VirtualGift>>,
    busyAction: Boolean = false,
    onSaveGift: (
        giftId: String?,
        name: String,
        emoji: String,
        coinCost: Long,
        xpBonus: Long,
        effectType: GiftEffectType,
        accentHex: Long,
        durationSec: Int,
        active: Boolean
    ) -> Unit,
    onToggleGiftActive: (VirtualGift) -> Unit,
    onDeleteGift: (VirtualGift) -> Unit,
    onSeedDefaultGifts: () -> Unit,
    onBack: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var previewGiftEvent by remember { mutableStateOf<GiftEvent?>(null) }
    var giftPendingDelete by remember { mutableStateOf<VirtualGift?>(null) }
    var showEditorForCreate by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("admin_gift_catalog_screen"),
            containerColor = NightVoid,
            contentColor = Color.White,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = NightVoid,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gift_catalog_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Voltar"
                            )
                        }
                    },
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Catálogo de Presentes",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                LiveBadge(text = "FIRESTORE", accent = NeonMagenta)
                            }
                            Text(
                                text = "Visualize, edite ou remova presentes da coleção em tempo real",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        if (busyAction) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(end = 16.dp)
                                    .size(22.dp),
                                strokeWidth = 2.dp,
                                color = NeonMagenta
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { showEditorForCreate = true },
                    containerColor = NeonMagenta,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Novo Presente") },
                    modifier = Modifier.testTag("gift_catalog_fab")
                )
            }
        ) { innerPadding ->
            AdminGiftsTab(
                giftsState = giftsState,
                busyAction = busyAction,
                externalCreateRequest = showEditorForCreate,
                onConsumeExternalCreateRequest = { showEditorForCreate = false },
                onSaveGift = onSaveGift,
                onToggleGiftActive = onToggleGiftActive,
                onDeleteGift = { gift -> giftPendingDelete = gift },
                onSeedDefaultGifts = onSeedDefaultGifts,
                onPreviewEffect = { previewGiftEvent = it },
                modifier = Modifier.padding(innerPadding)
            )
        }

        GiftEffectOverlay(
            event = previewGiftEvent,
            onFinished = { previewGiftEvent = null }
        )
    }

    giftPendingDelete?.let { targetGift ->
        AlertDialog(
            onDismissRequest = { giftPendingDelete = null },
            containerColor = NightSurface,
            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = AlertCoral) },
            title = { Text("Excluir presente ${targetGift.emoji}?", color = Color.White) },
            text = {
                Text(
                    "O presente \"${targetGift.name}\" será removido permanentemente da coleção gifts no Firestore.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        giftPendingDelete = null
                        onDeleteGift(targetGift)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral, contentColor = Color.White),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Deletar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { giftPendingDelete = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Cancelar", color = Color.White)
                }
            }
        )
    }
}

@Composable
internal fun AdminGiftsTab(
    giftsState: UiState<List<VirtualGift>>,
    busyAction: Boolean,
    externalCreateRequest: Boolean = false,
    onConsumeExternalCreateRequest: () -> Unit = {},
    onSaveGift: (
        giftId: String?,
        name: String,
        emoji: String,
        coinCost: Long,
        xpBonus: Long,
        effectType: GiftEffectType,
        accentHex: Long,
        durationSec: Int,
        active: Boolean
    ) -> Unit,
    onToggleGiftActive: (VirtualGift) -> Unit,
    onDeleteGift: (VirtualGift) -> Unit,
    onSeedDefaultGifts: () -> Unit,
    onPreviewEffect: (GiftEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val gifts = (giftsState as? UiState.Success)?.data ?: emptyList()

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableIntStateOf(0) } // 0=Todos, 1=Ativos, 2=Pausados
    var effectFilter by remember { mutableStateOf<GiftEffectType?>(null) }

    var editorVisible by remember { mutableStateOf(false) }
    var editingGift by remember { mutableStateOf<VirtualGift?>(null) }

    if (externalCreateRequest) {
        editingGift = null
        editorVisible = true
        onConsumeExternalCreateRequest()
    }

    val activeCount = remember(gifts) { gifts.count { it.active } }
    val pausedCount = remember(gifts) { gifts.count { !it.active } }
    val filteredGifts = remember(gifts, searchQuery, statusFilter, effectFilter) {
        filterVirtualGifts(
            gifts = gifts,
            query = searchQuery,
            statusFilter = statusFilter,
            effectFilter = effectFilter
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_gifts_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header & Summary Banner of the Gift Catalog
        item {
            ElevatedCard(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = NightSurface),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gift_catalog_header_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    NeonMagenta.copy(alpha = 0.20f),
                                    NightSurface.copy(alpha = 0.96f)
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = NeonMagenta.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.6f)),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = null,
                                        tint = NeonMagenta
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Catálogo de Presentes",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "${gifts.size} itens no Firestore • $activeCount ativos • $pausedCount pausados",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = VictoryMint.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, VictoryMint.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = VictoryMint,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${filteredGifts.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VictoryMint,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                editingGift = null
                                editorVisible = true
                            },
                            enabled = !busyAction,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonMagenta,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("gift_create_new_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Novo Presente", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = onSeedDefaultGifts,
                            enabled = !busyAction,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArcadeGold),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("gift_seed_defaults_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Popular 5 Padrão", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Search & Filter Controls
        item {
            GlassCard(
                borderColor = NeonCyan.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Limpar busca",
                                        tint = Color.White
                                    )
                                }
                            }
                        },
                        placeholder = { Text("Buscar por nome, emoji, efeito ou ID") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gift_catalog_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val statusOptions = listOf(
                            Triple(0, "Todos (${gifts.size})", NeonCyan),
                            Triple(1, "Ativos ($activeCount)", VictoryMint),
                            Triple(2, "Pausados ($pausedCount)", AlertCoral)
                        )
                        items(statusOptions) { (id, label, accent) ->
                            FilterChip(
                                selected = statusFilter == id,
                                onClick = { statusFilter = id },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = accent
                                ),
                                modifier = Modifier.testTag("gift_catalog_status_filter_$id")
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = effectFilter == null,
                                onClick = { effectFilter = null },
                                label = { Text("Todos Efeitos") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonMagenta.copy(alpha = 0.22f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        items(GiftEffectType.entries) { effect ->
                            FilterChip(
                                selected = effectFilter == effect,
                                onClick = { effectFilter = if (effectFilter == effect) null else effect },
                                label = { Text(effect.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonMagenta.copy(alpha = 0.24f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // Firestore Collection Items List
        when (giftsState) {
            is UiState.Loading -> item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = NeonMagenta)
                        Text(
                            text = "Carregando catálogo do Firestore...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is UiState.Error -> item {
                GlassCard(
                    borderColor = AlertCoral.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = giftsState.message,
                        color = AlertCoral,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is UiState.Success -> {
                if (gifts.isEmpty()) {
                    item {
                        GlassCard(
                            borderColor = NeonCyan.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = NeonMagenta,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "Catálogo de presentes vazio",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Crie seu primeiro presente personalizado ou popule os 5 presentes padrão na coleção do Firestore.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        editingGift = null
                                        editorVisible = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Criar Primeiro Presente")
                                }
                            }
                        }
                    }
                } else if (filteredGifts.isEmpty()) {
                    item {
                        GlassCard(
                            borderColor = NeonCyan.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Nenhum presente encontrado para os filtros aplicados.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = {
                                        searchQuery = ""
                                        statusFilter = 0
                                        effectFilter = null
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Limpar filtros", color = NeonCyan)
                                }
                            }
                        }
                    }
                } else {
                    items(filteredGifts, key = { it.id }) { gift ->
                        GiftCatalogItemCard(
                            gift = gift,
                            busyAction = busyAction,
                            onToggleActive = { onToggleGiftActive(gift) },
                            onPreviewEffect = {
                                onPreviewEffect(
                                    GiftEvent(
                                        id = "preview_${gift.id}_${System.currentTimeMillis()}",
                                        senderName = "Admin",
                                        recipientName = "Festa Ao Vivo",
                                        giftId = gift.id,
                                        giftName = gift.name,
                                        giftEmoji = gift.emoji,
                                        coinCost = gift.coinCost,
                                        xpBonus = gift.xpBonus,
                                        effectType = gift.effectType,
                                        accentHex = gift.accentColorLong,
                                        durationSec = gift.durationSec
                                    )
                                )
                            },
                            onEdit = {
                                editingGift = gift
                                editorVisible = true
                            },
                            onDelete = { onDeleteGift(gift) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (editorVisible) {
        GiftEditorDialog(
            initialGift = editingGift,
            busyAction = busyAction,
            onDismiss = { editorVisible = false },
            onPreviewEffect = onPreviewEffect,
            onSave = { name, emoji, coinCost, xpBonus, effectType, accentHex, durationSec, active ->
                onSaveGift(
                    editingGift?.id,
                    name,
                    emoji,
                    coinCost,
                    xpBonus,
                    effectType,
                    accentHex,
                    durationSec,
                    active
                )
                editorVisible = false
                editingGift = null
            }
        )
    }
}

@Composable
fun GiftCatalogItemCard(
    gift: VirtualGift,
    busyAction: Boolean,
    onToggleActive: () -> Unit,
    onPreviewEffect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(gift.accentColorLong)
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = NightSurface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 5.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_gift_card_${gift.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = if (gift.active) 0.16f else 0.06f),
                            NightSurface.copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(14.dp),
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
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = accent.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(gift.emoji, fontSize = 26.sp)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = gift.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (gift.active) VictoryMint.copy(alpha = 0.18f) else AlertCoral.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (gift.active) "Ativo" else "Pausado",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (gift.active) VictoryMint else AlertCoral,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${gift.parsedEffectType.label} • ID: ${gift.id.take(12)}${if (gift.id.length > 12) "…" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = gift.active,
                    onCheckedChange = { onToggleActive() },
                    enabled = !busyAction,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NightVoid,
                        checkedTrackColor = VictoryMint
                    ),
                    modifier = Modifier.testTag("gift_active_switch_${gift.id}")
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    NeonStatPill(
                        icon = Icons.Rounded.MonetizationOn,
                        label = "${gift.coinCost} moedas",
                        accent = ArcadeGold
                    )
                }
                item {
                    NeonStatPill(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "+${gift.xpBonus} XP",
                        accent = VictoryMint
                    )
                }
                item {
                    NeonStatPill(
                        icon = Icons.Rounded.Timer,
                        label = "${gift.clampedDurationSec}s",
                        accent = accent
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compact = maxWidth < 360.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPreviewEffect,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("gift_preview_btn_${gift.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = if (compact) "Testar efeito" else null,
                            modifier = Modifier.size(16.dp)
                        )
                        if (!compact) {
                            Spacer(Modifier.width(4.dp))
                            Text("Efeito", maxLines = 1)
                        }
                    }

                    FilledTonalButton(
                        onClick = onEdit,
                        enabled = !busyAction,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = NeonCyan.copy(alpha = 0.20f),
                            contentColor = NeonCyan
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("gift_edit_btn_${gift.id}")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Editar", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onDelete,
                        enabled = !busyAction,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCoral),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("gift_delete_btn_${gift.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = "Deletar presente",
                            modifier = Modifier.size(18.dp)
                        )
                        if (!compact) {
                            Spacer(Modifier.width(4.dp))
                            Text("Deletar", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GiftEditorDialog(
    initialGift: VirtualGift?,
    busyAction: Boolean,
    onDismiss: () -> Unit,
    onPreviewEffect: (GiftEvent) -> Unit,
    onSave: (
        name: String,
        emoji: String,
        coinCost: Long,
        xpBonus: Long,
        effectType: GiftEffectType,
        accentHex: Long,
        durationSec: Int,
        active: Boolean
    ) -> Unit
) {
    val isEditing = initialGift != null
    var nameInput by remember(initialGift) { mutableStateOf(initialGift?.name ?: "Estrela VIP") }
    var emojiInput by remember(initialGift) { mutableStateOf(initialGift?.emoji ?: "🌟") }
    var costInput by remember(initialGift) { mutableStateOf((initialGift?.coinCost ?: 100L).toString()) }
    var xpInput by remember(initialGift) { mutableStateOf((initialGift?.xpBonus ?: 60L).toString()) }
    var selectedEffect by remember(initialGift) {
        mutableStateOf(initialGift?.parsedEffectType ?: GiftEffectType.SPARKLE_BURST)
    }
    var selectedColorHex by remember(initialGift) {
        mutableLongStateOf(initialGift?.accentColorLong ?: 0xFF00E5FFL)
    }
    var durationSec by remember(initialGift) {
        mutableIntStateOf(initialGift?.clampedDurationSec ?: 4)
    }
    var giftActive by remember(initialGift) { mutableStateOf(initialGift?.active ?: true) }

    val emojiOptions = remember { listOf("🌟", "💖", "🚀", "🎆", "👑", "💎", "🎤", "🔥") }
    val colorOptions = remember {
        listOf(
            0xFF00E5FFL,
            0xFFFF2E93L,
            0xFFFFD166L,
            0xFF00E699L,
            0xFF7B2DFFL,
            0xFFFF6B6BL
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightSurface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CardGiftcard,
                contentDescription = null,
                tint = NeonMagenta
            )
        },
        title = {
            Text(
                text = if (isEditing) "Editar Presente" else "Criar Presente & Efeito",
                color = Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 32) nameInput = it },
                    label = { Text("Nome do presente (2-32)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gift_name_input")
                )

                Text("Ícone do presente:", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(emojiOptions) { emoji ->
                        val selected = emojiInput == emoji
                        Surface(
                            shape = CircleShape,
                            color = if (selected) NeonMagenta.copy(alpha = 0.25f) else NightSurfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (selected) NeonMagenta else Color.White.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { emojiInput = emoji }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = costInput,
                        onValueChange = { costInput = it.filter(Char::isDigit).take(6) },
                        label = { Text("Preço (Moedas)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gift_cost_input")
                    )
                    OutlinedTextField(
                        value = xpInput,
                        onValueChange = { xpInput = it.filter(Char::isDigit).take(5) },
                        label = { Text("Bônus XP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gift_xp_input")
                    )
                }

                Text("Efeito de Animação na Sala:", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GiftEffectType.entries) { effect ->
                        FilterChip(
                            selected = selectedEffect == effect,
                            onClick = { selectedEffect = effect },
                            label = { Text(effect.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(selectedColorHex).copy(alpha = 0.24f),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("gift_effect_chip_${effect.name}")
                        )
                    }
                }

                Text("Cor Neon & Duração (${durationSec}s):", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(colorOptions) { hex ->
                        val selected = selectedColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Cor selecionada",
                                        tint = NightVoid,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4, 6).forEach { sec ->
                        FilterChip(
                            selected = durationSec == sec,
                            onClick = { durationSec = sec },
                            label = { Text("${sec}s") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Disponível nas salas ao vivo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = giftActive,
                        onCheckedChange = { giftActive = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NightVoid,
                            checkedTrackColor = VictoryMint
                        )
                    )
                }

                OutlinedButton(
                    onClick = {
                        onPreviewEffect(
                            GiftEvent(
                                id = "preview_${System.currentTimeMillis()}",
                                senderName = "Admin",
                                recipientName = "Palco Principal",
                                giftName = nameInput.ifBlank { "Presente" },
                                giftEmoji = emojiInput.ifBlank { "🎁" },
                                coinCost = (costInput.toLongOrNull() ?: 100L).coerceAtLeast(1L),
                                xpBonus = xpInput.toLongOrNull() ?: 60L,
                                effectType = selectedEffect.name,
                                accentHex = selectedColorHex,
                                durationSec = durationSec.toLong()
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gift_preview_effect_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Testar Efeito")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        nameInput,
                        emojiInput,
                        (costInput.toLongOrNull() ?: 50L).coerceAtLeast(1L),
                        xpInput.toLongOrNull() ?: 25L,
                        selectedEffect,
                        selectedColorHex,
                        durationSec,
                        giftActive
                    )
                },
                enabled = !busyAction && nameInput.trim().length >= 2,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = Color.White),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("gift_save_btn")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isEditing) "Salvar" else "Criar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancelar", color = Color.White)
            }
        }
    )
}
