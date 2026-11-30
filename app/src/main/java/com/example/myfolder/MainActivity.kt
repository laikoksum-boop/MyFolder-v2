package com.example.myfolder

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class FolderCategory(
    val id: String,
    val name: String,
    val packages: List<String>
)

data class InstalledApp(
    val name: String,
    val packageName: String,
    val icon: Drawable
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF111216),
                    surface = Color(0xFF1C1E24),
                    primary = Color(0xFF64B5F6),
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MinimalFolderApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinimalFolderApp() {
    val context = LocalContext.current
    val installedApps = remember { loadInstalledApps(context) }
    val appMap = remember(installedApps) { installedApps.associateBy { it.packageName } }

    var categories by remember { mutableStateOf(loadCategories(context)) }
    var activeFolder by remember { mutableStateOf<FolderCategory?>(null) }
    var editingFolder by remember { mutableStateOf<FolderCategory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun updateAndSave(newList: List<FolderCategory>) {
        categories = newList
        saveCategories(context, newList)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "應用程式分類",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            FilledTonalButton(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("新增分類", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(categories, key = { it.id }) { folder ->
                val validPackages = folder.packages.filter { appMap.containsKey(it) }
                val coverApp = validPackages.firstOrNull()?.let { appMap[it] }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .combinedClickable(
                            onClick = { activeFolder = folder },
                            onLongClick = {
                                if (coverApp != null) {
                                    launchApp(context, coverApp.packageName, coverApp.name)
                                } else {
                                    editingFolder = folder
                                }
                            }
                        ),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E24)),
                    border = BorderStroke(1.dp, Color(0xFF2C2F38))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (coverApp != null) {
                            AppIconView(
                                drawable = coverApp.icon,
                                modifier = Modifier.size(72.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFF2A2D36)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "設定 App",
                                    tint = Color(0xFF8E95A5),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = folder.name,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    activeFolder?.let { folder ->
        val currentFolder = categories.find { it.id == folder.id } ?: folder
        val appsInFolder = currentFolder.packages.mapNotNull { appMap[it] }

        Dialog(onDismissRequest = { activeFolder = null }) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E24)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentFolder.name,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Row {
                            IconButton(onClick = {
                                activeFolder = null
                                editingFolder = currentFolder
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "編輯", tint = Color(0xFF64B5F6))
                            }
                            IconButton(onClick = { activeFolder = null }) {
                                Icon(Icons.Default.Close, contentDescription = "關閉", tint = Color.LightGray)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (appsInFolder.isEmpty()) {
                        Text(
                            text = "呢個分類仲未加入任何 App。\n請按右上角「筆」圖示加入常用程式。",
                            fontSize = 17.sp,
                            color = Color(0xFF9EA4B0),
                            lineHeight = 24.sp,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.heightIn(max = 420.dp)
                        ) {
                            items(appsInFolder, key = { it.packageName }) { app ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            activeFolder = null
                                            launchApp(context, app.packageName, app.name)
                                        }
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AppIconView(drawable = app.icon, modifier = Modifier.size(60.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = app.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("新增分類資料夾", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("例如：工作、理財、日常") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = newName.trim()
                    if (trimmed.isNotEmpty()) {
                        val created = FolderCategory(UUID.randomUUID().toString(), trimmed, emptyList())
                        updateAndSave(categories + created)
                        showAddDialog = false
                        editingFolder = created
                    }
                }) {
                    Text("下一步：揀選 App", fontSize = 16.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("取消", fontSize = 16.sp)
                }
            }
        )
    }

    editingFolder?.let { folder ->
        var folderName by remember { mutableStateOf(folder.name) }
        var selectedPkgs by remember { mutableStateOf(folder.packages) }
        var searchQuery by remember { mutableStateOf("") }

        val filteredApps = remember(searchQuery, installedApps) {
            if (searchQuery.isBlank()) installedApps
            else installedApps.filter { it.name.contains(searchQuery, ignoreCase = true) }
        }

        Dialog(onDismissRequest = { editingFolder = null }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E24)),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("編輯分類", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            updateAndSave(categories.filterNot { it.id == folder.id })
                            editingFolder = null
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "刪除分類", tint = Color(0xFFEF5350))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        label = { Text("分類名稱") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("搜尋手機內的 App...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "提示：勾選 App 後，按「設為封面」即可將該 App 設為桌面代表大圖示。",
                        fontSize = 13.sp,
                        color = Color(0xFF9EA4B0),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            val isSelected = selectedPkgs.contains(app.packageName)
                            val isCover = selectedPkgs.firstOrNull() == app.packageName

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedPkgs = if (isSelected) {
                                            selectedPkgs - app.packageName
                                        } else {
                                            selectedPkgs + app.packageName
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                AppIconView(drawable = app.icon, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = app.name,
                                    fontSize = 16.sp,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isSelected) {
                                    TextButton(
                                        onClick = {
                                            selectedPkgs = listOf(app.packageName) + selectedPkgs.filterNot { it == app.packageName }
                                        }
                                    ) {
                                        Text(
                                            text = if (isCover) "★ 目前封面" else "設為封面",
                                            fontSize = 13.sp,
                                            color = if (isCover) Color(0xFFFFD54F) else Color(0xFF64B5F6),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { editingFolder = null }) {
                            Text("取消", fontSize = 16.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            val updatedName = folderName.trim().ifEmpty { folder.name }
                            updateAndSave(
                                categories.map {
                                    if (it.id == folder.id) it.copy(name = updatedName, packages = selectedPkgs)
                                    else it
                                }
                            )
                            editingFolder = null
                        }) {
                            Text("儲存設定", fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppIconView(drawable: Drawable, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
        },
        update = { imageView ->
            imageView.setImageDrawable(drawable)
        },
        modifier = modifier
    )
}

fun launchApp(context: Context, packageName: String, appName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName)
    if (intent != null) {
        context.startActivity(intent)
    } else {
        Toast.makeText(context, "無法開啟 $appName", Toast.LENGTH_SHORT).show()
    }
}

fun loadInstalledApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
    return resolveInfos
        .mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            InstalledApp(
                name = info.loadLabel(pm).toString(),
                packageName = pkg,
                icon = info.loadIcon(pm)
            )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.name.lowercase() }
}

fun saveCategories(context: Context, list: List<FolderCategory>) {
    val jsonArray = JSONArray()
    list.forEach { folder ->
        val obj = JSONObject().apply {
            put("id", folder.id)
            put("name", folder.name)
            put("packages", JSONArray(folder.packages))
        }
        jsonArray.put(obj)
    }
    context.getSharedPreferences("minimal_folders_prefs", Context.MODE_PRIVATE)
        .edit()
        .putString("folders_json", jsonArray.toString())
        .apply()
}

fun loadCategories(context: Context): List<FolderCategory> {
    val prefs = context.getSharedPreferences("minimal_folders_prefs", Context.MODE_PRIVATE)
    val raw = prefs.getString("folders_json", null)
    if (raw.isNullOrEmpty()) {
        return listOf(
            FolderCategory("1", "工作", emptyList()),
            FolderCategory("2", "理財", emptyList()),
            FolderCategory("3", "日常", emptyList()),
            FolderCategory("4", "工具", emptyList())
        )
    }
    val result = mutableListOf<FolderCategory>()
    val jsonArray = JSONArray(raw)
    for (i in 0 until jsonArray.length()) {
        val obj = jsonArray.getJSONObject(i)
        val pkgArray = obj.getJSONArray("packages")
        val pkgs = mutableListOf<String>()
        for (j in 0 until pkgArray.length()) {
            pkgs.add(pkgArray.getString(j))
        }
        result.add(FolderCategory(obj.getString("id"), obj.getString("name"), pkgs))
    }
    return result
}
