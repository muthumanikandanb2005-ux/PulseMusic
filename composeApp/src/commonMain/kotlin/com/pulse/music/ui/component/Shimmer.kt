package com.pulse.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pulse.music.extension.shimmer
import com.pulse.music.ui.theme.LocalAppColors

@Composable
fun HomeItemShimmer() {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Box(
            Modifier
                .width(160.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(color = LocalAppColors.current.shimmerBackground)
                .shimmer(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            userScrollEnabled = false,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(10) {
                PlaylistShimmer()
            }
        }
    }
}

@Composable
fun PlaylistShimmer() {
    Column(
        Modifier
            .height(260.dp)
            .padding(6.dp),
    ) {
        Box(
            Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(color = LocalAppColors.current.shimmerBackground)
                .shimmer(),
        )
        Spacer(modifier = Modifier.size(10.dp))
        Box(
            Modifier
                .width(136.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(color = LocalAppColors.current.shimmerBackground)
                .shimmer(),
        )
        Spacer(modifier = Modifier.size(8.dp))
        Box(
            Modifier
                .width(104.dp)
                .height(14.dp)
                .clip(CircleShape)
                .background(color = LocalAppColors.current.shimmerBackground)
                .shimmer(),
        )
    }
}

@Composable
fun QuickPicksShimmerItem() {
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(LocalAppColors.current.shimmerBackground)
                .shimmer(),
        )
        Column(
            Modifier
                .padding(start = 14.dp)
                .wrapContentHeight(align = Alignment.CenterVertically)
                .align(Alignment.CenterVertically),
        ) {
            Box(
                Modifier
                    .width(220.dp)
                    .height(16.dp)
                    .clip(CircleShape)
                    .background(LocalAppColors.current.shimmerBackground)
                    .shimmer(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                Modifier
                    .width(150.dp)
                    .height(13.dp)
                    .clip(CircleShape)
                    .background(LocalAppColors.current.shimmerBackground)
                    .shimmer(),
            )
        }
    }
}

@Composable
fun QuickPicksShimmer() {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(16.dp),
    ) {
        Box(
            Modifier
                .width(140.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(color = LocalAppColors.current.shimmerBackground)
                .shimmer(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column {
            repeat(4) {
                QuickPicksShimmerItem()
            }
        }
    }
}

@Composable
fun HomeShimmer() {
    Column(
        Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        QuickPicksShimmer()
        LazyColumn(
            userScrollEnabled = false,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(6) {
                HomeItemShimmer()
            }
        }
    }
}

@Composable
fun ShimmerSearchItem() {
    Row(
        modifier =
            Modifier
                .padding(vertical = 8.dp, horizontal = 16.dp)
                .wrapContentHeight(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(LocalAppColors.current.shimmerBackground)
                    .shimmer(),
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column {
            Box(
                modifier =
                    Modifier
                        .width(200.dp)
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(LocalAppColors.current.shimmerBackground)
                        .shimmer(),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier =
                    Modifier
                        .width(150.dp)
                        .height(13.dp)
                        .clip(CircleShape)
                        .background(LocalAppColors.current.shimmerBackground)
                        .shimmer(),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier =
                    Modifier
                        .width(84.dp)
                        .height(11.dp)
                        .clip(CircleShape)
                        .background(LocalAppColors.current.shimmerBackground)
                        .shimmer(),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ShimmerSearchItemPreview() {
    ShimmerSearchItem()
}
