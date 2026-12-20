package com.example.qrnavigationapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Общий каркас экранов приложения: боковое меню (Поиск / Недавние / ИИ-ассистент),
 * верхняя панель с пользователем и выходом, опциональная круглая кнопка QR-сканера.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    userName: String,
    onLogout: () -> Unit,
    onSearch: () -> Unit,
    onRecent: () -> Unit,
    onAiAssistant: () -> Unit,
    onScan: () -> Unit,
    showScanFab: Boolean = true,
    showProgress: Boolean = false,
    content: @Composable (PaddingValues) -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = AppLightGreen,
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                windowInsets = WindowInsets(0.dp),
                modifier = Modifier.width(250.dp)
            ) {
                DrawerHeader(userName)

                Spacer(modifier = Modifier.height(24.dp))

                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    SidebarButton(
                        icon = Icons.Default.Search,
                        title = "Поиск",
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSearch()
                        }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    SidebarButton(
                        icon = Icons.Default.History,
                        title = "Недавние",
                        onClick = {
                            scope.launch { drawerState.close() }
                            onRecent()
                        }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    SidebarButton(
                        icon = Icons.Default.AutoAwesome,
                        title = "ИИ-ассистент",
                        onClick = {
                            scope.launch { drawerState.close() }
                            onAiAssistant()
                        }
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = AppLightGreen,
            topBar = {
                androidx.compose.foundation.layout.Column {
                    AppTopBar(
                        userName = userName,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onLogoutClick = onLogout
                    )
                    if (showProgress) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = AppDarkGreen
                        )
                    }
                }
            },
            floatingActionButtonPosition = FabPosition.Center,
            floatingActionButton = {
                if (showScanFab) {
                    FloatingActionButton(
                        onClick = onScan,
                        shape = CircleShape,
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                        modifier = Modifier
                            .size(80.dp)
                            .padding(bottom = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "QR-сканер",
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            },
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(
    userName: String,
    onMenuClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFCC80)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.widthIn(max = 130.dp)) {
                    AutoResizingText(
                        text = userName,
                        targetFontSize = 16.sp,
                        minFontSize = 10.sp,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
        },
        navigationIcon = {
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Открыть меню",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        actions = {
            IconButton(onClick = onLogoutClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "Выход",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = AppDarkGreen)
    )
}

@Composable
private fun DrawerHeader(userName: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = AppDarkGreen)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFCC80)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                AutoResizingText(
                    text = userName,
                    targetFontSize = 17.sp,
                    minFontSize = 11.sp,
                    color = Color.White
                )
            }
        }
    }
}
