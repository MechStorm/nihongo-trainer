package com.example.nihongo_trainer.service.search;

import java.util.List;

public interface SearchSource {
    String name();

    List<SearchHit> search(String query, int limit);
}
