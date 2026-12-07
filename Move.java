/** represents a single chess move independently of how it was entered, so that a
 * move can come from the mouse, from a chess engine, or from a network opponent
 * and be applied through exactly the same code path.
 *
 * Moves are written and read in UCI notation ("e2e4", or "e7e8q" for a promotion),
 * which is what chess engines speak and what is small enough to send over a socket.
 *
 * @author Dayanandh Saravanan
 */
public class Move {

    /** row the moving piece started on */
    private final int fromRow;
    /** column the moving piece started on */
    private final int fromCol;
    /** row the moving piece ended on */
    private final int toRow;
    /** column the moving piece ended on */
    private final int toCol;
    /** the piece a pawn promoted to, as a lowercase letter, or 0 when this is not a promotion */
    private final char promotion;

    /** builds a move that is not a promotion
     * @param fromRow           row the piece started on
     * @param fromCol           column the piece started on
     * @param toRow             row the piece ended on
     * @param toCol             column the piece ended on
     */
    public Move(int fromRow, int fromCol, int toRow, int toCol){
        this(fromRow, fromCol, toRow, toCol, (char) 0);
    }

    /** builds a move, possibly a promotion
     * @param fromRow           row the piece started on
     * @param fromCol           column the piece started on
     * @param toRow             row the piece ended on
     * @param toCol             column the piece ended on
     * @param promotion         'q', 'r', 'b' or 'n', or 0 when this is not a promotion
     */
    public Move(int fromRow, int fromCol, int toRow, int toCol, char promotion){
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.promotion = promotion;
    }

    /** reads a move written in UCI notation
     * @param uci               a string such as "e2e4" or "e7e8q"
     * @return                  the move, or null when the string is not valid UCI
     */
    public static Move fromUci(String uci){
        if(uci == null){
            return null;
        }

        uci = uci.trim().toLowerCase();

        if(uci.length() != 4 && uci.length() != 5){
            return null;
        }

        int fromCol = uci.charAt(0) - 'a';
        int fromRow = 8 - (uci.charAt(1) - '0');
        int toCol = uci.charAt(2) - 'a';
        int toRow = 8 - (uci.charAt(3) - '0');

        if(!onBoard(fromRow, fromCol) || !onBoard(toRow, toCol)){
            return null;
        }

        char promotion = 0;
        if(uci.length() == 5){
            promotion = uci.charAt(4);
            if(promotion != 'q' && promotion != 'r' && promotion != 'b' && promotion != 'n'){
                return null;
            }
        }

        return new Move(fromRow, fromCol, toRow, toCol, promotion);
    }

    /** returns true when a row and column are both inside the board
     * @param row           row being checked
     * @param col           column being checked
     */
    private static boolean onBoard(int row, int col){
        return row >= 0 && row <= 7 && col >= 0 && col <= 7;
    }

    /** writes this move in UCI notation */
    public String toUci(){
        StringBuilder uci = new StringBuilder();
        uci.append((char)('a' + fromCol));
        uci.append(8 - fromRow);
        uci.append((char)('a' + toCol));
        uci.append(8 - toRow);

        if(promotion != 0){
            uci.append(promotion);
        }

        return uci.toString();
    }

    /** returns the row the piece started on */
    public int getFromRow(){
        return fromRow;
    }

    /** returns the column the piece started on */
    public int getFromCol(){
        return fromCol;
    }

    /** returns the row the piece ended on */
    public int getToRow(){
        return toRow;
    }

    /** returns the column the piece ended on */
    public int getToCol(){
        return toCol;
    }

    /** returns the promotion piece letter, or 0 when this move is not a promotion */
    public char getPromotion(){
        return promotion;
    }

    /** returns true when this move promotes a pawn */
    public boolean isPromotion(){
        return promotion != 0;
    }

    /** returns a copy of this move carrying the given promotion piece
     * @param promotion         'q', 'r', 'b' or 'n'
     */
    public Move withPromotion(char promotion){
        return new Move(fromRow, fromCol, toRow, toCol, promotion);
    }

    @Override
    public boolean equals(Object other){
        if(this == other){
            return true;
        }
        if(!(other instanceof Move)){
            return false;
        }

        Move m = (Move) other;
        return fromRow == m.fromRow && fromCol == m.fromCol
            && toRow == m.toRow && toCol == m.toCol && promotion == m.promotion;
    }

    @Override
    public int hashCode(){
        return ((((fromRow * 8 + fromCol) * 8 + toRow) * 8 + toCol) * 31) + promotion;
    }

    @Override
    public String toString(){
        return toUci();
    }
}
