package web;

import java.awt.Point;
import java.util.ArrayList;

import org.teavm.jso.JSExport;

import engine.Game;
import exceptions.GameActionException;
import exceptions.InvalidTargetException;
import exceptions.MovementException;
import exceptions.NoAvailableResourcesException;
import exceptions.NotEnoughActionsException;
import model.characters.Character;
import model.characters.Direction;
import model.characters.Explorer;
import model.characters.Fighter;
import model.characters.Hero;
import model.characters.Medic;
import model.characters.Zombie;
import model.collectibles.Supply;
import model.collectibles.Vaccine;
import model.world.Cell;
import model.world.CharacterCell;
import model.world.CollectibleCell;
import model.world.TrapCell;

/**
 * Browser-facing adapter for the unchanged game engine.
 *
 * <p>The adapter supplies the nine rows from {@code heroes.csv}, exposes a
 * small JSON state boundary, and delegates every action to the repository's
 * {@link Game}, {@link Hero}, and {@link Zombie} methods. TeaVM compiles this
 * class and the engine classes reachable from it into the browser module.</p>
 */
public final class GameAdapter {
    private static final String[] HERO_NAMES = {
        "Joel Miller", "Ellie Williams", "Tess", "Riley Abel", "Tommy Miller",
        "Bill", "David", "Henry Burell", "Andrew Beda"
    };
    private static final String[] HERO_TYPES = {
        "FIGH", "MED", "EXP", "EXP", "EXP", "MED", "FIGH", "MED", "EXP"
    };
    private static final int[] HERO_HP = { 140, 110, 80, 90, 95, 100, 150, 105, 3 };
    private static final int[] HERO_ACTIONS = { 5, 6, 6, 5, 5, 7, 4, 6, 1 };
    private static final int[] HERO_ATTACK = { 30, 15, 20, 25, 25, 10, 35, 15, 99 };

    private static Hero activeHero;
    private static int turn;
    private static boolean started;
    private static String message = "";

    private GameAdapter() {
    }

    /** Starts the adapter when the generated module is loaded as an application. */
    public static void main(String[] args) {
        start(0);
    }

    /** Starts a fresh engine game with a row from {@code heroes.csv}. */
    @JSExport
    public static String start(int heroIndex) {
        resetEngineState();
        int chosenIndex = heroIndex;
        if (chosenIndex < 0 || chosenIndex >= HERO_NAMES.length) {
            chosenIndex = 0;
        }

        activeHero = Game.availableHeroes.get(chosenIndex);
        Game.startGame(activeHero);
        turn = 1;
        started = true;
        message = "Game.startGame(" + activeHero.getName() + ") created the real 15 x 15 board.";
        return stateJson();
    }

    /** Returns the current engine state as JSON for the page renderer. */
    @JSExport
    public static String state() {
        if (!started) {
            return start(0);
        }
        return stateJson();
    }

    /** Selects one of the living heroes as the active actor. */
    @JSExport
    public static String selectHero(int heroIndex) {
        if (!started) {
            return start(0);
        }
        if (heroIndex < 0 || heroIndex >= Game.heroes.size()) {
            message = "There is no living hero at index " + heroIndex + ".";
            return stateJson();
        }
        activeHero = Game.heroes.get(heroIndex);
        message = activeHero.getName() + " is now active.";
        return stateJson();
    }

    /** Sets an engine target from a board coordinate without spending AP. */
    @JSExport
    public static String targetAt(int row, int column) {
        if (!started) {
            return start(0);
        }
        if (!inside(row, column)) {
            message = "Invalid target coordinate.";
            return stateJson();
        }
        Cell cell = Game.map[row][column];
        if (cell instanceof CharacterCell) {
            Character target = ((CharacterCell) cell).getCharacter();
            if (target != null) {
                activeHero.setTarget(target);
                message = activeHero.getName() + " targeted " + target.getName() + ".";
                return stateJson();
            }
        }
        message = "That cell has no character to target.";
        return stateJson();
    }

