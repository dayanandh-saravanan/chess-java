/** asks, once, who is playing and how hard the bot should try.
 *
 * There is deliberately no way to change any of this later: the game has no way to
 * start a fresh board part way through, so an answer given here lasts until the window
 * is closed.
 *
 * @author Dayanandh Saravanan
 */
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

public class StartupDialog {

    /** asks how the game should be set up, and returns two people sharing the mouse if
     * the question cannot be asked or the player does not answer it */
    public static GameConfig ask(){

        //the tests run without a screen, where putting a dialog up throws. Falling back
        //to the game's original behaviour keeps every one of them working untouched.
        if(GraphicsEnvironment.isHeadless()){
            return GameConfig.humanVsHuman();
        }

        JComboBox<String> modeBox = new JComboBox<String>(new String[]{
            "Two players", "Play against the bot", "Watch the bot play itself"});
        JComboBox<Difficulty> levelBox = new JComboBox<Difficulty>(Difficulty.values());
        JComboBox<String> colorBox = new JComboBox<String>(new String[]{"White", "Black"});

        levelBox.setSelectedItem(Difficulty.CASUAL);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Game"));
        form.add(modeBox);
        form.add(new JLabel("Bot difficulty"));
        form.add(levelBox);
        form.add(new JLabel("You play"));
        form.add(colorBox);

        int answer = JOptionPane.showConfirmDialog(null, form, "New game",
                                                   JOptionPane.OK_CANCEL_OPTION,
                                                   JOptionPane.PLAIN_MESSAGE);

        if(answer != JOptionPane.OK_OPTION){
            return GameConfig.humanVsHuman();
        }

        int mode = modeBox.getSelectedIndex();
        Difficulty level = (Difficulty) levelBox.getSelectedItem();

        if(mode == GameConfig.HUMAN_VS_BOT){
            int humanColor = GamePanel.WHITE;

            if(colorBox.getSelectedIndex() == 1){
                humanColor = GamePanel.BLACK;
            }

            return GameConfig.humanVsBot(humanColor, level);
        }

        if(mode == GameConfig.BOT_VS_BOT){
            return GameConfig.botVsBot(level);
        }

        return GameConfig.humanVsHuman();
    }
}
