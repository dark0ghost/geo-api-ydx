package org.template.firstai.commercial

import java.lang.Math

/** Number of venues returned by the nearest-search endpoint (contract: exactly 100). */
const val NEAREST_LIMIT = 100

class NearestVenuesService(
    private val repository: VenueRepository,
) {
    /**
     * Returns the nearest venues sorted by (exact distance, id); rounding to
     * whole meters happens only on output and does not affect the order.
     */
    suspend fun nearest(
        lat: Double,
        lng: Double,
    ): List<NearestVenue> =
        repository
            .nearest(lat, lng, NEAREST_LIMIT)
            .sortedWith(compareBy<VenueWithDistance> { it.exactDistanceMeters }.thenBy { it.venue.id })
            .take(NEAREST_LIMIT)
            .map { (venue, exactDistance) ->
                NearestVenue(
                    id = venue.id,
                    name = venue.name,
                    lat = venue.lat,
                    lng = venue.lng,
                    distance = Math.round(exactDistance),
                )
            }
}
