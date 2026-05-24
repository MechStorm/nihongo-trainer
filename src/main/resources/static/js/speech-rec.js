(function () {
    var SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SR) {
        document.body.classList.add('speech-unsupported');
        return;
    }

    /* Kana → Romaji (Hepburn) */
    var KANA_MAP = {
        /* ── hiragana digraphs ── */
        'きゃ':'kya','きゅ':'kyu','きょ':'kyo',
        'しゃ':'sha','しゅ':'shu','しょ':'sho',
        'ちゃ':'cha','ちゅ':'chu','ちょ':'cho',
        'にゃ':'nya','にゅ':'nyu','にょ':'nyo',
        'ひゃ':'hya','ひゅ':'hyu','ひょ':'hyo',
        'みゃ':'mya','みゅ':'myu','みょ':'myo',
        'りゃ':'rya','りゅ':'ryu','りょ':'ryo',
        'ぎゃ':'gya','ぎゅ':'gyu','ぎょ':'gyo',
        'じゃ':'ja', 'じゅ':'ju', 'じょ':'jo',
        'ぢゃ':'ja', 'ぢゅ':'ju', 'ぢょ':'jo',
        'びゃ':'bya','びゅ':'byu','びょ':'byo',
        'ぴゃ':'pya','ぴゅ':'pyu','ぴょ':'pyo',
        /* hiragana monographs */
        'あ':'a','い':'i','う':'u','え':'e','お':'o',
        'か':'ka','き':'ki','く':'ku','け':'ke','こ':'ko',
        'さ':'sa','し':'shi','す':'su','せ':'se','そ':'so',
        'た':'ta','ち':'chi','つ':'tsu','て':'te','と':'to',
        'な':'na','に':'ni','ぬ':'nu','ね':'ne','の':'no',
        'は':'ha','ひ':'hi','ふ':'fu','へ':'he','ほ':'ho',
        'ま':'ma','み':'mi','む':'mu','め':'me','も':'mo',
        'や':'ya','ゆ':'yu','よ':'yo',
        'ら':'ra','り':'ri','る':'ru','れ':'re','ろ':'ro',
        'わ':'wa','ゐ':'i','ゑ':'e','を':'o',
        /* voiced */
        'が':'ga','ぎ':'gi','ぐ':'gu','げ':'ge','ご':'go',
        'ざ':'za','じ':'ji','ず':'zu','ぜ':'ze','ぞ':'zo',
        'だ':'da','ぢ':'ji','づ':'zu','で':'de','ど':'do',
        'ば':'ba','び':'bi','ぶ':'bu','べ':'be','ぼ':'bo',
        /* semi-voiced */
        'ぱ':'pa','ぴ':'pi','ぷ':'pu','ぺ':'pe','ぽ':'po',
        /* small vowels (standalone) */
        'ぁ':'a','ぃ':'i','ぅ':'u','ぇ':'e','ぉ':'o',
        /* katakana digraphs */
        'キャ':'kya','キュ':'kyu','キョ':'kyo',
        'シャ':'sha','シュ':'shu','ショ':'sho',
        'チャ':'cha','チュ':'chu','チョ':'cho',
        'ニャ':'nya','ニュ':'nyu','ニョ':'nyo',
        'ヒャ':'hya','ヒュ':'hyu','ヒョ':'hyo',
        'ミャ':'mya','ミュ':'myu','ミョ':'myo',
        'リャ':'rya','リュ':'ryu','リョ':'ryo',
        'ギャ':'gya','ギュ':'gyu','ギョ':'gyo',
        'ジャ':'ja', 'ジュ':'ju', 'ジョ':'jo',
        'ヂャ':'ja', 'ヂュ':'ju', 'ヂョ':'jo',
        'ビャ':'bya','ビュ':'byu','ビョ':'byo',
        'ピャ':'pya','ピュ':'pyu','ピョ':'pyo',
        'ファ':'fa', 'フィ':'fi', 'フェ':'fe', 'フォ':'fo',
        'ウィ':'wi', 'ウェ':'we', 'ウォ':'wo',
        'ティ':'ti', 'ディ':'di',
        /* katakana monographs */
        'ア':'a','イ':'i','ウ':'u','エ':'e','オ':'o',
        'カ':'ka','キ':'ki','ク':'ku','ケ':'ke','コ':'ko',
        'サ':'sa','シ':'shi','ス':'su','セ':'se','ソ':'so',
        'タ':'ta','チ':'chi','ツ':'tsu','テ':'te','ト':'to',
        'ナ':'na','ニ':'ni','ヌ':'nu','ネ':'ne','ノ':'no',
        'ハ':'ha','ヒ':'hi','フ':'fu','ヘ':'he','ホ':'ho',
        'マ':'ma','ミ':'mi','ム':'mu','メ':'me','モ':'mo',
        'ヤ':'ya','ユ':'yu','ヨ':'yo',
        'ラ':'ra','リ':'ri','ル':'ru','レ':'re','ロ':'ro',
        'ワ':'wa','ヲ':'o',
        /* voiced */
        'ガ':'ga','ギ':'gi','グ':'gu','ゲ':'ge','ゴ':'go',
        'ザ':'za','ジ':'ji','ズ':'zu','ゼ':'ze','ゾ':'zo',
        'ダ':'da','ヂ':'ji','ヅ':'zu','デ':'de','ド':'do',
        'バ':'ba','ビ':'bi','ブ':'bu','ベ':'be','ボ':'bo',
        /* semi-voiced */
        'パ':'pa','ピ':'pi','プ':'pu','ペ':'pe','ポ':'po',
        /* v-row */
        'ヴ':'v',
        /* small */
        'ァ':'a','ィ':'i','ゥ':'u','ェ':'e','ォ':'o',
    };

    var KANA_KEYS = Object.keys(KANA_MAP).sort(function (a, b) { return b.length - a.length; });

    function kanaToRomaji(str) {
        if (!str) return '';
        str = str.normalize('NFC');
        var result = '';
        var i = 0;
        var pendingDouble = false;

        while (i < str.length) {
            var ch = str[i];

            /* long vowel mark */
            if (ch === 'ー') { /* ー */
                var lastVowel = result.match(/[aeiou]$/);
                if (lastVowel) result += lastVowel[0];
                i++;
                continue;
            }

            /* sokuon っ / ッ */
            if (ch === 'っ' || ch === 'ッ') {
                pendingDouble = true;
                i++;
                continue;
            }

            /* ん / ン — n vs nn */
            if (ch === 'ん' || ch === 'ン') {
                var next = str[i + 1] || '';
                var vowelKana = /^[あいうえおアイウエオぁぃぅぇぉァィゥェォ]/;
                var yKana    = /^[やゆよヤユヨ]/;
                result += (vowelKana.test(next) || yKana.test(next)) ? 'nn' : 'n';
                i++;
                continue;
            }

            /* greedy match */
            var matched = false;
            for (var k = 0; k < KANA_KEYS.length; k++) {
                var key = KANA_KEYS[k];
                if (str.substr(i, key.length) === key) {
                    var rom = KANA_MAP[key];
                    if (pendingDouble && /^[bcdfghjklmnprstvwyz]/.test(rom)) {
                        result += rom[0] + rom;
                    } else {
                        result += rom;
                    }
                    pendingDouble = false;
                    i += key.length;
                    matched = true;
                    break;
                }
            }

            if (!matched) {
                if (pendingDouble) { result += 'tt'; pendingDouble = false; }
                result += ch;
                i++;
            }
        }

        return result;
    }

    /* Normalize */
    function normalize(s) {
        if (!s) return '';
        return s.toLowerCase().normalize('NFKC').replace(/[\s　「-』、。，．！？!?,.:;'"()[\]{}-]/g, '');
    }

    /* Levenshtein (space-optimised) */
    function levenshtein(a, b) {
        if (!a.length) return b.length;
        if (!b.length) return a.length;
        var prev = [];
        for (var j = 0; j <= b.length; j++) prev[j] = j;
        for (var i = 1; i <= a.length; i++) {
            var curr = [i];
            for (j = 1; j <= b.length; j++) {
                curr[j] = a[i - 1] === b[j - 1]
                    ? prev[j - 1]
                    : 1 + Math.min(prev[j], curr[j - 1], prev[j - 1]);
            }
            prev = curr;
        }
        return prev[b.length];
    }

    function ratioSimilarity(a, b) {
        if (!a && !b) return 1;
        if (!a || !b) return 0;
        var dist = levenshtein(a, b);
        return 1 - dist / Math.max(a.length, b.length);
    }

    /* Compare transcript with target */
    function compareWithTarget(transcript, targetJapanese, targetRomaji) {
        var normT   = normalize(transcript);
        var romT    = normalize(kanaToRomaji(transcript));
        var normJP  = normalize(targetJapanese);
        var romJP   = normalize(kanaToRomaji(targetJapanese));
        var normRom = normalize(targetRomaji);

        var scores = [];
        /* path 1: transcript vs japanese (both kana) */
        if (normJP) scores.push(ratioSimilarity(normT, normJP));
        /* path 2: transcript romaji vs target romaji */
        if (normRom) scores.push(ratioSimilarity(romT, normRom));
        /* path 3: transcript romaji vs japanese-converted romaji */
        if (romJP)  scores.push(ratioSimilarity(romT, romJP));
        /* path 4: raw transcript vs target romaji (rec may return latin) */
        if (normRom) scores.push(ratioSimilarity(normT, normRom));

        var best = scores.length ? Math.max.apply(null, scores) : 0;
        var display = normRom || romJP || normJP;
        return { matched: best >= 0.80, similarity: best, heard: transcript, display: display, romT: romT };
    }

    /* Toast (mirrors word-list.js / kanji-list.js pattern) */
    function showToast(msg, tone) {
        var toast = document.getElementById('app-floating-toast');
        if (!toast) {
            toast = document.createElement('div');
            toast.id = 'app-floating-toast';
            toast.className = 'app-toast-floating';
            document.body.appendChild(toast);
        }
        toast.textContent = msg;
        toast.className = 'app-toast-floating is-visible toast-' + (tone || 'info');
        clearTimeout(toast._hideTimer);
        toast._hideTimer = setTimeout(function () { toast.classList.remove('is-visible'); }, 2800);
    }

    /* Recording state */
    var activeRec = null;
    var activeBtn = null;

    function stopRecording() {
        if (activeRec) { try { activeRec.abort(); } catch (_) {} activeRec = null; }
        if (activeBtn) {
            activeBtn.classList.remove('is-recording');
            activeBtn.setAttribute('aria-label', 'Practice pronunciation');
            activeBtn = null;
        }
    }

    /* Event delegation */
    document.addEventListener('click', function (e) {
        var btn = e.target.closest('[data-speech]');
        if (!btn) return;
        e.preventDefault();
        e.stopPropagation();

        if (btn === activeBtn) { stopRecording(); return; }
        stopRecording();

        var targetJapanese = btn.dataset.speech || '';
        var targetRomaji   = btn.dataset.speechRomaji || '';
        if (!targetJapanese) return;

        /* Web Speech API requires a secure context (HTTPS or localhost). Over a LAN IP
           or plain http hostname Chrome rejects recognition with service-not-allowed. */
        if (!window.isSecureContext) {
            showToast('Speech needs a secure context — open the app via http://localhost or HTTPS', 'error');
            return;
        }

        var rec = new SR();
        rec.lang            = 'ja-JP';
        rec.continuous      = false;
        rec.interimResults  = false;
        rec.maxAlternatives = 3;

        activeRec = rec;
        activeBtn = btn;
        btn.classList.add('is-recording');
        btn.setAttribute('aria-label', 'Listening…');

        var gotResult = false;

        rec.onresult = function (event) {
            gotResult = true;
            var best = { matched: false, similarity: 0, heard: '', display: '', romT: '' };
            for (var i = 0; i < event.results[0].length; i++) {
                var t = event.results[0][i].transcript;
                var r = compareWithTarget(t, targetJapanese, targetRomaji);
                if (r.similarity > best.similarity) best = r;
            }
            if (best.matched) {
                showToast('✓ Matched: ' + (best.romT || best.heard) + ' (' + Math.round(best.similarity * 100) + '%)', 'success');
            } else {
                var heardDisplay = best.romT || best.heard || '?';
                showToast('✗ Heard: ' + heardDisplay + ' — expected: ' + best.display, 'error');
            }
            stopRecording();
        };

        rec.onerror = function (event) {
            console.warn('[Speech] recognition error:', event.error, event.message || '');
            /* aborted = benign (user re-clicked, or a new recognition replaced this one) — no toast */
            if (event.error === 'aborted') { stopRecording(); return; }
            var msgs = {
                'no-speech':             'No speech detected — try again',
                'not-allowed':           'Microphone blocked — allow mic access for this site in the browser',
                'service-not-allowed':   'Speech service blocked — use Chrome/Edge on http://localhost (not an IP) and allow the mic',
                'audio-capture':         'No microphone found — check that a mic is connected and enabled',
                'network':               'Network error — speech recognition needs an internet connection',
                'language-not-supported':'Japanese (ja-JP) recognition is not available in this browser',
                'bad-grammar':           'Recognition grammar error — try again',
            };
            showToast(msgs[event.error] || ('Recognition error: ' + event.error), event.error === 'no-speech' ? 'info' : 'error');
            stopRecording();
        };

        rec.onend = function () {
            if (!gotResult) stopRecording();
        };

        try {
            rec.start();
        } catch (err) {
            console.error('[Speech] start() failed', err);
            stopRecording();
            showToast('Could not start microphone', 'error');
        }
    });
})();
