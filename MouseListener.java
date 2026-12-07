/**creates a class that allows the user to interact using the mouse
 * @author dayanidi saravanan
 * 5/12/2024
 */

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class MouseListener extends MouseAdapter{
    
        /** if mouse is pressed or not */
        private boolean pressed;
        /** x-coordinate of the mouse, in unscaled board coordinates */
        private int x;
        /** y-coordinate of the mouse, in unscaled board coordinates */
        private int y;
        /** how much the board is currently scaled up or down on screen */
        private double scale = 1.0;
        /** how far the scaled board is inset from the left edge of the panel */
        private int offsetX;
        /** how far the scaled board is inset from the top edge of the panel */
        private int offsetY;

        /** tells the listener how the board is currently drawn so that raw screen
         * coordinates can be converted back into board coordinates
         * @param scale             the current scale factor of the board
         * @param offsetX           the current left inset of the board
         * @param offsetY           the current top inset of the board
         */
        public void setViewTransform(double scale, int offsetX, int offsetY){
            this.scale = scale;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
        }

        /** converts a raw screen x-coordinate into a board x-coordinate
         * @param screenX           x-coordinate as reported by the mouse event
         */
        private int toBoardX(int screenX){
            return (int)((screenX - offsetX) / scale);
        }

        /** converts a raw screen y-coordinate into a board y-coordinate
         * @param screenY           y-coordinate as reported by the mouse event
         */
        private int toBoardY(int screenY){
            return (int)((screenY - offsetY) / scale);
        }

        /** set pressed to true if mouse has been clicked
         * @param e             triggered when the mouse is pressed
         */
        @Override
        public void mousePressed(MouseEvent e){
            pressed = true;
        }

        /** set pressed to false on release of the mouse
         * @param e         triggers when the mouse is released
         */
        @Override
        public void mouseReleased(MouseEvent e){
            pressed = false;
        }

        /** set pressed to false on release of the mouse
         * @param e         triggers when the mouse is dragged
         */
        @Override
        public void mouseDragged(MouseEvent e){
            x = toBoardX(e.getX());
            y = toBoardY(e.getY());
        }

        /** set pressed to false on release of the mouse
         * @param e         triggers when the mouse has moved
         */
        @Override
        public void mouseMoved(MouseEvent e){
            x = toBoardX(e.getX());
            y = toBoardY(e.getY());
        }

        /** returns the x-coordinate of the mouse cursor */
        public int getX(){
            return x;
        }

        /**returns the y-coordinate of the mouse cursor */
        public int getY(){
            return y;
        }

        /** true if mouse is pressed and false if otherwise */
        public boolean isPressed(){
            return pressed;
        }
}
