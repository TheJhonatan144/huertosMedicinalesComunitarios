// Comportamientos mínimos de interfaz. La seguridad y las reglas se aplican siempre en el servidor.
(function () {
    // Evita dobles envíos: deshabilita los botones tras el clic, después de que el navegador serialice el formulario.
    document.addEventListener('submit', function (evento) {
        var formulario = evento.target;
        if (!formulario.matches || !formulario.matches('form[data-una-vez]')) {
            return;
        }
        window.setTimeout(function () {
            formulario.querySelectorAll('button[type="submit"]').forEach(function (boton) {
                boton.disabled = true;
            });
        }, 0);
    });

    // Contador: <button data-paso="1" data-para="idDelCampo">
    document.addEventListener('click', function (evento) {
        var boton = evento.target.closest('[data-paso]');
        var campo = boton && document.getElementById(boton.getAttribute('data-para'));
        if (campo) {
            var valor = (parseInt(campo.value, 10) || 0) + Number(boton.getAttribute('data-paso'));
            campo.value = Math.min(Number(campo.max) || valor, Math.max(1, valor));
        }
    });

    // Confirmación para acciones sensibles: <button data-confirmar="¿Seguro?">
    document.addEventListener('click', function (evento) {
        var boton = evento.target.closest('[data-confirmar]');
        if (boton && !window.confirm(boton.getAttribute('data-confirmar'))) {
            evento.preventDefault();
        }
    });

    // Aviso «¡Nueva insignia!»: se pasa al <body> y se abre como modal para
    // que cubra toda la pantalla aunque su sección tenga transformaciones.
    document.querySelectorAll('dialog.v2-celebracion[open]').forEach(function (aviso) {
        document.body.appendChild(aviso);
        if (typeof aviso.showModal === 'function') {
            aviso.close();
            aviso.showModal();
        }
    });
})();
