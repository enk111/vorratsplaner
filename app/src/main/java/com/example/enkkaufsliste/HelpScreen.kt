package com.example.enkkaufsliste

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HelpScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .statusBarsPadding()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("←", color = MaterialTheme.colorScheme.onPrimary, fontSize = 22.sp)
            }
            Text(
                stringResource(R.string.help_title),
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(12.dp)
        ) {
            HelpCard(
                stringResource(R.string.help_new_title),
                listOf(
                    stringResource(R.string.help_new_1),
                    stringResource(R.string.help_new_2)
                )
            )
            HelpCard(
                stringResource(R.string.help_share_title),
                listOf(
                    stringResource(R.string.help_share_1),
                    stringResource(R.string.help_share_2),
                    stringResource(R.string.help_share_3)
                )
            )
            HelpCard(
                stringResource(R.string.help_name_title),
                listOf(stringResource(R.string.help_name_1))
            )
            HelpCard(
                stringResource(R.string.help_leave_title),
                listOf(stringResource(R.string.help_leave_1))
            )
            HelpCard(
                stringResource(R.string.help_alexa_title),
                listOf(
                    stringResource(R.string.help_alexa_1),
                    stringResource(R.string.help_alexa_2),
                    stringResource(R.string.help_alexa_3),
                    stringResource(R.string.help_alexa_4),
                    stringResource(R.string.help_alexa_5)
                )
            )
        }
    }
}

@Composable
private fun HelpCard(title: String, paragraphs: List<String>) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        Text(
            title,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            color = MaterialTheme.colorScheme.primary
        )
        paragraphs.forEach {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}