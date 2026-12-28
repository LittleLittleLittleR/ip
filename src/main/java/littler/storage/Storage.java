package littler.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import littler.datetime.StringDateTimeConverter;
import littler.exception.LittleRException;
import littler.task.Deadline;
import littler.task.Event;
import littler.task.FieldEscaper;
import littler.task.Task;
import littler.task.Todo;
import littler.task.attribute.PriorityLevel;
import littler.task.attribute.TagSet;

/**
 * Handles reading tasks from disk and persisting tasks back to disk storage.
 */
public class Storage {
    private static final String FIELD_SEPARATOR = " \\| ";
    private static final int TODO_BASE_FIELDS = 3;
    private static final int DEADLINE_BASE_FIELDS = 4;
    private static final int EVENT_BASE_FIELDS = 5;

    private final Path filePath;
    private final Path archiveFilePath;
    private String loadWarning = "";
    /** True if the existing save file could not be read, so writing to it would lose its tasks. */
    private boolean isSavingBlocked;

    /**
     * Constructs a new Storage instance initialized with the target file path.
     *
     * @param filePath the string path pointing to the data storage file
     */
    public Storage(String filePath) {
        this.filePath = Paths.get(filePath);
        this.archiveFilePath = this.filePath.resolveSibling(this.filePath.getFileName() + ".archive");
    }

    /**
     * Loads saved tasks from disk storage into an ArrayList. Damaged lines are skipped, or loaded
     * without the part that cannot be read. If anything was damaged, the original file is copied
     * to a backup first, and {@link #getLoadWarning()} describes what happened.
     *
     * @return an ArrayList of tasks loaded from the file, or an empty list if the file does not exist yet
     * @throws LittleRException if the file exists but cannot be read or backed up. Saving is then
     *     refused, so that the unread tasks are not overwritten.
     */
    public ArrayList<Task> load() throws LittleRException {
        ArrayList<Task> tasks = new ArrayList<>();
        loadWarning = "";
        isSavingBlocked = false;
        if (!Files.exists(filePath)) {
            // Not an error: this is a normal first run on a new machine.
            return tasks;
        }
        try {
            byte[] bytes = Files.readAllBytes(filePath);
            // Unlike Files.readAllLines, this replaces unreadable characters instead of failing.
            String content = new String(bytes, StandardCharsets.UTF_8);
            boolean hasUnreadableCharacters = !Arrays.equals(bytes, content.getBytes(StandardCharsets.UTF_8));

            int damagedLineCount = 0;
            for (String line : content.lines().toList()) {
                if (!line.isBlank() && !parseLineInto(tasks, line)) {
                    damagedLineCount++;
                }
            }
            if (damagedLineCount > 0 || hasUnreadableCharacters) {
                Path backup = backUpSaveFile(bytes);
                loadWarning = describeDamage(damagedLineCount, hasUnreadableCharacters)
                    + " The original file was kept as " + backup + ".";
            }
        } catch (IOException e) {
            isSavingBlocked = true;
            throw new LittleRException("Could not read or back up the save file: " + e.getMessage()
                + "\nChanges will not be saved until this is fixed and LittleR is restarted.");
        }
        return tasks;
    }

    /**
     * Returns a description of any damage found by the last {@link #load()}.
     *
     * @return the warning to show the user, or an empty string if the file was fully read
     */
    public String getLoadWarning() {
        return loadWarning;
    }

    private static String describeDamage(int damagedLineCount, boolean hasUnreadableCharacters) {
        List<String> problems = new ArrayList<>();
        if (damagedLineCount > 0) {
            problems.add(damagedLineCount + " line(s) in the save file could not be fully read.");
        }
        if (hasUnreadableCharacters) {
            problems.add("Some characters in the save file could not be read.");
        }
        return String.join(" ", problems);
    }

    /**
     * Copies the save file's content to the first free backup name, e.g. "littler.txt.backup1".
     * An existing backup is never overwritten, but one with the same content is reused.
     *
     * @param content the exact content of the save file
     * @return the path of the backup file
     * @throws IOException if the backup cannot be read or written
     */
    private Path backUpSaveFile(byte[] content) throws IOException {
        int number = 1;
        while (true) {
            Path backup = filePath.resolveSibling(filePath.getFileName() + ".backup" + number);
            if (!Files.exists(backup)) {
                return Files.write(backup, content, StandardOpenOption.CREATE_NEW);
            }
            if (Arrays.equals(content, Files.readAllBytes(backup))) {
                return backup;
            }
            number++;
        }
    }

    /**
     * Writes the provided task list to disk, creating missing parent directories if necessary.
     *
     * @param tasks the list of tasks to be saved to file storage
     * @throws LittleRException if parent directories cannot be created, file writing fails,
     *     or the existing save file could not be read when it was loaded
     */
    public void save(ArrayList<Task> tasks) throws LittleRException {
        if (isSavingBlocked) {
            throw new LittleRException("The existing save file could not be read, so it was left unchanged.");
        }
        try {
            if (filePath.getParent() != null) {
                Files.createDirectories(filePath.getParent());
            }
            List<String> lines = tasks.stream()
                .map(Task::toFileString)
                .toList();
            Files.write(filePath, lines);
        } catch (IOException e) {
            throw new LittleRException("Could not save tasks to disk: " + e.getMessage());
        }
    }

