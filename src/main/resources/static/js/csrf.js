(function () {
    var HEADER = 'X-XSRF-TOKEN';
    var COOKIE = 'XSRF-TOKEN';
    var SAFE = /^(GET|HEAD|OPTIONS|TRACE)$/i;

    function token() {
        var m = document.cookie.match('(^|;)\\s*' + COOKIE + '=([^;]*)');
        return m ? decodeURIComponent(m[2]) : null;
    }

    function sameOrigin(url) {
        try {
            return new URL(url, window.location.href).origin === window.location.origin;
        } catch (e) {
            return true; // relative URL / parse failure → same-origin
        }
    }

    var nativeFetch = window.fetch;
    if (!nativeFetch) return;

    window.fetch = function (input, init) {
        init = init || {};
        var isRequest = (typeof input === 'object' && input !== null);
        var method = (init.method || (isRequest && input.method) || 'GET').toUpperCase();
        var url = (typeof input === 'string') ? input : (isRequest && input.url) ? input.url : '';

        if (!SAFE.test(method) && sameOrigin(url)) {
            var t = token();
            if (t) {
                var headers = new Headers(init.headers || (isRequest ? input.headers : undefined));
                if (!headers.has(HEADER)) headers.set(HEADER, t);
                init = Object.assign({}, init, { headers: headers });
                if (!init.credentials) init.credentials = 'same-origin';
            }
        }
        return nativeFetch.call(this, input, init);
    };
})();
