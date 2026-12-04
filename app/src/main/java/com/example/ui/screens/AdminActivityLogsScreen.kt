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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLogCategory
import com.example.data.ActivitySeverity
import com.example.data.AdminAuditLog
import com.example.data.CoinTransaction
import com.example.data.UiState
import com.example.data.UnifiedActivityLogItem
import com.example.data.buildUnifiedActivityLogs
import com.example.data.filterUnifiedActivityLogs
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminActivityLogsScreen(
    adminLogsState: UiState<List<AdminAuditLog>>,
    coinTransactionsState: UiState<List<CoinTransaction>>,
    onBack: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_activity_logs_screen"),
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
                            .testTag("activity_logs_back_btn")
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
                                text = "Logs de Atividades",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LiveBadge(text = "AUDITORIA", accent = NeonCyan)
                        }
                        Text(
                            text = "Transações de moedas e ações críticas de moderação no Firestore",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        AdminActivityLogsTab(
            adminLogsState = adminLogsState,
            coinTransactionsState = coinTransactionsState,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
internal fun AdminActivityLogsTab(
    adminLogsState: UiState<List<AdminAuditLog>>,
    coinTransactionsState: UiState<List<CoinTransaction>>,
    modifier: Modifier = Modifier
) {
    val adminLogs = (adminLogsState as? UiState.Success)?.data.orEmpty()
    val coinTransactions = (coinTransactionsState as? UiState.Success)?.data.orEmpty()

    val unifiedItems = remember(adminLogs, coinTransactions) {
        buildUnifiedActivityLogs(
            adminLogs = adminLogs,
            coinTransactions = coinTransactions
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<ActivityLogCategory?>(null) }
    var onlyCritical by remember { mutableStateOf(false) }
    var selectedLogDetail by remember { mutableStateOf<UnifiedActivityLogItem?>(null) }

    val moderationCount = remember(unifiedItems) {
        unifiedItems.count { it.category == ActivityLogCategory.MODERATOR_CRITICAL }
    }
    val coinCount = remember(unifiedItems) {
        unifiedItems.count { it.category == ActivityLogCategory.COIN_TRANSACTION }
    }
    val configCount = remember(unifiedItems) {
        unifiedItems.count { it.category == ActivityLogCategory.ADMIN_CONFIG }
    }
    val criticalCount = remember(unifiedItems) {
        unifiedItems.count { it.severity == ActivitySeverity.CRITICAL }
    }

    val filteredItems = remember(unifiedItems, searchQuery, categoryFilter, onlyCritical) {
        filterUnifiedActivityLogs(
            items = unifiedItems,
            query = searchQuery,
            categoryFilter = categoryFilter,
            onlyCritical = onlyCritical
        )
    }

    val isBothLoading = adminLogsState is UiState.Loading && coinTransactionsState is UiState.Loading
    val isSyncing = adminLogsState is UiState.Loading || coinTransactionsState is UiState.Loading
    val auditError = (adminLogsState as? UiState.Error)?.message
    val coinError = (coinTransactionsState as? UiState.Error)?.message
    val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm:ss", Locale("pt", "BR")) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_activity_logs_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Executive Summary & Firestore Stream Status
        item {
            ElevatedCard(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = NightSurface),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("activity_logs_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    NeonCyan.copy(alpha = 0.16f),
                                    NightSurface.copy(alpha = 0.97f)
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
                                color = NeonCyan.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = NeonCyan)
                                }
                            }
                            Column {
                                Text(
                                    text = "Trilha de Auditoria em Tempo Real",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Coleções adminLogs + coinTransactions do Firestore",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        ActivityStreamStatusPill(
                            isSyncing = isSyncing,
                            hasError = auditError != null || coinError != null
                        )
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val compact = maxWidth < 380.dp
                        if (compact) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ActivitySummaryMetricTile(
                                        title = "Ações Críticas",
                                        value = "$criticalCount",
                                        accent = if (criticalCount > 0) AlertCoral else NeonCyan,
                                        onClick = { onlyCritical = !onlyCritical },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ActivitySummaryMetricTile(
                                        title = "Moedas",
                                        value = "$coinCount",
                                        accent = ArcadeGold,
                                        onClick = {
                                            categoryFilter = ActivityLogCategory.COIN_TRANSACTION
                                            onlyCritical = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                ActivitySummaryMetricTile(
                                    title = "Moderação & Total Rastreado",
                                    value = "$moderationCount moderação • ${unifiedItems.size} eventos",
                                    accent = VictoryMint,
                                    onClick = {
                                        categoryFilter = null
                                        onlyCritical = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ActivitySummaryMetricTile(
                                    title = "Críticos",
                                    value = "$criticalCount",
                                    accent = if (criticalCount > 0) AlertCoral else NeonCyan,
                                    onClick = { onlyCritical = !onlyCritical },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("activity_metric_critical")
                                )
                                ActivitySummaryMetricTile(
                                    title = "Moderação",
                                    value = "$moderationCount",
                                    accent = NeonMagenta,
                                    onClick = {
                                        categoryFilter = ActivityLogCategory.MODERATOR_CRITICAL
                                        onlyCritical = false
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("activity_metric_moderation")
                                )
                                ActivitySummaryMetricTile(
                                    title = "Moedas",
                                    value = "$coinCount",
                                    accent = ArcadeGold,
                                    onClick = {
                                        categoryFilter = ActivityLogCategory.COIN_TRANSACTION
                                        onlyCritical = false
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("activity_metric_coins")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Error banners for partial stream errors
        if (auditError != null) {
            item {
                GlassCard(borderColor = AlertCoral.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Erro ao ler adminLogs: $auditError",
                        color = AlertCoral,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
        if (coinError != null) {
            item {
                GlassCard(borderColor = AlertCoral.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Erro ao ler coinTransactions: $coinError",
                        color = AlertCoral,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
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
                        placeholder = { Text("Buscar por ação, moderador, jogador ou UID") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activity_logs_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = categoryFilter == null && !onlyCritical,
                                onClick = {
                                    categoryFilter = null
                                    onlyCritical = false
                                },
                                label = { Text("Todos (${unifiedItems.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan
                                ),
                                modifier = Modifier.testTag("activity_filter_all")
                            )
                        }
                        item {
                            FilterChip(
                                selected = categoryFilter == ActivityLogCategory.MODERATOR_CRITICAL,
                                onClick = {
                                    categoryFilter = if (categoryFilter == ActivityLogCategory.MODERATOR_CRITICAL) {
                                        null
                                    } else {
                                        ActivityLogCategory.MODERATOR_CRITICAL
                                    }
                                },
                                label = { Text("Moderação ($moderationCount)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Gavel,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonMagenta.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonMagenta
                                ),
                                modifier = Modifier.testTag("activity_filter_moderation")
                            )
                        }
                        item {
                            FilterChip(
                                selected = categoryFilter == ActivityLogCategory.COIN_TRANSACTION,
                                onClick = {
                                    categoryFilter = if (categoryFilter == ActivityLogCategory.COIN_TRANSACTION) {
                                        null
                                    } else {
                                        ActivityLogCategory.COIN_TRANSACTION
                                    }
                                },
                                label = { Text("Moedas ($coinCount)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.MonetizationOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ArcadeGold.copy(alpha = 0.22f),
                                    selectedLabelColor = ArcadeGold
                                ),
                                modifier = Modifier.testTag("activity_filter_coins")
                            )
                        }
                        item {
                            FilterChip(
                                selected = categoryFilter == ActivityLogCategory.ADMIN_CONFIG,
                                onClick = {
                                    categoryFilter = if (categoryFilter == ActivityLogCategory.ADMIN_CONFIG) {
                                        null
                                    } else {
                                        ActivityLogCategory.ADMIN_CONFIG
                                    }
                                },
                                label = { Text("Config ($configCount)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VictoryMint.copy(alpha = 0.22f),
                                    selectedLabelColor = VictoryMint
                                ),
                                modifier = Modifier.testTag("activity_filter_config")
                            )
                        }
                        item {
                            FilterChip(
                                selected = onlyCritical,
                                onClick = { onlyCritical = !onlyCritical },
                                label = { Text("Somente Críticos ($criticalCount)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AlertCoral.copy(alpha = 0.25f),
                                    selectedLabelColor = AlertCoral
                                ),
                                modifier = Modifier.testTag("activity_filter_critical")
                            )
                        }
                    }
                }
            }
        }

        // Timeline Results
        if (isBothLoading && unifiedItems.isEmpty()) {
            item {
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
                        CircularProgressIndicator(color = NeonCyan)
                        Text(
                            text = "Sincronizando logs e transações do Firestore...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (filteredItems.isEmpty()) {
            item {
                GlassCard(
                    borderColor = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (unifiedItems.isEmpty()) {
                                "Nenhuma atividade registrada no Firestore ainda."
                            } else {
                                "Nenhum log corresponde aos filtros atuais."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (unifiedItems.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    categoryFilter = null
                                    onlyCritical = false
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Limpar filtros", color = NeonCyan)
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val formattedDate = remember(item.createdAt) {
                    item.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Agora"
                }
                ActivityLogItemCard(
                    item = item,
                    formattedDate = formattedDate,
                    onClick = { selectedLogDetail = item }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    selectedLogDetail?.let { detail ->
        val detailDate = detail.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Agora"
        AlertDialog(
            onDismissRequest = { selectedLogDetail = null },
            containerColor = NightSurface,
            icon = {
                Icon(
                    imageVector = categoryIcon(detail.category),
                    contentDescription = null,
                    tint = severityAccent(detail.severity, detail.amountDelta)
                )
            },
            title = {
                Text(detail.badgeLabel, color = Color.White)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = detail.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    ActivityDetailLine("Categoria", detail.category.label)
                    ActivityDetailLine("Severidade", detail.severity.label)
                    ActivityDetailLine("Coleção Firestore", detail.sourceCollection)
                    ActivityDetailLine("ID do Documento", detail.firestoreDocId)
                    ActivityDetailLine("Ator / Moderador", detail.actorLabel)
                    ActivityDetailLine("Alvo", detail.targetLabel)
                    detail.amountDelta?.let { delta ->
                        val sign = if (delta > 0) "+$delta" else "$delta"
                        ActivityDetailLine("Variação de Moedas", "$sign moedas")
                    }
                    detail.balanceAfter?.let { balance ->
                        ActivityDetailLine("Saldo Pós-Operação", "$balance moedas")
                    }
                    ActivityDetailLine("Data / Hora", detailDate)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { selectedLogDetail = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Fechar", color = NeonCyan)
                }
            }
        )
    }
}

@Composable
private fun ActivityLogItemCard(
    item: UnifiedActivityLogItem,
    formattedDate: String,
    onClick: () -> Unit
) {
    val accent = severityAccent(item.severity, item.amountDelta)
    val icon = categoryIcon(item.category)

    ElevatedCard(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = NightSurface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("activity_log_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.14f),
                            NightSurface.copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        }
                    }
                    LiveBadge(text = item.badgeLabel, accent = accent)
                    if (item.severity == ActivitySeverity.CRITICAL) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AlertCoral.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "CRÍTICO",
                                style = MaterialTheme.typography.labelSmall,
                                color = AlertCoral,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcadeGold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.subtitle} • Alvo: ${item.targetLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                item.amountDelta?.let { delta ->
                    val isCredit = delta > 0L
                    val coinAccent = if (isCredit) VictoryMint else AlertCoral
                    val deltaText = if (isCredit) "+$delta 🪙" else "$delta 🪙"
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = coinAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, coinAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.labelLarge,
                            color = coinAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivitySummaryMetricTile(
    title: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActivityStreamStatusPill(
    isSyncing: Boolean,
    hasError: Boolean
) {
    val accent = when {
        hasError -> AlertCoral
        isSyncing -> ArcadeGold
        else -> VictoryMint
    }
    val label = when {
        hasError -> "Falha Sync"
        isSyncing -> "Sincronizando"
        else -> "Firestore Live"
    }
    val icon = when {
        hasError -> Icons.Rounded.WarningAmber
        isSyncing -> Icons.Rounded.CloudSync
        else -> Icons.Rounded.CloudDone
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ActivityDetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun severityAccent(severity: ActivitySeverity, amountDelta: Long?): Color = when {
    severity == ActivitySeverity.CRITICAL -> AlertCoral
    amountDelta != null && amountDelta > 0L -> VictoryMint
    amountDelta != null && amountDelta < 0L -> AlertCoral
    severity == ActivitySeverity.WARNING -> ArcadeGold
    else -> NeonCyan
}

private fun categoryIcon(category: ActivityLogCategory): ImageVector = when (category) {
    ActivityLogCategory.MODERATOR_CRITICAL -> Icons.Rounded.Gavel
    ActivityLogCategory.COIN_TRANSACTION -> Icons.Rounded.MonetizationOn
    ActivityLogCategory.ADMIN_CONFIG -> Icons.Rounded.Tune
}
