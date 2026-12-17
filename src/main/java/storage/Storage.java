package storage;

import core.City;
import core.District;
import core.FuelStation;
import core.UserReport;

import java.util.List;

public interface Storage {
    List<FuelStation> getAllStations();
    List<City> getCities();
    List<District> getDistricts(City city);
    List<FuelStation> getStationsByDistrict(District district);
    FuelStation getStationById(String id);
    void saveReport(FuelStation station, UserReport report);
    UserReport getLastReport(FuelStation station);
}
