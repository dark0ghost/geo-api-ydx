-- Nearest commercial venues: schema for PostGIS KNN search (see design decision 7).
CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE IF NOT EXISTS commercial_venues (
    id bigint PRIMARY KEY,
    name text NOT NULL,
    lat double precision NOT NULL,
    lng double precision NOT NULL,
    geom geography(Point, 4326)
        GENERATED ALWAYS AS (ST_SetSRID(ST_MakePoint(lng, lat), 4326)::geography) STORED
);

CREATE INDEX IF NOT EXISTS commercial_venues_geom_gist
    ON commercial_venues USING GiST (geom);
