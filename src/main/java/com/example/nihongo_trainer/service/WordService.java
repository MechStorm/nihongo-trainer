package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.dto.WordDto;
import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Category;
import com.example.nihongo_trainer.entity.Tag;
import com.example.nihongo_trainer.entity.Word;
import com.example.nihongo_trainer.repository.CategoryRepository;
import com.example.nihongo_trainer.repository.WordRepository;
import com.example.nihongo_trainer.service.TagService;
import com.example.nihongo_trainer.utility.WordMapper;
import com.example.nihongo_trainer.utility.WordSpecs;
import jakarta.transaction.Transactional;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class WordService {
    private final WordRepository wordRepository;
    private final CategoryRepository categoryRepository;
    private final UserProgressService userProgressService;
    private final TagService tagService;
    private final CurrentUserService currentUserService;

    // Fix: configurable upload path via application.yml
    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    @Autowired
    public WordService(WordRepository wordRepository,
                       CategoryRepository categoryRepository,
                       UserProgressService userProgressService,
                       TagService tagService,
                       CurrentUserService currentUserService) {
        this.wordRepository = wordRepository;
        this.categoryRepository = categoryRepository;
        this.userProgressService = userProgressService;
        this.tagService = tagService;
        this.currentUserService = currentUserService;
    }

    public List<Word> getAllWords() {
        return wordRepository.findAllByOwner(currentUserService.current());
    }

    @Transactional
    public Word addWord(WordDto wordDto) {
        AppUser owner = currentUserService.current();
        Word word = new Word();
        word.setOwner(owner);
        word.setJapanese(wordDto.getJapanese());
        word.setRomaji(wordDto.getRomaji());
        word.setTranslation(wordDto.getTranslation());
        word.setExample(wordDto.getExample());
        word.setExampleTranslation(wordDto.getExampleTranslation());
        if (wordDto.getDifficultyLevel() != null) {
            word.setDifficultyLevel(wordDto.getDifficultyLevel());
        }

        if (wordDto.getCategoryId() != null) {
            Category category = categoryRepository.findByOwnerAndId(owner, wordDto.getCategoryId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
            word.setCategory(category);
        }

        saveImage(wordDto.getImage(), word);
        Word saved = wordRepository.save(word);

        if (wordDto.getTagsCsv() != null && !wordDto.getTagsCsv().isBlank()) {
            saved.getTags().addAll(tagService.parseCsv(wordDto.getTagsCsv()));
        }

        return saved;
    }

    @Transactional
    public Word getWordById(Long id) {
        Word word = wordRepository.findByOwnerAndId(currentUserService.current(), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Word not found"));
        // Force initialization of lazy associations so they survive outside the session
        if (word.getCategory() != null) {
            word.getCategory().getName();
        }
        word.getTags().size();
        return word;
    }

    @Transactional
    public Word updateWord(WordDto wordDto, MultipartFile image, boolean deleteImage) {
        AppUser owner = currentUserService.current();
        Word word = wordRepository.findByOwnerAndId(owner, wordDto.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Word not found"));

        word.setJapanese(wordDto.getJapanese());
        word.setRomaji(wordDto.getRomaji());
        word.setTranslation(wordDto.getTranslation());
        word.setExample(wordDto.getExample());
        word.setExampleTranslation(wordDto.getExampleTranslation());
        if (wordDto.getDifficultyLevel() != null) {
            word.setDifficultyLevel(wordDto.getDifficultyLevel());
        }

        if (wordDto.getCategoryId() != null) {
            Category category = categoryRepository.findByOwnerAndId(owner, wordDto.getCategoryId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
            word.setCategory(category);
        } else {
            word.setCategory(null);
        }

        if (deleteImage && word.getImagePath() != null) {
            deleteImageFile(word.getImagePath());
            word.setImagePath(null);
        }

        if (image != null && !image.isEmpty()) {
            if (word.getImagePath() != null) {
                deleteImageFile(word.getImagePath());
            }
            saveImage(image, word);
        }

        Word saved = wordRepository.save(word);

        if (wordDto.getTagsCsv() != null) {
            saved.getTags().clear();
            if (!wordDto.getTagsCsv().isBlank()) {
                saved.getTags().addAll(tagService.parseCsv(wordDto.getTagsCsv()));
            }
        }

        return saved;
    }

    @Transactional
    public void deleteWord(Long id) {
        Word word = wordRepository.findByOwnerAndId(currentUserService.current(), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Word not found"));
        if (word.getImagePath() != null) {
            deleteImageFile(word.getImagePath());
        }
        wordRepository.delete(word);
    }

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp", "gif");

    private void saveImage(MultipartFile imageFile, Word word) {
        if (imageFile == null || imageFile.isEmpty()) return;
        try {
            String original = imageFile.getOriginalFilename();
            String ext = original != null && original.contains(".")
                    ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT)
                    : "";
            if (!ALLOWED_EXTENSIONS.contains(ext)) {
                throw new RuntimeException("Unsupported image format: only png/jpg/jpeg/webp/gif allowed");
            }
            String fileName = UUID.randomUUID() + "." + ext;
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            if (!Files.exists(uploadPath)) Files.createDirectories(uploadPath);
            Path filePath = uploadPath.resolve(fileName).normalize();
            if (!filePath.startsWith(uploadPath)) {
                throw new RuntimeException("Invalid upload path");
            }
            Files.copy(imageFile.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            word.setImagePath("/" + uploadDir + "/" + fileName);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save image", e);
        }
    }

    // Fix: correct path construction (was missing slash before)
    private void deleteImageFile(String imagePath) {
        try {
            // Strip leading slash to get relative path
            String relative = imagePath.startsWith("/") ? imagePath.substring(1) : imagePath;
            Path path = Paths.get(relative);
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete image", e);
        }
    }

    @Transactional
    public Page<WordDto> searchWords(String query, String sortField, Sort.Direction direction, Pageable pageable) {
        if (query == null || query.trim().isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }
        Pageable sortedPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(direction, sortField));
        return wordRepository.searchWordsByOwner(currentUserService.current(), query, sortedPageable)
                .map(WordMapper::toDto);
    }

    @Transactional
    public Optional<WordDto> getRandomWord() {
        return wordRepository.findRandomByOwner(currentUserService.current().getId()).map(WordMapper::toDto);
    }

    @Transactional
    public Page<WordDto> getWords(String categoryId, Integer level, String tag,
                                  String sortField, Sort.Direction direction, Pageable pageable) {
        Pageable sortedPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(direction, sortField));

        Specification<Word> spec = Specification.where(WordSpecs.byOwner(currentUserService.current()));
        if ("none".equals(categoryId)) {
            spec = spec.and(WordSpecs.noCategory());
        } else if (categoryId != null && !categoryId.isEmpty()) {
            spec = spec.and(WordSpecs.byCategory(Long.parseLong(categoryId)));
        }
        if (level != null) {
            spec = spec.and(WordSpecs.byLevel(level));
        }
        if (tag != null && !tag.isBlank()) {
            spec = spec.and(WordSpecs.byTagName(tag.trim()));
        }

        Page<Word> wordPage = wordRepository.findAll(spec, sortedPageable);
        wordPage.forEach(w -> Hibernate.initialize(w.getTags()));
        return wordPage.map(WordMapper::toDto);
    }

    @Transactional
    public List<WordDto> autocomplete(String term) {
        if (term == null || term.trim().isEmpty()) return Collections.emptyList();
        return wordRepository.findWordByOwnerAndTerm(currentUserService.current(), term).stream()
                .map(WordMapper::toDto)
                .limit(5)
                .collect(Collectors.toList());
    }

    @Transactional
    public List<WordDto> getAllWordsForFlashCards() {
        return wordRepository.findAllByOwner(currentUserService.current()).stream()
                .map(WordMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public List<WordDto> getDueForFlashcards() {
        return wordRepository
                .findByOwnerAndNextReviewAtLessThanEqualOrderByNextReviewAtAsc(
                        currentUserService.current(), LocalDateTime.now())
                .stream()
                .map(WordMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public Word recordReview(Long id, int grade) {
        Word w = wordRepository.findByOwnerAndId(currentUserService.current(), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Word not found"));

        float ef = w.getEaseFactor() == null ? 2.5f : w.getEaseFactor();
        int n = w.getRepetitionCount() == null ? 0 : w.getRepetitionCount();
        int interval;

        if (grade < 3) {
            n = 0;
            interval = 1;
        } else {
            if (n == 0) interval = 1;
            else if (n == 1) interval = 6;
            else interval = (int) Math.round((w.getIntervalDays() == null ? 1 : w.getIntervalDays()) * ef);
            n += 1;
        }

        double newEf = ef + (0.1 - (5 - grade) * (0.08 + (5 - grade) * 0.02));
        if (newEf < 1.3) newEf = 1.3;

        w.setEaseFactor((float) newEf);
        w.setRepetitionCount(n);
        w.setIntervalDays(interval);
        w.setNextReviewAt(LocalDateTime.now().plusDays(interval));

        // Keep legacy flags loosely in sync for any existing readers.
        w.setLearned(grade >= 3 && n >= 2);
        w.setNeedsReview(grade < 3);

        Word saved = wordRepository.save(w);
        userProgressService.recordStudy(grade);
        return saved;
    }
}
