// Portada ALLPANA (Mockup completo V2): aparición suave de los bloques y contador de comunidades.
// Solo mejora la presentación: sin JavaScript, o con «reducir movimiento», la página se ve completa y quieta.
(function () {
    'use strict';
    var inicio = document.querySelector('.al-inicio');
    if (!inicio) {
        return;
    }
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
        return;
    }

    // Aparición de los bloques al entrar en pantalla.
    var bloques = Array.prototype.slice.call(inicio.querySelectorAll('[data-revelar]'));
    if ('IntersectionObserver' in window) {
        document.documentElement.classList.add('al-js');
        var revelador = new IntersectionObserver(function (entradas) {
            entradas.forEach(function (entrada) {
                if (entrada.isIntersecting) {
                    entrada.target.classList.add('visible');
                    revelador.unobserve(entrada.target);
                }
            });
        }, { threshold: 0.15, rootMargin: '0px 0px -40px 0px' });
        bloques.forEach(function (el) { revelador.observe(el); });
    }

    // Contador de comunidades: sube desde cero al cargar la portada.
    var numero = inicio.querySelector('[data-contar]');
    var meta = numero ? parseInt(numero.getAttribute('data-contar'), 10) : NaN;
    if (numero && !isNaN(meta) && meta > 0) {
        var comienzo = null;
        var duracion = Math.min(1600, 500 + meta * 60);
        numero.textContent = '0';
        var paso = function (t) {
            if (comienzo === null) {
                comienzo = t;
            }
            var avance = Math.min(1, (t - comienzo) / duracion);
            numero.textContent = String(Math.round(meta * (1 - Math.pow(1 - avance, 3))));
            if (avance < 1) {
                window.requestAnimationFrame(paso);
            }
        };
        window.setTimeout(function () { window.requestAnimationFrame(paso); }, 400);
    }
})();
