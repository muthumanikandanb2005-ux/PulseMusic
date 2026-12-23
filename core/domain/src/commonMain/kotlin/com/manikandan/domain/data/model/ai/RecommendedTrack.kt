package com.manikandan.domain.data.model.ai

import com.manikandan.domain.data.model.browse.album.Track

data class RecommendedTrack(
    val track: Track,
    val reason: String,
    val source: String,
)
