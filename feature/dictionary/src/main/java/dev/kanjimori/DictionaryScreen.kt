package dev.kanjimori

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import dev.kanjimori.designsystem.R

@Composable
fun ColumnScope.DictionaryScreen(st: StudyState, detail: (Entry) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    Label(s(R.string.dictionary),26,bold=true,modifier=fill)
    Label(s(R.string.mastery_rule),14,Gray,modifier=fill)
    OutlinedTextField(query,{query=it},fill,singleLine=true,shape=round(16),
        leadingIcon={Icon(Icons.Default.Search,null)},
        placeholder={Text(s(R.string.search))},
        trailingIcon={if(query.isNotEmpty()) IconButton({query=""}) {
            Icon(Icons.Default.Close,s(R.string.close))
        }})
    val filtered=st.entries.filter { e ->
        (e.f.take(11) + e.f.drop(19)).any { query.trim() in it } || query.trim() in e.kana
    }
    if(filtered.isEmpty()) Label(s(R.string.none))
    filtered.forEach { e ->
        Row(fill.clip(round(16)).background(White).clickable {detail(e)}.padding(16.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
            Label(e.glyph,32,jp=true)
            Column(Modifier.weight(1f)) {
                Label(e.meaning,16,bold=true)
                Label(e.kana+"  ·  "+e.readings[1],14,Gray)
            }
            val count = st.mastered(e)
            Label("$count / ${Kind.entries.size}", 13, if (count > 0) Blue else Gray)
        }
    }
}
