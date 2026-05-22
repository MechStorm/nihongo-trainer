(() => {
    const startSec = document.getElementById('quiz-start');
    const playSec = document.getElementById('quiz-play');
    const doneSec = document.getElementById('quiz-done');
    const btnStart = document.getElementById('btn-start');
    const btnRestart = document.getElementById('btn-restart');
    const errBox = document.getElementById('quiz-error');
    const progressFill = document.getElementById('quiz-progress-fill');
    const stepEl = document.getElementById('quiz-step');
    const totalEl = document.getElementById('quiz-total');
    const correctEl = document.getElementById('quiz-correct');
    const dirEl = document.getElementById('quiz-direction');
    const promptEl = document.getElementById('quiz-prompt');
    const optsEl = document.getElementById('quiz-options');
    const fbEl = document.getElementById('quiz-feedback');
    const finalCorrect = document.getElementById('final-correct');
    const finalTotal = document.getElementById('final-total');
    const finalXp = document.getElementById('final-xp');
    const finalGrade = document.getElementById('final-grade');

    let questions = [];
    let idx = 0;
    let correctCount = 0;
    let busy = false;

    btnStart.addEventListener('click', startQuiz);
    btnRestart.addEventListener('click', startQuiz);

    async function startQuiz() {
        errBox.hidden = true;
        btnStart.disabled = true;
        btnRestart.disabled = true;
        try {
            const r = await fetch('/quiz/start');
            if (!r.ok) {
                const text = await r.text();
                throw new Error(text || `HTTP ${r.status}`);
            }
            questions = await r.json();
        } catch (e) {
            errBox.textContent = (e && e.message) || 'Failed to start quiz';
            errBox.hidden = false;
            btnStart.disabled = false;
            btnRestart.disabled = false;
            return;
        }
        idx = 0;
        correctCount = 0;
        totalEl.textContent = String(questions.length);
        startSec.hidden = true;
        doneSec.hidden = true;
        playSec.hidden = false;
        btnStart.disabled = false;
        btnRestart.disabled = false;
        renderQuestion();
    }

    function renderQuestion() {
        busy = false;
        fbEl.hidden = true;
        fbEl.className = 'quiz-feedback';
        const q = questions[idx];
        stepEl.textContent = String(idx + 1);
        correctEl.textContent = String(correctCount);
        progressFill.style.width = `${(idx / questions.length) * 100}%`;
        dirEl.textContent = q.direction === 'EN_JP' ? 'EN → JP' : 'JP → EN';
        promptEl.textContent = q.prompt;

        optsEl.innerHTML = '';
        q.options.forEach(opt => {
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'quiz-option';
            btn.textContent = opt;
            btn.addEventListener('click', () => onAnswer(btn, opt));
            optsEl.appendChild(btn);
        });
    }

    async function onAnswer(btn, choice) {
        if (busy) return;
        busy = true;
        const q = questions[idx];
        const isLast = idx === questions.length - 1;
        const body = {
            wordId: q.wordId,
            userAnswer: choice,
            correctAnswer: q.correctAnswer,
            correctSoFar: correctCount,
            total: questions.length,
            isLast
        };
        let resp;
        try {
            const r = await fetch('/quiz/answer', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(body)
            });
            resp = await r.json();
        } catch (e) {
            resp = { correct: choice === q.correctAnswer, correctAnswer: q.correctAnswer };
        }

        Array.from(optsEl.children).forEach(b => {
            b.disabled = true;
            if (b.textContent === q.correctAnswer) b.classList.add('is-correct');
            else b.classList.add('is-faded');
        });
        if (resp.correct) {
            btn.classList.remove('is-faded');
            btn.classList.add('is-correct');
            correctCount += 1;
            fbEl.textContent = 'Correct · +3 XP';
            fbEl.classList.add('is-correct');
        } else {
            btn.classList.remove('is-faded');
            btn.classList.add('is-wrong');
            fbEl.textContent = `Correct answer: ${resp.correctAnswer}`;
            fbEl.classList.add('is-wrong');
        }
        fbEl.hidden = false;
        correctEl.textContent = String(correctCount);

        setTimeout(() => {
            idx += 1;
            if (idx >= questions.length) finishQuiz();
            else renderQuestion();
        }, resp.correct ? 700 : 1400);
    }

    function finishQuiz() {
        playSec.hidden = true;
        progressFill.style.width = '100%';
        finalCorrect.textContent = String(correctCount);
        finalTotal.textContent = ` / ${questions.length}`;
        finalXp.textContent = `+${correctCount * 3} XP earned`;
        const pct = (correctCount / questions.length) * 100;
        let grade;
        if (pct === 100) grade = '🏆 Perfect run';
        else if (pct >= 80) grade = '✨ Great job';
        else if (pct >= 50) grade = '👍 Solid';
        else grade = '🌱 Keep going — you\'ll get there';
        finalGrade.textContent = grade;
        doneSec.hidden = false;
    }
})();
