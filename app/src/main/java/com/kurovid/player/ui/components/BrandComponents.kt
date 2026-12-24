package com.kurovid.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.Sort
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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

/**
 * Displays the user's metallic chrome KUROVID logo badge PNG.
 */
@Composable
fun KuroLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Image(
        painter = painterResource(id = R.drawable.kurovid_logo_badge),
        contentDescription = "KUROVID Logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Displays the user's metallic chrome K-play + KUROVID wordmark PNG cleanly for the top-left header.
 */
@Composable
fun KuroVidWordmark(
    modifier: Modifier = Modifier,
    height: Dp = 26.dp
) {
    Image(
        painter = painterResource(id = R.drawable.kurovid_wordmark),
        contentDescription = "KUROVID",
        contentScale = ContentScale.Fit,
        modifier = modifier.height(height)
    )
}

/**
 * Modern 2025/2026 YouTube filter chip strip featuring a frosted Sort button pill on start
 * and animated color/press-scale transitions on every chip.
 */
@Composable
fun KuroFilterChipRow(
    selected: FilterChip,
    onSelect: (FilterChip) -> Unit,
    onOpenSort: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "sort_pill") {
            Box(
                modifier = Modifier
                    .kuroPressScale(0.90f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(KuroColors.SurfaceChip)
                    .border(0.7.dp, KuroColors.Hairline, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenSort)
                    .padding(horizontal = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = "Sort",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        items(FilterChip.entries, key = { it.id }) { chip ->
            val isSelected = chip == selected
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) Color.White else KuroColors.SurfaceChip,
                animationSpec = tween(160),
                label = "chipBg"
            )
            val txtColor by animateColorAsState(
                targetValue = if (isSelected) Color.Black else Color(0xFFF1F1F1),
                animationSpec = tween(160),
                label = "chipTxt"
            )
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
                    .kuroPressScale(0.92f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .border(
                        width = 0.7.dp,
                        color = if (isSelected) Color.White else KuroColors.Hairline,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(chip) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(labelRes),
                    color = txtColor,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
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
    size: Dp = 34.dp,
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
        KuroLogoMark(size = 82.dp)
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.perm_title),
            color = Color.White,
            fontSize = 20.sp,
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
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onGrantClick,
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = if (accent == KuroColors.Chrome) Color.Black else Color.White
            ),
            modifier = Modifier
                .kuroPressScale(0.96f)
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = stringResource(R.string.perm_allow),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onPickFileClick,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, KuroColors.Hairline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = KuroColors.SurfaceElevated,
                contentColor = Color.White
            ),
            modifier = Modifier
                .kuroPressScale(0.96f)
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text = stringResource(R.string.perm_open_file), fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
        shape = RoundedCornerShape(14.dp),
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
                    .kuroPressScale(0.92f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onManageClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}
