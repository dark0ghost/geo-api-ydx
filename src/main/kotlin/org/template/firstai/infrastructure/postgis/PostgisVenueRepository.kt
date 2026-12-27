package org.template.firstai.infrastructure.postgis

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.template.firstai.commercial.CommercialVenue
import org.template.firstai.commercial.VenueRepository
import org.template.firstai.commercial.VenueWithDistance
import javax.sql.DataSource

/**
 * PostGIS repository: GiST KNN (`<->`) preselects candidates, `ST_Distance`
 * on geography yields the exact WGS84 geodesic distance in meters.
 */
class PostgisVenueRepository(
    private val dataSource: DataSource,
) : VenueRepository {
    override suspend fun nearest(
        lat: Double,
        lng: Double,
        limit: Int,
    ): List<VenueWithDistance> =
        withContext(Dispatchers.IO) {
            dataSource.connection.use { connection ->
                connection.prepareStatement(NEAREST_SQL).use { statement ->
                    statement.setDouble(1, lng)
                    statement.setDouble(2, lat)
                    statement.setInt(3, CANDIDATE_LIMIT)
                    statement.setDouble(4, lng)
                    statement.setDouble(5, lat)
                    statement.setInt(6, limit)
                    val venues = mutableListOf<VenueWithDistance>()
                    statement.executeQuery().use { rs ->
                        while (rs.next()) {
                            venues +=
                                VenueWithDistance(
                                    venue =
                                        CommercialVenue(
                                            id = rs.getLong("id"),
                                            name = rs.getString("name"),
                                            lat = rs.getDouble("lat"),
                                            lng = rs.getDouble("lng"),
                                        ),
                                    exactDistanceMeters = rs.getDouble("distance"),
                                )
                        }
                    }
                    venues
                }
            }
        }

    private companion object {
        const val CANDIDATE_LIMIT = 1000

        /**
         * GiST KNN index is usable only for `ORDER BY geom <-> point` without a
         * secondary sort key. Preselect a window by index, then sort exact
         * WGS84 distances (and id) in the outer query.
         */
        const val NEAREST_SQL =
            """
            WITH candidates AS (
                SELECT id, name, lat, lng, geom
                FROM commercial_venues
                ORDER BY geom <-> ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography
                LIMIT ?
            )
            SELECT id, name, lat, lng,
                   ST_Distance(geom, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography) AS distance
            FROM candidates
            ORDER BY distance, id
            LIMIT ?
            """
    }
}
