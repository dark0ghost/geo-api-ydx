package org.template.firstai.commercial

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** In-memory repository for tests; distances via haversine (test-only approximation). */
class FakeVenueRepository(
    private val venues: List<CommercialVenue> = emptyList(),
    private val failure: Throwable? = null,
) : VenueRepository {
    override suspend fun nearest(
        lat: Double,
        lng: Double,
        limit: Int,
    ): List<VenueWithDistance> {
        failure?.let { throw it }

        @Suppress("MagicNumber")
        fun haversineMeters(
            lat1: Double,
            lng1: Double,
            lat2: Double,
            lng2: Double,
        ): Double {
            val earthRadiusMeters = 6_371_008.8
            val dLat = Math.toRadians(lat2 - lat1)
            val dLng = Math.toRadians(lng2 - lng1)
            val a =
                sin(dLat / 2) * sin(dLat / 2) +
                    cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2) * sin(dLng / 2)
            return 2 * earthRadiusMeters * atan2(sqrt(a), sqrt(1 - a))
        }

        return venues
            .map { it to haversineMeters(lat, lng, it.lat, it.lng) }
            .sortedWith(compareBy<Pair<CommercialVenue, Double>> { it.second }.thenBy { it.first.id })
            .take(limit)
            .map { (venue, distance) -> VenueWithDistance(venue, distance) }
    }
}
