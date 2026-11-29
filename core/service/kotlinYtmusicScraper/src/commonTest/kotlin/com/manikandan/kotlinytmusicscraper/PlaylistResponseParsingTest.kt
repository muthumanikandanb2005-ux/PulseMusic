package com.manikandan.kotlinytmusicscraper

import com.manikandan.kotlinytmusicscraper.models.MusicResponsiveListItemRenderer
import com.manikandan.kotlinytmusicscraper.models.YouTubeClient
import com.manikandan.kotlinytmusicscraper.models.YouTubeLocale
import com.manikandan.kotlinytmusicscraper.models.response.BrowseResponse
import com.manikandan.kotlinytmusicscraper.pages.RelatedPage
import com.manikandan.kotlinytmusicscraper.parser.fromPlaylistContinuationToTracks
import com.manikandan.kotlinytmusicscraper.parser.fromPlaylistToTrack
import com.manikandan.kotlinytmusicscraper.parser.getContinuePlaylistContinuation
import com.manikandan.kotlinytmusicscraper.parser.getPlaylistContinuation
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaylistResponseParsingTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
            isLenient = true
            coerceInputValues = true
        }

    @Test
    fun parsesTwoColumnPlaylistWithMusicShelfFallbackAndToken() {
        val raw =
            """
            {
              "responseContext": {},
              "contents": {
                "twoColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicEditablePlaylistDetailHeaderRenderer": {
                                  "header": {
                                    "musicResponsiveHeaderRenderer": {
                                      "title": { "runs": [ { "text": "My Mix" } ] }
                                    }
                                  }
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ],
                  "secondaryContents": {
                    "sectionListRenderer": {
                      "contents": [
                        {
                          "musicShelfRenderer": {
                            "contents": [
                              {
                                "musicResponsiveListItemRenderer": {
                                  "playlistItemData": { "videoId": "vid123" },
                                  "thumbnail": {
                                    "musicThumbnailRenderer": {
                                      "thumbnail": {
                                        "thumbnails": [ { "url": "https://img.example/1.jpg", "width": 120, "height": 120 } ]
                                      }
                                    }
                                  },
                                  "flexColumns": [
                                    {
                                      "musicResponsiveListItemFlexColumnRenderer": {
                                        "text": { "runs": [ { "text": "Track One" } ] }
                                      }
                                    },
                                    {
                                      "musicResponsiveListItemFlexColumnRenderer": {
                                        "text": { "runs": [ { "text": "Artist A" } ] }
                                      }
                                    }
                                  ]
                                }
                              }
                            ],
                            "continuations": [
                              {
                                "nextContinuationData": { "continuation": "CONT_NEXT_1" }
                              }
                            ]
                          }
                        }
                      ]
                    }
                  }
                }
              }
            }
            """.trimIndent()

        val parsed = json.decodeFromString<BrowseResponse>(raw)
        val tracks = parsed.fromPlaylistToTrack()
        assertEquals(1, tracks.size)
        assertEquals("vid123", tracks.first().id)
        assertEquals("Track One", tracks.first().title)
        assertEquals("CONT_NEXT_1", parsed.getPlaylistContinuation())
    }

    @Test
    fun parsesContinuationFromSectionListContinuationAndActionWithoutTargetId() {
        val sectionContJson =
            """
            {
              "responseContext": {},
              "continuationContents": {
                "sectionListContinuation": {
                  "contents": [
                    {
                      "musicPlaylistShelfRenderer": {
                        "playlistId": "PL123",
                        "collapsedItemCount": 0,
                        "contents": [
                          {
                            "musicResponsiveListItemRenderer": {
                              "playlistItemData": { "videoId": "vid456" },
                              "thumbnail": {
                                "musicThumbnailRenderer": {
                                  "thumbnail": {
                                    "thumbnails": [ { "url": "https://img.example/2.jpg", "width": 120, "height": 120 } ]
                                  }
                                }
                              },
                              "flexColumns": [
                                {
                                  "musicResponsiveListItemFlexColumnRenderer": {
                                    "text": { "runs": [ { "text": "Track Two" } ] }
                                  }
                                }
                              ]
                            }
                          }
                        ]
                      }
                    }
                  ],
                  "continuations": [
                    { "nextContinuationData": { "continuation": "CONT_NEXT_2" } }
                  ]
                }
              }
            }
            """.trimIndent()

        val secResp = json.decodeFromString<BrowseResponse>(sectionContJson)
        val secTracks = secResp.fromPlaylistContinuationToTracks()
        assertEquals(1, secTracks.size)
        assertEquals("vid456", secTracks.first().id)
        assertEquals("CONT_NEXT_2", secResp.getContinuePlaylistContinuation())

        val actionContJson =
            """
            {
              "responseContext": {},
              "onResponseReceivedActions": [
                {
                  "appendContinuationItemsAction": {
                    "continuationItems": [
                      {
                        "musicResponsiveListItemRenderer": {
                          "playlistItemData": { "videoId": "vid789" },
                          "flexColumns": [
                            {
                              "musicResponsiveListItemFlexColumnRenderer": {
                                "text": { "runs": [ { "text": "Track Three" } ] }
                              }
                            }
                          ]
                        }
                      },
                      {
                        "continuationItemRenderer": {
                          "continuationEndpoint": {
                            "continuationCommand": { "token": "CONT_NEXT_3" }
                          }
                        }
                      }
                    ]
                  }
                }
              ]
            }
            """.trimIndent()

        val actResp = json.decodeFromString<BrowseResponse>(actionContJson)
        val actTracks = actResp.fromPlaylistContinuationToTracks()
        assertEquals(1, actTracks.size)
        assertEquals("vid789", actTracks.first().id)
        assertEquals("CONT_NEXT_3", actResp.getContinuePlaylistContinuation())
    }

    @Test
    fun parsesLibraryItemSectionRendererGrid() {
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
                                "itemSectionRenderer": {
                                  "contents": [
                                    {
                                      "gridRenderer": {
                                        "items": [
                                          {
                                            "musicTwoRowItemRenderer": {
                                              "title": { "runs": [ { "text": "Liked Music" } ] },
                                              "navigationEndpoint": {
                                                "browseEndpoint": { "browseId": "VLLM" }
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

        val parsed = json.decodeFromString<BrowseResponse>(raw)
        val section = parsed.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()
        val itemSection = section?.itemSectionRenderer
        assertNotNull(itemSection)
        val grid = itemSection.contents?.firstOrNull()?.gridRenderer
        assertNotNull(grid)
        assertEquals("VLLM", grid.items.firstOrNull()?.musicTwoRowItemRenderer?.navigationEndpoint?.browseEndpoint?.browseId)
    }

    @Test
    fun youTubeClientToContextFallsBackToDefaultVisitorData() {
        val locale = YouTubeLocale(gl = "IN", hl = "en")
        assertEquals(
            YouTube.DEFAULT_VISITOR_DATA,
            YouTubeClient.WEB_REMIX.toContext(locale, null).client.visitorData,
        )
        assertEquals(
            YouTube.DEFAULT_VISITOR_DATA,
            YouTubeClient.WEB_REMIX.toContext(locale, "").client.visitorData,
        )
        assertEquals(
            "CgtCustomVisitor123",
            YouTubeClient.WEB_REMIX.toContext(locale, "CgtCustomVisitor123").client.visitorData,
        )
    }

    @Test
    fun relatedPageParsesSongWithoutAlbumBrowseIdOrArtistLinks() {
        val rendererJson =
            """
            {
              "playlistItemData": { "videoId": "songNoAlbum1" },
              "thumbnail": {
                "croppedSquareThumbnailRenderer": {
                  "thumbnail": {
                    "thumbnails": [
                      { "url": "https://img.example/cropped.jpg", "width": 120, "height": 120 }
                    ]
                  }
                }
              },
              "flexColumns": [
                {
                  "musicResponsiveListItemFlexColumnRenderer": {
                    "text": { "runs": [ { "text": "Midnight Track" } ] }
                  }
                },
                {
                  "musicResponsiveListItemFlexColumnRenderer": {
                    "text": { "runs": [ { "text": "Indie Artist" } ] }
                  }
                },
                {
                  "musicResponsiveListItemFlexColumnRenderer": {
                    "text": { "runs": [ { "text": "1.2M plays" } ] }
                  }
                }
              ]
            }
            """.trimIndent()

        val renderer = json.decodeFromString<MusicResponsiveListItemRenderer>(rendererJson)
        val song = RelatedPage.fromMusicResponsiveListItemRenderer(renderer)
        assertNotNull(song)
        assertEquals("songNoAlbum1", song.id)
        assertEquals("Midnight Track", song.title)
        assertEquals(listOf("Indie Artist"), song.artists.map { it.name })
        assertNull(song.album)
        assertEquals("https://img.example/cropped.jpg", song.thumbnail)
        assertTrue(song.thumbnails == null)
    }
}
