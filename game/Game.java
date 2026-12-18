package game;

import game.save.GameSaveManager;
import game.save.GameSaveService;

public class Game {
    private final GameEngine engine;

    public Game() {
        this(new GameSaveManager());
    }

    public Game(GameSaveService saveManager) {
        this.engine = new GameEngine(saveManager);
    }

    public void start() {
        engine.start();
    }
}
