(function () {
    const container = document.getElementById('petals');
    if (!container) return;
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;

    const COUNT = 22;

    function spawn() {
        const petal = document.createElement('span');
        petal.className = 'petal';

        const size = 12 + Math.random() * 14;
        const left = Math.random() * 100;
        const drift = (Math.random() * 240 - 120) + 'px';
        const fallDur = 9 + Math.random() * 9;
        const spinDur = 4 + Math.random() * 6;
        const delay = -Math.random() * fallDur;

        petal.style.width = size + 'px';
        petal.style.height = size + 'px';
        petal.style.left = left + 'vw';
        petal.style.setProperty('--drift', drift);
        petal.style.animationDuration = `${fallDur}s, ${spinDur}s`;
        petal.style.animationDelay = `${delay}s, ${delay}s`;
        petal.style.opacity = (0.55 + Math.random() * 0.4).toFixed(2);

        container.appendChild(petal);
    }

    for (let i = 0; i < COUNT; i++) spawn();
})();
