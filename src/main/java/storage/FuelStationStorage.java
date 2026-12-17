package storage;

import core.City;
import core.District;
import core.FuelStation;
import core.UserReport;

import java.util.*;

public final class  FuelStationStorage implements Storage{
    private final List<FuelStation> stations;
    private final Map<String, FuelStation> stationsById;
    private final Map<String, ArrayDeque<UserReport>> reportsByStationId;

    public FuelStationStorage(List<FuelStation> cityStations) {
        stations = List.copyOf(cityStations);
        stationsById = new HashMap<>();
        reportsByStationId = new HashMap<>();
        for(var st : stations) {
            if(stationsById.containsKey(st.id())) {
                throw new RuntimeException("Duplicates have been detected in the data");
            }
            reportsByStationId.put(st.id(), new ArrayDeque<>());
            stationsById.put(st.id(), st);
        }
    }

    @Override
    public List<FuelStation> getAllStations() {
        return stations;
    }

    @Override
    public List<City> getCities() {
        return stations.stream()
                .map(st -> st.address().district().city())
                .distinct()
                .sorted(Comparator.comparing(City::name))
                .toList();
    }

    @Override
    public List<District> getDistricts(City city) {
        return stations.stream()
                .map(st -> st.address().district())
                .filter(d -> d.city().equals(city))
                .distinct()
                .sorted(Comparator.comparing(District::name))
                .toList();
    }

    @Override
    public List<FuelStation> getStationsByDistrict(District district) {
        return stations.stream()
                .filter(x -> x.address().district().equals(district))
                .toList();
    }

    @Override
    public FuelStation getStationById(String id) {
        return stationsById.get(id);
    }

    @Override
    public void saveReport(FuelStation station, UserReport report) {
        var reports = reportsByStationId.get(station.id());
        if (reports != null) {
            reports.add(report);
        }
    }

    @Override
    public UserReport getLastReport(FuelStation station) {
        if(!reportsByStationId.containsKey(station.id())) {
            return null;
        }
        var reports = reportsByStationId.get(station.id());
        if(reports.isEmpty()) {
            return null;
        }
        return reports.getLast();
    }
}
