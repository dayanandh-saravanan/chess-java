/** a chess board that the rules can be asked about.
 *
 * The rules used to read one global list of pieces owned by GamePanel, which meant
 * there could only ever be one board in the whole program. A chess engine has to be
 * able to try moves out on a board of its own, on its own thread, without disturbing
 * the board being drawn, so the rules live here instead and are told which board to
 * look at.
 *
 * A position keeps two lists, exactly as the game always has. The committed list is
 * the position as it really stands. The active list is a scratch copy that a move is
 * tried out on before it is allowed, and it is the one the rules read -- a piece that
 * has been captured during a simulation is gone from the active list, so it stops
 * blocking lines and stops defending squares straight away.
 *
 * @author Dayanandh Saravanan
 */
import java.util.ArrayList;

public class Position {

    /** the pieces as the position really stands */
    private final ArrayList<Piece> pieces;
    /** the pieces as they stand part way through trying a move out; this is the list
     * the rules read */
    private final ArrayList<Piece> simPieces;
    /** the rook taking part in the castling move currently being tried */
    private Piece castlingPiece;
    /** true when the move last tried took a piece */
    private boolean simulatedCapture;
    /** true when the move last tried was a castle */
    private boolean simulatedCastle;
    /** the colour whose turn it is to move on this board */
    private int sideToMove = GamePanel.WHITE;

    /** builds an empty position that owns its own lists */
    public Position(){
        this(new ArrayList<Piece>(), new ArrayList<Piece>());
    }

    /** builds a position around lists that already exist, so that the board being
     * drawn and the board the rules read are the same objects
     * @param pieces            the committed list
     * @param simPieces         the scratch list the rules read
     */
    public Position(ArrayList<Piece> pieces, ArrayList<Piece> simPieces){
        this.pieces = pieces;
        this.simPieces = simPieces;
    }

    /** returns the list the rules read, which is the scratch list */
    public ArrayList<Piece> getActive(){
        return simPieces;
    }

    /** returns the position as it really stands */
    public ArrayList<Piece> getCommitted(){
        return pieces;
    }

    /** adds a piece to the position and tells it which board it belongs to
     * @param p             the piece being added
     */
    public void add(Piece p){
        p.setOwner(this);
        pieces.add(p);
    }

    /** throws away the scratch list and starts it again from the committed one */
    public void syncActive(){
        this.copyPieces(pieces, simPieces);
    }

    /**copies pieces from the first argument array to the second argument array.
     * @param pieceArr                  pieces that are getting copied
     * @param swappedArr                pieces that are getting removed
     */
    public void copyPieces(ArrayList<Piece> pieceArr, ArrayList<Piece> swappedArr){
        for(int i = swappedArr.size() - 1; i >= 0; i--){
            swappedArr.remove(i);
        }

        for(int i = 0; i < pieceArr.size(); i++){
            swappedArr.add(pieceArr.get(i));
        }
    }

    /** returns the rook taking part in the castle currently being tried, or null */
    public Piece getCastlingPiece(){
        return castlingPiece;
    }

    /** forgets the rook taking part in a castle, once the castle is finished */
    public void clearCastlingPiece(){
        castlingPiece = null;
    }

    /** returns true when the move last tried took a piece */
    public boolean wasSimulatedCapture(){
        return simulatedCapture;
    }

    /** returns true when the move last tried was a castle */
    public boolean wasSimulatedCastle(){
        return simulatedCastle;
    }

    /** returns the piece standing on a square of the committed board, or null when
     * the square is empty
     * @param row           row being looked at
     * @param col           column being looked at
     */
    public Piece pieceAt(int row, int col){
        for(Piece p : pieces){
            if(p.getRow() == row && p.getCol() == col){
                return p;
            }
        }

        return null;
    }

    /**returns the king of the given colour, or null if it is not on the board
     * @param color         WHITE or BLACK
     */
    public Piece findKing(int color) {
        for(Piece p : simPieces){
            if(p instanceof King && p.getColor() == color){
                return p;
            }
        }

        return null;
    }

