package tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.awt.Point;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Before;
import org.junit.Test;

import controller.GameController;
import engine.ConsoleMain;
import engine.Game;
import model.characters.Direction;
import model.characters.Hero;
import model.characters.Medic;
import model.characters.Zombie;
import model.collectibles.Supply;
import model.collectibles.Vaccine;
import model.world.CharacterCell;
import model.world.CollectibleCell;
import model.world.TrapCell;

/**
 * Headless JUnit 4 tests for {@link GameController}.
 */
public class GameControllerTest {
    private static final String HEROES_CSV = "heroes.csv";

    private GameController controller;

    @Before
    public void setUp() throws Exception {
        ConsoleMain.resetGameState();
        Field zombiesCountField = Zombie.class.getDeclaredField("ZOMBIES_COUNT");
        zombiesCountField.setAccessible(true);
        zombiesCountField.setInt(null, 0);
        controller = new GameController(HEROES_CSV);
    }

    private Hero startWithFirstHeroCleanBoard() throws Exception {
        controller.newGame();
        Hero starter = controller.startingChoices().get(0);
        controller.start(starter);
        clearBoardForHeroes(true);
        return starter;
    }

    private void clearBoardForHeroes(boolean keepReserveVaccine) {
        Game.zombies.clear();
        for (int i = 0; i < Game.MAP_SIZE; i++) {
            for (int j = 0; j < Game.MAP_SIZE; j++) {
                Game.map[i][j] = new CharacterCell(null);
            }
        }
        for (Hero h : Game.heroes) {
            Point p = h.getLocation();
            CharacterCell cell = new CharacterCell(h);
            cell.setVisible(true);
            Game.map[p.x][p.y] = cell;
        }
        if (keepReserveVaccine) {
            Game.map[Game.MAP_SIZE - 1][Game.MAP_SIZE - 1] = new CollectibleCell(new Vaccine());
        }
    }

    private Zombie placeZombie(int x, int y) {
        Zombie z = new Zombie();
        z.setLocation(new Point(x, y));
        CharacterCell cell = new CharacterCell(z);
        cell.setVisible(true);
        Game.map[x][y] = cell;
        Game.zombies.add(z);
        return z;
    }

    @Test
    public void testNewGameGivesNineChoicesAndPickHeroPhase() throws Exception {
        controller.newGame();
        assertEquals(GameController.Phase.PICK_HERO, controller.phase());
        assertEquals(9, controller.startingChoices().size());
        assertNull(controller.selected());
        assertEquals(1, controller.turn());
        assertTrue(controller.log().isEmpty());
    }

    @Test
    public void testStartSelectsHeroPlacesAtOriginAndEntersPlaying() throws Exception {
        controller.newGame();
        Hero starter = controller.startingChoices().get(0);
        controller.start(starter);

        assertEquals(GameController.Phase.PLAYING, controller.phase());
        assertSame(starter, controller.selected());
        assertEquals(new Point(0, 0), starter.getLocation());
        assertEquals(1, controller.heroes().size());
        assertEquals(5, controller.vaccinesOnMap());
        assertEquals(0, controller.vaccinesHeld());
        assertEquals(10, controller.zombieCount());
        assertEquals(1, controller.log().size());
        assertTrue(controller.log().get(0).contains(starter.getName()));
    }

    @Test
    public void testActionsRejectedBeforeStart() throws Exception {
        controller.newGame();
        Zombie z = new Zombie();
        assertFalse(controller.move(Direction.UP));
        assertFalse(controller.attack());
        assertFalse(controller.cure());
        assertFalse(controller.special());
        assertFalse(controller.endTurn());
        assertFalse(controller.setTarget(z));
        assertEquals(GameController.Phase.PICK_HERO, controller.phase());
        assertTrue(controller.log().isEmpty());
    }

    @Test
    public void testMoveOutOfBoundsReturnsFalseAndLogs() throws Exception {
        Hero hero = startWithFirstHeroCleanBoard();
        int apBefore = hero.getActionsAvailable();
        int logBefore = controller.log().size();

        assertFalse(controller.move(Direction.DOWN));
        assertEquals(apBefore, hero.getActionsAvailable());
        assertEquals(new Point(0, 0), hero.getLocation());
        assertEquals(logBefore + 1, controller.log().size());
    }

