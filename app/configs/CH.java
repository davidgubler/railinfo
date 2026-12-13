package configs;

import com.google.inject.Inject;
import com.mongodb.client.MongoDatabase;
import dev.morphia.Datastore;
import entities.Route;
import entities.Trip;
import models.*;
import services.MongoDb;

import java.time.ZoneId;
import java.util.List;

public class CH extends GtfsConfig {
    @Inject
    private StopsModel stopsModel;

    @Inject
    private StopTimesModel stopTimesModel;

    @Inject
    private RoutesModel routesModel;

    @Inject
    private ServiceCalendarsModel serviceCalendarsModel;

    @Inject
    private ServiceCalendarExceptionsModel serviceCalendarExceptionsModel;

    @Inject
    private TripsModel tripsModel;

    @Inject
    private EdgesModel edgesModel;

    @Override
    public ZoneId getZoneId() {
        return ZoneId.of("Europe/Zurich");
    }

    @Override
    public String getCode() {
        return "ch";
    }

    @Override
    public GtfsConfig withDatabase(MongoDb mongoDb, GtfsConfigModel gtfsConfigModel) {
        List<String> databases = mongoDb.getTimetableDatabases(getCode());
        if (databases.isEmpty()) {
            return this;
        }
        return withDatabase(mongoDb, databases.get(0), gtfsConfigModel);
    }

    @Override
    public GtfsConfig withDatabase(MongoDb mongoDb, String dbName, GtfsConfigModel gtfsConfigModel) {
        MongoDatabase db = mongoDb.get(dbName);
        Datastore ds = mongoDb.getDs(dbName);
        return new CH(db, ds);
    }

    @Override
    public String getDownloadUrl() {
        return "https://data.opentransportdata.swiss/dataset/timetable-2027-gtfs2020/permalink";
    }

    @Override
    public List<? extends Route> getRailRoutes() {
        return routesModel.getByType(this, 100, 199);
    }

    @Override
    public List<? extends Trip> getRailTripsByRoute(Route route) {
        return tripsModel.getByRoute(route).toList(); // no further filtering necessary as rail routes never contain bus trips
    }

    @Override
    public String extractBaseId(String stopId) {
        String[] split = stopId.split(":");
        // Locations in Switzerland use the format "...:sloid:$BASEID:..."
        for (int i = 0; i < split.length - 1; i++) {
            if ("sloid".equals(split[i])) {
                if (split[i+1].endsWith("_gen")) {
                    return split[i+1].substring(0, split[i+1].length() - 4);
                }
                return split[i+1];
            }
        }
        // Locations outside Switzerland use older formats
        return split[0].replaceAll("[^0-9]", "");
    }

    @Override
    public String extractTrainNr(Trip trip) {
        return trip.getTripShortName();
    }

    @Override
    public String extractProduct(Trip trip) {
        return trip.getRoute().getDesc();
    }

    @Override
    public String extractLineName(Trip trip) {
        return trip.getRoute().getShortName();
    }

    @Override
    public int subtractStopTime(int edgeSeconds) {
        // we assume that a stop takes 1 min, thus we subtract this
        edgeSeconds -= 60;
        if (edgeSeconds < 30) {
            // the minimum assumed travel time between stops is 30s
            edgeSeconds = 30;
        }
        return edgeSeconds;
    }

    public CH() {
    }

    public CH(MongoDatabase db, Datastore ds) {
        this.db = db;
        this.ds = ds;
    }

    @Override
    public StopsModel getStopsModel() {
        return stopsModel;
    }

    @Override
    public StopTimesModel getStopTimesModel() {
        return stopTimesModel;
    }

    @Override
    public RoutesModel getRoutesModel() {
        return routesModel;
    }

    @Override
    public ServiceCalendarsModel getServiceCalendarsModel() {
        return serviceCalendarsModel;
    }

    @Override
    public ServiceCalendarExceptionsModel getServiceCalendarExceptionsModel() {
        return serviceCalendarExceptionsModel;
    }

    @Override
    public TripsModel getTripsModel() {
        return tripsModel;
    }

    @Override
    public EdgesModel getEdgesModel() {
        return edgesModel;
    }
}
