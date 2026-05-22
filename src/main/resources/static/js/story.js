(function () {
    'use strict';

    function escHtml(str) {
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function escRegex(str) {
        return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    }

    /* Generate-form spinner (story-new page) */
    const genForm = document.getElementById('generate-form');
    const genBtn = document.getElementById('generate-btn');
    const genSpinner = document.getElementById('generate-spinner');
    if (genForm && genBtn && genSpinner) {
        genForm.addEventListener('submit', function () {
            genBtn.disabled = true;
            genSpinner.hidden = false;
        });
    }

    /* Regenerate-form spinner (story detail page) */
    const regenForm = document.querySelector('.story-regen-form');
    if (regenForm) {
        regenForm.addEventListener('submit', function (e) {
            const btn = regenForm.querySelector('button[type=submit]');
            if (btn) {
                btn.disabled = true;
                btn.textContent = 'Regenerating…';
            }
        });
    }

    /* Story body: furigana + vocab popup */
    const bodyEl = document.getElementById('story-body');
    if (!bodyEl) return;

    const furiganaJson = bodyEl.getAttribute('data-furigana-json') || '[]';
    let furiganaList = [];
    try { furiganaList = JSON.parse(furiganaJson); } catch (_) {}

    // Step 1 – apply furigana by replacing kanji tokens with <ruby>
    if (furiganaList.length > 0) {
        let html = escHtml(bodyEl.textContent);
        furiganaList.forEach(function (f) {
            if (!f.kanji || !f.reading) return;
            const re = new RegExp(escRegex(escHtml(f.kanji)), 'g');
            html = html.replace(re,
                '<ruby>' + escHtml(f.kanji) + '<rt>' + escHtml(f.reading) + '</rt></ruby>');
        });
        bodyEl.innerHTML = html;
    }

    // Step 2 – vocab popup: walk text nodes, wrap first occurrence of each word
    const vocabItems = document.querySelectorAll('.story-vocab-item');
    const vocabList = [];
    vocabItems.forEach(function (item) {
        const jp = item.querySelector('.vocab-japanese');
        const ro = item.querySelector('.vocab-romaji');
        const tr = item.querySelector('.vocab-translation');
        if (jp) {
            vocabList.push({
                japanese: jp.textContent.trim(),
                romaji: ro ? ro.textContent.trim() : '',
                translation: tr ? tr.textContent.trim() : ''
            });
        }
    });

    function wrapFirstOccurrence(root, word, romaji, translation) {
        const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, null, false);
        let node;
        while ((node = walker.nextNode())) {
            const idx = node.textContent.indexOf(word);
            if (idx === -1) continue;
            const before = node.textContent.slice(0, idx);
            const after = node.textContent.slice(idx + word.length);
            const span = document.createElement('span');
            span.className = 'vocab-word';
            span.textContent = word;
            span.dataset.translation = translation;
            span.dataset.romaji = romaji;
            const parent = node.parentNode;
            parent.insertBefore(document.createTextNode(before), node);
            parent.insertBefore(span, node);
            parent.insertBefore(document.createTextNode(after), node);
            parent.removeChild(node);
            return true;
        }
        return false;
    }

    vocabList.forEach(function (v) {
        wrapFirstOccurrence(bodyEl, v.japanese, v.romaji, v.translation);
    });

    // Show popup on click
    let activePopup = null;
    bodyEl.addEventListener('click', function (e) {
        const target = e.target.closest('.vocab-word');
        if (activePopup) {
            activePopup.remove();
            activePopup = null;
        }
        if (!target) return;
        const popup = document.createElement('div');
        popup.className = 'vocab-popup';
        const jp = escHtml(target.textContent);
        const ro = target.dataset.romaji ? '<em>' + escHtml(target.dataset.romaji) + '</em> · ' : '';
        popup.innerHTML = '<strong>' + jp + '</strong><br>' + ro + escHtml(target.dataset.translation || '');
        target.appendChild(popup);
        activePopup = popup;
        e.stopPropagation();
    });

    document.addEventListener('click', function () {
        if (activePopup) { activePopup.remove(); activePopup = null; }
    });

    /* Quiz */
    const quizForm = document.getElementById('quiz-form');
    const quizScore = document.getElementById('quiz-score');

    if (quizForm) {
        // Build radio options from data attrs
        document.querySelectorAll('.quiz-question').forEach(function (qEl) {
            const optionsJson = qEl.getAttribute('data-options') || '[]';
            let options = [];
            try { options = JSON.parse(optionsJson); } catch (_) {}
            const container = qEl.querySelector('.quiz-options');
            const qId = qEl.getAttribute('data-question-id');
            options.forEach(function (opt) {
                const label = document.createElement('label');
                label.className = 'quiz-option';
                const radio = document.createElement('input');
                radio.type = 'radio';
                radio.name = 'q_' + qId;
                radio.value = opt;
                label.appendChild(radio);
                label.appendChild(document.createTextNode(' ' + opt));
                container.appendChild(label);
            });
        });

        quizForm.addEventListener('submit', function (e) {
            e.preventDefault();
            const answers = {};
            document.querySelectorAll('.quiz-question').forEach(function (qEl) {
                const qId = qEl.getAttribute('data-question-id');
                const checked = qEl.querySelector('input[type=radio]:checked');
                if (checked) answers[qId] = checked.value;
            });

            const storyId = window.location.pathname.split('/')[2];
            fetch('/stories/' + storyId + '/quiz', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ answers: answers })
            })
                .then(function (r) { return r.json(); })
                .then(function (result) {
                    const perQ = result.perQuestion || {};
                    document.querySelectorAll('.quiz-question').forEach(function (qEl) {
                        const qId = qEl.getAttribute('data-question-id');
                        const correct = perQ[qId];
                        const correctAnswer = qEl.getAttribute('data-correct');
                        qEl.querySelectorAll('.quiz-option').forEach(function (label) {
                            const radio = label.querySelector('input');
                            const val = radio ? radio.value : '';
                            if (val === correctAnswer) {
                                label.classList.add('is-correct');
                            } else if (radio && radio.checked && !correct) {
                                label.classList.add('is-wrong');
                            }
                            if (radio) radio.disabled = true;
                        });
                    });
                    if (quizScore) {
                        quizScore.textContent = 'Score: ' + result.correct + ' / ' + result.total;
                        quizScore.hidden = false;
                    }
                    quizForm.querySelector('button[type=submit]').disabled = true;
                })
                .catch(function () {
                    if (quizScore) {
                        quizScore.textContent = 'Failed to submit quiz. Please try again.';
                        quizScore.hidden = false;
                    }
                });
        });
    }

    /* Add vocab to dictionary */
    document.querySelectorAll('.btn-vocab-add').forEach(function (btn) {
        btn.addEventListener('click', function () {
            const vocabId = btn.getAttribute('data-vocab-id');
            fetch('/stories/vocab/' + vocabId + '/add', { method: 'POST' })
                .then(function (r) { return r.json(); })
                .then(function (res) {
                    btn.replaceWith(
                        Object.assign(document.createElement('span'), {
                            className: 'btn-vocab-added',
                            textContent: res.ok ? '✓ Added' : '✓ Already exists'
                        })
                    );
                })
                .catch(function () {
                    btn.textContent = 'Error';
                });
        });
    });
})();
