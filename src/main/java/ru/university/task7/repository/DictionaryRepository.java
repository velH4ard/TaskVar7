package ru.university.task7.repository;

import java.util.Map;

public interface DictionaryRepository {
    Map<Integer, String> getAll();
    int add(String name);
    boolean rename(int id, String name);
    boolean delete(int id);
}
