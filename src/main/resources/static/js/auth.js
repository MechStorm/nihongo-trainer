(function () {
    const form = document.getElementById('register-form');
    if (!form) return;

    function getCookie(name) {
        const v = document.cookie.match('(^|;)\\s*' + name + '=([^;]*)');
        return v ? decodeURIComponent(v[2]) : null;
    }

    form.addEventListener('submit', async (e) => {
        e.preventDefault();
        const errBox = document.getElementById('auth-error');
        errBox.hidden = true;

        const body = {
            email: form.email.value.trim(),
            password: form.password.value,
            displayName: form.displayName.value.trim() || null
        };

        try {
            const csrf = getCookie('XSRF-TOKEN');
            const res = await fetch('/api/v1/auth/register', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'X-XSRF-TOKEN': csrf || ''
                },
                credentials: 'include',
                body: JSON.stringify(body)
            });
            if (!res.ok) {
                const text = await res.text();
                throw new Error(text || 'registration failed');
            }
            window.location.href = '/login?registered';
        } catch (err) {
            errBox.textContent = err.message || 'registration failed';
            errBox.hidden = false;
        }
    });
})();
