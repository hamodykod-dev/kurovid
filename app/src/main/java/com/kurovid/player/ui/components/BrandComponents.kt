package com.kurovid.player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurovid.player.R
import com.kurovid.player.data.FilterChip
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.ui.theme.KuroColors
import com.kurovid.player.ui.theme.LocalKuroAccent
import kotlin.math.abs

@Composable
fun KuroLogoMark(
    modifier: Modifier = Modifier,
    height: Dp = 24.dp
) {
    val accent = LocalKuroAccent.current
    val width = height * 1.38f
    val glyphColor = if (accent == Color.White) Color.Black else Color.White

    Canvas(modifier = modifier.size(width = width, height = height)) {
        drawRoundRect(
            color = accent,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(size.height * 0.28f, size.height * 0.28f)
        )
        // Stylized K-play glyph matching the adaptive launcher icon
        val barW = size.width * 0.11f
        val barH = size.height * 0.56f
        val barX = size.width * 0.27f
        val barY = (size.height - barH) / 2f
        drawRect(
            color = glyphColor,
            topLeft = Offset(barX, barY),
            size = Size(barW, barH)
        )
        val path = Path().apply {
            moveTo(size.width * 0.43f, size.height * 0.50f)
            lineTo(size.width * 0.74f, size.height * 0.23f)
            lineTo(size.width * 0.74f, size.height * 0.39f)
            lineTo(size.width * 0.56f, size.height * 0.50f)
            lineTo(size.width * 0.74f, size.height * 0.61f)
            lineTo(size.width * 0.74f, size.height * 0.77f)
            close()
        }
        drawPath(path, color = glyphColor)
    }
}

@Composable
fun KuroVidWordmark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        KuroLogoMark(height = 22.dp)
        Text(
            text = "KUROVID",
            color = KuroColors.TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.6).sp
        )
    }
}

@Composable
fun KuroFilterChipRow(
    selected: FilterChip,
    onSelect: (FilterChip) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(FilterChip.entries, key = { it.id }) { chip ->
            val isSelected = chip == selected
            val labelRes = when (chip) {
                FilterChip.ALL -> R.string.chip_all
                FilterChip.RECENT -> R.string.chip_recent
                FilterChip.UNWATCHED -> R.string.chip_unwatched
                FilterChip.IN_PROGRESS -> R.string.chip_in_progress
                FilterChip.FAVORITES -> R.string.chip_favorites
                FilterChip.HD -> R.string.chip_hd
                FilterChip.LONG -> R.string.chip_long
                FilterChip.SHORT -> R.string.chip_short
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) Color.White else KuroColors.SurfaceChip)
                    .clickable { onSelect(chip) }
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(labelRes),
                    color = if (isSelected) Color.Black else Color(0xFFF1F1F1),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

private val avatarPalette = listOf(
    Color(0xFFE50914),
    Color(0xFF0088CC),
    Color(0xFF00A884),
    Color(0xFF9C27B0),
    Color(0xFFFF6D00),
    Color(0xFF2962FF),
    Color(0xFFD81B60),
    Color(0xFF00838F)
)

@Composable
fun FolderMonogramAvatar(
    folderName: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val bgColor = avatarPalette[abs(folderName.hashCode()) % avatarPalette.size]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor.copy(alpha = 0.22f))
            .border(1.dp, bgColor.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = FormatUtils.folderInitials(folderName),
            color = Color.White,
            fontSize = (size.value * 0.36f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PermissionEmptyState(
    onGrantClick: () -> Unit,
    onPickFileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalKuroAccent.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(KuroColors.SurfaceElevated)
                .border(1.dp, KuroColors.Hairline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.VideoLibrary,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.perm_title),
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.perm_body),
            color = KuroColors.TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onGrantClick,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = if (accent == Color.White) Color.Black else Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = stringResource(R.string.perm_allow),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onPickFileClick,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, KuroColors.Hairline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text = stringResource(R.string.perm_open_file), fontSize = 14.sp)
        }
    }
}

@Composable
fun PartialAccessBanner(
    onManageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        color = KuroColors.SurfaceElevated,
        border = BorderStroke(1.dp, KuroColors.Hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = LocalKuroAccent.current,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.perm_partial_title),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.perm_partial_body),
                    color = KuroColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
            Text(
                text = stringResource(R.string.perm_manage),
                color = LocalKuroAccent.current,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onManageClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}