    /** Applies one action through the real engine and returns the new state. */
    @JSExport
    public static String act(String action) {
        if (!started) {
            return start(0);
        }
        normalizeActiveHero();
        String command = action == null ? "" : action.toUpperCase();
        try {
            switch (command) {
                case "UP":
                    activeHero.move(Direction.UP);
                    message = activeHero.getName() + " moved UP.";
                    break;
                case "DOWN":
                    activeHero.move(Direction.DOWN);
                    message = activeHero.getName() + " moved DOWN.";
                    break;
                case "LEFT":
                    activeHero.move(Direction.LEFT);
                    message = activeHero.getName() + " moved LEFT.";
                    break;
                case "RIGHT":
                    activeHero.move(Direction.RIGHT);
                    message = activeHero.getName() + " moved RIGHT.";
                    break;
                case "ATTACK":
                    activeHero.attack();
                    message = activeHero.getName() + " called attack() on " + activeHero.getTarget().getName() + ".";
                    break;
                case "CURE":
                    activeHero.cure();
                    message = activeHero.getName() + " called cure() and recruited a hero.";
                    break;
                case "SPECIAL":
                    activeHero.useSpecial();
                    message = activeHero.getName() + " called useSpecial().";
                    break;
                case "END":
                    Game.endTurn();
                    turn++;
                    message = "Game.endTurn() resolved zombies and refreshed the living heroes.";
                    break;
                default:
                    message = "Unknown action: " + command;
                    break;
            }
        } catch (GameActionException exception) {
            message = exceptionName(exception) + ": " + exception.getMessage();
        }
        normalizeActiveHero();
        return stateJson();
    }

    private static void resetEngineState() {
        Game.availableHeroes = new ArrayList<Hero>();
        Game.heroes = new ArrayList<Hero>();
        Game.zombies = new ArrayList<Zombie>(10);
        Game.map = new Cell[Game.MAP_SIZE][Game.MAP_SIZE];
        for (int i = 0; i < HERO_NAMES.length; i++) {
            Game.availableHeroes.add(createHero(i));
        }
        activeHero = null;
        turn = 0;
        started = false;
        message = "";
    }

    private static Hero createHero(int index) {
        switch (HERO_TYPES[index]) {
            case "MED":
                return new Medic(HERO_NAMES[index], HERO_HP[index], HERO_ATTACK[index], HERO_ACTIONS[index]);
            case "FIGH":
                return new Fighter(HERO_NAMES[index], HERO_HP[index], HERO_ATTACK[index], HERO_ACTIONS[index]);
            default:
                return new Explorer(HERO_NAMES[index], HERO_HP[index], HERO_ATTACK[index], HERO_ACTIONS[index]);
        }
    }

    private static void normalizeActiveHero() {
        if (activeHero == null || !Game.heroes.contains(activeHero)) {
            activeHero = Game.heroes.isEmpty() ? null : Game.heroes.get(0);
        }
    }

    private static boolean inside(int row, int column) {
        return row >= 0 && row < Game.MAP_SIZE && column >= 0 && column < Game.MAP_SIZE;
    }

