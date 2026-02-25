import java.util.ArrayList;
import java.util.List;

// The task:
// 1. Read and understand the Hierarchy data structure described in this file.
// 2. Implement filter() method.
// 3. Implement more test cases.
//
// The task should take 30-90 minutes.
//
// When assessing the submission, we will pay attention to:
// - correctness, efficiency, and clarity of the code;
// - the test cases.
//
// Assumptions: hierarchy is in valid DFS order (depths respect the invariants in the javadoc);
// predicate is not null; we only add a node if it passes and every ancestor passes.

/**
 * A {@code Hierarchy} stores an arbitrary <i>forest</i> (an ordered collection of ordered trees)
 * as an array of node IDs in the order of DFS traversal, combined with a parallel array of node depths.
 *
 * <p>Parent-child relationships are identified by the position in the array and the associated depth.
 * Each tree root has depth 0, its children have depth 1 and follow it in the array, their children have depth 2 and follow them, etc.
 *
 * <p>Example:
 * <pre>
 * nodeIds: 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11
 * depths:  0, 1, 2, 3, 1, 0, 1, 0, 1, 1, 2
 * </pre>
 *
 * <p>the forest can be visualized as follows:
 * <pre>
 * 1
 * - 2
 * - - 3
 * - - - 4
 * - 5
 * 6
 * - 7
 * 8
 * - 9
 * - 10
 * - - 11
 * </pre>
 * 1 is a parent of 2 and 5, 2 is a parent of 3, etc. Note that depth is equal to the number of hyphens for each node.
 *
 * <p>Invariants on the depths array:
 * <ul>
 *   <li>Depth of the first element is 0.</li>
 *   <li>If the depth of a node is {@code D}, the depth of the next node in the array can be:
 *     <ul>
 *       <li>{@code D + 1} if the next node is a child of this node;</li>
 *       <li>{@code D} if the next node is a sibling of this node;</li>
 *       <li>{@code d < D} - in this case the next node is not related to this node.</li>
 *     </ul>
 *   </li>
 * </ul>
 */
interface Hierarchy {
    /** The number of nodes in the hierarchy. */
    int size();

    /**
     * Returns the unique ID of the node identified by the hierarchy index. The depth for this node will be {@code depth(index)}.
     * @param index must be non-negative and less than {@link #size()}
     */
    int nodeId(int index);

    /**
     * Returns the depth of the node identified by the hierarchy index. The unique ID for this node will be {@code nodeId(index)}.
     * @param index must be non-negative and less than {@link #size()}
     */
    int depth(int index);

    default String formatString() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(nodeId(i)).append(":").append(depth(i));
        }
        sb.append("]");
        return sb.toString();
    }
}

/**
 * A node is present in the filtered hierarchy iff its node ID passes the predicate and all of its ancestors pass it as well.
 */
class HierarchyFilter {
    /**
     * Returns a hierarchy containing only nodes whose ID satisfies the predicate
     * and whose every ancestor also satisfies it. Traverses in DFS order and
     * keeps a running path of ancestors so we can check the "all ancestors pass"
     * condition without extra structure.
     */
    public static Hierarchy filter(Hierarchy hierarchy, java.util.function.IntPredicate nodeIdPredicate) {
        if (hierarchy.size() == 0) {
            return new ArrayBasedHierarchy(new int[0], new int[0]);
        }
        List<Integer> outIds = new ArrayList<>();
        List<Integer> outDepths = new ArrayList<>();
        // path of node IDs from root to current node's parent (path[i] = node at depth i)
        List<Integer> path = new ArrayList<>();

        for (int i = 0; i < hierarchy.size(); i++) {
            int d = hierarchy.depth(i);
            int id = hierarchy.nodeId(i);
            // Keep path length = d so path[0..d-1] are this node's ancestors
            while (path.size() > d) {
                path.remove(path.size() - 1);
            }
            boolean ancestorsPass = true;
            for (int k = 0; k < d; k++) {
                if (!nodeIdPredicate.test(path.get(k))) {
                    ancestorsPass = false;
                    break;
                }
            }
            if (nodeIdPredicate.test(id) && ancestorsPass) {
                outIds.add(id);
                outDepths.add(d);
            }
            path.add(id);
        }

        int[] ids = outIds.stream().mapToInt(Integer::intValue).toArray();
        int[] depths = outDepths.stream().mapToInt(Integer::intValue).toArray();
        return new ArrayBasedHierarchy(ids, depths);
    }
}

class ArrayBasedHierarchy implements Hierarchy {
    private final int[] nodeIds;
    private final int[] depths;

    public ArrayBasedHierarchy(int[] nodeIds, int[] depths) {
        this.nodeIds = nodeIds;
        this.depths = depths;
    }

    @Override
    public int size() {
        return depths.length;
    }

    @Override
    public int nodeId(int index) {
        return nodeIds[index];
    }

    @Override
    public int depth(int index) {
        return depths[index];
    }
}
