package org.template.firstai.commercial

/** Venue as stored in the dataset; [id] is the 1-based line number in /data/places files. */
data class CommercialVenue(
    val id: Long,
    val name: String,
    val lat: Double,
    val lng: Double,
)

/** Venue together with its exact geodesic distance (WGS84, meters) to the query point. */
data class VenueWithDistance(
    val venue: CommercialVenue,
    val exactDistanceMeters: Double,
)

/** Nearest venue in an API response; [distance] is the exact distance rounded to whole meters. */
data class NearestVenue(
    val id: Long,
    val name: String,
    val lat: Double,
    val lng: Double,
    val distance: Long,
)
