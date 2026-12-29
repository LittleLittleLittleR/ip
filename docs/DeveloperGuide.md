# LittleR Developer Guide

For anyone who wants to build, test or extend LittleR. To learn how to use it, read the [User Guide](README.md) first.

**Contents:** [Setting up](#setting-up) · [Design](#design) · [How a command runs](#how-a-command-runs) ·
[Undo](#undo) · [Save file](#save-file) · [Adding a command](#adding-a-command) · [Testing](#testing) ·
[Known limitations](#known-limitations) · [Requirements](#requirements)

## Setting up

You need **JDK 25** and Git. Gradle downloads itself through the wrapper. If `java -version` shows another version, set
`JAVA_HOME` to your JDK 25 folder.

```
git clone https://github.com/LittleLittleLittleR/ip.git
cd ip
./gradlew run
```

| Task | Command |
| --- | --- |
| Start the app | `./gradlew run` |
| Start with another save file | `./gradlew run --args="path/to/tasks.txt"` |
| Run the tests and code style checks | `./gradlew check` |
| Build `build/libs/LittleR.jar` | `./gradlew shadowJar` |

On Windows Command Prompt, use `gradlew` instead of `./gradlew`.

The app runs from the project folder, so your test tasks go to `data/littler.txt`, which Git ignores.

## Design

```mermaid
flowchart LR
    User((User)) --> GUI["gui<br/>chat window"]
    GUI -->|typed text| LittleR["LittleR<br/>runs each command"]
    LittleR -->|reply text| GUI
    LittleR --> Command["command<br/>Command, Parser"]
    LittleR --> Task["task<br/>TaskList, Task"]
    LittleR --> UI["ui<br/>reply wording"]
    LittleR --> Storage["storage<br/>save and load"]
    Storage --> File[("littler.txt")]
```

`LittleR` is the centre. Its `converse(String)` method takes one line of input and returns the reply as text, so all the
logic can be tested without opening a window.

| Package | Responsibility |
| --- | --- |
| `littler` | `LittleR` runs commands, saves changes and prepares undo |
| `littler.gui` | JavaFX window. `Launcher` starts `Main`, `MainWindow` handles input, `MessageFormatter` picks what to highlight |
| `littler.command` | `Command` lists every command and its short form. `Parser` turns text into tasks and requests |
| `littler.task` | `TaskList` and the task types, with priority and tags in `attribute` |
| `littler.datetime` | Reads and formats dates with an optional time |
| `littler.storage` | Reads and writes the save file and archive |
| `littler.ui` | The wording of every reply |
| `littler.exception` | `LittleRException`, for problems the user should be told about |

The layout and colours are in `src/main/resources/view` (`.fxml` and `styles.css`).

### Task types

```mermaid
classDiagram
    class Task {
        <<abstract>>
        name
        isTaskMarked
        withUpdates(updates) Task
        toFileString() String
    }
    class Schedulable {
        <<interface>>
        isOccurringOn(date) boolean
        getSortDate() ParsedDateTime
    }
    Task <|-- Todo
    Task <|-- Deadline
    Task <|-- Event
    Schedulable <|.. Deadline
    Schedulable <|.. Event
    TaskList o-- "*" Task
    Task *-- TagSet
    Task --> "0..1" PriorityLevel
```

`Schedulable` marks tasks that have a date. `on` and `sort /by date` use it, so they need no special case for each type.

## How a command runs

For example, `m 1` (short for `mark 1`):

```mermaid
sequenceDiagram
    participant W as MainWindow
    participant L as LittleR
    participant C as Command
    participant P as Parser
    participant T as TaskList
    participant S as Storage
    W->>L: converse("m 1")
    L->>C: normalizeAlias, then fromInput
    C-->>L: "mark 1", MARK
    L->>T: snapshotTasks()
    L->>P: parseIndices("mark 1", MARK)
    P-->>L: index 0
    L->>T: mark(0)
    L->>T: setUndoSnapshot(snapshot)
    L->>S: save(tasks)
    L-->>W: "Marked: [T][X] Buy groceries"
```

- **Numbers:** users count from 1. `Parser` converts to positions counted from 0.
- **All or nothing:** commands with several numbers check them all before changing anything.
- **Errors:** any step can throw `LittleRException`. `converse` turns it into a reply starting with `Error: `, which the
  window shows in a different style.
- **Saving:** only commands that change tasks write to disk. After a failed save, the next command tries again.

## Undo

Before each command in `LittleR.MUTATING_COMMANDS`, LittleR copies the whole task list. If the command succeeds, that copy
replaces the previous undo point, and `undo` swaps it back in.

Copying everything is simple and works for every command, and task lists are small. The cost is that only one step can be
undone. Undoing several steps would need a stack of copies, or a reverse action for each command.

## Save file

One task per line, with fields separated by ` | `:

```
T | 1 | Buy groceries
D | 0 | Submit report | 2027-01-14|23:59:00 | PRIORITY:HIGH | TAGS:work
E | 0 | Camp | 2027-01-10|NONE | 2027-01-13|NONE | TAGS:school,fun
```

The order is type, done (`1`) or not (`0`), name, any dates, then optional priority and tags. `NONE` means no time was
given.

- `FieldEscaper` adds a backslash to a ` | ` typed inside a name or tag, so that it isn't read as a separator.
- If a line is damaged, `Storage` copies the original to `littler.txt.backup1` (or the next free number), loads what it
  can and warns the user.
- If the file cannot be read at all, saving is blocked so that the unread tasks aren't overwritten.
- `archive` adds lines in the same format to `littler.txt.archive`.

If you change this format, keep loading older files and add a test for them in `StorageTest`.

## Adding a command

1. Add it to `Command` with a keyword and an unused short form.
2. If it takes arguments, add a method to `Parser`.
3. Add a case to the `switch` in `LittleR.converse`.
4. If it changes tasks, add it to `MUTATING_COMMANDS`. Otherwise it is **not saved and cannot be undone**.
5. Put the reply wording in `UI`, and add the command to `UI.help()`.
6. Add tests, and update the User Guide.

## Testing

`./gradlew check` runs the JUnit tests and Checkstyle. The test report is at `build/reports/tests/test/index.html`.
GitHub runs the same command on Linux, macOS and Windows for every push and pull request.

| Test class | Covers |
| --- | --- |
| `LittleRTest` | Whole commands, saving, restarting and undo |
| `ParserTest` | Reading user input |
| `StringDateTimeConverterTest` | Date and time formats |
| `StorageTest` | Saving, loading and damaged files |
| `TaskListTest` | List operations, search, sorting and undo |

Tests are named `method_situation_expectedResult`. Code style rules are in `config/checkstyle/checkstyle.xml`.

### Checking the window by hand

The window and `archive` have no automated tests. After changing them, start with a new save file,
`./gradlew run --args="build/manual/tasks.txt"`, and try:

| Do this | Expect |
| --- | --- |
| Start the app | A banner and a greeting |
| `todo Buy groceries` | Your message on the right, then the reply on the left after a moment |
| `deadline Report /by 31-2-2027` | An error, and no task added |
| `archive`, then `list` | An empty list, and a new `tasks.txt.archive` file |
| `undo`, then `list` | "Buy groceries" is back |
| `bye` | A goodbye message, then the window closes |
| Start again, then `list` | "Buy groceries" is still there |

## Known limitations

These are good places to start contributing.

- `on <date>` misses events on their last day, including events within one day. With a time, it can miss events lasting
  several days (`Event.isOccurringOn`).
- `/by`, `/from` and `/to` are recognised even inside a word. Adding a deadline named `read/bypass` gives a date error,
  and `edit 1 /name read/bypass` keeps only `read`.
- A tag with a comma becomes two tags after a restart.
- An event can be added without a name.
- Archived tasks cannot be restored from within the app.
- The included JavaFX libraries are for 64-bit Intel and AMD computers.

## Requirements

**Target user:** someone who types quickly, prefers commands to clicking, and keeps a personal task list on one computer.

**Value:** adding or updating a task takes one line, without an account or an internet connection.

| As a… | I want to… | So that… |
| --- | --- | --- |
| new user | see all commands in the app | I can start without reading a manual |
| student | record deadlines and events with times | I know what is due and when |
| busy user | set priorities and sort by them | I do the important work first |
| user with many tasks | tag, search and filter by date | I find a task quickly |
| fast typist | use short forms and several numbers at once | I spend less time on my list |
| careless user | undo my last change | a mistake doesn't cost me my tasks |
| long-term user | archive old tasks | I can start fresh and still have a record |

**Quality goals:** runs on Windows, macOS and Linux with Java 25, works offline, and never silently loses saved tasks.
