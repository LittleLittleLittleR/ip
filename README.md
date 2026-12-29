# LittleR

**A desktop task manager you control by typing.** Tell LittleR what you need to do in one short line, and it
keeps track of your to-dos, deadlines and events in a chat window.

![A LittleR chat: adding a to-do, a deadline and an event, then setting a priority, tagging, marking and listing them](docs/image/README/quick-tour.png)

## Who it is for

Students and anyone else who types faster than they click, and wants a small task list that works offline.

- **Fast:** every action is one line, and every command has a short form (`t Buy milk` adds a to-do).
- **Organised:** priorities, tags, search, sorting and statistics.
- **Forgiving:** `undo` reverses the last change, and changes are saved automatically.
- **Yours:** tasks stay in a plain text file on your computer. There is no account and no internet connection needed.

## Try it

You need [Java 25](https://www.azul.com/downloads/?package=jdk-fx).

**Download:** get `LittleR.jar` from the [latest release](https://github.com/LittleLittleLittleR/ip/releases/latest),
then run this in the folder it is in:

```
java -jar LittleR.jar
```

**Or run the newest code:**

```
git clone https://github.com/LittleLittleLittleR/ip.git
cd ip
./gradlew run
```

On Windows Command Prompt, use `gradlew run` for the last line.

Then type these one at a time:

```
todo Buy groceries
deadline Submit report /by Fri 2359
priority 2 high
list
```

## Documentation

| Read this | To |
| --- | --- |
| [User Guide](docs/README.md) | Learn every command, with examples |
| [Developer Guide](docs/DeveloperGuide.md) | Build, test, understand and extend the code |

## Built with

Java 25, JavaFX 17, Gradle, JUnit 5 and Checkstyle.

## Acknowledgements

LittleR is an individual project for the software engineering course CS2103 at the National University of Singapore.
It is built on the [course's starter project](https://github.com/NUS-CS2103-AY2627-S1/ip), whose authors are listed in
[CONTRIBUTORS.md](CONTRIBUTORS.md).
