package app.ui.history;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Command for editing a single field of an entity
 * @param <T> Entity type (Student or Thesis)
 * @param <V> Value type (String, LocalDate, etc.)
 */
public class FieldEditCommand<T, V> implements EditCommand {
    private final T entity;
    private final String fieldName;
    private final V oldValue;
    private final V newValue;
    private final BiConsumer<T, V> setter;
    private final Runnable onUpdate;
    
    public FieldEditCommand(T entity, String fieldName, V oldValue, V newValue,
                           BiConsumer<T, V> setter, Function<T, V> getter, Runnable onUpdate) {
        this.entity = entity;
        this.fieldName = fieldName;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.setter = setter;
        // getter parameter kept for backward compatibility but not stored
        this.onUpdate = onUpdate;
    }
    
    @Override
    public void execute() {
        setter.accept(entity, newValue);
        if (onUpdate != null) {
            onUpdate.run();
        }
    }
    
    @Override
    public void undo() {
        setter.accept(entity, oldValue);
        if (onUpdate != null) {
            onUpdate.run();
        }
    }
    
    @Override
    public String getDescription() {
        return String.format("Changed %s from '%s' to '%s'", fieldName, oldValue, newValue);
    }
    
    public T getEntity() {
        return entity;
    }
    
    public V getOldValue() {
        return oldValue;
    }
    
    public V getNewValue() {
        return newValue;
    }
}
