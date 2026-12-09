package com.bfe.booster

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val Background = Color(0xFF070B10)
private val SurfaceDark = Color(0xFF101923)
private val Neon = Color(0xFF00E5FF)
private val Green = Color(0xFF00E676)
private val TextWhite = Color(0xFFEAF7FF)
private val Muted = Color(0xFF8BA0B3)

data class InstalledApp(
    val name: String,
    val packageName: String,
    val icon: Bitmap
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            BFEApp()
        }
    }
}

private suspend fun loadInstalledApps(
    context: Context
): List<InstalledApp> = withContext(Dispatchers.IO) {

    val pm = context.packageManager

    val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }

    pm.queryIntentActivities(intent, 0)
        .mapNotNull { resolve ->
            try {
                val info = resolve.activityInfo

                val name = resolve.loadLabel(pm).toString()
                val drawable = resolve.loadIcon(pm)

                InstalledApp(
                    name = name,
                    packageName = info.packageName,
                    icon = drawable.toSmallBitmap()
                )
            } catch (_: Exception) {
                null
            }
        }
        .distinctBy { it.packageName }
        .sortedBy {
            it.name.lowercase(Locale.getDefault())
        }
}

private fun Drawable.toSmallBitmap(): Bitmap {
    val bitmap = Bitmap.createBitmap(
        72,
        72,
        Bitmap.Config.ARGB_8888
    )

    val canvas = Canvas(bitmap)

    setBounds(0, 0, 72, 72)
    draw(canvas)

    return bitmap
}

