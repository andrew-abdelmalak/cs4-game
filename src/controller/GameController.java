package controller;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import engine.ConsoleMain;
import engine.Game;
import exceptions.GameActionException;
import model.characters.Character;
import model.characters.Direction;
import model.characters.Explorer;
import model.characters.Fighter;
import model.characters.Hero;
import model.characters.Medic;
import model.characters.Zombie;
import model.world.Cell;
import model.world.CharacterCell;

/**
 * Headless controller wrapping {@link Game} state, turn progression, validation,
 * event logging, and listener notifications for UI frontends.
 */
public class GameController {

    /** High-level lifecycle phases of a match. */
    public enum Phase {
        PICK_HERO,
        PLAYING,
        WON,
        LOST
    }

    /** Observer notified whenever observable controller or game state changes. */
    public interface Listener {
        void changed();
    }

    private final String heroesCsvPath;
    private final List<Listener> listeners = new ArrayList<Listener>();
    private final List<String> log = new ArrayList<String>();

    private Phase phase = Phase.PICK_HERO;
    private Hero selected;
    private int turn = 1;

    public GameController(String heroesCsvPath) {
        this.heroesCsvPath = heroesCsvPath;
    }

    public void addListener(Listener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void newGame() throws Exception {
        ConsoleMain.resetGameState();
        Game.loadHeroes(heroesCsvPath);
        phase = Phase.PICK_HERO;
        selected = null;
        turn = 1;
        log.clear();
        notifyListeners();
    }

    public List<Hero> startingChoices() {
        return Collections.unmodifiableList(new ArrayList<Hero>(Game.availableHeroes));
    }

    public void start(Hero h) {
        if (phase != Phase.PICK_HERO || h == null || !Game.availableHeroes.contains(h)) {
            return;
        }
        Game.startGame(h);
        selected = h;
        phase = Phase.PLAYING;
        turn = 1;
        appendLog("Game started with " + h.getName() + ".");
        refreshEndState();
        notifyListeners();
    }

    public Phase phase() {
        return phase;
    }

    public Hero selected() {
        return selected;
    }

    public List<Hero> heroes() {
        return Collections.unmodifiableList(new ArrayList<Hero>(Game.heroes));
    }

    public void select(Hero hero) {
        if (phase != Phase.PLAYING || hero == null || !Game.heroes.contains(hero)) {
            return;
        }
        selected = hero;
        notifyListeners();
    }

    public Cell cell(int x, int y) {
        if (x < 0 || x >= Game.MAP_SIZE || y < 0 || y >= Game.MAP_SIZE) {
            return null;
        }
        return Game.map[x][y];
    }

    public Zombie target() {
        if (selected == null) {
            return null;
        }
        Character t = selected.getTarget();
        if (t instanceof Zombie && Game.zombies.contains(t)) {
            return (Zombie) t;
        }
        return null;
    }

    /** Returns the selected hero's current living target (zombie or ally hero), or null. */
    public Character currentTarget() {
        if (selected == null) {
            return null;
        }
        Character t = selected.getTarget();
        if (t instanceof Zombie && Game.zombies.contains(t)) {
            return t;
        }
        if (t instanceof Hero && Game.heroes.contains(t)) {
            return t;
        }
        return null;
    }

    public int turn() {
        return turn;
    }

    public List<String> log() {
        return Collections.unmodifiableList(new ArrayList<String>(log));
    }

    public int vaccinesOnMap() {
        return Game.getVaccinesMapCount();
    }

    public int vaccinesHeld() {
        return Game.getVaccineInventoryCount();
    }

    public int zombieCount() {
        return Game.zombies.size();
    }

    public boolean move(Direction dir) {
        if (!ensureCanAct()) {
            return false;
        }
        if (dir == null) {
            appendLog("Move failed: direction is required.");
            finishAction();
            return false;
        }
        Hero actor = selected;
        int hpBefore = actor.getCurrentHp();
        int vaccinesBefore = actor.getVaccineInventory().size();
        int suppliesBefore = actor.getSupplyInventory().size();

        try {
            actor.move(dir);
        } catch (GameActionException e) {
            appendLog(actor.getName() + " cannot move " + dir.name().toLowerCase() + ": " + e.getMessage());
            finishAction();
            return false;
        }

        StringBuilder msg = new StringBuilder();
        msg.append(actor.getName()).append(" moved ").append(dir.name().toLowerCase()).append('.');
        if (actor.getVaccineInventory().size() > vaccinesBefore) {
            msg.append(" Picked up a vaccine.");
        }
        if (actor.getSupplyInventory().size() > suppliesBefore) {
            msg.append(" Picked up a supply.");
        }
        if (actor.getCurrentHp() < hpBefore) {
            msg.append(" Trap! -").append(hpBefore - actor.getCurrentHp()).append(" HP.");
        }
        if (!Game.heroes.contains(actor)) {
            msg.append(' ').append(actor.getName()).append(" died.");
        } else if (actor.getTarget() != null && !isTargetStillInRange(actor, actor.getTarget())) {
            actor.setTarget(null);
        }
        appendLog(msg.toString());
        finishAction();
        return true;
    }

    public boolean setTarget(Character target) {
        if (!ensureCanAct()) {
            return false;
        }
        if (target == null) {
            appendLog("Cannot target an empty cell.");
            finishAction();
            return false;
        }
        if (target instanceof Zombie) {
            if (Game.zombies.contains(target) && isStrictlyAdjacent(selected, target)) {
                selected.setTarget(target);
                appendLog(selected.getName() + " targeted " + target.getName() + ".");
                finishAction();
                return true;
            }
            appendLog(target.getName() + " is out of range for " + selected.getName() + ".");
            finishAction();
            return false;
        }
        if (target instanceof Hero) {
            if (!(selected instanceof Medic)) {
                appendLog("Only a Medic can target a hero.");
                finishAction();
                return false;
            }
            if (Game.heroes.contains(target) && isAdjacentOrSelf(selected, target)) {
                selected.setTarget(target);
                appendLog(selected.getName() + " targeted " + target.getName() + " for healing.");
                finishAction();
                return true;
            }
            appendLog(target.getName() + " is too far for " + selected.getName() + " to heal.");
            finishAction();
            return false;
        }
        appendLog("Invalid target.");
        finishAction();
        return false;
    }

    public boolean attack() {
        if (!ensureCanAct()) {
            return false;
        }
        if (!resolveZombieTarget()) {
            return false;
        }
        Hero actor = selected;
        Zombie victim = target();
        int heroHpBefore = actor.getCurrentHp();
        int zombieHpBefore = (victim != null) ? victim.getCurrentHp() : 0;
        String zombieName = (victim != null) ? victim.getName() : "target";

        try {
            actor.attack();
        } catch (GameActionException e) {
            appendLog(actor.getName() + " attack failed: " + e.getMessage());
            finishAction();
            return false;
        }

        StringBuilder msg = new StringBuilder();
        if (victim != null && !Game.zombies.contains(victim)) {
            actor.setTarget(null);
            msg.append(actor.getName()).append(" killed ").append(zombieName).append('.');
        } else if (victim != null) {
            msg.append(actor.getName()).append(" attacked ").append(zombieName)
                    .append(" (").append(zombieHpBefore).append("->").append(victim.getCurrentHp()).append(" HP).");
        } else {
            msg.append(actor.getName()).append(" attacked.");
        }
        if (actor.getCurrentHp() < heroHpBefore) {
            msg.append(" Counter-attack: -").append(heroHpBefore - actor.getCurrentHp()).append(" HP.");
        }
        if (!Game.heroes.contains(actor)) {
            msg.append(' ').append(actor.getName()).append(" died.");
        }
        appendLog(msg.toString());
        finishAction();
        return true;
    }

    public boolean cure() {
        if (!ensureCanAct()) {
            return false;
        }
        if (!resolveZombieTarget()) {
            return false;
        }
        Hero actor = selected;
        Zombie victim = target();
        String zombieName = (victim != null) ? victim.getName() : "target";
        int heroesBefore = Game.heroes.size();

        try {
            actor.cure();
        } catch (GameActionException e) {
            appendLog(actor.getName() + " cure failed: " + e.getMessage());
            finishAction();
            return false;
        }

        actor.setTarget(null);
        Hero recruited = (Game.heroes.size() > heroesBefore) ? Game.heroes.get(Game.heroes.size() - 1) : null;
        if (recruited != null) {
            appendLog(actor.getName() + " cured " + zombieName + ": " + recruited.getName() + " joined the squad.");
        } else {
            appendLog(actor.getName() + " cured " + zombieName + ".");
        }
        finishAction();
        return true;
    }

    public boolean special() {
        if (!ensureCanAct()) {
            return false;
        }
        Hero actor = selected;
        if (actor instanceof Medic) {
            Character current = actor.getTarget();
            if (current == null || (current instanceof Hero && !Game.heroes.contains(current))) {
                actor.setTarget(actor);
            }
        }
        Character targetBefore = actor.getTarget();
        int targetHpBefore = (targetBefore != null) ? targetBefore.getCurrentHp() : 0;

        try {
            actor.useSpecial();
        } catch (GameActionException e) {
            appendLog(actor.getName() + " special failed: " + e.getMessage());
            finishAction();
            return false;
        }

        if (actor instanceof Medic && targetBefore != null) {
            String targetName = (targetBefore == actor) ? "self" : targetBefore.getName();
            int healed = targetBefore.getCurrentHp() - targetHpBefore;
            appendLog(actor.getName() + " healed " + targetName + " (+" + healed + " HP, now "
                    + targetBefore.getCurrentHp() + "/" + targetBefore.getMaxHp() + ").");
        } else if (actor instanceof Fighter) {
            appendLog(actor.getName() + " activated Fighter special (free attacks this turn).");
        } else if (actor instanceof Explorer) {
            appendLog(actor.getName() + " revealed the entire map for this turn.");
        } else {
            appendLog(actor.getName() + " used special action.");
        }
        finishAction();
        return true;
    }

    public boolean endTurn() {
        if (!ensureCanAct()) {
            return false;
        }
        Map<Hero, Integer> hpBefore = new LinkedHashMap<Hero, Integer>();
        for (Hero h : Game.heroes) {
            hpBefore.put(h, Integer.valueOf(h.getCurrentHp()));
        }
        int endedTurn = turn;

        try {
            Game.endTurn();
        } catch (GameActionException e) {
            appendLog("End turn failed: " + e.getMessage());
            finishAction();
            return false;
        }

        turn++;
        StringBuilder msg = new StringBuilder("Turn ").append(endedTurn).append(" ended.");
        List<String> heroEvents = new ArrayList<String>();
        for (Map.Entry<Hero, Integer> entry : hpBefore.entrySet()) {
            Hero h = entry.getKey();
            int before = entry.getValue().intValue();
            if (!Game.heroes.contains(h)) {
                heroEvents.add(h.getName() + " died");
            } else if (h.getCurrentHp() < before) {
                heroEvents.add(h.getName() + " -" + (before - h.getCurrentHp()) + " HP");
            }
        }
        if (!heroEvents.isEmpty()) {
            msg.append(' ').append(String.join(", ", heroEvents)).append('.');
        }
        msg.append(" Zombies: ").append(Game.zombies.size()).append('.');
        appendLog(msg.toString());
        finishAction();
        return true;
    }

    private boolean ensureCanAct() {
        if (phase != Phase.PLAYING) {
            return false;
        }
        if (selected == null || !Game.heroes.contains(selected)) {
            selected = Game.heroes.isEmpty() ? null : Game.heroes.get(0);
        }
        if (selected == null) {
            refreshEndState();
            notifyListeners();
            return false;
        }
        return true;
    }

    private boolean resolveZombieTarget() {
        Zombie current = target();
        if (current != null && isStrictlyAdjacent(selected, current)) {
            return true;
        }
        List<Zombie> adjacent = findAdjacentZombies(selected);
        if (adjacent.size() == 1) {
            selected.setTarget(adjacent.get(0));
            return true;
        }
        if (adjacent.size() > 1) {
            appendLog("Pick a target first.");
            finishAction();
            return false;
        }
        selected.setTarget(null);
        return true;
    }

    private void finishAction() {
        if (selected != null && !Game.heroes.contains(selected)) {
            selected = Game.heroes.isEmpty() ? null : Game.heroes.get(0);
        }
        if (selected != null && selected.getTarget() != null) {
            Character t = selected.getTarget();
            boolean alive = (t instanceof Zombie && Game.zombies.contains(t))
                    || (t instanceof Hero && Game.heroes.contains(t));
            if (!alive) {
                selected.setTarget(null);
            }
        }
        refreshEndState();
        notifyListeners();
    }

    private void refreshEndState() {
        if (phase != Phase.PLAYING) {
            return;
        }
        if (Game.checkWin()) {
            phase = Phase.WON;
            appendLog("Victory! 5 survivors live and no vaccines remain.");
        } else if (Game.checkGameOver()) {
            phase = Phase.LOST;
            appendLog("Game over.");
        }
    }

    private void appendLog(String line) {
        log.add(line);
    }

    private void notifyListeners() {
        List<Listener> snapshot = new ArrayList<Listener>(listeners);
        for (Listener listener : snapshot) {
            listener.changed();
        }
    }

    private static List<Zombie> findAdjacentZombies(Hero hero) {
        List<Zombie> result = new ArrayList<Zombie>();
        Point loc = hero.getLocation();
        if (loc == null) {
            return result;
        }
        for (Cell cell : Game.getAdjacentCells(loc.x, loc.y)) {
            if (cell instanceof CharacterCell) {
                Character ch = ((CharacterCell) cell).getCharacter();
                if (ch instanceof Zombie && Game.zombies.contains(ch)) {
                    result.add((Zombie) ch);
                }
            }
        }
        return result;
    }

    private static boolean isTargetStillInRange(Hero hero, Character target) {
        if (target instanceof Zombie) {
            return Game.zombies.contains(target) && isStrictlyAdjacent(hero, target);
        }
        if (target instanceof Hero && hero instanceof Medic) {
            return Game.heroes.contains(target) && isAdjacentOrSelf(hero, target);
        }
        return false;
    }

    private static boolean isStrictlyAdjacent(Character a, Character b) {
        Point pa = a.getLocation();
        Point pb = b.getLocation();
        if (pa == null || pb == null) {
            return false;
        }
        int dx = Math.abs(pa.x - pb.x);
        int dy = Math.abs(pa.y - pb.y);
        return Math.max(dx, dy) == 1;
    }

    private static boolean isAdjacentOrSelf(Character a, Character b) {
        Point pa = a.getLocation();
        Point pb = b.getLocation();
        if (pa == null || pb == null) {
            return false;
        }
        int dx = Math.abs(pa.x - pb.x);
        int dy = Math.abs(pa.y - pb.y);
        return Math.max(dx, dy) <= 1;
    }
}
