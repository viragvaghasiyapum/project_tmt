package app.services;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class FullTextSearchServiceInternalTest {

    @Test
    void search_short_inputs_return_empty() {
        assertTrue(FullTextSearchService.searchThesisIds(null).isEmpty());
        assertTrue(FullTextSearchService.searchThesisIds(" ").isEmpty());
        assertTrue(FullTextSearchService.searchThesisIds("ab").isEmpty());
    }

    @Test
    void private_execute_update_handles_success_and_error_paths() throws Exception {
        Method executeUpdate = FullTextSearchService.class.getDeclaredMethod("executeUpdate", Connection.class, String.class);
        executeUpdate.setAccessible(true);

        AtomicBoolean executed = new AtomicBoolean(false);
        PreparedStatement okStmt = (PreparedStatement) Proxy.newProxyInstance(
            PreparedStatement.class.getClassLoader(),
            new Class[] { PreparedStatement.class },
            (proxy, method, args) -> {
                if ("execute".equals(method.getName())) {
                    executed.set(true);
                    return true;
                }
                if ("close".equals(method.getName())) {
                    return null;
                }
                if (method.getReturnType().isPrimitive()) {
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    return 0;
                }
                return null;
            }
        );

        Connection okConn = (Connection) Proxy.newProxyInstance(
            Connection.class.getClassLoader(),
            new Class[] { Connection.class },
            (proxy, method, args) -> {
                if ("prepareStatement".equals(method.getName())) {
                    return okStmt;
                }
                if (method.getReturnType().isPrimitive()) {
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    return 0;
                }
                return null;
            }
        );

        assertDoesNotThrow(() -> executeUpdate.invoke(null, okConn, "SELECT 1"));
        assertTrue(executed.get());

        Connection failConn = (Connection) Proxy.newProxyInstance(
            Connection.class.getClassLoader(),
            new Class[] { Connection.class },
            (proxy, method, args) -> {
                if ("prepareStatement".equals(method.getName())) {
                    throw new RuntimeException("prepare failed");
                }
                if (method.getReturnType().isPrimitive()) {
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    return 0;
                }
                return null;
            }
        );

        assertThrows(Exception.class, () -> executeUpdate.invoke(null, failConn, "SELECT 1"));
    }
}