@Composable
fun BFEApp() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()

    var selectedTab by remember {
        mutableStateOf("Início")
    }

    var apps by remember {
        mutableStateOf(emptyList<InstalledApp>())
    }

    var search by remember {
        mutableStateOf("")
    }

    var selectedApp by remember {
        mutableStateOf<InstalledApp?>(null)
    }

    var loadingApps by remember {
        mutableStateOf(true)
    }

    var loadError by remember {
        mutableStateOf(false)
    }

    var optimizing by remember {
        mutableStateOf(false)
    }

    var progress by remember {
        mutableIntStateOf(0)
    }

    var optimizationFinished by remember {
        mutableStateOf(false)
    }

    fun refreshApps() {
        scope.launch {
            loadingApps = true
            loadError = false

            try {
                apps = loadInstalledApps(context)
            } catch (_: Exception) {
                loadError = true
            } finally {
                loadingApps = false
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshApps()
    }

    LaunchedEffect(optimizing) {
        if (optimizing) {
            progress = 0
            optimizationFinished = false

            while (progress < 100) {
                delay(50)
                progress = (progress + 5).coerceAtMost(100)
            }

            optimizing = false
            optimizationFinished = true
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Neon,
            background = Background,
            surface = SurfaceDark,
            onBackground = TextWhite,
            onSurface = TextWhite
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Background
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (selectedApp != null) {
                        val app = selectedApp!!

                        AppDetails(
                            app = app,
                            progress = progress,
                            optimizing = optimizing,
                            finished = optimizationFinished,
                            onBack = {
                                selectedApp = null
                            },
                            onOptimize = {
                                optimizationFinished = false
                                optimizing = true
                            },
                            onLaunch = {
                                try {
                                    val launchIntent =
                                        context.packageManager
                                            .getLaunchIntentForPackage(
                                                app.packageName
                                            )

                                    if (launchIntent != null) {
                                        launchIntent.addFlags(
                                            Intent.FLAG_ACTIVITY_NEW_TASK
                                        )
                                        context.startActivity(launchIntent)
                                    }
                                } catch (_: Exception) {
                                }
                            }
                        )
                    } else {
                        when (selectedTab) {
                            "Início" -> Dashboard(
                                context = context,
                                appCount = apps.size,
                                loadingApps = loadingApps,
                                onOpenApps = {
                                    selectedTab = "Jogos"
                                }
                            )

                            "Jogos" -> AppLibrary(
                                apps = apps,
                                search = search,
                                loading = loadingApps,
                                error = loadError,
                                onSearch = {
                                    search = it
                                },
                                onRefresh = {
                                    refreshApps()
                                },
                                onSelect = {
                                    selectedApp = it
                                }
                            )

                            "Diagnóstico" -> Diagnostics(context)
                        }
                    }
                }

                NavigationBar(
                    containerColor = Color(0xFF0B121B),
                    contentColor = Neon
                ) {
                    listOf(
                        "Início",
                        "Jogos",
                        "Diagnóstico"
                    ).forEach { tab ->

                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = {
                                selectedApp = null
                                selectedTab = tab
                            },
                            icon = {
                                Text(
                                    when (tab) {
                                        "Início" -> "⌂"
                                        "Jogos" -> "▣"
                                        else -> "⌁"
                                    },
                                    fontSize = 21.sp
                                )
                            },
                            label = {
                                Text(tab, fontSize = 11.sp)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Neon,
                                selectedTextColor = Neon,
                                indicatorColor = Color(0xFF153342),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Dashboard(
    context: Context,
    appCount: Int,
    loadingApps: Boolean,
    onOpenApps: () -> Unit
) {
    val memory = remember {
        getMemoryInfo(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(20.dp)
    ) {
        Text(
            "BFE BOOSTER",
            color = Neon,
            fontSize = 25.sp,
            fontWeight = FontWeight.Black
        )

        Text(
            "GAMING PERFORMANCE CENTER",
            color = Muted,
            fontSize = 10.sp,
            letterSpacing = 2.sp
        )

        Spacer(Modifier.height(28.dp))

        Text(
            "Olá, jogador.",
            color = TextWhite,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Seu centro de controle está pronto.",
            color = Muted,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(24.dp))

        InfoCard(
            "APLICATIVOS ENCONTRADOS",
            if (loadingApps) "..." else "$appCount",
            if (loadingApps) {
                "Carregando biblioteca..."
            } else {
                "Aplicativos com atalho disponível"
            }
        )

        Spacer(Modifier.height(12.dp))

        InfoCard(
            "MEMÓRIA RAM TOTAL",
            memory.first,
            memory.second
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onOpenApps,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Neon,
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                "ABRIR BIBLIOTECA",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "BFE SYSTEM",
            color = Green,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Sistema inicializado. Diagnóstico disponível.",
            color = Muted,
            fontSize = 12.sp
        )
    }
}

@Composable
fun InfoCard(
    title: String,
    value: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                SurfaceDark,
                RoundedCornerShape(16.dp)
            )
            .padding(18.dp)
    ) {
        Text(
            title,
            color = Muted,
            fontSize = 10.sp,
            letterSpacing = 1.sp
        )

        Spacer(Modifier.height(8.dp))

        Text(
            value,
            color = Neon,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            subtitle,
            color = Muted,
            fontSize = 11.sp
        )
    }
}

@Composable
fun AppLibrary(
    apps: List<InstalledApp>,
    search: String,
    loading: Boolean,
    error: Boolean,
    onSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onSelect: (InstalledApp) -> Unit
) {
    val filtered = remember(apps, search) {
        apps.filter {
            it.name.contains(search, ignoreCase = true) ||
                it.packageName.contains(search, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "BIBLIOTECA",
            color = Neon,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black
        )

        Text(
            "${apps.size} aplicativos encontrados",
            color = Muted,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(16.dp))

        BasicTextField(
            value = search,
            onValueChange = onSearch,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = TextWhite,
                fontSize = 14.sp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    SurfaceDark,
                    RoundedCornerShape(12.dp)
                )
                .padding(16.dp),
            decorationBox = { inner ->
                if (search.isEmpty()) {
                    Text(
                        "Pesquisar aplicativo...",
                        color = Muted
                    )
                }

                inner()
            }
        )

        TextButton(
            onClick = onRefresh,
            enabled = !loading
        ) {
            Text(
                if (loading) "CARREGANDO..." else "ATUALIZAR LISTA",
                color = Neon
            )
        }

        when {
            loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = Neon)

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "Carregando aplicativos...",
                            color = Muted
                        )
                    }
                }
            }

            error -> {
                Text(
                    "Não foi possível carregar os aplicativos. Tente atualizar.",
                    color = Color.Red
                )
            }

            filtered.isEmpty() -> {
                Text(
                    "Nenhum aplicativo encontrado.",
                    color = Muted
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(
                        filtered,
                        key = { it.packageName }
                    ) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    SurfaceDark,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onSelect(app)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                bitmap = app.icon.asImageBitmap(),
                                contentDescription = app.name,
                                modifier = Modifier.size(42.dp)
                            )

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    app.name,
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    app.packageName,
                                    color = Muted,
                                    fontSize = 10.sp
                                )
                            }

                            Text(
                                "›",
                                color = Neon,
                                fontSize = 26.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppDetails(
    app: InstalledApp,
    progress: Int,
    optimizing: Boolean,
    finished: Boolean,
    onBack: () -> Unit,
    onOptimize: () -> Unit,
    onLaunch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← VOLTAR", color = Neon)
        }

        Spacer(Modifier.height(20.dp))

        Image(
            bitmap = app.icon.asImageBitmap(),
            contentDescription = app.name,
            modifier = Modifier.size(76.dp)
        )

        Spacer(Modifier.height(12.dp))

        Text(
            app.name,
            color = TextWhite,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            app.packageName,
            color = Muted,
            fontSize = 11.sp
        )

        Spacer(Modifier.height(30.dp))

        InfoCard(
            "DIAGNÓSTICO BFE",
            if (finished) "100%" else "$progress%",
            if (finished) {
                "Verificação concluída"
            } else {
                "Aguardando diagnóstico"
            }
        )

        Spacer(Modifier.height(16.dp))

        LinearProgressIndicator(
            progress = { progress / 100f },
            modifier = Modifier.fillMaxWidth(),
            color = Neon,
            trackColor = SurfaceDark
        )

        Spacer(Modifier.height(12.dp))

        Text(
            when {
                optimizing -> "Analisando informações..."
                finished -> "Diagnóstico concluído. Nenhuma limpeza de RAM foi realizada."
                else -> "Execute o diagnóstico para verificar o estado do aparelho."
            },
            color = Muted,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(25.dp))

        Button(
            onClick = onOptimize,
            enabled = !optimizing,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Neon,
                contentColor = Color.Black
            )
        ) {
            Text(
                if (optimizing) "ANALISANDO..." else "OTIMIZAR AGORA"
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onLaunch,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("JOGAR", color = Green)
        }
    }
}

@Composable
fun Diagnostics(context: Context) {
    val memory = remember {
        getMemoryInfo(context)
    }

    val storage = remember {
        val stat = StatFs(context.filesDir.path)

        val total = stat.totalBytes / (1024L * 1024L * 1024L)
        val free = stat.availableBytes / (1024L * 1024L * 1024L)

        "$free GB livres de $total GB"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text(
            "DIAGNÓSTICO",
            color = Neon,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(20.dp))

        InfoCard(
            "MEMÓRIA RAM",
            memory.first,
            memory.second
        )

        Spacer(Modifier.height(12.dp))

        InfoCard(
            "ARMAZENAMENTO",
            storage,
            "Espaço disponível para o usuário"
        )

        Spacer(Modifier.height(12.dp))

        InfoCard(
            "DISPOSITIVO",
            android.os.Build.MODEL,
            "Android ${android.os.Build.VERSION.RELEASE}"
        )

        Spacer(Modifier.height(20.dp))

        Text(
            "Informações fornecidas pelo Android.",
            color = Muted,
            fontSize = 11.sp
        )
    }
}

fun getMemoryInfo(context: Context): Pair<String, String> {
    val manager = context.getSystemService(
        Context.ACTIVITY_SERVICE
    ) as ActivityManager

    val info = ActivityManager.MemoryInfo()

    manager.getMemoryInfo(info)

    val total = info.totalMem / (1024L * 1024L * 1024L)
    val available = info.availMem / (1024L * 1024L * 1024L)

    return Pair(
        "$total GB",
        "$available GB disponíveis no momento"
    )
}
