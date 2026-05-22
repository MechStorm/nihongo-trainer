(function () {
    const app = document.getElementById('listening-app');
    if (!app) return;

    const modeRadios = app.querySelectorAll('input[name="lst-mode"]');
    const playBtn = document.getElementById('lst-play');
    const optionsGrid = document.getElementById('lst-options');
    const dictationForm = document.getElementById('lst-dictation-form');
    const dictationInput = document.getElementById('lst-input');
    const feedback = document.getElementById('lst-feedback');
    const counterCorrect = document.getElementById('lst-correct');
    const counterTotal = document.getElementById('lst-total');
    const counterStreak = document.getElementById('lst-streak');
    const sentenceHint = document.getElementById('lst-sentence-hint');

    const state = {
        mode: 'WORD_MC',
        question: null,
        locked: false,
        timer: null,
        correct: 0,
        total: 0,
    };

    function setMode(mode) {
        state.mode = mode;
        const isDictation = mode === 'DICTATION';
        const isSentence = mode === 'SENTENCE_MC';
        optionsGrid.hidden = isDictation;
        dictationForm.hidden = !isDictation;
        sentenceHint.hidden = !isSentence;
        loadQuestion();
    }

    function speak() {
        if (!state.question || !state.question.audioText) return;
        if (window.nihongoTTS) {
            window.nihongoTTS.speak(state.question.audioText, playBtn);
        }
    }

    function clearFeedback() {
        feedback.textContent = '';
        feedback.classList.remove('is-correct', 'is-wrong');
    }

    function renderEmpty(message) {
        optionsGrid.innerHTML = '';
        dictationForm.hidden = true;
        optionsGrid.hidden = true;
        feedback.textContent = message;
        feedback.classList.add('is-wrong');
    }

    function renderOptions(options) {
        optionsGrid.innerHTML = '';
        options.forEach((opt, idx) => {
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'lst-option';
            btn.dataset.answer = opt;
            btn.innerHTML = '<span class="lst-option-key">' + (idx + 1) + '</span><span>' + escapeHtml(opt) + '</span>';
            btn.addEventListener('click', () => submitAnswer(opt, btn));
            optionsGrid.appendChild(btn);
        });
    }

    function escapeHtml(s) {
        return String(s).replace(/[&<>"']/g, c => ({
            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
        }[c]));
    }

    async function loadQuestion() {
        clearTimeout(state.timer);
        state.locked = false;
        clearFeedback();
        dictationInput.value = '';
        dictationInput.classList.remove('is-correct', 'is-wrong');

        try {
            const res = await fetch('/listening/question?mode=' + encodeURIComponent(state.mode));
            if (!res.ok) {
                renderEmpty('No question available — add more words to your dictionary.');
                state.question = null;
                return;
            }
            const data = await res.json();
            state.question = data;
            optionsGrid.hidden = state.mode === 'DICTATION';
            dictationForm.hidden = state.mode !== 'DICTATION';
            if (state.mode === 'DICTATION') {
                dictationInput.focus();
            } else {
                renderOptions(data.options || []);
            }
            setTimeout(speak, 200);
        } catch (err) {
            console.error('[Listening] question failed', err);
            renderEmpty('Network error — try again.');
        }
    }

    async function submitAnswer(answer, originBtn) {
        if (state.locked || !state.question) return;
        state.locked = true;
        try {
            const res = await fetch('/listening/answer', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    wordId: state.question.wordId,
                    mode: state.question.mode,
                    answer: answer,
                }),
            });
            if (!res.ok) {
                state.locked = false;
                renderEmpty('Could not check answer.');
                return;
            }
            const data = await res.json();
            state.total += 1;
            if (data.correct) state.correct += 1;
            counterCorrect.textContent = String(state.correct);
            counterTotal.textContent = String(state.total);
            counterStreak.textContent = String(data.streak);

            if (state.mode === 'DICTATION') {
                dictationInput.classList.add(data.correct ? 'is-correct' : 'is-wrong');
                dictationInput.disabled = true;
            } else if (originBtn) {
                highlightOptions(originBtn, data.expected, data.correct);
            }

            if (data.correct) {
                feedback.textContent = '✓ Correct!';
                feedback.classList.add('is-correct');
            } else {
                feedback.textContent = '✗ Correct answer: ' + data.expected;
                feedback.classList.add('is-wrong');
            }

            state.timer = setTimeout(() => {
                dictationInput.disabled = false;
                loadQuestion();
            }, 1500);
        } catch (err) {
            console.error('[Listening] answer failed', err);
            state.locked = false;
        }
    }

    function highlightOptions(clickedBtn, expected, isCorrect) {
        optionsGrid.querySelectorAll('.lst-option').forEach(b => {
            b.disabled = true;
            if (b.dataset.answer === expected) b.classList.add('is-correct');
        });
        if (!isCorrect) clickedBtn.classList.add('is-wrong');
    }

    modeRadios.forEach(r => r.addEventListener('change', e => setMode(e.target.value)));
    playBtn.addEventListener('click', speak);
    dictationForm.addEventListener('submit', e => {
        e.preventDefault();
        const value = dictationInput.value.trim();
        if (!value) return;
        submitAnswer(value, null);
    });

    document.addEventListener('keydown', e => {
        if (e.target === dictationInput) return;
        if (e.code === 'Space') {
            e.preventDefault();
            speak();
            return;
        }
        if (state.mode === 'DICTATION') return;
        const idx = parseInt(e.key, 10);
        if (idx >= 1 && idx <= 4) {
            const btn = optionsGrid.querySelectorAll('.lst-option')[idx - 1];
            if (btn && !btn.disabled) btn.click();
        }
    });

    loadQuestion();
})();
