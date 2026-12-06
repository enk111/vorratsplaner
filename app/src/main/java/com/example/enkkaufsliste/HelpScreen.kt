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
                "Hilfe",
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
                "Neue Liste anlegen",
                listOf(
                    "Öffne das Menü (☰) und tippe auf „Neue Liste“. Gib einen Namen ein und wähle optional eine Farbe, zum Beispiel „Drogerie“.",
                    "Die neue Liste ist zunächst nur auf diesem Gerät gespeichert und funktioniert auch ohne Internet."
                )
            )
            HelpCard(
                "Liste teilen und verbinden",
                listOf(
                    "1. Öffne die Liste und tippe oben auf „Teilen“ (bei einer Liste, die nur lokal ist, heißt der Knopf „Verbinden“). Die App zeigt einen sechsstelligen PIN. Er ist 10 Minuten gültig und nur einmal verwendbar.",
                    "2. Die zweite Person öffnet in ihrer App das Menü (☰), tippt auf „Mit PIN beitreten“ und gibt den PIN ein.",
                    "Danach teilt ihr dieselbe Liste samt Name und Farbe. Änderungen erscheinen nach wenigen Sekunden auf beiden Geräten. Ohne Internet wird später automatisch abgeglichen."
                )
            )
            HelpCard(
                "Name und Farbe ändern",
                listOf(
                    "Tippe in der Liste auf ⋮ und dann auf „Name und Farbe …“. Bei geteilten Listen sehen beide die Änderung."
                )
            )
            HelpCard(
                "Liste verlassen",
                listOf(
                    "Tippe in der Liste auf ⋮ und dann auf „Liste verlassen“. Die Artikel werden von diesem Gerät entfernt, die Liste bleibt für andere erhalten. Mit einem neuen PIN kannst du ihr wieder beitreten."
                )
            )
            HelpCard(
                "Alexa verbinden",
                listOf(
                    "1. Aktiviere in der Alexa-App den Skill „Vorratsplaner“.",
                    "2. Öffne in dieser App die gewünschte Liste, tippe auf ⋮ und dann auf „Alexa verbinden …“. Es erscheint ein PIN.",
                    "3. Sage: „Alexa, öffne Vorratsplaner“ und danach „PIN“ mit den sechs Ziffern.",
                    "4. Ab dann genügt: „Alexa, sage Vorratsplaner Milch hinzufügen“. Alexa fragt „Was noch?“, bis du „nichts“ sagst.",
                    "Alexa gehört immer zu einer Liste. Um sie zu wechseln, verbindest du eine andere Liste auf demselben Weg."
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