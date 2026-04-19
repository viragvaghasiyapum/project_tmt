package app;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class MainTest {

    @Test
    void initializeCoreData_executes_without_throwing() throws Exception {
        Main main = new Main();
        Method initMethod = Main.class.getDeclaredMethod("initializeCoreData");
        initMethod.setAccessible(true);

        assertDoesNotThrow(() -> initMethod.invoke(main));
    }
}