    @Test
    public void testSuccessfulMoveSpendsOneAp() throws Exception {
        Hero hero = startWithFirstHeroCleanBoard();
        int apBefore = hero.getActionsAvailable();

        assertTrue(controller.move(Direction.UP));
        assertEquals(new Point(1, 0), hero.getLocation());
        assertEquals(apBefore - 1, hero.getActionsAvailable());
        assertTrue(controller.log().get(controller.log().size() - 1).contains("moved up"));
    }

    @Test
    public void testMoveLogsVaccineAndSupplyPickups() throws Exception {
        Hero hero = startWithFirstHeroCleanBoard();
        Game.map[1][0] = new CollectibleCell(new Vaccine());
        Game.map[2][0] = new CollectibleCell(new Supply());

        assertTrue(controller.move(Direction.UP));
        assertEquals(1, controller.vaccinesHeld());
        assertTrue(controller.log().get(controller.log().size() - 1).contains("Picked up a vaccine"));

        assertTrue(controller.move(Direction.UP));
        assertEquals(1, hero.getSupplyInventory().size());
        assertTrue(controller.log().get(controller.log().size() - 1).contains("Picked up a supply"));
    }

    @Test
    public void testMoveOntoTrapLogsTrapDamage() throws Exception {
        Hero hero = startWithFirstHeroCleanBoard();
        TrapCell trap = new TrapCell();
        int damage = trap.getTrapDamage();
        Game.map[1][0] = trap;
        int hpBefore = hero.getCurrentHp();

        assertTrue(controller.move(Direction.UP));
        assertEquals(hpBefore - damage, hero.getCurrentHp());
        assertTrue(controller.log().get(controller.log().size() - 1).contains("Trap! -" + damage + " HP"));
    }

    @Test
    public void testEndTurnIncrementsTurnRestoresApAndClearsTarget() throws Exception {
        Hero hero = startWithFirstHeroCleanBoard();
        Zombie z = placeZombie(0, 1);
        assertTrue(controller.setTarget(z));
        assertSame(z, controller.target());

        assertTrue(controller.move(Direction.UP));
        assertEquals(hero.getMaxActions() - 1, hero.getActionsAvailable());

        assertTrue(controller.endTurn());
        assertEquals(2, controller.turn());
        assertEquals(hero.getMaxActions(), hero.getActionsAvailable());
        assertNull(controller.target());
        assertTrue(controller.log().get(controller.log().size() - 1).contains("Turn 1 ended"));
    }

    @Test
    public void testAttackWithNoAdjacentZombieReturnsFalse() throws Exception {
        startWithFirstHeroCleanBoard();
        int logBefore = controller.log().size();

        assertFalse(controller.attack());
        assertEquals(logBefore + 1, controller.log().size());
    }

    @Test
    public void testAttackAutoTargetsSingleAdjacentZombieAndReducesHp() throws Exception {
        Hero hero = startWithFirstHeroCleanBoard();
        Zombie z = placeZombie(0, 1);
        int zombieHpBefore = z.getCurrentHp();

        assertNull(controller.target());
        assertTrue(controller.attack());
        assertEquals(zombieHpBefore - hero.getAttackDmg(), z.getCurrentHp());
    }

    @Test
    public void testAttackWithMultipleAdjacentZombiesRequiresTarget() throws Exception {
        startWithFirstHeroCleanBoard();
        Zombie z1 = placeZombie(0, 1);
        placeZombie(1, 0);

        assertFalse(controller.attack());
        assertTrue(controller.log().get(controller.log().size() - 1).contains("Pick a target first"));

        assertTrue(controller.setTarget(z1));
        assertSame(z1, controller.target());
        assertTrue(controller.attack());
    }

    @Test
    public void testSetTargetRejectsFarZombieAndAcceptsDiagonalAdjacent() throws Exception {
        startWithFirstHeroCleanBoard();
        Zombie far = placeZombie(5, 5);
        Zombie diag = placeZombie(1, 1);

        assertFalse(controller.setTarget(far));
        assertNull(controller.target());
        assertTrue(controller.setTarget(diag));
        assertSame(diag, controller.target());
    }

    @Test
    public void testCureWithVaccineRecruitsHeroAndClearsTarget() throws Exception {
        Hero hero = startWithFirstHeroCleanBoard();
        placeZombie(0, 1);
        hero.getVaccineInventory().add(new Vaccine());

        assertTrue(controller.cure());
        assertEquals(2, controller.heroes().size());
        assertEquals(0, controller.vaccinesHeld());
        assertNull(controller.target());
        assertTrue(controller.log().get(controller.log().size() - 1).contains("cured"));
    }

