package org.template.firstai.commercial

/**
 * Consumer-side repository of venues. Implementations return up to [limit]
 * nearest candidates to (lat, lng) with exact geodesic distances.
 */
interface VenueRepository {
    suspend fun nearest(
        lat: Double,
        lng: Double,
        limit: Int,
    ): List<VenueWithDistance>
}
