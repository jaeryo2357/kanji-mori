package dev.kanjimori;
import org.junit.Test;
import static org.junit.Assert.*;
public class ReviewTest {
    @Test public void dataAndChoices() throws Exception { QuizDataChecks.validate(); }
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

class QuizDataChecks {
    static void validate() throws Exception {
        java.util.List<Entry> entries = new java.util.ArrayList<>();
        for (String row : java.nio.file.Files.readAllLines(
                java.nio.file.Paths.get("src/main/res/raw/lessons.txt"))) {
            Entry e = new Entry(java.util.Arrays.asList(row.split("[|]")));
            org.junit.Assert.assertEquals(19,e.getF().size());
            entries.add(e);
        }
        org.junit.Assert.assertEquals(31,entries.size());
        for (Entry e: entries) for (Kind kind: Kind.values()) {
            Item q = new Item(e,kind);
            for(int seed=0;seed<12;seed++) {
                java.util.List<String> choices = new java.util.ArrayList<>(q.choices(entries,seed));
                if(kind==Kind.Tiles) {
                    org.junit.Assert.assertEquals(8,choices.size());
                    for (char c:q.getAnswer().toCharArray())
                        org.junit.Assert.assertTrue(choices.remove(String.valueOf(c)));
                } else {
                    org.junit.Assert.assertEquals(4,new java.util.HashSet<>(choices).size());
                    org.junit.Assert.assertEquals(1,java.util.Collections.frequency(choices,q.getAnswer()));
                }
            }
        }
        for(int i=0;i<30;i+=5) {
            java.util.List<Entry> group=entries.subList(i,i==25?31:i+5);
            for(int round=0;round<10;round++) {
                java.util.List<Item> quiz=StudyKt.course(group,round);
                org.junit.Assert.assertEquals(group.size()+3,quiz.size());
                org.junit.Assert.assertEquals(quiz.size(),new java.util.HashSet<>(quiz).size());
            }
        }
    }
}
