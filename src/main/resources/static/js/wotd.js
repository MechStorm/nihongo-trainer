(function () {
    const form = document.querySelector('.wotd-actions form');
    if (!form) return;

    form.addEventListener('submit', function (e) {
        e.preventDefault();

        fetch(form.action, {
            method: 'POST',
            headers: { 'Accept': 'application/json' }
        })
        .then(function (r) { return r.json(); })
        .then(function (data) {
            const actions = form.closest('.wotd-actions');
            if (data.ok) {
                form.remove();
                const span = document.createElement('span');
                span.className = 'wotd-added';
                span.textContent = '✓ Already in your dictionary';
                actions.appendChild(span);
            } else {
                let msg = actions.querySelector('.alert-info');
                if (!msg) {
                    msg = document.createElement('div');
                    msg.className = 'alert-info';
                    actions.prepend(msg);
                }
                msg.textContent = data.message;
            }
        })
        .catch(function () {
            form.submit();
        });
    });
})();
