package storage;

import core.*;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class SqliteStorage implements Storage {
    private final String jdbcUrl;

    public SqliteStorage(Path dbPath) {
        Objects.requireNonNull(dbPath, "dbPath must not be null");
        try {
            if (dbPath.getParent() != null) {
                Files.createDirectories(dbPath.getParent());
            }
        }
        catch (IOException e) {
            throw new UncheckedIOException("Не удалось создать папку для БД", e);
        }
        this.jdbcUrl = "jdbc:sqlite:" + dbPath;
        initDatabase();
    }

    private Connection openConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
            st.execute("PRAGMA busy_timeout = 5000;");
        }
        return conn;
    }

    private void initDatabase() {
        try (Connection conn = openConnection(); Statement st = conn.createStatement()) {
            st.execute("PRAGMA journal_mode = WAL;");

            st.execute("""
                CREATE TABLE IF NOT EXISTS stations (
                    id TEXT PRIMARY KEY,
                    city_id TEXT NOT NULL,
                    city_name TEXT NOT NULL,
                    district_name TEXT NOT NULL,
                    street TEXT NOT NULL,
                    building TEXT NOT NULL,
                    brand TEXT NOT NULL
                )
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS station_fuels (
                    station_id TEXT NOT NULL,
                    fuel_type TEXT NOT NULL,
                    PRIMARY KEY (station_id, fuel_type),
                    FOREIGN KEY (station_id) REFERENCES stations(id) ON DELETE CASCADE
                )
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS reports (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    station_id TEXT NOT NULL,
                    created_at TEXT NOT NULL,
                    FOREIGN KEY (station_id) REFERENCES stations(id) ON DELETE CASCADE
                )
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS report_fuels (
                    report_id INTEGER NOT NULL,
                    fuel_type TEXT NOT NULL,
                    is_available INTEGER NOT NULL,
                    PRIMARY KEY (report_id, fuel_type),
                    FOREIGN KEY (report_id) REFERENCES reports(id) ON DELETE CASCADE
                )
                """);
        }
        catch (SQLException e) {
            throw new RuntimeException("Ошибка инициализации БД", e);
        }
    }

    public synchronized void syncStations(List<FuelStation> stations) {
        Objects.requireNonNull(stations);
        if (stations.isEmpty()) {
            return;
        }
        String upsertStationSql = """
                INSERT INTO stations (id, city_id, city_name, district_name, street, building, brand)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    city_id = excluded.city_id,
                    city_name = excluded.city_name,
                    district_name = excluded.district_name,
                    street = excluded.street,
                    building = excluded.building,
                    brand = excluded.brand
                """;
        String deleteFuelsSql = "DELETE FROM station_fuels WHERE station_id = ?";
        String insertFuelSql = "INSERT INTO station_fuels (station_id, fuel_type) VALUES (?, ?)";

        try (Connection conn = openConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psStation = conn.prepareStatement(upsertStationSql);
                 PreparedStatement psDeleteFuels = conn.prepareStatement(deleteFuelsSql);
                 PreparedStatement psInsertFuel = conn.prepareStatement(insertFuelSql)) {

                for (FuelStation st : stations) {
                    Address addr = st.address();
                    District dist = addr.district();
                    City city = dist.city();

                    psStation.setString(1, st.id());
                    psStation.setString(2, city.id());
                    psStation.setString(3, city.name());
                    psStation.setString(4, dist.name());
                    psStation.setString(5, addr.street());
                    psStation.setString(6, addr.building());
                    psStation.setString(7, st.brand());
                    psStation.addBatch();

                    psDeleteFuels.setString(1, st.id());
                    psDeleteFuels.addBatch();

                    for (FuelType fuel : st.fuelTypes()) {
                        psInsertFuel.setString(1, st.id());
                        psInsertFuel.setString(2, fuel.name());
                        psInsertFuel.addBatch();
                    }
                }
                psStation.executeBatch();
                psDeleteFuels.executeBatch();
                psInsertFuel.executeBatch();
                conn.commit();
            }
            catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
        catch (SQLException e) {
            throw new RuntimeException("Ошибка синхронизации заправок", e);
        }
    }

    @Override
    public List<FuelStation> getAllStations() {
        String sql = """
                SELECT s.id, s.city_id, s.city_name, s.district_name, s.street, s.building, s.brand, sf.fuel_type
                FROM stations s
                LEFT JOIN station_fuels sf ON s.id = sf.station_id
                ORDER BY s.city_name, s.district_name, s.brand
                """;

        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return readStations(ps);
        }
        catch (SQLException e) {
            throw new RuntimeException("Ошибка чтения всех заправок", e);
        }
    }

    @Override
    public List<City> getCities() {
        String sql = """
            SELECT DISTINCT city_id, city_name
            FROM stations
            ORDER BY city_name
            """;

        List<City> cities = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String id = rs.getString("city_id");
                String name = rs.getString("city_name");
                cities.add(new City(id, name));
            }
            return cities;
        }
        catch (SQLException e) {
            throw new RuntimeException("Ошибка чтения городов", e);
        }
    }

    @Override
    public List<District> getDistricts(City city) {
        String sql = """
            SELECT DISTINCT district_name
            FROM stations
            WHERE city_id = ?
            ORDER BY district_name
            """;

        List<District> districts = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, city.id()); // подставили значение вместо первого '?'

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    districts.add(new District(city, rs.getString("district_name")));
                }
            }
            return districts;
        }
        catch (SQLException e) {
            throw new RuntimeException("Ошибка чтения районов", e);
        }
    }

    @Override
    public List<FuelStation> getStationsByDistrict(District district) {
        String sql = """
                SELECT s.id, s.city_id, s.city_name, s.district_name, s.street, s.building, s.brand, sf.fuel_type
                FROM stations s
                LEFT JOIN station_fuels sf ON s.id = sf.station_id
                WHERE s.city_id = ? AND s.district_name = ?
                ORDER BY s.brand, s.street
                """;

        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, district.city().id());
            ps.setString(2, district.name());
            return readStations(ps);
        }
        catch (SQLException e) {
            throw new RuntimeException("Ошибка чтения заправок района", e);
        }
    }

    @Override
    public FuelStation getStationById(String id) {
        String sql = """
                SELECT s.id, s.city_id, s.city_name, s.district_name, s.street, s.building, s.brand, sf.fuel_type
                FROM stations s
                LEFT JOIN station_fuels sf ON s.id = sf.station_id
                WHERE s.id = ?
                """;
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);
            List<FuelStation> result = readStations(ps);
            return result.isEmpty() ? null : result.get(0);
        }
        catch (SQLException e) {
            throw new RuntimeException("Ошибка поиска заправки по id: " + id, e);
        }
    }

    @Override
    public synchronized void saveReport(FuelStation station, UserReport report) {
        Objects.requireNonNull(station);
        Objects.requireNonNull(report);

        String insertReportSql = "INSERT INTO reports (station_id, created_at) VALUES (?, ?)";
        String insertFuelSql = "INSERT INTO report_fuels (report_id, fuel_type, is_available) VALUES (?, ?, ?)";

        try (Connection conn = openConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psReport = conn.prepareStatement(insertReportSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psFuel = conn.prepareStatement(insertFuelSql)) {

                psReport.setString(1, station.id());
                psReport.setString(2, report.time().toString());
                psReport.executeUpdate();

                long reportId;
                try (ResultSet keys = psReport.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Не удалось получить id отчёта");
                    }
                    reportId = keys.getLong(1);
                }

                for (var entry : report.data().entrySet()) {
                    psFuel.setLong(1, reportId);
                    psFuel.setString(2, entry.getKey().name());
                    psFuel.setInt(3, Boolean.TRUE.equals(entry.getValue()) ? 1 : 0);
                    psFuel.addBatch();
                }
                psFuel.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка сохранения отчёта", e);
        }
    }

    @Override
    public UserReport getLastReport(FuelStation station) {
        String lastReportSql = """
                SELECT id, created_at
                FROM reports
                WHERE station_id = ?
                ORDER BY id DESC
                LIMIT 1
                """;
        String reportFuelsSql = "SELECT fuel_type, is_available FROM report_fuels WHERE report_id = ?";

        try (Connection conn = openConnection();
             PreparedStatement psReport = conn.prepareStatement(lastReportSql)) {

            psReport.setString(1, station.id());
            long reportId;
            LocalDateTime time;

            try (ResultSet rs = psReport.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                reportId = rs.getLong("id");
                time = LocalDateTime.parse(rs.getString("created_at"));
            }

            Map<FuelType, Boolean> data = new EnumMap<>(FuelType.class);
            try (PreparedStatement psFuels = conn.prepareStatement(reportFuelsSql)) {
                psFuels.setLong(1, reportId);
                try (ResultSet rsFuels = psFuels.executeQuery()) {
                    while (rsFuels.next()) {
                        FuelType fuel = FuelType.valueOf(rsFuels.getString("fuel_type"));
                        boolean available = rsFuels.getInt("is_available") == 1;
                        data.put(fuel, available);
                    }
                }
            }
            return new UserReport(time, data);
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка чтения последнего отчёта", e);
        }
    }

    private List<FuelStation> readStations(PreparedStatement ps) throws SQLException {
        record StationBuilder(Address address, String brand, String id, List<FuelType> fuels) {}

        Map<String, StationBuilder> map = new LinkedHashMap<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString("id");
                StationBuilder builder = map.get(id);
                if (builder == null) {
                    City city = new City(rs.getString("city_id"), rs.getString("city_name"));
                    District district = new District(city, rs.getString("district_name"));
                    Address address = new Address(district, rs.getString("street"), rs.getString("building"));
                    builder = new StationBuilder(address, rs.getString("brand"), id, new ArrayList<>());
                    map.put(id, builder);
                }
                String fuelStr = rs.getString("fuel_type");
                if (fuelStr != null) {
                    builder.fuels().add(FuelType.valueOf(fuelStr));
                }
            }
        }
        List<FuelStation> stations = new ArrayList<>(map.size());
        for (StationBuilder b : map.values()) {
            stations.add(new FuelStation(b.address(), b.fuels(), b.brand(), b.id()));
        }
        return stations;
    }
}
