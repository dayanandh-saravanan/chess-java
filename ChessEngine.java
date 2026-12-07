/** the bot. Decides which move to play and, when asked to, does its thinking on a
 * thread of its own so the board carries on being drawn while it works.
 *
 * The search itself is in Search and is deliberately dull: it always plays the best
 * move it can find. Everything that makes the bot beatable lives here instead, behind
 * one Random whose seed can be fixed, which is what lets the whole thing be tested.
 *
 * The thinking thread only ever touches a Position of its own, never the board being
 * drawn, and the only thing that comes back across is a Move, which cannot be changed
 * once it is made. Starting the thread publishes the position to it safely, and the
 * queue publishes the answer safely back.
 *
 * @author Dayanandh Saravanan
 */
import java.util.ArrayList;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ChessEngine {

    /** a move the bot has settled on, labelled with which search it came from so that
     * an answer about a board that has since moved on can be thrown away */
    public static class Reply {

        /** which search this is the answer to */
        private final int token;
        /** the move chosen, or null when the search could not produce one */
        private final Move move;

        /** records an answer
         * @param token         which search it answers
         * @param move          the move chosen
         */
        public Reply(int token, Move move){
            this.token = token;
            this.move = move;
        }

        /** returns which search this answers */
        public int getToken(){
            return token;
        }

        /** returns the move chosen */
        public Move getMove(){
            return move;
        }
    }

    /** how hard this bot tries */
    private final Difficulty difficulty;
    /** the one source of randomness, seeded so that tests can repeat a game exactly */
    private final Random random;
    /** answers waiting to be collected by the game loop */
    private final ConcurrentLinkedQueue<Reply> outbox = new ConcurrentLinkedQueue<Reply>();
    /** the search currently running, so that it can be asked to stop */
    private volatile Search running;
    /** true from the moment thinking starts until an answer is posted */
    private volatile boolean thinking;
    /** true once the bot has been shut down for good */
    private volatile boolean shutDown;

    /** builds a bot
     * @param difficulty        how hard it tries
     * @param seed              fixes the randomness, so a game can be repeated
     */
    public ChessEngine(Difficulty difficulty, long seed){
        this.difficulty = difficulty;
        this.random = new Random(seed);
    }

    /** returns how hard this bot tries */
    public Difficulty getDifficulty(){
        return difficulty;
    }

    /** returns true while a search is running */
    public boolean isThinking(){
        return thinking;
    }

    /** works out a move on the calling thread. Used for testing and for watching the
     * bot play itself, where waiting is fine and repeatability matters more.
     * @param pos           the position to think about, which is left untouched
     */
    public Move chooseSynchronously(Position pos){

        Position mine = pos.copy();
        ArrayList<Move> legal = mine.legalMoves(mine.getSideToMove());

        if(legal.isEmpty()){
            return null;
        }

        Search search = new Search();
        Search.Result result = search.bestMove(mine, difficulty.getDepth(), difficulty.getBudgetMillis());

        return this.choose(result, legal);
    }

    /** starts thinking about a position on a thread of its own
     * @param pos           a position nothing else is holding on to
     * @param token         identifies this search, and comes back with the answer
     */
    public void think(final Position pos, final int token){

        if(shutDown){
            return;
        }

        thinking = true;

        Thread worker = new Thread(new Runnable(){
            public void run(){
                try{
                    Search search = new Search();
                    running = search;

                    ArrayList<Move> legal = pos.legalMoves(pos.getSideToMove());
                    Move chosen = null;

                    if(!legal.isEmpty()){
                        Search.Result result = search.bestMove(pos, difficulty.getDepth(), difficulty.getBudgetMillis());
                        chosen = choose(result, legal);
                    }

                    outbox.add(new Reply(token, chosen));
                } catch(Throwable t){
                    //a search that fell over must still answer, or the board would sit
                    //waiting for a move that never comes
                    t.printStackTrace();
                    outbox.add(new Reply(token, null));
                } finally{
                    running = null;
                    thinking = false;
                }
            }
        });

        worker.setName("chess-search");
        //a daemon thread does not keep the program alive once the window has closed
        worker.setDaemon(true);
        worker.start();
    }

    /** collects an answer if one is ready, without ever waiting */
    public Reply poll(){
        return outbox.poll();
    }

    /** asks the search in progress to give up. Its answer, if it posts one, will be
     * about an old board and should be ignored. */
    public void cancel(){
        Search search = running;

        if(search != null){
            search.requestStop();
        }
    }

    /** stops the bot for good, for when the window is closing */
    public void shutdown(){
        shutDown = true;
        this.cancel();
    }

    /** turns what the search found into the move this difficulty actually plays
     * @param result        what the search found
     * @param legal         every legal move, needed when the bot is about to blunder
     */
    private Move choose(Search.Result result, ArrayList<Move> legal){

        //a blunder is just an ordinary legal move picked at random. This is what makes
        //a weak level beatable: it hands the human a position to punish, rather than
        //playing consistently mediocre moves and squeezing them slowly
        if(difficulty.getBlunderPercent() > 0 && random.nextInt(100) < difficulty.getBlunderPercent()){
            return legal.get(random.nextInt(legal.size()));
        }

        if(result == null || result.getBest() == null){
            return legal.get(random.nextInt(legal.size()));
        }

        //a search that never finished a single round scored nothing properly, so the
        //one move it settled on is all there is to go on
        if(!result.isComplete()){
            return result.getBest();
        }

        ArrayList<Search.ScoredMove> root = result.getRootMoves();

        if(root.isEmpty()){
            return result.getBest();
        }

        int best = root.get(0).getScore();

        //never give up a forced mate for the sake of variety
        if(best >= Search.MATE_THRESHOLD){
            return root.get(0).getMove();
        }

        //anything nearly as good as the best is good enough, which stops the bot
        //playing out the same game every time
        int cutoff = best - difficulty.getTieWindow();
        int count = 0;

        while(count < root.size() && root.get(count).getScore() >= cutoff){
            count++;
        }

        if(count <= 0){
            return root.get(0).getMove();
        }

        return root.get(random.nextInt(count)).getMove();
    }
}
