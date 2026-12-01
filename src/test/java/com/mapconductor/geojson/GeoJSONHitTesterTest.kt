package com.mapconductor.geojson

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoJSONHitTesterTest {
    private val tester = GeoJSONHitTester()

    private fun square(
        x0: Double,
        y0: Double,
        x1: Double,
        y1: Double,
    ) = WorldRing(doubleArrayOf(x0, y0, x1, y0, x1, y1, x0, y1, x0, y0))

    private val withHole =
        WorldGeometry.Polygon(rings = listOf(square(0.2, 0.2, 0.8, 0.8), square(0.4, 0.4, 0.6, 0.6)))
    private val tolSq = 0.01 * 0.01

    @Test
    fun unfilledPolygonsWithToleranceOnlyHitTheirOutline() {
        assertNull(tester.hitTestGeometry(0.3, 0.3, withHole, tolSq))
        val edge = tester.hitTestGeometry(0.5, 0.205, withHole, tolSq)
        assertNotNull(edge)
        assertEquals(0.2, edge!!.wy, 1e-9)
    }

    @Test
    fun filledPolygonsWithToleranceHitInsideAndNearTheOutlineButNotInHoles() {
        assertEquals(0.0, tester.hitTestGeometry(0.3, 0.3, withHole, tolSq, filled = true)!!.distanceSq, 0.0)
        assertEquals(0.2, tester.hitTestGeometry(0.5, 0.195, withHole, tolSq, filled = true)!!.wy, 1e-9)
        assertNull(tester.hitTestGeometry(0.5, 0.5, withHole, tolSq, filled = true))
        val multi = WorldGeometry.Collection(parts = listOf(withHole))
        assertEquals(0.0, tester.hitTestGeometry(0.3, 0.3, multi, tolSq, filled = true)!!.distanceSq, 0.0)
    }

    @Test
    fun withoutToleranceAnyPolygonIsHitInside() {
        assertNotNull(tester.hitTestGeometry(0.3, 0.3, withHole))
        assertNull(tester.hitTestGeometry(0.5, 0.5, withHole))
    }

    @Test
    fun worldGeometryConvertsBackInItsOriginalType() {
        fun roundTrip(geometry: GeoJSONGeometry) =
            GeoJSONWorld.fromWorldGeometry(GeoJSONWorld.toWorldGeometry(geometry), geometry::class)

        val point = roundTrip(GeoJSONGeometry.Point(139.7, 35.6)) as GeoJSONGeometry.Point
        assertEquals(139.7, point.longitude, 1e-9)
        assertEquals(35.6, point.latitude, 1e-9)

        val line = listOf(LonLat(0.0, 0.0), LonLat(10.0, 0.0))
        assertTrue(roundTrip(GeoJSONGeometry.LineString(line)) is GeoJSONGeometry.LineString)
        assertTrue(roundTrip(GeoJSONGeometry.MultiLineString(listOf(line))) is GeoJSONGeometry.MultiLineString)

        val ring =
            listOf(LonLat(60.0, -5.0), LonLat(70.0, -5.0), LonLat(70.0, 5.0), LonLat(60.0, 5.0), LonLat(60.0, -5.0))
        val multi = roundTrip(GeoJSONGeometry.MultiPolygon(listOf(listOf(ring)))) as GeoJSONGeometry.MultiPolygon
        assertEquals(70.0, multi.polygons[0][0][2].longitude, 1e-9)
        assertEquals(5.0, multi.polygons[0][0][2].latitude, 1e-9)

        val collection = GeoJSONGeometry.GeometryCollection(listOf(GeoJSONGeometry.Polygon(listOf(ring))))
        assertTrue(roundTrip(collection) is GeoJSONGeometry.GeometryCollection)
    }
}
