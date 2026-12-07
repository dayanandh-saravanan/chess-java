/** puts a number on a position, so that a search has something to compare.
 *
 * The number is in centipawns, where a hundred is worth about one pawn, and it is
 * always given from the point of view of whoever is to move. That one convention is
 * what lets the search negate a child's score to get the parent's, and it is the only
 * place in the engine where a sign flips.
 *
 * Material alone produces a bot that shuffles pieces around aimlessly, because every
 * quiet move looks identical to it. The square tables fix that for very little work:
 * they say a knight is worth more in the middle than in the corner, a pawn is worth
 * more the further it has advanced, and a king should hide behind its pawns in the
 * middlegame but walk towards the centre once the queens are gone.
 *
 * @author Dayanandh Saravanan
 */
public class Evaluator {

    /** what each kind of piece is worth in centipawns */
    public static final int PAWN = 100;
    public static final int KNIGHT = 320;
    public static final int BISHOP = 330;
    public static final int ROOK = 500;
    public static final int QUEEN = 900;
    /** a king is never captured, so its material value never changes the comparison */
    public static final int KING = 0;

    /** once both sides have less than this much material besides pawns and kings, the
     * king stops hiding and starts helping */
    private static final int ENDGAME_MATERIAL = 1300;

    //Every table is written from white's point of view with row 0 as rank 8, which is
    //already the row convention this program uses. Black reads the same tables upside
    //down.

    /** a pawn is worth more the further it has advanced, and is discouraged from
     * wandering in front of its own castled king */
    private static final int[][] PAWN_SQUARES = {
        {  0,  0,  0,  0,  0,  0,  0,  0},
        { 50, 50, 50, 50, 50, 50, 50, 50},
        { 10, 10, 20, 30, 30, 20, 10, 10},
        {  5,  5, 10, 25, 25, 10,  5,  5},
        {  0,  0,  0, 20, 20,  0,  0,  0},
        {  5, -5,-10,  0,  0,-10, -5,  5},
        {  5, 10, 10,-20,-20, 10, 10,  5},
        {  0,  0,  0,  0,  0,  0,  0,  0}
    };

    /** a knight on the rim is dim */
    private static final int[][] KNIGHT_SQUARES = {
        {-50,-40,-30,-30,-30,-30,-40,-50},
        {-40,-20,  0,  0,  0,  0,-20,-40},
        {-30,  0, 10, 15, 15, 10,  0,-30},
        {-30,  5, 15, 20, 20, 15,  5,-30},
        {-30,  0, 15, 20, 20, 15,  0,-30},
        {-30,  5, 10, 15, 15, 10,  5,-30},
        {-40,-20,  0,  5,  5,  0,-20,-40},
        {-50,-40,-30,-30,-30,-30,-40,-50}
    };

    /** bishops want long diagonals and dislike corners */
    private static final int[][] BISHOP_SQUARES = {
        {-20,-10,-10,-10,-10,-10,-10,-20},
        {-10,  0,  0,  0,  0,  0,  0,-10},
        {-10,  0,  5, 10, 10,  5,  0,-10},
        {-10,  5,  5, 10, 10,  5,  5,-10},
        {-10,  0, 10, 10, 10, 10,  0,-10},
        {-10, 10, 10, 10, 10, 10, 10,-10},
        {-10,  5,  0,  0,  0,  0,  5,-10},
        {-20,-10,-10,-10,-10,-10,-10,-20}
    };

    /** rooks belong on the seventh rank and on central files */
    private static final int[][] ROOK_SQUARES = {
        {  0,  0,  0,  0,  0,  0,  0,  0},
        {  5, 10, 10, 10, 10, 10, 10,  5},
        { -5,  0,  0,  0,  0,  0,  0, -5},
        { -5,  0,  0,  0,  0,  0,  0, -5},
        { -5,  0,  0,  0,  0,  0,  0, -5},
        { -5,  0,  0,  0,  0,  0,  0, -5},
        { -5,  0,  0,  0,  0,  0,  0, -5},
        {  0,  0,  0,  5,  5,  0,  0,  0}
    };

    /** the queen is mostly guided by material; these only stop her drifting to a rim */
    private static final int[][] QUEEN_SQUARES = {
        {-20,-10,-10, -5, -5,-10,-10,-20},
        {-10,  0,  0,  0,  0,  0,  0,-10},
        {-10,  0,  5,  5,  5,  5,  0,-10},
        { -5,  0,  5,  5,  5,  5,  0, -5},
        {  0,  0,  5,  5,  5,  5,  0, -5},
        {-10,  5,  5,  5,  5,  5,  0,-10},
        {-10,  0,  5,  0,  0,  0,  0,-10},
        {-20,-10,-10, -5, -5,-10,-10,-20}
    };

