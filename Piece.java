/**represents each piece in the game
 * @author dayanandh saravanan
 * 5/11/2024
 */
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;

import javax.imageio.ImageIO;

public class Piece {

    /** Every piece image that has been decoded, kept so that building a piece is a
     * map lookup rather than a file read and a PNG decode. Nothing ever draws into
     * these images, so a single decode is safely shared by every piece using it.
     * Without this, canPromote rebuilds four pieces from paintComponent on every
     * frame a pawn sits on the back rank, and a search that promotes would decode a
     * PNG at every node it looked at. */
    private static final HashMap<String, BufferedImage> loaded = new HashMap<String, BufferedImage>();

    /**image of piece */
    private BufferedImage image;
    /** row location of piece */
    private int row;
    /**column location of piece */
    private int col;
    /**previous row of piece */
    private int prevRow;
    /**previous column of piece */
    private int prevCol;
    /**x-coordinate of piece */
    private int x;
    /**y-coordinate of piece */
    private int y;
    /** color of piece (white or black) */
    private int color;
    /**piece that can be captured */
    private Piece targetPiece;
    /** sees if a piece has moved at least once */
    private boolean hasMoved = false;
    /** checks if a pawn has moved two squares */
    private boolean jumpedTwo;
    /** the position this piece stands in. Every rule this piece knows is answered by
     * looking at the other pieces on that board, so a piece that belongs to no
     * position cannot be asked anything. */
    private Position owner;
   

    public Piece(int color, int row, int col){

        this.color = color;
        this.row = row;
        this.col = col;
        prevCol = col;
        prevRow = row;

        x = getXBasedOnCol(col);
        y = getYBasedOnRow(row);
    }

    /** builds a piece standing exactly where another one stands, for copying a whole
     * board. The image is shared rather than decoded again, because nothing ever
     * draws into it.
     *
     * Two fields are deliberately left out. The target piece is scratch state left
     * behind by the last rule question, and copying it would leave this piece holding
     * a reference to a piece in the *other* board's list -- which would quietly
     * un-capture en passant victims. The owner is left out because a piece belongs to
     * whichever position it is added to.
     *
     * @param other         the piece being copied
     */
    protected Piece(Piece other){
        this.image = other.image;
        this.row = other.row;
        this.col = other.col;
        this.prevRow = other.prevRow;
        this.prevCol = other.prevCol;
        this.x = other.x;
        this.y = other.y;
        this.color = other.color;
        this.hasMoved = other.hasMoved;
        this.jumpedTwo = other.jumpedTwo;
    }
    /** returns an identical piece of the same kind, belonging to no board yet.
     * Every kind of piece overrides this; a piece that did not would come back as a
     * plain Piece whose isValidMove always says no, so this fails loudly instead.
     */
    public Piece copy(){
        throw new UnsupportedOperationException(this.getClass().getName() + " cannot be copied");
    }
    /** tells this piece which board it stands on
     * @param owner         the position the piece belongs to
     */
    public void setOwner(Position owner){
        this.owner = owner;
    }
    /** returns the position this piece stands in */
    public Position getOwner(){
        return owner;
    }
    /** the pieces this piece can see, which is its position's active list.
     * Failing loudly here matters: a piece with no position that quietly saw an
     * empty board would make every illegal move look legal.
     */
    protected java.util.ArrayList<Piece> board(){
        if(owner == null){
            throw new IllegalStateException("piece is not on any board: " + this.getType());
        }

        return owner.getActive();
    }
    /** creates and image for the piece
     * @param imagePath         file name of the piece
     */
    public BufferedImage getImage(String imagePath){

        if(loaded.containsKey(imagePath)){
            image = loaded.get(imagePath);
            return image;
        }

        URL imageUrl = getClass().getResource(imagePath + ".png");

        try {
            image = ImageIO.read(imageUrl);
        } catch (IOException e) {
            e.printStackTrace();
        }

        //an image that could not be read is remembered as null so that it is not
        //retried once per piece for the rest of the game
        loaded.put(imagePath, image);

        return image;
    }
    /** returns the captured piece or null if a piece has not been captured
     * @param newRow            row at which the current piece has moved
     * @param newCol            column at which the current piece has moved
     * @return p                returns the captured piece
     */
    public Piece capturedPiece(int newRow, int newCol){
        for(Piece p : this.board()){
            if(p.getRow() == newRow && p.getCol() == newCol && p != this){
                targetPiece = p;
                return p;
            }
        }

        return null;
    }

