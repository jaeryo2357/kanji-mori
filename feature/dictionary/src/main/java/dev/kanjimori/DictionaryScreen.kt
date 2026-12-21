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
    val anyLevel = s(R.string.all_levels)
    var selected by rememberSaveable { mutableStateOf(anyLevel) }
    var limit by rememberSaveable(query,selected) { mutableIntStateOf(30) }
    Row(fill.horizontalScroll(rememberScrollState()), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf(anyLevel,"N5","N4","N3","N2","N1").forEach { level ->
            FilterChip(selected==level,{selected=level},{Text(level)})
        }
    }
    val filtered=remember(st.catalog,query,selected) {
        val term=query.trim()
        st.entries.filter { e ->
            (selected==anyLevel || selected==e.level) &&
                (term.isEmpty() || term in e.radical || e.f.any { term in it } || term in e.kana ||
                    term in e.f[7].replace(".","").replace("-",""))
        }
    }
    Label(s(R.string.found,filtered.size),14,Gray)
    if(filtered.isEmpty()) Label(s(R.string.none))
    filtered.take(limit).forEach { e ->
        Row(fill.clip(round(16)).background(CardSurface).clickable {detail(e)}.padding(16.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
            Label(e.glyph,32,jp=true)
            Column(Modifier.weight(1f)) {
                Label(e.level+" · "+e.meaning,16,bold=true)
                Label(e.kana+"  ·  "+e.readings[1],14,Gray)
            }
            val count = st.mastered(e)
            Label("$count / ${e.kinds.size}", 13, if (count > 0) Blue else Gray)
        }
    }
    if(limit<filtered.size) Action(s(R.string.more),Sky,Blue){limit+=30}
}
