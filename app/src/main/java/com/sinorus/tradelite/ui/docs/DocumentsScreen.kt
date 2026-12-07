package com.sinorus.tradelite.ui.docs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard

@Composable
fun DocumentsScreen() {
    val docs = listOf(
        stringResource(R.string.doc_1),
        stringResource(R.string.doc_2),
        stringResource(R.string.doc_3),
        stringResource(R.string.doc_4)
    )
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.docs_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        docs.forEach { d ->
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) { Text(d, modifier = Modifier.padding(14.dp)) }
        }
    }
}
