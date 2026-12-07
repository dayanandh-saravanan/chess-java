/** a square that lights up and then fades back to the board colour underneath it.
 *
 * A flash only knows where it is and how far through its fade it has got; the
 * game loop already repaints about sixty times a second, so nothing here needs a
 * timer of its own. The fade is measured against the wall clock rather than
 * counted in frames, so it lasts the same length of time even if frames are
 * dropped.
 *
 * @author Dayanandh Saravanan
 */
import java.awt.Color;

public class Flash {

    /** a duration meaning the square stays lit and never fades */
    public static final long HOLD = -1;

    /** row of the square being lit */
    private final int row;
    /** column of the square being lit */
    private final int col;
    /** the colour the square is lit with */
    private final Color color;
    /** the moment the flash began, in milliseconds */
    private final long startMillis;
    /** how long the flash takes to fade, in milliseconds, or HOLD to stay lit */
    private final long durationMillis;
    /** how opaque the square is at the very start of the flash */
    private final float peakAlpha;

    /** starts a flash now
     * @param row               row of the square
     * @param col               column of the square
     * @param durationMillis    how long the fade lasts, or HOLD to stay lit
     * @param peakAlpha         opacity at the start of the flash, from 0 to 1
     * @param color             the colour to light the square with
     */
    public Flash(int row, int col, long durationMillis, float peakAlpha, Color color){
        this(row, col, System.currentTimeMillis(), durationMillis, peakAlpha, color);
    }

    /** starts a flash at a given moment, which lets the fade be tested without
     * having to wait for real time to pass
     * @param row               row of the square
     * @param col               column of the square
     * @param startMillis       the moment the flash begins
     * @param durationMillis    how long the fade lasts, or HOLD to stay lit
     * @param peakAlpha         opacity at the start of the flash, from 0 to 1
     * @param color             the colour to light the square with
     */
    public Flash(int row, int col, long startMillis, long durationMillis, float peakAlpha, Color color){
        this.row = row;
        this.col = col;
        this.startMillis = startMillis;
        this.durationMillis = durationMillis;
        this.peakAlpha = peakAlpha;
        this.color = color;
    }

    /** how opaque the square should be drawn at a given moment. The fade eases out,
     * so the square lights up sharply and then trails away, which reads better than
     * a straight line from full to nothing.
     * @param nowMillis         the moment being drawn
     */
    public float alphaAt(long nowMillis){

        if(durationMillis == HOLD){
            return peakAlpha;
        }

        long elapsed = nowMillis - startMillis;

        if(elapsed <= 0){
            return peakAlpha;
        }

        if(elapsed >= durationMillis){
            return 0f;
        }

        float remaining = 1f - (elapsed / (float) durationMillis);
        float alpha = peakAlpha * remaining * remaining;

        if(alpha < 0f){
            return 0f;
        }
        if(alpha > 1f){
            return 1f;
        }

        return alpha;
    }

    /** how opaque the square should be drawn right now */
    public float alpha(){
        return this.alphaAt(System.currentTimeMillis());
    }

    /** returns true when the flash has finished fading at the given moment
     * @param nowMillis         the moment being checked
     */
    public boolean isExpiredAt(long nowMillis){
        if(durationMillis == HOLD){
            return false;
        }

        return nowMillis - startMillis >= durationMillis;
    }

    /** returns true when the flash has finished fading */
    public boolean isExpired(){
        return this.isExpiredAt(System.currentTimeMillis());
    }

    /** returns the row of the square being lit */
    public int getRow(){
        return row;
    }

    /** returns the column of the square being lit */
    public int getCol(){
        return col;
    }

    /** returns the colour the square is lit with */
    public Color getColor(){
        return color;
    }
}
