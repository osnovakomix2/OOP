package core;

public record District(City city, String name) {
    @Override
    public String toString() {
        return name;
    }
}