    @Test
    public void testSpecialForMedicDefaultsToSelfHeal() throws Exception {
        controller.newGame();
        Hero medic = null;
        for (Hero h : controller.startingChoices()) {
            if (h instanceof Medic) {
                medic = h;
                break;
            }
        }
        assertNotNull(medic);
        controller.start(medic);
        clearBoardForHeroes(true);

        medic.setCurrentHp(50);
        medic.getSupplyInventory().add(new Supply());
        medic.setTarget(null);

        assertTrue(controller.special());
        assertEquals(medic.getMaxHp(), medic.getCurrentHp());
        assertTrue(medic.getSupplyInventory().isEmpty());
        assertTrue(controller.log().get(controller.log().size() - 1).contains("healed self"));
    }

    @Test
    public void testWinDetectionTransitionsToWonPhase() throws Exception {
        Hero h1 = startWithFirstHeroCleanBoard();
        clearBoardForHeroes(false);

        for (int i = 0; i < 3; i++) {
            Hero extra = Game.availableHeroes.remove(0);
            extra.setLocation(new Point(0, i + 2));
            Game.heroes.add(extra);
            Game.map[0][i + 2] = new CharacterCell(extra);
        }
        placeZombie(0, 1);
        h1.getVaccineInventory().add(new Vaccine());

        assertTrue(controller.cure());
        assertEquals(5, controller.heroes().size());
        assertEquals(GameController.Phase.WON, controller.phase());
        assertFalse(controller.move(Direction.UP));
    }

    @Test
    public void testLoseDetectionWhenHeroDiesOnTrapTransitionsToLostPhase() throws Exception {
        controller.newGame();
        Hero fragile = null;
        for (Hero h : controller.startingChoices()) {
            if ("Andrew Beda".equals(h.getName())) {
                fragile = h;
                break;
            }
        }
        assertNotNull(fragile);
        controller.start(fragile);
        clearBoardForHeroes(true);

        Game.map[1][0] = new TrapCell();
        assertTrue(controller.move(Direction.UP));
        assertEquals(GameController.Phase.LOST, controller.phase());
        assertTrue(controller.heroes().isEmpty());
        assertFalse(controller.endTurn());
    }

    @Test
    public void testLoseDetectionAfterExternalHeroDeathTransitionsToLostPhase() throws Exception {
        Hero hero = startWithFirstHeroCleanBoard();
        hero.setCurrentHp(0);
        hero.onCharacterDeath();

        assertFalse(controller.move(Direction.UP));
        assertEquals(GameController.Phase.LOST, controller.phase());
    }

    @Test
    public void testListenerNotifiedOncePerActionAndLogIsAppendOnly() throws Exception {
        Hero hero = startWithFirstHeroCleanBoard();
        Zombie z = placeZombie(0, 1);
        hero.getVaccineInventory().add(new Vaccine());

        AtomicInteger notifications = new AtomicInteger(0);
        controller.addListener(notifications::incrementAndGet);

        List<String> snapshot = new ArrayList<String>(controller.log());

        assertTrue(controller.setTarget(z));
        assertEquals(1, notifications.get());
        assertLogExtended(snapshot, controller.log());
        snapshot = new ArrayList<String>(controller.log());

        assertTrue(controller.attack());
        assertEquals(2, notifications.get());
        assertLogExtended(snapshot, controller.log());
        snapshot = new ArrayList<String>(controller.log());

        assertTrue(controller.cure());
        assertEquals(3, notifications.get());
        assertLogExtended(snapshot, controller.log());
        snapshot = new ArrayList<String>(controller.log());

        assertTrue(controller.move(Direction.UP));
        assertEquals(4, notifications.get());
        assertLogExtended(snapshot, controller.log());
        snapshot = new ArrayList<String>(controller.log());

        assertTrue(controller.endTurn());
        assertEquals(5, notifications.get());
        assertLogExtended(snapshot, controller.log());

        try {
            controller.log().add("tamper");
            fail("Expected log() to return an unmodifiable list");
        } catch (UnsupportedOperationException expected) {
            // Expected behavior.
        }
    }

    private static void assertLogExtended(List<String> previous, List<String> current) {
        assertTrue(current.size() > previous.size());
        for (int i = 0; i < previous.size(); i++) {
            assertEquals(previous.get(i), current.get(i));
        }
    }
}
