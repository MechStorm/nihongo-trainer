(function () {
    const input = document.getElementById('global-search-input');
    const container = document.getElementById('global-autocomplete');
    if (!input || !container) return;

    let debounce;
    let lastTerm = '';

    const SOURCE_LABEL = {
        words: 'Words',
        grammar: 'Grammar',
        categories: 'Categories',
        conversation: 'Conversations',
        stories: 'Stories',
        tags: 'Tags'
    };

    async function fetchSuggestions(term) {
        const res = await fetch('/search/autocomplete?term=' + encodeURIComponent(term));
        if (!res.ok) return [];
        return await res.json();
    }

    function groupBySource(hits) {
        const groups = {};
        hits.forEach(h => {
            (groups[h.source] = groups[h.source] || []).push(h);
        });
        return groups;
    }

    function render(hits) {
        container.innerHTML = '';
        if (!hits.length) {
            container.style.display = 'none';
            return;
        }
        const groups = groupBySource(hits);
        const ul = document.createElement('ul');
        Object.keys(groups).forEach(source => {
            const heading = document.createElement('li');
            heading.className = 'autocomplete-group-title';
            heading.textContent = SOURCE_LABEL[source] || source;
            ul.appendChild(heading);
            groups[source].forEach(hit => {
                const li = document.createElement('li');
                const title = document.createElement('span');
                title.textContent = hit.title;
                li.appendChild(title);
                if (hit.subtitle) {
                    const sub = document.createElement('span');
                    sub.className = 'autocomplete-item-subtitle';
                    sub.textContent = hit.subtitle;
                    li.appendChild(sub);
                }
                li.addEventListener('click', () => {
                    window.location.href = hit.url;
                });
                ul.appendChild(li);
            });
        });
        container.appendChild(ul);
        container.style.display = 'block';
    }

    input.addEventListener('input', () => {
        clearTimeout(debounce);
        debounce = setTimeout(async () => {
            const term = input.value.trim();
            if (term === lastTerm) return;
            lastTerm = term;
            if (term.length < 1) {
                container.innerHTML = '';
                container.style.display = 'none';
                return;
            }
            try {
                const hits = await fetchSuggestions(term);
                render(hits);
            } catch (e) {
                container.innerHTML = '';
                container.style.display = 'none';
            }
        }, 250);
    });

    document.addEventListener('click', (e) => {
        if (!input.contains(e.target) && !container.contains(e.target)) {
            container.innerHTML = '';
            container.style.display = 'none';
        }
    });

    input.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
            container.innerHTML = '';
            container.style.display = 'none';
        } else if (e.key === 'Escape') {
            container.innerHTML = '';
            container.style.display = 'none';
        }
    });
})();
