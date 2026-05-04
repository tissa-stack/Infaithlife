package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.infaithlife.android.R

@Composable
fun ProfileAvatarImage(
    photoUrl: String?,
    contentDescription: String?,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val defaultAvatar = painterResource(R.drawable.ic_default_avatar)
    val scheme = MaterialTheme.colorScheme
    // Soft primary-tinted plate (similar to reference: very light circle behind the glyph).
    val defaultAvatarPlate = lerp(scheme.surface, scheme.primary, 0.30f)
    val defaultAvatarIconTint = ColorFilter.tint(Color.White)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(defaultAvatarPlate),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = defaultAvatar,
                    contentDescription = contentDescription,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(size * 0.14f),
                    contentScale = ContentScale.Fit,
                    colorFilter = defaultAvatarIconTint,
                )
            }
        } else {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
                loading = {
                    ShimmerBox(
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape
                    )
                },
                error = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(defaultAvatarPlate),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = defaultAvatar,
                            contentDescription = contentDescription,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(size * 0.14f),
                            contentScale = ContentScale.Fit,
                            colorFilter = defaultAvatarIconTint,
                        )
                    }
                }
            )
        }
    }
}