    /** checks whether a colour's king is currently under attack
     * @param color         WHITE or BLACK
     */
    public boolean isInCheck(int color) {

        Piece king = this.findKing(color);

        if(king == null){
            return false;
        }

        for(Piece p : simPieces){
            if(p.getColor() != color && p.isValidMove(king.getRow(), king.getCol())){
                return true;
            }
        }

        return false;
    }

    /**checks if the king is tring to move to a square that would put it in check
     * @param p         the king piece
     */
    public boolean checkedSquare(Piece p){
        if(p instanceof King){
            for(Piece piece : simPieces){
                if(piece != p && piece.getColor() != p.getColor() && piece.isValidMove(p.getRow(), p.getCol())){
                    return true;
                }
            }
        }
        return false;
    }

    /** returns true when a square is attacked by the opponent of the given king,
     * worked out by standing the king on it and seeing if it would be in check.
     * Used to stop a king castling out of, through, or into an attacked square.
     * @param king          the king that wants to stand there
     * @param row           row being tested
     * @param col           column being tested
     */
    public boolean squareAttacked(Piece king, int row, int col){

        int saveRow = king.getRow();
        int saveCol = king.getCol();

        king.setRow(row);
        king.setCol(col);

        boolean attacked = this.isInCheck(king.getColor());

        king.setRow(saveRow);
        king.setCol(saveCol);

        return attacked;
    }

    /** checks if the king can castle, if it can, updates the board accordingly
     * @param p             the piece being moved
     * @param toRow         row it is moving to
     * @param toCol         column it is moving to
     */
    public void castlingCheck(Piece p, int toRow, int toCol){
        if(p instanceof King){
            castlingPiece = ((King)(p)).getCastlingPiece(toRow, toCol);

            if(castlingPiece != null){
                if(castlingPiece.getCol() == 0){
                    castlingPiece.setCol(3);

                } else{
                    castlingPiece.setCol(5);

                }
            castlingPiece.setX(castlingPiece.getXBasedOnCol(castlingPiece.getCol()));
            }
        }
    }

    /** works out what the board would look like if a piece moved to a square, writing
     * the result into the active list, and reports whether that move is legal.
     * Nothing is made permanent here, so a caller is free to throw the result away.
     * Only row and column are touched, never x and y, so that a dragged piece can
     * keep following the cursor while this runs.
     * @param p             the piece being moved
     * @param toRow         row the piece is moving to
     * @param toCol         column the piece is moving to
     * @return              true when the move is legal
     */
    public boolean trySimulate(Piece p, int toRow, int toCol){

        simulatedCapture = false;
        simulatedCastle = false;

        this.copyPieces(pieces, simPieces);

        if(p instanceof King){
            if(castlingPiece != null){
                castlingPiece.setCol(castlingPiece.getPrevCol());
                castlingPiece.setX(castlingPiece.getXBasedOnCol(castlingPiece.getCol()));
                castlingPiece = null;
            }
        }

        p.setRow(toRow);
        p.setCol(toCol);

        if(p.isValidMove(toRow, toCol)){
            //a pawn moving diagonally onto an empty square is capturing en passant
            if(p instanceof Pawn){
                if(p.getColor() == GamePanel.WHITE){
                    if((p.getCol() == p.getPrevCol() + 1 || p.getCol() == p.getPrevCol() - 1) && p.getRow() == p.getPrevRow() - 1 && !p.pieceOnSquare(p.getRow(), p.getCol())){
                        simPieces.remove(p.getTargetPiece());
                        simulatedCapture = true;
                    }
                }
                if(p.getColor() == GamePanel.BLACK){
                    if((p.getCol() == p.getPrevCol() + 1 || p.getCol() == p.getPrevCol() - 1) && p.getRow() == p.getPrevRow() + 1 && !p.pieceOnSquare(p.getRow(), p.getCol())){
                        simPieces.remove(p.getTargetPiece());
                        simulatedCapture = true;
                    }
                }
            }

            if(p.capturedPiece(p.getRow(), p.getCol()) != null){
                if(p.capturedPiece(p.getRow(), p.getCol()).getColor() != p.getColor()){
                    simPieces.remove(p.capturedPiece(p.getRow(), p.getCol()));
                    simulatedCapture = true;
                }
            }

            //a king may not castle out of check, nor cross a square that is attacked;
            //the square it lands on is covered by the check test below
            if(p instanceof King && Math.abs(toCol - p.getPrevCol()) == 2){
                int step = 1;
                if(toCol < p.getPrevCol()){
                    step = -1;
                }

                if(this.squareAttacked(p, p.getPrevRow(), p.getPrevCol())
                        || this.squareAttacked(p, p.getPrevRow(), p.getPrevCol() + step)){
                    return false;
                }
            }

            this.castlingCheck(p, toRow, toCol);

            if(castlingPiece != null){
                simulatedCastle = true;
            }

            //the moving piece always belongs to the side to move, so asking whether
            //its own king is now attacked is the same question the game used to ask
            //about whichever colour's turn it was
            if(!this.checkedSquare(p) && !this.isInCheck(p.getColor())){
                return true;
            }
        }

        return false;
    }

