package app.support;

import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;
import java.time.Instant;
import java.time.LocalDate;

public final class ReflectionTestHelper {

    private ReflectionTestHelper() {
    }

    public static void exerciseBeanProperties(Object bean) throws Exception {
        for (PropertyDescriptor descriptor : Introspector.getBeanInfo(bean.getClass(), Object.class)
            .getPropertyDescriptors()) {
            Method writeMethod = descriptor.getWriteMethod();
            Method readMethod = descriptor.getReadMethod();
            if (writeMethod == null || readMethod == null) {
                continue;
            }
            if ("class".equals(descriptor.getName())) {
                continue;
            }

            Object sample = sampleValue(descriptor.getPropertyType());
            if (sample == null) {
                continue;
            }

            writeMethod.invoke(bean, sample);
            readMethod.invoke(bean);
        }
    }

    private static Object sampleValue(Class<?> type) {
        if (type == String.class) {
            return "sample";
        }
        if (type == Integer.class || type == int.class) {
            return 1;
        }
        if (type == Long.class || type == long.class) {
            return 1L;
        }
        if (type == Boolean.class || type == boolean.class) {
            return true;
        }
        if (type == LocalDate.class) {
            return LocalDate.of(2024, 1, 1);
        }
        if (type == Instant.class) {
            return Instant.parse("2024-01-01T00:00:00Z");
        }
        return null;
    }
}
