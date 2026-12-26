package com.lessphone.launcher.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lessphone.launcher.data.model.AppInfo
import com.lessphone.launcher.data.model.UserSettings
import com.lessphone.launcher.ui.components.MinimalChip
import com.lessphone.launcher.ui.components.MinimalTopBar
import com.lessphone.launcher.ui.components.NotificationDot
import kotlinx.coroutines.launch

private enum class DrawerFilter(val label: String) {
    ALL("All"),
    FAVOURITES("Favourites"),
    HIDDEN("Hidden")
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun AppDrawerScreen(
    allApps: List<AppInfo>,
    favouritesOrder: List<String>,
    hiddenApps: Set<String>,
    mindfulPauseApps: Set<String>,
    recentSearches: List<String>,
    activeNotificationPackages: Set<String>,
    settings: UserSettings,
    autoFocusSearch: Boolean,
    onBack: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onMoveFavourite: (String, Int) -> Unit,
    onToggleHidden: (String) -> Unit,
    onToggleMindfulPause: (String) -> Unit,
    onRenameApp: (String, String?) -> Unit,
    onSaveRecentSearch: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(DrawerFilter.ALL) }
    var selectedApp by remember { mutableStateOf<AppInfo?>(null) }
    var renamingApp by remember { mutableStateOf<AppInfo?>(null) }
    var renameText by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val filtered = remember(allApps, favouritesOrder, hiddenApps, query, filter) {
        val q = query.trim().lowercase()
        val base = when (filter) {
            DrawerFilter.ALL -> allApps.filter { it.packageName !in hiddenApps }
            DrawerFilter.FAVOURITES -> {
                val map = allApps.associateBy { it.packageName }
                favouritesOrder.mapNotNull { map[it] }
            }
            DrawerFilter.HIDDEN -> allApps.filter { it.packageName in hiddenApps }
        }
        if (q.isEmpty()) base else base.filter { it.label.lowercase().contains(q) }
    }

    // Optional auto-launch when typing narrows down to a single app
    LaunchedEffect(query, filtered.size, settings.autoLaunchSingleResult) {
        if (settings.autoLaunchSingleResult && query.trim().length >= 2 && filtered.size == 1) {
            val target = filtered.first()
            onSaveRecentSearch(query)
            query = ""
            onLaunchApp(target)
        }
    }

    val availableLetters = remember(filtered, filter) {
        if (filter != DrawerFilter.ALL) emptyList()
        else filtered.map { it.label.firstOrNull()?.uppercaseChar() ?: '#' }.distinct()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 640.dp)) {
            MinimalTopBar(
                title = "Apps",
                subtitle = "${filtered.size} shown · hold an app to manage",
                onBack = onBack
            )

            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (query.trim().length >= 2) {
                                onSaveRecentSearch(query)
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { searchFocused = it.isFocused }
                )

                // Show recent searches only when user clicks/focuses the search bar with empty query
                if (searchFocused && query.isEmpty() && recentSearches.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECENT SEARCHES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { onClearRecentSearches() }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentSearches.forEach { term ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                    .clickable {
                                        query = term
                                        onSaveRecentSearch(term)
                                    }
                                    .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = term,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "×",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clickable { onRemoveRecentSearch(term) }
                                        .padding(horizontal = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DrawerFilter.entries.forEach { f ->
                        MinimalChip(
                            label = f.label,
                            selected = filter == f,
                            onClick = { filter = f }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 24.dp, end = if (availableLetters.isNotEmpty()) 6.dp else 24.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val isFav = app.packageName in favouritesOrder
                        val isHidden = app.packageName in hiddenApps
                        val hasPause = app.packageName in mindfulPauseApps
                        val hasNotif = settings.showNotificationDots && app.packageName in activeNotificationPackages

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (query.trim().length >= 2) {
                                            onSaveRecentSearch(query)
                                        }
                                        onLaunchApp(app)
                                    },
                                    onLongClick = { selectedApp = app }
                                )
                                .padding(vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = (20 * settings.fontScale).sp,
                                        fontWeight = FontWeight.Light
                                    ),
                                    color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground
                                )
                                if (hasNotif) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    NotificationDot()
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (filter == DrawerFilter.FAVOURITES) {
                                    Text(
                                        text = "↑",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clickable { onMoveFavourite(app.packageName, -1) }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                    Text(
                                        text = "↓",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clickable { onMoveFavourite(app.packageName, 1) }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                } else {
                                    if (hasPause) {
                                        Text(
                                            text = "PAUSE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(end = if (isFav) 8.dp else 0.dp)
                                        )
                                    }
                                    if (isFav) {
                                        Text(
                                            text = "PINNED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), thickness = 0.5.dp)
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(36.dp))
                            Text(
                                text = if (filter == DrawerFilter.HIDDEN) "No hidden apps." else "No matching apps found.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Minimalist A–Z Fast-Scroll Index
                if (availableLetters.size > 4 && query.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(end = 10.dp, top = 4.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        availableLetters.forEach { ch ->
                            Text(
                                text = ch.toString(),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable {
                                        val idx = filtered.indexOfFirst {
                                            (it.label.firstOrNull()?.uppercaseChar() ?: '#') == ch
                                        }
                                        if (idx >= 0) {
                                            scope.launch { listState.animateScrollToItem(idx) }
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        val isFav = app.packageName in favouritesOrder
        val isHidden = app.packageName in hiddenApps
        val hasPause = app.packageName in mindfulPauseApps
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(app.label, color = MaterialTheme.colorScheme.onBackground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(onClick = {
                        onToggleFavourite(app.packageName)
                        selectedApp = null
                    }) {
                        Text(
                            if (isFav) "Remove from Home Favourites" else "Pin to Home Favourites",
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    TextButton(onClick = {
                        onToggleMindfulPause(app.packageName)
                        selectedApp = null
                    }) {
                        Text(
                            if (hasPause) "Remove Mindful Pause" else "Add Mindful Breathing Pause",
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    TextButton(onClick = {
                        renameText = app.label
                        renamingApp = app
                        selectedApp = null
                    }) {
                        Text("Rename App", color = MaterialTheme.colorScheme.onBackground)
                    }
                    TextButton(onClick = {
                        onToggleHidden(app.packageName)
                        selectedApp = null
                    }) {
                        Text(
                            if (isHidden) "Unhide App" else "Hide from Home & All Apps",
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    TextButton(onClick = {
                        onOpenAppInfo(app.packageName)
                        selectedApp = null
                    }) {
                        Text("App Info", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!app.isSystemApp) {
                        TextButton(onClick = {
                            onUninstallApp(app.packageName)
                            selectedApp = null
                        }) {
                            Text("Uninstall", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedApp = null }) {
                    Text("Close", color = MaterialTheme.colorScheme.onBackground)
                }
            }
        )
    }

    renamingApp?.let { app ->
        AlertDialog(
            onDismissRequest = { renamingApp = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Rename App", color = MaterialTheme.colorScheme.onBackground) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(32) },
                    label = { Text("Custom label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = {
                    onRenameApp(app.packageName, null)
                    renamingApp = null
                }) {
                    Text("Reset", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameApp(app.packageName, renameText)
                    renamingApp = null
                }) {
                    Text("Save", color = MaterialTheme.colorScheme.onBackground)
                }
            }
        )
    }
}
