package com.example.nihongo_trainer.utility;

import org.springframework.ui.Model;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public final class PaginationUtil {

    private PaginationUtil() {}

    public record PageItem(int num, boolean current, boolean gap) {
        public static PageItem of(int n, boolean cur) { return new PageItem(n, cur, false); }
        public static PageItem dots() { return new PageItem(0, false, true); }
    }

    public static <T> void apply(Model model, List<T> all, int page, int pageSize, String attrName) {
        int total = all.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / pageSize));
        int currentPage = Math.max(1, Math.min(page, totalPages));
        int from = (currentPage - 1) * pageSize;
        int to = Math.min(from + pageSize, total);
        List<T> slice = from >= to ? List.of() : all.subList(from, to);

        model.addAttribute(attrName, slice);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("hasPrev", currentPage > 1);
        model.addAttribute("hasNext", currentPage < totalPages);
        model.addAttribute("totalItems", total);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("paginationItems", buildItems(currentPage, totalPages));
    }

    public static List<PageItem> buildItems(int currentPage, int totalPages) {
        List<PageItem> items = new ArrayList<>();
        if (totalPages <= 1) {
            items.add(PageItem.of(1, true));
            return items;
        }
        TreeSet<Integer> shown = new TreeSet<>();
        shown.add(1);
        shown.add(totalPages);
        for (int d = -1; d <= 1; d++) {
            int p = currentPage + d;
            if (p >= 1 && p <= totalPages) shown.add(p);
        }
        Integer prev = null;
        for (int p : shown) {
            if (prev != null && p - prev > 1) items.add(PageItem.dots());
            items.add(PageItem.of(p, p == currentPage));
            prev = p;
        }
        return items;
    }
}
