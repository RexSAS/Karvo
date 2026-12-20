package com.karvo.ui.news

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karvo.KarvoApp
import com.karvo.R
import com.karvo.ui.components.AnnouncementDialog
import com.karvo.ui.components.EmptyState
import com.karvo.ui.components.LocalOpenPlace
import com.karvo.ui.components.NewsKevin
import com.karvo.ui.components.pose
import com.karvo.ui.settings.transparentRow
import com.karvo.ui.theme.AlpineTile
import com.karvo.ui.theme.headerFade
import com.karvo.ui.theme.underBars

/** News from Karvo: every current announcement, also the closed ones; tapped, it opens as a page to read again. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(onBack: () -> Unit) {
    val announcements = (LocalContext.current.applicationContext as KarvoApp).container.announcements
    val file by announcements.file.collectAsState()
    val news = announcements.all(file, LocalConfiguration.current.locales[0].language)
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    news.firstOrNull { it.id == opened }?.let { a ->
        AnnouncementDialog(a, onClose = { announcements.close(a.id); opened = null }, LocalOpenPlace.current)
    }
    Scaffold(
        containerColor = Color.Transparent, // the alpine backdrop shows through
        topBar = {
            CenterAlignedTopAppBar(
                modifier = Modifier.headerFade(),
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.news_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = underBars(padding, around = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (news.isEmpty()) item { EmptyState(stringResource(R.string.news_empty), Modifier.padding(top = 48.dp).fillMaxWidth()) }
            items(news) { a ->
                AlpineTile(Modifier.fillMaxWidth()) {
                    ListItem(
                        colors = transparentRow(),
                        leadingContent = a.kevin.pose()?.let { pose -> { NewsKevin(pose, a.drawing, Modifier.width(48.dp)) } },
                        headlineContent = { Text(a.title ?: a.text, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        supportingContent = if (a.title == null) null else { { Text(a.text, maxLines = 2, overflow = TextOverflow.Ellipsis) } },
                        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                        modifier = Modifier.clickable { opened = a.id },
                    )
                }
            }
        }
    }
}
