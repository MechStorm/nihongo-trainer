(function () {
    const root = document.getElementById('flashcard-app');
    if (!root) return;

    let words = [];
    try {
        words = JSON.parse(root.dataset.words || '[]');
    } catch (e) {
        words = [];
    }
    if (!words.length) return;

    let idx = 0;
    let flipped = false;
    let pending = false;

    const card = document.getElementById('flashcard');
    const jp = document.getElementById('fc-japanese');
    const romaji = document.getElementById('fc-romaji');
    const tr = document.getElementById('fc-translation');
    const ex = document.getElementById('fc-example');
    const cat = document.getElementById('fc-category');
    const counter = document.getElementById('fc-counter');
    const tts    = document.getElementById('fc-tts');
    const speech = document.getElementById('fc-speech');
    const hard = document.getElementById('fc-hard');
    const good = document.getElementById('fc-good');
    const easy = document.getElementById('fc-easy');

    function render() {
        const w = words[idx];
        jp.textContent = w.japanese || '';
        if (tts)    tts.setAttribute('data-tts', w.japanese || '');
        if (speech) { speech.setAttribute('data-speech', w.japanese || ''); speech.setAttribute('data-speech-romaji', w.romaji || ''); }
        romaji.textContent = w.romaji || '';
        tr.textContent = w.translation || '';
        ex.textContent = w.example || '';
        if (w.categoryName) {
            cat.textContent = w.categoryName;
            cat.style.display = '';
        } else {
            cat.style.display = 'none';
        }
        counter.textContent = (idx + 1) + ' / ' + words.length;
        flipped = false;
        card.classList.remove('flipped');
    }

    function flip() {
        flipped = !flipped;
        card.classList.toggle('flipped', flipped);
    }

    function move(delta) {
        idx = (idx + delta + words.length) % words.length;
        render();
    }

    function setPending(state) {
        pending = state;
        [hard, good, easy].forEach(b => { if (b) b.disabled = state; });
    }

    async function review(grade) {
        if (pending) return;
        const w = words[idx];
        if (!w || !w.id) return;
        setPending(true);
        try {
            const params = new URLSearchParams({ grade: String(grade) });
            await fetch('/flashcards/' + w.id + '/review', { method: 'POST', body: params });
        } catch (e) { /* ignore */ }
        // Remove the reviewed card from the local queue; it's no longer due today.
        words.splice(idx, 1);
        setPending(false);
        if (!words.length) {
            // Reload to surface the empty-state from the server.
            window.location.reload();
            return;
        }
        if (idx >= words.length) idx = 0;
        render();
    }

    card.addEventListener('click', flip);
    document.getElementById('fc-prev').addEventListener('click', () => move(-1));
    document.getElementById('fc-next').addEventListener('click', () => move(1));
    if (hard) hard.addEventListener('click', () => review(0));
    if (good) good.addEventListener('click', () => review(3));
    if (easy) easy.addEventListener('click', () => review(5));

    document.addEventListener('keydown', (e) => {
        if (e.target.tagName === 'INPUT' || e.target.tagName === 'TEXTAREA') return;
        if (e.key === 'ArrowLeft') move(-1);
        else if (e.key === 'ArrowRight') move(1);
        else if (e.key === ' ') { e.preventDefault(); flip(); }
        else if (e.key === '1') review(0);
        else if (e.key === '2') review(3);
        else if (e.key === '3') review(5);
    });

    render();
})();
