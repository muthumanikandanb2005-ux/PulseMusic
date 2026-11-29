package com.manikandan.data.parser

import com.manikandan.kotlinytmusicscraper.models.SectionListRenderer
import com.manikandan.kotlinytmusicscraper.models.response.BrowseResponse
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HomeAndChartParserTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
            isLenient = true
            coerceInputValues = true
        }

    @Test
    fun parseMixedContentParsesSongMixesLocalizedQuickPicksAndGridShelves() {
        val raw =
            """
            {
              "responseContext": {},
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicCarouselShelfRenderer": {
                                  "itemSize": "MUSIC_CAROUSEL_ITEM_SIZE_SMALL",
                                  "header": {
                                    "musicCarouselShelfBasicHeaderRenderer": {
                                      "title": { "runs": [ { "text": "Song mixes" } ] }
                                    }
                                  },
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "playlistItemData": { "videoId": "vidQuick1" },
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {
                                              "thumbnails": [ { "url": "https://img.example/q1.jpg", "width": 120, "height": 120 } ]
                                            }
                                          }
                                        },
                                        "flexColumns": [
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [ { "text": "First Quick Pick" } ] }
                                            }
                                          },
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [ { "text": "Anirudh Ravichander" } ] }
                                            }
                                          },
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [ { "text": "98M plays" } ] }
                                            }
                                          }
                                        ]
                                      }
                                    },
                                    {},
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": { "runs": [ { "text": "Tamil Supermix" } ] },
                                        "subtitle": { "runs": [ { "text": "Playlist" } ] },
                                        "thumbnailRenderer": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {
                                              "thumbnails": [ { "url": "https://img.example/mix1.jpg", "width": 226, "height": 226 } ]
                                            }
                                          }
                                        },
                                        "navigationEndpoint": {
                                          "browseEndpoint": { "browseId": "VLPL_MIX_1" }
                                        }
                                      }
                                    }
                                  ]
                                }
                              },
                              {
                                "musicShelfRenderer": {
                                  "title": { "runs": [ { "text": "விரைவுத் தேர்வுகள்" } ] },
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "playlistItemData": { "videoId": "vidLocalized2" },
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {
                                              "thumbnails": [ { "url": "https://img.example/q2.jpg", "width": 120, "height": 120 } ]
                                            }
                                          }
                                        },
                                        "flexColumns": [
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [ { "text": "Second Track" } ] }
                                            }
                                          },
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": { "runs": [ { "text": "A.R. Rahman" } ] }
                                            }
                                          }
                                        ]
                                      }
                                    }
                                  ]
                                }
                              },
                              {
                                "itemSectionRenderer": {
                                  "contents": [
                                    {
                                      "gridRenderer": {
                                        "header": {
                                          "gridHeaderRenderer": {
                                            "title": { "runs": [ { "text": "Featured Playlists" } ] }
                                          }
                                        },
                                        "items": [
                                          {
                                            "musicTwoRowItemRenderer": {
                                              "title": { "runs": [ { "text": "Evening Chill" } ] },
                                              "thumbnailRenderer": {
                                                "musicThumbnailRenderer": {
                                                  "thumbnail": {
                                                    "thumbnails": [ { "url": "https://img.example/grid1.jpg", "width": 226, "height": 226 } ]
                                                  }
                                                }
                                              },
                                              "navigationEndpoint": {
                                                "browseEndpoint": { "browseId": "VLPL_GRID_1" }
                                              }
                                            }
                                          }
                                        ]
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val response = json.decodeFromString<BrowseResponse>(raw)
        val sections =
            response.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
        val items = parseMixedContent(sections, viewString = "views", songString = "songs")

        assertEquals(3, items.size)
        assertEquals("Song mixes", items[0].title)
        assertEquals(2, items[0].contents.size)
        assertNotNull(items[0].contents.firstOrNull { it?.videoId == "vidQuick1" })
        assertNotNull(items[0].contents.firstOrNull { it?.playlistId == "VLPL_MIX_1" })

        assertEquals("விரைவுத் தேர்வுகள்", items[1].title)
        assertEquals("vidLocalized2", items[1].contents.firstOrNull()?.videoId)

        assertEquals("Featured Playlists", items[2].title)
        assertEquals("VLPL_GRID_1", items[2].contents.firstOrNull()?.playlistId)
    }

    @Test
    fun parseChartPreservesValidPlaylistsWhenAnItemLacksBrowseId() {
        val raw =
            """
            {
              "contents": [
                {
                  "musicCarouselShelfRenderer": {
                    "itemSize": "MUSIC_CAROUSEL_ITEM_SIZE_SMALL",
                    "header": {
                      "musicCarouselShelfBasicHeaderRenderer": {
                        "title": { "runs": [ { "text": "Charts" } ] }
                      }
                    },
                    "contents": [
                      {
                        "musicTwoRowItemRenderer": {
                          "title": { "runs": [ { "text": "Broken Item Without BrowseId" } ] },
                          "thumbnailRenderer": {
                            "musicThumbnailRenderer": {
                              "thumbnail": {
                                "thumbnails": [ { "url": "https://img.example/c0.jpg", "width": 226, "height": 226 } ]
                              }
                            }
                          },
                          "navigationEndpoint": {
                            "watchEndpoint": { "videoId": "watchOnly1" }
                          }
                        }
                      },
                      {
                        "musicTwoRowItemRenderer": {
                          "title": { "runs": [ { "text": "Top 100 Songs India" } ] },
                          "thumbnailRenderer": {
                            "musicThumbnailRenderer": {
                              "thumbnail": {
                                "thumbnails": [ { "url": "https://img.example/c1.jpg", "width": 226, "height": 226 } ]
                              }
                            }
                          },
                          "navigationEndpoint": {
                            "browseEndpoint": { "browseId": "VLPL4fGSI1pDJn40" }
                          }
                        }
                      }
                    ]
                  }
                },
                {
                  "musicCarouselShelfRenderer": {
                    "itemSize": "MUSIC_CAROUSEL_ITEM_SIZE_SMALL",
                    "header": {
                      "musicCarouselShelfBasicHeaderRenderer": {
                        "title": { "runs": [ { "text": "Top artists" } ] }
                      }
                    },
                    "contents": [
                      {
                        "musicResponsiveListItemRenderer": {
                          "thumbnail": {
                            "musicThumbnailRenderer": {
                              "thumbnail": {
                                "thumbnails": [ { "url": "https://img.example/a1.jpg", "width": 120, "height": 120 } ]
                              }
                            }
                          },
                          "navigationEndpoint": {
                            "browseEndpoint": { "browseId": "UCArtist1" }
                          },
                          "flexColumns": [
                            {
                              "musicResponsiveListItemFlexColumnRenderer": {
                                "text": { "runs": [ { "text": "A.R. Rahman" } ] }
                              }
                            },
                            {
                              "musicResponsiveListItemFlexColumnRenderer": {
                                "text": { "runs": [ { "text": "12M subscribers" } ] }
                              }
                            }
                          ],
                          "customIndexColumn": {
                            "musicCustomIndexColumnRenderer": {
                              "text": { "runs": [ { "text": "1" } ] }
                            }
                          }
                        }
                      }
                    ]
                  }
                }
              ]
            }
            """.trimIndent()

        val sectionList = json.decodeFromString<SectionListRenderer>(raw)
        val chart = parseChart(sectionList)
        assertNotNull(chart)
        assertEquals(1, chart.listChartItem.size)
        val chartPlaylists = chart.listChartItem.first().playlists
        assertEquals(1, chartPlaylists.size)
        assertEquals("VLPL4fGSI1pDJn40", chartPlaylists.first().id)
        assertTrue(chart.artists.itemArtists.isNotEmpty())
        assertEquals("A.R. Rahman", chart.artists.itemArtists.first().title)
    }
}
