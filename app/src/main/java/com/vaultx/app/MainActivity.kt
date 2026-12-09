package com.vaultx.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

private val Ink = Color(0xFF0B1020)
private val Panel = Color(0xFF151D32)
private val Violet = Color(0xFF8B7CFF)
private val Muted = Color(0xFF9AA6C2)

class MainActivity : ComponentActivity() {
    private lateinit var crypto: VaultCrypto

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        crypto = VaultCrypto(this)
        window.statusBarColor = android.graphics.Color.rgb(11, 16, 32)
        window.navigationBarColor = android.graphics.Color.rgb(11, 16, 32)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Violet, background = Ink, surface = Panel,
                onBackground = Color.White, onSurface = Color.White
            )) {
                VaultApp(crypto, this)
            }
        }
    }
}

@Composable
private fun VaultApp(crypto: VaultCrypto, context: Context) {
    var master by remember { mutableStateOf("") }
    var unlocked by remember { mutableStateOf(false) }
    var setup by remember { mutableStateOf(!crypto.isSetup()) }
    var entries by remember { mutableStateOf(listOf<VaultEntry>()) }
    var error by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var revealIds by remember { mutableStateOf(setOf<String>()) }
    var search by remember { mutableStateOf("") }

    fun lock() {
        unlocked = false
        entries = emptyList()
        master = ""
        revealIds = emptySet()
    }

    Surface(Modifier.fillMaxSize(), color = Ink) {
        if (!unlocked) {
            Column(
                Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Lock, null, tint = Violet, modifier = Modifier.size(54.dp))
                Spacer(Modifier.height(18.dp))
                Text("VaultX", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                Text(if (setup) "Create your private vault" else "Welcome back", color = Muted)
                Spacer(Modifier.height(28.dp))
                OutlinedTextField(
                    value = master, onValueChange = { master = it; error = "" },
                    label = { Text("Master password") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (setup) {
                    Text("Use at least 12 characters. If you forget it, your vault cannot be recovered.",
                        color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        try {
                            if (setup) {
                                crypto.createVault(master.toCharArray())
                                setup = false
                            }
                            entries = crypto.unlock(master.toCharArray())
                            unlocked = true
                            error = ""
                        } catch (e: AEADBadTagException) {
                            error = "Incorrect master password."
                        } catch (e: Exception) {
                            error = e.message ?: "Could not open vault."
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text(if (setup) "Create vault" else "Unlock vault") }
                Text("Your vault stays on this device. No account or cloud sync.",
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("VaultX", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("${entries.size} saved login${if (entries.size == 1) "" else "s"}", color = Muted)
                    }
                    TextButton(onClick = { lock() }) { Text("Lock") }
                    FilledIconButton(onClick = { showAdd = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add login")
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = search, onValueChange = { search = it },
                    label = { Text("Search vault") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                if (entries.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Your vault is empty. Tap + to add a login.", color = Muted)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(entries.filter {
                            it.title.contains(search, true) || it.username.contains(search, true) ||
                                it.website.contains(search, true)
                        }, key = { it.id }) { entry ->
                            EntryCard(
                                entry = entry,
                                revealed = revealIds.contains(entry.id),
                                onReveal = {
                                    revealIds = if (revealIds.contains(entry.id))
                                        revealIds - entry.id else revealIds + entry.id
                                },
                                onCopy = { value ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("VaultX", value))
                                },
                                onDelete = {
                                    entries = entries.filterNot { it.id == entry.id }
                                    crypto.save(master.toCharArray(), entries)
                                }
                            )
                        }
                    }
                }
            }
            if (showAdd) {
                AddEntryDialog(
                    onDismiss = { showAdd = false },
                    onSave = { entry ->
                        val updated = entries + entry
                        crypto.save(master.toCharArray(), updated)
                        entries = updated
                        showAdd = false
                    }
                )
            }
        }
    }
}

@Composable
private fun EntryCard(
    entry: VaultEntry, revealed: Boolean, onReveal: () -> Unit,
    onCopy: (String) -> Unit, onDelete: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                    if (entry.website.isNotBlank()) Text(entry.website, color = Muted,
                        style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = onDelete) { Text("×", color = Muted) }
            }
            Spacer(Modifier.height(8.dp))
            Text("Username", color = Muted, style = MaterialTheme.typography.labelSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.username.ifBlank { "—" }, Modifier.weight(1f))
                IconButton(onClick = { onCopy(entry.username) }) {
                    Icon(Icons.Default.ContentCopy, "Copy username", tint = Violet)
                }
            }
            Text("Password", color = Muted, style = MaterialTheme.typography.labelSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (revealed) entry.password else "••••••••••••",
                    Modifier.weight(1f), maxLines = 1)
                IconButton(onClick = onReveal) {
                    Icon(if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        "Show or hide password", tint = Violet)
                }
                IconButton(onClick = { onCopy(entry.password) }) {
                    Icon(Icons.Default.ContentCopy, "Copy password", tint = Violet)
                }
            }
            if (entry.notes.isNotBlank()) Text(entry.notes, color = Muted,
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AddEntryDialog(onDismiss: () -> Unit, onSave: (VaultEntry) -> Unit) {
    var title by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add login") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Name (required)") }, singleLine = true)
                OutlinedTextField(username, { username = it }, label = { Text("Username or email") }, singleLine = true)
                OutlinedTextField(password, { password = it }, label = { Text("Password") }, singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { TextButton(onClick = { showPassword = !showPassword }) {
                        Text(if (showPassword) "Hide" else "Show")
                    } })
                OutlinedTextField(website, { website = it }, label = { Text("Website") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) onSave(VaultEntry(
                    java.util.UUID.randomUUID().toString(), title.trim(), username, password, website, notes
                ))
            }, enabled = title.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
