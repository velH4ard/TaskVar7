package ru.university.task7.repository;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class DictionaryRepositoryInMemoryImpl implements DictionaryRepository {
    private final Map<Integer, String> names = new LinkedHashMap<>();
    private int next = 1;

    public DictionaryRepositoryInMemoryImpl(String... initial) {
        for (String name : initial) {
            add(name);
        }
    }

    public Map<Integer, String> getAll() {
        return new LinkedHashMap<>(names);
    }

    public int add(String name) {
        if (hasName(0, name)) {
            return -1;
        }
        names.put(next, name);
        return next++;
    }

    public boolean rename(int id, String name) {
        if (hasName(id, name)) {
            return false;
        }
        return names.replace(id, name) != null;
    }

    public boolean delete(int id) {
        return names.remove(id) != null;
    }

    private boolean hasName(int id, String name) {
        for (Map.Entry<Integer, String> entry : names.entrySet()) {
            if (entry.getKey() != id && entry.getValue().toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
