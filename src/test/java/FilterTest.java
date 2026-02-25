import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilterTest {
    private static final int[] SAMPLE_IDS = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
    private static final int[] SAMPLE_DEPTHS = {0, 1, 2, 3, 1, 0, 1, 0, 1, 1, 2};

    @Test
    void testFilter() {
        Hierarchy unfiltered = new ArrayBasedHierarchy(SAMPLE_IDS, SAMPLE_DEPTHS);
        Hierarchy filteredActual = HierarchyFilter.filter(unfiltered, nodeId -> nodeId % 3 != 0);
        Hierarchy filteredExpected = new ArrayBasedHierarchy(
            new int[]{1, 2, 5, 8, 10, 11},
            new int[]{0, 1, 1, 0, 1, 2}
        );
        assertEquals(filteredExpected.formatString(), filteredActual.formatString());
    }

    @Test
    void emptyHierarchy_returnsEmpty() {
        Hierarchy empty = new ArrayBasedHierarchy(new int[0], new int[0]);
        Hierarchy result = HierarchyFilter.filter(empty, id -> true);
        assertEquals(0, result.size());
    }

    @Test
    void singleNode_passes_predicateIncluded() {
        Hierarchy one = new ArrayBasedHierarchy(new int[]{7}, new int[]{0});
        Hierarchy out = HierarchyFilter.filter(one, id -> id == 7);
        assertEquals("[7:0]", out.formatString());
    }

    @Test
    void singleNode_fails_predicateExcluded() {
        Hierarchy one = new ArrayBasedHierarchy(new int[]{7}, new int[]{0});
        Hierarchy out = HierarchyFilter.filter(one, id -> id != 7);
        assertEquals(0, out.size());
    }

    @Test
    void whenRootFails_entireTreeDropped() {
        Hierarchy unfiltered = new ArrayBasedHierarchy(SAMPLE_IDS, SAMPLE_DEPTHS);
        // only keep ids > 10 → roots 1, 6, 8 fail, so nothing survives
        Hierarchy out = HierarchyFilter.filter(unfiltered, id -> id > 10);
        assertEquals(0, out.size());
    }

    @Test
    void whenMiddleNodeFails_itsSubtreeDroppedButSiblingsRemain() {
        Hierarchy unfiltered = new ArrayBasedHierarchy(SAMPLE_IDS, SAMPLE_DEPTHS);
        // drop node 2 (and thus 3, 4); keep 1, 5 and rest
        Hierarchy out = HierarchyFilter.filter(unfiltered, id -> id != 2);
        assertEquals("[1:0, 5:1, 6:0, 7:1, 8:0, 9:1, 10:1, 11:2]", out.formatString());
    }

    @Test
    void allowAll_keepsSameStructure() {
        Hierarchy unfiltered = new ArrayBasedHierarchy(SAMPLE_IDS, SAMPLE_DEPTHS);
        Hierarchy out = HierarchyFilter.filter(unfiltered, id -> true);
        assertEquals(unfiltered.formatString(), out.formatString());
    }

    @Test
    void allowNone_returnsEmpty() {
        Hierarchy unfiltered = new ArrayBasedHierarchy(SAMPLE_IDS, SAMPLE_DEPTHS);
        Hierarchy out = HierarchyFilter.filter(unfiltered, id -> false);
        assertEquals(0, out.size());
    }

    @Test
    void twoTrees_oneRootExcluded_otherIntact() {
        int[] ids = {1, 2, 3, 10, 11, 12};
        int[] depths = {0, 1, 2, 0, 1, 2};
        Hierarchy h = new ArrayBasedHierarchy(ids, depths);
        Hierarchy out = HierarchyFilter.filter(h, id -> id < 10);
        assertEquals("[1:0, 2:1, 3:2]", out.formatString());
    }

    @Test
    void depthsPreservedInOutput() {
        Hierarchy unfiltered = new ArrayBasedHierarchy(SAMPLE_IDS, SAMPLE_DEPTHS);
        Hierarchy filtered = HierarchyFilter.filter(unfiltered, nodeId -> nodeId % 3 != 0);
        for (int i = 0; i < filtered.size(); i++) {
            assertTrue(filtered.depth(i) >= 0 && filtered.depth(i) <= 3);
            assertTrue(filtered.nodeId(i) >= 1 && filtered.nodeId(i) <= 11);
        }
    }
}
