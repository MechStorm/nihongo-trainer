package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.dto.CategoryDto;
import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Category;
import com.example.nihongo_trainer.entity.Word;
import com.example.nihongo_trainer.repository.CategoryRepository;
import com.example.nihongo_trainer.repository.WordRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final WordRepository wordRepository;
    private final CurrentUserService currentUserService;

    public CategoryService(CategoryRepository categoryRepository,
                           WordRepository wordRepository,
                           CurrentUserService currentUserService) {
        this.categoryRepository = categoryRepository;
        this.wordRepository = wordRepository;
        this.currentUserService = currentUserService;
    }

    public List<CategoryDto> getAllCategories() {
        return categoryRepository.findAllWithWordCountByOwner(currentUserService.current());
    }

    public Category getCategoryById(Long id) {
        return categoryRepository.findByOwnerAndId(currentUserService.current(), id).orElse(null);
    }

    /**
     * Owner-scoped get-or-create by name. Stable signature for callers in other batches.
     */
    @Transactional
    public Category getOrCreate(String name) {
        AppUser owner = currentUserService.current();
        return categoryRepository.findByOwnerAndNameIgnoreCase(owner, name)
                .orElseGet(() -> {
                    Category c = new Category(name, null);
                    c.setOwner(owner);
                    return categoryRepository.save(c);
                });
    }

    @Transactional
    public Category saveCategory(Category category) {
        AppUser owner = currentUserService.current();
        if (category.getId() != null) {
            // Existing category: must belong to current user. Re-load to preserve owner & words.
            Category existing = categoryRepository.findByOwnerAndId(owner, category.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
            existing.setName(category.getName());
            existing.setDescription(category.getDescription());
            return categoryRepository.save(existing);
        }
        category.setOwner(owner);
        return categoryRepository.save(category);
    }

    @Transactional
    public void updateCategory(Long id, CategoryDto categoryDto) {
        Category category = categoryRepository.findByOwnerAndId(currentUserService.current(), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category is not found: " + id));

        category.setName(categoryDto.getName());

        categoryRepository.save(category);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findByOwnerAndId(currentUserService.current(), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));

        List<Word> words = category.getWords();
        if (words != null) {
            for (Word word : words) {
                word.setCategory(null);
            }
            wordRepository.saveAll(words);
        }

        categoryRepository.delete(category);
    }
}