    /** puts the board back exactly as it was before a simulation was run
     * @param p             the piece that was being tested
     * @param saveRow       the row it was standing on
     * @param saveCol       the column it was standing on
     */
    public void undoSimulation(Piece p, int saveRow, int saveCol){

        if(castlingPiece != null){
            castlingPiece.setCol(castlingPiece.getPrevCol());
            castlingPiece.setX(castlingPiece.getXBasedOnCol(castlingPiece.getCol()));
            castlingPiece = null;
        }

        p.setRow(saveRow);
        p.setCol(saveCol);

        this.copyPieces(pieces, simPieces);
    }

    /** asks whether a move is legal without leaving any trace of having asked, so
     * that it is safe to call in a loop over every square of the board
     * @param p             the piece being tested
     * @param toRow         row it would move to
     * @param toCol         column it would move to
     */
    public boolean isLegalMove(Piece p, int toRow, int toCol){

        int saveRow = p.getRow();
        int saveCol = p.getCol();

        boolean legal = this.trySimulate(p, toRow, toCol);

        this.undoSimulation(p, saveRow, saveCol);

        return legal;
    }

    /** returns true when the given colour has at least one legal move available.
     * Every piece is offered every square, and the move is legal only if the board
     * that results is one where that colour's own king is not under attack.
     * @param color         WHITE or BLACK
     */
    public boolean hasLegalMove(int color){

        ArrayList<Piece> candidates = new ArrayList<Piece>(pieces);

        for(Piece p : candidates){
            if(p.getColor() != color){
                continue;
            }

            for(int row = 0; row < 8; row++){
                for(int col = 0; col < 8; col++){
                    if(this.isLegalMove(p, row, col)){
                        return true;
                    }
                }
            }
        }

        return false;
    }

    /** returns the colour whose turn it is to move */
    public int getSideToMove(){
        return sideToMove;
    }

    /** sets the colour whose turn it is to move
     * @param color         WHITE or BLACK
     */
    public void setSideToMove(int color){
        this.sideToMove = color;
    }

    /** swaps a pawn that has reached the back rank for the piece it turned into
     * @param pawn              the pawn being promoted
     * @param type              'q', 'r', 'b' or 'n'
     * @return                  the piece the pawn turned into
     */
    public Piece promoteTo(Piece pawn, char type){

        Piece promoted;

        switch(type){
            case 'r': promoted = new Rook(pawn.getColor(), pawn.getRow(), pawn.getCol()); break;
            case 'b': promoted = new Bishop(pawn.getColor(), pawn.getRow(), pawn.getCol()); break;
            case 'n': promoted = new Knight(pawn.getColor(), pawn.getRow(), pawn.getCol()); break;
            default:  promoted = new Queen(pawn.getColor(), pawn.getRow(), pawn.getCol()); break;
        }

        promoted.setOwner(this);
        simPieces.add(promoted);
        simPieces.remove(pawn);
        this.copyPieces(simPieces, pieces);

        return promoted;
    }

