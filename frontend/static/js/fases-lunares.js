// Fases lunares (HU-044): panel sin recargar, recorrido con teclado y deslizador del ciclo.
// La página funciona sin este archivo; aquí solo se mejora la interacción.
// El cálculo de la fase de cada día lo hace el servidor (CalculadoraLunar.java). Para el deslizador se repiten
// dos fórmulas cortas de ese archivo y de DibujoLuna.java: la iluminación y el trazo de la parte iluminada.
(function () {
    'use strict';
    var raiz = document.querySelector('.lunar');
    var panel = document.getElementById('lunar-panel');
    if (!raiz || !panel) return;

    var CICLO = parseFloat(raiz.getAttribute('data-ciclo')) || 29.530588853;
    var calendario = raiz.querySelector('.lunar-calendario');
    var dias = Array.prototype.slice.call(raiz.querySelectorAll('a.lunar-dia'));
    var luz = document.getElementById('lunar-luz');
    var tituloDibujo = document.getElementById('lunar-dibujo-texto');
    var titulo = document.getElementById('lunar-panel-titulo');
    var ceja = document.getElementById('lunar-panel-ceja');
    var fase = document.getElementById('lunar-fase');
    var iluminacion = document.getElementById('lunar-iluminacion');
    var edad = document.getElementById('lunar-edad');
    var periodo = document.getElementById('lunar-periodo');
    var deslizador = document.getElementById('lunar-deslizador');
    var reproducir = document.getElementById('lunar-reproducir');
    var volver = document.getElementById('lunar-volver');
    var fases = Array.prototype.slice.call(document.querySelectorAll('#lunar-fases li'));
    var bloquesLabores = Array.prototype.slice.call(raiz.querySelectorAll('.lunar-labores-periodo'));
    var movimientoReducido = window.matchMedia('(prefers-reduced-motion: reduce)');
    var formatoFecha = new Intl.DateTimeFormat('es-EC', { day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC' });

    var elegido = { fecha: panel.getAttribute('data-fecha'), fraccion: parseFloat(panel.getAttribute('data-fraccion')),
        fechaTexto: panel.getAttribute('data-fecha-texto'), fase: panel.getAttribute('data-fase') };
    var fraccionVisible = elegido.fraccion;
    var animacion = null;
    var reproduccion = null;

    function normalizar(f) { return f - Math.floor(f); }
    function iluminado(f) { return (1 - Math.cos(2 * Math.PI * normalizar(f))) / 2; }
    function faseCercana(f) { return fases[Math.floor(normalizar(f) * 8 + 0.5) % 8]; }
    function faseDe(clave) { return fases.filter(function (li) { return li.getAttribute('data-fase') === clave; })[0]; }
    function nombre(li) { return li.querySelector('.lunar-leyenda-nombre').textContent; }

    // Igual que DibujoLuna.trazoIluminado: borde de medio círculo y terminador de media elipse.
    function trazo(fraccion, c, r) {
        var f = normalizar(fraccion);
        var creciente = f < 0.5;
        var k = Math.cos(2 * Math.PI * f);
        var rx = Math.abs(k) * r;
        var bordeSweep = creciente ? 1 : 0;
        var sombraSweep = (creciente === (k <= 0)) ? 1 : 0;
        return 'M' + c + ' ' + (c - r) + ' A' + r + ' ' + r + ' 0 0 ' + bordeSweep + ' ' + c + ' ' + (c + r)
            + ' A' + rx.toFixed(2) + ' ' + r + ' 0 0 ' + sombraSweep + ' ' + c + ' ' + (c - r) + ' Z';
    }

    // Además del trazo, el brillo de la luna y el anillo del ciclo se mueven con variables CSS del panel.
    function dibujar(f) {
        fraccionVisible = normalizar(f);
        luz.setAttribute('d', trazo(fraccionVisible, 100, 90));
        panel.style.setProperty('--brillo', iluminado(fraccionVisible).toFixed(2));
        panel.style.setProperty('--avance', (fraccionVisible * 100).toFixed(1));
    }

    function mostrarTexto(f, liFase) {
        var porcentaje = Math.round(iluminado(f) * 100);
        if (fase.textContent !== nombre(liFase) && !movimientoReducido.matches) {
            // Reinicia la animación corta del nombre cuando cambia la fase.
            fase.classList.remove('cambia');
            void fase.offsetWidth;
            fase.classList.add('cambia');
        }
        fase.textContent = nombre(liFase);
        panel.style.setProperty('--ilum', porcentaje + '%');
        tituloDibujo.textContent = 'Dibujo de la luna: ' + nombre(liFase);
        iluminacion.textContent = porcentaje;
        edad.textContent = (normalizar(f) * CICLO).toFixed(1).replace('.', ',');
        periodo.textContent = liFase.getAttribute('data-periodo-nombre');
        var clave = liFase.getAttribute('data-periodo');
        bloquesLabores.forEach(function (bloque) { bloque.hidden = bloque.getAttribute('data-periodo') !== clave; });
        deslizador.value = Math.round(normalizar(f) * 1000);
        deslizador.setAttribute('aria-valuetext', nombre(liFase) + ', ' + porcentaje + ' % iluminada');
    }

    // Anima la sombra desde la fracción visible hasta la nueva por el camino más corto del ciclo.
    function animarHasta(destino) {
        if (animacion) window.cancelAnimationFrame(animacion);
        if (movimientoReducido.matches) { dibujar(destino); return; }
        var origen = fraccionVisible;
        var delta = normalizar(destino - origen + 0.5) - 0.5;
        var inicio = null;
        var duracion = 650;
        function paso(t) {
            if (inicio === null) inicio = t;
            var p = Math.min(1, (t - inicio) / duracion);
            var suave = p < 0.5 ? 2 * p * p : 1 - Math.pow(-2 * p + 2, 2) / 2;
            dibujar(origen + delta * suave);
            animacion = p < 1 ? window.requestAnimationFrame(paso) : null;
        }
        animacion = window.requestAnimationFrame(paso);
    }

    function elegirDia(enlace, conFoco) {
        detenerReproduccion();
        dias.forEach(function (d) {
            var celda = d.parentElement;
            var este = d === enlace;
            celda.setAttribute('aria-selected', este ? 'true' : 'false');
            d.tabIndex = este ? 0 : -1;
        });
        elegido = { fecha: enlace.getAttribute('data-fecha'), fraccion: parseFloat(enlace.getAttribute('data-fraccion')),
            fechaTexto: enlace.getAttribute('data-fecha-texto'), fase: enlace.getAttribute('data-fase') };
        ceja.textContent = 'Día elegido';
        titulo.textContent = elegido.fechaTexto;
        volver.hidden = true;
        mostrarTexto(elegido.fraccion, faseDe(elegido.fase));
        animarHasta(elegido.fraccion);
        if (window.history && window.history.replaceState) window.history.replaceState(null, '', enlace.getAttribute('href'));
        if (conFoco) enlace.focus();
        var caja = panel.getBoundingClientRect();
        if (caja.top > window.innerHeight) {
            panel.scrollIntoView({ behavior: movimientoReducido.matches ? 'auto' : 'smooth', block: 'start' });
        }
    }

    // Deslizador: el dibujo y los textos cambian a la vez; la fecha es aproximada dentro del ciclo del día elegido.
    function alDeslizar(f) {
        dibujar(f);
        mostrarTexto(f, faseCercana(f));
        var desplazamiento = Math.round((normalizar(f) - elegido.fraccion) * CICLO);
        var fecha = new Date(elegido.fecha + 'T00:00:00Z');
        fecha.setUTCDate(fecha.getUTCDate() + desplazamiento);
        var alejado = desplazamiento !== 0;
        ceja.textContent = alejado ? 'Recorriendo el ciclo' : 'Día elegido';
        titulo.textContent = alejado ? 'Cerca del ' + formatoFecha.format(fecha) : elegido.fechaTexto;
        volver.hidden = !alejado;
    }

    deslizador.addEventListener('input', function () {
        detenerReproduccion();
        if (animacion) { window.cancelAnimationFrame(animacion); animacion = null; }
        alDeslizar(deslizador.value / 1000);
    });

    volver.addEventListener('click', function () {
        detenerReproduccion();
        ceja.textContent = 'Día elegido';
        titulo.textContent = elegido.fechaTexto;
        volver.hidden = true;
        mostrarTexto(elegido.fraccion, faseDe(elegido.fase));
        animarHasta(elegido.fraccion);
    });

    // Reproducir recorre el ciclo solo; no se ofrece cuando la persona pidió reducir animaciones.
    function detenerReproduccion() {
        if (reproduccion === null) return;
        window.clearInterval(reproduccion);
        reproduccion = null;
        reproducir.setAttribute('aria-pressed', 'false');
        reproducir.textContent = 'Reproducir ciclo';
    }
    reproducir.addEventListener('click', function () {
        if (reproduccion !== null) { detenerReproduccion(); return; }
        reproducir.setAttribute('aria-pressed', 'true');
        reproducir.textContent = 'Pausar';
        reproduccion = window.setInterval(function () { alDeslizar(fraccionVisible + 0.004); }, 40);
    });
    function ajustarMovimiento() {
        reproducir.hidden = movimientoReducido.matches;
        if (movimientoReducido.matches) detenerReproduccion();
    }
    if (movimientoReducido.addEventListener) movimientoReducido.addEventListener('change', ajustarMovimiento);
    ajustarMovimiento();

    calendario.addEventListener('click', function (evento) {
        var enlace = evento.target.closest('a.lunar-dia');
        if (!enlace || evento.ctrlKey || evento.metaKey || evento.shiftKey || evento.button !== 0) return;
        evento.preventDefault();
        elegirDia(enlace, false);
    });

    // Teclado (patrón de cuadrícula): flechas, Inicio y Fin mueven el foco; Enter abre el día (clic del enlace).
    calendario.addEventListener('keydown', function (evento) {
        var enlace = evento.target.closest('a.lunar-dia');
        if (!enlace) return;
        var i = dias.indexOf(enlace);
        var destino = null;
        switch (evento.key) {
            case 'ArrowLeft': destino = i - 1; break;
            case 'ArrowRight': destino = i + 1; break;
            case 'ArrowUp': destino = i - 7; break;
            case 'ArrowDown': destino = i + 7; break;
            case 'Home': destino = dias.indexOf(enlace.closest('tr').querySelector('a.lunar-dia')); break;
            case 'End':
                var fila = enlace.closest('tr').querySelectorAll('a.lunar-dia');
                destino = dias.indexOf(fila[fila.length - 1]);
                break;
            case ' ': evento.preventDefault(); elegirDia(enlace, true); return;
            default: return;
        }
        evento.preventDefault();
        if (destino < 0 || destino >= dias.length) {
            // Al salir del mes se abre el mes vecino con el día correspondiente.
            var fecha = new Date(enlace.getAttribute('data-fecha') + 'T00:00:00Z');
            fecha.setUTCDate(fecha.getUTCDate() + (destino - i));
            var iso = fecha.toISOString().slice(0, 10);
            window.location.href = window.location.pathname + '?mes=' + iso.slice(0, 7) + '&dia=' + iso + '&foco=1';
            return;
        }
        destino = Math.max(0, Math.min(dias.length - 1, destino));
        dias.forEach(function (d) { d.tabIndex = -1; });
        dias[destino].tabIndex = 0;
        dias[destino].focus();
    });

    if (/[?&]foco=1/.test(window.location.search)) {
        var conFoco = dias.filter(function (d) { return d.tabIndex === 0; })[0];
        if (conFoco) conFoco.focus();
    }
})();
