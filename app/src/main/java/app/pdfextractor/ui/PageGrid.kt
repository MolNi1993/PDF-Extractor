package app.pdfextractor.ui

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import app.pdfextractor.R

private const val THUMB_W = 420

/** Seitenübersicht: Raster mit Seitenzahl-Plakette; Tippen markiert. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PageGrid(vm: MainViewModel, enabled: Boolean, modifier: Modifier = Modifier) {
    val n = vm.source?.pageCount ?: 0
    LazyVerticalGrid(
        columns = GridCells.Fixed(vm.columns),
        modifier = modifier,
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items((0 until n).toList(), key = { it }) { i ->
            PageCell(vm, i, i in vm.selected, enabled)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageCell(vm: MainViewModel, index: Int, selected: Boolean, enabled: Boolean) {
    val key = "${vm.docVersion}_${index}_$THUMB_W"
    var bmp: Bitmap? by remember(key) { mutableStateOf(vm.cache.get(key)) }
    val r = vm.renderer
    LaunchedEffect(key, r) {
        if (bmp == null && r != null) {
            val b = r.render(index, THUMB_W)
            if (b != null) { vm.cache.put(key, b); bmp = b }
        }
    }
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White)
            .border(if (selected) 4.dp else 1.dp, if (selected) primary else Color(0xFFB0B4C0), RoundedCornerShape(4.dp))
            .combinedClickable(
                enabled = enabled,
                onClick = { vm.toggle(index) },
                onLongClick = { vm.selectRangeTo(index) }
            )
    ) {
        bmp?.let {
            Image(
                it.asImageBitmap(), contentDescription = stringResource(R.string.page_n, index + 1),
                modifier = Modifier.fillMaxSize().padding(2.dp), contentScale = ContentScale.Fit
            )
        }
        if (selected) Box(Modifier.fillMaxSize().background(primary.copy(alpha = 0.18f)))
        // Seitenzahl-Plakette
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xCC555555))
                .padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
            Text("${index + 1}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        // Häkchen
        if (selected) {
            Box(
                Modifier.align(Alignment.TopStart).padding(6.dp).size(26.dp).clip(CircleShape).background(primary),
                contentAlignment = Alignment.Center
            ) { Text("✓", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
