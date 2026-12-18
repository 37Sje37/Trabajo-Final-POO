
import game.Game;
import game.save.GameSaveManager;

public class Main {

    public static void main(String[] args) {
        Game game = new Game(new GameSaveManager());
        game.start();
    }
}
