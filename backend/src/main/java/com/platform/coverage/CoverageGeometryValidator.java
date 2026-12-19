package com.platform.coverage;

import com.platform.common.api.DomainException;
import com.platform.common.geo.GeoFactory;
import com.platform.common.geo.LaunchRegion;
import com.platform.coverage.dto.GeoPolygonRequest;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.LinearRing;
import org.locationtech.jts.geom.Polygon;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class CoverageGeometryValidator {

    public static final double MIN_KM2 = 0.5;
    public static final double WARN_KM2 = 5_000;
    public static final double MAX_KM2 = 35_000;

    private final LaunchRegion launchRegion;

    public CoverageGeometryValidator(LaunchRegion launchRegion) {
        this.launchRegion = launchRegion;
    }

    public Polygon toPolygon(GeoPolygonRequest request) {
        if (request.type() == null || !"Polygon".equalsIgnoreCase(request.type())) {
            throw DomainException.unprocessable("INVALID_GEOMETRY", "GeoJSON type must be Polygon");
        }
        if (request.coordinates() == null || request.coordinates().isEmpty()) {
            throw DomainException.unprocessable("INVALID_GEOMETRY", "Polygon coordinates are required");
        }
        List<List<Double>> ring = request.coordinates().getFirst();
        if (ring == null || ring.size() < 4) {
            throw DomainException.unprocessable("INVALID_GEOMETRY", "A polygon ring needs at least 4 positions");
        }
        Coordinate[] coords = new Coordinate[ring.size()];
        for (int i = 0; i < ring.size(); i++) {
            List<Double> position = ring.get(i);
            if (position == null || position.size() < 2) {
                throw DomainException.unprocessable("INVALID_GEOMETRY", "Each position needs longitude and latitude");
            }
            coords[i] = new Coordinate(position.get(0), position.get(1));
        }
        if (!coords[0].equals2D(coords[coords.length - 1])) {
            Coordinate[] closed = new Coordinate[coords.length + 1];
            System.arraycopy(coords, 0, closed, 0, coords.length);
            closed[closed.length - 1] = new Coordinate(coords[0]);
            coords = closed;
        }
        LinearRing shell = GeoFactory.factory().createLinearRing(coords);
        Polygon polygon = GeoFactory.factory().createPolygon(shell);
        polygon.setSRID(GeoFactory.SRID);
        if (!polygon.isValid() || !polygon.isSimple() || polygon.isEmpty()) {
            throw DomainException.unprocessable("INVALID_GEOMETRY", "Polygon is not a valid simple geometry");
        }
        return polygon;
    }

    public void assertLaunchRegion(Polygon polygon) {
        launchRegion.assertPolygon(polygon);
    }

    public String toWkt(Polygon polygon) {
        return polygon.toText();
    }

    public void assertArea(double areaKm2) {
        if (areaKm2 < MIN_KM2) {
            throw DomainException.unprocessable(
                    "AREA_TOO_SMALL",
                    "Coverage area must be at least " + MIN_KM2 + " km²"
            );
        }
        if (areaKm2 > MAX_KM2) {
            throw DomainException.unprocessable(
                    "AREA_TOO_LARGE",
                    String.format(Locale.ROOT, "Coverage area cannot exceed %.0f km²", MAX_KM2)
            );
        }
    }
}
