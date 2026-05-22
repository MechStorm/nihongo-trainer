document.addEventListener('DOMContentLoaded', () => {
    const canvas = document.getElementById('kanji-canvas');
    if (!canvas) return;

    const ctx = canvas.getContext('2d');
    const ghost = document.querySelector('.kanji-ghost');
    const overlay = document.getElementById('kanji-overlay');
    const info = document.getElementById('kanji-info');
    const toast = document.getElementById('kanji-toast');
    const strokeBadge = document.getElementById('stroke-count');
    const btnClear = document.getElementById('btn-clear');
    const btnStencil = document.getElementById('btn-stencil');
    const btnHint = document.getElementById('btn-hint');
    const btnAnimate = document.getElementById('btn-animate');
    const btnDone = document.getElementById('btn-done');

    const card = document.querySelector('.kanji-card');
    const kanjiSource = card ? card.getAttribute('data-source') : null;
    const kanjiCardId = card ? card.getAttribute('data-kanji-id') : null;
    const reportKanjiId = (kanjiSource === 'kanji' && kanjiCardId) ? Number(kanjiCardId) : null;
    const rawNextHref = card ? card.dataset.nextHref : null;
    const nextHref = (rawNextHref && rawNextHref !== 'null') ? rawNextHref : '/kanji-draw';

    const levelSelect = document.getElementById('kanji-level-select');
    if (levelSelect && levelSelect.form) {
        levelSelect.addEventListener('change', () => levelSelect.form.submit());
    }

    const targetChar = ghost ? ghost.textContent.trim() : '';
    // Shared promise: V3a (badge) and V3b (overlay decision) both await it.
    const kanjivgIndex = targetChar
        ? fetch('/kanjivg/index.json', { cache: 'force-cache' })
            .then(r => r.ok ? r.json() : null)
            .catch(() => null)
        : Promise.resolve(null);

    if (strokeBadge && targetChar) {
        kanjivgIndex.then(idx => {
            const n = idx && idx[targetChar];
            if (typeof n === 'number' && n > 0) {
                strokeBadge.textContent = n === 1 ? '1 stroke' : `${n} strokes`;
                strokeBadge.hidden = false;
            }
        });
    }

    if (btnHint && targetChar) {
        btnHint.disabled = true;
        kanjivgIndex.then(idx => {
            if (idx && idx[targetChar] > 0) {
                btnHint.disabled = false;
            } else {
                btnHint.title = 'No vector data for this kanji';
            }
        });
    }

    let drawing = false;
    let lastX = 0, lastY = 0;
    const userStrokes = [];
    let currentStroke = null;

    ctx.lineWidth = 8;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.strokeStyle = getComputedStyle(document.documentElement)
        .getPropertyValue('--accent').trim() || '#e06c9f';

    function getPos(e) {
        const rect = canvas.getBoundingClientRect();
        return {
            x: (e.clientX - rect.left) * (canvas.width / rect.width),
            y: (e.clientY - rect.top) * (canvas.height / rect.height)
        };
    }

    function resetUserStrokes() {
        userStrokes.length = 0;
        currentStroke = null;
    }

    function endCurrentStroke() {
        if (currentStroke && currentStroke.length > 0) {
            userStrokes.push(currentStroke);
        }
        currentStroke = null;
        drawing = false;
        if (hintOn) updateHintHighlight();
    }

    canvas.addEventListener('pointerdown', (e) => {
        drawing = true;
        const p = getPos(e);
        lastX = p.x;
        lastY = p.y;
        currentStroke = [{ x: p.x, y: p.y }];
        canvas.setPointerCapture(e.pointerId);
    });

    canvas.addEventListener('pointermove', (e) => {
        if (!drawing) return;
        const p = getPos(e);
        ctx.beginPath();
        ctx.moveTo(lastX, lastY);
        ctx.lineTo(p.x, p.y);
        ctx.stroke();
        lastX = p.x;
        lastY = p.y;
        if (currentStroke) currentStroke.push({ x: p.x, y: p.y });
    });

    canvas.addEventListener('pointerup', endCurrentStroke);
    canvas.addEventListener('pointercancel', endCurrentStroke);

    btnClear.addEventListener('click', () => {
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        resetUserStrokes();
        toast.hidden = true;
        toast.textContent = '';
        toast.className = 'kanji-toast';
        if (hintOn) updateHintHighlight();
    });

    const SVG_NS = 'http://www.w3.org/2000/svg';
    const STROKE_DURATION_MS = 450;
    const STROKE_STAGGER_MS = 350;
    let stencilOn = false;
    let hintOn = false;
    let overlayPathsLoaded = false;
    let overlayLoadInFlight = null;

    function loadOverlayPaths() {
        if (overlayPathsLoaded || !targetChar || !overlay) return Promise.resolve(true);
        if (overlayLoadInFlight) return overlayLoadInFlight;
        const cp = targetChar.codePointAt(0);
        const hex = cp.toString(16).padStart(5, '0');
        overlayLoadInFlight = fetch(`/kanjivg/${hex}.svg`, { cache: 'force-cache' })
            .then(r => r.ok ? r.text() : null)
            .then(svgText => {
                if (!svgText) return false;
                const doc = new DOMParser().parseFromString(svgText, 'image/svg+xml');
                const group = doc.querySelector('g[id^="kvg:StrokePaths_"]');
                if (!group) return false;
                const paths = group.querySelectorAll('path');
                if (!paths.length) return false;
                paths.forEach(src => {
                    const d = src.getAttribute('d');
                    if (!d) return;
                    const node = document.createElementNS(SVG_NS, 'path');
                    node.setAttribute('d', d);
                    overlay.appendChild(node);
                });
                overlayPathsLoaded = true;
                return true;
            })
            .catch(() => false);
        return overlayLoadInFlight;
    }

    function animateOverlayStrokes() {
        const paths = overlay.querySelectorAll('path');
        paths.forEach((p, i) => {
            const L = p.getTotalLength();
            p.style.transition = 'none';
            p.style.strokeDasharray = L;
            p.style.strokeDashoffset = L;
            // Force layout so the next assignment animates from the dashed state.
            void p.getBoundingClientRect();
            p.style.transition = `stroke-dashoffset ${STROKE_DURATION_MS}ms ease-out ${i * STROKE_STAGGER_MS}ms`;
            p.style.strokeDashoffset = '0';
        });
    }

    function applyStencilStyle() {
        overlay.querySelectorAll('path').forEach(p => {
            p.style.transition = 'none';
            p.style.strokeDasharray = 'none';
            p.style.strokeDashoffset = '0';
        });
    }

    function totalAnimationMs(strokeCount) {
        if (strokeCount <= 0) return 0;
        return (strokeCount - 1) * STROKE_STAGGER_MS + STROKE_DURATION_MS;
    }

    function updateHintHighlight() {
        const paths = overlay.querySelectorAll('path');
        paths.forEach(p => p.classList.remove('is-next'));
        const idx = userStrokes.length;
        if (idx >= 0 && idx < paths.length) {
            paths[idx].classList.add('is-next');
        }
    }

    function applyHintBaseStyle() {
        overlay.classList.remove('stencil-mode');
        overlay.querySelectorAll('path').forEach(p => {
            p.style.transition = 'none';
            p.style.strokeDasharray = 'none';
            p.style.strokeDashoffset = '0';
        });
    }

    function clearOverlayModes() {
        overlay.classList.remove('stencil-mode', 'hint-mode');
        overlay.querySelectorAll('path.is-next').forEach(p => p.classList.remove('is-next'));
    }

    btnStencil.addEventListener('click', async () => {
        if (stencilOn) {
            clearOverlayModes();
            overlay.setAttribute('hidden', '');
            if (ghost) ghost.hidden = true;
            stencilOn = false;
            btnStencil.textContent = 'Stencil';
            return;
        }

        const idx = await kanjivgIndex;
        const hasKanjiVG = !!(idx && targetChar && idx[targetChar] > 0);

        if (hasKanjiVG) {
            const ok = await loadOverlayPaths();
            if (ok) {
                if (hintOn) {
                    hintOn = false;
                    if (btnHint) btnHint.textContent = 'Hint';
                }
                applyStencilStyle();
                overlay.classList.remove('hint-mode');
                overlay.querySelectorAll('path.is-next').forEach(p => p.classList.remove('is-next'));
                overlay.classList.add('stencil-mode');
                overlay.removeAttribute('hidden');
                stencilOn = true;
                btnStencil.textContent = 'Hide stencil';
                return;
            }
        }
        if (ghost) ghost.hidden = false;
        stencilOn = true;
        btnStencil.textContent = 'Hide stencil';
    });

    if (btnHint) btnHint.addEventListener('click', async () => {
        if (hintOn) {
            overlay.classList.remove('hint-mode');
            overlay.querySelectorAll('path.is-next').forEach(p => p.classList.remove('is-next'));
            // If stencil is also engaged, keep overlay visible in stencil style; otherwise hide it.
            if (stencilOn) {
                applyStencilStyle();
                overlay.classList.add('stencil-mode');
            } else {
                overlay.setAttribute('hidden', '');
            }
            hintOn = false;
            btnHint.textContent = 'Hint';
            return;
        }

        const idx = await kanjivgIndex;
        const hasKanjiVG = !!(idx && targetChar && idx[targetChar] > 0);
        if (!hasKanjiVG) return; // button is also disabled in this case; defensive

        const ok = await loadOverlayPaths();
        if (!ok) return;

        if (stencilOn) {
            stencilOn = false;
            btnStencil.textContent = 'Stencil';
        }
        applyHintBaseStyle();
        overlay.classList.add('hint-mode');
        overlay.removeAttribute('hidden');
        updateHintHighlight();
        hintOn = true;
        btnHint.textContent = 'Hide hint';
    });

    btnAnimate.addEventListener('click', async () => {
        const idx = await kanjivgIndex;
        const hasKanjiVG = !!(idx && targetChar && idx[targetChar] > 0);

        if (!hasKanjiVG) {
            if (ghost) {
                ghost.hidden = false;
                setTimeout(() => {
                    if (!stencilOn) ghost.hidden = true;
                }, 1500);
            }
            return;
        }

        const ok = await loadOverlayPaths();
        if (!ok) return;

        btnAnimate.disabled = true;
        overlay.classList.remove('stencil-mode', 'hint-mode');
        overlay.querySelectorAll('path.is-next').forEach(p => p.classList.remove('is-next'));
        overlay.removeAttribute('hidden');
        animateOverlayStrokes();

        const strokes = overlay.querySelectorAll('path').length;
        setTimeout(() => {
            if (stencilOn) {
                applyStencilStyle();
                overlay.classList.add('stencil-mode');
            } else if (hintOn) {
                applyHintBaseStyle();
                overlay.classList.add('hint-mode');
                updateHintHighlight();
            } else {
                overlay.setAttribute('hidden', '');
            }
            btnAnimate.disabled = false;
        }, totalAnimationMs(strokes) + 200);
    });

    function dilate(bin, W, H, R) {
        const tmp = new Uint8Array(W * H);
        for (let y = 0; y < H; y++) {
            let cnt = 0;
            for (let xx = 0; xx <= Math.min(R, W - 1); xx++) cnt += bin[y * W + xx];
            tmp[y * W] = cnt > 0 ? 1 : 0;
            for (let x = 1; x < W; x++) {
                if (x - 1 - R >= 0) cnt -= bin[y * W + (x - 1 - R)];
                if (x + R < W)       cnt += bin[y * W + (x + R)];
                tmp[y * W + x] = cnt > 0 ? 1 : 0;
            }
        }
        const out = new Uint8Array(W * H);
        for (let x = 0; x < W; x++) {
            let cnt = 0;
            for (let yy = 0; yy <= Math.min(R, H - 1); yy++) cnt += tmp[yy * W + x];
            out[x] = cnt > 0 ? 1 : 0;
            for (let y = 1; y < H; y++) {
                if (y - 1 - R >= 0) cnt -= tmp[(y - 1 - R) * W + x];
                if (y + R < H)       cnt += tmp[(y + R) * W + x];
                out[y * W + x] = cnt > 0 ? 1 : 0;
            }
        }
        return out;
    }

    function erode(bin, W, H, R) {
        const inv = new Uint8Array(bin.length);
        for (let i = 0; i < bin.length; i++) inv[i] = bin[i] ? 0 : 1;
        const d = dilate(inv, W, H, R);
        const out = new Uint8Array(bin.length);
        for (let i = 0; i < bin.length; i++) out[i] = d[i] ? 0 : 1;
        return out;
    }

    function computeScore(userCanvas, targetChar, ghostEl) {
        const W = userCanvas.width, H = userCanvas.height;
        const n = W * H;

        const ref = document.createElement('canvas');
        ref.width = W; ref.height = H;
        const refCtx = ref.getContext('2d');
        const cs = getComputedStyle(ghostEl);
        refCtx.font = `${cs.fontStyle} ${cs.fontWeight} 240px ${cs.fontFamily}`;
        refCtx.textAlign = 'center';
        refCtx.textBaseline = 'middle';
        refCtx.fillStyle = '#000';
        refCtx.fillText(targetChar, W / 2, H / 2);

        const userPx = userCanvas.getContext('2d').getImageData(0, 0, W, H).data;
        const refPx  = refCtx.getImageData(0, 0, W, H).data;
        const userBin = new Uint8Array(n);
        const refBin  = new Uint8Array(n);
        let userTotal = 0, refTotal = 0;
        for (let i = 0; i < n; i++) {
            userBin[i] = userPx[i * 4 + 3] > 20 ? 1 : 0;
            refBin[i]  = refPx[i * 4 + 3]  > 20 ? 1 : 0;
            userTotal += userBin[i];
            refTotal  += refBin[i];
        }
        if (refTotal === 0 || userTotal === 0) return 0;

        let skeleton = erode(refBin, W, H, 7);
        let skelTotal = skeleton.reduce((s, v) => s + v, 0);
        if (skelTotal < 80) {
            skeleton = erode(refBin, W, H, 4);
            skelTotal = skeleton.reduce((s, v) => s + v, 0);
        }
        if (skelTotal < 40) {
            skeleton = refBin;   // fallback: very thin strokes, use original
            skelTotal = refTotal;
        }

        const userDil = dilate(userBin, W, H, 14);

        const skelDil = dilate(skeleton, W, H, 5);

        let recall = 0;
        for (let i = 0; i < n; i++) if (skeleton[i] && userDil[i]) recall++;
        recall /= skelTotal;

        let precision = 0;
        for (let i = 0; i < n; i++) if (userBin[i] && skelDil[i]) precision++;
        precision /= userTotal;

        if (recall + precision === 0) return 0;
        const f1 = 2 * recall * precision / (recall + precision);

        const MAX_DENSITY = 0.25;
        const userDensity = userTotal / n;
        const penalty = userDensity > MAX_DENSITY ? MAX_DENSITY / userDensity : 1.0;

        return f1 * penalty;
    }

    const STROKE_SAMPLES = 24;          // resample length used for both sides
    const POSITION_TOLERANCE_PX = 60;   // mean distance at which similarity → 0
    const KANJIVG_SVG_SIZE = 109;       // KanjiVG viewBox edge

    function polylineLength(pts) {
        let L = 0;
        for (let i = 1; i < pts.length; i++) {
            L += Math.hypot(pts[i].x - pts[i-1].x, pts[i].y - pts[i-1].y);
        }
        return L;
    }

    function resamplePolyline(pts, N) {
        if (pts.length === 0) return [];
        if (pts.length === 1) return Array.from({ length: N }, () => ({ x: pts[0].x, y: pts[0].y }));
        const cum = [0];
        for (let i = 1; i < pts.length; i++) {
            cum.push(cum[i-1] + Math.hypot(pts[i].x - pts[i-1].x, pts[i].y - pts[i-1].y));
        }
        const total = cum[cum.length - 1];
        if (total === 0) return Array.from({ length: N }, () => ({ x: pts[0].x, y: pts[0].y }));
        const out = [];
        for (let i = 0; i < N; i++) {
            const target = (i / (N - 1)) * total;
            let j = 1;
            while (j < cum.length && cum[j] < target) j++;
            if (j >= cum.length) { out.push({ x: pts[pts.length-1].x, y: pts[pts.length-1].y }); continue; }
            const span = cum[j] - cum[j-1];
            const t = span > 0 ? (target - cum[j-1]) / span : 0;
            out.push({
                x: pts[j-1].x + t * (pts[j].x - pts[j-1].x),
                y: pts[j-1].y + t * (pts[j].y - pts[j-1].y)
            });
        }
        return out;
    }

    function strokeSimilarity(userSamples, refSamples) {
        if (userSamples.length === 0 || refSamples.length === 0) return 0;
        let sum = 0;
        for (let i = 0; i < refSamples.length; i++) {
            sum += Math.hypot(userSamples[i].x - refSamples[i].x, userSamples[i].y - refSamples[i].y);
        }
        const mean = sum / refSamples.length;
        return Math.max(0, 1 - mean / POSITION_TOLERANCE_PX);
    }

    function directionMatch(userSamples, refSamples) {
        const ux = userSamples[userSamples.length-1].x - userSamples[0].x;
        const uy = userSamples[userSamples.length-1].y - userSamples[0].y;
        const rx = refSamples[refSamples.length-1].x - refSamples[0].x;
        const ry = refSamples[refSamples.length-1].y - refSamples[0].y;
        const ul = Math.hypot(ux, uy);
        const rl = Math.hypot(rx, ry);
        if (ul < 1 || rl < 1) return 1;
        return Math.max(0, (ux * rx + uy * ry) / (ul * rl));
    }

    function lengthRatio(userPts, refPts) {
        const ul = polylineLength(userPts);
        const rl = polylineLength(refPts);
        if (rl < 1) return 1;
        return Math.min(ul, rl) / Math.max(ul, rl);
    }

    function countFactor(userLen, refLen) {
        if (userLen === refLen) return 1.0;
        return Math.max(0.4, 1 - 0.2 * Math.abs(userLen - refLen));
    }

    function orderFactor(userResampled, refResampled) {
        const n = Math.min(userResampled.length, refResampled.length);
        if (n === 0) return 0;
        let correct = 0;
        for (let i = 0; i < n; i++) {
            let bestJ = -1, bestSim = -1;
            for (let j = 0; j < refResampled.length; j++) {
                const s = strokeSimilarity(userResampled[i], refResampled[j]);
                if (s > bestSim) { bestSim = s; bestJ = j; }
            }
            if (bestJ === i) correct++;
        }
        return correct / n;
    }

    function extractReferenceStrokes() {
        const scale = canvas.width / KANJIVG_SVG_SIZE;
        const paths = overlay ? overlay.querySelectorAll('path') : [];
        const strokes = [];
        paths.forEach(p => {
            const L = p.getTotalLength();
            if (!L) return;
            const samples = [];
            for (let i = 0; i < STROKE_SAMPLES; i++) {
                const t = i / (STROKE_SAMPLES - 1);
                const pt = p.getPointAtLength(t * L);
                samples.push({ x: pt.x * scale, y: pt.y * scale });
            }
            strokes.push(samples);
        });
        return strokes;
    }

    function computeKanjiVGScore(userStrokesArg, refStrokes) {
        if (refStrokes.length === 0 || userStrokesArg.length === 0) return 0;

        const userResampled = userStrokesArg.map(s => resamplePolyline(s, STROKE_SAMPLES));
        const refResampled = refStrokes; // already at STROKE_SAMPLES

        const n = Math.min(userResampled.length, refResampled.length);
        let perStrokeSum = 0;
        for (let i = 0; i < n; i++) {
            const sim = strokeSimilarity(userResampled[i], refResampled[i]);
            const dir = directionMatch(userResampled[i], refResampled[i]);
            const len = lengthRatio(userStrokesArg[i], refStrokes[i]);
            perStrokeSum += sim * dir * (0.5 + 0.5 * len);
        }
        const meanPerStroke = perStrokeSum / n;

        const ordF = orderFactor(userResampled, refResampled);
        const cF = countFactor(userResampled.length, refResampled.length);

        return Math.max(0, Math.min(1, meanPerStroke * ordF * cF));
    }

    btnDone.addEventListener('click', async () => {
        btnDone.disabled = true;
        const target = ghost ? ghost.textContent.trim() : '';

        let score = 0;
        let usedV3c = false;
        if (target) {
            const idx = await kanjivgIndex;
            const hasKanjiVG = !!(idx && idx[target] > 0);
            if (hasKanjiVG && userStrokes.length > 0) {
                const ok = await loadOverlayPaths();
                if (ok) {
                    const refStrokes = extractReferenceStrokes();
                    if (refStrokes.length > 0) {
                        score = computeKanjiVGScore(userStrokes, refStrokes);
                        usedV3c = true;
                    }
                }
            }
            if (!usedV3c) {
                score = computeScore(canvas, target, ghost);
            }
        }

        const body = { score };
        if (reportKanjiId !== null) body.kanjiId = reportKanjiId;

        fetch('/kanji-draw/done', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        })
        .then(r => r.json())
        .then(data => {
            const pct = Math.round(data.score * 100);
            toast.hidden = false;
            if (data.awarded) {
                toast.className = 'kanji-toast toast-success';
                const perKanji = (reportKanjiId !== null && typeof data.kanjiTimesDrawn === 'number' && data.kanjiTimesDrawn > 0)
                    ? ` · This kanji ×${data.kanjiTimesDrawn}`
                    : '';
                toast.textContent = `Similarity ${pct}% · +5 XP · Total ${data.kanjiDrawn}${perKanji}`;
                setTimeout(() => { window.location.href = nextHref; }, 1800);
            } else {
                toast.className = 'kanji-toast toast-warning';
                toast.textContent = `Similarity ${pct}% — try again`;
                ctx.clearRect(0, 0, canvas.width, canvas.height);
                resetUserStrokes();
                btnDone.disabled = false;
            }
        })
        .catch(() => { btnDone.disabled = false; });
    });
});
