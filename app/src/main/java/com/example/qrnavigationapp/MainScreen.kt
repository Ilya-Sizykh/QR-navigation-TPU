package com.example.qrnavigationapp

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qrnavigationapp.data.Lab
import com.example.qrnavigationapp.data.formatAgo

val AppDarkGreen = Color(0xFF2E821D)
val AppLightGreen = Color(0xFFD4F8C4)
val CardTextColor = Color.White
val SubtitleTextColor = Color(0xFFE0E0E0)
val FieldCream = Color(0xFFF4FFE9)

/** Контент главного экрана: список «Просмотренные». */
@Composable
fun MainContent(
    labs: List<Lab>,
    viewed: Map<String, Long>,
    contentPadding: PaddingValues,
    onOpen: (Lab) -> Unit,
    onAi: (Lab) -> Unit,
    onRename: (Lab, String) -> Unit
) {
    var renameTarget by remember { mutableStateOf<Lab?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 100.dp
        )
    ) {
        item {
            Text(
                text = "Просмотренные",
                fontSize = 24.sp,
                fontWeight = FontWeight.Normal,
                color = Color.Black,
                modifier = Modifier.padding(bottom = 16.dp, start = 4.dp)
            )
        }

        if (labs.isEmpty()) {
            item {
                Text(
                    text = "Пока пусто.\nОтсканируйте QR-код методички кнопкой ниже — она появится здесь.\nДолгим нажатием по карточке можно переименовать методичку.",
                    fontSize = 15.sp,
                    color = Color(0xFF4A6B40),
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                )
            }
        }

        items(labs, key = { it.id }) { lab ->
            MaterialCardItem(
                lab = lab,
                subtitle = "Смотрели: ${formatAgo(viewed[lab.id] ?: System.currentTimeMillis())}",
                onOpenClick = { onOpen(lab) },
                onAiClick = { onAi(lab) },
                onLongClick = { renameTarget = lab }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    renameTarget?.let { target ->
        RenameDialog(
            lab = target,
            onSave = { newTitle -> onRename(target, newTitle) },
            onDismiss = { renameTarget = null }
        )
    }
}

/** Общий список карточек методичек (используется в поиске и выборе лабы для ИИ). */
@Composable
fun LabCardsList(
    labs: List<Lab>,
    viewed: Map<String, Long>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onOpen: (Lab) -> Unit,
    onAi: (Lab) -> Unit,
    onRename: (Lab, String) -> Unit = { _, _ -> }
) {
    var renameTarget by remember { mutableStateOf<Lab?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 100.dp)
    ) {
        items(labs, key = { it.id }) { lab ->
            val seen = viewed[lab.id]
            MaterialCardItem(
                lab = lab,
                subtitle = if (seen != null) "Смотрели: ${formatAgo(seen)}" else "Ещё не открывали",
                onOpenClick = { onOpen(lab) },
                onAiClick = { onAi(lab) },
                onLongClick = { renameTarget = lab }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    renameTarget?.let { target ->
        RenameDialog(
            lab = target,
            onSave = { newTitle -> onRename(target, newTitle) },
            onDismiss = { renameTarget = null }
        )
    }
}

/** Диалог переименования методички (CMS даёт файлам «мусорные» имена). */
@Composable
fun RenameDialog(
    lab: Lab,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(lab.id) { mutableStateOf(lab.title) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = "Переименовать методичку",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            TextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text("Название", fontSize = 14.sp) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = FieldCream,
                    unfocusedContainerColor = FieldCream,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(text)
                onDismiss()
            }) {
                Text("Сохранить", color = AppDarkGreen, fontSize = 15.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = Color(0xFF666666), fontSize = 15.sp)
            }
        }
    )
}

@Composable
fun SidebarButton(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = AppDarkGreen,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Normal)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MaterialCardItem(
    lab: Lab,
    subtitle: String,
    onOpenClick: () -> Unit,
    onAiClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppDarkGreen),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onOpenClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lab.title,
                    color = CardTextColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = SubtitleTextColor,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            CardActionButton(icon = Icons.Default.ZoomIn, label = "Открыть", onClick = onOpenClick)

            Spacer(modifier = Modifier.width(8.dp))

            CardActionButton(icon = Icons.Default.AutoAwesome, label = "ИИ-ассистент", onClick = onAiClick)
        }
    }
}

@Composable
fun CardActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onClick() }
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = AppDarkGreen,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, color = Color.White, fontSize = 9.sp, lineHeight = 10.sp)
    }
}

@Composable
fun AutoResizingText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    targetFontSize: TextUnit = 16.sp,
    minFontSize: TextUnit = 9.sp,
) {
    var fontSizeValue by remember(text) { mutableFloatStateOf(targetFontSize.value) }
    var readyToDraw by remember(text) { mutableStateOf(false) }

    Text(
        text = text,
        color = color,
        fontSize = fontSizeValue.sp,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.drawWithContent {
            if (readyToDraw) drawContent()
        },
        onTextLayout = { textLayoutResult ->
            if (textLayoutResult.hasVisualOverflow) {
                val nextFontSize = fontSizeValue * 0.9f
                if (nextFontSize >= minFontSize.value) {
                    fontSizeValue = nextFontSize
                } else {
                    fontSizeValue = minFontSize.value
                    readyToDraw = true
                }
            } else {
                readyToDraw = true
            }
        }
    )
}

@Composable
fun EmptyListHint(text: String) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(text = text, fontSize = 15.sp, color = Color(0xFF4A6B40))
    }
}
