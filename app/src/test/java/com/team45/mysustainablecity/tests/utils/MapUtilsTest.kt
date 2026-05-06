package com.team45.mysustainablecity.tests.utils

import com.google.android.gms.maps.model.LatLng
import com.team45.mysustainablecity.utils.MapLocation
import com.team45.mysustainablecity.utils.Tag
import com.team45.mysustainablecity.utils.clusterLocations
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertTrue
import org.junit.Test

/**
 * Unit tests for Map utility functions.
 *
 * This test suite validates the core geographical business logic, ensuring:
 * 1. The Haversine clustering algorithm correctly groups proximal locations and calculates precise centroids.
 * 2. Tag prioritization and active filter color mapping behave deterministically.
 */
class MapUtilsTest {

    private companion object {
        // Required for floating-point coordinate assertions
        const val DELTA_TOLERANCE = 0.0001
    }

    // ---------------------------------------------------------------------------
    // MapLocation & Tag Logic
    // ---------------------------------------------------------------------------

    /**
     * Verifies that a [MapLocation] correctly identifies its primary tag based
     * on the order of the tags list.
     */
    @Test
    fun `MapLocation identifies correct primary tag based on list order`() {
        // Arrange
        val location = MapLocation(
            name = "Test Park",
            position = LatLng(0.0, 0.0),
            description = "A green space",
            tags = listOf(Tag.GREEN_SPACE, Tag.BIKE_RACK)
        )

        // Act & Assert
        assertEquals(Tag.GREEN_SPACE, location.primaryTag)
    }

    /**
     * Verifies that `colorForFilter` returns the primary tag's color when no
     * filters are actively applied.
     */
    @Test
    fun `colorForFilter returns default primary tag color when no filters are active`() {
        // Arrange
        val location = MapLocation(
            name = "Test Location",
            position = LatLng(0.0, 0.0),
            description = "General issue description",
            tags = listOf(Tag.ISSUE)
        )

        // Act
        val resultColor = location.colorForFilter(activeFilters = emptySet())

        // Assert
        assertEquals(Tag.ISSUE.color, resultColor)
    }

    /**
     * Verifies that `colorForFilter` correctly prioritizes and returns the color
     * of a matching secondary tag when a specific filter is active.
     */
    @Test
    fun `colorForFilter returns matching tag color when filter matches a secondary tag`() {
        // Arrange
        val location = MapLocation(
            name = "Multi-purpose Hub",
            position = LatLng(0.0, 0.0),
            description = "A park with charging infrastructure",
            tags = listOf(Tag.GREEN_SPACE, Tag.ELECTRIC_CHARGER)
        )
        val activeFilters = setOf(Tag.ELECTRIC_CHARGER)

        // Act
        val resultColor = location.colorForFilter(activeFilters)

        // Assert
        assertEquals(Tag.ELECTRIC_CHARGER.color, resultColor)
    }

    // ---------------------------------------------------------------------------
    // Haversine Clustering Algorithm
    // ---------------------------------------------------------------------------

    /**
     * Verifies that the clustering algorithm returns an empty list when no
     * locations are provided.
     */
    @Test
    fun `clusterLocations returns empty list when given empty input`() {
        // Act
        val result = clusterLocations(emptyList())

        // Assert
        assertTrue(result.isEmpty())
    }

    /**
     * Verifies that a single, isolated location is correctly returned as its
     * own individual cluster.
     */
    @Test
    fun `clusterLocations wraps a solitary location in a single cluster`() {
        // Arrange
        val singleLocation = MapLocation(
            id = "1",
            name = "Isolated Marker",
            position = LatLng(54.9783, -1.6178),
            tags = emptyList(),
            description = ""
        )

        // Act
        val clusters = clusterLocations(listOf(singleLocation))

        // Assert
        assertEquals(1, clusters.size)
        assertTrue(clusters.first().isSingle)
        assertEquals(singleLocation, clusters.first().single)
    }

    /**
     * Verifies that multiple locations within the geographical proximity
     * threshold are correctly grouped into a single cluster.
     */
    @Test
    fun `clusterLocations groups locations falling within the proximity threshold`() {
        // Arrange: Two locations approximately 11 meters apart
        val newcastleUniversity = MapLocation(
            id = "1",
            name = "Newcastle Uni",
            position = LatLng(54.9783, -1.6178),
            tags = emptyList(),
            description = ""
        )
        val nearbyCafe = MapLocation(
            id = "2",
            name = "Nearby Cafe",
            position = LatLng(54.9784, -1.6178),
            tags = emptyList(),
            description = ""
        )

        // Act: Assumes default threshold of 300m
        val clusters = clusterLocations(listOf(newcastleUniversity, nearbyCafe))

        // Assert
        assertEquals(1, clusters.size)
        assertEquals(2, clusters.first().locations.size)
    }

    /**
     * Verifies that locations exceeding the geographical proximity threshold
     * are correctly separated into distinct clusters.
     */
    @Test
    fun `clusterLocations separates locations exceeding the proximity threshold`() {
        // Arrange: Geographically distant locations
        val newcastle = MapLocation(
            id = "1",
            name = "Newcastle",
            position = LatLng(54.9783, -1.6178),
            tags = emptyList(),
            description = ""
        )
        val london = MapLocation(
            id = "2",
            name = "London",
            position = LatLng(51.5074, -0.1278),
            tags = emptyList(),
            description = ""
        )

        // Act
        val clusters = clusterLocations(listOf(newcastle, london))

        // Assert
        assertEquals(2, clusters.size)
    }

    /**
     * Verifies that the clustering algorithm accurately calculates the geographical
     * center (centroid) for a group of clustered locations.
     */
    @Test
    fun `clusterLocations accurately calculates the geographical centroid of a group`() {
        // Arrange: Two points on identical longitude, offset in latitude
        val pointA = MapLocation("1", "Point A", LatLng(10.0, 5.0), emptyList(), "")
        val pointB = MapLocation("2", "Point B", LatLng(10.2, 5.0), emptyList(), "")

        // Act: Apply an arbitrarily large threshold to force a merge
        val clusters = clusterLocations(
            locations = listOf(pointA, pointB),
            thresholdMeters = 50_000.0
        )

        // Assert
        assertEquals(1, clusters.size)

        val centroid = clusters.first().centroid
        assertEquals(10.1, centroid.latitude, DELTA_TOLERANCE)
        assertEquals(5.0, centroid.longitude, DELTA_TOLERANCE)
    }
}