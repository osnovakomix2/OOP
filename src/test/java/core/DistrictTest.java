package core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DistrictTest {

    @Test
    void toString_shouldReturnRussianName() {
        assertEquals("Академический", new District(new City("0", "Екатеринбург"), "Академический").toString());
        assertEquals("Октябрьский", new District(new City("0", "Екатеринбург"), "Октябрьский").toString());
        assertEquals("Кировский", new District(new City("0", "Екатеринбург"), "Кировский").toString());
    }
}