document.addEventListener("DOMContentLoaded", () => {
    // Navbar: burger + dropdowns + active-state
    const navWrapper = document.querySelector('.navbar-nav');
    const menuToggle = document.querySelector('.menu-toggle');

    if (menuToggle && navWrapper) {
        menuToggle.addEventListener('click', () => {
            const open = navWrapper.classList.toggle('open');
            menuToggle.setAttribute('aria-expanded', String(open));
            if (!open) {
                document.querySelectorAll('.has-dropdown.open').forEach(el => el.classList.remove('open'));
                document.querySelectorAll('.dropdown-toggle[aria-expanded="true"]').forEach(b => b.setAttribute('aria-expanded', 'false'));
            }
        });
    }

    document.querySelectorAll('.has-dropdown .dropdown-toggle').forEach(btn => {
        btn.addEventListener('click', (e) => {
            e.stopPropagation();
            const parent = btn.parentElement;
            const isOpen = parent.classList.toggle('open');
            btn.setAttribute('aria-expanded', String(isOpen));
            document.querySelectorAll('.has-dropdown.open').forEach(el => {
                if (el !== parent) {
                    el.classList.remove('open');
                    const t = el.querySelector('.dropdown-toggle');
                    if (t) t.setAttribute('aria-expanded', 'false');
                }
            });
        });
    });

    document.addEventListener('click', (e) => {
        if (!e.target.closest('.has-dropdown')) {
            document.querySelectorAll('.has-dropdown.open').forEach(el => {
                el.classList.remove('open');
                const t = el.querySelector('.dropdown-toggle');
                if (t) t.setAttribute('aria-expanded', 'false');
            });
        }
    });

    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            document.querySelectorAll('.has-dropdown.open').forEach(el => {
                el.classList.remove('open');
                const t = el.querySelector('.dropdown-toggle');
                if (t) t.setAttribute('aria-expanded', 'false');
            });
        }
    });

    // Active-state based on the current pathname.
    const sectionMatchers = [
        { section: 'practice',     test: (p) => p.startsWith('/flashcards') || p.startsWith('/listening') || p.startsWith('/kanji-draw') || p.startsWith('/quiz') },
        { section: 'japanese',     test: (p) => p.startsWith('/api/words') || p.startsWith('/categories') || p === '/kanji' || p.startsWith('/kanji/') },
        { section: 'grammar',      test: (p) => p.startsWith('/grammar') },
        { section: 'progress',     test: (p) => p.startsWith('/progress') },
        { section: 'search',       test: (p) => p.startsWith('/search') },
        { section: 'ai',           test: (p) => p.startsWith('/conversation') || p.startsWith('/stories') },
    ];
    const path = window.location.pathname;
    const match = sectionMatchers.find(m => m.test(path));
    if (match) {
        const el = document.querySelector('.navbar-links > li[data-section="' + match.section + '"]');
        if (el) el.classList.add('active');
    }

    // Original modal + word autocomplete logic below
    const openBtn = document.getElementById("openModalBtn");
    const modal = document.getElementById("categoryModal");
    const closeBtn = document.getElementById("closeModalBtn");

    const searchInput = document.getElementById("search-input");
    const suggestionsContainer = document.getElementById("autocomplete-suggestions");
    let debounceTimeout;

    if (openBtn && modal && closeBtn) {
        openBtn.addEventListener("click", () => modal.classList.add("open"));
        closeBtn.addEventListener("click", () => modal.classList.remove("open"));
        window.addEventListener("click", (e) => {
            if (e.target === modal) modal.classList.remove("open");
        });
        document.addEventListener("keydown", (e) => {
            if (e.key === "Escape") modal.classList.remove("open");
        });
    }

    if (searchInput && suggestionsContainer) {
        // AJAX-request
        async function fetchSuggestions(term) {
            const response = await fetch(`/api/words/autocomplete?term=${encodeURIComponent(term)}`);
            return await response.json();
        }

        // Show suggestions
        function showSuggestions(suggestions) {
            suggestionsContainer.innerHTML = '';
            if (suggestions.length === 0) {
                suggestionsContainer.style.display = 'none';
                return;
            }

            const ul = document.createElement('ul');
            suggestions.forEach(suggestion => {
                const li = document.createElement('li');
                li.textContent = `${suggestion.japanese} (${suggestion.translation}) - ${suggestion.example}`;
                li.addEventListener('click', () => {
                    searchInput.value = suggestion.japanese;
                    suggestionsContainer.innerHTML = '';
                    suggestionsContainer.style.display = 'none';
                    searchInput.form.submit();
                });
                ul.appendChild(li);
            });
            suggestionsContainer.appendChild(ul);
            suggestionsContainer.style.display = 'block';
        }

        // Input text handler
        searchInput.addEventListener('input', () => {
            clearTimeout(debounceTimeout);
            debounceTimeout = setTimeout(async () => {
                const term = searchInput.value.trim();
                if (term.length < 1) {
                    suggestionsContainer.innerHTML = '';
                    suggestionsContainer.style.display = 'none';
                    return;
                }

                try {
                    const suggestions = await fetchSuggestions(term);
                    showSuggestions(suggestions);
                } catch (err) {
                    console.error('Error fetching suggestions: ', err);
                    suggestionsContainer.innerHTML = '';
                    suggestionsContainer.style.display = 'none';
                }
            }, 300)
        });

        // Hide suggestions when cursor out of field
        document.addEventListener('click', (event) => {
            if(!searchInput.contains(event.target) && !suggestionsContainer.contains(event.target)) {
                suggestionsContainer.innerHTML = '';
                suggestionsContainer.style.display = 'none';
            }
        });

        // Key event handler
        searchInput.addEventListener('keydown', (event) => {
            if(event.key === 'Enter') {
                suggestionsContainer.innerHTML = '';
                suggestionsContainer.style.display = 'none';
            }
        });
    } else {
        console.log("Autocomplete elements not found on this page.");
    }

    // Back-to-top floating button
    const backToTop = document.getElementById('back-to-top');
    if (backToTop) {
        const THRESHOLD = 300;
        const onScroll = () => {
            if (window.scrollY > THRESHOLD) backToTop.classList.add('is-visible');
            else backToTop.classList.remove('is-visible');
        };
        window.addEventListener('scroll', onScroll, { passive: true });
        backToTop.addEventListener('click', () => {
            window.scrollTo({ top: 0, behavior: 'smooth' });
        });
        onScroll();
    }
});