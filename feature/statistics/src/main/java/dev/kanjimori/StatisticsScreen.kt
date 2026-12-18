package dev.kanjimori

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.*
import dev.kanjimori.designsystem.R

@Composable
fun ColumnScope.StatisticsScreen(st: StudyState, day: Long, review: () -> Unit) {
    val types = stringArrayResource(R.array.types)
    val misses = st.misses
    Label(s(R.string.stats),26,bold=true,modifier=fill)
    Label(s(R.string.today),18,bold=true,modifier=fill)
    Today(st,day)
    Panel {
        Label(s(R.string.accuracy),18,bold=true)
        types.forEachIndexed { i,name ->
            val n=st.progress.types[i]?.total ?: 0
            val hit=st.progress.types[i]?.correct ?: 0
            Line {
                Label(name,14,Gray)
                Label(if(n==0) "–" else "$hit / $n   ·   "+(100*hit/n)+"%",14,bold=true)
            }
            Meter(hit.toFloat()/n.coerceAtLeast(1))
        }
    }
    Label(s(R.string.mistakes),20,bold=true,modifier=fill)
    if(misses.isEmpty()) Label(s(R.string.clean),15,Gray)
    else {
        Action(s(R.string.wrong_review,misses.size)){review()}
        misses.forEach { q ->
            Panel {
                Label(types[q.kind.ordinal],13,Blue,true)
                Label(q.prompt+"   →   "+q.answer,18,bold=true)
                if(q.kind==Kind.Sentence) Label(q.translation,14,Gray)
            }
        }
    }
}
