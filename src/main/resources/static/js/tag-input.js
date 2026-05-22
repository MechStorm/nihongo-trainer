document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('[data-tag-input]').forEach(initTagInput);
});

function initTagInput(root) {
    if (root.dataset.tagInputReady === '1') return;
    root.dataset.tagInputReady = '1';
    const textInput = root.querySelector('.tag-input-field');
    const hiddenInput = root.querySelector('input[type=hidden]');
    if (!textInput || !hiddenInput) return;

    const form = root.closest('form');

    let chips = [];
    let activeIndex = -1;
    let debounceTimer;

    const dropdown = document.createElement('div');
    dropdown.className = 'tag-autocomplete';
    dropdown.style.display = 'none';
    root.appendChild(dropdown);

    const initial = (root.dataset.initialTags || hiddenInput.value || '').trim();
    if (initial) {
        initial.split(',').forEach(function (t) {
            const n = normalizeTag(t);
            if (n && !chips.includes(n)) chips.push(n);
        });
    }
    render();

    root.addEventListener('click', function () { textInput.focus(); });

    textInput.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' || e.key === ',') {
            e.preventDefault();
            if (activeIndex >= 0) {
                const items = dropdown.querySelectorAll('.item');
                if (items[activeIndex]) {
                    addChip(items[activeIndex].textContent);
                    closeDropdown();
                    return;
                }
            }
            if (textInput.value.trim()) addChip(textInput.value);
            textInput.value = '';
            closeDropdown();
        } else if (e.key === 'Backspace' && textInput.value === '') {
            if (chips.length > 0) {
                chips.pop();
                render();
                syncHidden();
            }
        } else if (e.key === 'ArrowDown') {
            e.preventDefault();
            navigateDropdown(1);
        } else if (e.key === 'ArrowUp') {
            e.preventDefault();
            navigateDropdown(-1);
        } else if (e.key === 'Escape') {
            closeDropdown();
        }
    });

    textInput.addEventListener('input', function () {
        const val = textInput.value.trim();
        clearTimeout(debounceTimer);
        if (!val) { closeDropdown(); return; }
        debounceTimer = setTimeout(function () {
            fetch('/api/tags/autocomplete?term=' + encodeURIComponent(val) + '&limit=8')
                .then(function (r) { return r.ok ? r.json() : []; })
                .then(function (names) { renderDropdown(names); })
                .catch(function () { closeDropdown(); });
        }, 200);
    });

    document.addEventListener('click', function (e) {
        if (!root.contains(e.target)) closeDropdown();
    });

    if (form) {
        form.addEventListener('submit', function () {
            if (textInput.value.trim()) {
                addChip(textInput.value);
            }
            hiddenInput.value = chips.join(',');
        });
    }

    function addChip(raw) {
        const n = normalizeTag(raw);
        if (n && !chips.includes(n)) {
            chips.push(n);
            render();
            syncHidden();
        }
        textInput.value = '';
    }

    function render() {
        const existing = root.querySelectorAll('.tag-input-chip');
        existing.forEach(function (el) { el.remove(); });

        chips.forEach(function (name, i) {
            const chip = document.createElement('span');
            chip.className = 'tag-input-chip';

            const label = document.createElement('span');
            label.textContent = '#' + name;

            const btn = document.createElement('button');
            btn.type = 'button';
            btn.textContent = '×';
            btn.addEventListener('click', function (e) {
                e.stopPropagation();
                chips.splice(i, 1);
                render();
                syncHidden();
            });

            chip.appendChild(label);
            chip.appendChild(btn);
            root.insertBefore(chip, textInput);
        });
    }

    function syncHidden() {
        hiddenInput.value = chips.join(',');
    }

    function renderDropdown(names) {
        dropdown.innerHTML = '';
        activeIndex = -1;
        const filtered = names.filter(function (n) { return !chips.includes(n); });
        if (!filtered.length) { closeDropdown(); return; }

        filtered.forEach(function (name) {
            const item = document.createElement('div');
            item.className = 'item';
            item.textContent = name;
            item.addEventListener('mousedown', function (e) {
                e.preventDefault();
                addChip(name);
                closeDropdown();
            });
            dropdown.appendChild(item);
        });
        dropdown.style.display = 'block';
    }

    function closeDropdown() {
        dropdown.style.display = 'none';
        dropdown.innerHTML = '';
        activeIndex = -1;
    }

    function navigateDropdown(dir) {
        const items = dropdown.querySelectorAll('.item');
        if (!items.length) return;
        items[activeIndex] && items[activeIndex].classList.remove('is-active');
        activeIndex = Math.max(0, Math.min(items.length - 1, activeIndex + dir));
        items[activeIndex].classList.add('is-active');
    }

    function normalizeTag(raw) {
        if (!raw) return '';
        let s = raw.trim();
        if (s.startsWith('#')) s = s.substring(1);
        s = s.replace(/,/g, '').replace(/\s+/g, '-').toLowerCase();
        if (s.length > 64) s = s.substring(0, 64);
        return s;
    }
}
