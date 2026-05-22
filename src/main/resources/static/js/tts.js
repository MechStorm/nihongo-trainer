(function () {
    if (!('speechSynthesis' in window)) {
        console.warn('[TTS] speechSynthesis not supported in this browser');
        return;
    }

    let cachedVoice = null;
    let warnedNoJa = false;

    function loadVoices() {
        const voices = speechSynthesis.getVoices();
        cachedVoice = voices.find(v => v.lang === 'ja-JP')
            || voices.find(v => v.lang && v.lang.toLowerCase().startsWith('ja'))
            || null;
        if (!cachedVoice && !warnedNoJa && voices.length > 0) {
            warnedNoJa = true;
            console.warn(
                '[TTS] No Japanese voice installed on this system. ' +
                'Browser will fall back to the default voice which usually does not pronounce kanji correctly. ' +
                'On Windows: Settings → Time & Language → Speech → Add voice → Japanese.'
            );
        }
    }

    loadVoices();
    if (speechSynthesis.onvoiceschanged !== undefined) {
        speechSynthesis.addEventListener('voiceschanged', loadVoices);
    }

    function speak(text, btn) {
        if (!text) return;
        speechSynthesis.cancel();

        const u = new SpeechSynthesisUtterance(text);
        u.lang = 'ja-JP';
        u.rate = 0.95;
        if (cachedVoice) u.voice = cachedVoice;

        if (btn) {
            btn.classList.add('is-speaking');
            const clear = () => btn.classList.remove('is-speaking');
            u.onend = clear;
            u.onerror = (e) => {
                clear();
                console.error('[TTS] utterance error', e);
            };
        }

        try {
            speechSynthesis.speak(u);
            console.debug('[TTS] speaking:', text, 'voice:', cachedVoice ? cachedVoice.name + ' (' + cachedVoice.lang + ')' : 'system default');
        } catch (err) {
            console.error('[TTS] speak() threw', err);
        }
    }

    document.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-tts]');
        if (!btn) return;
        e.preventDefault();
        e.stopPropagation();
        speak(btn.dataset.tts, btn);
    });

    window.nihongoTTS = { speak, getVoice: () => cachedVoice };
})();
