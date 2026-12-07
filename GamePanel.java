/** the gamepanel of the chess game
 * @author Dayanidi Saravanan, Dayanandh Saravanan
 * 5/11/2024
 * */ 
import javax.swing.Timer;
import javax.swing.JFrame;
import javax.swing.JPanel;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

public class GamePanel extends JPanel implements ActionListener{
    
    /** the chess board */
    private Board board;
    /** all the pieces that move on the board */
    private static ArrayList<Piece> pieces = new ArrayList<Piece>();
    /** the pieces that appear when simulating a move */
    private static ArrayList<Piece> simPieces = new ArrayList<Piece>();
    /** the pieces that pawns can promote to */
    private static ArrayList<Piece> promotionPieces = new ArrayList<Piece>();
    /** the piece the user is moving */
    private Piece currentPiece;
    /** allows the user to click and drag on pieces */
    private MouseListener mouse;
    /** the rook piece that is getting castled */
    private Piece castlingPiece;
    /** checks if a square is valid */
    private boolean validSquare;
    /** checks if a pawn can promote */
    private boolean promotion;
    /** checks if the king is in checkmate */
    private boolean checkmate;
    /** checks if the game ended in a draw */
    private boolean stalemate;
    /** true when the move just simulated took a piece, used only to pick a sound */
    private boolean simulatedCapture;
    /** true when the move just simulated was a castle, used only to pick a sound */
    private boolean simulatedCastle;
    /** every move played so far, oldest first */
    private ArrayList<Move> history = new ArrayList<Move>();
    /** the move a pawn is in the middle of promoting on, held until the player picks a piece */
    private Move pendingMove;
    /** notified whenever a move finishes, so a network opponent or a log can be fed */
    private MoveObserver moveObserver;
    /** squares that are currently lit up and fading back to the board colour */
    private ArrayList<Flash> flashes = new ArrayList<Flash>();

    /** how long a square stays lit before it has fully faded, in milliseconds */
    public static final long FLASH_MILLIS = 450;
    /** how opaque a square is at the instant it lights up */
    public static final float FLASH_ALPHA = 0.6f;
    /** the colour a square is lit with to warn the player */
    public static final Color FLASH_COLOR = new Color(220, 40, 40);

    /** notified when a move has been fully applied to the board */
    public interface MoveObserver {
        /** called with the completed move
         * @param move          the move that was just played
         */
        void onMove(Move move);
    }


    //piece color
    public static final int WHITE = 0;
    public static final int BLACK = 1;
    static int currentColor = 0;

    /** the width of a single square, in unscaled board coordinates */
    public static final int TILE = 75;
    /** unscaled width of everything drawn: the 8 board columns plus the promotion column */
    public static final int BASE_WIDTH = TILE * 10;
    /** unscaled height of everything drawn: the 8 board rows */
    public static final int BASE_HEIGHT = TILE * 8;

    /** how much the board is currently scaled up or down to fit the panel */
    private double scale = 1.0;
    /** how far the scaled board is inset from the left edge of the panel */
    private int offsetX;
    /** how far the scaled board is inset from the top edge of the panel */
    private int offsetY;

    //sfx
    SoundEffect soundEffect = new SoundEffect();

    
    
    /**Constructs the GamePanel for chess */
    public GamePanel(){
        
    
        this.setPreferredSize(new Dimension(BASE_WIDTH, BASE_HEIGHT));
        this.setBackground(Color.DARK_GRAY);
        board = new Board();
        this.setBoard();
        this.copyPieces(pieces, simPieces);
        mouse = new MouseListener();
        this.addMouseListener(mouse);
        this.addMouseMotionListener(mouse);
            
        

        
        Timer timer = new Timer(17, this);
        timer.start();

    }
/** adds pieces to board */
    public void setBoard(){
        //white pawns
        for(int i = 0; i < 8; i++){
            pieces.add(new Pawn(WHITE, 6, i));
        }
        //white pieces
        pieces.add(new Rook(WHITE, 7, 0));
        pieces.add(new Rook(WHITE, 7, 7));
        pieces.add(new Bishop(WHITE, 7, 2));
        pieces.add(new Bishop(WHITE, 7, 5));
        pieces.add(new Knight(WHITE, 7, 1));
        pieces.add(new Knight(WHITE, 7, 6));
        pieces.add(new Queen(WHITE, 7, 3));
        pieces.add(new King(WHITE, 7, 4));
        //black pawns
        for(int i =0; i < 8; i++){
            pieces.add(new Pawn(BLACK, 1, i));
        }
        //black pieces
        pieces.add(new Rook(BLACK, 0, 0));
        pieces.add(new Rook(BLACK, 0, 7));
        pieces.add(new Bishop(BLACK, 0, 2));
        pieces.add(new Bishop(BLACK, 0, 5));
        pieces.add(new Knight(BLACK, 0, 1));
        pieces.add(new Knight(BLACK, 0, 6));
        pieces.add(new Queen(BLACK, 0, 3));
        pieces.add(new King(BLACK, 0, 4));
    }

 

