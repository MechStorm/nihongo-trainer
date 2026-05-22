package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.dto.CategoryDto;
import com.example.nihongo_trainer.dto.WordDto;
import com.example.nihongo_trainer.entity.Word;
import com.example.nihongo_trainer.service.AiWordExampleService;
import com.example.nihongo_trainer.service.CategoryService;
import com.example.nihongo_trainer.service.WordService;
import com.example.nihongo_trainer.utility.SortOption;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/api/words")
public class WordController {
    private final WordService wordService;
    private final CategoryService categoryService;
    private final AiWordExampleService aiWordExampleService;

    @Autowired
    public WordController(WordService wordService,
                          CategoryService categoryService,
                          AiWordExampleService aiWordExampleService) {
        this.wordService = wordService;
        this.categoryService = categoryService;
        this.aiWordExampleService = aiWordExampleService;
    }

    @PostMapping("/words-list")
    public String addWord(@ModelAttribute WordDto wordDto) {
        wordService.addWord(wordDto);
        return "redirect:/api/words/words-list";
    }

    @PostMapping("/words-list/edit")
    public String updateWord(@ModelAttribute WordDto wordDto,
                             @RequestParam("image") MultipartFile image,
                             @RequestParam(value = "deleteImage", required = false) boolean deleteImage) {
        wordService.updateWord(wordDto, image, deleteImage);
        return "redirect:/api/words/words-list";
    }

    @PostMapping("/words-list/delete/{id}")
    public String deleteWord(@PathVariable Long id) {
        wordService.deleteWord(id);
        return "redirect:/api/words/words-list";
    }

    private static final int DEFAULT_PAGE_SIZE = 9;

    @GetMapping("/words-list")
    public String showWords(@RequestParam(defaultValue = "CREATED_DESC") String sort,
                            @RequestParam(value = "categoryId", required = false) String categoryId,
                            @RequestParam(value = "level", required = false) Integer level,
                            @RequestParam(value = "tag", required = false) String tag,
                            @RequestParam(value = "page", defaultValue = "0") int page,
                            @RequestParam(value = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
                            Model model) {
        if (page < 0) {
            page = 0;
        }
        if (size <= 0) {
            size = DEFAULT_PAGE_SIZE;
        }

        SortOption sortOption = SortOption.from(sort);
        Pageable pageable = PageRequest.of(page, size);
        Page<WordDto> wordPage = wordService.getWords(categoryId, level, tag, sortOption.getField(), sortOption.getDirection(), pageable);
        List<CategoryDto> categories = categoryService.getAllCategories();

        model.addAttribute("words", wordPage);
        model.addAttribute("newWord", new WordDto());
        model.addAttribute("categories", categories);
        model.addAttribute("currentSort", sortOption.name());
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("selectedLevel", level);
        model.addAttribute("selectedTag", tag);
        model.addAttribute("currentPage", wordPage.getNumber());
        model.addAttribute("totalPages", wordPage.getTotalPages());
        model.addAttribute("totalItems", wordPage.getTotalElements());
        model.addAttribute("pageSize", size);
        return "word-list";
    }

    @GetMapping("/words-list/edit/{id}")
    public String editWord(@PathVariable Long id, Model model) {
        Word word = wordService.getWordById(id);
        WordDto wordDto = new WordDto();
        wordDto.setId(word.getId());
        wordDto.setJapanese(word.getJapanese());
        wordDto.setRomaji(word.getRomaji());
        wordDto.setTranslation(word.getTranslation());
        wordDto.setExample(word.getExample());
        wordDto.setExampleTranslation(word.getExampleTranslation());
        wordDto.setDifficultyLevel(word.getDifficultyLevel());

        wordDto.setCreatedAt(word.getCreatedAt()
                .atZone(ZoneId.of("UTC"))
                .withZoneSameInstant(ZoneId.of("Europe/Moscow"))
                .toLocalDateTime());
        wordDto.setUpdatedAt(word.getUpdatedAt() != null
                ? word.getUpdatedAt().atZone(ZoneId.of("UTC"))
                .withZoneSameInstant(ZoneId.of("Europe/Moscow"))
                .toLocalDateTime()
                : null);

        wordDto.setCategoryId(word.getCategory() != null ? word.getCategory().getId() : null);
        wordDto.setCategoryName(word.getCategory() != null ? word.getCategory().getName() : null);

        wordDto.setImagePath(word.getImagePath());

        if (word.getTags() != null && !word.getTags().isEmpty()) {
            java.util.List<String> tagNames = word.getTags().stream()
                    .map(t -> t.getName()).sorted().toList();
            wordDto.setTagNames(tagNames);
            wordDto.setTagsCsv(String.join(",", tagNames));
        }

        model.addAttribute("word", wordDto);
        model.addAttribute("categories", categoryService.getAllCategories());
        return "edit-word";
    }

    @GetMapping("/words-list/search")
    public String searchWords(@RequestParam(defaultValue = "CREATED_DESC") String sort,
                              @RequestParam(value = "query", required = false) String query,
                              @RequestParam(value = "page", defaultValue = "0") int page,
                              @RequestParam(value = "size", defaultValue = "5") int size,
                              Model model) {

        if (page < 0) {
            page = 0;
        }
        if (size <= 0) {
            size = 5;
        }

        SortOption sortOption = SortOption.from(sort);
        Pageable pageable = PageRequest.of(page, size);
        Page<WordDto> wordPage = wordService.searchWords(query, sortOption.getField(), sortOption.getDirection(), pageable);

        model.addAttribute("currentSort", sortOption.name());
        model.addAttribute("words", wordPage.getContent());
        model.addAttribute("query", "");
        model.addAttribute("searchQuery", query);
        model.addAttribute("currentPage", wordPage.getNumber());
        model.addAttribute("totalPages", wordPage.getTotalPages());
        model.addAttribute("totalItems", wordPage.getTotalElements());
        model.addAttribute("pageSize", size);
        return "word-search-page";
    }

    @GetMapping("/autocomplete")
    @ResponseBody
    public List<WordDto> autoComplete(@RequestParam("term") String term) {
        try {
            return wordService.autocomplete(term);
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    @PostMapping(value = "/{id}/regenerate-example", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, Object> regenerateExample(@PathVariable Long id) {
        AiWordExampleService.ExampleResult result = aiWordExampleService.regenerateExample(id);
        return Map.of(
                "ok", true,
                "example", result.example(),
                "exampleTranslation", result.exampleTranslation()
        );
    }
}
