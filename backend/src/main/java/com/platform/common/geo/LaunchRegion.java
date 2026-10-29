package com.platform.common.geo;

import com.platform.common.api.DomainException;
import com.platform.common.config.AppProperties;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.springframework.stereotype.Component;

@Component
public class LaunchRegion {

    /** Approximate bounding box of Galicia (WGS84). */
    public static final double MIN_LON = -9.35;
    public static final double MAX_LON = -6.70;
    public static final double MIN_LAT = 41.78;
    public static final double MAX_LAT = 43.80;

    private final AppProperties appProperties;

    public LaunchRegion(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public void assertPoint(double latitude, double longitude) {
        if (!appProperties.getGeo().isRestrictToLaunchRegion()) {
            return;
        }
        if (!contains(latitude, longitude)) {
            throw DomainException.unprocessable(
                    "AREA_OUTSIDE_LAUNCH",
                    "Hostely launches in Galicia. Place the business inside that region."
            );
        }
    }

    public void assertPolygon(Polygon polygon) {
        if (!appProperties.getGeo().isRestrictToLaunchRegion()) {
            return;
        }
        Point centroid = polygon.getCentroid();
        Envelope envelope = polygon.getEnvelopeInternal();
        if (contains(centroid.getY(), centroid.getX()) && intersectsGalicia(envelope)) {
            return;
        }
        throw DomainException.unprocessable(
                "AREA_OUTSIDE_LAUNCH",
                "Coverage zones must be inside Galicia during launch."
        );
    }

    public boolean contains(double latitude, double longitude) {
        return longitude >= MIN_LON && longitude <= MAX_LON
                && latitude >= MIN_LAT && latitude <= MAX_LAT;
    }

    private boolean intersectsGalicia(Envelope envelope) {
        Envelope galicia = new Envelope(
                new Coordinate(MIN_LON, MIN_LAT),
                new Coordinate(MAX_LON, MAX_LAT)
        );
        return galicia.intersects(envelope);
    }
}
