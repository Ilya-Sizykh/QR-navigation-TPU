package com.example.qrnavigationapp

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qrnavigationapp.data.Lab

/** Экран «Поиск»: поиск лабораторных работ по названию. */
@Composable
fun SearchContent(
    labs: List<Lab>,
    viewed: Map<String, Long>,
    contentPadding: PaddingValues,
    onOpen: (Lab) -> Unit,
    onAi: (Lab) -> Unit,
    onRename: (Lab, String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val filtered = remember(labs, query) { filterLabs(labs, query, viewed) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Поиск",
            fontSize = 24.sp,
            fontWeight = FontWeight.Normal,
            color = Color.Black,
            modifier = Modifier.padding(
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = 16.dp,
                start = 4.dp
            )
        )

        SearchField(
            query = query,
            onQueryChange = { query = it },
            onSearchClick = { focusManager.clearFocus() }
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (filtered.isEmpty()) {
            Text(
                text = if (query.isBlank()) "Нет скачанных методичек — отсканируйте QR" else "Ничего не найдено",
                fontSize = 15.sp,
                color = Color(0xFF4A6B40),
                modifier = Modifier.padding(start = 4.dp)
            )
        } else {
            LabCardsList(
                labs = filtered,
                viewed = viewed,
                contentPadding = contentPadding,
                onOpen = onOpen,
                onAi = onAi,
                onRename = onRename
            )
        }
    }
}

/** Экран выбора лабораторной для ИИ-ассистента (пункт бокового меню). */
@Composable
fun AiPickerContent(
    labs: List<Lab>,
    viewed: Map<String, Long>,
    contentPadding: PaddingValues,
    onOpen: (Lab) -> Unit,
    onAi: (Lab) -> Unit,
    onRename: (Lab, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "ИИ-ассистент",
            fontSize = 24.sp,
            fontWeight = FontWeight.Normal,
            color = Color.Black,
            modifier = Modifier.padding(
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = 16.dp,
                start = 4.dp
            )
        )

        Text(
            text = "Выберите лабораторную работу — откроется отдельный чат с наставником:",
            fontSize = 14.sp,
            color = Color(0xFF4A6B40),
            lineHeight = 20.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 16.dp)
        )

        if (labs.isEmpty()) {
            Text(
                text = "Нет скачанных методичек — отсканируйте QR",
                fontSize = 15.sp,
                color = Color(0xFF4A6B40)
            )
        } else {
            LabCardsList(
                labs = labs,
                viewed = viewed,
                contentPadding = contentPadding,
                onOpen = onOpen,
                onAi = onAi,
                onRename = onRename
            )
        }
    }
}

private fun filterLabs(labs: List<Lab>, query: String, viewed: Map<String, Long>): List<Lab> {
    val q = query.trim()
    val base = if (q.isEmpty()) labs else labs.filter { it.title.contains(q, ignoreCase = true) }
    return base.sortedWith(
        compareByDescending<Lab> { viewed.containsKey(it.id) }
            .thenByDescending { viewed[it.id] ?: 0L }
            .thenBy { it.title.lowercase() }
    )
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchClick: () -> Unit
) {
    Surface(
        color = AppDarkGreen,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(FieldCream)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Название методички...",
                        fontSize = 16.sp,
                        color = Color(0xFF8A8A8A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    textStyle = TextStyle(color = Color.Black, fontSize = 16.sp),
                    cursorBrush = SolidColor(AppDarkGreen),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(onClick = onSearchClick) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Найти",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
