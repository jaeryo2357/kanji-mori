package dev.kanjimori;
import org.junit.Test;
import static org.junit.Assert.*;
public class ReviewTest {
    @Test public void intervals() {
        Review r = new Review(0, 0);
        for (int gap : new int[]{1,3,7,14,30,60,60}) {
            long day = r.due;
            r = r.grade(day, true);
            assertFalse(r.ready(day + gap - 1));
            assertTrue(r.ready(day + gap));
        }
        assertTrue(r.grade(r.due, false).ready(r.due));
    }
}
