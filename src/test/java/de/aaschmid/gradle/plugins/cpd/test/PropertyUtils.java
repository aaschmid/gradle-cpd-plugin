package de.aaschmid.gradle.plugins.cpd.test;

import java.util.List;

import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.testfixtures.ProjectBuilder;

public class PropertyUtils {

    private static final ObjectFactory objects = ProjectBuilder.builder().build().getObjects();

    public static <T> Property<T> property(T t) {
        @SuppressWarnings("unchecked")
        Property<T> property = objects.property((Class<T>) t.getClass());
        property.set(t);
        return property;
    }

    public static <T> ListProperty<T> listProperty(Class<T> clazz, List<T> list) {
        ListProperty<T> listProperty = objects.listProperty(clazz);
        listProperty.set(list);
        return listProperty;
    }
}
