package com.example.enkkaufsliste

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.enkkaufsliste.data.ShoppingItem
import kotlinx.coroutines.launch

private enum class Overlay { NONE, NEW, EDIT, JOIN, LEAVE, ABOUT }

@Composable
fun ShoppingScreen(vm: ItemViewModel) {
    var showHelp by remember { mutableStateOf(false) }
    if (showHelp) {
        HelpScreen(onBack = { showHelp = false })
    } else {
        ListScreen(vm, onHelp = { showHelp = true })
    }
}

@Composable
private fun ListScreen(vm: ItemViewModel, onHelp: () -> Unit) {
    val items by vm.items.collectAsState()
    val lists by vm.lists.collectAsState()
    val current by vm.currentList.collectAsState()
    val counts by vm.openCounts.collectAsState()
    val alexaId by vm.alexaListId.collectAsState()
    val suggestions by vm.suggestions.collectAsState()
    val online by vm.online.collectAsState()
    val pin by vm.pin.collectAsState()
    val alexaPin by vm.alexaPin.collectAsState()
    val error by vm.error.collectAsState()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var overlay by remember { mutableStateOf(Overlay.NONE) }
    var menuOpen by remember { mutableStateOf(false) }
    var qty by remember { mutableStateOf("1") }
    var name by remember { mutableStateOf("") }

    val open = items.filter { !it.checked }
    val done = items.filter { it.checked }
    val shared = current?.remoteId != null
    val ctx = LocalContext.current

    LaunchedEffect(error) {
        val e = error
        if (e != null && overlay != Overlay.JOIN) {
            Toast.makeText(ctx, e, Toast.LENGTH_SHORT).show()
            vm.clearError()
        }
    }

    val submit = {
        if (name.isNotBlank()) {
            vm.add(name, qty)
            name = ""
            qty = "1"
        }
    }

    val closeDrawer = { scope.launch { drawerState.close() } }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary)
                            .statusBarsPadding()
                            .padding(20.dp)
                    ) {
                        Text(
                            stringResource(R.string.app_name),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        stringResource(R.string.my_lists),
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    lists.forEach { l ->
                        NavigationDrawerItem(
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(paletteColor(l.color))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        l.name,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        (counts[l.id] ?: 0).toString(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (l.id == alexaId) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            stringResource(R.string.alexa_badge),
                                            fontSize = 12.sp,
                                            color = Color.White,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(paletteColor(l.color))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            },
                            selected = l.id == current?.id,
                            onClick = {
                                vm.selectList(l.id)
                                closeDrawer()
                            },
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.menu_new_list)) },
                        selected = false,
                        onClick = {
                            overlay = Overlay.NEW
                            closeDrawer()
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.menu_join)) },
                        selected = false,
                        onClick = {
                            overlay = Overlay.JOIN
                            closeDrawer()
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.menu_help)) },
                        selected = false,
                        onClick = {
                            closeDrawer()
                            onHelp()
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.menu_about)) },
                        selected = false,
                        onClick = {
                            overlay = Overlay.ABOUT
                            closeDrawer()
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    Spacer(Modifier.size(16.dp))
                }
            }
        }
    ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(Modifier.fillMaxSize().imePadding()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { scope.launch { drawerState.open() } }) {
                        Text("☰", color = MaterialTheme.colorScheme.onPrimary, fontSize = 24.sp)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            current?.name ?: stringResource(R.string.app_name),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            when {
                                !shared -> stringResource(R.string.status_local)
                                online -> stringResource(R.string.status_synced)
                                else -> stringResource(R.string.status_offline)
                            },
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = { vm.showPin() }, enabled = current != null) {
                        Text(
                            stringResource(if (shared) R.string.btn_share else R.string.btn_connect),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Box {
                        TextButton(onClick = { menuOpen = true }, enabled = current != null) {
                            Text("⋮", color = MaterialTheme.colorScheme.onPrimary, fontSize = 22.sp)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_edit_list)) },
                                onClick = {
                                    menuOpen = false
                                    overlay = Overlay.EDIT
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_alexa)) },
                                onClick = {
                                    menuOpen = false
                                    vm.showAlexaPin()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (shared) R.string.menu_leave else R.string.menu_delete
                                        ),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    overlay = Overlay.LEAVE
                                }
                            )
                        }
                    }
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = qty,
                            onValueChange = { qty = it },
                            modifier = Modifier.width(88.dp),
                            singleLine = true,
                            placeholder = {
                                Text(
                                    stringResource(R.string.hint_qty),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                vm.updateSuggestions(it)
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = {
                                Text(
                                    stringResource(R.string.hint_product),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submit() })
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { submit() }, enabled = current != null) {
                            Text("+", fontSize = 20.sp)
                        }
                    }
                    if (suggestions.isNotEmpty()) {
                        Row(
                            Modifier
                                .padding(top = 8.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            suggestions.forEach { s ->
                                Text(
                                    s,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                        .clickable {
                                            name = s
                                            vm.updateSuggestions(s)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    if (items.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.empty_list),
                                modifier = Modifier.fillMaxWidth().padding(48.dp),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(open, key = { it.id }) { ItemRow(it, vm) }
                    if (done.isNotEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.done_header),
                                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                        items(done, key = { it.id }) { ItemRow(it, vm) }
                    }
                }
            }

            if (done.isNotEmpty()) {
                Button(
                    onClick = { vm.clearChecked() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Text(stringResource(R.string.clear_checked, done.size))
                }
            }
        }
    }

    when (overlay) {
        Overlay.NEW -> ListDialog(
            title = stringResource(R.string.dialog_new_list),
            initialName = "",
            initialColor = 0,
            onSave = { n, c ->
                vm.createList(n, c)
                overlay = Overlay.NONE
            },
            onDismiss = { overlay = Overlay.NONE }
        )
        Overlay.EDIT -> current?.let { c ->
            ListDialog(
                title = stringResource(R.string.dialog_edit_list),
                initialName = c.name,
                initialColor = c.color,
                onSave = { n, col ->
                    vm.updateCurrentList(n, col)
                    overlay = Overlay.NONE
                },
                onDismiss = { overlay = Overlay.NONE }
            )
        }
        Overlay.JOIN -> JoinDialog(
            error = error,
            onJoin = { p -> vm.joinWithPin(p) { overlay = Overlay.NONE } },
            onDismiss = {
                overlay = Overlay.NONE
                vm.clearError()
            }
        )
        Overlay.LEAVE -> LeaveDialog(
            shared = shared,
            onConfirm = {
                vm.leaveCurrentList()
                overlay = Overlay.NONE
            },
            onDismiss = { overlay = Overlay.NONE }
        )
        Overlay.ABOUT -> AboutDialog(onDismiss = { overlay = Overlay.NONE })
        Overlay.NONE -> {}
    }
    pin?.let { p ->
        PinDialog(listName = current?.name ?: "", pin = p, onDismiss = { vm.dismissPin() })
    }
    alexaPin?.let { p ->
        AlexaDialog(
            listName = current?.name ?: "",
            pin = p,
            onConfirm = { vm.confirmAlexa() },
            onDismiss = { vm.dismissAlexa() }
        )
    }
}

@Composable
fun ItemRow(item: ShoppingItem, vm: ItemViewModel) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val strike = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
    var editing by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable { editing = true }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = item.checked, onCheckedChange = { vm.setChecked(item, it) })
        Text(
            item.quantity,
            modifier = Modifier.widthIn(min = 52.dp),
            fontWeight = FontWeight.Bold,
            color = if (item.checked) muted else MaterialTheme.colorScheme.primary,
            textDecoration = strike
        )
        Text(
            item.name,
            modifier = Modifier.weight(1f),
            color = if (item.checked) muted else MaterialTheme.colorScheme.onSurface,
            textDecoration = strike
        )
        TextButton(onClick = { vm.delete(item) }) { Text("✕", color = muted) }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    if (editing) {
        EditDialog(
            initialName = item.name,
            initialQuantity = item.quantity,
            onSave = { newName, newQuantity ->
                vm.edit(item, newName, newQuantity)
                editing = false
            },
            onDismiss = { editing = false }
        )
    }
}