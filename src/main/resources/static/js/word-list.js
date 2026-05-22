(function () {
    function ensureToast() {
        let el = document.getElementById('app-floating-toast');
        if (el) return el;
        el = document.createElement('div');
        el.id = 'app-floating-toast';
        el.className = 'app-toast-floating';
        el.setAttribute('role', 'status');
        document.body.appendChild(el);
        return el;
    }

    function showToast(message, tone) {
        const el = ensureToast();
        el.textContent = message;
        el.className = 'app-toast-floating is-visible ' + ('toast-' + (tone || 'info'));
        clearTimeout(el._hide);
        el._hide = setTimeout(() => {
            el.classList.remove('is-visible');
        }, 2400);
    }

    function applyExample(id, example, translation) {
        const block = document.querySelector('[data-example-block="' + id + '"]');
        if (!block) return;
        const ex = block.querySelector('.example-text');
        const tr = block.querySelector('.example-translation');
        if (ex) {
            ex.textContent = example;
            if (example && example.length > 0) ex.removeAttribute('hidden');
            else ex.setAttribute('hidden', '');
        }
        if (tr) {
            tr.textContent = translation;
            if (translation && translation.length > 0) tr.removeAttribute('hidden');
            else tr.setAttribute('hidden', '');
        }
    }

    document.addEventListener('click', async (e) => {
        const btn = e.target.closest('[data-ai-regenerate-example]');
        if (!btn) return;
        e.preventDefault();
        if (btn.disabled) return;

        const id = btn.getAttribute('data-word-id');
        if (!id) return;

        btn.disabled = true;
        const originalText = btn.textContent;
        btn.textContent = '…';

        try {
            const resp = await fetch('/api/words/' + encodeURIComponent(id) + '/regenerate-example', {
                method: 'POST',
                headers: { 'Accept': 'application/json' }
            });
            if (!resp.ok) {
                let msg = 'Generation failed — try again';
                try {
                    const data = await resp.json();
                    if (data && data.message) msg = data.message;
                } catch (_) { /* ignore parse error */ }
                showToast(msg, 'error');
                return;
            }
            const data = await resp.json();
            applyExample(id, data.example, data.exampleTranslation);
            showToast('New example generated', 'success');
        } catch (err) {
            showToast('Network error — try again', 'error');
        } finally {
            btn.textContent = originalText;
            btn.disabled = false;
        }
    });
})();
