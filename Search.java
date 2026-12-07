/** looks ahead through a position and picks a move.
 *
 * The search is plain alpha-beta negamax. Negamax works because Evaluator always
 * scores from the point of view of whoever is to move, so a position is worth exactly
 * minus what it is worth to the opponent, and one piece of code handles both sides.
 * Alpha-beta is what makes it affordable: once a reply is found that is already too
 * good for the opponent to allow, the rest of that branch is never looked at.
 *
 * Nothing in here is random and nothing depends on the clock except the giving-up
 * check, so the same position searched twice to the same depth always produces the
 * same move, the same score and the same node count. The difficulty settings that make
 * the bot beatable live in ChessEngine, well away from this.
 *
 * @author Dayanandh Saravanan
 */
import java.util.ArrayList;
import java.util.Collections;

public class Search {

    /** the score of being checkmated right now */
    public static final int MATE = 30000;
    /** larger than any real score, used to start a window off */
    public static final int INFINITY = 31000;
    /** any score at least this big is a forced mate, however far away it is */
    public static final int MATE_THRESHOLD = MATE - 200;

    /** thrown to climb straight back out of the recursion when time is up. It carries
     * no stack trace because it is thrown on an ordinary code path, not an error. */
    private static class Abort extends RuntimeException {
        /** builds an abort that does not waste time recording where it came from */
        Abort(){
            super(null, null, false, false);
        }
    }

    /** the one abort ever thrown, so that aborting costs nothing */
    private static final Abort ABORT = new Abort();

    /** a move together with what the search thought of it */
    public static class ScoredMove implements Comparable<ScoredMove> {

        /** the move */
        private final Move move;
        /** what the search scored it, in centipawns */
        private final int score;

        /** pairs a move with its score
         * @param move          the move
         * @param score         what it scored
         */
        public ScoredMove(Move move, int score){
            this.move = move;
            this.score = score;
        }

        /** returns the move */
        public Move getMove(){
            return move;
        }

        /** returns what the search scored it */
        public int getScore(){
            return score;
        }

        /** sorts the best move first
         * @param other         the move being compared against
         */
        public int compareTo(ScoredMove other){
            if(other.score > this.score){
                return 1;
            }
            if(other.score < this.score){
                return -1;
            }

            return 0;
        }
    }

    /** everything a finished, or abandoned, search has to say */
    public static class Result {

        /** the move the search settled on */
        private final Move best;
        /** what that move scored */
        private final int score;
        /** how deep the search actually got */
        private final int depth;
        /** how many positions were looked at */
        private final long nodes;
        /** every move from the starting position, best first */
        private final ArrayList<ScoredMove> rootMoves;
        /** true when the deepest round of searching finished rather than running out
         * of time. Only then is the whole list worth trusting. */
        private final boolean complete;

        /** records what a search found
         * @param best          the chosen move
         * @param score         what it scored
         * @param depth         how deep the search got
         * @param nodes         how many positions were looked at
         * @param rootMoves     every move scored, best first
         * @param complete      whether the deepest round finished
         */
        public Result(Move best, int score, int depth, long nodes,
                      ArrayList<ScoredMove> rootMoves, boolean complete){
            this.best = best;
            this.score = score;
            this.depth = depth;
            this.nodes = nodes;
            this.rootMoves = rootMoves;
            this.complete = complete;
        }

        /** returns the move the search settled on */
        public Move getBest(){
            return best;
        }

        /** returns what that move scored */
        public int getScore(){
            return score;
        }

        /** returns how deep the search got */
        public int getDepth(){
            return depth;
        }

        /** returns how many positions were looked at */
        public long getNodes(){
            return nodes;
        }

        /** returns every move from the starting position, best first */
        public ArrayList<ScoredMove> getRootMoves(){
            return rootMoves;
        }

        /** returns true when the deepest round of searching finished */
        public boolean isComplete(){
            return complete;
        }

