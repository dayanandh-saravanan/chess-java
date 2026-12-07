/** how hard the bot tries.
 *
 * Search depth on its own is a poor difficulty dial. A bot that looks only one move
 * ahead still never misses a piece it can take for free, so it does not feel like a
 * beginner -- it feels like a strange, consistent machine that is simply worse at
 * chess. What separates a weak human from a strong one is mostly how often they blunder,
 * not how good their best move is, and a human beats a weaker opponent by punishing
 * mistakes rather than by slowly out-positioning them.
 *
 * So three dials, not one. Depth and the time budget set how good the best move can be;
 * the blunder chance sets how often the bot throws one away, which is where the human's
 * sense of progress comes from; and the tie window lets it pick among moves that are
 * nearly as good, so it does not play the same game every time.
 *
 * @author Dayanandh Saravanan
 */
public enum Difficulty {

    BEGINNER("Beginner", 1, 35, 200, 120,  500, 1500),
    CASUAL  ("Casual",   2, 20, 300,  70,  800, 2500),
    CLUB    ("Club",     3,  8, 600,  40, 1000, 3000),
    STRONG  ("Strong",   4,  2, 900,  20, 1500, 4000),
    MAXIMUM ("Maximum",  8,  0, 1000,  0, 2000, 5000);

    /** what this level is called on screen */
    private final String label;
    /** how many moves ahead to look at the very most */
    private final int depth;
    /** how often, out of a hundred moves, a random legal move is played instead */
    private final int blunderPercent;
    /** how long the search may think, in milliseconds */
    private final int budgetMillis;
    /** how far below the best score a move may be and still get picked, in centipawns */
    private final int tieWindow;
    /** the shortest the bot will appear to think about a move, in milliseconds */
    private final int minPauseMillis;
    /** the longest the bot will appear to think about a move, in milliseconds */
    private final int maxPauseMillis;

    /** describes one level of difficulty
     * @param label             what it is called
     * @param depth             how deep to search at most
     * @param blunderPercent    how often to throw a move away on purpose
     * @param budgetMillis      how long the search may take
     * @param tieWindow         how much worse than best still counts as good enough
     * @param minPauseMillis    the shortest it will appear to think
     * @param maxPauseMillis    the longest it will appear to think
     */
    private Difficulty(String label, int depth, int blunderPercent, int budgetMillis, int tieWindow,
                       int minPauseMillis, int maxPauseMillis){
        this.label = label;
        this.depth = depth;
        this.blunderPercent = blunderPercent;
        this.budgetMillis = budgetMillis;
        this.tieWindow = tieWindow;
        this.minPauseMillis = minPauseMillis;
        this.maxPauseMillis = maxPauseMillis;
    }

    /** returns what this level is called */
    public String getLabel(){
        return label;
    }

    /** returns how deep the search may go */
    public int getDepth(){
        return depth;
    }

    /** returns how often a move is thrown away on purpose */
    public int getBlunderPercent(){
        return blunderPercent;
    }

    /** returns how long the search may take */
    public int getBudgetMillis(){
        return budgetMillis;
    }

    /** returns how much worse than the best a move may be and still be played */
    public int getTieWindow(){
        return tieWindow;
    }

    /** returns the shortest the bot will appear to think about a move */
    public int getMinPauseMillis(){
        return minPauseMillis;
    }

    /** returns the longest the bot will appear to think about a move */
    public int getMaxPauseMillis(){
        return maxPauseMillis;
    }

    @Override
    public String toString(){
        return label;
    }
}
