package littler.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import littler.datetime.StringDateTimeConverter;
import littler.exception.LittleRException;
import littler.task.Deadline;
import littler.task.Event;
import littler.task.Task;
import littler.task.Todo;
import littler.task.attribute.PriorityLevel;

public class StorageTest {

    @TempDir
    Path tempDir;

    // ---- load: missing file ----

    @Test
    public void load_fileDoesNotExist_returnsEmptyList() throws LittleRException {
        Storage storage = new Storage(tempDir.resolve("nonexistent.txt").toString());
        ArrayList<Task> loaded = storage.load();
        assertTrue(loaded.isEmpty());
    }

    // ---- save + load: round trip ----

    @Test
    public void saveThenLoad_todoTask_roundTripsCorrectly() throws LittleRException {
        Storage storage = new Storage(tempDir.resolve("data.txt").toString());
        ArrayList<Task> original = new ArrayList<>();
        original.add(new Todo("read book"));

        storage.save(original);
        ArrayList<Task> loaded = storage.load();

        assertEquals(1, loaded.size());
        assertEquals(original.get(0).toString(), loaded.get(0).toString());
    }

    @Test
    public void saveThenLoad_deadlineTask_roundTripsCorrectly() throws LittleRException {
        Storage storage = new Storage(tempDir.resolve("data.txt").toString());
        ArrayList<Task> original = new ArrayList<>();
        original.add(new Deadline("return book", StringDateTimeConverter.parse("2-12-2019 1800")));

        storage.save(original);
        ArrayList<Task> loaded = storage.load();

        assertEquals(1, loaded.size());
        assertEquals(original.get(0).toString(), loaded.get(0).toString());
    }

    @Test
    public void saveThenLoad_eventTask_roundTripsCorrectly() throws LittleRException {
        Storage storage = new Storage(tempDir.resolve("data.txt").toString());
        ArrayList<Task> original = new ArrayList<>();
        original.add(new Event("meeting",
            StringDateTimeConverter.parse("6-8-2026 1400"),
            StringDateTimeConverter.parse("6-8-2026 1600")));

        storage.save(original);
        ArrayList<Task> loaded = storage.load();

        assertEquals(1, loaded.size());
        assertEquals(original.get(0).toString(), loaded.get(0).toString());
    }

    @Test
    public void saveThenLoad_markedTask_preservesMarkedState() throws LittleRException {
        Storage storage = new Storage(tempDir.resolve("data.txt").toString());
        Todo task = new Todo("read book");
        task.mark();
        ArrayList<Task> original = new ArrayList<>();
        original.add(task);

        storage.save(original);
        ArrayList<Task> loaded = storage.load();

        assertTrue(loaded.get(0).toString().contains("[X]"));
    }

    @Test
    public void saveThenLoad_multipleTasksMixedTypes_preservesOrderAndContent() throws LittleRException {
        Storage storage = new Storage(tempDir.resolve("data.txt").toString());
        ArrayList<Task> original = new ArrayList<>();
        original.add(new Todo("first"));
        original.add(new Deadline("second", StringDateTimeConverter.parse("2-12-2019")));
        original.add(new Event("third",
            StringDateTimeConverter.parse("6-8-2026"),
            StringDateTimeConverter.parse("7-8-2026")));

        storage.save(original);
        ArrayList<Task> loaded = storage.load();

        assertEquals(3, loaded.size());
        for (int i = 0; i < original.size(); i++) {
            assertEquals(original.get(i).toString(), loaded.get(i).toString());
        }
    }

    @Test
    public void saveThenLoad_taskWithPriority_preservesPriority() throws LittleRException {
        // Priority is a Category C extension — verify it survives a storage round-trip.
        Storage storage = new Storage(tempDir.resolve("data.txt").toString());
        Todo task = new Todo("important task");
        task.setPriority(PriorityLevel.HIGH);
        ArrayList<Task> original = new ArrayList<>();
        original.add(task);

        storage.save(original);
        ArrayList<Task> loaded = storage.load();

        assertEquals(PriorityLevel.HIGH, loaded.get(0).getPriority());
    }

    @Test
    public void saveThenLoad_taskWithTags_preservesTags() throws LittleRException {
        // Tags are a Category C extension — verify they survive a storage round-trip.
        Storage storage = new Storage(tempDir.resolve("data.txt").toString());
        Todo task = new Todo("tagged task");
        task.addTag("work");
        task.addTag("urgent");
        ArrayList<Task> original = new ArrayList<>();
        original.add(task);

        storage.save(original);
        ArrayList<Task> loaded = storage.load();

        assertTrue(loaded.get(0).getTags().contains("work"));
        assertTrue(loaded.get(0).getTags().contains("urgent"));
    }

    // ---- load: corrupted lines ----

    @Test
    public void load_corruptedLineAmongValidLines_skipsOnlyCorruptedLine()
            throws LittleRException, IOException {
        Path file = tempDir.resolve("data.txt");
        Storage storage = new Storage(file.toString());

        // Save one valid task first, to get a real, correctly-formatted line
        ArrayList<Task> original = new ArrayList<>();
        original.add(new Todo("valid task"));
        storage.save(original);

        // Append a deliberately malformed line
        List<String> lines = new ArrayList<>(Files.readAllLines(file));
        lines.add("NOT | A | VALID | LINE | AT ALL");
        Files.write(file, lines);

        ArrayList<Task> loaded = storage.load();

        assertEquals(1, loaded.size());
        assertEquals("valid task", loaded.get(0).toString().replaceAll("^\\[T\\]\\[.\\] ", ""));
    }

