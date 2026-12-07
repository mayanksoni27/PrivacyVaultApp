package com.privacyvault.app.ui.contacts

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.privacyvault.app.domain.PrivateContact
import com.privacyvault.app.ui.components.EmptyState
import com.privacyvault.app.ui.components.MessageEffect
import com.privacyvault.app.ui.components.SearchField
import com.privacyvault.app.ui.components.VaultTopBar
import com.privacyvault.app.ui.util.appViewModel
import com.privacyvault.app.ui.util.armGuard

private fun dial(ctx: Context, number: String, direct: Boolean) {
    ctx.armGuard()
    val action = if (direct) Intent.ACTION_CALL else Intent.ACTION_DIAL
    ctx.startActivity(Intent(action, Uri.parse("tel:" + Uri.encode(number))))
}

private fun sms(ctx: Context, number: String) {
    ctx.armGuard()
    ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number))))
}

@Composable
fun ContactsScreen(onBack: () -> Unit) {
    val vm = appViewModel<ContactsViewModel>()
    val ctx = LocalContext.current
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val pendingDelete by vm.pendingPhonebookDelete.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    var editing by remember { mutableStateOf<PrivateContact?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var pendingCall by remember { mutableStateOf<String?>(null) }

    MessageEffect(message, snackbar) { vm.clearMessage() }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) vm.importFromPhonebook(uri)
    }
    val readPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            ctx.armGuard()
            pick.launch(null)
        } else vm.say("Contacts permission is needed to import from your phonebook")
    }
    val callPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pendingCall?.let { dial(ctx, it, granted) }
        pendingCall = null
    }
    val writePerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val u = pendingDelete
        if (granted && u != null) vm.deleteFromPhonebook(u)
        else {
            vm.keepInPhonebook()
            if (!granted) vm.say("Permission denied: the original contact was kept")
        }
    }

    fun startImport() {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            ctx.armGuard()
            pick.launch(null)
        } else {
            ctx.armGuard()
            readPerm.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    fun call(number: String) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            dial(ctx, number, true)
        } else {
            pendingCall = number
            ctx.armGuard()
            callPerm.launch(Manifest.permission.CALL_PHONE)
        }
    }

    Scaffold(
        topBar = {
            VaultTopBar("Private Contacts", onBack, actions = {
                IconButton(onClick = { startImport() }) { Icon(Icons.Filled.PersonAdd, "Import from phonebook") }
            })
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("New contact") }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            SearchField(query, { vm.query.value = it }, "Search contacts")
            if (contacts.isEmpty()) {
                EmptyState(
                    Icons.Filled.People, "No private contacts",
                    "Add a contact, or import one from your phonebook with the person icon above."
                )
            } else {
                LazyColumn {
                    items(contacts, key = { it.id }) { c ->
                        ListItem(
                            leadingContent = {
                                Box(
                                    Modifier.size(44.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        c.name.firstOrNull()?.uppercase() ?: "?",
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            },
                            headlineContent = { Text(c.name) },
                            supportingContent = { Text(c.phone) },
                            trailingContent = {
                                androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                    IconButton(onClick = { call(c.phone) }) { Icon(Icons.Filled.Call, "Call") }
                                    IconButton(onClick = { sms(ctx, c.phone) }) { Icon(Icons.Filled.Sms, "Message") }
                                    IconButton(onClick = { editing = c }) { Icon(Icons.Filled.Edit, "Edit") }
                                    IconButton(onClick = { vm.trash(c.id) }) { Icon(Icons.Filled.Delete, "Move to Bin") }
                                }
                            }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showAdd) ContactDialog(null, { n, p -> vm.save(0L, n, p) }) { showAdd = false }
    editing?.let { e -> ContactDialog(e, { n, p -> vm.save(e.id, n, p) }) { editing = null } }

    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { vm.keepInPhonebook() },
            title = { Text("Remove from phonebook?") },
            text = { Text("The contact is now stored privately in the vault. Remove the visible copy from your phone's contacts too?") },
            confirmButton = {
                TextButton(onClick = {
                    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                        pendingDelete?.let { vm.deleteFromPhonebook(it) }
                    } else {
                        ctx.armGuard()
                        writePerm.launch(Manifest.permission.WRITE_CONTACTS)
                    }
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { vm.keepInPhonebook() }) { Text("Keep") } }
        )
    }
}

@Composable
private fun ContactDialog(initial: PrivateContact?, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New contact" else "Edit contact") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(
                    phone, { phone = it }, label = { Text("Phone number") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && phone.isNotBlank(),
                onClick = { onSave(name, phone); onDismiss() }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
