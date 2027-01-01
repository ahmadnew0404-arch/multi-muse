package com.multimuse.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.webkit.WebViewFeature
import com.multimuse.app.vpn.MultiMuseVpnService
import com.multimuse.app.vpn.VpnGateManager
import com.multimuse.app.vpn.VpnNode
import kotlinx.coroutines.launch

data class MuseAccount(
    val id: String,
    val name: String,
    val customUrl: String = "",
    val lastPreview: String = "",
    val status: String = "Baru"
)

class MainActivity : ComponentActivity() {
    private var pendingNode: VpnNode? = null

    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                pendingNode?.let { MultiMuseVpnService.connect(this, it) }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MultiMuseApp(
                    onRequestVpnConnect = { node ->
                        val intent = VpnService.prepare(this)
                        if (intent != null) {
                            pendingNode = node
                            vpnPermissionLauncher.launch(intent)
                        } else {
                            MultiMuseVpnService.connect(this, node)
                        }
                    },
                    onRequestVpnDisconnect = {
                        MultiMuseVpnService.disconnect(this)
                    }
                )
            }
        }
    }
}

@Composable
fun MultiMuseApp(
    onRequestVpnConnect: (VpnNode) -> Unit,
    onRequestVpnDisconnect: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var defaultUrl by remember { mutableStateOf("https://www.muse.ai") }
    var autoRotate by remember { mutableStateOf(true) }
    var accounts by remember {
        mutableStateOf(
            listOf(
                MuseAccount("1", "Muse", "", "Siap dipakai...", "Siap"),
                MuseAccount("2", "Muse 2", "https://muse.ai/peer/accept", "Terhubung ke peer...", "Siap"),
                MuseAccount("3", "Muse 3", "", "", "Baru"),
                MuseAccount("4", "Muse 4", "", "", "Baru")
            )
        )
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.Group, null) }, label = { Text("Akun") })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.Forum, null) }, label = { Text("Hub") })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.VpnKey, null) }, label = { Text("VPN") })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Pengaturan") })
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> AccountsTab(
                    accounts = accounts,
                    defaultUrl = defaultUrl,
                    onAdd = {
                        val n = accounts.size + 1
                        accounts = accounts + MuseAccount(n.toString(), "Muse $n")
                    },
                    onDelete = { acc -> accounts = accounts.filterNot { it.id == acc.id } }
                )
                1 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Hub Multi Muse · ${accounts.size} akun terdaftar")
                }
                2 -> VpnTab(onConnect = onRequestVpnConnect, onDisconnect = onRequestVpnDisconnect)
                3 -> SettingsTab(defaultUrl, { defaultUrl = it }, autoRotate, { autoRotate = it })
            }
        }
    }
}

@Composable
fun AccountsTab(
    accounts: List<MuseAccount>,
    defaultUrl: String,
    onAdd: () -> Unit,
    onDelete: (MuseAccount) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = accounts.filter { it.name.contains(query, true) || it.lastPreview.contains(query, true) }

    Column(Modifier.padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Multi Muse (${accounts.size})", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Button(onClick = onAdd) { Text("+ Tambah") }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cari akun, isi chat, atau grup...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { acc ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(acc.name, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { onDelete(acc) }) { Icon(Icons.Default.Delete, "Hapus") }
                        }
                        if (acc.lastPreview.isNotBlank()) Text(acc.lastPreview, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            AssistChip(onClick = {}, label = { Text(acc.status) })
                            OutlinedButton(onClick = {
                                val intent = Intent(context, MuseWebViewActivity::class.java).apply {
                                    putExtra("ACCOUNT_ID", acc.id)
                                    putExtra("TARGET_URL", acc.customUrl.ifBlank { defaultUrl })
                                }
                                context.startActivity(intent)
                            }) { Text("Buka") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VpnTab(onConnect: (VpnNode) -> Unit, onDisconnect: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = remember { VpnGateManager() }
    var nodes by remember { mutableStateOf<List<VpnNode>>(emptyList()) }
    var activeFilter by remember { mutableStateOf("JP,KR") }
    var connectedNode by remember { mutableStateOf<VpnNode?>(null) }

    val filters = listOf("JP,KR", "JP", "KR", "JP,KR,RU,TH", "ALL")

    fun reload() {
        scope.launch {
            val allowed = if (activeFilter == "ALL") null else activeFilter.split(",").toSet()
            nodes = manager.fetchPool(allowed)
        }
    }

    LaunchedEffect(activeFilter) { reload() }

    Column(Modifier.padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("VPN Gate", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { reload() }) { Text("Muat Ulang Pool") }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(if (connectedNode != null) "Terhubung" else "Terputus", fontWeight = FontWeight.Bold)
                connectedNode?.let {
                    Text("${it.countryShort} · ${it.ip}:${it.port} (TCP)")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        connectedNode = null
                        onDisconnect()
                    }) { Text("Putuskan") }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            filters.forEach { f ->
                FilterChip(selected = activeFilter == f, onClick = { activeFilter = f }, label = { Text(f) })
            }
        }
        Text("${nodes.size} node tersedia", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(nodes) { node ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${node.countryShort} · ${node.ip}:${node.port}", fontWeight = FontWeight.SemiBold)
                            Text("TCP · ${node.pingMs}ms", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("ovpn", node.ovpnConfig))
                                Toast.makeText(context, "Salin .ovpn berhasil", Toast.LENGTH_SHORT).show()
                            }) { Text("Salin") }
                            Button(onClick = {
                                connectedNode = node
                                onConnect(node)
                            }) { Text("Pin") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsTab(
    defaultUrl: String,
    onUrlChange: (String) -> Unit,
    autoRotate: Boolean,
    onAutoRotateChange: (Boolean) -> Unit
) {
    val supported = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pengaturan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = defaultUrl, onValueChange = onUrlChange, label = { Text("URL Muse.ai bawaan") }, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Rotasi otomatis node mati di Auto Pool")
            Switch(checked = autoRotate, onCheckedChange = onAutoRotateChange)
        }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("Tentang", fontWeight = FontWeight.Bold)
                Text("Multi Muse v1.0.0 · Manajer multi-akun Muse.ai lokal dengan VPN Gate bawaan.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                Text("Isolasi multi-profil WebView: ${if (supported) "Didukung" else "Tidak didukung"}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
