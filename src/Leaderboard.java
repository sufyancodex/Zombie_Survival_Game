import java.util.ArrayList;
import java.util.List;

public class Leaderboard {
    private ScoreNode root;
    public void addScore(String name, int score) { root = insert(root, name, score); }
    private ScoreNode insert(ScoreNode node, String name, int score) {
        if (node == null) return new ScoreNode(name, score);
        if (score > node.score) node.left = insert(node.left, name, score);
        else node.right = insert(node.right, name, score);
        return node;
    }
    public List<ScoreNode> getTopScores(int limit) {
        List<ScoreNode> list = new ArrayList<>();
        collect(root, list, limit);
        return list;
    }
    private void collect(ScoreNode node, List<ScoreNode> list, int limit) {
        if (node == null || list.size() >= limit) return;
        collect(node.left, list, limit);
        if (list.size() < limit) list.add(node);
        collect(node.right, list, limit);
    }
}