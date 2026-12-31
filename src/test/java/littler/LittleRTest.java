package littler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests whole commands through {@link LittleR#converse(String)}, including what reaches the save file.
 */
public class LittleRTest {

    @TempDir
    Path tempDir;

    private Path file;

    @BeforeEach
    public void setUp() {
        file = tempDir.resolve("data.txt");
    }

    private LittleR start() {
        return new LittleR(file.toString());
    }

    @Test
    public void converse_commandsThatChangeNothing_leaveSaveFileUntouched() throws IOException {
        String original = "T | 0 | a\nthis line is damaged\n";
        Files.writeString(file, original);

        LittleR littleR = start();
        for (String input : List.of("list", "stats", "help", "find a", "on 6-8-2026", "sort /by name /order a",
                "bye", "nonsense", "mark 99", "undo")) {
            littleR.converse(input);
            assertEquals(original, Files.readString(file), input + " should not write to the save file");
        }
    }

    @Test
    public void converse_changes_areStillThereAfterRestart() {
        LittleR littleR = start();
        littleR.converse("todo buy a | b");
        littleR.converse("deadline x | y /by 6-8-2026");
        littleR.converse("mark 1");

        String afterRestart = start().converse("list");

        assertTrue(afterRestart.contains("1. [T][X] buy a | b"));
        assertTrue(afterRestart.contains("2. [D][ ] x | y (due: 2026-08-06)"));
    }

    @Test
    public void converse_undo_isSaved() {
        LittleR littleR = start();
        littleR.converse("todo a");
        littleR.converse("delete 1");
        littleR.converse("undo");

        assertTrue(start().converse("list").contains("[T][ ] a"));
    }

    @Test
    public void converse_findThenDelete_deletesTheTaskShown() {
        LittleR littleR = start();
        littleR.converse("todo buy milk");
        littleR.converse("todo read book");
        littleR.converse("todo return book");

        assertEquals("Here are the matching tasks in your list:\n2. [T][ ] read book\n3. [T][ ] return book\n",
                littleR.converse("find book"));

        littleR.converse("delete 3");
        assertEquals("Tasks in your list:\n1. [T][ ] buy milk\n2. [T][ ] read book\n", littleR.converse("list"));
    }

    @Test
    public void converse_on_showsNumbersFromFullList() {
        LittleR littleR = start();
        littleR.converse("todo buy milk");
        littleR.converse("deadline essay /by 6-8-2026");
        littleR.converse("deadline slides /by 7-8-2026");
        littleR.converse("deadline report /by 6-8-2026");

        assertEquals("Tasks on 2026-08-06:\n2. [D][ ] essay (due: 2026-08-06)\n4. [D][ ] report (due: 2026-08-06)\n",
                littleR.converse("on 6-8-2026"));
        assertEquals("Tasks on 2026-08-09:\nNo tasks found on this date.", littleR.converse("on 9-8-2026"));
    }

    @Test
    public void converse_sort_showsNumbersFromFullListForEveryField() {
        LittleR littleR = start();
        littleR.converse("deadline b /by 8-8-2026");
        littleR.converse("deadline c /by 7-8-2026");
        littleR.converse("deadline a /by 6-8-2026");
        littleR.converse("tag 1 y");
        littleR.converse("tag 2 z");
        littleR.converse("tag 3 x");
        littleR.converse("priority 1 medium");
        littleR.converse("priority 2 high");
        littleR.converse("priority 3 low");

        String a = "3. [D][ ] a (due: 2026-08-06) [low] #x\n";
        String b = "1. [D][ ] b (due: 2026-08-08) [medium] #y\n";
        String c = "2. [D][ ] c (due: 2026-08-07) [high] #z\n";
        String header = "Tasks in sorted order:\n";
        assertEquals(header + a + b + c, littleR.converse("sort /by name /order a"));
        assertEquals(header + a + c + b, littleR.converse("sort /by date /order a"));
        assertEquals(header + c + b + a, littleR.converse("sort /by priority /order d"));
        assertEquals(header + c + b + a, littleR.converse("sort /by tag /order d"));
    }

    @Test
    public void converse_findWithIdenticalTasks_givesEachItsOwnNumber() {
        LittleR littleR = start();
        littleR.converse("todo other");
        littleR.converse("todo same");
        littleR.converse("todo same");

        assertEquals("Here are the matching tasks in your list:\n2. [T][ ] same\n3. [T][ ] same\n",
                littleR.converse("find same"));
    }

    @Test
    public void getStartupWarning_damagedFile_warnsUntilNextSaveAndKeepsBackup() throws IOException {
        Files.writeString(file, "T | 0 | a\nthis line is damaged\n");

        LittleR littleR = start();
        assertTrue(littleR.getStartupWarning().startsWith("Error: 1 line(s)"));
        littleR.converse("todo b");

        assertEquals("", start().getStartupWarning());
        assertTrue(Files.readString(tempDir.resolve("data.txt.backup1")).contains("this line is damaged"));
    }

    @Test
    public void converse_afterFailedSave_nextCommandSavesAgain() throws IOException {
        LittleR littleR = start();
        Files.createDirectory(file); // a directory in the way makes saving fail
        assertTrue(littleR.converse("todo a").contains("Could not save"));

        Files.delete(file);
        littleR.converse("list");

        assertTrue(start().converse("list").contains("[T][ ] a"));
    }

    @Test
    public void converse_saveFileCannotBeRead_warnsAndReportsUnsavedChange() throws IOException {
        Files.createDirectory(file); // reading a directory as a file always fails

        LittleR littleR = start();

        assertFalse(littleR.getStartupWarning().isEmpty());
        assertTrue(littleR.converse("todo a").contains("Could not save"));
    }
}
