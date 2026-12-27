package org.template.firstai.transport.http

import kotlinx.serialization.Serializable
import org.template.firstai.commercial.NearestVenue

@Serializable
data class CommercialVenueDto(
    val id: Long,
    val name: String,
    val lat: Double,
    val lng: Double,
    val distance: Long,
) {
    companion object {
        fun from(venue: NearestVenue): CommercialVenueDto =
            CommercialVenueDto(
                id = venue.id,
                name = venue.name,
                lat = venue.lat,
                lng = venue.lng,
                distance = venue.distance,
            )
    }
}

@Serializable
data class NearestResponse(
    val items: List<CommercialVenueDto>,
)

@Serializable
data class ParamError(
    val param: String,
    val message: String,
)

/** RFC 9457 problem object for HTTP 500. */
@Serializable
data class Problem(
    val type: String = "/problems/internal",
    val title: String = "Internal Server Error",
    val status: Int = 500,
    val detail: String = "An internal error occurred.",
)

/** RFC 9457 problem object for HTTP 400, with per-parameter errors. */
@Serializable
data class ValidationErrorProblem(
    val type: String = "/problems/validation",
    val title: String = "Validation failed",
    val status: Int = 400,
    val detail: String = "One or more query parameters are invalid.",
    val errors: List<ParamError>,
)
