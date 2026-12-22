package com.ajeetvishwakarma.hackinghotspot.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import com.ajeetvishwakarma.hackinghotspot.R

@Composable
fun AppBrandMark(
    size: Dp,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(R.drawable.ic_brand_mark),
        contentDescription = contentDescription,
        modifier = modifier.size(size).clip(RoundedCornerShape(size * 0.32f)),
    )
}
