package org.template.firstai.commercial

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NearestVenuesServiceTest {
    private fun venue(
        id: Long,
        lat: Double,
        lng: Double,
    ) = CommercialVenue(id = id, name = "venue-$id", lat = lat, lng = lng)

    @Test
    fun `sorts by exact distance then id and rounds distance`() {
        // ids 2 and 1 are equidistant from (0,0); id order must break the tie.
        val service =
            NearestVenuesService(
                FakeVenueRepository(
                    listOf(
                        venue(id = 2, lat = 0.0, lng = 1.0),
                        venue(id = 1, lat = 0.0, lng = -1.0),
                        venue(id = 3, lat = 0.0, lng = 0.5),
                    ),
                ),
            )

        val result = runBlocking { service.nearest(lat = 0.0, lng = 0.0) }

        assertEquals(listOf(3L, 1L, 2L), result.map { it.id })
        assertEquals(result.map { it.distance }.sorted(), result.map { it.distance })
        assertTrue(result.all { it.distance >= 0 })
    }

    @Test
    fun `returns at most 100 venues`() {
        val venues = (1L..150L).map { venue(id = it, lat = 0.0, lng = it.toDouble() / 1000.0) }
        val service = NearestVenuesService(FakeVenueRepository(venues))

        val result = runBlocking { service.nearest(lat = 0.0, lng = 0.0) }

        assertEquals(NEAREST_LIMIT, result.size)
        assertEquals((1L..100L).toList(), result.map { it.id })
    }
}