    private static String stateJson() {
        StringBuilder json = new StringBuilder(18000);
        json.append('{').append("\"started\":").append(started);
        appendNumber(json, "turn", turn);
        appendNumber(json, "active", activeHero == null ? -1 : Game.heroes.indexOf(activeHero));
        appendNumber(json, "zombies", Game.zombies.size());
        appendNumber(json, "vaccines", Game.getVaccinesMapCount());
        appendNumber(json, "supplies", supplyMapCount());
        appendNumber(json, "inventoryVaccines", Game.getVaccineInventoryCount());
        appendNumber(json, "inventorySupplies", supplyInventoryCount());
        appendBoolean(json, "win", started && Game.checkWin());
        appendBoolean(json, "over", started && Game.checkGameOver());
        appendString(json, "message", message);

        json.append(",\"heroes\":[");
        for (int i = 0; i < Game.heroes.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            Hero hero = Game.heroes.get(i);
            Point location = hero.getLocation();
            json.append('{');
            appendString(json, "name", hero.getName());
            appendString(json, "className", className(hero));
            appendNumber(json, "x", location == null ? -1 : location.x);
            appendNumber(json, "y", location == null ? -1 : location.y);
            appendNumber(json, "hp", hero.getCurrentHp());
            appendNumber(json, "maxHp", hero.getMaxHp());
            appendNumber(json, "ap", hero.getActionsAvailable());
            appendNumber(json, "maxAp", hero.getMaxActions());
            appendNumber(json, "vaccines", hero.getVaccineInventory().size());
            appendNumber(json, "supplies", hero.getSupplyInventory().size());
            json.append('}');
        }
        json.append(']');

        json.append(",\"cells\":[");
        boolean firstCell = true;
        for (int row = 0; row < Game.MAP_SIZE; row++) {
            for (int column = 0; column < Game.MAP_SIZE; column++) {
                if (!firstCell) {
                    json.append(',');
                }
                firstCell = false;
                Cell cell = Game.map[row][column];
                json.append('{');
                appendNumber(json, "x", row);
                appendNumber(json, "y", column);
                appendBoolean(json, "visible", cell != null && cell.isVisible());
                appendString(json, "kind", kind(cell));
                json.append('}');
            }
        }
        json.append(']');
        json.append('}');
        return json.toString();
    }

    private static String kind(Cell cell) {
        if (cell instanceof CharacterCell) {
            Character character = ((CharacterCell) cell).getCharacter();
            if (character instanceof Hero) {
                return "H";
            }
            if (character instanceof Zombie) {
                return "Z";
            }
            return ".";
        }
        if (cell instanceof CollectibleCell) {
            if (((CollectibleCell) cell).getCollectible() instanceof Vaccine) {
                return "V";
            }
            if (((CollectibleCell) cell).getCollectible() instanceof Supply) {
                return "S";
            }
        }
        if (cell instanceof TrapCell) {
            return "T";
        }
        return ".";
    }

    private static String className(Hero hero) {
        if (hero instanceof Fighter) {
            return "Fighter";
        }
        if (hero instanceof Medic) {
            return "Medic";
        }
        return "Explorer";
    }

    private static String exceptionName(GameActionException exception) {
        if (exception instanceof MovementException) {
            return "MovementException";
        }
        if (exception instanceof InvalidTargetException) {
            return "InvalidTargetException";
        }
        if (exception instanceof NoAvailableResourcesException) {
            return "NoAvailableResourcesException";
        }
        if (exception instanceof NotEnoughActionsException) {
            return "NotEnoughActionsException";
        }
        return "GameActionException";
    }

    private static int supplyMapCount() {
        int count = 0;
        for (int row = 0; row < Game.MAP_SIZE; row++) {
            for (int column = 0; column < Game.MAP_SIZE; column++) {
                Cell cell = Game.map[row][column];
                if (cell instanceof CollectibleCell
                        && ((CollectibleCell) cell).getCollectible() instanceof Supply) {
                    count++;
                }
            }
        }
        return count;
    }

    private static int supplyInventoryCount() {
        int count = 0;
        for (Hero hero : Game.heroes) {
            count += hero.getSupplyInventory().size();
        }
        return count;
    }

    private static void appendString(StringBuilder json, String key, String value) {
        json.append(',').append('"').append(key).append('"').append(':').append('"');
        json.append(escape(value));
        json.append('"');
    }

    private static void appendNumber(StringBuilder json, String key, int value) {
        json.append(',').append('"').append(key).append('"').append(':').append(value);
    }

    private static void appendBoolean(StringBuilder json, String key, boolean value) {
        json.append(',').append('"').append(key).append('"').append(':').append(value);
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder escaped = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character == '\\' || character == '"') {
                escaped.append('\\');
            }
            if (character == '\n') {
                escaped.append("\\n");
            } else if (character == '\r') {
                escaped.append("\\r");
            } else {
                escaped.append(character);
            }
        }
        return escaped.toString();
    }
}
