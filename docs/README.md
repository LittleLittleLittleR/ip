# LittleR User Guide

**LittleR** is a desktop task manager you control by typing in a chat window. It keeps track of your to-dos,
deadlines and events, with priorities, tags, sorting and search. Your tasks stay on your own computer.

![LittleR UI](Ui.png)

**Contents:** [Quick start](#quick-start) · [Reading the task list](#reading-the-task-list) ·
[Command summary](#command-summary) · [Dates and times](#dates-and-times) · [Features](#features) ·
[Your data](#your-data) · [Problems and answers](#problems-and-answers)

---

## Quick start

1. Install **Java 25**. To check, run `java -version` in a terminal.
2. Download `LittleR.jar` from the [latest release](https://github.com/LittleLittleLittleR/ip/releases/latest).
3. Open a terminal in the folder containing the JAR and run `java -jar LittleR.jar`.
4. Type a command, then press **Enter** or click **Send**. Try these one at a time:

   ```
   todo Buy groceries
   deadline Submit report /by Fri 2359
   list
   mark 1
   ```

5. Type `help` at any time to see all commands, and `bye` to exit.

---

## Reading the task list

```
2. [D][X] Submit report (due: 2027-01-14 23:59) [high] #work
```

| Part | Meaning |
| --- | --- |
| `2.` | Task number, used in commands such as `mark 2` |
| `[D]` | Type: `[T]` to-do, `[D]` deadline, `[E]` event |
| `[X]` | Status: `[X]` done, `[ ]` not done |
| `[high]` | Priority, if set |
| `#work` | Tags, if any |

> **A task has the same number everywhere.** `find`, `on` and `sort` show the numbers from `list`, so you can use them
> straight away. Search again after you delete a task, because the tasks after it move up.
>
> In release v0.3, these three still count their results from 1, so run `list` before you `mark`, `edit` or `delete`.

---

## Command summary

Replace the words in `<angle brackets>`. Parts in `[square brackets]` are optional.
Type command words in lowercase.

| Command | Short | What it does |
| --- | --- | --- |
| `todo <description>` | `t` | Add a to-do |
| `deadline <description> /by <date>` | `dl` | Add a deadline |
| `event <description> /from <date> /to <date>` | `ev` | Add an event |
| `list` | `l` | List all tasks |
| `find <keyword>` | `f` | Search descriptions |
| `on <date>` | `o` | List deadlines and events on a date |
| `sort /by <field> /order <a or d>` | `so` | Show tasks in sorted order |
| `stats` | `st` | Show task counts |
| `mark <numbers>` | `m` | Mark tasks as done |
| `unmark <numbers>` | `um` | Mark tasks as not done |
| `priority <numbers> <level>` | `p` | Set priority to `low`, `medium` or `high` |
| `tag <numbers> <tag>` | `tg` | Add a tag |
| `untag <numbers> <tag>` | `ut` | Remove a tag |
| `edit <number> <fields>` | `ed` | Change parts of a task |
| `duplicate <number> [fields]` | `dp` | Copy a task |
| `delete <numbers>` | `d` | Delete tasks |
| `undo` | `un` | Reverse the last change |
| `archive` | `a` | Move all tasks to an archive file |
| `help` | `h` | Show all commands |
| `bye` | `b` | Exit |

`<numbers>` means one or more task numbers separated by spaces, such as `1 3 4`. If any number is wrong, nothing changes.

---

## Dates and times

| Format | Example | Notes |
| --- | --- | --- |
| `d-M-yyyy` | `6-8-2026` | Day, month, year |
| `yyyy-M-d` | `2026-8-6` | Year, month, day |
| Weekday | `Mon`, `tue` | The next such day after today. Use three letters. |

To include a time, add it in 24-hour `HHmm` form: `6-8-2026 1400` or `Fri 1800`.

---

## Features

### Adding tasks: `todo`, `deadline`, `event`

- **To-do**, a task without a date: `todo read book`

  ![Adding a to-do](image/README/todo.png)

- **Deadline**, a task due by a date: `deadline return book /by 2-12-2019 1800`

  ![Adding a deadline](image/README/deadline.png)

- **Event**, with a start before its end: `event team meeting /from 6-8-2026 1400 /to 6-8-2026 1600`

  ![Adding an event](image/README/event.png)

If the new task looks the same as an existing one, LittleR still adds it but warns you:

![A warning that the new event looks like a duplicate](image/README/event_shortform.png)

### Listing all tasks: `list`

![Listing all tasks](image/README/list.png)

### Marking tasks: `mark`, `unmark`

Example: `mark 1 3`

![Marking two tasks as done](image/README/mark.png)

![Unmarking two tasks with the short form um](image/README/unmark_shortform.png)

### Deleting tasks: `delete`

Example: `delete 2 3`. The tasks after a deleted one move up, so their numbers change.

![Deleting two tasks](image/README/delete.png)

### Searching: `find`

Finds the keyword anywhere in a description, ignoring upper and lower case. `find ok` finds "read book".
Results keep their numbers from `list`, so you can `mark` or `delete` a task right after finding it.

![Searching for a keyword](image/README/find.png)

### Listing tasks on a date: `on`

- `on 6-8-2026` lists deadlines due that day and events lasting past that day.
- `on 6-8-2026 1500` lists what is happening at that time.

![Listing tasks at a date and time](image/README/on.png)

> **Known gaps:** with only a date, `on` leaves out an event on its last day, which includes events that start and end
> on the same day. With a time, it can miss an event lasting several days if the time is outside its daily start and
> end times.

### Setting priority: `priority`

Example: `priority 1 4 high`. You can change a priority later, but not remove it.

![Setting the priority of tasks](image/README/priority.png)

### Tagging: `tag`, `untag`

Example: `tag 4 6 work`. Tags are saved in lowercase, may contain spaces, and are shown with a `#`.
Avoid commas: a tag with a comma becomes two tags after a restart.

![Tagging two tasks](image/README/tag.png)

![Removing a tag with the short form ut](image/README/untag_shortform.png)

### Sorting: `sort`

Shows your tasks in order **without** changing the saved list or the task numbers. Example: `sort /by priority /order d`

| `/by` | `/order a` | `/order d` |
| --- | --- | --- |
| `date` | Earliest first, to-dos last | To-dos first, then latest first |
| `name` | A to Z | Z to A |
| `priority` | Low to high, no priority last | High to low, no priority last |
| `tag` | A to Z by first tag, untagged last | Untagged first, then Z to A |

Events are sorted by their start.

![Sorting by priority, highest first](image/README/sort.png)

### Editing a task: `edit`

Give only the fields you want to change. Example: `edit 3 /name return book early /by 10-12-2019`

| Field | Works on |
| --- | --- |
| `/name <new description>` | All tasks |
| `/by <new date>` | Deadlines |
| `/from <new date>` | Events |
| `/to <new date>` | Events |

![Editing the name and due date of a deadline](image/README/edit.png)

### Duplicating a task: `duplicate`

Copies a task with its priority and tags. The copy is never marked as done. Add the same fields as `edit` to change
the copy: `duplicate 3 /name borrow new book /by 5-1-2027`

![Duplicating a task with a new name and date](image/README/duplicate.png)

### Undoing a change: `undo`

Reverses the last command that changed your tasks. You can go back **one** step only, and not after a restart.

![Undoing a deletion](image/README/undo.png)

### Viewing statistics: `stats`

![Statistics by type, status, priority and tags](image/README/stats.png)

### Archiving: `archive`

Moves all tasks to an [archive file](#your-data) so that you can start fresh. Archiving again adds to the same file.

![Archiving all tasks](image/README/archive.png)

> LittleR has no command to bring archived tasks back. Use `undo` straight away if you archived by mistake. The archive
> file keeps its copy.

### Getting help: `help`

![The list of commands shown by help](image/README/help.png)

### Exiting: `bye`

Shows a goodbye message, then closes the window.

![The goodbye message](image/README/bye.png)

---

## Your data

LittleR saves after every change, so there is no save command. By default the files are in a `data` folder inside the
folder you run LittleR **from**:

| File | Contents |
| --- | --- |
| `littler.txt` | Your current tasks |
| `littler.txt.archive` | Tasks you archived |
| `littler.txt.backup1`, `backup2`, … | Copies made when a save file was damaged |

- **Move to another computer:** close LittleR and copy the `data` folder.
- **Use another file:** give its path when starting, such as `java -jar LittleR.jar work/tasks.txt`. This lets you keep
  separate lists.
- **Avoid editing the files by hand.** If parts cannot be read, LittleR loads what it can, warns you at startup and
  keeps a copy of the original.

> Release v0.3 does not have the damaged-file backup and warning, and its `sort /by priority` gives no reply if two or
> more tasks have no priority. To get these fixes before the next release,
> [run the newest code](https://github.com/LittleLittleLittleR/ip#try-it).

---

## Problems and answers

**My tasks are gone.** You probably started LittleR from a different folder. Start it from the folder that has your
`data` folder.

**The terminal shows warnings about JavaFX or restricted methods.** You can ignore them if the window opens.

**`UnsupportedClassVersionError` appears.** Your Java is older than 25. Install Java 25 and check with `java -version`.

**It doesn't start on a Mac with an Apple chip.** The JavaFX files inside the JAR are for Intel Macs. Try a Java 25 build
that includes JavaFX, such as [Azul Zulu JDK FX](https://www.azul.com/downloads/?package=jdk-fx).

**"Invalid command" appears.** Check the spelling, and type the command word in lowercase with no space before it.

**Something else is wrong.** Tell us in the [issue tracker](https://github.com/LittleLittleLittleR/ip/issues).

Want to change the code? See the
[Developer Guide](https://github.com/LittleLittleLittleR/ip/blob/master/docs/DeveloperGuide.md).