    /** while there is still material about, the king stays tucked away at the back */
    private static final int[][] KING_MIDDLE_SQUARES = {
        {-30,-40,-40,-50,-50,-40,-40,-30},
        {-30,-40,-40,-50,-50,-40,-40,-30},
        {-30,-40,-40,-50,-50,-40,-40,-30},
        {-30,-40,-40,-50,-50,-40,-40,-30},
        {-20,-30,-30,-40,-40,-30,-30,-20},
        {-10,-20,-20,-20,-20,-20,-20,-10},
        { 20, 20,  0,  0,  0,  0, 20, 20},
        { 20, 30, 10,  0,  0, 10, 30, 20}
    };

    /** once the board is empty the king is a strong piece and belongs in the middle */
    private static final int[][] KING_END_SQUARES = {
        {-50,-40,-30,-20,-20,-30,-40,-50},
        {-30,-20,-10,  0,  0,-10,-20,-30},
        {-30,-10, 20, 30, 30, 20,-10,-30},
        {-30,-10, 30, 40, 40, 30,-10,-30},
        {-30,-10, 30, 40, 40, 30,-10,-30},
        {-30,-10, 20, 30, 30, 20,-10,-30},
        {-30,-30,  0,  0,  0,  0,-30,-30},
        {-50,-30,-30,-30,-30,-30,-30,-50}
    };

    /** what a kind of piece is worth
     * @param type          what Piece.getType() returns
     */
    public static int valueOf(String type){
        if(type.equals("Pawn")){
            return PAWN;
        }
        if(type.equals("Knight")){
            return KNIGHT;
        }
        if(type.equals("Bishop")){
            return BISHOP;
        }
        if(type.equals("Rook")){
            return ROOK;
        }
        if(type.equals("Queen")){
            return QUEEN;
        }

        return KING;
    }

    /** what a promotion letter is worth
     * @param promotion     'q', 'r', 'b' or 'n'
     */
    public static int valueOfPromotion(char promotion){
        if(promotion == 'r'){
            return ROOK;
        }
        if(promotion == 'b'){
            return BISHOP;
        }
        if(promotion == 'n'){
            return KNIGHT;
        }

        return QUEEN;
    }

    /** returns true once there is little enough left on the board that the kings
     * should come out and help
     * @param pos           the position being judged
     */
    private static boolean isEndgame(Position pos){

        int material = 0;

        for(Piece p : pos.getCommitted()){
            String type = p.getType();

            if(!type.equals("Pawn") && !type.equals("King")){
                material += valueOf(type);
            }
        }

        return material < ENDGAME_MATERIAL;
    }

    /** the bonus a piece gets for the square it stands on. Black reads the same table
     * upside down, which is what makes the tables symmetric between the two sides.
     * @param p             the piece being judged
     * @param endgame       true when the kings should be active
     */
    private static int squareBonus(Piece p, boolean endgame){

        int[][] table;
        String type = p.getType();

        if(type.equals("Pawn")){
            table = PAWN_SQUARES;
        } else if(type.equals("Knight")){
            table = KNIGHT_SQUARES;
        } else if(type.equals("Bishop")){
            table = BISHOP_SQUARES;
        } else if(type.equals("Rook")){
            table = ROOK_SQUARES;
        } else if(type.equals("Queen")){
            table = QUEEN_SQUARES;
        } else if(endgame){
            table = KING_END_SQUARES;
        } else{
            table = KING_MIDDLE_SQUARES;
        }

        int row = p.getRow();

        if(p.getColor() == GamePanel.BLACK){
            row = 7 - row;
        }

        return table[row][p.getCol()];
    }

    /** scores a position in centipawns from the point of view of whoever is to move,
     * so that a positive number always means "good for me"
     * @param pos           the position being judged
     */
    public static int evaluate(Position pos){

        boolean endgame = isEndgame(pos);
        int white = 0;
        int black = 0;

        for(Piece p : pos.getCommitted()){
            int worth = valueOf(p.getType()) + squareBonus(p, endgame);

            if(p.getColor() == GamePanel.WHITE){
                white += worth;
            } else{
                black += worth;
            }
        }

        int score = white - black;

        if(pos.getSideToMove() == GamePanel.BLACK){
            return -score;
        }

        return score;
    }
}