        /** returns true when the search found a forced mate for the side to move */
        public boolean isForcedMate(){
            return score >= MATE_THRESHOLD;
        }
    }

    /** set from another thread to ask the search to give up */
    private volatile boolean stopRequested;
    /** the moment the search must have finished by */
    private long deadline;
    /** how many positions have been looked at so far */
    private long nodes;

    /** asks a search running on another thread to give up as soon as it notices */
    public void requestStop(){
        stopRequested = true;
    }

    /** searches a position and returns the move it likes best.
     *
     * The search is run again and again, one ply deeper each time, rather than going
     * straight to the deepest. That sounds wasteful but is not: the shallow rounds are
     * cheap, and the move they liked is tried first in the next round, which makes
     * alpha-beta cut far more. It also means there is always a finished answer in hand
     * when the clock runs out.
     *
     * @param root              the position to search, which is left untouched
     * @param maxDepth          how deep to go at the very most
     * @param budgetMillis      how long the search may take
     */
    public Result bestMove(Position root, int maxDepth, long budgetMillis){

        stopRequested = false;
        nodes = 0;
        deadline = System.currentTimeMillis() + budgetMillis;

        long started = System.currentTimeMillis();
        ArrayList<ScoredMove> finished = null;
        Move bestSoFar = null;
        int bestScore = 0;
        int reachedDepth = 0;
        boolean complete = false;

        ArrayList<Move> rootMoves = root.legalMoves(root.getSideToMove());

        if(rootMoves.isEmpty()){
            return new Result(null, 0, 0, 0, new ArrayList<ScoredMove>(), true);
        }

        long lastRoundMillis = 0;

        for(int depth = 1; depth <= maxDepth; depth++){

            long roundStarted = System.currentTimeMillis();

            try{
                ArrayList<ScoredMove> scored = this.searchRoot(root, depth, bestSoFar);

                finished = scored;
                bestSoFar = scored.get(0).getMove();
                bestScore = scored.get(0).getScore();
                reachedDepth = depth;
                complete = true;
                lastRoundMillis = System.currentTimeMillis() - roundStarted;

                //a forced mate cannot be improved on, so stop looking for a better one
                if(bestScore >= MATE_THRESHOLD){
                    break;
                }
            } catch(Abort a){
                //this round was abandoned part way through, so everything it worked out
                //is thrown away. What is kept is the previous round's answer, which did
                //finish -- so the list handed back is still a complete one and is still
                //safe to choose a slightly worse move from
                break;
            }

            //each round costs roughly five or six times the one before it, so if there
            //is not enough time left for that, stop rather than spend what is left on a
            //round that will be thrown away
            long elapsed = System.currentTimeMillis() - started;

            if(elapsed + lastRoundMillis * 5 > budgetMillis){
                break;
            }
        }

        return new Result(bestSoFar, bestScore, reachedDepth, nodes, finished, complete);
    }

    /** searches every move from the starting position and scores all of them, rather
     * than just finding the best, so that a difficulty setting can pick a slightly
     * worse one on purpose
     * @param pos           the position being searched
     * @param depth         how deep to look
     * @param first         the move to try first, from the previous round
     */
    private ArrayList<ScoredMove> searchRoot(Position pos, int depth, Move first){

        int side = pos.getSideToMove();
        ArrayList<Move> moves = pos.legalMoves(side);

        this.order(pos, moves, first);

        ArrayList<ScoredMove> scored = new ArrayList<ScoredMove>();
        int alpha = -INFINITY;

        for(int i = 0; i < moves.size(); i++){
            Move m = moves.get(i);
            Position child = pos.copy();

            if(!child.playMove(m)){
                continue;
            }

            int score = -this.negamax(child, depth - 1, 1, -INFINITY, -alpha);

            scored.add(new ScoredMove(m, score));

            if(score > alpha){
                alpha = score;
            }
        }

        //a stable sort, so moves that scored the same keep the order they were
        //generated in and the whole search stays repeatable
        Collections.sort(scored);

        return scored;
    }