    /** plays a move on this board and hands the turn over. This is how a search walks
     * down the tree: it copies the position and then plays a move on the copy. It
     * validates the move the same way the game does, so a search cannot wander into a
     * position the real game would never allow.
     * @param m             the move to play
     * @return              true when the move was legal and has been played
     */
    public boolean playMove(Move m){

        if(m == null){
            return false;
        }

        Piece p = this.pieceAt(m.getFromRow(), m.getFromCol());

        if(p == null || p.getColor() != sideToMove){
            return false;
        }

        int saveRow = p.getRow();
        int saveCol = p.getCol();

        if(!this.trySimulate(p, m.getToRow(), m.getToCol())){
            this.undoSimulation(p, saveRow, saveCol);
            return false;
        }

        this.copyPieces(simPieces, pieces);
        p.update();

        Piece rook = castlingPiece;

        if(rook != null){
            rook.update();
        }

        castlingPiece = null;

        //a pawn that has arrived on the back rank turns into something. A move that
        //does not say what defaults to a queen, which is what the game does too
        if(p instanceof Pawn && (p.getRow() == 0 || p.getRow() == 7)){
            char type = m.getPromotion();

            if(type == 0){
                type = 'q';
            }

            this.promoteTo(p, type);
        }

        //hand the turn over, and forget the two square pawn jumps that are no longer
        //there to be captured en passant
        if(sideToMove == GamePanel.WHITE){
            sideToMove = GamePanel.BLACK;
        } else{
            sideToMove = GamePanel.WHITE;
        }

        for(Piece q : pieces){
            if(q.getColor() == sideToMove){
                q.setJumpedTwo(false);
            }
        }

        return true;
    }

    /** returns a board that shares nothing changeable with this one, so that a search
     * running on another thread can try moves out on it while this one carries on
     * being drawn and played.
     *
     * The copy is taken from the committed list, and every piece is snapped back onto
     * the square its previous row and column say it stands on. That matters because
     * this may be called at any moment, including while a piece is half way through
     * being dragged or while a castling rook has been moved by a simulation -- in both
     * cases the piece's row and column are somewhere speculative, and the previous row
     * and column are the square it really occupies. They are also the origin every
     * isValidMove reads, so they are the authority here.
     */
    public Position copy(){

        Position other = new Position();

        for(int i = 0; i < pieces.size(); i++){
            Piece c = pieces.get(i).copy();

            c.setRow(c.getPrevRow());
            c.setCol(c.getPrevCol());
            c.setX(c.getXBasedOnCol(c.getCol()));
            c.setY(c.getYBasedOnRow(c.getRow()));

            other.add(c);
        }

        other.syncActive();
        other.setSideToMove(sideToMove);

        return other;
    }

    /** returns every legal move the given colour can make. A pawn reaching the back
     * rank produces four moves rather than one, because which piece it turns into is
     * part of the move and occasionally decides the game.
     * @param color         WHITE or BLACK
     */
    public ArrayList<Move> legalMoves(int color){

        ArrayList<Move> moves = new ArrayList<Move>();
        ArrayList<Piece> candidates = new ArrayList<Piece>(pieces);

        for(Piece p : candidates){
            if(p.getColor() != color){
                continue;
            }

            int fromRow = p.getRow();
            int fromCol = p.getCol();

            for(int row = 0; row < 8; row++){
                for(int col = 0; col < 8; col++){
                    if(!this.isLegalMove(p, row, col)){
                        continue;
                    }

                    if(p instanceof Pawn && (row == 0 || row == 7)){
                        moves.add(new Move(fromRow, fromCol, row, col, 'q'));
                        moves.add(new Move(fromRow, fromCol, row, col, 'r'));
                        moves.add(new Move(fromRow, fromCol, row, col, 'b'));
                        moves.add(new Move(fromRow, fromCol, row, col, 'n'));
                    } else{
                        moves.add(new Move(fromRow, fromCol, row, col));
                    }
                }
            }
        }

        return moves;
    }
}
