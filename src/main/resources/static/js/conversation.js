(function () {
    var thread = document.getElementById('chat-messages');
    if (!thread) return;

    var convId = thread.dataset.convId;
    var chatForm = document.getElementById('chat-form');
    var chatInput = document.getElementById('chat-input');
    var hintChips = document.getElementById('hint-chips');
    var btnHint = document.getElementById('btn-hint');
    var btnSend = document.getElementById('btn-send');

    function escapeHtml(str) {
        return str
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    function scrollToBottom() {
        thread.scrollTop = thread.scrollHeight;
    }

    function createBubble(role, content, messageId) {
        var bubble = document.createElement('div');
        bubble.className = 'bubble ' + role;
        if (messageId) bubble.dataset.messageId = messageId;

        var contentDiv = document.createElement('div');
        contentDiv.className = 'bubble-content';
        contentDiv.textContent = content;
        bubble.appendChild(contentDiv);

        if (role === 'assistant') {
            var actions = document.createElement('div');
            actions.className = 'bubble-actions';

            var translateBtn = document.createElement('button');
            translateBtn.type = 'button';
            translateBtn.className = 'btn-translate';
            translateBtn.textContent = 'Translate';
            if (messageId) translateBtn.dataset.messageId = messageId;
            translateBtn.addEventListener('click', handleTranslate);
            actions.appendChild(translateBtn);

            var ttsBtn = document.createElement('button');
            ttsBtn.type = 'button';
            ttsBtn.className = 'tts-btn tts-inline';
            ttsBtn.setAttribute('aria-label', 'Play pronunciation');
            ttsBtn.textContent = '🔊';
            ttsBtn.dataset.tts = content;
            ttsBtn.addEventListener('click', function () {
                if (window.nihongoTTS) window.nihongoTTS.speak(content);
            });
            actions.appendChild(ttsBtn);

            bubble.appendChild(actions);

            var translationDiv = document.createElement('div');
            translationDiv.className = 'bubble-translation';
            translationDiv.style.display = 'none';
            bubble.appendChild(translationDiv);
        }

        return bubble;
    }

    function addLoadingBubble() {
        var bubble = document.createElement('div');
        bubble.className = 'bubble assistant loading';
        bubble.id = 'loading-bubble';
        var content = document.createElement('div');
        content.className = 'bubble-content';
        bubble.appendChild(content);
        thread.appendChild(bubble);
        scrollToBottom();
        return bubble;
    }

    function removeLoadingBubble() {
        var el = document.getElementById('loading-bubble');
        if (el) el.remove();
    }

    function setFormDisabled(disabled) {
        chatInput.disabled = disabled;
        btnSend.disabled = disabled;
        if (btnHint) btnHint.disabled = disabled;
    }

    function handleTranslate(e) {
        var messageId = e.currentTarget.dataset.messageId;
        if (!messageId) return;
        var bubble = e.currentTarget.closest('.bubble');
        var translationDiv = bubble ? bubble.querySelector('.bubble-translation') : null;
        if (!translationDiv) return;

        e.currentTarget.disabled = true;
        fetch('/conversation/message/' + messageId + '/translate', { method: 'POST' })
            .then(function (res) { return res.json(); })
            .then(function (data) {
                translationDiv.textContent = data.translation || '';
                translationDiv.style.display = 'block';
            })
            .catch(function () {
                translationDiv.textContent = 'Translation failed.';
                translationDiv.style.display = 'block';
            });
    }

    function renderHintChips(suggestions) {
        hintChips.innerHTML = '';
        suggestions.forEach(function (line) {
            var parts = line.split('—');
            var japanese = parts[0] ? parts[0].trim() : line.trim();
            var chip = document.createElement('button');
            chip.type = 'button';
            chip.className = 'hint-chip';
            chip.textContent = line.trim();
            chip.dataset.japanese = japanese;
            chip.addEventListener('click', function () {
                chatInput.value = japanese;
                chatInput.focus();
                hintChips.innerHTML = '';
            });
            hintChips.appendChild(chip);
        });
    }

    if (btnHint) {
        btnHint.addEventListener('click', function () {
            btnHint.disabled = true;
            hintChips.innerHTML = '';
            fetch('/conversation/' + convId + '/suggest', { method: 'POST' })
                .then(function (res) { return res.json(); })
                .then(function (data) {
                    renderHintChips(data.suggestions || []);
                })
                .catch(function () {
                    /* ignore hint errors silently */
                })
                .finally(function () {
                    btnHint.disabled = false;
                });
        });
    }

    chatForm.addEventListener('submit', function (e) {
        e.preventDefault();
        var text = chatInput.value.trim();
        if (!text) return;

        thread.appendChild(createBubble('user', text, null));
        chatInput.value = '';
        hintChips.innerHTML = '';
        scrollToBottom();
        setFormDisabled(true);
        addLoadingBubble();

        fetch('/conversation/' + convId + '/message', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userText: text })
        })
            .then(function (res) {
                if (!res.ok) throw new Error('HTTP ' + res.status);
                return res.json();
            })
            .then(function (data) {
                removeLoadingBubble();
                thread.appendChild(createBubble('assistant', data.content, data.id));
                scrollToBottom();
            })
            .catch(function (err) {
                removeLoadingBubble();
                var errBubble = createBubble('assistant',
                    'Error: ' + (err.message || 'Request failed. Check logs.'), null);
                thread.appendChild(errBubble);
                scrollToBottom();
            })
            .finally(function () {
                setFormDisabled(false);
                chatInput.focus();
            });
    });

    chatInput.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            chatForm.dispatchEvent(new Event('submit'));
        }
    });

    // Attach translate handler to server-rendered bubbles
    document.querySelectorAll('.btn-translate').forEach(function (btn) {
        btn.addEventListener('click', handleTranslate);
    });

    // Attach TTS to server-rendered assistant bubbles
    document.querySelectorAll('.bubble.assistant .tts-btn').forEach(function (btn) {
        btn.addEventListener('click', function () {
            var text = btn.dataset.tts;
            if (text && window.nihongoTTS) window.nihongoTTS.speak(text);
        });
    });

    scrollToBottom();
})();
