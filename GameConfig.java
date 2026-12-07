/** who is playing which colour, and how hard the bot tries. Chosen once when the game
 * starts and then left alone.
 *
 * @author Dayanandh Saravanan
 */
public class GameConfig {

    /** two people sharing the mouse, which is how the game has always worked */
    public static final int HUMAN_VS_HUMAN = 0;
    /** one person against the bot */
    public static final int HUMAN_VS_BOT = 1;
    /** the bot against itself, which is useful for watching it play */
    public static final int BOT_VS_BOT = 2;

    /** which of the three modes this game is */
    private final int mode;
    /** the colour the person at the mouse plays, when there is one */
    private final int humanColor;
    /** how hard the bot tries, when there is one */
    private final Difficulty difficulty;

    /** sets a game up
     * @param mode              one of the three modes
     * @param humanColor        the colour the person plays
     * @param difficulty        how hard the bot tries
     */
    public GameConfig(int mode, int humanColor, Difficulty difficulty){
        this.mode = mode;
        this.humanColor = humanColor;
        this.difficulty = difficulty;
    }

    /** two people at one board */
    public static GameConfig humanVsHuman(){
        return new GameConfig(HUMAN_VS_HUMAN, GamePanel.WHITE, Difficulty.CLUB);
    }

    /** one person against the bot
     * @param humanColor        the colour the person plays
     * @param difficulty        how hard the bot tries
     */
    public static GameConfig humanVsBot(int humanColor, Difficulty difficulty){
        return new GameConfig(HUMAN_VS_BOT, humanColor, difficulty);
    }

    /** the bot against itself
     * @param difficulty        how hard both sides try
     */
    public static GameConfig botVsBot(Difficulty difficulty){
        return new GameConfig(BOT_VS_BOT, GamePanel.WHITE, difficulty);
    }

    /** returns true when there is a bot in this game at all */
    public boolean hasBot(){
        return mode != HUMAN_VS_HUMAN;
    }

    /** returns true when the given colour is played by the bot
     * @param color         WHITE or BLACK
     */
    public boolean isBotTurn(int color){
        if(mode == BOT_VS_BOT){
            return true;
        }
        if(mode == HUMAN_VS_BOT){
            return color != humanColor;
        }

        return false;
    }

    /** returns true when the given colour is played by the person at the mouse
     * @param color         WHITE or BLACK
     */
    public boolean isHumanTurn(int color){
        return !this.isBotTurn(color);
    }

    /** returns the colour the person plays */
    public int getHumanColor(){
        return humanColor;
    }

    /** returns how hard the bot tries */
    public Difficulty getDifficulty(){
        return difficulty;
    }
}