    /** recalculates how the board should be scaled and centred inside the panel, and
     * hands that transform to the mouse listener so clicks land on the right square.
     * The board keeps its aspect ratio, so any leftover space becomes a border.
     */
    private void updateViewTransform(){
        if(this.getWidth() <= 0 || this.getHeight() <= 0){
            //the panel has not been laid out yet, so draw at native size
            scale = 1.0;
            offsetX = 0;
            offsetY = 0;
            mouse.setViewTransform(scale, offsetX, offsetY);
            return;
        }

        scale = Math.min(this.getWidth() / (double) BASE_WIDTH, this.getHeight() / (double) BASE_HEIGHT);

        offsetX = (int)((this.getWidth() - BASE_WIDTH * scale) / 2);
        offsetY = (int)((this.getHeight() - BASE_HEIGHT * scale) / 2);

        mouse.setViewTransform(scale, offsetX, offsetY);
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
    /**the code that runs in the game loop. Allows mouse input and runs the game */
    public void update(){

        if(promotion){
            this.promotingPiece();
        } else if(!checkmate && !stalemate){
        if(mouse.isPressed()){
            if(currentPiece == null){

                for(Piece p : pieces){

                    if(p.getColor() == currentColor && p.getRow() == mouse.getY() / 75 && p.getCol() == mouse.getX() / 75){
                        currentPiece = p;
                        //a piece that has only just been picked up has not been
                        //validated anywhere yet. Without clearing this, a click
                        //shorter than one tick of the game loop never reaches
                        //movePiece, and the release would reuse the previous
                        //move's result and hand the turn over for free.
                        validSquare = false;
                    }
                    
                }
            } else{
                movePiece();
            }
        } 

        if(!mouse.isPressed()){
            if(currentPiece != null){
                if(validSquare){
                    //the move is legal, so finish it the same way a programmatic move would
                    Move played = this.commitMove(currentPiece);

                    if(canPromote()){
                        //the move is not finished until the player picks a promotion piece
                        pendingMove = played;
                        promotion = true;
                    } else{
                        currentPiece = null;
                        this.finishTurn(played);
                    }
                } else{
                    //read the square the player actually dropped on before
                    //revertMove puts the piece back where it came from
                    int attemptedRow = currentPiece.getRow();
                    int attemptedCol = currentPiece.getCol();

                    soundEffect.setFile(".//sfx//illegal.wav");
                    if(!(currentPiece.getRowBasedOnX(mouse.getX()) == currentPiece.getPrevRow() && currentPiece.getColBasedOnY(mouse.getY()) == currentPiece.getPrevCol())){
                        soundEffect.play();
                        this.flashSquare(attemptedRow, attemptedCol, FLASH_MILLIS);
                    }
                    this.revertMove(currentPiece);
                    currentPiece = null;
                }
            }
        }
    }
    }
    /** puts the board back the way it was before a move was simulated
     * @param p             the piece that was being moved
     */
    private void revertMove(Piece p){
        copyPieces(pieces, simPieces);

        if(p instanceof King){
            if(castlingPiece != null){
                castlingPiece.setCol(castlingPiece.getPrevCol());
                castlingPiece.setX(castlingPiece.getXBasedOnCol(castlingPiece.getCol()));
                castlingPiece = null;
            }
        }

        p.setX(p.getXBasedOnCol(p.getPrevCol()));
        p.setY(p.getYBasedOnRow(p.getPrevRow()));
        p.setRow(p.getPrevRow());
        p.setCol(p.getPrevCol());
    }
    /** makes a simulated move permanent, updates the game status and plays the
     * matching sound. Does not hand the turn over, because a promotion still has a
     * piece to choose before the move counts as finished.
     * @param p             the piece that moved
     * @return              the move that was played
     */
    private Move commitMove(Piece p){
        Move played = new Move(p.getPrevRow(), p.getPrevCol(), p.getRow(), p.getCol());

        this.copyPieces(simPieces, pieces);
        p.update();

        if(p instanceof King){
            if(castlingPiece != null){
                castlingPiece.update();
            }
        }

        //the rook has finished castling, so it is no longer pending
        castlingPiece = null;

        return played;
    }
    /** records a finished move, hands the turn to the other player and then works
     * out where that leaves them. The status is worked out here rather than in
     * commitMove so that a pawn which promotes has already become its new piece by
     * the time checkmate is tested -- promoting into mate is still mate.
     * @param played            the move that was just completed
     */
    private void finishTurn(Move played){
        history.add(played);
        this.flipTurn();
        this.updateGameStatus();

        if(moveObserver != null){
            moveObserver.onMove(played);
        }
    }
    /** hands the turn to the other player and clears the two square pawn jumps that
     * are no longer available to be captured en passant */
    private void flipTurn(){
        if(currentColor == WHITE){
            currentColor = BLACK;
        } else{
            currentColor = WHITE;
        }

        for(Piece p : pieces){
            if(p.getColor() == currentColor){
                p.setJumpedTwo(false);
            }
        }
    }
    /** checks whether a colour's king is currently under attack
     * @param color         WHITE or BLACK
     */
    private boolean isInCheck(int color) {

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
    /** checks to see if the king can get captured */
    private boolean kingCanGetCaptured(){
        return this.isInCheck(currentColor);
    }
    /**returns the king of the given colour, or null if it is not on the board
     * @param color         WHITE or BLACK
     */
    private Piece findKing(int color) {
        for(Piece p : simPieces){
            if(p instanceof King && p.getColor() == color){
                return p;
            }
        }

        return null;
    }
    /** returns the colour whose turn it is not */
    private static int opponentOf(int color){
        if(color == WHITE){
            return BLACK;
        }

        return WHITE;
    }
    /** changes pawn to promoting piece and plays sound accordingly */
    private void promotingPiece() {
        if(mouse.isPressed()){
            for(Piece p : promotionPieces){
                if((p.getCol() == ((mouse.getX() / 75))) && (p.getRow() == (mouse.getY() / 75))){
                    char chosen = 0;
                    switch(p.getType()){
                        case "Queen":   chosen = 'q'; break;
                        case "Rook":    chosen = 'r'; break;
                        case "Bishop":  chosen = 'b'; break;
                        case "Knight":  chosen = 'n'; break;
                        default:
                            break;
                    }

                    if(chosen != 0){
                        this.promoteTo(currentPiece, chosen);
                        Move played = pendingMove.withPromotion(chosen);
                        pendingMove = null;
                        currentPiece = null;
                        promotion = false;
                        this.finishTurn(played);
                    }
                }
            }
        }
    }
    /** swaps a pawn that has reached the back rank for the piece it promoted to
     * @param pawn              the pawn being promoted
     * @param type              'q', 'r', 'b' or 'n'
     */
    private void promoteTo(Piece pawn, char type){
        Piece promoted;

        switch(type){
            case 'r': promoted = new Rook(pawn.getColor(), pawn.getRow(), pawn.getCol()); break;
            case 'b': promoted = new Bishop(pawn.getColor(), pawn.getRow(), pawn.getCol()); break;
            case 'n': promoted = new Knight(pawn.getColor(), pawn.getRow(), pawn.getCol()); break;
            default:  promoted = new Queen(pawn.getColor(), pawn.getRow(), pawn.getCol()); break;
        }

        simPieces.add(promoted);
        simPieces.remove(pawn);
        copyPieces(simPieces, pieces);

        soundEffect.setFile(".//sfx//promote.wav");
        soundEffect.play();
    }
    /**checks if the king is tring to move to a square that would put it in check
     * @param p         the king piece
     */
    private boolean checkedSquare(Piece p){
        if(p instanceof King){
            for(Piece piece : simPieces){
                if(piece != p && piece.getColor() != p.getColor() && piece.isValidMove(p.getRow(), p.getCol())){
                    return true;
                }
            }
        }
        return false;
    }
    /** works out whether the side to move has run out of legal replies, and records
     * checkmate or stalemate accordingly. Checkmate and stalemate are the same
     * question -- "is there any legal move?" -- separated only by whether the king
     * is currently under attack, so both are answered by generating moves rather
     * than by trying to reason about the geometry of the checking piece.
     */
    private void updateGameStatus(){

        boolean inCheck = this.isInCheck(currentColor);
        boolean canStillMove = this.hasLegalMove(currentColor);

        if(!canStillMove){
            if(inCheck){
                checkmate = true;
            } else{
                stalemate = true;
            }
            soundEffect.setFile(".//sfx//game-end.wav");
        } else if(inCheck){
            soundEffect.setFile(".//sfx//move-check.wav");
        }

        if(inCheck){
            Piece king = this.findKing(currentColor);

            if(king != null){
                //a mated king stays lit, so the final position reads as final
                long duration = FLASH_MILLIS;

                if(checkmate){
                    duration = Flash.HOLD;
                }

                this.flashSquare(king.getRow(), king.getCol(), duration);
            }
        }

        soundEffect.play();
    }
    /** returns true when the given colour has at least one legal move available.
     * Every piece is offered every square, and the move is legal only if the board
     * that results is one where that colour's own king is not under attack.
     * @param color         WHITE or BLACK
     */
    private boolean hasLegalMove(int color){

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
    /** asks whether a move is legal without leaving any trace of having asked, so
     * that it is safe to call in a loop over every square of the board
     * @param p             the piece being tested
     * @param toRow         row it would move to
     * @param toCol         column it would move to
     */
    private boolean isLegalMove(Piece p, int toRow, int toCol){

        int saveRow = p.getRow();
        int saveCol = p.getCol();

        boolean legal = this.trySimulate(p, toRow, toCol);

        this.undoSimulation(p, saveRow, saveCol);

        return legal;
    }
    /** puts the board back exactly as it was before a simulation was run
     * @param p             the piece that was being tested
     * @param saveRow       the row it was standing on
     * @param saveCol       the column it was standing on
     */
    private void undoSimulation(Piece p, int saveRow, int saveCol){

        if(castlingPiece != null){
            castlingPiece.setCol(castlingPiece.getPrevCol());
            castlingPiece.setX(castlingPiece.getXBasedOnCol(castlingPiece.getCol()));
            castlingPiece = null;
        }

        p.setRow(saveRow);
        p.setCol(saveCol);

        copyPieces(pieces, simPieces);
    }
    /** returns true when a square is attacked by the opponent of the given king,
     * worked out by standing the king on it and seeing if it would be in check.
     * Used to stop a king castling out of, through, or into an attacked square.
     * @param king          the king that wants to stand there
     * @param row           row being tested
     * @param col           column being tested
     */
    private boolean squareAttacked(Piece king, int row, int col){

        int saveRow = king.getRow();
        int saveCol = king.getCol();

        king.setRow(row);
        king.setCol(col);

        boolean attacked = this.isInCheck(king.getColor());

        king.setRow(saveRow);
        king.setCol(saveCol);

        return attacked;
    }

    /** checks if the king can castle, if it can, updates the board accordingly  */
    private void castlingCheck(Piece p, int toRow, int toCol){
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
    /** moves the piece, simulates what the board will look like before the move is confirmed */
    private void movePiece(){
        //the piece follows the cursor while it is being dragged, which is purely
        //visual; the square it counts as being on comes from its x and y
        currentPiece.setX(mouse.getX() - 50);
        currentPiece.setY(mouse.getY() - 50);

        int toRow = currentPiece.getRowBasedOnX(mouse.getX() - 50);
        int toCol = currentPiece.getColBasedOnY(mouse.getY() - 50);

        validSquare = this.simulateMove(currentPiece, toRow, toCol);
    }
    /** works out what the board would look like if a piece moved to a square, writing
     * the result into simPieces, and reports whether that move is actually legal.
     * Nothing is made permanent here, so a caller is free to throw the result away.
     * Only row and column are touched, never x and y, so that a dragged piece can
     * keep following the cursor while this runs.
     * @param p             the piece being moved
     * @param toRow         row the piece is moving to
     * @param toCol         column the piece is moving to
     * @return              true when the move is legal
     */
    private boolean simulateMove(Piece p, int toRow, int toCol){

        boolean legal = this.trySimulate(p, toRow, toCol);

        if(simulatedCastle){
            soundEffect.setFile(".//sfx//castle.wav");
        } else if(simulatedCapture){
            soundEffect.setFile(".//sfx//capture.wav");
        } else{
            soundEffect.setFile(".//sfx//move-self.wav");
        }

        return legal;
    }
    /** the same simulation as simulateMove but without touching the sound system,
     * so that it is cheap enough to run over every square of the board when
     * generating legal moves. Loading a sound clip allocates an audio line, which
     * a thousand-square scan must not do.
     * @param p             the piece being moved
     * @param toRow         row the piece is moving to
     * @param toCol         column the piece is moving to
     * @return              true when the move is legal
     */
    private boolean trySimulate(Piece p, int toRow, int toCol){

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
                if(p.getColor() == WHITE){
                    if((p.getCol() == p.getPrevCol() + 1 || p.getCol() == p.getPrevCol() - 1) && p.getRow() == p.getPrevRow() - 1 && !p.pieceOnSquare(p.getRow(), p.getCol())){
                        simPieces.remove(p.getTargetPiece());
                        simulatedCapture = true;
                    }
                }
                if(p.getColor() == BLACK){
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

            castlingCheck(p, toRow, toCol);

            if(castlingPiece != null){
                simulatedCastle = true;
            }

            if(!this.checkedSquare(p) && !this.kingCanGetCaptured()){
                return true;
            }
        }

        return false;
    }
    /** plays a move that did not come from the mouse, which is how a chess engine or
     * a network opponent moves. The move goes through exactly the same validation and
     * commit path as a dragged move, so the two cannot drift apart.
     * @param m             the move to play
     * @return              true when the move was legal and has been played
     */
    public boolean applyMove(Move m){

        if(m == null || checkmate || stalemate || promotion){
            return false;
        }

        Piece p = this.pieceAt(m.getFromRow(), m.getFromCol());

        if(p == null || p.getColor() != currentColor){
            return false;
        }

        if(!this.simulateMove(p, m.getToRow(), m.getToCol())){
            this.revertMove(p);
            return false;
        }

        Move played = this.commitMove(p);

        if(this.canPromote(p)){
            char chosen = m.getPromotion();
            if(chosen == 0){
                //a promotion with no piece named defaults to a queen
                chosen = 'q';
            }
            this.promoteTo(p, chosen);
            played = played.withPromotion(chosen);
        }

        this.finishTurn(played);
        return true;
    }
    /** lights a square up so that it fades back to the board colour. Squares off the
     * edge of the board are ignored, because a piece can be dropped outside the
     * window and the square it was dropped on then does not exist.
     * @param row               row of the square to light
     * @param col               column of the square to light
     * @param durationMillis    how long the fade lasts, or Flash.HOLD to stay lit
     */
    private void flashSquare(int row, int col, long durationMillis){

        if(row < 0 || row > 7 || col < 0 || col > 7){
            return;
        }

        flashes.add(new Flash(row, col, durationMillis, FLASH_ALPHA, FLASH_COLOR));
    }
    /** draws every square that is currently lit, dropping the ones that have
     * finished fading. The composite is put back to fully opaque afterwards so
     * that the pieces drawn next are not affected.
     * @param g2            provides the methods to draw with
     */
    private void drawFlashes(Graphics2D g2){

        long now = System.currentTimeMillis();

        for(int i = flashes.size() - 1; i >= 0; i--){
            if(flashes.get(i).isExpiredAt(now)){
                flashes.remove(i);
            }
        }

        for(Flash f : flashes){
            g2.setColor(f.getColor());
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, f.alphaAt(now)));
            g2.fillRect(f.getCol() * TILE, f.getRow() * TILE, TILE, TILE);
        }

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
    }
    /** returns how many squares are currently lit, which lets the effect be tested
     * without having to look at the screen */
    public int getFlashCount(){
        return flashes.size();
    }
    /** returns the piece standing on a square, or null when the square is empty
     * @param row           row being looked at
     * @param col           column being looked at
     */
    private Piece pieceAt(int row, int col){
        for(Piece p : pieces){
            if(p.getRow() == row && p.getCol() == col){
                return p;
            }
        }

        return null;
    }
    /** registers something to be told about every move as it finishes
     * @param observer          the observer to notify, or null to stop notifying
     */
    public void setMoveObserver(MoveObserver observer){
        this.moveObserver = observer;
    }
    /** returns every move played so far, oldest first */
    public ArrayList<Move> getHistory(){
        return history;
    }
    /** returns true when the side to move has been checkmated */
    public boolean isCheckmate(){
        return checkmate;
    }
    /** returns true when the side to move has been stalemated */
    public boolean isStalemate(){
        return stalemate;
    }
    /** returns true when the game has finished one way or the other */
    public boolean isGameOver(){
        return checkmate || stalemate;
    }
    /** returns true when the side to move is currently in check */
    public boolean isCurrentPlayerInCheck(){
        return this.isInCheck(currentColor);
    }
        /** checks if the pawn can promote based on its color */
        private boolean canPromote(){
            return this.canPromote(currentPiece);
        }
        /** checks if the given piece is a pawn that has reached the back rank, and if
         * so builds the menu of pieces it may promote to
         * @param p         the piece that just moved, which may be null
         */
        private boolean canPromote(Piece p){

            if(p instanceof Pawn){
                if((p.getColor() == WHITE && p.getRow() == 0) || (p.getColor() == BLACK && p.getRow() == 7)){
                    promotionPieces.clear();
                    promotionPieces.add(new Queen(p.getColor(), 2, 9));
                    promotionPieces.add(new Rook(p.getColor(), 3, 9));
                    promotionPieces.add(new Bishop(p.getColor(), 4, 9));
                    promotionPieces.add(new Knight(p.getColor(), 5, 9));
                    return true;
                }
            }

            return false;
        }
        /**renders all the images on the screen
         * @param g         provides methods to draw 
         */
    public void paintComponent(Graphics g){
        super.paintComponent(g);
        this.updateViewTransform();

        //everything below is drawn in unscaled board coordinates and scaled up or
        //down as a whole, so a copy of the graphics is used and thrown away after
        Graphics2D g2 = (Graphics2D) g.create();
        try{
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(offsetX, offsetY);
        g2.scale(scale, scale);

        board.draw(g2);

        //lit squares go on top of the board but underneath the pieces, so that a
        //flash reads as a glow behind the piece rather than a tint over it
        this.drawFlashes(g2);

        //pieces
        for(Piece p : simPieces){
            p.draw(g2);
        }
        //paints the square piece is hovered over if its a valid move
        if(currentPiece != null) {
            if(currentPiece.isValidMove(currentPiece.getRow(), currentPiece.getCol()) && !this.checkedSquare(currentPiece) && !kingCanGetCaptured()){
            g2.setColor(Color.GRAY);
            //if the pawn can promote, paint the promotion square yellow
            if(canPromote())
            {
                g2.setColor(Color.YELLOW);
            }
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
            g2.fillRect(currentPiece.getCol()*75, currentPiece.getRow()*75, 75, 75);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
        currentPiece.draw(g2);
            }


        if(promotion){
           for(Piece p : promotionPieces){
           
                if(p instanceof Bishop){
                    p.draw(g2);
                }
                if(p instanceof Queen){
                    p.draw(g2);
                    
                }
                if(p instanceof Rook){
                    p.draw(g2);
                }
                if(p instanceof Knight){
                    p.draw(g2);
                }

        }
    }
}
        } finally{
            g2.dispose();
        }
    }
    /** game loop */
    @Override
    public void actionPerformed(ActionEvent e) {
        this.updateViewTransform();
        this.update();
        this.repaint();


    }
    /** return the pieces */
    public static ArrayList<Piece> getPieces(){
        return simPieces;
    }
    public static int getCurrentColor() {
        return currentColor;
    }
}

