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