    /**
     * Parses one line of the save file and adds the resulting task to the list.
     *
     * @param tasks the list to add the task to
     * @param line a single formatted line read from storage
     * @return true if the whole line was understood; false if the task, or its priority, was lost
     */
    private static boolean parseLineInto(ArrayList<Task> tasks, String line) {
        try {
            List<String> fields = List.of(line.split(FIELD_SEPARATOR));
            int metadataStart = findMetadataStart(fields);
            Task task = parseTask(fields.subList(0, metadataStart));
            tasks.add(task);
            return applyMetadata(task, fields.subList(metadataStart, fields.size()));
        } catch (LittleRException e) {
            return false;
        }
    }

    /**
     * Finds where the optional priority and tags fields begin, after the fields every task has.
     *
     * @param fields all fields of a line
     * @return the index of the first metadata field, or the number of fields if there is none
     * @throws LittleRException if the line is too short or its task type is unknown
     */
    private static int findMetadataStart(List<String> fields) throws LittleRException {
        for (int i = countBaseFields(fields); i < fields.size(); i++) {
            if (TagSet.isTagField(fields.get(i)) || PriorityLevel.isPriorityField(fields.get(i))) {
                return i;
            }
        }
        return fields.size();
    }

    private static int countBaseFields(List<String> fields) throws LittleRException {
        int baseFields = switch (fields.isEmpty() ? "" : fields.getFirst()) {
            case Todo.TYPE_CODE -> TODO_BASE_FIELDS;
            case Deadline.TYPE_CODE -> DEADLINE_BASE_FIELDS;
            case Event.TYPE_CODE -> EVENT_BASE_FIELDS;
            default -> throw new LittleRException("Unknown task type.");
        };
        if (fields.size() < baseFields) {
            throw new LittleRException("Missing name or date.");
        }
        return baseFields;
    }

    /**
     * Reconstructs a concrete Task instance from the fields of a line, without its metadata.
     * Dates are taken from the end, and everything left over is the name. This recovers names
     * containing " | " that were saved before such names were escaped.
     *
     * @param fields the type, completion status, name, and any dates of the task
     * @return the reconstructed Task object (Todo, Deadline, or Event)
     * @throws LittleRException if a date is malformed or an event does not start before it ends
     */
    private static Task parseTask(List<String> fields) throws LittleRException {
        int dateCount = countBaseFields(fields) - TODO_BASE_FIELDS;
        int nameEnd = fields.size() - dateCount;
        String name = FieldEscaper.unescape(String.join(" | ", fields.subList(2, nameEnd)));

        Task task = switch (dateCount) {
            case 0 -> new Todo(name);
            case 1 -> new Deadline(name, StringDateTimeConverter.fromStorageString(fields.getLast()));
            default -> new Event(name,
                StringDateTimeConverter.fromStorageString(fields.get(nameEnd)),
                StringDateTimeConverter.fromStorageString(fields.getLast()));
        };
        if (fields.get(1).equals("1")) {
            task.mark();
        }
        return task;
    }

    /**
     * Applies the stored priority and tags to a task. Tags are always stored last, so everything
     * from the tags field onwards belongs to them. This also recovers tags containing " | " that
     * were saved before such tags were escaped.
     *
     * @return false if a priority or field was not recognized; it is then left out of the task
     */
    private static boolean applyMetadata(Task task, List<String> metadata) {
        boolean isUnderstood = true;
        for (int i = 0; i < metadata.size(); i++) {
            String field = metadata.get(i);
            if (TagSet.isTagField(field)) {
                String tagsField = String.join(" | ", metadata.subList(i, metadata.size()));
                TagSet.fromStorageString(tagsField).asUnmodifiableSet().forEach(task::addTag);
                break;
            }
            PriorityLevel level = PriorityLevel.isPriorityField(field)
                ? PriorityLevel.fromStorageField(field) : null;
            if (level == null) {
                isUnderstood = false;
            } else {
                task.setPriority(level);
            }
        }
        return isUnderstood;
    }

    /**
     * Appends the given tasks to the archive file, creating it if it doesn't exist yet.
     * Does nothing if the given list is empty.
     *
     * @param tasksToArchive the tasks to append to the archive file
     * @throws LittleRException if the archive file cannot be written to
     */
    public void archive(ArrayList<Task> tasksToArchive) throws LittleRException {
        if (tasksToArchive.isEmpty()) {
            return;
        }
        try {
            if (archiveFilePath.getParent() != null) {
                Files.createDirectories(archiveFilePath.getParent());
            }
            List<String> lines = tasksToArchive.stream().map(Task::toFileString).toList();
            Files.write(archiveFilePath, lines, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new LittleRException("Could not write to archive file: " + e.getMessage());
        }
    }
}
