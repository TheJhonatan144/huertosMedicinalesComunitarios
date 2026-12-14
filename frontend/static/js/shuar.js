(() => {
    const clave = 'allpana.mostrarShuar';
    const controles = document.querySelectorAll('[data-mostrar-shuar]');

    function aplicar(activo) {
        if (activo) {
            delete document.documentElement.dataset.shuar;
        } else {
            document.documentElement.dataset.shuar = 'oculto';
        }
        controles.forEach(control => {
            control.checked = activo;
        });
    }

    try {
        aplicar(window.localStorage.getItem(clave) !== 'false');
    } catch {
        aplicar(true);
    }

    controles.forEach(control => {
        control.addEventListener('change', () => {
            aplicar(control.checked);
            try {
                window.localStorage.setItem(clave, String(control.checked));
            } catch {
                // La preferencia se aplica a la página actual si el almacenamiento no está disponible.
            }
        });
        control.closest('[data-preferencia-shuar]').hidden = false;
    });

    window.addEventListener('storage', evento => {
        if (evento.key === clave || evento.key === null) {
            aplicar(evento.newValue !== 'false');
        }
    });
})();