    /** returns true if there is a piece on the square the current piece is moving to
     * @param newRow            row at which the current piece has moved
     * @param newCol            column at which the current piece has moved
    */
    public boolean pieceOnSquare(int newRow, int newCol){
            for(Piece p : this.board()){
                    if(p.getRow() == newRow && p.getCol() == newCol && p != this){
                        targetPiece = p;
                        return true;
                    }
            
        }
    return false;
}
    /**determines if a piece is moving on a straight line
     * @param newRow            row at which the current piece has moved
     * @param newCol            column at which the current piece has moved
     */
    public boolean pieceOnStraightLine(int newRow, int newCol){

        for(int i = this.getPrevCol() - 1; i > newCol; i--){
            for(Piece p : this.board()){
                if(p.getCol() == i && p.getRow() == newRow){
                    targetPiece = p;
                    return true;
                }
            }
        }
        for(int i = this.getPrevCol() + 1; i < newCol; i++){
            for(Piece p : this.board()){
                if(p.getCol() == i && p.getRow() == newRow){
                    targetPiece = p;
                    return true;
                }
            }
        }

        for(int i = this.getPrevRow() - 1; i > newRow; i--){
            for(Piece p : this.board()){
                if(p.getRow() == i && p.getCol() == newCol){
                    targetPiece = p;
                    return true;
                }
            }
        }
        for(int i = this.getPrevRow() + 1; i < newRow; i++){
            for(Piece p : this.board()){
                if(p.getRow() == i && p.getCol() == newCol){
                    targetPiece = p;
                    return true;
                }
            }
        }
    return false;
    }
    /**determines if a piece is moving on a diagonal line
     * @param newRow            row at which the current piece has moved
     * @param newCol            column at which the current piece has moved
     */
    public boolean pieceOnDiagonalLine(int newRow, int newCol) {
    
    if(newRow < this.getPrevRow()){
         for(int j = this.getPrevCol() - 1; j > newCol; j--){
                for(Piece p : this.board()){
                    if(p.getRow() == this.getPrevRow() - Math.abs((j - this.getPrevCol())) && p.getCol() == j){
                        targetPiece = p;
                        return true;
                    }
                }
            }


            for(int j = this.getPrevCol() + 1; j < newCol; j++){
                for(Piece p : this.board()){
                    if(p.getRow() == this.getPrevRow() - Math.abs((j - this.getPrevCol())) && p.getCol() == j){
                        targetPiece = p;
                        return true;
                    }
                }
            }
    }

    if(newRow > this.getPrevRow()){

        for(int j = this.getPrevCol() - 1; j > newCol; j--){
            for(Piece p : this.board()){
                if(p.getRow() == this.getPrevRow() + Math.abs((j - this.getPrevCol())) && p.getCol() == j){
                    targetPiece = p;
                    return true;
                }
            }
        }

        for(int j = this.getPrevCol() + 1; j < newCol; j++){
            for(Piece p : this.board()){
                if(p.getRow() == this.getPrevRow() + Math.abs((j - this.getPrevCol())) && p.getCol() == j){
                    targetPiece = p;
                    return true;
                }
            }
        }
    }

        return false;
    }
    /**returns x-coordinate of piece */
    public int getX(){
        return x;
    }
    /**returns y-coordinate of piece */
    public int getY(){
        return y;
    }
    /**retirns the x given the column
     * @param col           column number piece is on
     */
    public int getXBasedOnCol(int col){
        return col * 75;
    }
    /**returns the y based on the row
     * @param row           row number piece is on
     */
    public int getYBasedOnRow(int row){
        return row * 75;
    }
    /**returns color of piece */
    public int getColor(){
        return color;
    }
    /**returns row of piece */
    public int getRow(){
        return row;
    }
    /**returns column of piece */
    public int getCol(){
        return col;
    }
    /**returns previous row of piece */
    public int getPrevRow(){
        return prevRow;
    }
    /**returns previous column of piece */
    public int getPrevCol(){
        return prevCol;
    }
    /**determines the row based on x-coordinate
     * @param x             x-coordinate
     */
    public int getRowBasedOnX(int x){
        return ((y + 38)/75);
    }
    /**determines the column based on the y-ccordinate
     * @param y             y-coordinate
     */
    public int getColBasedOnY(int y){
        return ((x + 38)/75);
    }
    /** returns true if a piece has moved at least once */
    public boolean hasMoved(){
        return hasMoved;
    }
    /**returns target piece */
    public Piece getTargetPiece(){
        return targetPiece;
    }
    /** sets target piece */
    public void setTargetPiece(Piece p){
        targetPiece = p;
    }
    /**sets x-coordinate */
    public void setX(int x){
        this.x = x;
    }
    /**sets y-coordinate */
    public void setY(int y){
        this.y = y;
    }
    /**sets the row */
    public void setRow(int row){
        this.row = row;
    }
    /**sets the column */
    public void setCol(int col){
        this.col = col;
    }
    /**draws the piece
     * @param g2        allows the method draw image to be called
     */
    public void draw(Graphics2D g2) {
        g2.drawImage(image, x, y, 75, 75, null);
    }
    /**updates the piece */
    public void update() {

        if(this instanceof Pawn){
            if(Math.abs(row - prevRow) == 2){
                this.setJumpedTwo(true);
            }
        }

        hasMoved = true;
        x = getXBasedOnCol(col);
        y = getYBasedOnRow(row);
        prevRow = getRowBasedOnX(x);
        prevCol = getColBasedOnY(y);
        
    }
    /**logic for is valid move is created in each specific piece's class
     * @param newRow            row at which the current piece has moved
     * @param newCol            column at which the current piece has moved
    */
    public boolean isValidMove(int newRow, int newCol){
        return false;
    }
    /**determines if the piece is still within the board
     * @param newRow            row at which the current piece has moved
     * @param newCol            column at which the current piece has moved
     */
    public boolean isOnBoard(int newRow, int newCol){
        if((newRow <  0 || newRow > 7) || (newCol < 0 || newCol > 7)){
            return false;
        }
        return true;
    }
    /**sets the previous column
     * @param col           previous column
     */
    public void setPrevCol(int col) {
        this.prevCol = col;
    }
    /**determines if a pawn has jumped two squares
     * @param b             true if a pawn has jumped two and false otherwise
     */
    public void setJumpedTwo(boolean b){
        this.jumpedTwo = b;
    }
    /**returns true if a pawn has jumped two and false otherwise */
    public boolean getJumpedTwo(){
        return jumpedTwo;
    }
    /**returns what specific piece it is */
    public String getType() {
        if(this instanceof Bishop){
            return "Bishop";
        }

        if(this instanceof Rook){
            return "Rook";
        }

        if(this instanceof Knight){
            return "Knight";
        }
        if(this instanceof Queen){
            return "Queen";
        }
        if(this instanceof King){
            return "King";
        }
        return "Pawn";
    }






}