    @Test
    public void load_corruptedLine_warnsAndKeepsBackupOfOriginal() throws LittleRException, IOException {
        Path file = tempDir.resolve("data.txt");
        String original = "T | 0 | good\nD | 0 | no date\n | \n";
        Files.writeString(file, original);
        Storage storage = new Storage(file.toString());

        ArrayList<Task> loaded = storage.load();
        storage.load(); // an identical backup should be reused, not duplicated

        assertEquals(List.of("[T][ ] good"), describe(loaded));
        assertTrue(storage.getLoadWarning().contains("2 line(s)"));
        assertEquals(original, Files.readString(tempDir.resolve("data.txt.backup1")));
        assertFalse(Files.exists(tempDir.resolve("data.txt.backup2")));
    }

    @Test
    public void load_differentDamageLater_doesNotOverwriteEarlierBackup() throws LittleRException, IOException {
        Path file = tempDir.resolve("data.txt");
        Storage storage = new Storage(file.toString());

        Files.writeString(file, "first damage");
        storage.load();
        Files.writeString(file, "second damage");
        storage.load();

        assertEquals("first damage", Files.readString(tempDir.resolve("data.txt.backup1")));
        assertEquals("second damage", Files.readString(tempDir.resolve("data.txt.backup2")));
    }

    @Test
    public void load_unknownPriority_keepsTaskWithoutPriorityAndWarns() throws LittleRException, IOException {
        Path file = tempDir.resolve("data.txt");
        Files.writeString(file, "T | 1 | a | PRIORITY:URGENT | TAGS:x\n");
        Storage storage = new Storage(file.toString());

        assertEquals(List.of("[T][X] a #x"), describe(storage.load()));
        assertTrue(storage.getLoadWarning().contains("1 line(s)"));
    }

    @Test
    public void load_nonUtf8Character_loadsAllTasksAndWarns() throws LittleRException, IOException {
        Path file = tempDir.resolve("data.txt");
        byte[] original = "T | 0 | caf\u00e9\nT | 0 | b\n".getBytes(StandardCharsets.ISO_8859_1);
        Files.write(file, original);
        Storage storage = new Storage(file.toString());

        assertEquals(List.of("[T][ ] caf\uFFFD", "[T][ ] b"), describe(storage.load()));
        assertFalse(storage.getLoadWarning().isEmpty());
        assertArrayEquals(original, Files.readAllBytes(tempDir.resolve("data.txt.backup1")));
    }

    @Test
    public void save_afterUnreadableFile_isRefused() throws IOException {
        // A directory in place of the file makes reading fail on every operating system
        Path file = Files.createDirectory(tempDir.resolve("data.txt"));
        Storage storage = new Storage(file.toString());

        assertThrows(LittleRException.class, storage::load);
        LittleRException e = assertThrows(LittleRException.class, () -> storage.save(new ArrayList<>()));
        assertTrue(e.getMessage().contains("left unchanged"));
    }

    // ---- separators inside user text ----

    @Test
    public void saveThenLoad_pipesInText_roundTripsCorrectly() throws LittleRException {
        Storage storage = new Storage(tempDir.resolve("data.txt").toString());
        ArrayList<Task> original = new ArrayList<>();
        for (String name : List.of("a | b", "| a", "a |", "|", "a | | b", "a|b", "a \\| b", "a \\\\| b",
                "a \\ b", "$1 | b", "a | PRIORITY:HIGH", "a | TAGS:x", "a | 2026-08-06|NONE")) {
            original.add(new Todo(name));
            Task deadline = new Deadline(name, StringDateTimeConverter.parse("6-8-2026"));
            deadline.addTag("x | y");
            deadline.setPriority(PriorityLevel.LOW);
            original.add(deadline);
            original.add(new Event(name, StringDateTimeConverter.parse("6-8-2026 1400"),
                StringDateTimeConverter.parse("7-8-2026")));
        }

        storage.save(original);

        assertEquals(describe(original), describe(storage.load()));
        assertEquals("", storage.getLoadWarning());
    }

    @Test
    public void load_fileFromEarlierVersion_loadsUnchangedAndRecoversPipes() throws LittleRException, IOException {
        Path file = tempDir.resolve("data.txt");
        Files.write(file, List.of(
            "T | 1 | C:\\\\temp a|b | PRIORITY:HIGH | TAGS:x,y",
            "D | 0 | x | y | 2026-08-06|NONE | TAGS:z",
            "E | 0 | p | q | 2026-08-06|14:00:00 | 2026-08-07|NONE",
            "D | 0 | report | 2026-08-06|NONE | PRIORITY:LOW | TAGS:work | home"));
        Storage storage = new Storage(file.toString());

        assertEquals(List.of(
            "[T][X] C:\\\\temp a|b [high] #x #y",
            "[D][ ] x | y (due: 2026-08-06) #z",
            "[E][ ] p | q (2026-08-06 14:00 to 2026-08-07)",
            "[D][ ] report (due: 2026-08-06) [low] #work | home"), describe(storage.load()));
        assertEquals("", storage.getLoadWarning());
    }

    private static List<String> describe(List<Task> tasks) {
        return tasks.stream().map(Task::toString).toList();
    }
}
