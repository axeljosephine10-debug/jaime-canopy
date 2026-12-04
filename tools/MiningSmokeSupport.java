import com.mygame.MonkeyGame;
import java.lang.reflect.Method;

/** Advances the game's real held-mining path in fixed frame-sized steps. */
final class MiningSmokeSupport {
    private MiningSmokeSupport() {
    }

    static void mine(MonkeyGame game) throws Exception {
        Method update = MonkeyGame.class.getDeclaredMethod("updateMining", float.class);
        update.setAccessible(true);
        game.onAction("use", true, 0);
        for (int i = 0; i < 16; i++) update.invoke(game, .05f);
        game.onAction("use", false, 0);
    }
}
