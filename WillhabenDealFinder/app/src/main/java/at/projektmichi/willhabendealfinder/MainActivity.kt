package at.projektmichi.willhabendealfinder

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Ink = Color(0xFF101820)
private val Panel = Color(0xFF1B2935)
private val Mint = Color(0xFF4CFFE4)
private val Muted = Color(0xFF9EADB8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DealFinderScreen() }
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun DealFinderScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { DealsRepository() }
    var deals by remember { mutableStateOf<List<Deal>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var lastUpdated by remember { mutableStateOf<String?>(null) }
    var expandedDeal by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        if (loading) return
        loading = true
        error = null
        scope.launch {
            try {
                deals = withContext(Dispatchers.IO) { repository.fetchDeals() }
                lastUpdated = java.text.SimpleDateFormat("dd.MM.yyyy, HH:mm", java.util.Locale.GERMANY).format(java.util.Date())
            } catch (e: Exception) {
                error = e.message ?: "Unbekannter Fehler beim Laden."
            } finally { loading = false }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = JSONArray().apply {
                    deals.forEach { deal -> put(JSONObject().apply {
                        put("id", deal.id); put("title", deal.title); put("price", deal.price)
                        put("date", deal.date); put("source", deal.source); put("url", deal.url)
                        put("description", deal.description)
                    }) }
                }.toString(2)
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            } catch (e: Exception) { error = "Export fehlgeschlagen: ${e.message}" }
        }
    }

    LaunchedEffect(Unit) { refresh() }
    val pullState = rememberPullRefreshState(loading, { refresh() })

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Mint, onPrimary = Ink, background = Ink, surface = Panel,
        onBackground = Color.White, onSurface = Color.White, secondary = Muted
    )) {
        Box(Modifier.fillMaxSize().background(Ink).pullRefresh(pullState)) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("WILLHABEN", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Deal Finder", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { refresh() }) {
                        Text("↻", color = Mint, fontSize = 30.sp)
                    }
                    IconButton(onClick = { if (deals.isNotEmpty()) exportLauncher.launch("willhaben-deals.json") }) {
                        Text("⇩", color = Mint, fontSize = 25.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Suchagenten-Verbindung", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("michiprojekt12@gmail.com", color = Muted, fontSize = 13.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).background(if (error == null && lastUpdated != null) Mint else Color(0xFFFFB45C), RoundedCornerShape(50)))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                when { loading -> "Worker wird abgefragt …"; lastUpdated != null && error == null -> "Letzter Abruf: $lastUpdated"; else -> "Noch kein erfolgreicher Abruf" },
                                color = Muted, fontSize = 12.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Deine Deals", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("${deals.size} Angebote", color = Muted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
                if (error != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3B2924)), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text("Daten konnten nicht geladen werden", color = Color(0xFFFFC49A), fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(5.dp))
                            Text(error!!, color = Color.White, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Der Worker-Root antwortet derzeit mit ‘willhabenbot ready’. Die App probiert /deals, /api/deals und /v1/deals. Der passende JSON-Endpunkt muss im Worker vorhanden sein.", color = Muted, fontSize = 11.sp)
                            TextButton(onClick = { refresh() }) { Text("Erneut versuchen") }
                        }
                    }
                } else if (deals.isEmpty() && !loading) {
                    EmptyState()
                }
                LazyColumn(contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    items(deals, key = { it.id }) { deal ->
                        DealCard(deal = deal, expanded = expandedDeal == deal.id,
                            onExpand = { expandedDeal = if (expandedDeal == deal.id) null else deal.id },
                            onOpen = { if (deal.url.isNotBlank()) runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(deal.url))) } })
                    }
                }
            }
            PullRefreshIndicator(loading, pullState, Modifier.align(Alignment.TopCenter), contentColor = Mint)
        }
    }
}

@Composable
private fun EmptyState() {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Noch keine Deals", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(6.dp))
            Text("Sobald dein Worker eine gültige Deal-Liste bereitstellt, erscheinen deine gefilterten Angebote hier.", color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun DealCard(deal: Deal, expanded: Boolean, onExpand: () -> Unit, onOpen: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(17.dp), onClick = onExpand) {
        Column(Modifier.fillMaxWidth().padding(15.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(deal.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Spacer(Modifier.height(5.dp))
                    Text("${deal.date} · ${deal.source}", color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.width(8.dp))
                Text(deal.price, color = Mint, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            if (expanded) {
                if (deal.description.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(deal.description, color = Muted, fontSize = 13.sp)
                }
                Spacer(Modifier.height(10.dp))
                if (deal.url.isNotBlank()) Button(onClick = onOpen, colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Ink)) {
                    Text("Anzeige öffnen", fontWeight = FontWeight.Bold)
                } else Text("Kein Anzeigen-Link in den Daten vorhanden.", color = Muted, fontSize = 12.sp)
            } else {
                Spacer(Modifier.height(8.dp))
                Text("Antippen für Details", color = Muted, fontSize = 11.sp)
            }
        }
    }
}
