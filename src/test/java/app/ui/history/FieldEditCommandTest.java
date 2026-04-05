package app.ui.history;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class FieldEditCommandTest {

    private static class Person {
        private String name;

        Person(String name) {
            this.name = name;
        }

        String getName() {
            return name;
        }

        void setName(String name) {
            this.name = name;
        }
    }

    @Test
    void execute_and_undo_applyValues_andDescription() {
        Person person = new Person("old");
        AtomicInteger updates = new AtomicInteger(0);

        FieldEditCommand<Person, String> command = new FieldEditCommand<>(
                person,
                "name",
                "old",
                "new",
                Person::setName,
                Person::getName,
                updates::incrementAndGet
        );

        command.execute();
        assertEquals("new", person.getName());
        assertEquals(1, updates.get());

        command.undo();
        assertEquals("old", person.getName());
        assertEquals(2, updates.get());

        assertEquals(person, command.getEntity());
        assertEquals("old", command.getOldValue());
        assertEquals("new", command.getNewValue());
        assertTrue(command.getDescription().contains("Changed name"));
    }

    @Test
    void execute_and_undo_workWithoutUpdateCallback() {
        Person person = new Person("before");

        FieldEditCommand<Person, String> command = new FieldEditCommand<>(
                person,
                "name",
                "before",
                "after",
                Person::setName,
                Person::getName,
                null
        );

        command.execute();
        assertEquals("after", person.getName());

        command.undo();
        assertEquals("before", person.getName());
    }
}
