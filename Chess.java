/** the main class
 * @author Dayanidi Saravanan
 * 5/11/2024
 * */ 
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Toolkit;

import javax.swing.JFrame;

public class Chess{

    public static void main(String[] args) {
        
        JFrame frame =  new JFrame("Chess Board");
        frame.setResizable(true);

        GamePanel board = new GamePanel();
        frame.add(board);

        //size the window around the board's natural size, then allow it to be
        //shrunk to half of that before the squares get too small to click
        frame.pack();
        frame.setMinimumSize(new Dimension(frame.getWidth() / 2, frame.getHeight() / 2));
        frame.setLocationRelativeTo(null);

        frame.setVisible(true);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }
}

