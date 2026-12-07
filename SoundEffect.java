/** allows for sound effects to be added to the game
 * @author Dayanidi Saravanan
 * 6/1/2024
 * */ 
import java.io.File;
import java.util.HashMap;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

public class SoundEffect {

    /** Every sound file that has been loaded, kept so that each one is only ever
     * opened once. An open clip holds on to a native audio line and the thread that
     * drives it, so opening a fresh clip each time a sound is chosen would leak one
     * thread per call. setFile is called on every tick of the game loop while a
     * piece is being dragged, which is thousands of calls in a single game, so the
     * clips have to be reused rather than reopened.
     * A file that cannot be loaded is remembered as null so it is not retried. */
    private static final HashMap<String, Clip> loaded = new HashMap<String, Clip>();

    /** Sound effect file */
    Clip clip;

    /** reads the file name and sets it to the sound effect file
     * 
     * @param fileName              must be a .wav file
     */
    public void setFile(String fileName){

        if(loaded.containsKey(fileName)){
            clip = loaded.get(fileName);
            return;
        }

        try{
            File file = new File(fileName);
            AudioInputStream sound = AudioSystem.getAudioInputStream(file);
            Clip opened = AudioSystem.getClip();
            opened.open(sound);
            sound.close();

            loaded.put(fileName, opened);
            clip = opened;
        } catch(Exception e){
            //the file is missing or the machine has no audio, so give up on it
            //quietly and do not try to load it again
            loaded.put(fileName, null);
            clip = null;
        }
    }
    /** plays the sound effect */
    public void play(){
        if(clip == null){
            return;
        }

        //stopping a clip that is still playing blocks until the audio line drains,
        //which costs about fifty milliseconds and would stutter the game loop when
        //moves arrive faster than a sound lasts. Letting the sound finish instead
        //costs nothing, and moves are far enough apart in a real game that the clip
        //has almost always finished by the time the next one is played.
        if(clip.isRunning()){
            return;
        }

        clip.setFramePosition(0);
        clip.start();
    }
}
