package ru.university.task7.service;

import java.util.ArrayList;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.university.task7.model.Category;
import ru.university.task7.model.Disk;
import ru.university.task7.model.DiskType;
import ru.university.task7.repository.DictionaryRepository;
import ru.university.task7.repository.DictionaryRepositoryInMemoryImpl;
import ru.university.task7.repository.DiskRepository;

@Service
public class DiskService {
    private final DiskRepository repo;
    private final DictionaryRepository types;
    private final DictionaryRepository categories;

    public DiskService(DiskRepository repo) {
        this(repo, new DictionaryRepositoryInMemoryImpl("DVD", "CD-R", "mini-disc"),
                new DictionaryRepositoryInMemoryImpl("фильмы", "музыка", "ПО"));
    }

    @Autowired
    public DiskService(DiskRepository repo, @Qualifier("types") DictionaryRepository types,
                       @Qualifier("categories") DictionaryRepository categories) {
        this.repo = repo;
        this.types = types;
        this.categories = categories;
    }

    public ArrayList<Disk> getAll() {
        return repo.getAll();
    }

    public ArrayList<DiskType> getTypes() {
        ArrayList<DiskType> list = new ArrayList<>();
        types.getAll().forEach((id, name) -> list.add(new DiskType(id, name)));
        return list;
    }

    public ArrayList<Category> getCategories() {
        ArrayList<Category> list = new ArrayList<>();
        categories.getAll().forEach((id, name) -> list.add(new Category(id, name)));
        return list;
    }

    public int addType(String name) {
        return validName(name) ? types.add(name.trim()) : -1;
    }

    public boolean renameType(int id, String name) {
        return validName(name) && types.rename(id, name.trim());
    }

    public boolean deleteType(int id) {
        for (Disk d : repo.getAll()) {
            if (d.getTypeId() == id) {
                return false;
            }
        }
        return types.delete(id);
    }

    public DiskType getType(int id) {
        String name = types.getAll().get(id);
        return name == null ? null : new DiskType(id, name);
    }

    public int addCategory(String name) {
        return validName(name) ? categories.add(name.trim()) : -1;
    }

    public boolean renameCategory(int id, String name) {
        return validName(name) && categories.rename(id, name.trim());
    }

    public boolean deleteCategory(int id) {
        for (Disk d : repo.getAll()) {
            if (d.getCats().contains(id)) {
                return false;
            }
        }
        return categories.delete(id);
    }

    public Category getCategory(int id) {
        String name = categories.getAll().get(id);
        return name == null ? null : new Category(id, name);
    }

    private boolean validName(String name) {
        return name != null && !name.trim().isEmpty();
    }


    public int addDisk(String name, String description, int typeId, ArrayList<Integer> cats) {
        if (!validDisk(name, description, typeId, cats)) {
            return -1;
        }
        return repo.create(new Disk(0, name.trim(), description.trim(), typeId, cats));
    }

    public boolean editDisk(int id, String name, String description, int typeId, ArrayList<Integer> cats) {
        if (repo.getById(id) == null || !validDisk(name, description, typeId, cats)) {
            return false;
        }
        return repo.update(new Disk(id, name.trim(), description.trim(), typeId, cats));
    }

    public boolean deleteDisk(int id) {
        return repo.delete(id);
    }

    public Disk getDisk(int id) {
        return repo.getById(id);
    }

    public ArrayList<Disk> findByDescription(String text) {
        ArrayList<Disk> found = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            return found;
        }
        text = text.trim().toLowerCase(Locale.ROOT);
        for (Disk d : repo.getAll()) {
            if (d.getDescription().toLowerCase(Locale.ROOT).contains(text)) {
                found.add(d);
            }
        }
        return found;
    }

    private boolean validDisk(String name, String description, int typeId, ArrayList<Integer> cats) {
        if (name == null || name.trim().isEmpty() || description == null ||
                description.trim().isEmpty() || getType(typeId) == null ||
                cats == null || cats.isEmpty()) {
            return false;
        }
        ArrayList<Integer> used = new ArrayList<>();
        for (Integer c : cats) {
            if (c == null || getCategory(c) == null || used.contains(c)) {
                return false;
            }
            used.add(c);
        }
        return true;
    }
}
