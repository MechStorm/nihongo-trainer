package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.service.search.SearchHit;
import com.example.nihongo_trainer.service.search.SearchService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping
    public String search(@RequestParam(value = "q", required = false) String q,
                         @RequestParam(value = "type", defaultValue = "all") String type,
                         Model model) {
        String query = q == null ? "" : q.trim();
        Map<String, List<SearchHit>> results = searchService.search(query, type);
        int total = results.values().stream().mapToInt(List::size).sum();
        model.addAttribute("query", query);
        model.addAttribute("type", type == null ? "all" : type);
        model.addAttribute("results", results);
        model.addAttribute("totalHits", total);
        model.addAttribute("sources", searchService.sourceNames());
        return "search-page";
    }

    @GetMapping("/autocomplete")
    @ResponseBody
    public List<SearchHit> autocomplete(@RequestParam("term") String term) {
        return searchService.autocomplete(term == null ? "" : term.trim());
    }
}