    /** scores a position by looking ahead, assuming both sides play the best move they
     * can see
     * @param pos           the position being scored
     * @param depth         how much deeper to look
     * @param ply           how far this position is from the starting one
     * @param alpha         the best the side to move has already been promised
     * @param beta          the best the opponent will allow
     */
    private int negamax(Position pos, int depth, int ply, int alpha, int beta){

        this.checkClock();

        int side = pos.getSideToMove();
        boolean inCheck = pos.isInCheck(side);

        //a quiet position at the bottom of the search is simply scored. Working out
        //whether it is in check costs one scan of the board; working out every legal
        //move costs a hundred times that, so it is only worth doing when the answer
        //might be "there are none"
        if(depth <= 0 && !inCheck){
            return Evaluator.evaluate(pos);
        }

        ArrayList<Move> moves = pos.legalMoves(side);

        if(moves.isEmpty()){
            //no reply at all. Checkmated when the king is attacked, stalemated when it
            //is not. Subtracting the distance from the start makes a mate found sooner
            //score higher than the same mate found later, so the engine walks towards
            //mate instead of circling it forever
            if(inCheck){
                return -(MATE - ply);
            }

            return 0;
        }

        if(depth <= 0){
            return Evaluator.evaluate(pos);
        }

        this.order(pos, moves, null);

        int best = -INFINITY;

        for(int i = 0; i < moves.size(); i++){
            Position child = pos.copy();

            if(!child.playMove(moves.get(i))){
                continue;
            }

            int score = -this.negamax(child, depth - 1, ply + 1, -beta, -alpha);

            if(score > best){
                best = score;
            }
            if(best > alpha){
                alpha = best;
            }

            //the opponent would never let the game reach this position, so there is no
            //point working out exactly how good it is
            if(alpha >= beta){
                break;
            }
        }

        return best;
    }

    /** puts the moves most likely to be good at the front, because alpha-beta only cuts
     * branches once it has seen something good, so the sooner it does the less work
     * there is. Taking a big piece with a small one is the usual bet.
     * @param pos           the position the moves are from
     * @param moves         the moves, reordered in place
     * @param first         a move to put at the very front, or null
     */
    private void order(Position pos, ArrayList<Move> moves, Move first){

        ArrayList<ScoredMove> ranked = new ArrayList<ScoredMove>();

        for(int i = 0; i < moves.size(); i++){
            Move m = moves.get(i);
            int rank = this.orderScore(pos, m);

            if(first != null && m.equals(first)){
                rank = Integer.MAX_VALUE;
            }

            ranked.add(new ScoredMove(m, rank));
        }

        Collections.sort(ranked);

        moves.clear();

        for(int i = 0; i < ranked.size(); i++){
            moves.add(ranked.get(i).getMove());
        }
    }

    /** guesses how promising a move looks before searching it
     * @param pos           the position the move is from
     * @param m             the move being guessed about
     */
    private int orderScore(Position pos, Move m){

        int rank = 0;
        Piece victim = pos.pieceAt(m.getToRow(), m.getToCol());

        if(victim != null){
            Piece attacker = pos.pieceAt(m.getFromRow(), m.getFromCol());
            int attackerValue = 0;

            if(attacker != null){
                attackerValue = Evaluator.valueOf(attacker.getType());
            }

            //taking the most valuable piece with the least valuable one first
            rank = 1000000 + 10 * Evaluator.valueOf(victim.getType()) - attackerValue;
        }

        if(m.isPromotion()){
            rank += Evaluator.valueOfPromotion(m.getPromotion());
        }

        return rank;
    }

    /** gives up if the clock has run out or another thread has asked it to. Checking
     * every sixty-fourth position keeps the cost of asking down to nothing. */
    private void checkClock(){

        nodes++;

        if((nodes & 63) == 0){
            if(stopRequested || System.currentTimeMillis() >= deadline){
                throw ABORT;
            }
        }
    }
}
