package com.wanderwildwood.jimeikin.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.wanderwildwood.jimeikin.CalmMusicViewModel
import com.wanderwildwood.jimeikin.data.CoverIndex

@Composable
internal fun AlbumArtwork(viewModel: CalmMusicViewModel, localSongId: String?) {
    val index by CoverIndex.current.collectAsState()
    // Forget the previous bitmap immediately on a track switch, even if IO is still finishing.
    key(localSongId) {
        val image by produceState<android.graphics.Bitmap?>(viewModel.cachedCover(localSongId), index) {
            value = viewModel.coverFor(localSongId, index)
        }
        image?.let { bitmap ->
            Image(
                bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                contentDescription = null,
                modifier = Modifier.fillMaxSize().keepColors(),
                contentScale = ContentScale.Fit,
                colorFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) },
            )
        }
    }
}
