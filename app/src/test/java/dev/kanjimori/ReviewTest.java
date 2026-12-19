package dev.kanjimori;
import org.junit.Test;
import static org.junit.Assert.*;
public class ReviewTest {
    @Test public void dataAndChoices() throws Exception { QuizDataChecks.validate(); }
    @Test public void legacySession() {
        Entry entry = new Entry(java.util.Collections.nCopies(19, "休"));
        Catalog catalog = new Catalog(java.util.Collections.singletonList(entry));
        java.util.Map<String, Object> old = new java.util.HashMap<>();
        old.put("queue", "休0,休4");
        old.put("answers", "木");
        old.put("tiles", "03");
        old.put("seed", 987);
        old.put("miss休0", true);
        old.put("due休0", 42L);
        old.put("day42", 1);
        old.put("round0", 3);
        Progress p = dev.kanjimori.data.StorageKt.importLegacy(old, catalog);
        assertEquals(java.util.Arrays.asList("休0", "休4"), p.getSession().getIds());
        assertEquals("木", p.getSession().getAnswers().get(0));
        assertEquals("03", p.getSession().getTiles());
        assertEquals(987, p.getSession().getSeed());
        assertTrue(p.getReviews().get("休0").getMissed());
        assertEquals(42L, p.getReviews().get("休0").getDue());
        assertEquals(1, p.getDaily().get(42L).getTotal());
        assertEquals(3, p.getRounds().get(0).intValue());
    }
}

class QuizDataChecks extends org.junit.Assert {
    static void validate() throws Exception {
        java.util.List<Entry> entries = new java.util.ArrayList<>();
        for (String row : java.nio.file.Files.readAllLines(
                java.nio.file.Paths.get("src/main/res/raw/lessons.txt"))) {
            Entry e = new Entry(java.util.Arrays.asList(row.split("[|]")));
            org.junit.Assert.assertEquals(entries.size() < 89 ? 3 : 1,e.getVariantCount());
            assertFalse(e.getRadical().isEmpty());
            assertFalse(e.getHint().isEmpty());
            if(e.getExpanded()) assertTrue(e.word(0,false).getText().contains(e.getGlyph()));
            entries.add(e);
        }
        org.junit.Assert.assertEquals(2136,entries.size());
        Catalog catalog = new Catalog(entries);
        assertEquals(359, catalog.getGroups().size());
        int sum = 0;
        StudyState state = new StudyState(catalog, new Progress(), 0);
        for (int i=0;i<catalog.getGroups().size();i++) {
            java.util.List<Entry> group = catalog.getGroups().get(i);
            assertTrue(group.size() >= 3 && group.size() <= 6);
            sum += group.size();
            for (Entry e: group) assertEquals(group.get(0).getLevel(), e.getLevel());
            assertEquals(group.size()+3, QuizKt.newCourse(state,i,kotlin.random.Random.Default).size());
        }
        assertEquals(2136, sum);
        for (int i=1;i<=5;i++) {
            String level = "N" + i;
            java.util.List<Item> mock = state.levelTest(level,false,kotlin.random.Random.Default);
            assertEquals(20,mock.size());
            for (Item q: mock) assertEquals(level,q.getE().getLevel());
            assertTrue(state.levelTest(level,true,kotlin.random.Random.Default).isEmpty());
        }
        for (char glyph : "日一国人年大十二本中長出三時行見月分後前生五間上東四今金九入学高円子外八六下来気小七山話女北午百書先名川千水半男西電校語土木聞食車何南万毎白天母火右読友左休父雨".toCharArray()) {
            assertTrue(catalog.getBank().containsKey(glyph + "0"));
        }
        for (Entry e: entries) for (Kind kind: e.getKinds()) {
          for(int v = 0; v < ((kind == Kind.Meaning || kind == Kind.Glyph) ? 1 : e.getVariantCount()); v++) {
            Item q = new Item(e,kind,v);
            assertEquals(q, catalog.resolve(q.getToken()));
            if (kind == Kind.Sentence && v > 0) {
                int offset = v == 1 ? 19 : 22;
                assertEquals(e.getF().get(offset), q.getAnswer());
                assertEquals(e.getF().get(offset + 1), q.getSound());
            }
            assertFalse(q.getPrompt().isEmpty());
            assertFalse(q.getAnswer().isEmpty());
            for(int seed=0;seed<(e.getExpanded() ? 2 : 12);seed++) {
                java.util.List<String> choices = new java.util.ArrayList<>(q.choices(entries,seed));
                if (kind == Kind.Recall) {
                    assertTrue(choices.isEmpty());
                    assertTrue(q.getAnswer().matches("[ぁ-ゖー]+"));
                } else if(kind==Kind.Tiles) {
                    org.junit.Assert.assertEquals(8,choices.size());
                    for (char c:q.getAnswer().toCharArray())
                        org.junit.Assert.assertTrue(choices.remove(String.valueOf(c)));
                } else {
                    org.junit.Assert.assertEquals(4,new java.util.HashSet<>(choices).size());
                    org.junit.Assert.assertEquals(1,java.util.Collections.frequency(choices,q.getAnswer()));
                }
            }
        }
        }
    }
}
