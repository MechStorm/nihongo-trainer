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

    document.addEventListener('click', async (e) => {
        const btn = e.target.closest('[data-kanji-add]');
        if (!btn) return;
        e.preventDefault();
        if (btn.disabled) return;

        const id = btn.getAttribute('data-kanji-id');
        if (!id) return;

        btn.disabled = true;
        const originalText = btn.textContent;
        btn.textContent = '…';

        try {
            const resp = await fetch(`/kanji/${id}/add-to-dict`, {
                method: 'POST',
                headers: { 'Accept': 'application/json' }
            });
            if (!resp.ok) throw new Error('HTTP ' + resp.status);
            const data = await resp.json();
            if (data.alreadyExisted) {
                showToast('Already in dictionary', 'info');
            } else {
                showToast('Added to dictionary', 'success');
            }
            btn.dataset.state = 'added';
            btn.textContent = '✓';
            btn.title = 'In dictionary';
        } catch (err) {
            showToast('Failed to add — try again', 'error');
            btn.textContent = originalText;
            btn.disabled = false;
        }
    });
})();
