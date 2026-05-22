# nihongo-trainer

## LLM Setup (required for AI Conversation)

1. Get a free Gemini API key at https://aistudio.google.com/app/apikey and set `LLM_API_KEY=AIza...` in `.env`
2. Start the app: `docker-compose up --build -d`

***

## Features

### Dictionary
- Word cards with Japanese, romaji, translation, example sentence, JLPT level badge, category, and tags
- Add / edit / delete words; image upload per word
- AI-generated example sentences — ✨ button fetches a fresh sentence from the LLM and saves it
- Filter by JLPT level (N5–N1), category, or `#tag`; full-text search with autocomplete
- Flexible **tags** (chip-input, `#hashtag` style, autocomplete dropdown)
- Sorting by creation date, alphabetical, last updated; pagination

### Practice
| Mode | Description |
|---|---|
| **Flashcards** | SM-2 spaced-repetition — Hard / Good / Easy buttons advance the review schedule |
| **Listening** | Three modes: Word MC (hear → pick translation), Sentence MC (hear → pick word), Dictation (type romaji) |
| **Classic Quiz** | 10 mixed JP→EN / EN→JP multiple-choice questions, +3 XP per correct answer |
| **Kanji Drawing** | Canvas drawing validated against KanjiVG stroke-order; practice hub N5–N1; stencil / hint / animate overlays; per-kanji progress tracking |

### AI Features
- **Conversation** — 5 built-in scenarios (restaurant, directions, self-intro, convenience store, job interview); chat history stored in DB; Translate / Hint buttons
- **Stories** — generate short graded texts (N5/N4/N3) on any topic; inline furigana, vocab popup, comprehension quiz, add words to dictionary
- **Word of the Day** — LLM picks a word each day rotating through all JLPT levels; falls back to seed list if API is unavailable

### Kanji Catalog
- N5–N1 listings sorted by stroke count; 2 211 characters with on/kun readings, meanings, JLPT level
- One-click add to dictionary; practice shortcut opens the drawing trainer

### Grammar Reference
- Markdown articles for JLPT N5–N1 rendered server-side
- Overview page + per-level listing + individual article view

### Progress & Gamification
- XP, level, streak, configurable daily goal
- Activity sparkline, XP-by-type breakdown, GitHub-style heatmap
- 8 achievements (first word, streaks, kanji milestones, …)
- Three UI themes: **Sakura** (default) · **Dark** · **Light**

### Other
- **Global search** across words, categories, grammar articles, conversations, and stories
- **TTS** (🔊) and **Speech Recognition** (🎤) on every word card and flashcard — kana→romaji matching via Levenshtein; Chrome/Edge only for mic input

***

## Credits

| Asset | Author / Source | License |
|---|---|---|
| [KanjiVG](http://kanjivg.tagaini.net) stroke-order SVGs | Ulrich Apel | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) |
| Kanji data (readings, meanings, JLPT levels) | [kanjiapi.dev](https://kanjiapi.dev) / [EDRDG](http://www.edrdg.org) | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |

See [NOTICE](NOTICE) for full attribution details.

***

## Security & Deployment Notice

This app is a **single-user** local tool with **no authentication**. Anyone with
network access to port 8080 can read and modify your dictionary. Before exposing
it beyond localhost:

- Change the default Postgres password (`POSTGRES_PASSWORD` in `.env`).
- Put it behind a reverse-proxy with HTTP basic-auth or an SSO layer.
- Never commit your `.env` file — it stays in `.gitignore` for a reason.
- The `LLM_API_KEY` belongs to **your** Google/OpenAI/Anthropic account.
  Treat any LLM key checked into source as compromised; rotate immediately.