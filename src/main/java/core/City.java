package core;

public record City(String id, String name) {
    @Override
    public String toString() {
        return name;
    }
}
